package dev.oneweather.trial;
import android.content.SharedPreferences;
final class FeedStatus {
 static String area(SharedPreferences p){
  return p.getString("city","")+"|"+p.getString("coords","");
 }
 static int match(SharedPreferences p){
  return HeaderMeta.compare(p.getString("readCity",""),p.getString("city",""));
 }
 static String blocked(SharedPreferences p,long now){
  long at=p.getLong("readAt",0);
  if(at==0)return p.getLong("scanAt",0)>0?"Incomplete Samsung scan, no usable reading":"No Samsung scan yet";
  if(Reading.old(now,at))return at>now?"Samsung scan clock invalid":"Samsung scan expired after 30 min";
  if(match(p)<0)return "Samsung city differs from selected area";
  if(match(p)==0&&p.getBoolean("follow",false)&&!area(p).equals(p.getString("readArea","")))return "Automatic area changed or unknown at scan";
  int current=Conditions.samsung(p.getString("readSky","")).mode;
  int net=p.getInt("netMode",-1);
  long report=p.getLong("netAt",0);
  if(Engine.wet(current)&&report>at&&report<=now&&net>=0&&!FeedAge.precip(net))return "Newer network observation reports no precipitation";
  if(current<0)return "Unsupported Samsung condition";
  return "";
 }
 static long remaining(SharedPreferences p){
  long now=System.currentTimeMillis();
  if(Sync.source(p)==1&&(p.getString("coords","").isEmpty()||blocked(p,now).isEmpty())){
   long at=p.getLong("readAt",0);
   return Reading.old(now,at)?0:at+1800000L-now;
  }
  return FeedAge.left(now,p.getLong("netAt",0),p.getInt("netMode",-1));
 }
 static String preferred(SharedPreferences p){
  int s=Sync.source(p);
  return s==0?"Manual":s==1?"Samsung":Update.primary(p)?"NWS":"Open-Meteo";
 }
 static String active(SharedPreferences p){
  if(Sync.source(p)==0)return "Manual";
  if(Sync.source(p)==1&&blocked(p,System.currentTimeMillis()).isEmpty())return "Samsung";
  if(p.getString("coords","").isEmpty()||p.getLong("netAt",0)<=0)return "Waiting";
  if(remaining(p)==0)return "None (network reading expired)";
  return p.getString("provider","Network");
 }
 static String summary(SharedPreferences p){
  String want=preferred(p),using=active(p);
  String result="Preferred · "+want+"\nActive · "+using;
  if(want.equals("Manual"))return result;
  if(want.equals("Samsung")){
   String why=blocked(p,System.currentTimeMillis());
   if(!why.isEmpty())result+="\n"+why;
   else if(p.getLong("scanAt",0)>p.getLong("readAt",0))result+="\nIncomplete scan · kept prior reading";
   if(match(p)==0&&p.getLong("readAt",0)>0)result+="\nSamsung city unverified";
  }
  if(using.equals("Open-Meteo")&&Update.primary(p))result+="\n"+p.getString("owFallback","NWS unavailable, see refresh attempts");
  if(!using.equals("Samsung")&&!using.equals("Manual")&&p.getString("netStatus","").startsWith("Refresh failed"))result+="\n"+p.getString("netStatus","");
  return result;
 }
 static String display(String value){return value.isEmpty()?"Unknown":value;}
 static String details(SharedPreferences p){
  int n=match(p);
  long t=p.getLong("readAt",0);
  return "Last valid scan · "+Logs.time(t)+"\nExpires · "+Logs.time(t>0?t+1800000:0)
    +"\nObserved (Samsung) · "+display(p.getString("readObserved",""))
    +"\nUpdated (Samsung) · "+display(p.getString("readUpdated",""))
    +"\nSamsung city · "+display(p.getString("readCity",""))
    +"\n"+(p.getBoolean("follow",false)?"Automatic":"Fixed")+" area · "+display(p.getString("city",""))
    +"\nCity comparison · "+(n<0?"Mismatch":n>0?"City name matches":"Unverified");
 }
}
