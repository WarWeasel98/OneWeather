package dev.oneweather.trial;
import android.app.*;
import android.widget.*;
import android.content.*;
import android.content.res.ColorStateList;
import android.view.*;
import static dev.oneweather.trial.Dashboard.*;
import static dev.oneweather.trial.HomePulseRules.*;

final class DashboardEffects {
 static final String KEY="owHidden";
 final Dashboard ui;
 final Main a;
 final Switch[] switches=new Switch[21];
 final Button entry;
 TextView summary,note;
 int mask;
 DashboardEffects(Dashboard d,LinearLayout p){
  ui=d;a=d.a;mask=a.prefs.getInt(KEY,0);
  entry=d.row(p,"",18);entry.setOnClickListener(v->open());refresh();
 }
 static void send(Intent i,SharedPreferences p){
  if(i.getBooleanExtra("probe",false))return;
  int mask=p.getInt(KEY,0);
  i.putExtra(KEY,mask);DashboardDensity.send(i,p);
  for(String key:new String[]{"roofX","roofY","roofWidth","roofCurve"})i.putExtra(key,p.getInt(key,0));
  if(!on(mask,3))i.putExtra("owWind",0);
  if(i.getBooleanExtra("auto",false)){
   int mode=i.getIntExtra("mode",-1);
   int scene=scene(mask,mode,i.getIntExtra("owWind",0));
   if(scene!=mode)i.putExtra("mode",scene);
  }
 }
 void refresh(){
  int n=18-Integer.bitCount(mask&ALL);
  String count=n+" of 18 on";
  String state=!on(mask,MASTER)?Loc.get(a,"paused_label","Paused"):!on(mask,HOME)&&!on(mask,DRAWER)?Loc.get(a,"both_screens_off","Both screens off"):count;
  entry.setText(Loc.get(a,"weather_effects","Weather effects")+"   ·   "+state);
  if(summary==null)return;
  summary.setText(count);
  boolean enabled=on(mask,MASTER);
  for(int i=0;i<MASTER;i++){
   switches[i].setEnabled(enabled);switches[i].setAlpha(enabled?1:.43f);
  }
  note.setText(!enabled?"Effects paused. Your choices are saved.":!on(mask,HOME)&&!on(mask,DRAWER)?"Both screens are off.":n==0?"All individual effects are off.":"Weather updates run independently.");
 }
 void toggle(LinearLayout box,int id,String label,int glyph){
  Switch b=new Switch(a);switches[id]=b;ui.type(b,id==MASTER?19:15,WHITE,true);
  b.setText(label);b.setMinHeight(ui.dp(53));b.setSwitchPadding(ui.dp(8));
  int[][] states={{android.R.attr.state_checked},{}};
  b.setThumbTintList(new ColorStateList(states,new int[]{ICE,DIM}));
  b.setTrackTintList(new ColorStateList(states,new int[]{0xff417994,0xff3a4b61}));
  if(glyph>=0){
   Glyph g=new Glyph(glyph);g.setBounds(0,0,ui.dp(23),ui.dp(23));
   b.setCompoundDrawablesRelative(g,null,null,null);b.setCompoundDrawablePadding(ui.dp(12));
  }
  b.setChecked(on(mask,id));ui.add(box,b,0);
  b.setOnCheckedChangeListener((button,value)->{
   mask=set(mask,id,value);a.prefs.edit().putInt(KEY,mask).apply();
   refresh();Dashboard.update(a);
   if(Sync.source(a.prefs)==0)a.send(-1);else Sync.apply(a);
  });
 }
 void group(LinearLayout page,String title,int... ids){
  LinearLayout box=ui.card(page);ui.pad(box,17,7);
  ui.add(box,ui.text(title,14,ICE,true),6);
  for(int id:ids)toggle(box,id,Loc.effect(a,id),id);
 }
 void open(){open(false);}
 void open(boolean screens){
  Dialog d=new Dialog(a,android.R.style.Theme_Material_NoActionBar);
  ScrollView scroll=new ScrollView(a);scroll.setBackgroundColor(BG);
  scroll.setOnApplyWindowInsetsListener((v,w)->{
   android.graphics.Insets z=w.getInsets(WindowInsets.Type.systemBars()|WindowInsets.Type.displayCutout());
   v.setPadding(z.left,z.top,z.right,z.bottom);return w;
  });
  LinearLayout page=ui.stack(false);ui.pad(page,17,12);scroll.addView(page);
  Button back=ui.style(ui.make(Loc.get(a,"back_settings","‹   Settings")),BG,WHITE,16,15);
  back.setGravity(Gravity.START|Gravity.CENTER_VERTICAL);back.setOnClickListener(v->d.dismiss());ui.add(page,back,0);
  ui.add(page,ui.text(screens?Loc.get(a,"row_home_drawer","Home & app drawer"):Loc.get(a,"weather_effects","Weather effects"),27,WHITE,true),4);
  LinearLayout top=ui.card(page);top.setBackground(ui.new Peaks());top.setPadding(ui.dp(16),ui.dp(5),ui.dp(16),ui.dp(46));
  toggle(top,MASTER,Loc.get(a,"all_weather_effects","All weather effects"),-1);
  note=ui.text("",14,WHITE,false);note.setMaxWidth(ui.dp(214));ui.add(top,note,0);
  ui.title(page,Loc.get(a,"show_effects_on","Show effects on"),21);
  LinearLayout targets=ui.card(page);ui.pad(targets,17,4);
  toggle(targets,HOME,Loc.get(a,"home_screen","Home screen"),21);toggle(targets,DRAWER,Loc.get(a,"app_drawer","App drawer"),19);
  LinearLayout line=ui.stack(true);ui.add(page,line,22);
  ui.share(line,ui.text(Loc.get(a,"individual_effects","Individual effects"),18,WHITE,true),0);
  summary=ui.text("",14,ICE,false);line.addView(summary);
  group(page,Loc.get(a,"cat_rain_storms","Rain & storms"),1,12,17,4,5);
  group(page,Loc.get(a,"cat_snow_ice","Snow & ice"),0,15,13,14,16);
  group(page,Loc.get(a,"cat_sky","Sky"),6,11,7,8);
  group(page,Loc.get(a,"cat_wind_vis","Wind & visibility"),3,9,10,2);
  ui.add(page,ui.text("Each switch controls a complete scene. Wind can also be hidden from mixed skies. Studio previews stay available.",14,DIM,false),14);
  d.setOnDismissListener(dialog->{summary=null;note=null;java.util.Arrays.fill(switches,null);});
  refresh();d.setContentView(scroll);d.show();if(screens)scroll.post(()->scroll.scrollTo(0,targets.getTop()-ui.dp(52)));
 }
 void reset(){
  new AlertDialog.Builder(a).setTitle("Reset settings?")
   .setMessage("Restore effects, appearance, battery and day & night defaults. Weather returns to Manual. Your location preferences, permissions and logs stay saved.")
   .setNegativeButton(Loc.get(a,"cancel","Cancel"),null).setPositiveButton(Loc.get(a,"reset_label","Reset"),(d,n)->{
    Update.seq++;
    SharedPreferences.Editor e=a.prefs.edit();
    for(String key:new String[]{KEY,"roofX","roofY","roofWidth","roofCurve","mode","power","tilt","lens","cloud","sun","customSky","sunStart","moonStart","owSaver","openOnly"})e.remove(key);
    for(int m:MotionDensity.MODES)e.remove(MotionDensity.key(m));
    e.putInt("source",0).apply();Update.schedule(a);a.send(-1);((Activity)a).recreate();
   }).show();
 }
}
