from pathlib import Path
import subprocess, tempfile, os
s=Path("java/AtmosStorm.java").read_text().replace('import android.graphics.*;', '')
s+="""
class Paint{int alpha,color;Paint(int n){} void setShader(Object s){} void setAlpha(int a){assert a>=0&&a<=255;alpha=a;} void setColor(int x){color=x;}void setStrokeWidth(float x){assert x==.78f;}}
class Shader{enum TileMode{CLAMP}}
class RadialGradient{RadialGradient(Object...args){}}
class PathMeasure{void setPath(Path p,boolean f){}float getLength(){return 400;}boolean getPosTan(float n,float[] xy,float[] tan){xy[0]=125;xy[1]=n;return true;}}
class Path{int lines;void moveTo(float x,float y){}void lineTo(float x,float y){assert Float.isFinite(x+y);lines++;}}
class Canvas{int depth,heads,tails;int save(){return depth++;}void restoreToCount(int n){depth=n;}void scale(float x,float y){assert x>0&&y>0;}void translate(float x,float y){assert Float.isFinite(x+y);}
void drawCircle(float x,float y,float r,Paint p){assert Float.isFinite(x+y+r);}
void drawLine(float x,float y,float u,float v,Paint p){assert Float.isFinite(x+y+u+v)&&Math.hypot(x-u,y-v)<3.4;tails++;}}
class Weather{int mode,startBolt,legacy;float endX=150,endY=450;Path channel=new Path(),forks=new Path();static float brightness(long a){return .37f;}void sparks(Canvas c,long age,float width){legacy++;}}
class Test{
 public static void main(String[] args){
  Weather w=new Weather();Canvas c=new Canvas();int doubles=0;
  for(int n=0;n<300;n++){
   w.mode=4;w.startBolt=n;w.forks.lines=0;AtmosStorm.branch(w);assert w.forks.lines==36;
   assert AtmosStorm.flash(w,c,100)==1;
   float p=AtmosStorm.flash(w,c,300);
   if(n%3==1){assert p==.79f;doubles++;}else assert p<.2f;
   for(int a=-1;a<=800;a++){
    c.heads=c.tails=0;
    float b=AtmosStorm.flash(w,c,a);assert b>=0&&b<=1;
    assert c.depth==0;
   }
  }
  assert doubles==100&&w.legacy==0;
  w.mode=5;w.forks.lines=0;AtmosStorm.branch(w);assert w.forks.lines==0;
  assert AtmosStorm.flash(w,c,300)==.37f;
  System.out.println("300 strike sequences passed including pulse timing, branches, cleanup and tornado fallback");
 }
}
"""
with tempfile.TemporaryDirectory() as tmp:
 p=Path(tmp)/"AtmosStorm.java";p.write_text(s)
 subprocess.run(["java","-jar",os.getenv("KIT","../kit")+"/ecj.jar","-8","-proc:none","-d",tmp,str(p)],check=True)
 subprocess.run(["java","-ea","-cp",tmp,"dev.oneweather.trial.Test"],check=True)
