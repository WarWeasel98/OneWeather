package dev.oneweather.trial;
import android.content.*;
import android.os.Bundle;
import java.util.Locale;

final class Snapshot {
 static int special(String sky){
  String s=sky.toLowerCase(Locale.ROOT);
  int high=Engine.priority(s);
  if(high>=0)return high;
  if(s.contains(" and ")||s.contains(" with ")||s.contains("/")||s.contains(" & "))return Engine.classify(s,true);
  if(s.equals("breezy"))return 3;
  if(s.equals("ice")||s.contains("ice pellet"))return 13;
  return -1;
 }
 static String clock(Bundle b,String key){
  String s=b.getString(key,"");
  return s.length()<=64&&HeaderMeta.CLOCK.matcher(s).matches()?s:"";
 }
 static boolean save(Context c,Bundle b){
  if(b==null)return false;
  SharedPreferences p=c.getSharedPreferences("weather",0);
  long at=b.getLong("scanAt",0), now=System.currentTimeMillis();
  boolean fromDb=b.getString("diag","").startsWith("WeatherClock DB");
  boolean dbActive=p.getString("scanInfo","").startsWith("WeatherClock DB")&&!Reading.old(now,p.getLong("readAt",0));
  if(!fromDb&&dbActive)return false;
  String city=HeaderMeta.clean(b.getString("owCity",""));
  String prevCity=p.getString("readCity","");
  boolean cityChanged=!city.isEmpty()&&!prevCity.isEmpty()&&!city.equalsIgnoreCase(prevCity);
  if(at<=0||at>now||now-at>=1800000L||(!cityChanged&&at<Math.max(p.getLong("scanAt",0),p.getLong("readAt",0))))return false;
  String label=b.getString("sky",""), temp=b.getString("temp","");
  boolean ok=Reading.sky.matcher(label).matches()&&Reading.temp.matcher(temp).matches()
    &&Conditions.samsung(label).mode>=0;
  if(at==p.getLong("scanAt",0)&&!cityChanged&&(!ok||at==p.getLong("readAt",0)))return ok&&at==p.getLong("readAt",0);
  SharedPreferences.Editor e=p.edit().putLong("scanAt",at).putString("scanInfo",b.getString("diag","No match"));
  if(ok){
   double wk=b.getDouble("owWindKph",-1.0);
   e.putLong("readAt",at).putString("readSky",label).putString("readTemp",temp)
    .putString("readCity",city).putString("readArea",FeedStatus.area(p))
    .putFloat("readWindKph",(wk>=0.0&&wk<600.0)?(float)wk:-1f)
    .putString("readObserved",clock(b,"owObserved")).putString("readUpdated",clock(b,"owUpdated"));
   if(cityChanged&&wk<0.0)e.remove("readWindKph");
  }
  // A partial read changes only scan diagnostics, never the original expiration.
  e.apply();
  FeedAudit.add(p,"Samsung "+(ok?"matched":"incomplete")+" · "+FeedStatus.summary(p));
  if(ok)Feed.remember(p,false);
  if(Sync.source(p)==1)Sync.apply(c);
  return ok;
 }
}
