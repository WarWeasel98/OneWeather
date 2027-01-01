package dev.oneweather.trial;
import android.app.job.*;
import android.content.*;
import android.os.Handler;
import android.os.Looper;
import java.io.*;
import java.net.*;
import java.util.*;
import org.json.JSONObject;

public final class Update extends JobService {
 static final int ID=150;
 static int seq;
 private JobParameters active;
 static SharedPreferences prefs(Context c){return c.getSharedPreferences("weather",0);}
 static int runningId=-1;
 static boolean awake(Context c){
  return c.getSystemService(android.os.PowerManager.class).isInteractive()
   &&!c.getSystemService(android.app.KeyguardManager.class).isKeyguardLocked();
 }
 static String state(Context c){
  return (c.getSystemService(android.os.PowerManager.class).isInteractive()?"Screen on":"Screen off")+
   (c.getSystemService(android.app.KeyguardManager.class).isKeyguardLocked()?" · locked":" · unlocked")+
   (c.getSystemService(android.os.PowerManager.class).isDeviceIdleMode()?" · idle":"");
 }
 static int mode(SharedPreferences p){
  return Feed.effective(p)==1?Feed.samsung(p).mode:p.getInt("netMode",-1);
 }
 static long target(Context c,SharedPreferences p,long now){
  boolean up=awake(c);
  int interval=Plan.minutes(up,mode(p));
  long due=Plan.due(now,p.getLong("fetchedAt",0),p.getLong("netAt",0),p.getLong("attemptAt",0),interval,up);
  return due;
 }
 static boolean enabled(SharedPreferences p){return Feed.network(p)==2&&Feed.city(p);}
 static void schedule(Context c){plan(c,0);}
 // Keep exactly one future job. Never replace a running job with its own successor.
 static void plan(Context c,long floor){
  SharedPreferences p=prefs(c);
  try{
   JobScheduler js=c.getSystemService(JobScheduler.class);
   if(!enabled(p)){
    js.cancel(ID);js.cancel(ID+1);
    p.edit().remove("nextWeather").remove("scheduleError").apply();return;
   }
   long now=System.currentTimeMillis(),due=Math.max(floor,target(c,p,now));
   if(!waiting.isEmpty()&&due<=now)due=now+Plan.MIN;
   int id=runningId==ID?ID+1:runningId==ID+1?ID:p.getInt("plannedJob",ID);
   JobInfo pending=js.getPendingJob(id);
   if(pending!=null&&!pending.isPeriodic()){
    long old=pending.getExtras().getLong("due",0);
    if(old==due||(old<=now&&due==now&&old>0)){
     if(p.getBoolean("scheduleError",false))p.edit().remove("scheduleError").apply();
     return;
    }
   }
   android.os.PersistableBundle extras=new android.os.PersistableBundle();
   extras.putLong("due",due);
   JobInfo info=new JobInfo.Builder(id,new ComponentName(c,Update.class))
     .setRequiredNetworkType(JobInfo.NETWORK_TYPE_ANY).setMinimumLatency(due-now)
     .setPersisted(true).setExtras(extras).build();
   if(js.schedule(info)!=JobScheduler.RESULT_SUCCESS)throw new IllegalStateException();
   p.edit().putLong("nextWeather",due).putInt("plannedJob",id).remove("scheduleError").apply();
   FeedAudit.add(p,"Scheduled "+Logs.time(due)+" · "+state(c));
  }catch(RuntimeException e){p.edit().putBoolean("scheduleError",true).apply();FeedAudit.add(p,"Schedule failed · "+e.getClass().getSimpleName());}
 }
 static void foreground(Context c){
  SharedPreferences p=prefs(c);
  if(!enabled(p))return;
  long now=System.currentTimeMillis();
  if(target(c,p,now)<=now){refresh(c,null);plan(c,now+Plan.MIN);return;}
  schedule(c);
 }
 // Coalesce repeated manual taps. Re-validate ages in Engine on every use.
 private static String recentUrl="";
 private static JSONObject recentReports;
 private static long recentUntil;
 static JSONObject get(String url)throws Exception{
  if(!url.startsWith(Engine.AWC))return request(url);
  synchronized(Update.class){
   long tick=android.os.SystemClock.elapsedRealtime();
   if(url.equals(recentUrl)&&tick<recentUntil){
    if(recentReports==null)throw new IOException("Aviation retry paused");
    return recentReports;
   }
   recentUrl=url;
   recentUntil=tick+60000L;
   recentReports=null;
   recentReports=request(url);
   return recentReports;
  }
 }
 private static JSONObject request(String url)throws Exception{
  boolean nws=url.startsWith(Engine.ROOT);
  HttpURLConnection h=(HttpURLConnection)URI.create(url).toURL().openConnection();
  h.setInstanceFollowRedirects(false);h.setConnectTimeout(5000);h.setReadTimeout(7000);
  h.setRequestProperty("User-Agent","OneWeather/1.1 (Android; dev.oneweather.trial)");
  h.setRequestProperty("Accept",nws?"application/geo+json":"application/json");
  try{
   if(h.getResponseCode()==204&&url.startsWith(Engine.AWC))return Engine.decode(url,"[]");
   if(h.getResponseCode()!=200)throw new IOException("HTTP "+h.getResponseCode());
   try(Reader in=new InputStreamReader(h.getInputStream(),"UTF-8")){
    StringBuilder b=new StringBuilder();char[] a=new char[4096];int n;
    while((n=in.read(a))!=-1){
     if(b.length()+n>(nws?1048576:131072))throw new IOException("Oversize weather data");
     b.append(a,0,n);
    }
    return Engine.decode(url,b.toString());
   }
  }finally{h.disconnect();}
 }
 static void clearCity(SharedPreferences.Editor e){
  for(String key:new String[]{"owFallback","attemptAt","requestKey","netAt","netMode","windProfile","netTemp","placeZone","candidates","attempts","distance","lastRaw","netStatus","wind","station","stationAt","stationId","stationCoords","fetchedAt","provider","rawLabel","held","effectSince","code","day","netLevel","netAtEntry"})e.remove(key);
 }
 static boolean primary(SharedPreferences p){
  return p.getString("city","").endsWith(" US")&&!p.getBoolean("openOnly",false);
 }
 static final Map<String,List<Runnable>> waiting=new HashMap<>();
 static void refresh(Context c,Runnable callback){
  Context app=c.getApplicationContext();SharedPreferences p=prefs(app);
  String coords=p.getString("coords","");String token=coords+"|"+primary(p);
  if(coords.isEmpty()||Feed.network(p)!=2){if(callback!=null)callback.run();return;}
  List<Runnable> list=waiting.get(token);
  if(list!=null){if(callback!=null)list.add(callback);return;}
  String key=token;
  long start=System.currentTimeMillis();
  if(Plan.duplicate(start,p.getLong("attemptAt",0),key,p.getString("requestKey",""))){
   if(callback!=null)callback.run();return;
  }

  list=new ArrayList<>();waiting.put(token,list);if(callback!=null)list.add(callback);
  boolean use=primary(p);
  long age=System.currentTimeMillis()-p.getLong("stationAt",0);
  String id=!p.getString("placeZone","").isEmpty()&&age>=0&&age<86400000L&&coords.equals(p.getString("stationCoords",""))?p.getString("candidates",""):"";
  if(Sync.source(p)==1)SamsungDb.requestPoll(app);
  FeedAudit.add(p,"Fetch started · "+state(app));
  p.edit().putString("netStatus","Refreshing…").apply();
  new Thread(()->{
   Engine.Trace trace=new Engine.Trace();
   Engine.Result result=null;
   try{result=Engine.load(Update::get,coords,use,id,System.currentTimeMillis(),trace);}
   catch(Exception ex){trace.add("Refresh failed · "+Engine.reason(ex));}
   Engine.Result r=result;
   new Handler(Looper.getMainLooper()).post(()->{
    List<Runnable> done=waiting.remove(token);
    if(Feed.network(p)==2&&coords.equals(p.getString("coords",""))&&use==primary(p)){
     long now=System.currentTimeMillis();
     SharedPreferences.Editor edit=p.edit();
     if(!trace.zone.isEmpty())edit.putString("placeZone",trace.zone);
     if(use&&id.isEmpty()&&!trace.candidates.isEmpty())
      edit.putString("stationCoords",coords).putString("candidates",trace.candidates).putLong("stationAt",now);
     edit.putLong("attemptAt",now).putString("requestKey",key).putString("attempts",Plan.attempts(p.getString("attempts",""),Logs.time(now),trace.log.toString())).apply();
     commit(p,r,coords,id.isEmpty(),use,now);
     String traceText=trace.log.toString();
     if(r!=null&&!"Older response ignored".equals(p.getString("netStatus",""))){
      if(use&&"Open-Meteo".equals(p.getString("provider","")))
       p.edit().putString("owFallback",traceText.split("Trying Open-Meteo",2)[0].trim()).apply();
      else p.edit().remove("owFallback").apply();
     }
     FeedAudit.add(p,p.getString("netStatus","")+" · "+traceText+" · "+FeedStatus.summary(p));
     Sync.apply(app);
    }else FeedAudit.add(p,"Discarded · source or area changed");
    if(runningId<0)schedule(app);
    for(Runnable run:done)run.run();
   });
  },"WeatherSync").start();
 }
 static void commit(SharedPreferences p,Engine.Result r,String coords,boolean discovered,boolean use,long now){
  SharedPreferences.Editor e=p.edit();
  if(r==null){
   e.putString("netStatus",p.getLong("netAt",0)>0?"Refresh failed · Last saved reading":"Refresh failed · Check network").apply();return;
  }
  long old=p.getLong("netAt",0);
  boolean changed=!r.provider.equals(p.getString("provider","Open-Meteo"));
  if(old>r.at&&old<=now+900000L&&(!changed||Engine.wet(r.mode)&&!FeedAge.precip(p.getInt("netMode",-1)))){

   e.putString("netStatus","Older response ignored").apply();return;
  }
  e.putString("distance",r.distance).putString("stationId",r.station);
  long since=p.getLong("effectSince",0);
  int prior=p.getInt("netMode",-1);
  boolean hold=use&&old>0&&now-old<5400000L&&Engine.hold(prior,r.mode,now-since,changed||p.getBoolean("held",false));
  if(hold)r.status+=" · Holding similar effect";
  if(!hold&&(prior!=r.mode||since<=0))e.putLong("effectSince",now);
  if(r.raw!=null)Logs.raw(e,r.raw);
  else e.putString("lastRaw",r.station+" · "+r.label+" · "+r.wind+"\nObserved "+Logs.time(r.at)+"\nFetched "+Logs.time(now));
  int mode=hold?prior:r.mode;
  e.putBoolean("held",hold).putString("provider",r.provider).putString("station",r.station)
   .putString("rawLabel",r.label).putInt("code",r.code).putInt("day",r.day).putLong("fetchedAt",now)
   .putString("wind",r.wind).putString("netStatus",r.status).putLong("netAt",r.at)
   .putInt("windProfile",r.profile).putInt("netMode",mode).putInt("netLevel",Preset.level(mode))
   .putString("netTemp",Math.round(r.fahrenheit)+"°F").apply();
  Feed.remember(p,true);
 }
 private void finish(JobParameters job){
  if(active!=job)return;
  active=null;
  long now=System.currentTimeMillis();
  plan(this,now+60000);
  runningId=-1;
  jobFinished(job,prefs(this).getBoolean("scheduleError",false));
 }
 public boolean onStartJob(JobParameters job){
  SharedPreferences p=prefs(this);
  if(!enabled(p)||runningId!=-1)return false;
  runningId=job.getJobId();
  long now=System.currentTimeMillis();
  long due=job.getExtras().getLong("due",p.getLong("nextWeather",0));
  FeedAudit.add(p,"Job started · due "+Logs.time(due)+" · "+state(this));
  if(target(this,p,now)>now){
   FeedAudit.add(p,"Deferred · next interval not due · "+Plan.minutes(awake(this),mode(p))+" min");
   schedule(this);runningId=-1;
   return p.getBoolean("scheduleError",false)&&retry(job);
  }
  active=job;
  // Keep a persistent successor even if Android interrupts the location or network work.
  plan(this,now+Plan.minutes(awake(this),mode(p))*Plan.MIN);
  new Handler(Looper.getMainLooper()).post(()->{
   if(active!=job)return;
   Travel.poll(this,null,false,()->{
    if(active!=job)return;
    long t=System.currentTimeMillis();
    if(!enabled(p)||target(this,p,t)>t){FeedAudit.add(p,"Skipped after location check · disabled or no longer due");finish(job);return;}
    refresh(this,()->finish(job));
   });
  });
  return true;
 }
 private boolean retry(JobParameters job){
  new Handler(Looper.getMainLooper()).post(()->jobFinished(job,true));
  return true;
 }
 public boolean onStopJob(JobParameters job){
  FeedAudit.add(prefs(this),"Job interrupted · Android stop code "+job.getStopReason()+" · "+state(this));
  if(active==job){active=null;runningId=-1;}
  return prefs(this).getBoolean("scheduleError",false);
 }
}
