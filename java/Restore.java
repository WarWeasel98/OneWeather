package dev.oneweather.trial;
import android.content.*;
public final class Restore extends BroadcastReceiver {
 public void onReceive(Context c,Intent intent){
  if(!Intent.ACTION_BOOT_COMPLETED.equals(intent.getAction())&&!Intent.ACTION_MY_PACKAGE_REPLACED.equals(intent.getAction()))return;
  Update.schedule(c);
  Sync.apply(c);
 }
}
