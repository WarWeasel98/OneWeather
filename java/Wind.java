package dev.oneweather.trial;
import android.graphics.*;
import static java.lang.Math.*;

final class Wind {
 // All distances use the 540 px reference preview. Keep density proportional on short panels.
 private static final int LIMIT=166;
 private static final Wind renderer=new Wind();
 private final Paint p=new Paint(Paint.ANTI_ALIAS_FLAG);
 // Small, tapered grains aligned with the existing air current. Cached once.
 private final Path[] fleck=new Path[3];
 private final Path strand=new Path(),chip=new Path();
 private final Matrix matrix=new Matrix();
 private final Shader mist=new RadialGradient(0,0,1,0x30d3e3f5,0x00c3d2f0,Shader.TileMode.CLAMP);
 private final Shader plume=new LinearGradient(0,0,1,0,new int[]{0x00e6faff,0xffe6faff,0x00e6faff},new float[]{0,.61f,1},Shader.TileMode.CLAMP);
 private final Shader dust=new LinearGradient(-1,0,0,0,0x00e4f5ff,0xa0e4f5ff,Shader.TileMode.CLAMP);
 private final Shader sand=new LinearGradient(-1,0,0,0,0x00e3b78d,0xa0e3b78d,Shader.TileMode.CLAMP);
 private double[] x=new double[LIMIT],y=new double[LIMIT],z=new double[LIMIT],phase=new double[LIMIT];
 private long seed=32;
 private double random(){seed=seed*16807%2147483647;return seed/2147483647.;}
 Wind(){
  for(int i=0;i<LIMIT;i++){x[i]=780*random();y[i]=random();z[i]=random();phase[i]=random()*6.28;random();}
  for(int k=0;k<3;k++){
   Path grain=fleck[k]=new Path();
   float bend=(k-1)*.19f;
   grain.moveTo(-2.12f,bend);
   grain.lineTo(-.52f,-.49f);
   grain.lineTo(.81f,-.62f+bend*.4f);
   grain.lineTo(1.63f,-bend);
   grain.lineTo(.72f,.49f);
   grain.lineTo(-.38f,.56f+bend*.5f);
   grain.close();
  }
  chip.moveTo(-2,0);chip.lineTo(0,-1.6f);chip.lineTo(2,0);chip.lineTo(.4f,1);chip.close();
 }
 static int profile;
 static void configure(android.content.Intent i){
  if(i.getBooleanExtra("probe",false))return;
  profile=i.getBooleanExtra("auto",false)?i.getIntExtra("owWind",0)&7:0;
 }
 static boolean active(Weather w){return profile!=0&&WindProfile.eligible(w.mode);}
 static void overlay(Weather w,Canvas c){
  if(active(w))renderer.flow(c,w.H,w.tick,profile);
 }
 static void draw(Weather w,Canvas c){renderer.flow(c,w.H,w.tick,profile==0?2:profile);}
 // Integrate each short gust so the particles never reverse when the burst ends.
 static double rush(double seconds){
  double cycle=floor(seconds/5.6),u=min(1,(seconds-5.6*cycle)/1.35);
  return cycle+u*u*(3-2*u);
 }
 static double burst(double seconds){
  double u=min(1,(seconds%5.6)/1.35);
  return 4*u*(1-u);
 }
 private static float curve(double x,double y,double t){
  return (float)(y+28*sin(.007*x+.009*y-1.9*t)+11*cos(.016*x+.005*y-3*t)+15*sin(.003*y+2*t));
 }
 // A steady prevailing wind plus local eddies. Integrate velocity analytically
 // so a slow frame never resets a gust or changes the long term drift.
 private static double band(double row,double t){return 15*row+(1.21+.36*row)*t;}
 private double eddy(int i,double t){return phase[i]+(1.65+z[i]*1.4)*t;}
 double travel(int i,double t){
  return 60+425*t*(.61+.66*z[i])+26*sin(band(y[i],t))+19*sin(eddy(i,t));
 }
 // Leave room for gusts within the existing particle budget, including tall screens.
 static int density(int level,double h,boolean peak){
  int full=min(LIMIT,max(60,(int)round(166*h/1170)));
  double fraction=level==1?.43:level==3?.87:.72;
  return (int)round(full*(peak?min(1,fraction+.21):fraction));
 }
 // Keep elapsed distance continuous when the report changes on the same sky.
 private int lastTick=-1, lastStyle=-1;
 private double phaseOffset,previousTime;
 double clock(int tick,int style){
  double seconds=tick/30.,rate=(style&3)==3?1.32:(style&3)==2?1:.64;
  double absolute=seconds*rate+((style&4)!=0?1.15*rush(seconds):0);
  if(tick<lastTick||lastTick<0)phaseOffset=0;
  else if(lastStyle!=style){
   double prior=lastTick/30.;
   phaseOffset=previousTime-(prior*rate+((style&4)!=0?1.15*rush(prior):0));
  }
  lastTick=tick;lastStyle=style;
  return previousTime=absolute+phaseOffset;
 }
 void flow(Canvas c,float height,int tick,int style){
  int level=style&3;
  boolean gusty=(style&WindProfile.GUST)!=0;
  double seconds=tick/30.,power=gusty?burst(seconds):0;

  double t=clock(tick,style),h=height*1.5;
  if(level==0&&power<=0)return;
  int save=c.save();
  c.scale(2f/3,2f/3);
  int bands=min(11,max(3,(int)round(h/130)));
  for(int g=0;g<bands;g++){
   double local=band((80+g*127)/(130.*bands),t);
   double gust=.5+.5*cos(local);
   float X=(float)((g*347+60+425*t*(.92+.13*sin(g))+26*sin(local))%960-180);
   float Y=(float)((80+g*127)*h/(130*bands)+36*sin(g*31));
   float len=(float)(150+gust*90);
   if(X+len<0||X-len>540)continue;
   c.save();c.translate(X,curve(X,Y,t));c.rotate((float)toDegrees(.16*cos(.007*X+.009*Y-1.9*t)));
   c.scale(len,len*.18f);p.setStyle(Paint.Style.FILL);p.setColor(-1);p.setShader(mist);
   c.drawRect(-1,-1,1,1,p);c.restore();
   p.setStyle(Paint.Style.STROKE);p.setShader(plume);
   for(int j=0;j<3;j++){
    float a=X-90+j*27,w=len*(.9f-.17f*j);
    if(a+w<0||a>540)continue;
    matrix.setScale(w,1);matrix.postTranslate(a,0);plume.setLocalMatrix(matrix);
    p.setStrokeWidth(j==0?2.1f:1.1f);p.setAlpha((int)(255*.55*(.65+.35*sin(g+4*t+j))*(1-j*.17)));
    strand.rewind();
    for(int m=0;m<=32;m++){
     float u=a+w*m/32,v=(float)(curve(u,Y,t)+j*8*sin(u*.012-t*3+g)+j*7);
     if(m==0)strand.moveTo(u,v);else strand.lineTo(u,v);
    }
    c.drawPath(strand,p);
   }
  }
  p.setStyle(Paint.Style.FILL);
  int steady=level==0?0:density(level,h,false);
  int count=power>0?steady+(int)round(power*(density(level,h,true)-steady)):steady;
  count=MotionDensity.scaled(3,count);
  if(count>x.length){
   int old=x.length,cap=LIMIT*MotionDensity.STUDIO/100;
   x=java.util.Arrays.copyOf(x,cap);y=java.util.Arrays.copyOf(y,cap);
   z=java.util.Arrays.copyOf(z,cap);phase=java.util.Arrays.copyOf(phase,cap);
   for(int i=old;i<cap;i++){x[i]=780*random();y[i]=random();z[i]=random();phase[i]=random()*6.28;random();}
  }
  for(int i=0;i<count;i++){
   double s=phase[i],base=h*y[i];
   float X=(float)((x[i]+travel(i,t))%780-120);
   if(X< -15||X>580)continue;
   float Y=(float)(curve(X,base,t)+12*cos(s+4*t)+(power>0?power*16*sin(s+X*.029-5*t):0));
   if(Y< -14||Y>h+14)continue;
   boolean debris=i%10==0;
   double gust=.5+.5*cos(eddy(i,t));
   float r=(float)(1.2+z[i]*z[i]*2.05),tail=(float)(4+r*(3+gust*4));
   int alpha=(int)(255*.94*(.71+.29*cos(t*4+s)));
   c.save();c.translate(X,Y);c.rotate((float)toDegrees(.196*cos(X*.007+base*.009-1.9*t)-.17*sin(X*.016+base*.005-3*t)));
   p.setColor(-1);p.setAlpha(alpha);p.setShader(debris?sand:dust);
   c.save();c.scale(tail,r);c.drawRect(-1,-.52f,0,.52f,p);c.restore();
   p.setShader(null);p.setColor((alpha<<24)|(debris?0xe3b78d:0xe4f5ff));
   if(debris){
    c.rotate((float)toDegrees(s+t*6));c.scale(r*1.7f,r*(float)(.38+.62*abs(cos(s+t*6))));c.drawPath(chip,p);
   }else{
    float stretch=.90f+.24f*(float)y[i];
    c.scale(r*stretch,r/stretch);
    c.drawPath(fleck[i%3],p);
   }
   c.restore();
  }
  c.restoreToCount(save);
 }
}
