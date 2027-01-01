package dev.oneweather.trial;
import android.content.*;
import java.util.Calendar;
final class Feed {
 static String schedule(SharedPreferences p){
  return p.getInt("customSky",0)==1?"@"+p.getInt("sunStart",360)+","+p.getInt("moonStart",1080):p.getString("coords","");
 }
 static int profile(SharedPreferences p,int source){
  if(source==2)return p.getInt("windProfile",0);
  if(source!=1)return 0;
  double kph=p.getFloat("readWindKph",-1f);
  int mode=samsung(p).mode;
  int base=WindProfile.select(mode,p.getString("readSky",""),kph>=0?kph:0,0);
  boolean netFresh=FeedAge.left(System.currentTimeMillis(),p.getLong("netAt",0),p.getInt("netMode",-1))>0&&FeedStatus.match(p)>0;
  if(netFresh&&(WindProfile.eligible(mode)||mode==3)){
   int netProf=p.getInt("windProfile",0);
   if(kph>=0)base|=(netProf&WindProfile.GUST);
   else base=(base&3)==0?netProf:(base|(netProf&WindProfile.GUST));
  }
  return base;
 }
 static void daylight(Intent i,SharedPreferences p){i.putExtra("owWind",profile(p,effective(p)));i.putExtra("owSchedule",schedule(p));i.putExtra("owSaver",p.getInt("owSaver",0));}
 static void wake(Context c){Update.schedule(c);}
 static boolean city(SharedPreferences p){return !p.getString("coords","").isEmpty();}
 // Keep the selected source intact. Only the job and data lookup use these routes.
 static int network(SharedPreferences p){
  int s=Sync.source(p);return s==1&&city(p)?2:s;
 }
 static int effective(SharedPreferences p){
  int s=Sync.source(p);
  if(s!=1||!city(p))return s;
  return FeedStatus.blocked(p,System.currentTimeMillis()).isEmpty()?1:2;
 }
 static void prepare(Main a){
  SharedPreferences p=a.prefs;
  if(Sync.source(p)!=1||!city(p))return;
  Update.foreground(a);
 }
 static String sky(String label,int hour){
  if("clear".equalsIgnoreCase(label)&&hour>=6&&hour<18)return "Sunny";
  return label;
 }
 static Conditions samsung(SharedPreferences p){
  Calendar cal=Calendar.getInstance();cal.setTimeInMillis(p.getLong("readAt",0));
  return Conditions.samsung(sky(p.getString("readSky",""),cal.get(Calendar.HOUR_OF_DAY)));
 }
 // Rows are stored newest first. Compare old metric and new mph rows as displayed.
 static String history(String rows){
  java.util.HashSet<String> seen=new java.util.HashSet<>();
  StringBuilder out=new StringBuilder();
  for(String row:Engine.displayWind(rows).split("\n")){
   if(row.isEmpty())continue;
   int arrow=row.lastIndexOf(" → ");
   if(!seen.add(arrow<0?row:row.substring(0,arrow)))continue;
   if(out.length()>0)out.append('\n');
   out.append(row);
   if(seen.size()==16)break;
  }
  return out.toString();
 }
 static void remember(SharedPreferences p,boolean net){
  String key=net?"netAt":"readAt";
  long time=p.getLong(key,0);if(time<=0)return;
  int m=net?p.getInt("netMode",-1):samsung(p).mode;
  String effect=m>=0&&m<Weather.NAMES.length?Weather.NAMES[m]:"Unknown";
  String wind=WindProfile.describe(profile(p,net?2:1));
  if(!wind.isEmpty()&&WindProfile.eligible(m))effect+=" + "+wind;
  String desc=net?p.getString("provider","Open-Meteo")+" "+p.getString("station","")+" · "+p.getString("city","")+" · "+p.getString("rawLabel","WMO "+p.getInt("code",-1))+" · "+p.getString("netTemp","")+" · "+p.getString("wind",""):
     "Samsung · "+p.getString("readSky","")+" "+p.getString("readTemp","");
  String stamp=Logs.time(time);
  String identity=stamp+" · "+desc+" → ";
  String line=identity+effect;
  String last=Engine.displayWind(p.getString(key+"Entry",""));
  if(line.equals(last))return;
  long prior=p.getLong("samsungLogged",0);
  if(!net&&time>=prior&&time-prior<60000L&&last.endsWith(" · "+desc+" → "+effect))return;
  String rows=history(line+"\n"+p.getString("history",""));
  if(!net)p.edit().putLong("samsungLogged",time).apply();
  p.edit().putString(key+"Entry",line).putString("history",rows).apply();
 }
}
