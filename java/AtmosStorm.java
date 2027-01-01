package dev.oneweather.trial;
import android.graphics.*;
import static java.lang.Math.*;

// S2 uses the original strike path and icon clipping for both pulses.
final class AtmosStorm {
 static final Paint light=new Paint(1);
 static final PathMeasure measure=new PathMeasure();
 static final float[] pt=new float[2];
 static {
  light.setShader(new RadialGradient(0,0,1,new int[]{0xffddf4ff,0x96a1d3ff,0x00588aff},new float[]{0,.42f,1},Shader.TileMode.CLAMP));
 }
 static boolean repeat(Weather w){return w.startBolt%3==1;}
 static void branch(Weather w){
  if(w.mode!=4)return;
  measure.setPath(w.channel,false);
  float len=measure.getLength();
  for(int i=0;i<3;i++){
   if(!measure.getPosTan(len*(.19f+.21f*i),pt,null))continue;
   float x=pt[0],y=pt[1],fall=min(75,(w.endY-y)*.68f);
   if(fall<9)continue;
   float side=x<50?1:x>310?-1:((w.startBolt+i)&1)==0?1:-1;
   w.forks.moveTo(x,y);
   for(int j=1;j<=12;j++){
    float f=j/12f;
    float bend=(float)(sin(j*1.77+i+w.startBolt)*3+sin(j*.56+i)*5);
    w.forks.lineTo(x+side*(fall*.68f*f+bend),y+fall*f);
   }
  }
  measure.setPath(null,false);
 }
 static void bloom(Canvas c,float x,float y,float rx,float ry,float alpha){
  if(alpha<1)return;
  light.setAlpha(min(255,round(alpha)));
  int n=c.save();c.translate(x,y);c.scale(rx,ry);c.drawCircle(0,0,1,light);c.restoreToCount(n);
 }
 static float flash(Weather w,Canvas c,long age){
  if(w.mode!=4)return Weather.brightness(age);
  if(age<0||age>=520)return 0;
  float p=age<100?.24f+.0076f*age:(float)exp(-(age-100)/113.);
  if(repeat(w)&&age>=300)p=max(p,.79f*(float)exp(-(age-300)/103.));
  float x=max(54,min(306,w.endX+54*(float)sin(w.startBolt)));
  bloom(c,x,54,124,63,122*p);
  bloom(c,360-x,42,91,40,52*(float)exp(-abs(age-155)/115.));
  return p;
 }
}
