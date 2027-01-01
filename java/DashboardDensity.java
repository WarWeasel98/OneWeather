package dev.oneweather.trial;
import android.content.*;
import android.widget.*;
import android.view.View;
import static dev.oneweather.trial.Dashboard.*;
import static dev.oneweather.trial.MotionDensity.*;
final class DashboardDensity {
 final Dashboard ui;
 final Main a;
 final LinearLayout live;
 final SeekBar[] bars=new SeekBar[18];
 int current=-1;
 static int read(SharedPreferences p,int m){return bound(p.getInt(key(m),100),STUDIO);}
 static void send(Intent i,SharedPreferences p){
  int[] values=new int[18];
  for(int m:MODES)values[m]=Math.min(MotionDensity.HOME,read(p,m));
  i.putExtra(EXTRA,values);
 }
 String text(String key,String fallback){return Loc.get(a,"density_"+key,fallback);}
 String title(){return text("title","Particle density");}
 DashboardDensity(Dashboard d,LinearLayout studio){
  ui=d;a=d.a;
  for(int m:MODES)preview(m,read(a.prefs,m));
  live=d.stack(false);d.add(studio,live,4);
 }
 void sync(){
  int m=a.mode;
  if(current!=m){
   live.removeAllViews();current=m;
   live.setVisibility(supports(m)?View.VISIBLE:View.GONE);
   if(supports(m))slider(live,m,true);
  }
  if(supports(m))bars[m].setProgress(read(a.prefs,m)-25);
 }
 void apply(){
  if(Sync.source(a.prefs)!=0)Sync.apply(a);
 }
 void open(){
  LinearLayout panel=ui.stack(false);
  String limits=Loc.get(a,"default_label","Default")+" · 100%\n"+
   Loc.get(a,"row_home_drawer","Home & app drawer")+" · 25–150%\n"+
   Loc.get(a,"battery_saver","Battery saver")+" · 25–100%\n"+
   Loc.get(a,"nav_studio","Studio")+" · 25–200%";
  ui.add(panel,ui.text(limits,14,DIM,false),4);
  Button reset=ui.style(ui.make(Loc.get(a,"reset_defaults","Reset settings to defaults")),CARD,ICE,14,14);
  ui.add(panel,reset,12);
  SeekBar[] all=new SeekBar[18];
  for(int m:MODES){
   LinearLayout box=ui.card(panel);ui.pad(box,15,9);
   all[m]=slider(box,m,false);
  }
  reset.setOnClickListener(v->{
   SharedPreferences.Editor e=a.prefs.edit();
   for(int m:MODES){e.remove(key(m));preview(m,100);all[m].setProgress(75);}
   e.apply();sync();apply();
  });
  ui.open(panel,title());
 }
 SeekBar slider(LinearLayout box,int m,boolean studio){
  LinearLayout row=ui.stack(true);ui.add(box,row,0);
  TextView label=ui.text("",15,WHITE,true);ui.share(row,label,0);
  Button reset=ui.style(ui.make(Loc.get(a,"reset_label","Reset")),BG,ICE,13,12);
  row.addView(reset,new LinearLayout.LayoutParams(-2,ui.dp(48)));
  SeekBar bar=new SeekBar(a);
  if(studio)bars[m]=bar;
  bar.setMax(STUDIO-25);bar.setMinHeight(ui.dp(48));
  String name=studio?title():Loc.effect(a,m);
  bar.setContentDescription(name);ui.add(box,bar,0);
  TextView warn=ui.text("",14,PEACH,true);ui.add(box,warn,0);
  warn.setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_POLITE);
  SeekBar.OnSeekBarChangeListener listen=new SeekBar.OnSeekBarChangeListener(){
   boolean tracking;
   void save(){
    int p=bar.getProgress()+25;
    preview(m,p);
    if(read(a.prefs,m)==p)return;
    a.prefs.edit().putInt(key(m),p).apply();
    if(!studio)sync();
    apply();
   }
   public void onStartTrackingTouch(SeekBar s){tracking=true;}
   public void onStopTrackingTouch(SeekBar s){tracking=false;save();}
   public void onProgressChanged(SeekBar s,int value,boolean user){
    int p=value+25;
    label.setText(name+"   ·   "+p+"%");label.setTextColor(p>100?PEACH:WHITE);
    bar.setStateDescription(p+"%");
    warn.setVisibility(p>100?View.VISIBLE:View.GONE);
    if(p>100){
     String cap=Loc.get(a,"home_screen","Home")+" ≤ "+(a.prefs.getInt("owSaver",0)==1?100:150)+"%";
     String info=p>HOME?text("experimental","Experimental")+" · "+Loc.get(a,"nav_studio","Studio")+" "+p+"% · ":"";
     warn.setText(info+cap+"\n⚠ "+text("warning","Higher heat, battery drain, lag or Home crashes are possible."));
    }
    if(user){if(studio)preview(m,p);if(!tracking)save();}
   }
  };
  bar.setProgress(read(a.prefs,m)-25);
  bar.setOnSeekBarChangeListener(listen);
  listen.onProgressChanged(bar,bar.getProgress(),false);
  reset.setOnClickListener(v->{bar.setProgress(75);listen.onProgressChanged(bar,75,true);});
  return bar;
 }
}
