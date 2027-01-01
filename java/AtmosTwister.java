package dev.oneweather.trial;
import android.graphics.*;
import android.util.Base64;
import static java.lang.Math.*;

final class AtmosTwister {
 // Unit space is 360 across. Share the same curve with weather physics.
 static double track(double t){
  t*=.75;
  return 180-94.5*cos(.69*t+.25*sin(1.32*t)+.075*sin(2.2*t));
 }
 static double offset(double h,double real,double base){
  double t=real*.75,s=1-h;
  double lag=(.48+.13*sin(1.31*t))*pow(s,1.35);
  double bend=4*h*s*(23*sin(2.12*t-3.5*s+.55*sin(.8*t))+9*sin(3.18*t-6*s));
  double foot=s*s*(12*sin(3.4*t+.55*sin(t))+6*sin(5.23*t));
  return track(real-lag)-base+.30*(bend+foot);
 }
 static final int ROWS=32;
 static float axis(Weather w,float h){
  if(w.twCurve==null||w.twTick!=w.tick){
   if(w.twCurve==null)w.twCurve=new float[ROWS+1];
   double time=w.tick/60.,base=track(time),g=w.growth();
   for(int i=0;i<=ROWS;i++)w.twCurve[i]=(float)(base+g*offset(i/(double)ROWS,time,base));
   w.twTick=w.tick;
  }
  float z=max(0f,min(1f,h))*ROWS;
  int i=min(ROWS-1,(int)z);
  return w.twCurve[i]+(z-i)*(w.twCurve[i+1]-w.twCurve[i]);
 }
 static volatile Bitmap[] vapor;
 static boolean started;
 static synchronized void prepare(){
  if(started)return;
  started=true;
  new Thread(AtmosTwister::decode,"OneWeather vapor").start();
 }
 static void decode(){
  try{
   Bitmap[] frames=new Bitmap[40];
   for(int i=0;i<frames.length;i++){
    byte[] data=Base64.decode(AtmosVapor.frame(i),Base64.DEFAULT);
    frames[i]=BitmapFactory.decodeByteArray(data,0,data.length);
    if(frames[i]==null)return;
   }
   vapor=frames;
  }catch(RuntimeException | OutOfMemoryError e){/* Original funnel is the fallback. */}
 }
 static final float[] mesh=new float[4*(ROWS+1)];
 static final Paint brush=new Paint(Paint.FILTER_BITMAP_FLAG|Paint.ANTI_ALIAS_FLAG);
 static boolean draw(Weather w,Canvas c){
  Bitmap[] frames=vapor;
  if(frames==null){prepare();return false;}
  float height=w.height07(),floor=w.floor07();
  for(int j=0;j<=ROWS;j++){
   float h=1-j/(float)ROWS,y=floor-height*h,x=axis(w,h),r=w.radius07(h)*(44f/31);
   int i=4*j;mesh[i]=x-r;mesh[i+1]=y;mesh[i+2]=x+r;mesh[i+3]=y;
  }
  int frame=(w.tick/3)%frames.length;
  brush.setAlpha(255);
  c.drawBitmapMesh(frames[frame],1,ROWS,mesh,0,null,0,brush);
  return true;
 }
}
