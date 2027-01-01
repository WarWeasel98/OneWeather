package dev.oneweather.trial;
import android.graphics.*;
import android.util.Base64;
import static java.lang.Math.*;

final class Atmos {
 static float top(Weather w){
  if(w.root==null)return 0;
  android.view.WindowInsets insets=((android.view.View)w).getRootWindowInsets();
  if(insets==null||w.scale<=0)return 30;
  return insets.getInsetsIgnoringVisibility(android.view.WindowInsets.Type.statusBars()|
      android.view.WindowInsets.Type.displayCutout()).top/w.scale;
 }
 static void legacy(Weather w,Canvas c){if(w.mode!=7&&w.mode!=8&&w.mode!=9)w.sky(c);}
 // Two cached skies allow an outgoing and incoming effect during transitions.
 static final class Deck {
  final int mode;
  final BitmapShader[] strips;
  Deck(int m){
   mode=m;
   strips=new BitmapShader[m==7||m==12||m==17?2:3];
   for(int j=0;j<strips.length;j++){
    byte[] bytes=Base64.decode(CloudTiles.data(j==2?40+m:m*2+j),Base64.DEFAULT);
    Bitmap tile=BitmapFactory.decodeByteArray(bytes,0,bytes.length);
    if(tile!=null)strips[j]=new BitmapShader(tile,Shader.TileMode.REPEAT,Shader.TileMode.CLAMP);
   }
  }
 }
 static volatile Deck current,previous;
 static volatile int pending=-1,loading=-1;
 static boolean working;
 static boolean cached(int m){
  Deck a=current,b=previous;return a!=null&&a.mode==m||b!=null&&b.mode==m;
 }
 static void prepare(Weather w){
  int m=w.mode;
  if(m==5)AtmosTwister.prepare();
  if(!w.cloudLayer||CloudTiles.speed(m)==0||cached(m)||loading==m||pending==m)return;
  synchronized(Atmos.class){
   if(cached(m)||loading==m)return;
   pending=m;
   if(working)return;
   working=true;
   Thread worker=new Thread(Atmos::load,"OneWeather clouds");
   worker.start();
  }
 }
 static void load(){
  for(;;){
   int m;
   synchronized(Atmos.class){
    m=pending;pending=-1;
    if(m<0){working=false;return;}
    loading=m;
   }
   Deck d=new Deck(m);
   previous=current;current=d;loading=-1;
  }
 }
 static final Paint filter=new Paint(Paint.FILTER_BITMAP_FLAG);
 static final Paint pen=new Paint(Paint.ANTI_ALIAS_FLAG);
 static final Matrix matrix=new Matrix();
 // Sample only a settled row. Animated artwork stays live for precipitation.
 static float cloudBottom(Weather w){
  float cap=min(166f,w.H*.26f);
  if(w.skyH!=w.H){
   w.skyH=w.H;w.skyEdge=cap;w.skyStable=0;
  }
  if(w.skyStable<12){
   Weather.Roof row=null;
   if(w.roofs!=null)for(int i=0;i<w.roofs.size();i++){
    Weather.Roof b=w.roofs.get(i);
    if(b.seen==w.frame&&b.w>=6&&b.x>=0&&b.x+b.w<=360&&b.y>=0&&b.y<cap
        &&(row==null||b.y<row.y))row=b;
   }
   if(row==null)w.skyStable=0;
   else if(w.skyStable==0||abs(row.x-w.skyX)>.25f||abs(row.y-w.skyY)>.25f||abs(row.w-w.skyW)>.25f){
    w.skyX=row.x;w.skyY=row.y;w.skyW=row.w;w.skyStable=1;
   }else if(++w.skyStable==12)w.skyTarget=min(cap,w.skyY+w.skyW*.96f);
  }
  if(w.skyStable==12)w.skyEdge=max(w.skyTarget,w.skyEdge-1f);
  return w.skyEdge;
 }
 static void clouds(Weather w,Canvas c){
  int m=w.mode;float speed=CloudTiles.speed(m);
  if(!w.cloudLayer||speed==0||w.H<=0)return;
  Deck deck=current;
  if(deck==null||deck.mode!=m)deck=previous;
  if(deck==null||deck.mode!=m){prepare(w);return;}
  boolean dark=Sky.night(m,System.currentTimeMillis());
   // D1. Match the preview aspect and independent layer speeds at 60 ticks/s.
   float t=w.tick*(m==5?1.52f:m==4?1.38f:m==7?.82f:m==12?.65f:m==16?.86f:m==13?1.12f:1f)/60f;
   float scale=min(.42f,w.H*.40f/430);
   float limit=cloudBottom(w);
   filter.setAlpha(dark?219:250);
   for(int j=0;j<deck.strips.length;j++){
    BitmapShader image=deck.strips[j];if(image==null)continue;
    float x=((j==0?99:j==1?360:72)+(m==1?264:0)+t*(j==0?26:j==1?46:64))%1280*.5f-640;
    float drift=6*(float)sin(t*.49+j);
    float y=scale*((m==7||m==17?-33:-51)+(j==0?0:j==1?108:194)+drift);
    if(y>0)y=min(y,limit*(j==2?.39f:.18f));
    float height=min(430*scale,(limit-y)*(j==0?1f:128f/96));
    matrix.setScale(640f/384,height/128);
    matrix.postTranslate(x,y);
    image.setLocalMatrix(matrix);
    filter.setShader(image);
    c.drawRect(0,max(0,y),360,min(limit,y+height),filter);
   }
   filter.setShader(null);
 }
 static final float[] ribbons=new float[4*84];
 static void wrap(Weather w,Canvas c){
  float height=w.height07(),floor=w.floor07();
  if(height<12||w.growth()<.1f)return;
  int size=HomePulse.saving()?42:84;
  int n=0;
  // Follow the debris rotation. Hide raindrops behind the core.
  for(int i=0;i<size;i++){
   double span=.54+.66*((i*53%83)/83.);
   double cycle=w.tick/(60*span)+i*.618034,lap=floor(cycle);
   float age=(float)(cycle-lap);
   if(age<.065f)continue;
   float start=.235f+.150f*((i*29%83)/83f);
   float z=start*(1-age)+.035f,r=w.radius07(z);
   double a=1.2+2*(i*31%83)/83.,b=2.5+2*(i*13%83)/83.;
   double phase=i*2.39996+lap*2.4+span*age*(a+b*age);
   float extent=(9.5f+28.5f*(i*37%83)/83f)*w.growth();
   float radial=r+extent*(float)pow(1-age,1.6)+1.5f;
   float offset=radial*(float)sin(phase);
   if(cos(phase)<0&&abs(offset)<r)continue;
   float fade=min(1,min(age,1-age)*10);
   float dt=fade*(.018f+.018f*(i*13%83)/83f),old=age-dt/(float)span;
   float prevZ=start*(1-old)+.035f;
   float prevR=w.radius07(prevZ)+extent*(float)pow(1-old,1.6)+1.5f;
   ribbons[n++]=w.axis07(z)+offset;
   ribbons[n++]=floor-height*z;
   ribbons[n++]=w.axis07(prevZ)+prevR*(float)sin(phase-dt*(a+b*(age+old)));
   ribbons[n++]=floor-height*prevZ;
  }
  pen.setColor(0x86d0e5fa);pen.setStrokeWidth(.57f);
  c.drawLines(ribbons,0,n,pen);
 }
 static final Paint soft=new Paint(1);
 static {
  soft.setShader(new RadialGradient(0,0,1,new int[]{0xf5ffffff,0xdcedf6ff,0x00e6f2ff},new float[]{0,.54f,1},Shader.TileMode.CLAMP));
 }
 static void flake(Canvas c,float x,float y,float r,Paint orig){
  // Use a shared soft brush. Small flakes keep the inexpensive native circle.
  if(r<.85f){c.drawCircle(x,y,r,orig);return;}
  soft.setAlpha(orig.getAlpha());int s=c.save();c.translate(x,y);c.scale(r*1.29f,r*1.29f);
  c.drawCircle(0,0,1,soft);c.restoreToCount(s);
 }
 static float hail(Weather w,float radius){return w.mode==14?radius*1.4f:radius;}
 static final float[] outline=new float[33];
 static void taper(Weather w,Weather.Roof b){
  if(w.mode!=0&&w.mode!=15)return;
  System.arraycopy(w.surface(b),0,outline,0,33);
  for(int side=0;side<2;side++){
   int edge=side*32,dir=1-2*side;
   float anchor=outline[edge+dir*6];
   float bottom=max(anchor,w.lower[edge/2]);
   for(int k=0;k<6;k++){
    int index=edge+dir*k;
    float u=1-k/6f;
    float top=anchor+(bottom-anchor)*u*u;
    outline[index]=top;
    if(k%2==0){
     int i=index/2;
     w.upper[i]=top;
     w.lower[i]=max(top,w.lower[i]);
     w.crest[i]=top+.26f*(w.lower[i]-top);
    }
   }
  }
 }
 // The two ends share a vertical tangent between the upper and lower curves.
 static void rounded(Path path,float x,float dx,float[] low){
  float[] high=outline;
  float end=x+32*dx;
  float l=max(high[1],low[0]),r=max(high[31],low[16]);
  float lm=(l+high[1])*.5f,rm=(r+high[31])*.5f;
  path.moveTo(x,lm);
  path.quadTo(x,high[1],x+1.5f*dx,(high[1]+high[2])*.5f);
  for(int k=2;k<=30;k++)
   path.quadTo(x+k*dx,high[k],x+(k+.5f)*dx,(high[k]+high[k+1])*.5f);
  path.quadTo(end,high[31],end,rm);
  path.quadTo(end,r,end-dx,(low[15]+r)*.5f);
  for(int k=15;k>=1;k--)
   path.quadTo(x+2*k*dx,low[k],x+(2*k-1)*dx,(low[k]+(k==1?l:low[k-1]))*.5f);
  path.quadTo(x,l,x,lm);
 }
 static void rim(Weather w,Canvas c,Weather.Roof b){
  boolean snow=w.mode==0||w.mode==15;
  if(!snow&&!w.water)return;
  float left=snow?w.snowLeft(b):w.left(b),step=(snow?w.snowWidth(b):w.width(b))/16;
  if(step<=0)return;
  float[] surface=snow?outline:w.upper;
  for(int i=snow?3:1;i<16;i+=3){
   if(snow&&i>13)break;
   float depth=b.snow[i];if(depth<.14f)continue;
   float x=left+i*step,y=surface[snow?2*i:i],q=.5f+.5f*(float)sin(b.seed+i*1.44);
   if(snow){
    pen.setColor(0x98effaff);float rise=min(depth*.32f,.38f+q);
    c.drawOval(x-step,y-rise,x+step,y+rise,pen);
   }else{
    float r=min(1.42f,depth*.46f)*(.65f+.35f*q);
    if(r<.23f)continue;
    if(w.mode==1){AtmosWater.pool(c,x,y,Math.min(step*.82f,r*1.65f));continue;}
    pen.setColor(0x889cbfd3);c.drawCircle(x,y,r,pen);
    pen.setColor(0xd9f4fdff);c.drawCircle(x-r*.25f,y-r*.36f,r*.39f,pen);
   }
  }
 }
 static void bead(Weather w,Canvas c,Weather.Drop d){
  if(w.mode==1)return;
  if(d.type==0||d.r<.63f)return;
  float r=min(1.25f,d.r*.65f);
  pen.setColor(0x6cc3e4f1);
  c.drawOval(d.x-r,d.y-r-min(3,abs(d.v)*.36f),d.x+r,d.y+r,pen);
  pen.setColor(0xd2ffffff);c.drawCircle(d.x-r*.21f,d.y,r*.34f,pen);
 }
 static void strike(Weather w,Canvas c,long age,float power){
  if(w.mode!=4||age<0||age>280)return;
  float dt=age*.001f,fade=(1-age/280f)*min(1,max(0,power));
  pen.setColor(0xffa6ccff);pen.setAlpha((int)(fade*43));c.drawCircle(w.endX,w.endY,9+dt*47,pen);
  pen.setColor(0xffffe4a7);pen.setAlpha((int)(fade*211));pen.setStrokeWidth(.78f);
  for(int i=0;i<9;i++){
   float u=(i-4)*20,v=-47-i*39%61;
   float x=w.endX+dt*u,y=w.endY+dt*(v+dt*262);
   c.drawLine(x,y,x-u*.024f,y-(v+dt*524)*.024f,pen);
  }
 }
}
