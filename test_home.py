"""Exercise the real launcher controller with fake window, display and timing events."""
from pathlib import Path
import tempfile,os,subprocess
src=Path('java/HomePulse.java').read_text()
src='\n'.join(line for line in src.splitlines() if not line.startswith('import android.'))
for name in ['HomePulseRules','HomePulseSurface','MotionCaps','MotionDensity']:
 src+='\n'+'\n'.join(line for line in Path('java/'+name+'.java').read_text().splitlines() if not line.startswith(('package ','import ')))
src+="""
class SystemClock {static long now;static long uptimeMillis(){return now;}}
class BroadcastReceiver {}
class Context {static final int RECEIVER_NOT_EXPORTED=4;}
class IntentFilter {IntentFilter(String s){} void addAction(String s){}}
class Intent { int[] getIntArrayExtra(String k){return null;}
 static final String ACTION_SCREEN_OFF="off",ACTION_SCREEN_ON="on",ACTION_USER_PRESENT="unlock";
 String a; Intent(String action){a=action;}String getAction(){return a;}
 int mask;Intent(int bits){a="settings";mask=bits;}int getIntExtra(String k,int d){return k.equals("owHidden")?mask:a.equals("save")?1:0;}
 boolean getBooleanExtra(String k,boolean d){return false;}
}
class PowerManager {boolean on=true;boolean isInteractive(){return on;}}
class KeyguardManager {boolean locked;boolean isKeyguardLocked(){return locked;}}
class Handler {Handler(Object o){}void removeCallbacks(Runnable r){}void postDelayed(Runnable r,long d){r.run();}void post(Runnable r){r.run();}}
class Looper {static Object getMainLooper(){return null;}}
class Debug {static long t;static long threadCpuTimeNanos(){return t+=2000000;}}
class Motion {static void failure(Throwable t){throw new AssertionError(t);}}
class Window {
 interface OnFrameMetricsAvailableListener{}
 HomePulse listener;
 void addOnFrameMetricsAvailableListener(HomePulse h,Handler m){assert listener==null;listener=h;}
 void removeOnFrameMetricsAvailableListener(HomePulse h){assert listener==h;listener=null;}
}
class FrameMetrics {
 static final int TOTAL_DURATION=0,DEADLINE=1,GPU_DURATION=2;
 long getMetric(int k){return new long[]{21000000,16000000,3500000}[k];}
}
class Activity extends Context {
 Window window=new Window();HomePulse receiver;
 Window getWindow(){return window;}
 boolean isDestroyed(){return false;}boolean isFinishing(){return false;}
 PowerManager pm=new PowerManager();KeyguardManager kg=new KeyguardManager();
 <T>T getSystemService(Class<T> c){return c.cast(c==PowerManager.class?pm:kg);}
 void registerReceiver(HomePulse h,IntentFilter f,int flags){assert receiver==null;receiver=h;}
 void unregisterReceiver(HomePulse h){assert receiver==h;receiver=null;}
}
class ViewTreeObserver {
 interface OnWindowFocusChangeListener {}
 interface OnGlobalLayoutListener {} interface OnPreDrawListener {}
 HomePulseSurface surface;
 void addOnPreDrawListener(HomePulseSurface h){assert surface==null;surface=h;}
 void removeOnPreDrawListener(HomePulseSurface h){assert surface==h;surface=null;}
 void addOnGlobalLayoutListener(HomePulseSurface h){}
 void removeOnGlobalLayoutListener(HomePulseSurface h){}
 HomePulse focus;boolean isAlive(){return true;}
 void addOnWindowFocusChangeListener(HomePulse h){assert focus==null;focus=h;}
 void removeOnWindowFocusChangeListener(HomePulse h){assert focus==h;focus=null;}
}
class Rect{int h;int height(){return h;}int width(){return 360;}}
class Resources{String getResourceEntryName(int i){return i==2?"apps_view":i==1?"workspace":"other";}}
class ViewGroup extends View{
 View[] children={};int getChildCount(){return children.length;}View getChildAt(int i){return children[i];}
}
class View {
 int id,visibleHeight=720;float alpha=1;int invalidations;
 int getId(){return id;}Resources getResources(){return new Resources();}
 float getAlpha(){return alpha;}View getParent(){return null;}int getHeight(){return 720;}int getWidth(){return 360;}
 boolean getGlobalVisibleRect(Rect b){b.h=visibleHeight;return visibleHeight>0;}
 void invalidate(){invalidations++;}
 interface OnAttachStateChangeListener {}
 static final int VISIBLE=0;
 boolean shown=true,focus=true;int visibility;long delay;
 Activity activity=new Activity();ViewTreeObserver tree=new ViewTreeObserver();
 HomePulse listener;
 Context getContext(){return activity;}
 boolean isAttachedToWindow(){return true;}boolean isShown(){return shown;}
 boolean hasWindowFocus(){return focus;}boolean isHardwareAccelerated(){return true;}
 int getWindowVisibility(){return visibility;}ViewTreeObserver getViewTreeObserver(){return tree;}
 View getDisplay(){return this;}float getRefreshRate(){return 60;}
 void addOnAttachStateChangeListener(HomePulse h){assert listener==null;listener=h;}
 void removeOnAttachStateChangeListener(HomePulse h){assert listener==h;listener=null;}
 void postInvalidateDelayed(long d){delay=d;}
}
class Canvas{
 boolean saved;
 int saveLayerAlpha(Object rect,int alpha){assert !saved&&alpha>0&&alpha<255;saved=true;return 3;}
 void restoreToCount(int n){assert saved&&n==3;saved=false;}
}
class Weather extends View {
 boolean owRestored;
 java.util.List<Integer> roofs=java.util.Collections.singletonList(88);
 View root=new View();boolean active;int mode,starts,stops;
 static String[] NAMES={"Snow"};
 void begin(){assert !active;active=true;starts++;}
 void end(){if(active)stops++;active=false;}
}
class SimHome{
 public static void main(String[] args){
  Weather w=new Weather();View root=w.root;Activity host=w.activity;
  root.focus=false;HomePulse.attach(w);assert !w.active;
  root.focus=true;root.tree.focus.onWindowFocusChanged(true);assert w.active&&HomePulse.drawing(w);
  assert HomePulse.capAlpha(w)==255;
  assert !HomePulse.delay(w);
  for(int cycle=0;cycle<1000;cycle++){
  host.pm.on=false;host.receiver.onReceive(host,new Intent("off"));assert !w.active&&host.window.listener==null;
  host.pm.on=true;host.kg.locked=true;host.receiver.onReceive(host,new Intent("on"));assert !w.active;
  host.kg.locked=false;host.receiver.onReceive(host,new Intent("unlock"));assert w.active;
  root.visibility=8;HomePulse.window(w,8);assert !w.active;
  root.visibility=0;HomePulse.window(w,0);assert w.active;
  int before=w.invalidations;
  root.focus=false;root.tree.focus.onWindowFocusChanged(false);assert !HomePulse.drawing(w);
  assert w.invalidations==before+1;
  root.tree.focus.onWindowFocusChanged(false);assert w.invalidations==before+1;
  SystemClock.now+=10000;
  root.focus=true;root.tree.focus.onWindowFocusChanged(true);assert w.active;
  assert HomePulse.capAlpha(w)==0&&HomePulse.capAlpha(new Weather())==255;
  Canvas canvas=new Canvas();int old=0;
  for(int j=1;j<=420;j++){
   SystemClock.now++;
   HomePulse.measure(w);
   HomePulse.icon(w,0,0,0);
   int alpha=HomePulse.capAlpha(w);
   assert alpha>=old&&alpha<=255;
   if(j<=300)assert alpha==0;
   if(j==350)assert alpha==128;
   if(j>=400)assert alpha==255;
   boolean show=MotionCaps.begin(w,canvas);
   assert show==(alpha>0);
   assert canvas.saved==(alpha>0&&alpha<255);
   if(show)MotionCaps.end(canvas);
   assert !canvas.saved&&w.roofs.get(0)==88;
   old=alpha;
  }
  assert w.starts==w.stops+1;}
  System.out.println("1000 sleep, visibility, focus and unlock cycles passed");
  HomePulse.configure(new Intent("save"));assert HomePulse.delay(w)&&w.delay==50;
  for(int i=0;i<120;i++){
   HomePulse.start(w);HomePulse.end(w);
   host.window.listener.onFrameMetricsAvailable(host.window,new FrameMetrics(),0);
  }
  assert host.window.listener==null;
  Weather next=new Weather();HomePulse.attach(next);
  assert next.active&&!w.active&&w.starts==w.stops;
  assert root.listener==null&&root.tree.focus==null&&host.receiver==null;
  String log=HomePulse.reply();assert log.contains("2.00 ms")&&log.contains("3.50 ms")&&log.contains("120/120"):log;
  HomePulse.detach(next);assert !next.active&&next.activity.receiver==null;
  // New instance, saved caps. Simulate different close lengths and frame rates.
  for(int step:new int[]{8,16,33,50})for(int length:new int[]{0,180,350,530,730,1250}){
   Weather fresh=new Weather();fresh.owRestored=true;HomePulse.attach(fresh);
   long base=SystemClock.now+2000;
   int alpha=0;
   for(int t=0;t<=1150;t+=step){
    SystemClock.now=base+t;HomePulse.measure(fresh);
    boolean moving=t<length;
    HomePulse.icon(fresh,moving?2:0,0,0);
    HomePulse.icon(fresh,0,moving?1:0,moving?.5f:0);
    alpha=HomePulse.capAlpha(fresh);
    if(t<=300||t<900&&t<length+85-step)assert alpha==0:t;
   }
   assert alpha==255;
   HomePulse.measure(fresh);HomePulse.icon(fresh,55,0,0);
   assert HomePulse.capAlpha(fresh)==255; // ordinary swipe
   HomePulse.detach(fresh);
  }
  Weather restart=new Weather();restart.owRestored=true;HomePulse.attach(restart);
  for(int t=0;t<=600;t+=10){
   SystemClock.now+=10;HomePulse.measure(restart);
   HomePulse.icon(restart,0,0,t==350?3:0);
   int alpha=HomePulse.capAlpha(restart);
   if(t==340)assert alpha>0;
   if(t>=350&&t<440)assert alpha==0;
   if(t>=550)assert alpha==255;
  }
  HomePulse.detach(restart);
  System.out.println("24 restored layer cases, delayed motion during fade, timeout and ordinary swipes passed");
  for(int m=0;m<18;m++){
   for(int opt=0;opt<18;opt++){
    assert HomePulseRules.enabled(1<<opt,m)==(m!=opt);
   }
   assert !HomePulseRules.enabled(1<<20,m)&&HomePulseRules.enabled(0,m);
   assert !HomePulseRules.enabled(3<<18,m);
  }
  assert HomePulseRules.scene(1<<6,6,2)==3;
  assert HomePulseRules.scene(1<<3,6,2)==6;
  assert HomePulseRules.scene(1<<1,1,1)==1;
  ViewGroup decor=new ViewGroup(),desk=new ViewGroup(),apps=new ViewGroup();
  desk.id=1;apps.id=2;apps.shown=false;decor.children=new View[]{desk,apps};
  Weather layer=new Weather();layer.root=decor;HomePulse.attach(layer);
  assert layer.active&&decor.tree.surface==null;
  HomePulse.configure(new Intent(1<<19));assert layer.active;
  apps.shown=true;apps.visibleHeight=100;decor.tree.surface.onPreDraw();assert layer.active;
  apps.visibleHeight=710;decor.tree.surface.onPreDraw();assert !layer.active;
  apps.alpha=0;decor.tree.surface.onPreDraw();assert layer.active;
  apps.alpha=1;decor.tree.surface.onPreDraw();assert !layer.active;
  HomePulse.configure(new Intent(1<<18));assert layer.active;
  apps.shown=false;decor.tree.surface.onPreDraw();assert !layer.active;
  HomePulse.configure(new Intent(3<<18));assert !layer.active&&decor.tree.surface==null;
  HomePulse.configure(new Intent(0));assert layer.active;
  HomePulse.configure(new Intent(1<<20));assert !layer.active;
  HomePulse.configure(new Intent(1));assert !layer.active;
  HomePulse.configure(new Intent(1<<19));assert layer.active;
  HomePulse.detach(layer);assert !layer.active&&decor.tree.surface==null;
  System.out.println("18 scene masks, master, mixed skies, four screen combinations, partial and reversed swipes passed");
  System.out.println("Home focus, visibility, sleep, unlock, saver, metrics, detach and replacement passed");
 }
}
"""
with tempfile.TemporaryDirectory() as out:
 f=Path(out,'HomePulse.java');f.write_text(src)
 subprocess.run(['java','-jar',os.getenv('KIT','../kit')+'/ecj.jar','-17','-nowarn','-proc:none','-d',out,str(f)],check=True)
 subprocess.run(['java','-ea','-cp',out,'dev.oneweather.trial.SimHome'],check=True)
