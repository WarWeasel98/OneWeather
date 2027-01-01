package dev.oneweather.trial;
import android.graphics.*;
import android.graphics.drawable.Drawable;
import android.os.SystemClock;
import android.animation.ValueAnimator;
import android.view.View;

// The card has its own clock and paint. It never creates a launcher Weather instance.
final class DashboardScene extends Drawable implements Runnable {
 final Dashboard ui;
 final Paint p=new Paint(1);
 final Path clip=new Path(),ridge=new Path(),bolt=new Path();
 final Rect viewport=new Rect();
 final View host;
 Shader sky,glow,shade,mist;
 int phase=-1,mode=-1;
 boolean saver;
 static final int[][] colors={
  {0xff081b40,0xff354e83,0xffb88493},
  {0xff355885,0xfff6a78b,0xffffda99},
  {0xff1264a6,0xff65bdf0,0xffd0ecff},
  {0xff342d69,0xffe37a70,0xffffbd78}};
 DashboardScene(Dashboard d,View v){
  ui=d;host=v;
  shade=new LinearGradient(0,0,295,45,new int[]{0xe309152b,0xa5101c33,0x00162644},null,Shader.TileMode.CLAMP);
  mist=new RadialGradient(0,0,1,new int[]{0xefffffff,0x99d9e5ff,0x00b5cdee},null,Shader.TileMode.CLAMP);
  bolt.moveTo(271,68);bolt.lineTo(245,99);bolt.lineTo(257,97);bolt.lineTo(234,134);
 }
 static int phase(Solar s,long now,int start,int end){
  long rise=s.rise,set=s.set;
  if(rise<0&&s.label.startsWith("Polar"))return s.day?2:0;
  if(rise<0){
   java.util.Calendar cal=java.util.Calendar.getInstance();cal.setTimeInMillis(now);
   int t=cal.get(11)*60+cal.get(12);
   if(Math.min(Math.abs(t-start),1440-Math.abs(t-start))<30)return 1;
   if(Math.min(Math.abs(t-end),1440-Math.abs(t-end))<30)return 3;
  }else{
   if(Math.abs(now-rise)<1800000L)return 1;
   if(Math.abs(now-set)<1800000L)return 3;
  }
  return s.day?2:0;
 }
 void sync(Solar s,long now){
  android.content.SharedPreferences pref=ui.a.prefs;
  boolean custom=pref.getInt("customSky",0)==1;
  int next=phase(s,now,custom?pref.getInt("sunStart",360):360,custom?pref.getInt("moonStart",1080):1080);
  if(next!=phase){
   phase=next;
   sky=new LinearGradient(0,0,0,148,colors[next],null,Shader.TileMode.CLAMP);
   glow=new RadialGradient(263,63,76,next==0?0x99d1e6ff:0xdffff0a3,0x00fff5db,Shader.TileMode.CLAMP);
  }
  mode=Sync.source(pref)==0?ui.a.mode:FeedStatus.remaining(pref)>0?Update.mode(pref):-1;
  saver=pref.getInt("owSaver",0)==1;
  invalidateSelf();
 }
 public void run(){if(ui.page==0&&ui.a.visible&&host.getLocalVisibleRect(viewport))invalidateSelf();}
 public int getOpacity(){return PixelFormat.TRANSLUCENT;}
 public void setAlpha(int n){}
 public void setColorFilter(ColorFilter f){}
 protected void onBoundsChange(Rect r){clip.reset();clip.addRoundRect(new RectF(r),ui.dp(24),ui.dp(24),Path.Direction.CW);}
 static final float[] FAR={0,115,40,99,89,130,132,87,192,135,219,119,251,139,302,92,335,109,340,106};
 static final float[] MID={0,128,53,151,103,121,158,144,193,122,247,154,292,133,340,99};
 static final float[] BANK={0,125,90,149,131,142,202,164,139,166,176,170,47,178,0,171};
 static final float[] RIGHT={340,133,294,158,326,161,280,166,340,171};
 void land(Canvas c,int color,float[] pts){
  ridge.rewind();ridge.moveTo(pts[0],pts[1]);for(int i=2;i<pts.length;i+=2)ridge.lineTo(pts[i],pts[i+1]);
  if(pts==FAR||pts==MID){ridge.lineTo(340,200);ridge.lineTo(0,200);}
  ridge.close();p.setColor(color);c.drawPath(ridge,p);
 }
 public void draw(Canvas c){
  if(sky==null)return;
  Rect r=getBounds();c.save();c.clipPath(clip);c.scale(r.width()/340f,r.height()/200f);
  float t=SystemClock.uptimeMillis()%7200000L*.001f;
  boolean snow=mode==0||mode==15,storm=mode==4||mode==5,rain=storm||mode==1||mode==12||mode==13||mode==14||mode==16||mode==17;
  boolean cloud=snow||rain||mode==7||mode==8,fog=mode==2||mode==9||mode==10||mode==15;
  boolean live=(cloud||fog)&&ValueAnimator.areAnimatorsEnabled()&&ui.page==0&&ui.a.visible&&host.getLocalVisibleRect(viewport);
  if(!live)t=0;
  p.setAlpha(255);p.setShader(sky);c.drawRect(0,0,340,200,p);p.setShader(null);
  if(phase==0&&!storm){p.setColor(0xafffffff);for(int i=0;i<63;i++)c.drawCircle(4+i*83%332,5+i*37%110,i%5==0?.85f:.46f,p);}
  if(mode>=0&&!storm&&mode!=8&&mode!=15){
   p.setAlpha(255);p.setShader(glow);c.drawRect(0,0,340,150,p);p.setShader(null);
   p.setColor(phase==0?0xfffdf5d9:0xfffff4bc);
   c.save();c.translate(263,63);c.scale(1,200f*r.width()/(340*r.height()));c.drawCircle(0,0,21,p);c.restore();
  }
  land(c,phase==2?0xff7497b2:0xff53608b,FAR);land(c,phase==2?0xff376988:0xff283960,MID);
  p.setColor(phase==2?0xff478caf:0xff36496e);c.drawRect(0,154,340,200,p);
  for(int i=0;i<42;i++){
   float y=155+i,x=263+(i*173%43-21)*(.25f+i*.031f);
   p.setColor(i%3==1?0x987eadd9:0x9affdcb3);c.drawRect(x-7,y,x+2+i%9,y+.61f,p);
  }
  land(c,0xff102441,BANK);land(c,0xff102441,RIGHT);
  for(int i=0;i<67;i++){float x=i<50?i*3:340-(i-50)*2.5f,y=i<50?127+i*.45f+5*(float)Math.sin(i*.083):137+(340-x)*.56f;
   ridge.rewind();ridge.moveTo(x-4,y+6);ridge.lineTo(x,y-4-(i*17)%13);ridge.lineTo(x+4,y+6);c.drawPath(ridge,p);}
  if(cloud||fog){
   c.drawColor(mode==2?0x55cc9450:storm?0x9904152e:mode==7||mode==12?0x1009182b:0x44091a32);
   p.setShader(mist);
   for(int i=0;i<(fog?15:mode==7||mode==12?6:14);i++){
    c.save();c.translate((i*179+t*(4+i%3))%560-110,fog?27+i*47%173:17+i*37%63);
    c.scale(fog?110:49+i%4*10,15+i%13);p.setAlpha(fog?64:storm?83:126);c.drawCircle(0,0,1,p);c.restore();
   }
   p.setShader(null);
  }
  if(storm&&live&&!saver){float flash=Math.max(0,1-t%7*3);if(flash>0){
    c.drawColor(((int)(flash*55)<<24)|0xd6e7ff);p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(1.6f);p.setColor(0xffdeefff);p.setAlpha((int)(flash*255));c.drawPath(bolt,p);p.setStyle(Paint.Style.FILL);}}
  if(snow||rain){
   p.setStrokeWidth(1);
   for(int i=0;i<(storm||mode==15?90:mode==12?22:56);i++){
    float x=(i*131)%340,y=(i*97+t*(snow?17+i%21:130+i%67))%220-12;
    p.setColor(i%3==0?0xccffffff:0x80d8edff);
    if(snow||mode==14||mode==13&&i%2==0)c.drawCircle(x+3*(float)Math.sin(t+i),y,.7f+i%3*.5f,p);
    else c.drawLine(x,y,x-(storm?4:1),y+5+i%5,p);
   }
  }
  p.setAlpha(255);p.setShader(shade);c.drawRect(0,0,340,200,p);p.setShader(null);c.restore();
  unscheduleSelf(this);if(live)scheduleSelf(this,SystemClock.uptimeMillis()+(saver?84:42));
 }
}
