package dev.oneweather.trial;
import java.io.IOException;
import java.time.OffsetDateTime;
import java.util.*;
import org.json.*;

final class Engine {
 static String mph(double kph){
  return kph>=0 && kph<600 ? Math.round(kph/1.609344)+" mph" : "Unavailable";
 }
 // Older installs stored preformatted integers in the card and report.
 static String displayWind(String text){
  if(!text.contains(" km/h"))return text;
  java.util.regex.Matcher m=java.util.regex.Pattern.compile("(?<![0-9.])([0-9]{1,3}) km/h\\b").matcher(text);
  StringBuffer out=new StringBuffer();
  while(m.find())m.appendReplacement(out,mph(Integer.parseInt(m.group(1))));
  return m.appendTail(out).toString();
 }
 static final String ROOT="https://api.weather.gov/";
 interface Client {JSONObject fetch(String url)throws Exception;}
 static final class Result {
  String provider,station="",label,wind="Unavailable",status="Updated";
  int profile; double gust=Double.NaN;
  long at; int mode,code=-1,day;
  double fahrenheit; String distance="";
  JSONObject raw;
 }
 static void require(boolean ok)throws IOException{if(!ok)throw new IOException("Invalid or stale reading");}
 static String stations(Client client,String coords)throws Exception{return stations(client,coords,new Trace());}
 static String stations(Client client,String coords,Trace trace)throws Exception{
  String[] parts=coords.split("&longitude=");
  double lat=Double.parseDouble(parts[0]),lon=Double.parseDouble(parts[1]);
  String point=String.format(Locale.US,"%.4f,%.4f",lat,lon).replaceAll("0+(?=,|$)","").replaceAll("\\.(?=,|$)",".0");
  JSONObject details=client.fetch(ROOT+"points/"+point).getJSONObject("properties");
  trace.zone=Route.zone(details.optString("timeZone",""));
  String link=details.getString("observationStations");
  require(link.matches("https://api[.]weather[.]gov/gridpoints/[A-Za-z0-9]+/[0-9]+,[0-9]+/stations"));
  JSONArray list=client.fetch(link).getJSONArray("features");
  Map<String,Double> distances=new HashMap<>();
  for(int i=0;i<list.length();i++){
   try{
    JSONObject obj=list.getJSONObject(i);
    JSONArray pos=obj.getJSONObject("geometry").getJSONArray("coordinates");
    double d=111.2*Math.hypot(pos.getDouble(1)-lat,(pos.getDouble(0)-lon)*Math.cos(Math.toRadians(lat)));
    String key=obj.getJSONObject("properties").getString("stationIdentifier");
    if(d<=50&&key.matches("[A-Z0-9]{3,8}"))distances.put(key,d);
   }catch(JSONException ignored){}
  }
  if(distances.isEmpty())throw new IOException("No stations within 50 km");
  List<String> keys=new ArrayList<>(distances.keySet());
  Collections.sort(keys,(a,b)->{
   int cmp=Double.compare(distances.get(a),distances.get(b));
   return cmp==0?a.compareTo(b):cmp;
  });
  StringJoiner listIds=new StringJoiner(",");
  for(int i=0;i<Math.min(3,keys.size());i++){
   String k=keys.get(i);
   listIds.add(k+":"+Math.round(distances.get(k)*1000));
  }
  return listIds.toString();
 }
 // Current condition descriptions only. Never parse bulletins as observations.
 static final java.util.regex.Pattern qualifier=java.util.regex.Pattern.compile(
  "\\b(no|not|without|possible|possibly|potential|risk|chance|likely|watch(?:es)?|warnings?|alerts?|advisory|forecast|expected|tomorrow|earlier|ended|expired|cancell?ed|nearby|vicinity|distant|previous|past|threat|may|could|unlikely|later|drill|test|exercise|potentially|suspected|yesterday|forecasted|outlook|probable|threatening|favorable|developing|lifted|prediction)\\b");
 static int priority(String s){
  if(qualifier.matcher(s).find())return -1;
  if(s.matches(".*\\btornado(?:es|s)?\\b.*"))return 5;
  if(s.contains("blizzard"))return 15;
  if(s.matches(".*\\bhail(?:stones?)?\\b.*"))return 14;
  if(s.contains("thunder")||s.contains("t-storm"))return 4;
  if(s.contains("dust storm")||s.contains("sandstorm")||s.contains("blowing dust"))return 2;
  if(s.contains("freezing rain")||s.contains("freezing drizzle"))return 16;
  return -1;
 }
 static int classify(String text,boolean day){
  String s=text.toLowerCase(Locale.ROOT).replaceAll("\\s+"," ").trim();
  int high=priority(s);
  if(high>=0)return high;
  if(qualifier.matcher(s).find())return -1;
  if(s.contains("sleet")||s.contains("ice pellet")||s.contains("wintry mix")||(s.contains("snow")&&s.contains("rain")))return 13;
  if(s.contains("snow")||s.contains("flurr"))return 0;
  if(s.contains("drizzle"))return 12;
  if(s.contains("shower"))return 17;
  if(s.contains("rain"))return 1;
  if(s.contains("dust")||s.contains("sandstorm"))return 2;
  if(s.contains("fog")||s.contains("mist"))return 9;
  if(s.contains("haz")||s.contains("smoke"))return 10;
  if(s.contains("partly")||s.contains("mostly clear")||s.contains("mostly sunny")||s.contains("few clouds"))return 7;
  if(s.contains("cloud")||s.contains("overcast"))return 8;
  if(s.contains("clear")||s.contains("fair")||s.contains("sunny"))return day?6:11;
  if(s.equals("wind")||s.contains("windy")||s.contains("breezy"))return 3;
  return -1;
 }
 // Keep provider text to one bounded line in both the screen and copied report.
 static String observationLabel(JSONObject o)throws IOException{
  if(!o.has("textDescription"))throw new IOException("Missing NWS textDescription");
  if(o.isNull("textDescription"))throw new IOException("Null NWS textDescription");
  Object value=o.opt("textDescription");
  if(!(value instanceof String))throw new IOException("Invalid NWS textDescription type");
  String clean=((String)value).replaceAll("[\\p{Cc}\\p{Cf}\\p{Z}]+"," ").trim();
  if(clean.isEmpty())throw new IOException("Blank NWS textDescription");
  return clean;
 }
 static String excerpt(String s){
  return s.codePointCount(0,s.length())<=120?s:s.substring(0,s.offsetByCodePoints(0,120))+"…";
 }
 static double speed(JSONObject field){
  if(field==null||"X".equals(field.optString("qualityControl")))return Double.NaN;
  double value=field.optDouble("value");String unit=field.optString("unitCode");
  if(unit.endsWith(":m_s-1"))value*=3.6;
  else if(!unit.endsWith(":km_h-1"))return Double.NaN;
  return value>=0&&value<600?value:Double.NaN;
 }
 static void winds(Result r,double speed,double peak){
  r.wind=mph(speed);
  if(peak>=0&&peak<600){r.gust=peak;r.wind+=" · Gusts "+mph(peak);}
  r.profile=WindProfile.select(r.mode,r.label,speed,peak);
 }
 static Result nws(JSONObject json,String station,String coords,long now)throws Exception{
  JSONObject o=json.getJSONObject("properties");
  Result r=new Result();r.provider="NWS";r.station=station;
  if(!station.equals(o.optString("stationId",o.optString("station","").replaceFirst(".*/",""))))throw new IOException("Station ID mismatch");
  r.at=OffsetDateTime.parse(o.getString("timestamp")).toInstant().toEpochMilli();
  if(now-r.at>=3600000L)throw new Stale((now-r.at)/60000);
  if(r.at>now+120000)throw new IOException("Future timestamp");
  JSONObject temp=o.getJSONObject("temperature");
  if(temp.isNull("value")||!temp.optString("unitCode").endsWith(":degC")||"X".equals(temp.optString("qualityControl")))throw new IOException("Missing or invalid temperature");
  r.fahrenheit=temp.getDouble("value")*1.8+32;
  if(!(r.fahrenheit>=-150&&r.fahrenheit<=160))throw new IOException("Temperature out of range");
  r.label=observationLabel(o);
  r.day=Solar.at(coords,now).day?1:0;
  r.mode=classify(r.label,r.day==1);if(r.mode<0)throw new IOException("Unrecognized NWS condition · “"+excerpt(r.label)+"” · "+Math.max(0,(now-r.at)/60000)+" min old");
  if(FeedAge.left(now,r.at,r.mode)==0)throw new Stale((now-r.at)/60000);
  winds(r,speed(o.optJSONObject("windSpeed")),speed(o.optJSONObject("windGust")));
  return r;
 }
 static Result open(JSONObject json,long now)throws Exception{
  JSONObject o=json.getJSONObject("current");
  Result r=new Result();r.provider="Open-Meteo";r.raw=o;
  r.at=o.getLong("time")*1000L;
  int interval=o.getInt("interval");r.day=o.getInt("is_day");
  require(r.at<=now+900000L&&now-r.at<5400000L&&interval>0&&(r.day==0||r.day==1));
  r.code=o.getInt("weather_code");
  double wind=o.getDouble("wind_speed_10m"),mm=o.getDouble("precipitation");
  r.fahrenheit=o.getDouble("temperature_2m");
  require(wind>=0&&wind<600&&mm>=0&&r.fahrenheit>=-150&&r.fahrenheit<=160);
  r.mode=Conditions.wmo(r.code,r.day==1,r.code>=0&&r.code<=3?0:wind,mm*3600/interval).mode;
  if(r.mode<0)throw new IOException("Unrecognized Open-Meteo condition · WMO "+r.code);
  if(FeedAge.left(now,r.at,r.mode)==0)throw new Stale((now-r.at)/60000);
  r.label="WMO "+r.code;winds(r,wind,o.optDouble("wind_gusts_10m"));return r;
 }
 static final class Trace {
  String candidates="",zone="";
  StringBuilder log=new StringBuilder();
  void add(String line){if(log.length()>0)log.append('\n');log.append(line);}
 }
 // The Aviation Weather Center serves METARs independently of api.weather.gov.
 static final String AWC="https://aviationweather.gov/api/data/metar?ids=";
 static final class Stale extends IOException {
  private static final long serialVersionUID=1L;
  Stale(long minutes){super("Stale · "+minutes+" min old");}
 }
 static JSONObject decode(String url,String body)throws JSONException{
  return url.startsWith(AWC)?new JSONObject().put("reports",new JSONArray(body)):new JSONObject(body);
 }
 static String metarLabel(JSONObject report)throws IOException{
  String wx=report.isNull("wxString")?"":report.optString("wxString","").trim();
  if(wx.length()>100)throw new IOException("Invalid METAR weather");
  if(!wx.isEmpty()){
   List<String> labels=new ArrayList<>();
   for(String token:wx.split("\\s+")){
    // Never interpret vicinity phenomena or ambiguous funnel clouds as tornadoes.
    if(token.startsWith("VC"))continue;
    if(token.equals("+FC")){labels.add("Tornado or waterspout");continue;}
    if(token.equals("FC"))throw new IOException("Ambiguous funnel cloud");
    String s=token.replaceFirst("^[+-]","");
    if(!s.matches("(?:MI|PR|BC|DR|BL|SH|TS|FZ)?(?:DZ|RA|SN|SG|IC|PL|GR|GS|BR|FG|FU|VA|DU|SA|HZ|DS|SS|SQ|UP)*"))
     throw new IOException("Unknown METAR weather");
    if(s.contains("GR")||s.contains("GS"))labels.add("Hail");
    if(s.startsWith("TS"))labels.add("Thunderstorm");
    if(s.contains("DS")||s.contains("SS")||s.equals("BLDU"))labels.add("Dust storm");
    if(s.startsWith("FZRA"))labels.add("Freezing rain");
    else if(s.startsWith("FZDZ"))labels.add("Freezing drizzle");
    else if(s.contains("DZ"))labels.add("Drizzle");
    else if(s.contains("RA"))labels.add(s.startsWith("SH")?"Rain showers":"Rain");
    if(s.contains("SN")||s.contains("SG"))labels.add("Snow");
    if(s.contains("PL"))labels.add("Ice pellets");
    if(s.contains("FG")||s.contains("BR"))labels.add("Fog/Mist");
    if(s.contains("HZ")||s.contains("FU"))labels.add("Haze");
    if(s.equals("SQ"))labels.add("Windy");
   }
   if(labels.isEmpty())throw new IOException("Unsupported METAR weather");
   return String.join(" and ",labels);
  }
  switch(report.optString("cover","")){
   case "CLR":case "SKC":case "CAVOK":case "NSC":case "NCD":return "Clear";
   case "FEW":case "SCT":return "Partly cloudy";
   case "BKN":return "Mostly cloudy";
   case "OVC":return "Overcast";
   default:throw new IOException("Missing METAR sky");
  }
 }
 static Result aviation(Client client,Map<String,String> stale,String coords,long now,Trace trace)throws Exception{
  String ids=String.join(",",stale.keySet());
  trace.add("Checking NWS aviation history · "+ids);
  JSONArray rows=client.fetch(AWC+ids+"&format=json&hours=2").getJSONArray("reports");
  Map<String,JSONObject> latest=new HashMap<>();
  for(int i=0;i<rows.length();i++){
   JSONObject row=rows.optJSONObject(i);
   if(row==null)continue;
   String id=row.optString("icaoId","");
   if(!stale.containsKey(id))continue;
   long sec=row.optLong("obsTime",0);
   if(sec<1||sec>(now+120000L)/1000)continue;
   if(!latest.containsKey(id)||sec>latest.get(id).getLong("obsTime"))latest.put(id,row);
  }
  Result best=null;
  for(String id:stale.keySet()){
   String prefix="METAR "+id+" "+stale.get(id)+" · ";
   try{
    JSONObject row=latest.get(id);
    if(row==null)throw new IOException("No matching observation");
    long at=row.getLong("obsTime")*1000L;
    if(now-at>=3600000L)throw new Stale((now-at)/60000);
    if(!(row.opt("temp") instanceof Number))throw new IOException("Missing or invalid temperature");
    // Use the actual observation time, never the rounded report or receipt time.
    JSONObject o=new JSONObject().put("stationId",id).put("timestamp",java.time.Instant.ofEpochMilli(at).toString())
      .put("temperature",new JSONObject().put("value",row.getDouble("temp")).put("unitCode","wmoUnit:degC"))
      .put("textDescription",metarLabel(row));
    double knots=row.optDouble("wspd",-1);
    if(knots>=0&&knots<320)o.put("windSpeed",new JSONObject().put("value",knots*1.852).put("unitCode","wmoUnit:km_h-1"));
    double peak=row.optDouble("wgst",-1);
    if(peak>=0&&peak<320)o.put("windGust",new JSONObject().put("value",peak*1.852).put("unitCode","wmoUnit:km_h-1"));
    Result candidate=nws(new JSONObject().put("properties",o),id,coords,now);
    candidate.distance=stale.get(id);
    candidate.status="Updated · NWS aviation (METAR)";
    trace.add(prefix+Math.max(0,(now-at)/60000)+" min old · "+candidate.label);
    if(best==null||at>=best.at+600000L)best=candidate;
    if(now-best.at<2700000L)break;
   }catch(Exception e){trace.add(prefix+reason(e));}
  }
  return best;
 }
 static String reason(Exception e){
  if(e instanceof Stale)return e.getMessage();
  if(e instanceof java.net.SocketTimeoutException)return "Timeout";
  if(e instanceof java.net.UnknownHostException)return "Host unreachable";
  if(e instanceof java.time.DateTimeException)return "Invalid timestamp";
  if(e instanceof JSONException)return "Missing or malformed data";
  if(e.getClass()==IOException.class&&e.getMessage()!=null)return e.getMessage();
  return e.getClass().getSimpleName();
 }
 static Result load(Client client,String coords,boolean primary,String cached,long now)throws Exception{
  return load(client,coords,primary,cached,now,new Trace());
 }
 static Result load(Client client,String coords,boolean primary,String cached,long now,Trace trace)throws Exception{
  if(primary)try{
   trace.candidates=cached.isEmpty()?stations(client,coords,trace):cached;
   Result best=null;
   Map<String,String> stale=new LinkedHashMap<>();
   for(String entry:trace.candidates.split(",",4)){
    String[] parts=entry.split(":");
    String id=parts[0];require(id.matches("[A-Z0-9]{3,8}"));
    String distance=parts.length==2?String.format(Locale.US,"%.1f mi",Integer.parseInt(parts[1])/1609.344):"";
    String name=id+" "+distance;
    try{
     Result candidate=nws(client.fetch(ROOT+"stations/"+id+"/observations/latest"),id,coords,now);
     candidate.distance=distance;
     trace.add(name+" · "+Math.max(0,(now-candidate.at)/60000)+" min old · "+excerpt(candidate.label));
     // Prefer nearby observations. Only move farther for a meaningful freshness gain.
     if(best==null||candidate.at>=best.at+600000L)best=candidate;
     if(now-best.at<2700000L)break;
    }catch(Exception ex){
     trace.add(name+" · "+reason(ex));
     if(ex instanceof Stale&&id.length()==4)stale.put(id,distance);
     if(ex instanceof java.net.UnknownHostException||"HTTP 429".equals(ex.getMessage())){stale.clear();break;}
    }
   }
   if(best==null&&!stale.isEmpty()){
    try{best=aviation(client,stale,coords,now,trace);}
    catch(Exception e){trace.add("NWS aviation · "+reason(e));}
   }
   if(best!=null){trace.add("Selected "+best.station);return best;}
  }catch(Exception ex){trace.add("Station lookup · "+reason(ex));}
  trace.add(primary?"Trying Open-Meteo backup":"Open-Meteo selected");
  JSONObject response=client.fetch("https://api.open-meteo.com/v1/forecast?latitude="+coords+
    "&current=temperature_2m,weather_code,is_day,wind_speed_10m,wind_gusts_10m,precipitation&temperature_unit=fahrenheit&timeformat=unixtime&timezone=auto");
  Result r=open(response,now);
  if(trace.zone.isEmpty())trace.zone=Route.zone(response.optString("timezone",""));
  if(primary)r.status="NWS unavailable · Backup active";
  trace.add("Selected Open-Meteo");
  return r;
 }
 static boolean hold(int old,int next,long age,boolean changedProvider){
  if(!changedProvider||age<0||age>=900000L||old==next)return false;
  if(wet(old)&&wet(next))return next==12&&old!=12;
  return sky(old)&&sky(next)&&cloudCover(next)<cloudCover(old);
 }
 static int cloudCover(int mode){return mode==8?2:mode==7?1:0;}
 static boolean sky(int m){return m==6||m==7||m==8||m==11;}
 static boolean wet(int m){return m==1||m==12||m==17;}
}
