package dev.oneweather.trial;

// One independent table per process. No preference reads during drawing.
final class MotionDensity {
 static final int[] MODES={1,12,17,4,5,0,15,13,14,16,3,2};
 static final int HOME=150, STUDIO=200;
 static final String EXTRA="owParticleDensity";
 private static final int[] table=new int[18];
 static boolean supports(int m){return (m>=0&&m<=5)||(m>=12&&m<=17);}
 static String key(int m){return EXTRA+m;}
 static int bound(int p,int max){return Math.max(25,Math.min(max,p));}
 static int percent(int m){return supports(m)&&table[m]!=0?table[m]:100;}
 static void preview(int m,int p){if(supports(m))table[m]=bound(p,STUDIO);}
 static void receive(int[] data,boolean saver){
  for(int m:MODES)table[m]=data!=null&&data.length==18?bound(data[m],saver?100:HOME):100;
 }
 static int scaled(int m,int n){
  int p=percent(m);return p==100?n:(n*p+50)/100;
 }
 static int debris(){return scaled(5,16);}
}
