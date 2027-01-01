package dev.oneweather.trial;
import android.graphics.*;

// Soft layers in the same 360 unit space as the launcher and Studio.
final class Veil {
 static final class Layers {
  static final Paint mist=new Paint(1),grit=new Paint(1);
  static final Shader winter=cloud(0xffe8f5ff),haze=cloud(0xfff4daba),dust=cloud(0xffdfa462);
  static float[] grains=new float[4*288];
  static Shader cloud(int color){
   return new RadialGradient(0,0,1,new int[]{color,color&0x89ffffff,color&0x00ffffff},
    new float[]{0,.52f,1},Shader.TileMode.CLAMP);
  }
 }
 // Keep the existing 3 draw calls, even with a denser foreground.
 static int grainCount(float height,int level,boolean saver){
  int base=Math.max(12,Math.min(96,Math.round(height/9)));
  int perLayer=Math.round(base*(level==0?1.6f:level==1?2.25f:3f));
  return saver?(perLayer*2+2)/3:perLayer;
 }
 static float drift(int level){return level==0?1.30f:level==1?1.55f:1.80f;}
 static float velocity(int layer,int n,float multiplier){
  return (1.72f+1.11f*layer+(n*37%29)*.086f)*multiplier;
 }
 // F1 is one horizontally repeating tile with a fixed vertical density profile.
 static final class Fog {
  static final Paint paint=new Paint(2);
  static {
   byte[] bytes=android.util.Base64.decode(VeilTexture.tile(),0);
   Bitmap tile=BitmapFactory.decodeByteArray(bytes,0,bytes.length);
   paint.setShader(new BitmapShader(tile,Shader.TileMode.REPEAT,Shader.TileMode.CLAMP));
  }
  static void draw(Canvas c,float h,float t,float fade){
   float offset=(t*.54f)%480;
   paint.setAlpha(Math.round(255*fade));
   int save=c.save();
   c.translate(offset,0);
   c.scale(3,h/260f);
   c.drawRect(-offset/3,0,(360-offset)/3,260,paint);
   c.restoreToCount(save);
  }
 }
 static void draw(Weather w,Canvas c){
  boolean dust=w.mode==2,blizzard=w.mode==15,fog=w.mode==9;
  if((!dust&&!blizzard&&!fog&&w.mode!=10)||w.H<=0)return;
  float h=w.H,t=w.tick;
  float fade=Math.min(1f,Math.max(0,t/36f));
  if(fade<=0)return;
  if(fog){Fog.draw(c,h,t,fade);return;}
  Paint p=Layers.mist;
  p.setShader(blizzard?Layers.winter:dust?Layers.dust:Layers.haze);
  // Paired plumes wrap outside the viewport. Lower dust banks carry more color.
  for(int j=0;j<4;j++){
   float y=h*(blizzard?.34f+j*.19f:dust?.30f+j*.215f:.10f+j*.275f);
   float speed=(blizzard?1.26f:dust?.79f:.29f)*(1+((j*3)%4)*.19f);
   p.setAlpha(Math.round(fade*(blizzard?41+j*11:dust?46+10*j:52+4*j)));
   for(int k=0;k<2;k++){
    float x=(t*speed+j*239+475*k+285)%950-295;
    if(x< -264||x>624)continue;
    float drift=(float)Math.sin(t*.013+j*4.1+k*2)*h*(blizzard?.055f:.035f);
    int save=c.save();
    c.translate(x,y+drift);
    c.scale(264,h*(blizzard?.20f:dust?.265f:.32f));
    c.drawRect(-1,-1,1,1,p);
    c.restoreToCount(save);
   }
  }
  if(!dust)return;
  float boost=drift(w.level);
  // Three batched depths of windborne grit. Existing particles handle collisions.
  Paint g=Layers.grit;
  float[] v=Layers.grains;
  int count=MotionDensity.scaled(2,grainCount(h,w.level,HomePulse.saving()));
  if(count*4>v.length)v=Layers.grains=new float[4*288*MotionDensity.STUDIO/100];
  for(int layer=0;layer<3;layer++){
   g.setColor(layer==0?0xffe4a461:layer==1?0xffffce84:0xffffd9a0);
   g.setAlpha(Math.round(fade*(100+layer*39)));
   g.setStrokeWidth(.62f+layer*.23f);
   for(int i=0;i<count;i++){
    int n=i*3+layer;
    float speed=velocity(layer,n,boost);
    float x=(n*157.7f+t*speed+12+11*(float)Math.sin(t*.042+n))%378-9;
    float phase=n*2.31f+t*(.026f+(n%7)*.004f);
    float y=h*((n*.618034f+.15f)%1f)+(float)Math.sin(phase)*(4+n%12);
    int a=i*4;
    v[a]=x;v[a+1]=y;v[a+2]=x+Math.min(7f,speed*(.40f+(n%5)*.09f));
    v[a+3]=y+.38f*(float)Math.cos(phase);
   }
   c.drawLines(v,0,count*4,g);
  }
 }
}
