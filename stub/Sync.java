package dev.oneweather.trial;
import android.content.*;
class Sync {static void apply(Context c){}static int source(SharedPreferences p){return p.getInt("source",0);}}
class Conditions {
 int mode,level; static Conditions wmo(int c, boolean day,double w,double r){return null;}
 static Conditions samsung(String s){return null;}
 static long remaining(long now,long at,boolean net){return 0;}
}
