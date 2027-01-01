package dev.oneweather.trial;
import android.app.*;
import android.content.*;
import android.widget.*;
import java.util.*;
import java.text.*;
import org.json.JSONObject;
final class Logs {
 static final ArrayDeque<String> events=new ArrayDeque<>();
 static String time(long t){return t<=0?"None":new SimpleDateFormat("MMM d HH:mm:ss z",Locale.US).format(new Date(t));}
 static void home(String msg){
  if(!events.isEmpty()&&events.getLast().endsWith("\n"+msg))events.removeLast();
  if(events.size()>=10)events.removeFirst();
  events.addLast(time(System.currentTimeMillis())+"\n"+msg);
 }
 static void raw(SharedPreferences.Editor e,JSONObject o){
  String wind=Engine.mph(o.optDouble("wind_speed_10m"));
  double peak=o.optDouble("wind_gusts_10m");
  if(peak>=0&&peak<600)wind+=" · Gusts "+Engine.mph(peak);
  e.putLong("fetchedAt",System.currentTimeMillis()).putInt("code",o.optInt("weather_code")).putString("wind",wind).putInt("day",o.optInt("is_day"));
  e.putString("lastRaw",wind+" · "+"WMO "+o.optInt("weather_code")+" · "+o.optDouble("temperature_2m")+"°F · "+o.optDouble("precipitation")+" mm / "+o.optInt("interval")+" s\nModel "+time(o.optLong("time")*1000)+"\nFetched "+time(System.currentTimeMillis()));
 }
 static String widgets(Activity a){
  try{
   int n=android.appwidget.AppWidgetManager.getInstance(a).getInstalledProvidersForPackage("com.sec.android.daemonapp",android.os.Process.myUserHandle()).size();
   return n+" visible Samsung widget providers · metadata only";
  }catch(RuntimeException ignored){return "Widget listing unavailable";}
 }
 static String report(Activity a){
  SharedPreferences p=a.getSharedPreferences("weather",0);
  StringBuilder b=new StringBuilder("LAST NETWORK RESPONSE · "+p.getString("provider","Open-Meteo")+"\n"+p.getString("city","")+"\n").append(p.getString("lastRaw","Refresh to capture raw values")).append("\n").append(p.getString("netStatus","")).append("\n\nLOCATION CHECK\n").append(Travel.diagnostics(p)).append("\n\nREFRESH ATTEMPTS · OLDEST FIRST\n").append(p.getString("attempts","No attempts yet")).append("\n\nSAMSUNG SNAPSHOT\n").append(time(p.getLong("readAt",0))).append(" · ").append(p.getString("readSky","")).append("\nLast scan ").append(time(p.getLong("scanAt",0))).append(" · ").append(p.getString("scanInfo","")).append("\n\nHOME · THIS SESSION\nTap Check Home after viewing effects. CPU covers effect drawing. GPU and missed deadlines cover the Home window.\n");
  String cadence=Update.enabled(p)?Plan.minutes(Update.awake(a),Update.mode(p))+" min target · next job "+time(p.getLong("nextWeather",0)):"Off";
  b.insert(0,"ADAPTIVE REFRESH · 1.1.13\n"+cadence+"\nBattery saver · "+(p.getInt("owSaver",0)==1?"On":"Off")+(p.getBoolean("scheduleError",false)?"\nScheduling failed":"")+"\n\n");
  int mask=p.getInt("owHidden",0);
  b.insert(0,"EFFECTS · "+(HomePulseRules.on(mask,20)?"On":"Paused")+" · "+(18-Integer.bitCount(mask&HomePulseRules.ALL))+"/18 enabled\nHome "+(HomePulseRules.on(mask,18)?"on":"off")+" · App drawer "+(HomePulseRules.on(mask,19)?"on":"off")+"\n\n");
  b.insert(0,"WEATHER SOURCES\n"+FeedStatus.summary(p)+"\n"+FeedStatus.details(p)+"\n"+widgets(a)+"\n\n");
  Iterator<String> it=events.iterator();while(it.hasNext())b.append("\n").append(it.next()).append("\n");
  List<String> rows=Arrays.asList(Feed.history(p.getString("history","No readings yet")).split("\n"));
  Collections.reverse(rows);
  b.append("\nREADING HISTORY · OLDEST FIRST\n").append(String.join("\n",rows)).append("\n");
  b.append("\nREFRESH TIMELINE · 48 HOURS · NEWEST FIRST\n").append(FeedAudit.report(p)).append("\n");
  b.append("\nONEWEATHER CRASHES & ANRs\n");
  try{
   int count=0;
   List<ApplicationExitInfo> exits=new ArrayList<>(a.getSystemService(ActivityManager.class).getHistoricalProcessExitReasons(null,0,16));
   Collections.reverse(exits);
   for(ApplicationExitInfo x:exits){
    int r=x.getReason();
    if(r==4||r==5||r==6){count++;b.append(time(x.getTimestamp())).append(r==6?" · ANR":r==4?" · Crash":" · Native crash").append("\n").append(x.getDescription()).append("\n");}
   }
   if(count==0)b.append("None in recent process exits.");
  }catch(RuntimeException e){b.append("Exit history unavailable.");}
  return Engine.displayWind(b.toString());
 }
 static void open(Activity a){
   String text=report(a);
   ScrollView scroll=new ScrollView(a);
   scroll.setVerticalScrollBarEnabled(true);scroll.setScrollbarFadingEnabled(false);
   TextView body=new TextView(a);body.setTextSize(14);body.setTextColor(0xffdef5ee);
   int pad=Math.round(20*a.getResources().getDisplayMetrics().density);
   body.setPadding(pad,pad,pad,pad);body.setText(text);
   scroll.addView(body,new ScrollView.LayoutParams(-1,-2));
   new AlertDialog.Builder(a).setTitle("Logs & crashes").setView(scroll)
    .setPositiveButton("Close",null).setNeutralButton("Copy report",(dialog,which)->{
     a.getSystemService(ClipboardManager.class).setPrimaryClip(ClipData.newPlainText("OneWeather",text));
    }).show();
 }
}
