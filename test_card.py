from pathlib import Path
import subprocess,tempfile,os
code=Path('java/DashboardScene.java').read_text()
phase=code[code.index(' static int phase('):code.index(' void sync(')]
test="""package dev.oneweather.trial;
class CardTest {
"""+phase+"""
 public static void main(String[] args){
  long now=java.time.Instant.parse("2026-12-28T18:00:00Z").toEpochMilli();
  Solar s=Solar.at("34.6&longitude=-98.4",now);
  assert phase(Solar.city(34.6,-98.4,s.rise-31*60000),s.rise-31*60000,0,0)==0;
  assert phase(s,s.rise,0,0)==1;
  assert phase(s,now,0,0)==2;
  assert phase(s,s.set,0,0)==3;
  assert phase(Solar.city(34.6,-98.4,s.set+31*60000),s.set+31*60000,0,0)==0;
  for(int lat:new int[]{90,-90}){Solar polar=Solar.city(lat,0,now);assert phase(polar,now,0,0)==(polar.day?2:0);}
  for(int start:new int[]{5,360,1040}){
   int end=(start+720)%1440;
   for(int i=0;i<1440;i++){
    long at=now+(i-1080)*60000L;
    Solar f=Solar.at("@"+start+","+end,at);
    int elapsed=(i-start+1440)%1440;
    int expected=elapsed<30||elapsed>1410?1:Math.abs(elapsed-720)<30?3:elapsed<720?2:0;
    assert phase(f,at,start,end)==expected;
   }
  }
  System.out.println("Lawton, polar day and night, 4320 custom and overnight card minutes passed");
 }
}
"""
with tempfile.TemporaryDirectory() as out:
 f=Path(out,'CardTest.java');f.write_text(test)
 subprocess.run(['java','-jar',os.getenv('KIT','../kit')+'/ecj.jar','-17','-nowarn','-proc:none','-d',out,str(f),'java/Solar.java'],check=True)
 subprocess.run(['java','-ea','-Duser.timezone=UTC','-cp',out,'dev.oneweather.trial.CardTest'],check=True)
