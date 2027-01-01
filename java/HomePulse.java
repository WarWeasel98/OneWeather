package dev.oneweather.trial;

import android.app.*;
import android.content.*;
import android.os.*;
import android.view.*;
import java.util.Locale;

// Launcher process only. An overlay is not a normal child, so observe its decor root.
final class HomePulse extends BroadcastReceiver implements View.OnAttachStateChangeListener,
 ViewTreeObserver.OnWindowFocusChangeListener, Window.OnFrameMetricsAvailableListener {
 private static HomePulse owner;
 private static boolean saver;
 private static int mask;
 private final HomePulseSurface surface;
 static boolean saving(){return saver;}
 private static String sample="No Home frames yet";
 private final Weather layer;
 private final View root;
 private final Activity host;
 private final Handler main=new Handler(Looper.getMainLooper());
 private final Runnable check=this::sync;
 private boolean live,registered,listening,closed,hidden,returning;
 // Observe only during return. A fresh overlay can inherit the previous
 // layer's accumulation without inheriting its window focus callbacks.
 private long first=-1,quiet,fade=-1;
 private boolean watching,changed;
 private int count,previous,stable;
 private static String lastReturn="";
 static void measure(Weather w){
  HomePulse h=owner;
  if(h==null||!h.watching||h.layer!=w)return;
  h.count=0;h.changed=false;
 }
 static void icon(Weather w,float dx,float dy,float dw){
  HomePulse h=owner;
  if(h==null||!h.watching||h.layer!=w)return;
  h.count++;
  if(Math.abs(dx)>.35f||Math.abs(dy)>.35f||Math.abs(dw)>.35f)h.changed=true;
 }
 static int capAlpha(Weather w){
  HomePulse h=owner;
  if(h==null||!h.watching||h.layer!=w)return 255;
  long now=SystemClock.uptimeMillis();
  if(h.first<0){h.first=now;h.quiet=now;}
  long age=now-h.first;
  // Some launchers animate a separate copy while reporting final layout
  // coordinates. Allow an initial window for that hidden movement.
  boolean unstable=h.changed||h.count==0||h.previous!=h.count;
  h.previous=h.count;
  if(unstable&&age<900){
   h.quiet=now;h.stable=0;h.fade=-1;
   return 0;
  }
  if(h.fade<0){
   h.stable++;
   if(age<900&&(age<300||h.stable<3||now-h.quiet<85))return 0;
   h.fade=now;
   lastReturn="Buildup return · "+age+" ms · "+h.count+" icons · "+(age>=900?"timeout":"stable");
  }
  if(now-h.fade>=100){h.watching=false;return 255;}
  float t=(now-h.fade)*.01f;
  return Math.round(255*t*t*(3-2*t));
 }
 private int frames,deadlines,missed,gpuSamples,cpuSamples,lost,slots;
 private long gpu,cpu,started;
 private HomePulse(Weather layer){
  this.layer=layer;root=layer.root;surface=new HomePulseSurface(root,check);View view=layer;host=(Activity)view.getContext();
 }
 static void configure(Intent i){
  if(i.getBooleanExtra("probe",false))return;
  saver=i.getIntExtra("owSaver",0)!=0;
  MotionDensity.receive(i.getIntArrayExtra(MotionDensity.EXTRA),saver);
  HomePulseRules.curve=HomePulseRules.limit(i.getIntExtra("roofCurve",0),100);
  HomePulseRules.align(i.getIntExtra("roofX",0),i.getIntExtra("roofY",0),i.getIntExtra("roofWidth",0));
  int next=i.getIntExtra("owHidden",0);
  if(mask!=next){
   mask=next;
   if(owner!=null)owner.main.post(owner.check);
  }
 }
 static void attach(Weather w){
  if(owner!=null)owner.close();
  HomePulse h=new HomePulse(w);owner=h;h.returning=w.owRestored;
  h.root.addOnAttachStateChangeListener(h);
  h.root.getViewTreeObserver().addOnWindowFocusChangeListener(h);
  try{
   IntentFilter f=new IntentFilter(Intent.ACTION_SCREEN_OFF);
   f.addAction(Intent.ACTION_SCREEN_ON);f.addAction(Intent.ACTION_USER_PRESENT);
   h.host.registerReceiver(h,f,Context.RECEIVER_NOT_EXPORTED);
   h.registered=true;
  }catch(RuntimeException ignored){}
  h.sync();
 }
 static void detach(Weather w){
  if(owner!=null&&owner.layer==w)owner.close();
  else w.end();
 }
 private boolean visible(){
  return !closed&&!host.isDestroyed()&&!host.isFinishing()&&root.isAttachedToWindow()
   &&root.getWindowVisibility()==View.VISIBLE&&root.isShown()&&root.hasWindowFocus()
   &&host.getSystemService(PowerManager.class).isInteractive()
   &&!host.getSystemService(KeyguardManager.class).isKeyguardLocked();
 }
 public void onReceive(Context c,Intent i){
  if(Intent.ACTION_SCREEN_OFF.equals(i.getAction()))pause();
  else {sync();main.removeCallbacks(check);main.postDelayed(check,350);}
 }
 public void onWindowFocusChanged(boolean focused){
  if(!focused)pause();
  else {sync();main.removeCallbacks(check);main.post(check);}
 }
 public void onViewDetachedFromWindow(View v){surface.watch(false);pause();}
 public void onViewAttachedToWindow(View v){main.post(check);}
 private void sync(){
  if(closed)return;
  boolean allowed=HomePulseRules.enabled(mask,layer.mode);
  boolean split=allowed&&HomePulseRules.split(mask);
  surface.watch(split);
  if(!allowed||split&&(surface.current<0||!HomePulseRules.on(mask,18+surface.current))){
   boolean clear=!hidden;hidden=true;pause();
   if(clear)layer.invalidate();
   return;
  }
  if(!visible()){pause();return;}
  if(live)return;
  hidden=false;live=true;
  watching=returning;
  first=fade=-1;previous=-1;stable=0;count=0;changed=false;
  returning=false;
  try{
   layer.begin();
   if(frames<120&&root.isHardwareAccelerated()){
    host.getWindow().addOnFrameMetricsAvailableListener(this,main);listening=true;
   }
  }catch(RuntimeException ex){if(!layer.active){live=false;Motion.failure(ex);}}
 }
 private void stopSamples(){
  if(listening){
   listening=false;
   try{host.getWindow().removeOnFrameMetricsAvailableListener(this);}catch(RuntimeException ignored){}
  }
 }
 private void pause(){
  main.removeCallbacks(check);
  if(!live)return;
  live=false;stopSamples();layer.end();
  if(!closed&&!hidden){
   returning=true;
   // Drop previously recorded drawing commands even if focus is lost before
   // the next frame. Keep the accumulated amounts on the existing roofs.
   layer.invalidate();
  }
  if(cpuSamples>0||frames>0)sample=report();
 }
 private void close(){
  closed=true;surface.watch(false);pause();owner=null;
  root.removeOnAttachStateChangeListener(this);
  ViewTreeObserver tree=root.getViewTreeObserver();
  if(tree.isAlive())tree.removeOnWindowFocusChangeListener(this);
  if(registered)try{host.unregisterReceiver(this);}catch(RuntimeException ignored){}
 }
 static void window(Weather w,int visibility){
  HomePulse h=owner;
  if(h==null||h.layer!=w)return;
  if(visibility!=View.VISIBLE)h.pause();else h.main.post(h.check);
 }
 static boolean drawing(Weather w){
  if(w.root==null)return true;
  HomePulse h=owner;
  if(h==null||h.layer!=w||!h.live)return false;
  if(!h.root.isShown()||h.root.getWindowVisibility()!=View.VISIBLE||!h.root.hasWindowFocus()){
   h.pause();return false;
  }
  return true;
 }
 static boolean delay(Weather w){
  if(w.root==null)return false;
  if(!drawing(w))return true;
  if(saver){View view=w;view.postInvalidateDelayed(50);return true;}
  return false;
 }
 static void start(Weather w){
  HomePulse h=owner;
  if(h!=null&&h.layer==w&&h.cpuSamples<120)h.started=Debug.threadCpuTimeNanos();
 }
 static void end(Weather w){
  HomePulse h=owner;
  if(h!=null&&h.layer==w&&h.cpuSamples<120){
   long end=Debug.threadCpuTimeNanos();
   if(h.started>=0&&end>=h.started){h.cpu+=end-h.started;h.cpuSamples++;}
  }
 }
 public void onFrameMetricsAvailable(Window win,FrameMetrics m,int dropped){
  if(!listening||!live)return;
  frames++;lost+=dropped;
  long total=m.getMetric(FrameMetrics.TOTAL_DURATION),deadline=m.getMetric(FrameMetrics.DEADLINE);
  long time=m.getMetric(FrameMetrics.GPU_DURATION);
  if(time>0){gpu+=time;gpuSamples++;}
  if(deadline>0&&total>0){
   deadlines++;
   if(total>=deadline){
    missed++;
    long period=(long)(1e9/Math.max(1f,root.getDisplay()==null?60f:root.getDisplay().getRefreshRate()));
    slots+=1+(int)((total-deadline)/period);
   }
  }
  if(frames>=120)stopSamples();
 }
 private static String average(long nanos,int count){
  return count==0?"unavailable":String.format(Locale.US,"%.2f ms",nanos/1e6/count);
 }
 private String report(){
  return Weather.NAMES[layer.mode]+" · "+(saver?"Saver":"Standard")+" · "+cpuSamples+" draws\nEffect CPU "+average(cpu,cpuSamples)+
    " per draw\nHome GPU "+average(gpu,gpuSamples)+" per frame\nHome missed deadlines "+missed+"/"+deadlines+
    " · estimated lost refresh slots "+slots+"\nMissing metric samples "+lost;
 }
 static String reply(){
  String status=!HomePulseRules.on(mask,20)?"Master off":
    !HomePulseRules.on(mask,18)&&!HomePulseRules.on(mask,19)?"Both screens off":
    owner!=null&&!HomePulseRules.on(mask,owner.layer.mode)?"Scene off":
    HomePulseRules.split(mask)?(owner==null?"No active scene":"Last surface · "+owner.surface.state()):"Both screens enabled";
  return "\n"+status+(lastReturn.isEmpty()?"":"\n"+lastReturn)+"\n"+(owner!=null&&owner.frames>0?owner.report():sample);
 }
}
