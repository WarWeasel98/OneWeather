import tempfile,subprocess,os,io,re,base64
from pathlib import Path
from PIL import Image
tiles=re.findall('return "([^"]+)";',Path('java/AtmosVapor.java').read_text())
assert len(set(tiles))==40
for data in tiles:
 image=Image.open(io.BytesIO(base64.b64decode(data)))
 image.load()
 assert image.size==(88,132) and image.mode=='RGBA'
src=Path('java/AtmosTwister.java').read_text().replace('import android.graphics.*;','').replace('import android.util.Base64;','')
src+="""
class Bitmap {}
class Paint {static int FILTER_BITMAP_FLAG=1,ANTI_ALIAS_FLAG=2;Paint(int n){}void setAlpha(int a){}}
class Base64 {static int DEFAULT=0;static byte[] decode(String s,int n){return java.util.Base64.getDecoder().decode(s);}}
class BitmapFactory {static Bitmap decodeByteArray(byte[] a,int b,int c){return new Bitmap();}}
class Weather {
 int tick,twTick;float[] twCurve;
 float growth(){float p=Math.min(1,Math.max(0,(tick-24)/66f));return p*p*(3-2*p);}
 float height07(){return 780*.158f*growth();}
 float floor07(){return 776;}
 float radius07(float z){return (5.4f+10*z+32*z*z*z)*growth()*(1+.05f*(float)Math.sin(tick*.071f-7*z));}
}
class Canvas {
 Weather w;
 void drawBitmapMesh(Bitmap tile,int a,int b,float[] mesh,int o,int[] colors,int off,Paint p){
  assert a==1&&b==32&&tile!=null;
  for(int i=0;i<=b;i++){
   int k=i*4;float z=1-i/32f;
   assert mesh[k]>=0&&mesh[k+2]<=360;
   assert Math.abs(mesh[k+2]-mesh[k]-2*w.radius07(z)*44/31)<.0001;
   assert mesh[k+1]==w.floor07()-w.height07()*z;
   assert mesh[k+1]==mesh[k+3];
   if(k>0)assert mesh[k+1]>mesh[k-3];
  }
 }
}
class Run {
 public static void main(String[] a){
  Weather w=new Weather();Canvas c=new Canvas();c.w=w;
  AtmosTwister.decode();float max=0,lag=0,delta=0,last=0;
  for(int i=90;i<3690;i++){
   w.tick=i;
   assert AtmosTwister.draw(w,c);
   float x=AtmosTwister.axis(w,0),y=AtmosTwister.axis(w,1);
   lag=Math.max(lag,Math.abs(y-x));
   if(i>90)delta=Math.max(delta,Math.abs(x-last));last=x;
   double t=i/60.,base=AtmosTwister.track(t);
   for(int j=0;j<=64;j++){
    float z=j/64f;
    float v=AtmosTwister.axis(w,z);
    max=Math.max(max,(float)Math.abs(v-base-AtmosTwister.offset(z,t,base)));
   }
  }
  assert lag>10&&delta<5&&max<.25;
  System.out.println("3600 T1 updates passed. Max curve error "+max+", max base step "+delta+", peak lag "+lag+" in 360-wide coordinates.");
 }
}
"""
with tempfile.TemporaryDirectory() as out:
 f=Path(out,'AtmosTwister.java');f.write_text(src)
 subprocess.run(['java','-jar',os.getenv('KIT','../kit')+'/ecj.jar','-17','-nowarn','-proc:none','-d',out,str(f),'java/AtmosVapor.java'],check=True)
 subprocess.run(['java','-ea','-cp',out,'dev.oneweather.trial.Run'],check=True)
