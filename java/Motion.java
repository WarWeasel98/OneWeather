package dev.oneweather.trial;
import android.graphics.*;
import android.view.*;
import java.util.*;
final class Motion {
 // The outside passes catch soft light. The denser center stays slate gray.
 static int overcast(int pass){
  return pass>=4?0xc4d2df:pass>=2?0x8295aa:0x52647c;
 }
 static void pool(Weather w,Weather.Roof b){
  for(int i=0;i<=16;i++){
   float thick=w.lower[i]-w.upper[i];
   float wave=(float)Math.sin(b.seed*1.7f+i*1.14f+w.tick*.08f);
   float lift=Math.min(1.3f,thick*.48f)*(1+.22f*wave);
   w.upper[i]-=lift;
   w.lower[i]+=lift*.38f;
   // Broken specular glints instead of outlining the full icon.
   w.crest[i]=w.upper[i]+Math.min(.72f,thick*.53f)*Math.max(0,wave);
  }
 }
 static final Matrix map=new Matrix(),local=new Matrix();
 static final float[] pts=new float[4];
 static java.lang.ref.WeakReference<Weather> entering;
 static long began;
 static void ramp(Weather w){
  entering=new java.lang.ref.WeakReference<>(w);began=android.os.SystemClock.uptimeMillis();
 }
 static float ease(float t){
  t=Math.max(0,Math.min(1,t));return .18f+.82f*t*t*(3-2*t);
 }
 static float strength(Weather w,float f){return w.level==0?f*1.12f:f;}
 // Only the two severe rain modes borrow extra capacity in Standard.
 static int spawnLimit(Weather w){return MotionDensity.scaled(w.mode,baseLimit(w));}
 static int baseLimit(Weather w){
  if((w.mode!=4&&w.mode!=5)||!w.water||HomePulse.saving())return 360;
  return w.mode==4?420:432;
 }
 static int limit(Weather w,int type){
  return MotionDensity.scaled(w.mode,baseCap(w,type));
 }
 static int baseCap(Weather w,int type){
  if(!w.water)return 400;
  int budget=baseLimit(w);
  if(type==0)return Math.max(400,budget);
  // Leave the same fraction for icon runoff and splashes as in 4n.
  return (type==2?255:310)*budget/360;
 }
 // Only direct Rain hits. Recycled splash and runoff retain their mass.
 static float rainDeposit(Weather w,Weather.Drop d){
  return w.mode==1 && d.type==0 ? .552f : .48f;
 }
 static float thickness(Weather w,float value){
  if(w.mode==4)return value*1.33f;
  if(w.mode==1&&w.level==2)return value*1.15f;
  return value;
 }
 static float rate(Weather w,float rate){
  if(entering!=null&&entering.get()==w){
   long ms=android.os.SystemClock.uptimeMillis()-began;
   if(ms>=3000)entering=null;else rate*=ease(ms/3000f);
  }
  if(w.water){
   int budget=baseLimit(w);
   // Scale the paced rate after the original 9 per tick cap, including Studio.
   if(w.mode==4||w.mode==5){
    rate=Math.min(rate,320f*13.3f/Math.max(120f,w.H));
    if(budget!=360){
     // Short Studio cards hit the tick ceiling before the rain fills the view.
     float shortView=Math.min(1.4f,Math.max(1f,360f/Math.max(120f,w.H)));
     rate*=budget/360f*shortView;
    }
   }
   int pct=MotionDensity.percent(w.mode);
   float space=Math.max(0,MotionDensity.scaled(w.mode,budget-6)-w.air.size());
   if(pct!=100)rate*=pct*.01f;
   float fill=w.mode==4?.095f:w.mode==5?.081f:.052f;
   return Math.min(rate,space*fill);
  }
  // Replace regular flakes sooner as they cross the screen faster.
  if(w.mode==0)return scaleRate(0,rate*SNOW_SPEED);
  if(w.mode!=15)return scaleRate(w.mode,rate);
  // Compensate for flakes caught by upper rows. Keep the existing spawn ceiling.
  return scaleRate(w.mode,Math.min(3f,rate*1.30f));
 }
 static final float SNOW_SPEED=1.38f;
 // Reuse the spawn phase (uniform 0..6). Eight bands avoid coupling
 // the front layer to one direction of the sine drift. No extra RNG.
 static boolean inFront(Weather w,Weather.Drop d){
  if(d.type!=0)return false;
  // Regular rain keeps its original phase through all icon crossings.
  if(w.mode==1)return d.p<6f*.35f;
  return w.mode==0 && (((int)(d.p*(8f/6f)))&1)==0;
 }
 static float snowStep(Weather w,int type,float step){
  return w.mode==0&&type==0?step*SNOW_SPEED:step;
 }
 static float snowTarget(float n){return scaleRate(0,n);}
 static float scaleRate(int m,float n){
  int p=MotionDensity.percent(m);return p==100?n:n*(p*.01f);
 }
 static int count(Weather w,int old){
  if(w.mode==2)return Math.min(320,Math.round(old*1.50f));
  if(w.mode==1&&w.level==2)return 425;
  if(w.mode==4)return w.level==0?222:w.level==1?378:582;
  if(w.mode==5)return w.level==0?149:w.level==1?248:380;
  if(w.mode==12)return w.level==0?122:w.level==1?176:236;
  if(w.mode==15)return w.level==0?156:w.level==1?275:348;
  int baseline=w.level==0?Math.round(old*1.13f):old;
  return w.mode==0?Math.round(baseline*1.5f):baseline;
 }
 static final class State {float dx,energy; int last,slide,step,dir;}
 static final WeakHashMap<Weather.Roof,State> states=new WeakHashMap<>();
 static long moving;
 static void begin(Weather w){
  if(w.root!=null){HomePulse.measure(w);local.reset();w.transformMatrixToLocal(local);}
 }
 static void locate(Weather w,Weather.Roof b,View v,float size){
  if(v.getVisibility()!=View.VISIBLE||v.getAlpha()<=.02f)return;
  View art=IconFit.edge(v,size*w.scale,pts,w.frame);
  if(art!=v&&art.getAlpha()<=.02f)return;
  map.reset();art.transformMatrixToGlobal(map);
  map.mapPoints(pts);local.mapPoints(pts);
  float width=(pts[2]-pts[0])/w.scale;
  if(!(width>=6&&width<=165))return;
  float x=pts[0]/w.scale,y=(pts[1]+pts[3])/(2*w.scale);
  if(!Float.isFinite(x)||!Float.isFinite(y))return;
  if(HomePulseRules.roofX!=0||HomePulseRules.roofY!=0||HomePulseRules.roofWidth!=0){
   x=HomePulseRules.left(x,width,HomePulseRules.roofX,HomePulseRules.roofWidth);
   y=HomePulseRules.top(y,width,HomePulseRules.roofY);
   width=HomePulseRules.span(width,HomePulseRules.roofWidth);
  }
  float dy=y-b.y,dw=width-b.w;
  float dx=x-b.x+dw*.5f;
  HomePulse.icon(w,dx,dy,dw);
  boolean continuous=w.frame>0&&b.seen==w.frame-1&&Math.abs(dx)<180&&Math.abs(dy)<180;
  if(continuous&&(Math.abs(dx)>.25f||Math.abs(dy)>.25f||Math.abs(dw)>.25f))moving=android.os.SystemClock.uptimeMillis()+170;
  if(w.water||w.mode==0||w.mode==15){
   State s=states.get(b);if(s==null){s=new State();states.put(b,s);}
   if(!continuous||w.frame-s.last>4){s.dx=0;s.energy*=.5f;}
   float mag=(float)Math.hypot(dx,dy)+Math.abs(dw)*1.4f;
   if(continuous&&mag>.30f){s.dx+=dx;s.energy=s.energy*.90f+mag;s.last=w.frame;}
   else s.energy*=.85f;
   if(w.water){
    if(!continuous){s.slide=0;}
    else if(Math.abs(dx)>.6f){
     // Fluid back-and-forth inertia: immediately reverses direction when sliding back.
     s.dir=dx>0?-1:1;
     s.slide=Math.max(s.slide,mag>=8f?6:4);
    }
    if(s.slide>0&&s.step!=w.tick&&s.dir!=0){
     s.step=w.tick;s.slide--;
     int edge=s.dir>0?16:0;
     // Gently drain the pushed outer edge so water slides off the side cleanly.
     b.snow[edge]*=.58f;
     for(int i=s.dir>0?15:1;i>=0&&i<=16;i-=s.dir){
      float amount=b.snow[i]*.52f;
      b.snow[i]-=amount;
      b.snow[i+s.dir]+=amount;
     }
     b.changed=true;
    }
    w.place(b,x,y,width);return;
   }
   float thresh=Math.max(19f,width*.37f);
   if((mag>=5.5f||Math.abs(s.dx)>=thresh||s.energy>=thresh*1.05f)&&w.tick>=b.shedAfter){
    boolean full=Math.abs(s.dx)>=thresh*1.15f||Math.abs(dx)>=12f||mag>=14f;
    float[] line=w.surface(b);float left=w.snowLeft(b),step=w.snowWidth(b)/16;
    float dir=Math.abs(s.dx)>1f?Math.signum(s.dx):(dx>=0?1f:-1f);
    float dropScale=full?1f:.18f;
    for(int i=1;i<16;i+=3){
     float mass=(b.snow[i]+b.snow[i-1]+b.snow[i+1]+(i==13?b.snow[15]+b.snow[16]:0))*dropScale;
     if(mass<.28f||w.air.size()>=MotionDensity.scaled(w.mode,396))continue;
     w.add(left+i*step,line[i*2],dir*(.22f+i*.045f),-.15f-(i%4)*.14f,Math.min(3.4f,1.35f+mass*.18f),2,b);
    }
    if(full){Arrays.fill(b.snow,0f);}
    else{
     float rem=0f;
     for(int i=0;i<=16;i++){b.snow[i]*=.82f;rem+=b.snow[i];}
     if(rem<.25f)Arrays.fill(b.snow,0f);
    }
    b.changed=true;b.shedAfter=w.tick+(full?16:4);
    s.dx=0;s.energy=0;
   }
   // Suppress the previous per-frame release, keeping its collision travel.
   int until=b.shedAfter;b.shedAfter=Integer.MAX_VALUE;w.place(b,x,y,width);b.shedAfter=until;
  }else w.place(b,x,y,width);
 }
 static void schedule(Weather w,long delay){
  if(HomePulse.delay(w))return;
  View v=w;
  if(w.root!=null&&android.os.SystemClock.uptimeMillis()<moving)v.postInvalidateOnAnimation();
  else v.postInvalidateDelayed(delay);
 }
 static long start,elapsed;static int frames,mode=-1,refracted,total;static boolean lens;
 static String result="No sample yet",error="";
 static void start(Weather w){
  if(w.root==null)return;
  if(mode!=w.mode||lens!=w.lens){frames=total=refracted=0;elapsed=0;mode=w.mode;lens=w.lens;result="Sampling";}
  start=System.nanoTime();
  HomePulse.start(w);
 }
 static void end(Weather w){
  if(w.root==null)return;
  HomePulse.end(w);
  elapsed+=System.nanoTime()-start;total+=w.air.size();
  if(++frames==30){
   result="Mode "+mode+" · Lens "+(lens?"on":"off")+" · "+total/30+" particles\n"+Math.round(elapsed/300000.)/100.+" ms/draw · "+refracted/30+" lens draws/frame";
   elapsed=0;frames=total=refracted=0;
  }
 }
 static void failure(Throwable t){error="\nDrawing stopped · "+t.getClass().getSimpleName();}
 static String reply(String s){return s+"\n"+result+error+HomePulse.reply();}
}
