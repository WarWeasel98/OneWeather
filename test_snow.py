from pathlib import Path
import tempfile,os,subprocess
code=Path('java/MotionSnow.java').read_text().replace('import android.os.SystemClock;','')
code+="""
class SystemClock {static long uptimeMillis(){return 50;}}
class Weather {
 int mode;boolean water,owRestored;
 static class Roof {
  float x,y,w,seed;int seen;boolean changed;float[] snow=new float[17];Roof owVisual;long owTime;
 }
}
class SnowTest{
 public static void main(String[] args){
  Weather w=new Weather();
  for(int mode=0;mode<18;mode++){
   w.mode=mode;Weather.Roof b=new Weather.Roof();
   assert (MotionSnow.display(w,b)!=b)==(mode==0||mode==15);
  }
  for(int fps:new int[]{20,30,60,90,120}){
   Weather.Roof b=new Weather.Roof();
   Weather.Roof v=MotionSnow.sample(b,0,false);assert v!=b;
   java.util.Arrays.fill(b.snow,6);
   float last=0;
   for(int j=1;j<=2*fps;j++){
    b.x=j;b.y=-j;b.w=30+j*.1f;
    long now=Math.round(j*1000.0/fps);
    assert MotionSnow.sample(b,now,false)==v;
    assert v.x==b.x&&v.y==b.y&&v.w==b.w;
    for(int i=0;i<17;i++){
     assert b.snow[i]==6&&v.snow[i]>=last&&v.snow[i]<=6;
     assert Math.abs(v.snow[i]-6*(1-Math.exp(-now/155.0)))<.003;
    }
    if(j==1)assert v.snow[0]<1.7;
    last=v.snow[0];
   }
   assert last==6;
   java.util.Arrays.fill(b.snow,0);
   assert MotionSnow.sample(b,2010,false).snow[0]==0;
   b.snow[4]=3;assert MotionSnow.sample(b,3000,false).snow[4]==3;
  }
  Weather.Roof saved=new Weather.Roof();saved.snow[8]=4;
  assert MotionSnow.sample(saved,600,true).snow[8]==4;
  System.out.println("Five frame rates, 17 points, motion, scale, original depth, immediate shedding, restore and 18 scene routes passed.");
 }
}
"""
with tempfile.TemporaryDirectory() as d:
 f=Path(d,'MotionSnow.java');f.write_text(code)
 subprocess.run(['java','-jar',os.getenv('KIT','../kit')+'/ecj.jar','-8','-proc:none','-d',d,str(f)],check=True)
 subprocess.run(['java','-ea','-cp',d,'dev.oneweather.trial.SnowTest'],check=True)
