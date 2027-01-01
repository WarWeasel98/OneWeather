from pathlib import Path
import os, tempfile,subprocess
src=Path('java/AtmosWater.java').read_text().replace('import android.graphics.*;','')
src+="""
class Weather { static class Drop {int type;float r,u,x,y;}}
class Matrix {
 float x,y;void setTranslate(float x,float y){this.x=x;this.y=y;}
 void postTranslate(float a,float b){x+=a;y+=b;}
 void setScale(float a,float b){assert a>0&&b>0;x=y=0;}
 void postScale(float a,float b){x*=a;y*=b;}
 void postRotate(float angle){assert Float.isFinite(angle)&&Math.abs(angle)<=90;}
}
class Paint {static int ANTI_ALIAS_FLAG=1,FILTER_BITMAP_FLAG=2;Paint(int a){}}
class Bitmap{
 static class Config{static int ARGB_8888=1;}
 static int count;
 static Bitmap createBitmap(int[] p,int w,int h,int type){
  count++;int brightest=0;
  for(int i=0;i<w*h;i++)brightest=Math.max(brightest,p[i]>>>24);
  assert brightest>110;
  if(w==20){
   int y=52*w;
   assert (p[y+10]>>>24)>0;
   assert (p[y+10]>>>24)>(p[22*w+10]>>>24);
   assert (p[10]>>>24)==0;
  }
  return new Bitmap();
 }
}
class Canvas{
 int calls;
 void drawBitmap(Bitmap b,Matrix m,Paint p){assert b!=null&&Float.isFinite(m.x+m.y);calls++;}
}
class Test {
 public static void main(String[] args){
  Canvas c=new Canvas();Weather.Drop d=new Weather.Drop();
  for(int i=0;i<5000;i++){
   d.type=i%3;d.x=i%360;d.y=i%780;d.u=i%11-5;d.r=(i%100)*.035f;
   AtmosWater.draw(c,d,i%18-5);
   assert d.x==i%360&&d.y==i%780&&d.u==i%11-5&&d.r==(i%100)*.035f;
  }
  assert c.calls==5000&&Bitmap.count==5;
  System.out.println("5000 water draw calls, five cached textures, finite transforms and unchanged particle state passed.");
 }
}
"""
with tempfile.TemporaryDirectory() as out:
 f=Path(out,'AtmosWater.java');f.write_text(src)
 subprocess.run(['java','-jar',os.getenv('KIT','../kit')+'/ecj.jar','-17','-nowarn','-proc:none','-d',out,str(f)],check=True)
 subprocess.run(['java','-ea','-cp',out,'dev.oneweather.trial.Test'],check=True)
