package dev.oneweather.trial;
import android.content.SharedPreferences;

final class FeedAudit {
 static String keep(String rows,long now,String entry){
  long cutoff=now-172800000L;
  StringBuilder b=new StringBuilder();
  if(!entry.isEmpty())b.append(now).append('|').append(entry.replace('\n',' ')).append('\n');
  int count=entry.isEmpty()?0:1;
  for(String line:rows.split("\n")){
   if(count>=1600||b.length()>220000)break;
   int i=line.indexOf('|');if(i<1)continue;
   try{
    long stamp=Long.parseLong(line.substring(0,i));
    if(stamp>=cutoff&&stamp<=now){b.append(line).append('\n');count++;}
   }catch(NumberFormatException ignored){}
  }
  return b.toString();
 }
 static synchronized void add(SharedPreferences p,String msg){
  long now=System.currentTimeMillis();
  p.edit().putString("owTrail",keep(p.getString("owTrail",""),now,msg)).apply();
 }
 static String report(SharedPreferences p){
  String rows=keep(p.getString("owTrail",""),System.currentTimeMillis(),"");
  if(rows.isEmpty())return "Awaiting first check";
  StringBuilder b=new StringBuilder();
  for(String line:rows.split("\n")){
   int k=line.indexOf('|');
   b.append(Logs.time(Long.parseLong(line.substring(0,k)))).append(" · ").append(line.substring(k+1)).append('\n');
  }
  return b.toString();
 }
}
