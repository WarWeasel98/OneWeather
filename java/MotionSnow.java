package dev.oneweather.trial;

import android.os.SystemClock;

// Only the final paint pass sees these eased depths. All collisions, saves,
// releases and transfers use the actual accumulation on the original roof.
final class MotionSnow {
 static Weather.Roof display(Weather w,Weather.Roof roof){
  if(w.mode!=0&&w.mode!=15&&!w.water)return roof;
  return sample(roof,SystemClock.uptimeMillis(),w.owRestored);
 }
 static Weather.Roof sample(Weather.Roof roof,long now,boolean restored){
  Weather.Roof view=roof.owVisual;
  long elapsed=now-roof.owTime;
  boolean first=view==null;
  if(first){
   view=new Weather.Roof();
   roof.owVisual=view;
  }
  roof.owTime=now;
  // Never interpolate screen position. A returning icon should already
  // carry its saved cap, and a shed cap must disappear with its flakes.
  view.x=roof.x;view.y=roof.y;view.w=roof.w;view.seen=roof.seen;
  if(view.seed!=roof.seed){view.seed=roof.seed;view.changed=true;}
  boolean reset=first?restored:elapsed<0||elapsed>450;
  int dt=first?16:(int)Math.min(64L,Math.max(0L,elapsed));
  float gain=reset?1f:gainAt[dt];
  for(int i=0;i<17;i++){
   float target=roof.snow[i],last=view.snow[i];
   if(last==target)continue;
   float delta=target-last;
   view.snow[i]=reset||target==0f||Math.abs(delta)<=.002f?target:last+(delta<0f?Math.min(1f,gain*1.35f):gain)*delta;
   view.changed=true;
  }
  return view;
 }
 private static final float[] gainAt=new float[65];
 static {
  for(int i=1;i<gainAt.length;i++)gainAt[i]=(float)(1-Math.exp(-i/155.0));
 }
}
