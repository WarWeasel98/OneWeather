package dev.oneweather.trial;
import java.nio.file.*;
import java.time.*;
import java.util.*;
import org.json.*;
class SharedPreferences extends HashMap<String,Object>{
 static class Editor extends SharedPreferences { Editor putFloat(String k,float v){put(k,v);return this;} Editor putString(String k,String v){put(k,v);return this;} Editor putLong(String k,long v){put(k,v);return this;}}
 int getInt(String k,int d){return (int)getOrDefault(k,d);}
 boolean getBoolean(String k,boolean d){return (boolean)getOrDefault(k,d);}
 long getLong(String k,long d){return (long)getOrDefault(k,d);}
 String getString(String k,String d){return (String)getOrDefault(k,d);}
 Editor edit(){return (Editor)this;}
 SharedPreferences putString(String k,String v){put(k,v);return this;}
 SharedPreferences putBoolean(String k,boolean v){put(k,v);return this;}
 SharedPreferences putLong(String k,long v){put(k,v);return this;}
 SharedPreferences putInt(String k,int v){put(k,v);return this;}
 SharedPreferences remove(String k){super.remove(k);return this;}
 void apply(){}
}
class Bundle extends SharedPreferences {double getDouble(String k,double d){return ((Number)getOrDefault(k,d)).doubleValue();}}
class Context {SharedPreferences prefs=new SharedPreferences.Editor();SharedPreferences getSharedPreferences(String s,int i){return prefs;}}
class Sync {static int source(SharedPreferences p){return 1;}static void apply(Context c){}}
class Feed {static void remember(SharedPreferences p,boolean net){}}
class Logs {static String time(long t){return ""+t;}static void raw(SharedPreferences.Editor e,JSONObject o){}}
class Conditions {
 int mode;
 static Conditions samsung(String s){Conditions c=new Conditions();c.mode=Engine.classify(s,true);return c;}
 static Conditions wmo(int i,boolean d,double w,double r){Conditions c=new Conditions();c.mode=i==63?1:i==2?(w>=32?3:7):i==3?(w>=32?3:8):-1;return c;}
}
class Test{
 static void staleReplay(String coords,JSONObject model)throws Exception{
  long clock=Instant.parse("2026-12-28T19:36:52Z").toEpochMilli();
  String ids="KLAW:10943,KDUC:49890";
  String batch=Engine.AWC+"KLAW,KDUC&format=json&hours=2";
  String history=Files.readString(Path.of("tests/metar"));
  JSONObject backup=new JSONObject(model.toString());
  backup.getJSONObject("current").put("time",clock/1000);
  List<String> requests=new ArrayList<>();
  Engine.Client client=url->{
   requests.add(url);
   if(url.equals(batch))return Engine.decode(url,history);
   if(url.endsWith("KLAW/observations/latest"))return read("KLAWlatest");
   if(url.endsWith("KDUC/observations/latest"))return read("KDUClatest");
   throw new AssertionError(url);
  };
  Engine.Trace log=new Engine.Trace();
  Engine.Result chosen=Engine.load(client,coords,true,ids,clock,log);
  System.out.println("Lawton 13:36:52 replay\n"+log.log);
  assert requests.size()==3&&chosen.station.equals("KLAW")&&chosen.distance.equals("6.8 mi");
  assert chosen.at==Instant.parse("2026-12-28T18:53:00Z").toEpochMilli();
  assert Engine.mph(32).equals("20 mph") && Engine.mph(33).equals("21 mph");
  assert Engine.mph(0).equals("0 mph") && Engine.mph(Double.NaN).equals("Unavailable");
  assert Engine.displayWind("32 km/h · 20 km/h · 6.8 mi · 20 mph").equals("20 mph · 12 mph · 6.8 mi · 20 mph");
  assert chosen.wind.equals("13 mph · Gusts 22 mph")&&chosen.profile==0&&Math.round(chosen.fahrenheit)==55&&chosen.mode==6;
  assert chosen.status.contains("METAR")&&log.log.toString().contains("103 min old");
  assert Engine.load(client,coords,true,ids,clock+180000).station.equals("KDUC");
  JSONObject row=new JSONArray(history).getJSONObject(0);
  assert Engine.metarLabel(new JSONObject().put("wxString","-TSRA GR")).contains("Thunderstorm");
  assert Engine.classify(Engine.metarLabel(new JSONObject().put("wxString","TSRA +FC")),true)==5;
  assert Engine.classify(Engine.metarLabel(new JSONObject().put("wxString","-FZRA")),true)==16;
  for(String data:new String[]{"[]","broken","{}", "["+new JSONObject(row.toString()).put("icaoId","KXYZ")+"]",
    "["+new JSONObject(row.toString()).put("obsTime",clock/1000-3600)+"]",
    "["+new JSONObject(row.toString()).put("obsTime",clock/1000+121)+"]",
    "["+new JSONObject(row.toString()).put("temp",JSONObject.NULL)+"]",
    "["+new JSONObject(row.toString()).put("wxString","ZZ")+"]","timeout"}){
   Engine.Client missing=url->{
    if(url.equals(batch)){
     if(data.equals("timeout"))throw new java.net.SocketTimeoutException();
     return Engine.decode(url,data);
    }
    if(url.startsWith(Engine.ROOT))return client.fetch(url);
    if(url.startsWith("https://api.open-meteo.com/"))return backup;
    throw new AssertionError(url);
   };
   assert Engine.load(missing,coords,true,ids,clock).provider.equals("Open-Meteo"):data;
  }
  assert Engine.load(url->{
   if(url.contains("/KDUC/"))throw new java.io.IOException("HTTP 429");
   if(url.startsWith(Engine.AWC))throw new AssertionError("retry after throttle");
   return url.startsWith(Engine.ROOT)?client.fetch(url):backup;
  },coords,true,ids,clock).provider.equals("Open-Meteo");
  System.out.println("METAR history, station choice, validation, throttle and fallback passed");
 }

 static JSONObject read(String file)throws Exception{return new JSONObject(Files.readString(Path.of("tests",file)));}
 public static void main(String[] args)throws Exception{
  String coords="34.61&longitude=-98.39";
  JSONObject live=read("latest"),obs=live.getJSONObject("properties");
  long now=OffsetDateTime.parse(obs.getString("timestamp")).toInstant().toEpochMilli()+600000;
  JSONObject model=new JSONObject().put("current",new JSONObject().put("time",now/1000).put("weather_code",63)
    .put("interval",900).put("temperature_2m",61).put("wind_speed_10m",25).put("precipitation",0.7).put("is_day",0));
  staleReplay(coords,model);
  for(int m:new int[]{6,7,8,11}){
   for(int n:new int[]{0,14,15,19,20,29,30,60}){
    int level=n>=30?3:n>=20?2:n>=15?1:0;
    assert WindProfile.select(m,"Clear",n*1.609344,0)==level;
    assert WindProfile.select(m,"Clear",n*1.609344,30*1.609344)==level+4;
   }
   assert WindProfile.select(m,"Cloudy and Windy",0,Double.NaN)==1;
   assert WindProfile.select(m,"Cloudy",0,29*1.609344)==0;
   assert WindProfile.select(m,"Clear",0,30*1.609344)==4;
  }
  for(String label:new String[]{"Rain","Snow","Showers","Hail","Blizzard","Thunderstorm","Tornado","Fog","Drizzle","Freezing Rain","Sleet","Dust","Haze"}){
   int m=Engine.classify(label+" and Windy",true);
   assert m>=0&&WindProfile.select(m,label+" and Windy",90,135)==0:label;
  }
  JSONObject gustData=new JSONObject(live.toString());
  JSONObject gustObs=gustData.getJSONObject("properties");
  gustObs.put("stationId","KLAW").put("textDescription","Partly Cloudy and Windy")
    .put("windSpeed",new JSONObject().put("value",10).put("unitCode","wmoUnit:m_s-1"))
    .put("windGust",new JSONObject().put("value",60).put("unitCode","wmoUnit:km_h-1"));
  Engine.Result windy=Engine.nws(gustData,"KLAW",coords,now);
  assert windy.mode==7&&windy.profile==6&&windy.wind.equals("22 mph · Gusts 37 mph");
  gustObs.getJSONObject("windGust").put("qualityControl","X");
  assert Engine.nws(gustData,"KLAW",coords,now).profile==2;
  JSONObject om=new JSONObject(model.toString());
  JSONObject current=om.getJSONObject("current").put("wind_speed_10m",55).put("wind_gusts_10m",85);
  assert Engine.open(om,now).profile==0;
  current.put("precipitation",0);
  for(int code:new int[]{2,3}){
   current.put("weather_code",code);
   Engine.Result cloud=Engine.open(om,now);
   assert cloud.mode==code+5&&cloud.profile==7;
  }
  current.remove("wind_gusts_10m");
  assert Engine.open(om,now).profile==3;
  System.out.println("Wind levels, explicit wind, NWS and model gusts, exclusions and missing data passed");
  Engine.Client api=url->{
   if(url.startsWith(Engine.AWC))return Engine.decode(url,"[]");
   if(url.equals(Engine.ROOT+"points/34.61,-98.39"))return read("point");
   if(url.endsWith("OUN/65,56/stations"))return read("stations");
   if(url.equals(Engine.ROOT+"stations/KLAW/observations/latest"))return live;
   if(url.startsWith("https://api.open-meteo.com/"))return model;
   throw new AssertionError(url);
  };
  JSONObject mock=new JSONObject(live.toString());
  JSONObject props=mock.getJSONObject("properties");
  props.put("stationId","KDUC").put("station",Engine.ROOT+"stations/KDUC");
  Engine.Client diagnostic=url->url.startsWith(Engine.ROOT)?mock:model;
  String[] expectedReason={"Missing NWS","Null NWS","Blank NWS","Invalid NWS","Unrecognized NWS condition · “Mystery Sky” · 10 min old"};
  Object[] descriptions={null,JSONObject.NULL,"  ",42,"Mystery\n\u202eSky"};
  for(int i=0;i<expectedReason.length;i++){
   props.put("textDescription",descriptions[i]);
   Engine.Trace trace=new Engine.Trace();
   Engine.Result result=Engine.load(diagnostic,coords,true,"KDUC:49890",now,trace);
   String history=trace.log.toString();
   assert history.contains("KDUC 31.0 mi · "+expectedReason[i]):history;
   assert result.wind.equals("16 mph")&&result.provider.equals("Open-Meteo")&&history.contains("Selected Open-Meteo");
   if(i==4)System.out.println(history);
  }
  assert Engine.excerpt("🌦".repeat(121)).equals("🌦".repeat(120)+"…");
  props.put("textDescription","Clear");
  assert Engine.load(diagnostic,coords,true,"KDUC:49890",now).mode==6;
  JSONObject unknownModel=new JSONObject(model.toString());
  unknownModel.getJSONObject("current").put("weather_code",999);
  try{Engine.open(unknownModel,now);throw new AssertionError();}
  catch(java.io.IOException e){assert Engine.reason(e).contains("WMO 999");}
  Engine.Result r=Engine.load(api,coords,true,"",now);
  assert r.station.equals("KLAW")&&Math.round(r.fahrenheit)==25&&r.mode==6:r.label;
  SharedPreferences p=new SharedPreferences.Editor();
  p.putString("city","Lawton · Oklahoma US");assert Update.primary(p);
  p.putBoolean("openOnly",true);assert !Update.primary(p);
  p.putBoolean("openOnly",false).putString("city","Graf · Bavaria DE");assert !Update.primary(p);
  Update.commit(p,r,coords,true,true,now);
  assert p.getString("stationId","").equals("KLAW");
  Engine.Result backup=Engine.load(url->{if(url.contains("weather.gov"))throw new java.io.IOException();return model;},coords,true,"KLAW",now);
  assert backup.mode==1&&backup.provider.equals("Open-Meteo");
  Update.commit(p,backup,coords,false,true,now);assert p.getInt("netMode",-1)==1;
  Update.commit(p,null,coords,false,true,now);assert p.getInt("netMode",-1)==1&&p.getString("netStatus","").contains("failed");
  Update.commit(p,Engine.load(api,coords,true,"",now),coords,true,true,now);
  assert p.getString("provider","").equals("NWS");
  Update.clearCity(p.edit());assert !p.containsKey("stationId")&&!p.containsKey("lastRaw")&&!p.containsKey("provider");
  assert Engine.load(api,coords,false,"",now).mode==1;
  try{Engine.load(api,coords,true,"KLAW",now+3200000);throw new AssertionError("old model rain");}catch(Engine.Stale expected){}
  assert Engine.open(model,now+2699000).mode==1;
  for(int event:new int[]{0,1,4,5,12,13,14,15,16,17}){
   assert FeedAge.left(now+2699999,now,event)==1;
   assert FeedAge.left(now+2700000,now,event)==0;
   assert FeedAge.left(now+3600000,now,event)==0;
  }
  JSONObject rainFixture=new JSONObject(live.toString());
  rainFixture.getJSONObject("properties").put("textDescription","Rain");
  assert Engine.nws(rainFixture,"KLAW",coords,now).mode==1;
  try{Engine.nws(rainFixture,"KLAW",coords,now+2100000);throw new AssertionError("old station rain");}catch(Engine.Stale expected){}
  SharedPreferences change=new SharedPreferences.Editor();
  change.putString("coords",coords);
  Update.commit(change,backup,coords,false,true,now);
  assert change.getInt("netMode",-1)==1;
  Engine.Result sunny=Engine.load(api,coords,true,"",now);sunny.at=now+60000;
  Update.commit(change,sunny,coords,false,true,now+60000);
  assert change.getInt("netMode",-1)==6;
  Update.commit(change,backup,coords,false,true,now+120000);
  assert change.getInt("netMode",-1)==6;
  System.out.println("Rain expiry, stale station and model, newer clear and delayed rain replay passed");
  String de="39.15817&longitude=-75.52437";
  String candidates=Engine.stations(url->url.endsWith("stations")?read("dover"):read("point"),de);
  assert candidates.startsWith("KDOV:")&&candidates.contains(",KMIV:")&&candidates.split(",").length==2:candidates;
  JSONObject kdov=read("kdov");
  JSONObject dp=kdov.getJSONObject("properties");
  long epoch=OffsetDateTime.parse(dp.getString("timestamp")).toInstant().toEpochMilli();
  int[] calls={0};
  Engine.Client delaware=url->{
   calls[0]++;
   if(url.contains("/KDOV/"))return kdov;
   if(url.contains("/KMIV/")){
    JSONObject alt=read("kdov");
    alt.getJSONObject("properties").put("stationId","KMIV").put("station",Engine.ROOT+"stations/KMIV")
      .put("timestamp",Instant.ofEpochMilli(epoch+3400000).toString());
    return alt;
   }
   throw new AssertionError(url);
  };
  Engine.Trace log=new Engine.Trace();
  assert Engine.load(delaware,de,true,candidates,epoch+1200000,log).station.equals("KDOV")&&calls[0]==1;
  log=new Engine.Trace();
  Engine.Result alternate=Engine.load(delaware,de,true,candidates,epoch+3720000,log);
  assert calls[0]==3&&alternate.station.equals("KMIV")&&log.log.toString().contains("Stale · 62 min");
  System.out.println("Dover simulation\n"+log.log);
  assert Engine.load(delaware,de,true,candidates,epoch+3500000).station.equals("KMIV");
  assert Engine.load(delaware,de,true,candidates,epoch+3600000).station.equals("KMIV");
  assert Engine.load(url->{if(url.contains("/KDOV/"))throw new java.net.SocketTimeoutException();return delaware.fetch(url);},de,true,candidates,epoch+3600000).station.equals("KMIV");
  Engine.Trace failed=new Engine.Trace();
  Engine.Result fallback=Engine.load(url->{if(url.contains("weather.gov"))throw new java.io.IOException("HTTP 503");return model;},de,true,candidates,now,failed);
  assert fallback.mode==1&&failed.log.toString().contains("KMIV")&&failed.log.toString().contains("HTTP 503");
  int[] throttled={0};
  Engine.load(url->{if(url.contains("weather.gov")){throttled[0]++;throw new java.io.IOException("HTTP 429");}return model;},de,true,candidates,now);
  assert throttled[0]==1;
  assert Engine.load(delaware,de,true,candidates,epoch+1000).station.equals("KDOV");
  obs.put("textDescription","Thunderstorm with Rain");assert Engine.load(api,coords,true,"KLAW",now).mode==4;
  obs.put("textDescription","");assert Engine.load(api,coords,true,"KLAW",now).mode==1;
  obs.put("textDescription","Rain").getJSONObject("temperature").put("value",JSONObject.NULL);
  assert Engine.load(api,coords,true,"KLAW",now).mode==1;
  assert !Engine.hold(6,7,5000,true)&&Engine.hold(7,6,5000,true)&&!Engine.hold(6,7,900001,true)&&!Engine.hold(1,4,100,true);
  assert !Engine.hold(12,1,5000,true)&&!Engine.hold(12,17,5000,true);
  assert Engine.hold(1,12,5000,true)&&!Engine.hold(1,12,900000,true);
  for(int i=0;i<18;i++)for(int severe:new int[]{4,5,15})assert !Engine.hold(i,severe,100,true);
  assert Preset.level(12)==1;
  assert Route.moved(coords,de)&&!Route.moved(coords,Route.coords(34.611,-98.398));
  assert Route.usable(20000,500)&&!Route.usable(601000,500)&&!Route.usable(1000,20000);
  assert Route.zone("America/New_York").length()>0&&Route.zone("bad zone").isEmpty();
  long summer=Instant.parse("2026-06-01T17:00:00Z").toEpochMilli();
  assert Route.clock(summer,"America/New_York").equals("13:00")&&Route.clock(summer,"America/Chicago").equals("12:00");
  assert Route.clock(Instant.parse("2026-12-01T17:00:00Z").toEpochMilli(),"America/New_York").equals("12:00");
  assert Route.label(Solar.at(de,summer),"America/New_York").startsWith("Sunrise");
  Engine.Trace tx=new Engine.Trace();
  Engine.stations(api,coords,tx);assert tx.zone.equals("America/Chicago"):tx.zone;
  SharedPreferences test=new SharedPreferences.Editor();
  test.putInt("netMode",12).putLong("effectSince",now-120000L).putString("provider","Open-Meteo").putLong("netAt",now-5000);
  Engine.Result rainy=new Engine.Result();rainy.provider="NWS";rainy.at=now-960000;rainy.mode=1;rainy.station="KMIV";rainy.label="Rain and Fog/Mist";
  Update.commit(test,rainy,de,true,true,now);
  assert test.getInt("netMode",-1)==1&&!test.getBoolean("held",true);
  Engine.Result weaker=new Engine.Result();weaker.provider="Open-Meteo";weaker.at=now;weaker.mode=12;weaker.label="WMO 53";
  Update.commit(test,weaker,de,false,true,now+1000);
  assert test.getInt("netMode",-1)==1&&test.getBoolean("held",false);
  rainy.mode=4;rainy.label="Thunderstorm";Update.commit(test,rainy,de,true,true,now+2000);
  assert test.getInt("netMode",-1)==4&&test.getInt("netLevel",-1)==2;
  model.put("timezone","Europe/Berlin");
  Engine.Trace euro=new Engine.Trace();Engine.load(api,"49&longitude=11",false,"",now,euro);
  assert euro.zone.equals("Europe/Berlin");
  System.out.println("Travel threshold, fix validation, time zones, DST and escalation passed");
  for(String s:new String[]{"Rain Shower","Rain Showers","Snow Shower","Freezing Rain","Thunderstorm","Dust Storm","Clear","Cloudy","Tornado","Ice Pellets"}){
   Reading a=new Reading();a.label("39°",220,true);a.label(s,350,false);assert a.ready()&&a.condition.equals(s):s;
  }
  String[] hazards={"Tornado","Blizzard","Hail","Thunderstorm","Dust Storm","Freezing Rain","Rain"};
  int[] order={5,15,14,4,2,16,1};
  for(int i=0;i<hazards.length;i++)for(int j=0;j<hazards.length;j++)if(i!=j){
   String mix=hazards[i]+" with "+hazards[j];
   int expected=order[Math.min(i,j)];
   JSONObject sample=new JSONObject(live.toString());
   sample.getJSONObject("properties").put("textDescription",mix).getJSONObject("temperature").put("value",12);
   Engine.Result mixed=Engine.nws(sample,"KLAW",coords,now);
   assert mixed.mode==expected&&mixed.label.equals(mix):mix;
   Reading scan=new Reading();scan.label("55°",220,true);scan.label(mix,350,false);
   assert scan.ready()&&Snapshot.special(scan.condition)==expected:mix;
   for(int old=0;old<18;old++){
    SharedPreferences prior=new SharedPreferences.Editor();
    prior.putInt("netMode",old).putLong("effectSince",now-1000).putString("provider","Open-Meteo").putLong("netAt",now-5000);
    Update.commit(prior,mixed,de,true,true,now);
    int outcome=Engine.wet(expected)&&!FeedAge.precip(old)?old:expected;
    assert prior.getInt("netMode",-1)==outcome:mix;
    if(outcome!=expected)assert prior.getString("netStatus","").equals("Older response ignored");
    else assert !prior.getBoolean("held",true);
    prior.putLong("netAt",mixed.at-1);
    Update.commit(prior,mixed,de,true,true,now);
    assert prior.getInt("netMode",-1)==expected:mix;
   }
  }
  for(String bad:new String[]{"Tornado Warning","Tornado Watch","No Tornado","Thunderstorm without Tornado","Tornado Possible","Tornado Drill","Tornado Warning Expired","Tornado Forecast","Chance of a tornado","Tornado in Vicinity"}){
   assert Engine.classify(bad,true)!=5:bad;
   Reading scan=new Reading();scan.label("55°",220,true);scan.label(bad,350,false);assert !scan.ready():bad;
  }
  assert Engine.classify("Thunderstorm with Heavy Rain and Tornado",true)==5;
  assert Engine.classify("Thunderstorm with Small Hail",true)==14;
  assert Engine.classify("Rain and Snow with Freezing Rain",true)==16;
  System.out.println("42 mixed pairs, 756 effect transitions, qualified descriptions and three-part observations passed");
  String[] names={"Snow","Rain","Blowing Dust","Windy","Thunderstorm","Tornado","Sunny","Partly Cloudy","Overcast","Fog","Haze","Clear","Drizzle","Sleet","Hail","Blizzard","Freezing Rain","Rain Shower"};
  for(int i=0;i<names.length;i++)assert Engine.classify(names[i],i!=11)==i:names[i];
  Reading a=new Reading();a.label("39°",200,true);assert !a.ready();a.label("Rain Shower",320,false);
  a.label("Sunny",320,false);assert !a.ready();
  Context c=new Context();Bundle b=new Bundle();long t=System.currentTimeMillis()-1000;
  b.putLong("scanAt",t).putString("temp","60°").putString("sky","Thunderstorm");assert Snapshot.save(c,b);
  Bundle partial=new Bundle();partial.putLong("scanAt",t+1).putString("temp","39°");
  assert !Snapshot.save(c,partial)&&c.prefs.getLong("readAt",0)==t&&c.prefs.getString("readSky","").equals("Thunderstorm");
  assert !Snapshot.save(c,b);partial.putLong("scanAt",t+2).putString("sky","Rain Shower");
  assert Snapshot.save(c,partial)&&c.prefs.getString("readTemp","").equals("39°");
  assert FeedStatus.blocked(c.prefs,t+2+1799999).isEmpty();
  assert FeedStatus.blocked(c.prefs,t+2+1800000).contains("expired");
  HeaderMeta md=new HeaderMeta();md.label("weather_city_name","Lawton");md.label("","Updated 9:41 AM");
  assert md.city.equals("Lawton")&&md.updated.equals("9:41 AM")&&md.observed.isEmpty();
  md.label("","Observed at 9:00 AM");assert md.observed.equals("9:00 AM");
  assert HeaderMeta.compare("Lawton, OK","Lawton · Oklahoma US")==1;
  assert HeaderMeta.compare("Lawton, TX","Lawton · Oklahoma US")==-1;
  assert HeaderMeta.compare("","Lawton · Oklahoma US")==0;
  c.prefs.putBoolean("follow",true).putString("city","Lawton · Oklahoma US").putString("coords","A");
  Bundle city=new Bundle();city.putString("owCity","Lawton").putLong("scanAt",t+3).putString("temp","51°").putString("sky","Clear");
  assert Snapshot.save(c,city)&&FeedStatus.active(c.prefs).equals("Samsung");
  c.prefs.putString("city","Oklahoma City · Oklahoma US").putString("coords","B").putLong("netAt",t).putInt("netMode",6).putString("provider","NWS");
  assert FeedStatus.active(c.prefs).equals("NWS")&&FeedStatus.summary(c.prefs).contains("differs");
  c.prefs.putString("city","Lawton · Oklahoma US").putString("readSky","Rain").putLong("netAt",t+600);
  assert FeedStatus.active(c.prefs).equals("NWS")&&FeedStatus.summary(c.prefs).contains("no precipitation");
  c.prefs.putLong("netAt",t-1);assert FeedStatus.active(c.prefs).equals("Samsung");
  String rows="";for(int i=0;i<201;i++)rows=FeedAudit.keep(rows,t+i*900000L,"job "+i);
  assert rows.split("\n").length==193&&rows.startsWith((t+200*900000L)+"|job 200");
  System.out.println("48h retention, partial scans, expiry, timestamp labels and Lawton to OKC fallback passed");
  System.out.println("Provider routing, Lawton NWS replay, failure, recovery, cache, offline, stability and Samsung cases passed");
 }
}
