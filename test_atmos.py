from pathlib import Path
import os,tempfile,subprocess
src=Path('java/Atmos.java').read_text().replace('import android.graphics.*;','').replace('import android.util.Base64;','')
src=src[:src.index(' static float top')]+src[src.index(' static void legacy'):]
src+="""
class Base64{static int DEFAULT=0;static byte[] decode(String s,int n){return java.util.Base64.getDecoder().decode(s);}}
class Bitmap{}
class AtmosWater{static void pool(Canvas c,float x,float y,float r){assert r>0;}}
class AtmosTwister{static void prepare(){}}
class Path{
 float x0,y0,right;int n;
 void moveTo(float x,float y){x0=x;y0=y;}
 void quadTo(float x,float y,float a,float b){
  assert Float.isFinite(x+y+a+b);
  assert x>=x0&&a>=x0&&x<=right+.001f&&a<=right+.001f;
  if(n==0)assert x==x0&&y<=y0;
  if(n==30)assert x==right&&a==right&&y<=b;
  if(n==31)assert x==right;
  if(n==47)assert x==x0&&a==x0&&b==y0&&y>=b;
  n++;
 }
}
class BitmapFactory{static int calls;static Bitmap decodeByteArray(byte[] b,int a,int n){assert Thread.currentThread().getName().equals("OneWeather clouds");assert b[0]=='R'&&b[8]=='W';calls++;return new Bitmap();}}
class Paint{static int FILTER_BITMAP_FLAG=1,ANTI_ALIAS_FLAG=1;Paint(int n){}void setColor(int c){}void setStrokeWidth(float w){}void setAlpha(int a){assert a>=0&&a<=255;}int getAlpha(){return 180;}void setShader(Object o){}}
class RectF{float x,r;void set(float a,float b,float c,float d){x=a;r=c;assert d>b;}}
class Shader{enum TileMode{CLAMP,REPEAT}}
class Matrix{void setScale(float x,float y){assert (x==1||x==640f/384)&&y>0;}void postTranslate(float x,float y){assert Float.isFinite(x+y);}}
class BitmapShader extends Shader{BitmapShader(Bitmap b,TileMode x,TileMode y){assert x==TileMode.REPEAT&&y==TileMode.CLAMP;}void setLocalMatrix(Matrix m){}}
class RadialGradient{RadialGradient(Object... args){}}
class HomePulse{static boolean saver;static boolean saving(){return saver;}}
class Sky{static boolean night(int m,long now){return false;}}
class Weather{
 static class Drop{float r,x,y,v;int type;}
 float skyH,skyX,skyY,skyW,skyEdge,skyTarget; int skyStable; int frame;java.util.ArrayList<Roof> roofs=new java.util.ArrayList<>();static class Roof{int seen;float x,y,w,seed;float[] snow=new float[17];}
 boolean cloudLayer,water;int mode,tick;float endX,endY,H=780;float[] upper=new float[17],lower=new float[17],crest=new float[17],line=new float[33];
 float height07(){return 120;}float floor07(){return H-4;}float growth(){return 1;}float radius07(float z){return 5+42*z*z*z;}float axis07(float z){return 180;}
 void sky(Canvas c){}float left(Roof b){return 0;}float width(Roof b){return 60;}float snowWidth(Roof b){return 60;}float snowLeft(Roof b){return 0;}float[] surface(Roof b){return line;}
}
class Canvas{
 float limit=166;int tiles,n,lines;float end;
 void drawRect(float l,float y,float r,float b,Paint p){assert l==0&&r==360&&b>y&&b<=limit+.001f;tiles++;end=r;}
 void drawBitmap(Bitmap b,Object unused,RectF rect,Paint p){
  if(rect.x<=0){assert tiles==0||end>=360;}else assert tiles>0&&end>=rect.x;
  end=rect.r;tiles++;
 }
 void drawLines(float[] buf,int start,int count,Paint p){n=count/4;for(int i=0;i<count;i++)assert Float.isFinite(buf[i]);}
 void drawLine(float x,float y,float a,float b,Paint p){lines++;}
 void drawOval(float a,float b,float x,float y,Paint p){}
 void drawCircle(float x,float y,float r,Paint p){assert Float.isFinite(y)&&r>=0;}
 int save(){return 1;}void translate(float x,float y){}void scale(float a,float b){}void restoreToCount(int n){}
}
class Test{
 public static void main(String[] args){
  Weather w=new Weather();Weather.Roof b=new Weather.Roof();java.util.Arrays.fill(b.snow,2);
  Weather.Roof row=new Weather.Roof(),hidden=new Weather.Roof();
  w.roofs.add(row);w.roofs.add(hidden);hidden.w=40;hidden.y=20;
  hidden.seen=-1;assert Atmos.cloudBottom(w)==166;
  hidden.seen=0;hidden.x=-41;assert Atmos.cloudBottom(w)==166;
  row.w=50;row.y=100;
  for(int i=0;i<80;i++){row.x=i*2;assert Atmos.cloudBottom(w)==166;}
  for(int i=0;i<60;i++)Atmos.cloudBottom(w);
  assert Atmos.cloudBottom(w)==148;
  for(int i=0;i<1800;i++){
   row.seen=i%3==0?-1:0;row.x=i%560-100;row.y=50+i%90;row.w=30+i%51;
   assert Atmos.cloudBottom(w)==148;
  }
  w.H=400;assert Atmos.cloudBottom(w)==104;
  w.H=780;row.seen=0;
  System.out.println("Swipe, bounce, missing icons and resize passed");
  for(int m=0;m<18;m++){
   int count=m==7||m==12||m==17?2:3;w.mode=m;w.water=m==1;int before=BitmapFactory.calls;boolean eligible=java.util.Arrays.asList(1,4,5,7,8,12,13,16,17).contains(m);
   if(eligible){
    w.cloudLayer=true;Atmos.prepare(w);long limit=System.nanoTime()+2000000000L;
    while(!Atmos.cached(m)&&System.nanoTime()<limit)Thread.yield();
    assert Atmos.cached(m);
   }
   for(int i=0;i<3600;i++){
    w.tick=i;w.cloudLayer=i>0;Canvas c=new Canvas();
    row.x=i%560-100;row.y=48+i%90;row.w=30+i%51;
    // A moving row cannot set the anchor.
    assert Atmos.cloudBottom(w)==c.limit;
    Atmos.clouds(w,c);
    if(i>0&&eligible)assert c.tiles==count&&c.end>=360;else assert c.tiles==0;
    assert Atmos.hail(w,10)==(m==14?14:10);
    if(m==0||m==15){
     for(int k=0;k<33;k++)w.line[k]=100+(float)Math.sin(k+i)*5;
     java.util.Arrays.fill(w.lower,108);
     float[] old=w.line.clone();
     Atmos.taper(w,b);assert java.util.Arrays.equals(old,w.line);
     float left=i%41,width=16+i%85;
     for(float[] band:new float[][]{w.lower,w.crest}){
      Path path=new Path();path.right=left+width;
      Atmos.rounded(path,left,width/32f,band);assert path.n==48;
     }
     for(int k=0;k<6;k++){assert Atmos.outline[k]>=Atmos.outline[k+1];assert Atmos.outline[32-k]>=Atmos.outline[31-k];}
    }
    Atmos.rim(w,c,b);Atmos.strike(w,c,i,1);assert c.lines==(m==4&&i<=280?9:0);
    if(m==5){HomePulse.saver=i%2==0;Atmos.wrap(w,c);assert c.n>0&&c.n<=(HomePulse.saver?42:84);
     for(int k=0;k<c.n*4;k+=2){float z=(w.floor07()-Atmos.ribbons[k+1])/w.height07();assert z>=.034f&&z<=.421f;}
    }
   }
   assert BitmapFactory.calls-before==(eligible?count:0);
  }
  System.out.println("64800 simulated frames passed. Cloud bounds, cache, toggle, wrap budget, impact timing and roof array bounds.");
 }
}
"""
with tempfile.TemporaryDirectory() as out:
 f=Path(out,'Atmos.java');f.write_text(src)
 subprocess.run(['java','-jar',os.getenv('KIT','../kit')+'/ecj.jar','-17','-nowarn','-proc:none','-d',out,str(f),'java/CloudTiles.java'],check=True)
 subprocess.run(['java','-ea','-cp',out,'dev.oneweather.trial.Test'],check=True)
