"""Exercise the APK's preference and intent logic with in-memory Android substitutes."""
from pathlib import Path
import tempfile,subprocess,os,re
s=Path('java/DashboardEffects.java').read_text()
groups=re.findall(r'group\(page,Loc.get\(a,"[^"]+","[^"]+"\),([0-9,]+)\);',s)
assert len(groups)==4 and sorted(int(k) for group in groups for k in group.split(','))==list(range(18))
assert 'setNegativeButton(Loc.get(a,"cancel","Cancel"),null)' in s
send=s[s.index(' static void send'):s.index(' void refresh')]
reset=s[s.index('    Update.seq++'):s.index('   }).show();')]
changed=s[s.index('   mask=set('):s.index('  });',s.index('   mask=set('))]
src="""package dev.oneweather.trial;
import static dev.oneweather.trial.HomePulseRules.*;
class SharedPreferences extends java.util.HashMap<String,Integer>{
 int getInt(String s,int d){return getOrDefault(s,d);}
 Editor edit(){return new Editor();}
 class Editor{
  Editor putInt(String k,int v){put(k,v);return this;}
  Editor remove(String k){SharedPreferences.this.remove(k);return this;}
  void apply(){}
 }
}
class Intent extends SharedPreferences{ int[] values;void putExtra(String k,int[] v){values=v;}
 int getIntExtra(String k,int d){return getInt(k,d);}
 boolean getBooleanExtra(String k,boolean d){return getIntExtra(k,d?1:0)>0;}
 void putExtra(String k,int v){put(k,v);}
}
class Activity{int stops,reloads;SharedPreferences prefs=new SharedPreferences();void send(int m){assert m==-1;stops++;}void recreate(){reloads++;}}
class Update{static int seq,schedules;static void schedule(Activity a){schedules++;}}
class Sync{static int applies;static void apply(Activity a){applies++;}static int source(SharedPreferences p){return p.getInt("source",0);}}
class Dashboard{static void update(Activity a){}}
class EffectsTest{
 static final String KEY="owHidden";
 Activity a=new Activity();int mask;
 void refresh(){}
"""+send+" void change(int id,boolean value){"+changed+"} void reset(){"+reset+"""} 
 public static void main(String[] args){
  EffectsTest e=new EffectsTest();SharedPreferences p=e.a.prefs;
  p.put("source",1);p.put("owSaver",1);p.put("follow",1);p.put("coords",53);p.put("history",77);p.put("cloud",0);
  for(int i=0;i<18;i++){
   Intent a=new Intent();a.put("auto",1);a.put("mode",i);
   send(a,p);assert a.get("mode")==i&&a.get(KEY)==0;
  }
  e.change(9,false);e.change(DRAWER,false);int saved=p.get(KEY);
  e.change(MASTER,false);assert !enabled(p.get(KEY),1);
  e.change(MASTER,true);assert p.get(KEY)==saved&&enabled(saved,1)&&!enabled(saved,9);
  assert p.get("source")==1&&p.get("cloud")==0&&p.get("owSaver")==1&&Update.schedules==0;
  e.change(6,false);Intent sky=new Intent();sky.put("mode",6);sky.put("auto",1);sky.put("owWind",2);send(sky,p);
  assert sky.get("mode")==3&&sky.get("owWind")==2;
  e.change(3,false);sky.put("mode",6);send(sky,p);assert sky.get("mode")==6&&sky.get("owWind")==0;
  Intent probe=new Intent();probe.put("probe",1);send(probe,p);assert probe.size()==1;
  assert Sync.applies==6;
  Intent trial=new Intent();send(trial,p);
  assert trial.get("roofWidth")==0&&trial.get("roofX")==0&&trial.get("roofY")==0;
  p.put("roofX",-9);p.put("roofY",7);p.put("roofWidth",12);send(sky,p);send(trial,p);
  for(Intent msg:new Intent[]{trial,sky}){
   align(msg.get("roofX"),msg.get("roofY"),msg.get("roofWidth"));
   assert roofX==-9&&roofY==7&&roofWidth==12;
  }
  p.put("roofCurve",75);send(trial,p);assert trial.get("roofCurve")==75;
  for(int n=-100;n<=100;n++){
   curve=n;
   assert Math.abs(snowDepth(.097f)-(.097f+n*.0008f))<.0001f;
   assert Math.abs(edgeDepth(16,95)-(16+13.8f*n/100))<.0001f;
   assert snowDepth(.017f)==.017f;
   if(n==0)assert edgeDepth(16,95)==16&&snowDepth(.097f)==.097f;
  }
  System.out.println("201 corner settings passed");
  int count=0;
  for(float w:new float[]{24,48,54.5f,82,120,165}){
   for(int x=-25;x<=25;x++)for(int y=-25;y<=25;y++)for(int g=-30;g<=30;g++){
    float l=left(95,w,x,g),t=top(82,w,y),r=span(w,g);
    assert Math.abs(l+r/2-(95+w/2+x*w/100))<.001;
    assert Math.abs(t-(82+y*w/100))<.001&&r>0;
    if(x==0&&y==0&&g==0)assert l==95&&t==82&&r==w;
    count++;
   }
  }
  System.out.println(count+" icon alignment cases passed");
  for(int m:MODES)p.put(key(m),m==0?25:190);
  for(Intent msg:new Intent[]{trial,sky}){
   send(msg,p);assert msg.values[0]==25&&msg.values[1]==150;
   receive(msg.values,true);assert percent(0)==25&&percent(1)==100;
   receive(msg.values,false);assert percent(1)==150;
  }
  p.put("source",0);e.change(0,false);assert e.a.stops==1;
  e.reset();assert e.a.stops==2&&e.a.reloads==1&&Update.schedules==1;
  assert p.size()==4&&p.get("source")==0&&p.get("coords")==53&&p.get("follow")==1&&p.get("history")==77;
  System.out.println("Upgrade defaults, all 18 UI entries, remembered choices, mixed wind, probes, trial stop and selective reset passed");
 }
}
"""
density=Path('java/DashboardDensity.java').read_text()
src+='class DashboardDensity { '+density[density.index(' static int read'):density.index(' String text(')]+'}'
src=src.replace('import static dev.oneweather.trial.HomePulseRules.*;', 'import static dev.oneweather.trial.HomePulseRules.*;import static dev.oneweather.trial.MotionDensity.*;')
with tempfile.TemporaryDirectory() as d:
 f=Path(d,'EffectsTest.java');f.write_text(src)
 subprocess.run(['java','-jar',os.getenv('KIT','../kit')+'/ecj.jar','-17','-nowarn','-proc:none','-d',d,str(f),'java/HomePulseRules.java','java/MotionDensity.java'],check=True)
 subprocess.run(['java','-ea','-cp',d,'dev.oneweather.trial.EffectsTest'],check=True)
