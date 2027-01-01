package dev.oneweather.trial;
import android.graphics.*;
import android.content.Intent;
import java.util.*;
final class Sky {
 static String spec="";
 static boolean automatic,day;
 static long minute=Long.MIN_VALUE;
 static void select(Intent i){
  if(i.getBooleanExtra("probe",false))return;
  configure(i.getStringExtra("owSchedule"),i.getBooleanExtra("auto",false));
 }
 static void configure(String value,boolean auto){
  spec=value==null?"":value;automatic=auto;minute=Long.MIN_VALUE;
 }
 static boolean night(int mode,long now){
  if(!automatic&&(mode==6||mode==11))return mode==11;
  if(minute!=now/60000){day=Solar.at(spec,now).day;minute=now/60000;}
  return !day;
 }
 static final WeakHashMap<Weather,Sky> scenes=new WeakHashMap<>();
 static final Paint warm=gradient(65,new int[]{0xfffffff8,0xfffff5bc,0xedffcf69,0x6bffbc55,0x25ffab44,0x00ffab44},new float[]{0,.20f,.219f,.32f,.63f,1});
 static final Paint cool=gradient(46,new int[]{0x559abfff,0x439abfff,0x009abfff},new float[]{0,.3f,1});
 static final Paint white=new Paint(1);
 static final Path moon=new Path();
 static {
  Path cut=new Path();cut.addCircle(6,-6,14,Path.Direction.CW);
  moon.addCircle(0,0,14,Path.Direction.CW);moon.op(cut,Path.Op.DIFFERENCE);
 }
 static Paint gradient(float r,int[] colors,float[] stops){
  Paint p=new Paint(1);p.setShader(new RadialGradient(0,0,r,colors,stops,Shader.TileMode.CLAMP));return p;
 }
 boolean night;
 int last=-1;float[] x,y,v,drift; Random random;
 static void draw(Weather w,Canvas c){
  int m=w.mode;
  if(m!=16&&(!w.sunlight||(m!=6&&m!=7&&m!=11&&m!=17)))return;
  Sky s=scenes.get(w);if(s==null){s=new Sky();scenes.put(w,s);}
  if(m==16){s.ice(w,c);return;}
  long now=System.currentTimeMillis();
  s.night=night(m,now);
  // Same screen anchor for clear skies, partly cloudy and showers.
  float y=Math.max(Atmos.top(w)+19,Math.min(62,w.H*.085f));
  if(w.H<y+16)return;
  int n=c.save();c.translate(270f,y);
  int alpha=m==17?180:m==7?222:255;
  if(s.night){
   cool.setAlpha(alpha);c.drawCircle(0,0,46,cool);
   white.setColor(0xffe2f3ff);white.setAlpha(alpha);c.drawPath(moon,white);
  }else{
   warm.setAlpha(alpha);c.drawCircle(0,0,65,warm);
   white.setColor(0xfffffce3);white.setAlpha(alpha/2);c.drawCircle(0,0,13,white);
  }
  c.restoreToCount(n);
 }
 void reset(int i,float height){
  x[i]=random.nextFloat()*360;y[i]=-2-random.nextFloat()*height;
  v[i]=4+random.nextFloat()*2;drift[i]=random.nextFloat()*.8f-.4f;
 }
 void ice(Weather w,Canvas c){
  if(x==null){
   int n=Math.min(38,Math.max(10,(int)(w.H/21)));random=new Random();
   x=new float[n];y=new float[n];v=new float[n];drift=new float[n];
   for(int i=0;i<n;i++)reset(i,w.H);
  }
  int steps=Math.max(0,Math.min(4,w.tick-last));last=w.tick;
  white.setColor(0xe9cef4ff);
  for(int i=0;i<x.length;i++){
   for(int j=0;j<steps;j++){
    float prev=y[i];x[i]+=drift[i];y[i]+=v[i];v[i]=Math.min(7,v[i]+.24f);
    if(y[i]>prev&&prev>=-8&&y[i]>=0){
     float top=Float.MAX_VALUE;
     for(int k=0;k<w.roofs.size();k++){
      Weather.Roof b=w.roofs.get(k);
      if(b.seen!=w.frame||x[i]<b.x||x[i]>b.x+b.w)continue;
      float t=b.y-1;
      if(prev<t&&y[i]>=t)top=Math.min(top,t);
     }
     if(top<Float.MAX_VALUE){
      y[i]=top;v[i]=-2.1f-random.nextFloat()*1.2f;
      drift[i]=(random.nextBoolean()?1:-1)*(1.4f+random.nextFloat());
     }
    }
    if(y[i]>w.H||x[i]<-2||x[i]>362)reset(i,42);
   }
   if(y[i]>=0)c.drawCircle(x[i],y[i],.72f+.12f*(i%3),white);
  }
 }
}
