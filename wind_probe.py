import tempfile,subprocess
from pathlib import Path
s=Path('check.py').read_text()
s=s[s.index(" code=Path('java/Wind.java')"):];stub=s[s.index('class Intent {'):s.index('class Test {')]
src=Path('java/Wind.java').read_text().replace('android.content.Intent','Intent').replace('import android.graphics.*;','').replace('if(X< -15','c.X[i]=X;if(X< -15')
stub=stub.replace('int depth','float[] X=new float[166]; int depth')
src+=stub+'''
class Test{
 public static void main(String[] args){
 Wind f=new Wind();
 for(int[] test:new int[][]{{1,1},{2,2},{3,3},{1,2},{2,3},{2,6},{3,1}}){
  int jumps=0,all=0,both=0,pops=0;
  Canvas a=new Canvas(),b=new Canvas();
  for(int frame=300;frame<108000;frame+=163){
   f.flow(a,780,frame,test[0]);f.flow(b,780,frame+1,test[1]);
   for(int i=0;i<Math.min(Wind.density(test[0]&3,1170,false),Wind.density(test[1]&3,1170,false));i++){
    double d=Math.abs(a.X[i]-b.X[i]);d=Math.min(d,780-d);
    if(d>60)jumps++;all++;
    if(a.X[i]>=0&&a.X[i]<540&&b.X[i]>=0&&b.X[i]<540){both++;if(d>60)pops++;}
   }
  }
  System.out.printf("%d to %d >60 units %.2f%% both x onscreen %.2f%% %d/%d%n",test[0],test[1],jumps*100./all,pops*100./both,pops,both);
 }
 }
}
'''
with tempfile.TemporaryDirectory() as out:
 p=Path(out,'Wind.java');p.write_text(src)
 subprocess.run(['java','-jar','../kit/ecj.jar','-17','-nowarn','-proc:none','-d',out,str(p),'java/WindProfile.java'],check=True)
 subprocess.run(['java','-ea','-cp',out,'dev.oneweather.trial.Test'],check=True)
