package dev.oneweather.trial;
import android.widget.*;
class Main extends android.app.Activity {
 void send(int mode){} void select(int source){} void checkWeather(TextView t){} void show(){}
 Button check,city,start;Button[] sources,weatherButtons;Switch tilt,lens,sun,cloud;
 TextView heading,current,details,status,diagnostics,note;
 int mode; FrameLayout stage; Weather preview; boolean visible;
 android.content.SharedPreferences prefs;
}
class City {static void choose(Main a){}}
