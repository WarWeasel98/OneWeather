package dev.oneweather.trial;
import android.graphics.Canvas;

// One temporary group for the entire row set during re-entry only.
// Normal draws bypass saveLayerAlpha. No extra animator or timer.
final class MotionCaps {
 static int restore;
 static boolean begin(Weather w, Canvas c){
  restore=0;
  int alpha=HomePulse.capAlpha(w);
  if(alpha==0)return false;
  if(alpha<255&&!w.roofs.isEmpty())restore=c.saveLayerAlpha(null,alpha);
  return true;
 }
 static void end(Canvas c){
  if(restore>0){c.restoreToCount(restore);restore=0;}
 }
}
