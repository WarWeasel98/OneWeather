"""Exercise Travel decisions with deterministic Android location and UI substitutes."""
from pathlib import Path
import tempfile, subprocess, os
src=Path('java/Travel.java').read_text()
src=src[src.index("final class Travel"):]
src=src[:src.index(' static void settings(')]+'''
 static String describe(Context c,double lat,double lon){return "Lawton · Oklahoma US";}

'''+src[src.index(' static boolean usable('):]
src=src.replace('android.content.pm.PackageManager.PERMISSION_GRANTED','0').replace('((android.app.Activity)a)','a')
h=Path('tests/Test.java').read_text()
h=h[h.index('class SharedPreferences'):h.index('class Bundle')]
clear=Path('java/Update.java').read_text()
clear=clear[clear.index(' static void clearCity'):clear.index(' static boolean primary')]
code='package dev.oneweather.trial;\nimport java.util.*;import java.util.concurrent.*;import java.util.concurrent.atomic.*;\n'+h+src+'''
class Manifest { static class permission {static String ACCESS_COARSE_LOCATION="coarse",ACCESS_BACKGROUND_LOCATION="background";}}
class Context{
 boolean allow,bg;
 Location loc;
 LocationManager lm=new LocationManager(this);
 LocationManager getSystemService(Class<LocationManager> k){return lm;}
 SharedPreferences prefs=new SharedPreferences.Editor();
 Context getApplicationContext(){return this;}
 int checkSelfPermission(String k){return (k.equals("coarse")?allow:bg)?0:-1;}
}
class LocationRequest{
 static int QUALITY_BALANCED_POWER_ACCURACY=102,QUALITY_LOW_POWER=104;
 static class Builder{Builder(long ms){} Builder setQuality(int i){return this;} Builder setDurationMillis(int ms){return this;}LocationRequest build(){return new LocationRequest();}}
}
class CancellationSignal{void cancel(){}}
class LocationManager{
 static final String NETWORK_PROVIDER="network",FUSED_PROVIDER="fused",PASSIVE_PROVIDER="passive";
 Context c;LocationManager(Context ctx){c=ctx;}
 boolean on=true,error;Location cache;
 boolean isLocationEnabled(){return on;}
 boolean hasProvider(String p){return true;}
 boolean isProviderEnabled(String p){return true;}
 Location getLastKnownLocation(String p){return p.equals("passive")?cache:null;}
 void getCurrentLocation(String p,LocationRequest r,CancellationSignal signal,Executor e,java.util.function.Consumer<Location> cb){
  if(p.equals("fused")&&error)throw new SecurityException();
  cb.accept(p.equals("network")?c.loc:null);
 }
}
class Location{
 long age=0;float accuracy=1000;
 long getElapsedRealtimeAgeMillis(){return age;}float getAccuracy(){return accuracy;}
 double getLatitude(){return 34.611;}double getLongitude(){return -98.39;}long getTime(){return 1234;}
}
class Looper {static Looper getMainLooper(){return null;}}
class Handler {
 BlockingQueue<Runnable> q=new LinkedBlockingQueue<>();
 Handler(Looper l){}void post(Runnable r){q.add(r);}
 void next()throws Exception{q.poll(3,TimeUnit.SECONDS).run();}
}
class Main extends Context{
 boolean requested;
 void requestPermissions(String[] a,int i){requested=true;}
 boolean isDestroyed(){return false;}boolean isFinishing(){return false;}
 void select(int i){prefs.putInt("source",i);}
}
class Sync {static int source(SharedPreferences p){return p.getInt("source",0);}static void apply(Context c){}}
class Toast {static int LENGTH_LONG;static Toast makeText(Main a,String msg,int len){return new Toast();}void show(){}}
class Update{
 static int seq;
 static SharedPreferences prefs(Context c){return c.prefs;}
 static void refresh(Context c,Runnable callback){}
'''+clear+'''
}
class Logs {static String time(long t){return Long.toString(t);}}
class TestTravel{
 public static void main(String[] args)throws Exception{
  Main a=new Main();SharedPreferences p=a.prefs;p.putString("city","Dover US").putString("coords","39&longitude=-75").putLong("netAt",100);
  Travel.resume(a);Travel.start(a);assert a.requested;Travel.permission(a,17112);
  assert !Travel.auto(p)&&p.getString("city","").equals("Dover US");
  a.allow=true;Travel.start(a);Travel.ui.next();assert !Travel.auto(p)&&p.containsKey("netAt");
  assert p.getString("locTrace","").contains("network live · no fix");
  a.lm.on=false;Travel.start(a);Travel.ui.next();assert p.getString("locNote","").contains("Turn on");
  a.lm.on=true;a.lm.cache=new Location();a.lm.cache.age=700000;
  a.loc=new Location();a.loc.accuracy=15000;Travel.start(a);Travel.ui.next();
  assert !Travel.auto(p)&&p.getString("locTrace","").contains("rejected");
  a.loc.accuracy=1000;Travel.start(a);Travel.ui.next();
  assert p.getString("locTrace","").contains("fused live · no fix")&&p.getString("locTrace","").contains("network live · accepted");
  a.lm.error=true;Travel.poll(a,null,true,null);Travel.ui.next();
  assert p.getString("locTrace","").contains("SecurityException")&&p.getString("locTrace","").contains("network live · accepted");
  a.lm.cache.age=30000;Travel.poll(a,null,true,null);Travel.ui.next();
  assert p.getString("locTrace","").contains("passive cache · accepted")&&!p.getString("locTrace","").contains("live");
  System.out.println("Location provider fallback, cache, disabled phone, accuracy rejection and provider exceptions passed");
  assert Travel.auto(p)&&p.getString("city","").contains("Lawton")&&!p.containsKey("netAt")&&Sync.source(p)==2;
  p.putLong("locTraceAt",123456);
  Travel.poll(a,null,true,null);
  String pending=Travel.diagnostics(p);
  assert pending.contains("Checking")&&pending.contains("Last completed check · 123456")&&pending.contains("passive cache · accepted"):pending;
  Travel.ui.next();assert !Travel.diagnostics(p).contains("Checking");
  Travel.poll(a,null,true,null);a.select(1);Travel.ui.next();
  assert Travel.diagnostics(p).contains("Cancelled")&&Travel.diagnostics(p).contains("Last completed");
  a.select(2);
  Travel.pause(a);int[] jobs={0};Travel.poll(a,null,true,()->jobs[0]++);
  assert jobs[0]==1&&Travel.running==-1;
  assert Travel.diagnostics(p).contains("no background location access")&&Travel.diagnostics(p).contains("passive cache");
  a.bg=true;Travel.poll(a,null,true,()->jobs[0]++);Travel.ui.next();assert jobs[0]==2;
  Travel.stop(a);assert !Travel.auto(p)&&p.getString("city","").equals("Dover US");
  assert Travel.diagnostics(p).equals("Automatic location off");
  Travel.resume(a);Travel.start(a);Travel.manual(a);Travel.ui.next();assert !Travel.auto(p)&&p.getString("city","").equals("Dover US");
  a.select(1);Travel.start(a);Travel.ui.next();assert Travel.auto(p)&&Sync.source(p)==1;
  a.allow=false;Travel.poll(a,null,true,null);assert p.getString("locNote","").contains("denied");
  assert Travel.diagnostics(p).contains("Skipped · permission denied");
  p.putString("locState","pending");assert Travel.diagnostics(p).contains("Interrupted");
  System.out.println("Live, cancelled, interrupted and skipped checks preserve prior trace and timestamp");
  System.out.println("Denied, unavailable, first fix, background gating, restore, manual race, Samsung and revocation passed");
 }
}
'''
with tempfile.TemporaryDirectory() as d:
 f=Path(d,'TestTravel.java');f.write_text(code)
 subprocess.run(['java','-jar',os.getenv('KIT','../kit')+'/ecj.jar','-17','-nowarn','-proc:none','-d',d,str(f),'java/Route.java','java/Solar.java'],check=True)
 subprocess.run(['java','-ea','-cp',d,'dev.oneweather.trial.TestTravel'],check=True)
