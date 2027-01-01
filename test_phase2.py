"""Run production scheduling and dispatch with deterministic Android boundaries and network."""
from pathlib import Path
import os,subprocess,tempfile
src=Path('java/Update.java').read_text()
src=src[src.index('public final class Update'):].replace('public final class Update','final class Update')
src=src.replace('android.os.PowerManager','PowerManager').replace('android.app.KeyguardManager','KeyguardManager').replace('android.os.PersistableBundle','PersistableBundle')
src=src[:src.index(' // Coalesce')]+''' static JSONObject get(String url){return null;}
'''+src[src.index(' static void clearCity'):]
src=src[:src.index(' static void commit')]+''' static void commit(SharedPreferences p,Engine.Result r,String coords,boolean found,boolean use,long now){
  p.putLong("netAt",now);p.putLong("fetchedAt",now);
 }
'''+src[src.index(' private void finish'):]
src=src.replace('System.currentTimeMillis()','Sim.now')
prefs=Path('tests/Test.java').read_text()
code='package dev.oneweather.trial;\nimport java.util.*;import java.util.concurrent.*;\n'+prefs[prefs.index('class SharedPreferences'):prefs.index('class Bundle')]+src+'''
class Context {
 SharedPreferences p=new SharedPreferences.Editor();
 PowerManager pm=new PowerManager();KeyguardManager kg=new KeyguardManager();JobScheduler js=new JobScheduler();
 <T>T getSystemService(Class<T> k){return k.cast(k==PowerManager.class?pm:k==KeyguardManager.class?kg:js);}
 Context getApplicationContext(){return this;}
 SharedPreferences getSharedPreferences(String n,int i){return p;}
}
class PowerManager{boolean isDeviceIdleMode(){return false;}boolean on=true;boolean isInteractive(){return on;}}
class KeyguardManager{boolean locked;boolean isKeyguardLocked(){return locked;}}
class JobService extends Context{void jobFinished(JobParameters job,boolean retry){js.cancel(job.id);}}
class JobParameters{int getStopReason(){return 3;}PersistableBundle getExtras(){return new PersistableBundle();}int id; JobParameters(int i){id=i;} int getJobId(){return id;}}
class ComponentName{ComponentName(Context c,Class<?> k){}}
class PersistableBundle extends HashMap<String,Long>{
 void putLong(String k,long t){put(k,t);}long getLong(String k,long d){return getOrDefault(k,d);}
}
class JobInfo{
 static final int NETWORK_TYPE_ANY=1;boolean periodic;int id;PersistableBundle data;
 boolean isPeriodic(){return periodic;}PersistableBundle getExtras(){return data;}
 static class Builder{
 JobInfo j=new JobInfo();Builder(int i,ComponentName c){j.id=i;}
 Builder setMinimumLatency(long n){assert n>=0;return this;}
 Builder setPersisted(boolean b){assert b;return this;}
 Builder setRequiredNetworkType(int i){assert i==1;return this;}
 Builder setExtras(PersistableBundle d){j.data=d;return this;}
 JobInfo build(){return j;}
 }}
class JobScheduler extends HashMap<Integer,JobInfo>{
 static final int RESULT_SUCCESS=1;int count;
 JobInfo getPendingJob(int id){return get(id);}
 void cancel(int id){remove(id);}
 int schedule(JobInfo i){put(i.id,i);count++;return 1;}
}
class Feed{
 static int network(SharedPreferences p){return p.getInt("source",2);}
 static int effective(SharedPreferences p){return 2;}
 static boolean city(SharedPreferences p){return !p.getString("coords","").isEmpty();}
 int mode;static Feed samsung(SharedPreferences p){return new Feed();}
}
class JSONObject{}
class Travel{static int polls;static void poll(Context c,Object a,boolean b,Runnable r){polls++;r.run();}}
class SamsungDb { static void requestPoll(Context c){} }
class Sync{static int source(SharedPreferences p){return p.getInt("source",0);}static void apply(Context c){}}
class FeedStatus{static String summary(SharedPreferences p){return "Active";}}
class FeedAudit{static void add(SharedPreferences p,String s){}}
class Logs{static String time(long t){return ""+t;}}
class Looper{static Object getMainLooper(){return null;}}
class Handler{
 static BlockingQueue<Runnable> q=new LinkedBlockingQueue<>();Handler(Object o){}
 void post(Runnable r){q.add(r);}
 static void next()throws Exception{q.poll(3,TimeUnit.SECONDS).run();}
}
class Engine{
 interface Client{JSONObject get(String url);}
 static class Trace{void add(String s){log.append(s);}String candidates="",zone="";StringBuilder log=new StringBuilder("Clear");}
 static class Result{}
 static int calls;
 static Result load(Client c,String coords,boolean primary,String id,long now,Trace trace){calls++;return new Result();}
 static String reason(Exception ex){throw new AssertionError(ex);}
}
class Sim{
 static long now=100000000L;
 static void movie(int mode,int unlock,int screen)throws Exception{
  long m=Plan.MIN,t=now+=200*m;Update c=new Update();SharedPreferences p=c.p;
  p.putString("city","Lawton US").putString("coords","A").putLong("fetchedAt",t).putLong("netAt",t).putInt("netMode",mode);
  int n=Engine.calls,l=Travel.polls;
  Update.schedule(c);int id=p.getInt("plannedJob",0);
  now=t+Plan.minutes(true,mode)*m;
  c.pm.on=screen==1;c.kg.locked=true;
  assert !c.onStartJob(new JobParameters(id));c.js.cancel(id);
  assert p.getLong("nextWeather",0)==t+60*m&&c.js.size()==1&&Engine.calls==n&&Travel.polls==l;
  now=t+Math.min(unlock,60)*m;
  if(unlock<60){c.pm.on=true;c.kg.locked=false;Update.schedule(c);assert p.getLong("nextWeather",0)==now;}
  assert c.onStartJob(new JobParameters(p.getInt("plannedJob",0)));Handler.next();Handler.next();
  assert Engine.calls==n+1&&c.js.size()==1;
  long at=now;now=t+unlock*m;c.pm.on=true;c.kg.locked=false;
  for(int i=0;i<10;i++)Update.schedule(c);
  assert Engine.calls==n+1&&c.js.size()==1&&p.getLong("nextWeather",0)==at+Plan.minutes(true,mode)*m;
 }
 public static void main(String[] args)throws Exception{
  long m=Plan.MIN;Update c=new Update();SharedPreferences p=c.p;
  p.putString("city","Lawton US").putString("coords","A").putLong("fetchedAt",now).putLong("netAt",now-42*m).putInt("netMode",6).putInt("owSaver",1);
  for(int i=0;i<18;i++){
   assert Plan.minutes(false,i)==60;
   assert Plan.minutes(true,i)==(Arrays.asList(2,3,6,7,8,9,10,11).contains(i)?30:15);
  }
  assert Plan.due(now,now-1,now-5*m,now,15,true)==now+15*m;
  assert Plan.due(now,now+1000,now,0,15,true)==now;
  assert Plan.due(now,now-10*m,now-91*m,0,30,true)==now;
  JobInfo legacy=new JobInfo();legacy.periodic=true;c.js.put(150,legacy);
  Update.schedule(c);Update.schedule(c);
  assert c.js.count==1&&p.getLong("nextWeather",0)==now+30*m;
  p.putInt("netMode",1);Update.schedule(c);assert p.getLong("nextWeather",0)==now+15*m;
  c.pm.on=false;now+=15*m;
  assert !c.onStartJob(new JobParameters(150));c.js.cancel(150);
  assert Travel.polls==0&&p.getLong("nextWeather",0)==now+45*m&&c.js.size()==1;
  c.pm.on=true;c.kg.locked=true;Update.schedule(c);assert p.getLong("nextWeather",0)==now+45*m;
  c.kg.locked=false;Update.schedule(c);assert p.getLong("nextWeather",0)==now;
  JobParameters job=new JobParameters(151);assert c.onStartJob(job);Handler.next();
  int[] done={0};Update.refresh(c,()->done[0]++);Update.refresh(c,()->done[0]++);Handler.next();
  assert done[0]==2&&Engine.calls==1&&Travel.polls==1&&c.js.size()==1;
  assert p.getLong("nextWeather",0)==now+15*m;
  now+=59999;Update.refresh(c,()->done[0]++);assert done[0]==3&&Update.waiting.isEmpty();
  now++;Update.refresh(c,null);Handler.next();assert Engine.calls==2;
  assert p.getString("attempts","").equals(now+"\\nClear");
  p.putString("coords","B");Update.refresh(c,null);p.putString("coords","C");Handler.next();
  assert !p.getString("requestKey","").startsWith("B");
  Update.refresh(c,null);Handler.next();assert Engine.calls==4;
  now+=60*m;c.pm.on=false;assert c.onStartJob(new JobParameters(p.getInt("plannedJob",0)));
  Handler.next();Handler.next();assert p.getLong("nextWeather",0)==now+60*m;
  p.putInt("source",0);Update.schedule(c);assert c.js.isEmpty()&&p.getInt("owSaver",0)==1;
  String log="";for(int i=0;i<9;i++)log=Plan.attempts(log,"time","detail "+i);
  assert log.split("\\n\\n").length==5&&Plan.attempts(log,"time","detail 8").equals(log);
  for(int i=0;i<18;i++)for(int wake:new int[]{35,65})for(int on=0;on<2;on++)movie(i,wake,on);
  System.out.println("72 cases passed across 18 modes, 35/65 minute unlock, display off or awake behind lock");
  System.out.println("Adaptive jobs, screen off, unlock, 18 modes, request coalescing, cooldown, city race, settings and logs passed");
 }}
'''
with tempfile.TemporaryDirectory() as out:
 f=Path(out,'Sim.java');f.write_text(code)
 subprocess.run(['java','-jar',os.getenv('KIT','../kit')+'/ecj.jar','-17','-nowarn','-proc:none','-d',out,'java/Plan.java',str(f)],check=True)
 subprocess.run(['java','-ea','-cp',out,'dev.oneweather.trial.Sim'],check=True)
