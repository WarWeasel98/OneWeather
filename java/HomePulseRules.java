package dev.oneweather.trial;

// Bits denote opt-outs, so upgrades with no stored value retain 4o behavior.
final class HomePulseRules {
 // Corrections are percentages of the unmodified, transformed artwork.
 static int curve;
 static float bend(float depth,int amount){return depth+depth*amount/100f;}
 static float edgeDepth(float depth,float width){
  if(curve==0)return depth;
  float flat=width*(.022f/.95f);
  return flat+bend(depth-flat,curve);
 }
 static float snowDepth(float fraction){
  return curve==0?fraction:.017f+bend(fraction-.017f,curve);
 }
 static int roofX,roofY,roofWidth;
 static int limit(int n,int max){return Math.max(-max,Math.min(max,n));}
 static void align(int x,int y,int width){
  roofX=limit(x,25);roofY=limit(y,25);roofWidth=limit(width,30);
 }
 static float left(float x,float width,int offset,int growth){
  return x+width*(offset-.5f*growth)/100f;
 }
 static float top(float y,float width,int offset){return y+width*offset/100f;}
 static float span(float width,int growth){return width+width*growth/100f;}
 static final int HOME=18,DRAWER=19,MASTER=20,ALL=(1<<18)-1;
 static boolean on(int mask,int bit){return (mask&(1<<bit))==0;}
 static int set(int mask,int bit,boolean on){return on?mask&~(1<<bit):mask|(1<<bit);}
 static boolean enabled(int mask,int mode){
  return mode>=0&&mode<18&&on(mask,MASTER)&&on(mask,mode)&&(on(mask,HOME)||on(mask,DRAWER));
 }
 static boolean split(int mask){return on(mask,HOME)!=on(mask,DRAWER);}
 static int scene(int mask,int mode,int wind){
  if(mode<0||mode>=18)return mode;
  if(!on(mask,mode)&&on(mask,3)&&wind!=0&&(mode==6||mode==7||mode==8||mode==11))return 3;
  return mode;
 }
}
