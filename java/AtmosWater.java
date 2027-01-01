package dev.oneweather.trial;
import android.graphics.*;
import static java.lang.Math.*;
final class AtmosWater {
 static final Paint paint=new Paint(Paint.ANTI_ALIAS_FLAG|Paint.FILTER_BITMAP_FLAG);
 static final Matrix transform=new Matrix();
 static final Bitmap[] drops=new Bitmap[4];
 static final Bitmap bead;
 static double sq(double a){return a*a;}
 static int clamp(double a){return (int)max(0,min(255,a+.5));}
 // R4 profile sampled at twice preview resolution. Local origin is the head.
 static {
  int[] pixels=new int[20*64];
  for(int j=0;j<4;j++){
   double r=.49+j*.28,L=13*(.65+.14*j);
   for(int i=0;i<pixels.length;i++){
    double x=(i%20-9.5)*.5,y=(i/20-51.5)*.5;
    double rim=hypot(x/(r*1.7),y/(r*2.6));
    double a=.74*exp(-sq(x/r)-sq(y/L*1.6+.53))
     +.62*exp(-sq((rim-.77)/.24))+.88*exp(-(sq(x+.5*r)+sq(y+r))/(.5*r*r));
    pixels[i]=(clamp(a*(118+j*37))<<24)|0xc3e4f1;
   }
   drops[j]=Bitmap.createBitmap(pixels,20,64,Bitmap.Config.ARGB_8888);
  }
  for(int i=0;i<1024;i++){
   double x=(i%32-15.5)/13,y=(i/32-15.5)/13,r=hypot(1.07*x,.93*y);
   double b=exp(-sq((r-.82)/.17)),gl=exp(-(sq(x+.28)+sq(y+.41))*19),f=exp(-(sq(x-.14)+sq(y-.52))*8);
   double c=37+118*b+204*gl+134*f,a=min(1,max(0,(1.03-r)*13))*(.28+.47*b+.79*gl+.35*f);
   pixels[i]=(clamp(a*255)<<24)|(clamp(c)<<16)|(clamp(c+24)<<8)|clamp(c+43);
  }
  bead=Bitmap.createBitmap(pixels,32,32,Bitmap.Config.ARGB_8888);
 }
 static void pool(Canvas c,float x,float y,float radius){
  float scale=radius/13f;
  transform.setScale(scale,scale);
  transform.postTranslate(x-16*scale,y-16*scale);
  c.drawBitmap(bead,transform,paint);
 }
 static void draw(Canvas c,Weather.Drop d,float dy){
  if(d.type!=0){
   pool(c,d.x,d.y,max(.45f,min(2.6f,d.r*1.04f)));return;
  }
  int index=max(0,min(3,(int)((d.r-.4f)*3)));
  float angle=(float)toDegrees(atan2(-d.u,max(.25f,abs(dy))));
  transform.setTranslate(-10,-52);
  transform.postScale(.32f,.29f);
  transform.postRotate(angle);
  transform.postTranslate(d.x,d.y);
  c.drawBitmap(drops[index],transform,paint);
 }
}
