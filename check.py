# Exercise actual Motion code with small host substitutes for Android views and drawing.
import tempfile,subprocess,os
from pathlib import Path
with tempfile.TemporaryDirectory() as tmp:
 p=Path(tmp)
 code=Path("java/Motion.java").read_text()
 code=code.replace("import android.graphics.*;","").replace("import android.view.*;","").replace("android.os.SystemClock.uptimeMillis()","System.currentTimeMillis()")
 code+="final class IconFit"+Path("java/IconFit.java").read_text().split("final class IconFit")[1]
 code+=Path("stub/Weather.java").read_text().split("import android.view.ViewGroup;")[1].replace("android.view.View","View").replace("android.graphics.Canvas","Canvas").replace("android.graphics.Path","Object")
 code+="""
class HomePulse {static void measure(Weather w){} static void icon(Weather w,float dx,float dy,float dw){} static boolean saver=true; static boolean saving(){return saver;} static boolean delay(Weather w){return false;}static void start(Weather w){}static void end(Weather w){}static String reply(){return "";}}
class Rect{int w=72;boolean isEmpty(){return w<=0;}int width(){return w;}}
class RectF{float top,left,w;void set(Rect r){w=r.w;top=left=0;}boolean intersect(float l,float t,float r,float b){w=Math.min(w,r-l);return w>0;}float width(){return w;}}
class Drawable{Rect box=new Rect();Rect getBounds(){return box;}}
class ImageView extends View{ImageView(){super(null);}Drawable d=new Drawable();Matrix mat=new Matrix();Drawable getDrawable(){return d;} Matrix getImageMatrix(){return mat;}}
class TextView extends View{TextView(){super(null);}Drawable d=new Drawable();Drawable[] getCompoundDrawables(){return new Drawable[]{null,d};}}
class Matrix {void mapRect(RectF box){box.w*=s;box.left=x;box.top=y;}float x,y,s=1;void reset(){x=y=0;s=1;}void mapPoints(float[] a){for(int i=0;i<4;i+=2){a[i]=s*a[i]+x;a[i+1]=s*a[i+1]+y;}}}
class View {static int VISIBLE=0;int getVisibility(){return 0;}float getAlpha(){return 1;}
 int getPaddingLeft(){return 10;}int getPaddingRight(){return 10;}int getPaddingBottom(){return 0;}
 float dy,dx,zoom=1;View(Object o){}int getWidth(){return 140;}int getHeight(){return 180;}int getPaddingTop(){return 20;}
 void transformMatrixToLocal(Matrix m){m.x=-8;m.y=-10;}
 void transformMatrixToGlobal(Matrix m){m.x=8+dx;m.y=10+dy;m.s=zoom;}
 void postInvalidateOnAnimation(){}void postInvalidateDelayed(long d){}}
abstract class ViewGroup extends View {View child;int getChildCount(){return child==null?0:1;}View getChildAt(int i){return child;}ViewGroup(){super(null);}}
class Paint {Paint(int i){}void setShader(Object o){}void setAlpha(int i){}}
class Shader{enum TileMode{CLAMP,REPEAT}}
class Bitmap{}
class BitmapFactory{static Bitmap decodeByteArray(byte[] b,int j,int n){return new Bitmap();}}
class BitmapShader extends Shader{BitmapShader(Bitmap b,TileMode x,TileMode y){assert x==TileMode.REPEAT&&y==TileMode.CLAMP;}}
class VeilTexture{static String tile(){return "";}}
class Decoder{static byte[] decode(String s,int f){return new byte[1];}}
class RadialGradient{RadialGradient(Object... x){}}
class Canvas{int save(){return 0;}void translate(float x,float y){assert x==270f&&y==720*.085f; positioned=true;} boolean positioned;void drawCircle(Object...x){}void restoreToCount(int i){}}
class Test extends Weather{
 int released;
 void add(float x,float y,float a,float v,float r,int t,Roof b){released++;}
 float[] surface(Roof b){return new float[33];}
 void place(Roof b,float x,float y,float w){b.seen=frame;b.x=x;b.y=y;b.w=w;}
 public static void main(String[] args){
 int[] expected={1,1,1,1,2,2,1,1,1,1,1,1,1,1,1,2,1,1};
 for(int i=0;i<expected.length;i++)assert Preset.level(i)==expected[i];
 System.out.println("All 18 fixed presets passed");
 for(int m:new int[]{0,1,2}){
   Test q=new Test();q.mode=m;q.water=m==1;q.air=new ArrayList<>();q.root=new ViewGroup(){};q.scale=2;
   Motion.begin(q);Roof roof=new Roof();roof.snow=new float[17];Arrays.fill(roof.snow,1f);
   ImageView icon=new ImageView();icon.mat.x=4;icon.mat.y=7;
   ViewGroup cell=new ViewGroup(){};cell.child=icon;
   for(int t=0;t<1200;t++){
    q.frame++;q.tick++;icon.dx=(float)Math.sin(t*.01)*3;icon.dy=(float)Math.cos(t*.1)*20;
    icon.zoom=.8f+(t%21)*.015f;icon.mat.s=.9f+(t%7)*.03f;icon.d.box.w=60+t%48;
    Motion.locate(q,roof,cell,61);
    assert Math.abs(roof.w-icon.zoom*icon.mat.s*icon.d.box.w/2)<.001;
    assert Math.abs(roof.y-(27*icon.zoom+icon.dy)/2)<.001;
    assert Math.abs(roof.x-(14*icon.zoom+icon.dx)/2)<.001;
   }
   TextView label=new TextView();q.frame++;Motion.locate(q,roof,label,61);assert roof.w==36&&roof.x==17;
  }
  System.out.println("3600 translated and scaled snow, rain and dust icon samples plus label bounds passed");
 Test w=new Test();w.air=new ArrayList<>(); w.scale=2;w.root=new ViewGroup(){};
 Roof b=new Roof();b.snow=new float[17];Arrays.fill(b.snow,4);
 w.upper=new float[17];w.lower=new float[17];w.crest=new float[17];
 Motion.pool(w,b);assert w.upper[5]==0&&w.lower[5]==0;
 Arrays.fill(w.lower,1f);Motion.pool(w,b);int shines=0;
 for(int i=0;i<17;i++){assert w.upper[i]<0&&w.lower[i]>1&&b.snow[i]==4;if(w.crest[i]>w.upper[i])shines++;}
 assert shines>0&&shines<12;
 assert Motion.overcast(0)<Motion.overcast(3)&&Motion.overcast(3)<Motion.overcast(5);
 System.out.println("Dry icon, wet depth, broken highlights and overcast shading passed");
 View v=new View(null);Motion.begin(w);Arrays.fill(b.snow,0f);Motion.locate(w,b,v,60);Arrays.fill(b.snow,4f);w.tick=20;
 assert b.x==5&&b.y==10&&b.w==60;
 for(int i=1;i<=5;i++){w.frame++;v.dx=2*i;Motion.locate(w,b,v,60);}
 assert w.released==0&&b.snow[6]==4;
 for(int i=6;i<=23;i++){w.frame++;v.dx=2*i;Motion.locate(w,b,v,60);}
 assert w.released==5&&b.changed&&Math.abs(b.snow[6]-3.28f)<.001;w.frame++;w.tick=25;v.dx=76;Motion.locate(w,b,v,60);assert w.released==10;for(float f:b.snow)assert f==0;Arrays.fill(b.snow,2.6f);
 v.dx=10;w.tick=26;
 w.frame++;v.zoom=.8f;Motion.locate(w,b,v,60);assert b.w==48&&b.x==9;
 w.frame++;v.dx=500;w.tick=27;Motion.locate(w,b,v,60);assert w.released==10;
 w.water=true;w.frame++;w.tick=45;v.dx=440;Motion.locate(w,b,v,60);
 float sum=0;for(float f:b.snow)sum+=f;
 assert b.snow[16]>b.snow[0]&&Math.abs(sum-(44.2f-2.6f*.42f))<.001f;
 for(int mode=0;mode<18;mode++){w.mode=mode;w.water=mode==1||mode==4||mode==5||mode==12||mode==13||mode==16||mode==17;int prev=0;for(int i=0;i<3;i++){w.level=i;int n=Motion.count(w,32);if(mode==4||mode==5){assert n>prev;assert n>new int[]{42,148,259}[i];assert n==(mode==4?new int[]{222,378,582}:new int[]{149,248,380})[i];}else if(mode==2){assert n==48;assert Motion.count(w,144)==216;}else if(mode==1&&i==2)assert n==425;else if(mode==12||mode==15)assert n>prev&&n<360;else if(mode==0)assert n==(i==0?54:48);else assert n==(i==0?36:32);assert Motion.rate(w,2)==(mode==15?2.6f:mode==0?2.76f:2f);assert Motion.strength(w,1)==(i==0?1.12f:1f);prev=n;}}
 w.water=true;
 for(int mode=0;mode<18;mode++)for(boolean save:new boolean[]{false,true}){
  HomePulse.saver=save;w.mode=mode;
  int cap=save?360:mode==4?420:mode==5?432:360;
  assert Motion.spawnLimit(w)==cap;
  assert Motion.limit(w,0)==Math.max(400,cap);
  if(cap==360){assert Motion.limit(w,1)==310;assert Motion.limit(w,2)==255;}
 }
 for(int height:new int[]{225,780,960})for(int paths:new int[]{0,1}){
 double[][] means=new double[2][6];
 for(int pass=0;pass<2;pass++)for(int m:new int[]{1,4,5}){
  HomePulse.saver=pass==0;
  w.mode=m;w.level=Preset.level(m);w.H=height;
  int[] ends=new int[120],rain=new int[120];int live=0,fall=0,peak=0,min=99;float carry=0;
  int cap=Motion.spawnLimit(w);
  float speed=7+4*1.25f*(.7f+.28f*w.level);
  for(int tick=0;tick<1800;tick++){
   live-=ends[tick%120];ends[tick%120]=0;fall-=rain[tick%120];rain[tick%120]=0;
   w.air=new ArrayList<>(Collections.nCopies(live,1));
   float rate=Math.min(9f,Motion.count(w,m==1?175:259)*speed/height);
   float paced=Motion.rate(w,rate);
   if(pass==0||m==1){
    float original=m==1?rate:Math.min(rate,320f*13.3f/height);
    assert paced==Math.min(original,Math.max(0,354-live)*(m==4?.095f:m==5?.081f:.052f));
   }
   carry+=paced*Math.min(1,.36f+tick*.04f);
   int drops=(int)carry;carry-=drops;
   if(tick>20)min=Math.min(min,drops);
   int flight=(int)Math.ceil(height/speed);
   for(int k=0;k<drops&&live<cap&&live<Motion.limit(w,0);k++){
    int duration=paths==1&&k%2==0?flight/2:flight;
    ends[(tick+duration)%120]++;rain[(tick+duration)%120]++;live++;fall++;
    if(paths==1)for(int type:new int[]{2,2,1})if(live<Motion.limit(w,type)){ends[(tick+30)%120]++;live++;}
   }
   peak=Math.max(peak,live);
   if(tick>=300)means[pass][m]+=fall/1500.;
  }
  assert peak<cap && min>=1 : "mode "+m+" peak "+peak+" min "+min;
 }
 assert means[0][1]==means[1][1];
 for(int m:new int[]{4,5}){
  System.out.printf("height %d collisions %d mode %d medium %.1f previous %.1f new %.1f%n",height,paths,m,means[1][1],means[0][m],means[1][m]);
  assert means[1][m]>means[0][m]&&means[1][m]>1.3*means[1][1];
 }
 }
 w.air.clear();HomePulse.saver=false;w.H=780;
 for(int m=0;m<18;m++){
  w.mode=m;
  Weather.Drop flake=new Weather.Drop();
  for(int type=0;type<4;type++){
   flake.type=type;int front=0;
   float k=Motion.rainDeposit(w,flake);
   if(m==1&&type==0)assert Math.abs(k/.48f-1.15f)<.000001f;
   else assert k==.48f;
   for(float weight:new float[]{1f,.51f})for(float radius:new float[]{.5f,1f,2f}){
    float mass=weight*radius*k;
    assert Math.min(4f,4f+mass)==4f;
    assert Math.abs(mass-((m==1&&type==0)?1.15f:1f)*weight*radius*.48f)<.000001f;
   }
   for(int j=0;j<8000;j++){
    flake.p=(j+.5f)*6f/8000f;
    boolean fg=Motion.inFront(w,flake);
    flake.y+=1;flake.x-=.1f;
    assert fg==Motion.inFront(w,flake);
    if(fg)front++;
   }
   assert front==(type!=0?0:m==0?4000:m==1?2800:0);
   if(m==1&&type==0)System.out.println("Rain pass-through: "+front+" foreground, "+(8000-front)+" background");
  }
  for(int type=0;type<8;type++)assert Motion.snowStep(w,type,2f)==(m==0&&type==0?2.76f:2f);
  for(int i=0;i<3;i++){w.level=i;
   if(m==0)assert Motion.count(w,new int[]{40,134,222}[i])==new int[]{68,201,333}[i];
   if(m==15)assert Motion.count(w,10)==new int[]{156,275,348}[i];
  }
 }
 for(int m:MotionDensity.MODES){
  w.mode=m;w.water=m==1||m==4||m==5||m==12||m==13||m==16||m==17;
  int normal=Motion.spawnLimit(w);float base=Motion.rate(w,1f);
  for(int p=25;p<=200;p++){
   MotionDensity.preview(m,p);
   assert Math.abs(Motion.rate(w,1f)-base*p/100f)<.0001f;
   assert Motion.spawnLimit(w)==Math.round(normal*p/100f);
   assert Motion.limit(w,0)>=Motion.spawnLimit(w);
   if(m==0)assert Math.abs(Motion.snowTarget(100f)-p)<.001;
   if(m==5)assert MotionDensity.debris()==Math.round(16*p/100f);
   for(int other=0;other<18;other++)if(other!=m)assert MotionDensity.percent(other)==100;
  }
  MotionDensity.preview(m,100);
 }
 MotionDensity.receive(null,false);assert MotionDensity.percent(1)==100;
 System.out.println("2112 per-effect density cases passed");
 System.out.println("36 simulated 60 second rain runs passed");
 System.out.println("Passed movement, slow swipe, scaling, jump and density checks");
 }}
"""
 f=p/"Motion.java";f.write_text(code)
 subprocess.run(["java","-jar",os.getenv("KIT","../kit")+"/ecj.jar","-8","-proc:none","-d",tmp,"java/MotionDensity.java",str(f),"java/Preset.java","java/HomePulseRules.java"],check=True)
 subprocess.run(["java","-ea","-cp",tmp,"dev.oneweather.trial.Test"],check=True)

with tempfile.TemporaryDirectory() as tmp:
 p=Path(tmp)
 code=Path('java/Wind.java').read_text().replace('android.content.Intent','Intent').replace('import android.graphics.*;','')
 code+="""
class Intent {
 boolean auto,probe;int profile;
 boolean getBooleanExtra(String key,boolean fallback){return key.equals("auto")?auto:probe;}
 int getIntExtra(String k,int fallback){return profile;}
}
class Weather {float H;int tick,mode;}
class Shader {enum TileMode{CLAMP} void setLocalMatrix(Matrix m){}}
class Matrix {void setScale(float a,float b){assert a>0&&b>0;}void postTranslate(float a,float b){}}
class LinearGradient extends Shader{LinearGradient(Object...o){}}
class RadialGradient extends Shader{RadialGradient(Object...o){}}
class Paint {static final int ANTI_ALIAS_FLAG=1;enum Style{FILL,STROKE} Shader shader;
 int a;Paint(int f){}void setColor(int c){a=c>>>24;}void setAlpha(int v){assert v>=0&&v<=255;a=v;}
 void setStyle(Style s){}void setStrokeWidth(float f){}void setShader(Shader s){shader=s;}}
class Path {int n;void rewind(){n=0;}void moveTo(float x,float y){lineTo(x,y);}
 void lineTo(float x,float y){assert Float.isFinite(x)&&Float.isFinite(y);n++;}
 void close(){assert n==4||n==6;}}
class Canvas {int depth,dust,chips,streams;
 int save(){return ++depth;}void restore(){assert depth>0;depth--;}
 void restoreToCount(int n){assert depth==n;depth=n-1;}
 void scale(float x,float y){assert x>0&&y>0;}void translate(float x,float y){assert Float.isFinite(x)&&Float.isFinite(y);}
 void rotate(float r){assert Float.isFinite(r);}
 void drawPath(Path p,Paint ink){if(p.n==6){assert ink.shader==null&&ink.a>=0;dust++;}else if(p.n==4)chips++;else {assert p.n==33;streams++;}}
 void drawRect(float a,float b,float c,float d,Paint p){assert p.shader!=null;}
}
class Test {public static void main(String[] args){
 Weather w=new Weather();Canvas c=new Canvas();
 Wind field=new Wind();
 for(int tick=1;tick<=108000;tick++){
  double before=field.clock(tick,1+tick%3);
  double after=field.clock(tick,4+tick%4);
  assert Math.abs(before-after)<1e-8;
  double next=field.clock(tick+1,4+tick%4);
  assert next>=after&&next-after<.10;
 }
 System.out.println("108000 wind rate and gust changes preserved travel phase");
 for(int height:new int[]{336,1170,1380}){
  int last=0;
  for(int level=1;level<=3;level++){
   int steady=Wind.density(level,height,false),peak=Wind.density(level,height,true);
   assert last<steady&&steady<peak&&peak<=166;last=steady;
  }
 }
 assert Wind.burst(.675)>.99&&Wind.burst(2)==0;
 Intent intent=new Intent();intent.auto=true;intent.profile=7;Wind.configure(intent);
 w.H=780;
 for(w.mode=0;w.mode<18;w.mode++){
  c.dust=0;Wind.overlay(w,c);
  assert (c.dust>0)==(w.mode==6||w.mode==7||w.mode==8||w.mode==11);
 }
 w.mode=7;
 for(int profile=0;profile<8;profile++){
  intent.profile=profile;Wind.configure(intent);
  double prev=0;
  for(w.tick=0;w.tick<600;w.tick++){
   c.dust=0;Wind.overlay(w,c);double s=w.tick/30.;
   assert Wind.rush(s)>=prev&&Wind.rush(s)-prev<.04;prev=Wind.rush(s);
   if(profile==0||profile==4&&Wind.burst(s)==0)assert c.dust==0;
   assert c.depth==0;
  }
 }
 intent.probe=true;Wind.configure(intent);assert Wind.profile==7;
 intent.probe=false;intent.auto=false;Wind.configure(intent);assert Wind.profile==0;
 System.out.println("Wind overlays, manual reset, probe and continuous gusts passed");
 double lo=999,hi=0;
 for(int frame=1;frame<=1800;frame++){
  double t=frame/30.,avg=0;int faster=0;
  for(int i=0;i<142;i++){
   double a=field.travel(i,t-1./30),b=field.travel(i,t),d=field.travel(i,t+1./30);
   double speed=30*(b-a);assert speed>150&&speed<650;
   if(d-b>b-a)faster++;
   avg+=speed/142;
  }
  assert faster>25&&faster<117;
  lo=Math.min(lo,avg);hi=Math.max(hi,avg);
 }
 System.out.println("Average wind speed range "+lo+" to "+hi);assert hi-lo<40;

 for(int h:new int[]{224,780,920}){
  int min=200,max=0;w.H=h;
  for(int t=0;t<1800;t++){w.tick=t;c.dust=c.chips=c.streams=0;Wind.draw(w,c);
   assert c.depth==0&&c.dust>0&&c.chips>0&&c.streams<=33;
   int n=c.dust+c.chips;min=Math.min(min,n);max=Math.max(max,n);}
  System.out.println("Height "+h+" visible particle range "+min+" to "+max);
  assert min>0&&max<=166;
  for(int p:new int[]{25,100,150,200,100}) {
   MotionDensity.preview(3,p);
   for(int k=0;k<200;k++){w.tick=k;c.dust=c.chips=c.streams=0;Wind.profile=7;Wind.draw(w,c);assert c.depth==0&&c.dust+c.chips<=Math.round(166*p/100f);}
  }
  Wind.profile=0;
 }
}}
"""
 (p/'Test.java').write_text(code)
 subprocess.run(["java","-jar",os.getenv("KIT","../kit")+"/ecj.jar","-8","-proc:none","-d",tmp,"java/MotionDensity.java",str(p/"Test.java"),"java/WindProfile.java"],check=True)
 subprocess.run(['java','-ea','dev.oneweather.trial.Test'],cwd=p,check=True)

# Run routing logic against a local stand-in for preferences and network jobs.
with tempfile.TemporaryDirectory() as tmp:
 p=Path(tmp)
 code=Path('java/Feed.java').read_text().replace('import android.content.*;','import java.util.*;')
 code+=Path("java/FeedStatus.java").read_text().split("import android.content.SharedPreferences;")[1]
 code+="""
class Intent {void putExtra(String k,String v){}void putExtra(String k,int v){}}
class SharedPreferences extends HashMap<String,Object>{float getFloat(String k,float d){return ((Number)getOrDefault(k,d)).floatValue();}
 boolean getBoolean(String k,boolean d){return (boolean)getOrDefault(k,d);}
 private static final long serialVersionUID=1L;
 int getInt(String k,int d){return (int)getOrDefault(k,d);}
 long getLong(String k,long d){return (long)getOrDefault(k,d);}
 String getString(String k,String d){return (String)getOrDefault(k,d);}
 SharedPreferences edit(){return this;}
 SharedPreferences putLong(String k,long v){put(k,v);return this;}
 SharedPreferences putString(String k,String v){put(k,v);return this;}
 void apply(){}
}
class Sync {static int source(SharedPreferences p){return p.getInt("source",0);}}
class Update {
 static boolean primary(SharedPreferences p){return true;}
 static int requests,schedules;
 static void schedule(Context c){schedules++;}
 static void foreground(Context c){long now=System.currentTimeMillis();SharedPreferences p=c.prefs;
 if(Plan.due(now,p.getLong("fetchedAt",0),p.getLong("netAt",0),0,30,true)<=now)requests++;}
}
class Context {SharedPreferences prefs=new SharedPreferences();SharedPreferences getSharedPreferences(String s,int i){return prefs;}}
class Main extends Context {}
class Logs {static String time(long t){return Long.toString(t);}}
class Weather {static String[] NAMES=new String[18];}
class Conditions {
 int mode;
 static Conditions samsung(String s){Conditions c=new Conditions();c.mode=s.isEmpty()?-1:s.equals("Sunny")?6:11;return c;}
 static long remaining(long t,long at,boolean net){return Math.max(0,(net?5400000L:1800000L)-(t-at));}
}
class Test {public static void main(String[] args){
 Main a=new Main();SharedPreferences p=a.prefs;long now=System.currentTimeMillis();
 assert Feed.effective(p)==0;
 p.put("source",1);assert Feed.network(p)==1;assert Feed.effective(p)==1;
 p.put("coords","saved");assert Feed.network(p)==2;assert Feed.effective(p)==2;
 Feed.prepare(a);assert Update.requests==1;
 p.put("netAt",now);p.put("fetchedAt",now);Feed.prepare(a);assert Update.requests==1;
 p.put("readSky","Sunny");p.put("readAt",now-1790000L);assert Feed.effective(p)==1;
 p.put("readAt",now-1800000L);assert Feed.effective(p)==2;
 Feed.wake(a);assert Update.requests==1;
 p.put("netAt",now-6000000L);Feed.wake(a);Feed.wake(a);assert Update.schedules==3;Feed.prepare(a);assert Update.requests==2;
 p.put("readAt",now);assert Feed.effective(p)==1;
 p.put("source",2);assert Feed.effective(p)==2;
 p.put("source",0);assert Feed.network(p)==0&&Feed.effective(p)==0;
 assert Feed.sky("Clear",13).equals("Sunny")&&Feed.sky("Clear",22).equals("Clear");
 assert Feed.sky("Rain",13).equals("Rain");
 for(int i=0;i<24;i++){p.put("netAt",now+i);Feed.remember(p,true);Feed.remember(p,true);}
 assert p.getString("history","").lines().count()==16;
 p.put("readSky","Sunny");p.put("readTemp","39°");
 p.put("readAt",now);Feed.remember(p,false);
 String history=p.getString("history","");
 p.put("readAt",now+4000);Feed.remember(p,false);assert history.equals(p.getString("history",""));
 p.put("readSky","Rain");Feed.remember(p,false);assert !history.equals(p.getString("history",""));
 p.clear();p.put("netAt",now);p.put("rawLabel","WMO 53");Weather.NAMES[1]="Rain";Weather.NAMES[12]="Drizzle";
 p.put("netMode",1);Feed.remember(p,true);p.put("netMode",12);Feed.remember(p,true);
 assert p.getString("history","").lines().count()==1&&p.getString("history","").endsWith("Drizzle");
 String old="Dec 28 14:00:00 CST · NWS KLAW · Lawton · Oklahoma US · Clear and Windy · 55°F · 32 km/h → Sunny";
 String current=old.replace("32 km/h","20 mph");
 String samsung="Dec 28 14:32:11 CST · Samsung · Sunny/Wind 55° → Sunny";
 String other=current.replace("KLAW","KDUC"),later=current.replace("14:00","14:35");
 String rows=current+"\\n"+samsung+"\\n"+old+"\\n"+other+"\\n"+later;
 assert Feed.history(rows).equals(current+"\\n"+samsung+"\\n"+other+"\\n"+later);
 assert Feed.history(Feed.history(rows)).equals(Feed.history(rows));
 System.out.println("Legacy mph history, interleaved snapshots, distinct stations and observation times passed");
 System.out.println("Backup, expiry, return to Samsung, manual, daylight estimate and history passed");
}}
"""
 engine=Path('java/Engine.java').read_text()
 code+="class Engine {"+engine[engine.index(" static String mph"):engine.index(" static final String ROOT")]+engine[engine.index(" static boolean wet("):]
 code+=Path("java/Plan.java").read_text().split("package dev.oneweather.trial;")[1]
 (p/'Test.java').write_text(code)
 subprocess.run(["java","-jar",os.getenv("KIT","../kit")+"/ecj.jar","-8","-proc:none","-d",tmp,"java/MotionDensity.java",str(p/"Test.java"),"java/WindProfile.java","java/HeaderMeta.java","java/Reading.java","java/FeedAge.java"],check=True)
 subprocess.run(['java','-ea','dev.oneweather.trial.Test'],cwd=p,check=True)
# Run the same sky and ice code against drawing counters.
with tempfile.TemporaryDirectory() as tmp:
 p=Path(tmp)
 code=Path('java/Sky.java').read_text().replace('import android.graphics.*;','').replace('import android.content.Intent;','')
 code+="""
class Atmos{static float top(Weather w){return 28;}}
class Canvas{
 int paths,circles;
 int save(){return 1;} void translate(float x,float y){assert x==270f&&y==720*.085f; positioned=true;} boolean positioned; void restoreToCount(int i){}
 void drawCircle(float x,float y,float r,Paint p){circles++;}
 void drawPath(Path p,Paint q){paths++;}
}
class Paint{Paint(int i){}void setShader(Object v){}void setColor(int v){}void setAlpha(int v){}}
class Path{enum Direction{CW}enum Op{DIFFERENCE} void addCircle(float x,float y,float r,Direction d){} void op(Path p,Op op){}}
class Shader{enum TileMode{CLAMP,REPEAT}}
class Bitmap{}
class BitmapFactory{static Bitmap decodeByteArray(byte[] b,int j,int n){return new Bitmap();}}
class BitmapShader extends Shader{BitmapShader(Bitmap b,TileMode x,TileMode y){assert x==TileMode.REPEAT&&y==TileMode.CLAMP;}}
class VeilTexture{static String tile(){return "";}}
class Decoder{static byte[] decode(String s,int f){return new byte[1];}}
class RadialGradient{RadialGradient(Object... args){}}
class Intent{boolean getBooleanExtra(String k,boolean def){return true;}String getStringExtra(String k){return "";}}
class Weather{
 int mode,tick,frame;float H=720;boolean sunlight=true;
 static class Roof{int seen;float x,y,w;}
 ArrayList<Roof> roofs=new ArrayList<>();
}
class Test{
 public static void main(String[] args){
  TimeZone.setDefault(TimeZone.getTimeZone("America/Chicago"));
  long noon=java.time.Instant.parse("2026-12-27T18:00:00Z").toEpochMilli();
  String city="34.6087&longitude=-98.3903";
  Solar lawton=Solar.at(city,noon);
  System.out.println(lawton.label);
  assert lawton.day&&Math.abs(lawton.rise-noon+261*60000L)<5*60000L&&Math.abs(lawton.set-noon-330*60000L)<5*60000L;
  Sky.configure(city,true);
  for(int m:new int[]{6,7,11,17}){
   assert Sky.night(m,lawton.rise-1)&&!Sky.night(m,lawton.rise);
   assert !Sky.night(m,lawton.set-1)&&Sky.night(m,lawton.set);
  }
  Sky.configure("@720,721",true);
  assert Sky.night(6,noon-1)&&!Sky.night(11,noon)&&Sky.night(7,noon+60000);
  Sky.configure("@721,720",true);
  assert !Sky.night(17,noon-1)&&Sky.night(17,noon)&&!Sky.night(17,noon+60000);
  assert Solar.at("",noon).day&&!Solar.at("",noon+360*60000L).day;
  assert Solar.at("89&longitude=0",noon).day==false;
  assert Solar.at("-89&longitude=0",noon).day;
  assert Solar.at(city,java.time.Instant.parse("2026-06-27T00:00:00Z").toEpochMilli()).day;
  TimeZone.setDefault(TimeZone.getTimeZone("Asia/Tokyo"));
  assert Solar.at(city,noon).rise==lawton.rise;
  System.out.println("Solar timing, custom boundaries, overnight, seasons, polar and time zones passed");
  Weather w=new Weather();
  for(int mode=0;mode<18;mode++){
   if(mode==16)continue;
   w.mode=mode;
   for(int d=0;d<=1;d++){
    Sky.configure(d==1?"@0,1439":"@1439,0",false);Sky.minute=System.currentTimeMillis()/60000;Sky.day=d==1;Canvas c=new Canvas();Sky.draw(w,c);
    boolean lit=mode==6||mode==7||mode==11||mode==17;
    boolean moon=mode==11||((mode==7||mode==17)&&d==0);
    assert c.circles==(lit?(moon?1:2):0);
    assert c.paths==(moon?1:0);
    assert c.positioned==lit;
    Sky.configure(city,true);
    Canvas autoCanvas=new Canvas();Sky.draw(w,autoCanvas);assert autoCanvas.positioned==lit;
    w.sunlight=false;c=new Canvas();Sky.draw(w,c);assert c.paths+c.circles==0;w.sunlight=true;
   }
  }
  w.mode=16;Weather.Roof b=new Weather.Roof();w.roofs.add(b);b.y=100;b.w=60;b.x=50;
  Sky s=new Sky();Canvas c=new Canvas();s.ice(w,c);
  for(int i=0;i<3;i++){s.x[i]=i==1?26:75;s.y[i]=96;s.v[i]=6;s.drift[i]=0;}
  w.tick++;s.ice(w,c);assert s.v[0]<0&&s.y[0]==99&&s.v[1]>0;
  w.frame++;w.tick++;s.y[2]=96;s.v[2]=6;s.ice(w,c);assert s.v[2]>0;
  System.out.println("Day/night modes, light toggle, ice bounce, miss and stale roof checks passed");
 }
}
"""
 (p/'Test.java').write_text(code)
 subprocess.run(['java','-jar',os.getenv('KIT','../kit')+'/ecj.jar','-8','-proc:none','-d',tmp,"java/MotionDensity.java",str(p/'Test.java'),'java/Solar.java'],check=True)
 subprocess.run(['java','-ea','dev.oneweather.trial.Test'],cwd=p,check=True)
with tempfile.TemporaryDirectory() as tmp:
 p=Path(tmp)
 code=Path("java/Veil.java").read_text().replace("android.util.Base64","Decoder").replace("import android.graphics.*;","")
 code+="""
class Weather{int mode,tick,level;float H;}
class HomePulse{static boolean saver;static boolean saving(){return saver;}}
class Shader{enum TileMode{CLAMP,REPEAT}}
class Bitmap{}
class BitmapFactory{static Bitmap decodeByteArray(byte[] b,int j,int n){return new Bitmap();}}
class BitmapShader extends Shader{BitmapShader(Bitmap b,TileMode x,TileMode y){assert x==TileMode.REPEAT&&y==TileMode.CLAMP;}}
class VeilTexture{static String tile(){return "";}}
class Decoder{static byte[] decode(String s,int f){return new byte[1];}}
class RadialGradient extends Shader{RadialGradient(Object... args){}}
class Paint{int a;Paint(int n){}void setColor(int x){}void setShader(Shader s){}void setAlpha(int v){assert v>=0&&v<=255;a=v;}void setStrokeWidth(float w){assert w>0;}}
class Canvas{
 int depth,rects,grains,calls;float hash;
 void drawLines(float[] v,int off,int n,Paint g){assert n<=v.length&&depth==0;calls++;grains+=n/4;for(int i=0;i<n;i++){assert Float.isFinite(v[i]);hash+=v[i];}}
 void translate(float x,float y){if(Test.fog)assert y==0;hash+=x+y;}void scale(float x,float y){assert x>0&&y>0;}
 int save(){return depth++;} void restoreToCount(int i){depth=i;}
 void drawRect(float a,float b,float c,float d,Paint p){rects++;assert depth==1;}
}
class Test{ static boolean fog;
 public static void main(String[] args){
  Weather w=new Weather();
  for(int m=0;m<18;m++)for(int h:new int[]{220,780,920}){
   fog=m==9;w.H=h;w.mode=m;float last=0;
   for(int i=0;i<=1800;i++){
    w.tick=i;Canvas c=new Canvas();Veil.draw(w,c);
    assert c.depth==0;
    if(i>0&&m==9){assert c.rects==1&&c.hash!=last;last=c.hash;}else if(i>0&&(m==2||m==10||m==15)){assert c.rects>=4&&c.rects<=8;assert c.hash!=last;last=c.hash;}
    else assert c.rects==0;
    if(i>0&&m==2)assert c.grains>=54&&c.grains<=864;else assert c.grains==0;
   }
  }
  w.mode=2;
  for(int lev=0;lev<3;lev++){
   w.level=lev;
   for(int n=0;n<864;n++){
    float old=1.72f+(n%3)*1.11f+(n*37%29)*.086f;
    assert Math.abs(Veil.velocity(n%3,n,Veil.drift(lev))/old-new float[]{1.30f,1.55f,1.8f}[lev])<.001;
   }
   for(boolean saver:new boolean[]{false,true}){
    HomePulse.saver=saver;
    for(int h:new int[]{220,780,920}){
     w.H=h;
     for(int i=1;i<=600;i++){
      w.tick=i;Canvas c=new Canvas();Veil.draw(w,c);
      assert c.calls==3&&c.grains<=864&&c.grains>3*Math.min(96,Math.round(h/9f));
      if(h==780&&!saver)assert c.grains==new int[]{417,588,783}[lev];
     }
    }
   }
  }
  HomePulse.saver=false;w.level=2;w.H=920;w.tick=85;
  for(int p:new int[]{25,100,150,200,100}) {
   MotionDensity.preview(2,p);Canvas c=new Canvas();Veil.draw(w,c);
   assert c.calls==3&&c.grains==3*Math.round(288*p/100f);
  }
  System.out.println("Dust counts, velocity, saver and 3 batches verified across 10800 frames");
  System.out.println("Blizzard, fog, dust and haze animation, bounds and isolation passed across 18 scenes");
 }
}
"""
 (p/'Test.java').write_text(code)
 subprocess.run(['java','-jar',os.getenv('KIT','../kit')+'/ecj.jar','-8','-proc:none','-d',tmp,"java/MotionDensity.java",str(p/'Test.java'),'java/HomePulseRules.java'],check=True)
 subprocess.run(['java','-ea','dev.oneweather.trial.Test'],cwd=p,check=True)
