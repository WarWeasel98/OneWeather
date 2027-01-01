package dev.oneweather.trial;
import android.graphics.*;
import android.graphics.drawable.*;
import android.content.res.ColorStateList;
import android.view.*;
import android.widget.*;
import static android.view.View.*;
import static android.view.Gravity.*;

final class Dashboard {
 static final int BG=0xff09111f, CARD=0xff142237, WHITE=0xfff2f6ff, DIM=0xffaec0db, ICE=0xffa4e4ff, PEACH=0xffffc397;
 final Main a;
 final LinearLayout[] pages=new LinearLayout[3];
 final Button[] nav=new Button[3];
 final ScrollView scroll;
 final LinearLayout outer;
 final TextView manual,caption,help,studioHint;
 final Button go,provider;
 int page=-1;
 DashboardDensity density;
 DashboardScene landscape;
 TextView degree,condition,wind,stamp,next,station;
 LinearLayout hero;
 Button locationRow,powerRow,detail;
 String clock(long t){return t<=0?Loc.get(a,"pending","Pending"):android.text.format.DateFormat.getTimeFormat(a).format(new java.util.Date(t));}
 void summary(Solar sun){
  android.content.SharedPreferences p=a.prefs;
  int src=Sync.source(p),source=Feed.effective(p),mode=landscape.mode;
  boolean net=source==2,m=src==0;
  long when=p.getLong(net?"fetchedAt":"readAt",0);
  if(!m&&landscape.mode<0)when=0;
  String temp=p.getString(net?"netTemp":"readTemp","");
  String city=p.getString("city","");
  String sky=Loc.effect(a,mode);
  if(!m&&(mode==6||mode==11))sky=Loc.effect(a,sun.day?6:11);
  if(!m&&when==0)sky=Loc.get(a,"waiting_weather","Waiting for weather");
  String speed=Engine.displayWind(p.getString("wind",""));
  caption.setText(m?Loc.get(a,"manual_preview","Manual preview"):net?(city.isEmpty()?Loc.get(a,"choose_city","Choose a city"):city.replace(" · ","  ").replaceFirst(" US$","")):"Samsung Weather");
  degree.setText(temp);degree.setVisibility(!m&&when>0&&!temp.isEmpty()?VISIBLE:GONE);
  condition.setText(sky);condition.setVisibility(m?GONE:VISIBLE);
  wind.setVisibility(net&&when>0&&!speed.isEmpty()?VISIBLE:GONE);wind.setText(Loc.get(a,"wind_prefix","Wind")+"  ·  "+speed);
  stamp.setText(m?Loc.get(a,"choose_effect_studio","Choose an effect in Studio"):when>0?(net?Loc.get(a,"fetched","Fetched")+"  ":Loc.get(a,"scanned","Scanned")+"  ")+android.text.format.DateFormat.format("MMM d",when)+"  ·  "+clock(when):Loc.get(a,"no_update_yet","No update yet"));
  String id=p.getString("station","");
  String name=net?p.getString("provider","Network")+(id.isEmpty()?"":"  ·  "+id):"Samsung Weather";
  station.setText(name+(src==1&&net||src==2&&Update.primary(p)&&"Open-Meteo".equals(p.getString("provider",""))?"  ·  "+Loc.get(a,"backup","Backup"):""));
  station.setVisibility(m||when==0?GONE:VISIBLE);
  long due=p.getLong("nextWeather",0);
  next.setVisibility(!m&&Update.enabled(p)&&due>0?VISIBLE:GONE);
  next.setText(p.getBoolean("scheduleError",false)?Loc.get(a,"scheduling_failed","Scheduling failed"):due>System.currentTimeMillis()?Loc.fmt(a,"next_check_at","Next check at %1$s",clock(due)):Loc.get(a,"weather_check_due","Weather check due"));
  if(locationRow!=null)locationRow.setText(Loc.get(a,"row_location","Location")+"    ·    "+(Travel.auto(p)?Loc.get(a,"auto_label","Automatic"):Loc.get(a,"fixed_city","Fixed city")));
  if(powerRow!=null)powerRow.setText(Loc.get(a,"row_battery_refresh","Battery & refresh")+"    ·    "+(Update.enabled(p)?Plan.minutes(Update.awake(a),Update.mode(p))+" min":Loc.get(a,"off_label","Off")));
 }
 Button row(LinearLayout box,String label,int k){
  Button b=style(make(label),CARD,WHITE,15,14);pad(b,13,12);b.setGravity(START|CENTER_VERTICAL);
  Glyph g=new Glyph(k);g.setBounds(0,0,dp(22),dp(22));Glyph arrow=new Glyph(22);arrow.setBounds(0,0,dp(19),dp(19));
  b.setCompoundDrawablesRelative(g,null,arrow,null);b.setCompoundDrawablePadding(dp(12));b.setMinHeight(dp(55));
  if(box.getChildCount()>0){View l=new View(a);l.setBackgroundColor(0xff23354e);add(box,l,0);l.getLayoutParams().height=dp(1);}
  add(box,b,0);return b;
 }
 LinearLayout section(LinearLayout root,String label){
  add(root,text(label,15,ICE,true),22);LinearLayout group=card(root);pad(group,3,1);return group;
 }
 void open(LinearLayout panel,String label){
  android.app.Dialog d=new android.app.Dialog(a,android.R.style.Theme_Material_NoActionBar);
  ScrollView v=new ScrollView(a);v.setBackgroundColor(BG);
  v.setOnApplyWindowInsetsListener((view,w)->{Insets z=w.getInsets(WindowInsets.Type.systemBars()|WindowInsets.Type.displayCutout());view.setPadding(z.left,z.top,z.right,z.bottom);return w;});
  LinearLayout root=stack(false);pad(root,17,14);v.addView(root);
  Button b=style(make(Loc.get(a,"back_settings","‹   Settings")),BG,ICE,16,15);b.setGravity(START|CENTER_VERTICAL);b.setOnClickListener(x->d.dismiss());add(root,b,0);
  add(root,text(label,25,WHITE,true),8);add(root,panel,5);
  d.setContentView(v);d.show();refreshTimes();
 }
 void diagnostics(){
  LinearLayout root=stack(false);
  android.content.SharedPreferences p=a.prefs;
  LinearLayout box=card(root);
  add(box,text(FeedStatus.summary(p),15,ICE,true),0);
  add(box,text(FeedStatus.details(p),14,DIM,false),8);
  add(box,text("Last network reading",15,ICE,true),0);
  if(p.getLong("netAt",0)>0){
   add(box,text(p.getString("provider","")+"  "+p.getString("station","")+"  ·  "+p.getString("netTemp",""),19,WHITE,true),8);
   add(box,text("Observed   "+Logs.time(p.getLong("netAt",0))+"\nFetched       "+Logs.time(p.getLong("fetchedAt",0)),14,DIM,false),9);
  }
  add(box,text(p.getString("netStatus","No network reading yet"),14,WHITE,false),6);
  add(box,text("Next check   "+(Update.enabled(p)?Logs.time(p.getLong("nextWeather",0)):"Off"),14,ICE,true),10);
  String report=Logs.report(a);
  Button copy=style(make(Loc.get(a,"copy_report","Copy report")),ICE,BG,16,16);
  copy.setOnClickListener(v->a.getSystemService(android.content.ClipboardManager.class).setPrimaryClip(android.content.ClipData.newPlainText("OneWeather",report)));
  add(root,copy,12);
  Button all=make(Loc.get(a,"full_report","Full report"));all.setOnClickListener(v->Logs.open(a));add(root,all,8);
  title(root,Loc.get(a,"reading_history","Reading history"),20);add(root,text(Loc.get(a,"latest_first","Latest first"),13,DIM,false),3);
  LinearLayout hist=card(root);int count=0;
  for(String entry:Feed.history(p.getString("history","No readings yet")).split("\n")){
   if(count++==4)break;
   int i=entry.indexOf(" · ");
   if(i>0)add(hist,text(entry.substring(0,i),13,ICE,true),count==1?0:15);
   add(hist,text(i>0?entry.substring(i+3):entry,14,WHITE,false),4);
  }
  title(root,"Crashes & ANRs",20);add(card(root),text(report.substring(report.lastIndexOf("ONEWEATHER CRASHES & ANRs")+25).trim(),14,DIM,false),0);
  open(root,Loc.get(a,"row_logs","Logs & diagnostics"));
 }

 int dp(int v){return Math.round(v*a.getResources().getDisplayMetrics().density);}
 GradientDrawable shape(int fill,int r){
  GradientDrawable g=new GradientDrawable();g.setColor(fill);g.setCornerRadius(dp(r));return g;
 }
 LinearLayout stack(boolean row){
  LinearLayout b=new LinearLayout(a);b.setOrientation(row?0:1);if(row)b.setGravity(CENTER_VERTICAL);return b;
 }
 void add(LinearLayout p,View v,int gap){
  if(v.getParent()!=null)((ViewGroup)v.getParent()).removeView(v);
  LinearLayout.LayoutParams l=new LinearLayout.LayoutParams(-1,-2);l.topMargin=dp(gap);p.addView(v,l);
 }
 void share(LinearLayout p,View v,int gap){
  if(v.getParent()!=null)((ViewGroup)v.getParent()).removeView(v);
  LinearLayout.LayoutParams l=new LinearLayout.LayoutParams(0,-2,1);l.setMarginStart(dp(gap));p.addView(v,l);
 }
 void pad(View v,int x,int y){v.setPadding(dp(x),dp(y),dp(x),dp(y));}
 void type(TextView t,int size,int color,boolean bold){
  t.setTextSize(size);t.setTextColor(color);t.setTypeface(Typeface.create(bold?"sans-serif-medium":"sans-serif",0));
  t.setLetterSpacing(0);t.setLineSpacing(dp(2),1);t.setIncludeFontPadding(false);
 }
 TextView text(String s,int size,int color,boolean bold){
  TextView t=new TextView(a);type(t,size,color,bold);t.setText(s);return t;
 }
 TextView title(LinearLayout p,String s,int gap){
  TextView t=text(s,18,WHITE,true);add(p,t,gap);return t;
 }
 LinearLayout card(LinearLayout p){
  LinearLayout b=stack(false);b.setBackground(shape(CARD,21));pad(b,16,15);add(p,b,12);return b;
 }
 Button style(Button b,int color,int foreground,int size,int radius){
  b.setStateListAnimator(null);b.setAllCaps(false);b.setMinimumWidth(0);b.setMinWidth(0);
  b.setBackgroundTintList(null);
  b.setBackground(new RippleDrawable(ColorStateList.valueOf(0x408fdcff),shape(color,radius),null));
  type(b,size,foreground,true);b.setGravity(CENTER);pad(b,5,10);b.setMinHeight(dp(48));b.setMinimumHeight(dp(48));return b;
 }
 Button make(String s){Button b=new Button(a);b.setText(s);return style(b,CARD,ICE,14,16);}
 static void highlight(Button[] list,int chosen){
  for(int i=0;i<list.length;i++){
   Button b=list[i];boolean on=i==chosen;b.setSelected(on);
   b.setBackgroundTintList(ColorStateList.valueOf(on?ICE:list.length==3?0xff142237:0xff17273e));
   b.setTextColor(on?BG:list.length==3?DIM:WHITE);
   for(Drawable icon:b.getCompoundDrawables())if(icon!=null)icon.setTint(on?BG:ICE);
  }
 }
 static void install(Main a,LinearLayout old){new Dashboard(a,old);}
 static Dashboard get(Main a){return (Dashboard)a.stage.getTag();}
 static void resume(Main a){get(a).refreshLocation();get(a).refreshTimes();if(get(a).page==1 && a.visible)a.preview.begin();}
 static void update(Main a){
  Dashboard ui=get(a);if(ui==null)return;
  if(ui.density!=null)ui.density.sync();
  ui.refreshTimes();ui.refreshLocation();
  int src=a.prefs.getInt("source",0);
  boolean m=src==0;
  ui.manual.setVisibility(m?VISIBLE:GONE);
  a.heading.setVisibility(m?GONE:VISIBLE);a.current.setVisibility(m?GONE:VISIBLE);
  a.details.setVisibility(m?GONE:VISIBLE);a.check.setVisibility(m?GONE:VISIBLE);
  
  ui.manual.setText(Loc.effect(a,a.mode));
  ui.help.setText(m?"Automatic effects are off. Choose a scene in Studio to try it on Home.":src==1?"Updates automatically from Samsung Weather in the background.":"Adaptive weather updates for your saved city.");
  boolean net=Feed.effective(a.prefs)==2;
  boolean us=a.prefs.getString("city","").endsWith(" US");
  boolean nws=Update.primary(a.prefs);
  String selected=nws?"NWS":"Open-Meteo";
  String name=a.prefs.getString("city","");
  String active=a.prefs.getLong("netAt",0)>0?a.prefs.getString("provider","Open-Meteo"):selected;
  a.sources[2].setText(selected);
  ui.provider.setVisibility(src==2&&us?VISIBLE:GONE);
  ui.provider.setText(nws?"Use Open-Meteo only":"Use NWS with Open-Meteo backup");
  if(src==2)ui.help.setText(nws?"NWS observations for your saved city. Open-Meteo takes over if needed. Retry NWS with Refresh now.":"Open-Meteo uses adaptive updates for your saved city.");
  if(src==1){
   highlight(a.sources,1);a.city.setVisibility(GONE);
   a.check.setText(net?"Refresh backup & check Samsung":"Check Samsung Weather");
   boolean incomplete=a.prefs.getLong("scanAt",0)>0&&a.prefs.getLong("readAt",0)==0;
   long lastScan=a.prefs.getLong("readAt",0);
   String scanInfo=lastScan>0?"Last scan · "+ui.clock(lastScan)+" · Backup after · "+ui.clock(lastScan+1800000L)+"\n":"";
   ui.help.setText((incomplete?"Incomplete Samsung scan. ":"")+scanInfo+
     "Updates automatically from Samsung Weather in the background. "+
     (Feed.city(a.prefs)?(net?"Using saved city backup · ":"If no update for 30 min, backup uses ")+name+".":"Select a network city to enable backup."));
  }
  if(src==2&&Travel.auto(a.prefs))ui.help.setText(Travel.allowed(a)?"Following your approximate location. Change city to stop following.":"Location permission denied. Using the last area."); 
  if(!m)ui.help.setText(FeedStatus.summary(a.prefs)+"\n"+ui.help.getText()+"\nEffects may lag. Keep official emergency alerts enabled.");
  if(net){
   boolean cached=!active.equals(selected)&&(!nws||!a.prefs.getString("netStatus","").contains("Backup active"));
   a.heading.setText(active+(cached?" cached":src==1||!active.equals(selected)?" backup":"")+" · "+name);
  }
  if(net&&a.prefs.getLong("netAt",0)>0){
   if("NWS".equals(active)){
    a.current.setText(a.prefs.getString("rawLabel","")+" · "+a.prefs.getString("netTemp",""));
    a.details.setText(a.details.getText().toString().replace("Model time","Observed")+"\n"+a.prefs.getString("station","")+" · "+a.prefs.getString("distance","")+" · Wind "+Engine.displayWind(a.prefs.getString("wind","")));
   }
   long refreshed=a.prefs.getLong("fetchedAt",0);
   if(refreshed>0)a.details.append("\nLast refreshed (phone) · "+android.text.format.DateFormat.format("MMM d, HH:mm",refreshed));
   int code=a.prefs.getInt("code",-1);
   String label=code==0?(a.prefs.getInt("day",1)==1?"Sunny":"Clear night"):code==1?"Mainly clear":code==2?"Partly cloudy":code==3?"Overcast":null;
   if(code>=0&&a.prefs.getBoolean("held",false)){
    Conditions reported=Conditions.wmo(code,a.prefs.getInt("day",1)==1,0,0);
    if(reported.mode>=0&&reported.mode<Weather.NAMES.length)label=Weather.NAMES[reported.mode];
   }
   if(label!=null)a.current.setText(label+"  ·  "+a.prefs.getString("netTemp",""));
   if(code>=0)a.details.append("\nWind · "+Engine.displayWind(a.prefs.getString("wind","")));
  }
  if(net){
   String zone=Route.zone(a.prefs.getString("placeZone",""));
   if(!zone.isEmpty()){
    long at=a.prefs.getLong("netAt",0);
    if(at>0){
     String old=android.text.format.DateFormat.format("MMM d, HH:mm",at).toString();
     java.time.ZoneId z=java.time.ZoneId.of(zone);
     String local=java.time.Instant.ofEpochMilli(at).atZone(z).format(java.time.format.DateTimeFormatter.ofPattern("MMM d, HH:mm z",java.util.Locale.US));
     a.details.setText(a.details.getText().toString().replaceFirst(java.util.regex.Pattern.quote(old),java.util.regex.Matcher.quoteReplacement(local)));
    }
   }
  }
  if(!m&&FeedStatus.remaining(a.prefs)==0)a.current.setText(Loc.get(a,"waiting_weather","Waiting for weather"));
  ui.studioHint.setText(m?Loc.get(a,"studio_hint_manual","Storm and Tornado include brief lightning."):Loc.get(a,"studio_hint_auto","Preview only. Switch to Manual in Weather to test on Home. Storm and Tornado include brief lightning."));
  int mask=a.prefs.getInt(DashboardEffects.KEY,0);
  boolean ok=HomePulseRules.enabled(mask,a.mode);
  a.start.setEnabled(m&&ok);
  a.start.setAlpha(m&&ok?1f:.55f);
  if(m){
   boolean home=HomePulseRules.on(mask,18);
   a.start.setText(ok?(home?Loc.get(a,"try_on_home","Try on Home · 60 seconds"):Loc.get(a,"try_in_drawer","Try in app drawer · 60 seconds")):Loc.get(a,"preview_only","Preview only"));
   if(!ok)ui.studioHint.setText("Enable this effect and a screen in Settings › Weather effects to run a trial.");
  }
  if(!HomePulseRules.on(mask,20))ui.help.setText(ui.help.getText()+"\nWeather effects are paused in Settings.");
  ui.detail.setVisibility(m?GONE:VISIBLE);
  ui.go.setText((m?Loc.get(a,"open_studio","Open Studio"):Loc.get(a,"explore_effects","Explore effects"))+"   ›");
 }
 Button follow,locate;
 TextView place,access;
 void refreshLocation(){
  if(place==null)return;
  boolean on=Travel.auto(a.prefs);
  boolean paused=Sync.source(a.prefs)==0;
  String note=a.prefs.getString("locNote","");
  String name=a.prefs.getString("city","");
  place.setText((on?"Automatic":"Fixed city")+(name.isEmpty()?"":" · "+name));
  boolean busy=Travel.running==Travel.generation;
  follow.setEnabled(on||!busy);locate.setEnabled(!busy);
  follow.setText(on?Loc.get(a,"stop_following","Stop following"):busy?Loc.get(a,"locating","Locating…"):Loc.get(a,"use_my_location","Use my location"));
  locate.setVisibility(on&&!paused?VISIBLE:GONE);
  String msg="Uses approximate location for weather and daylight. Coordinates go to Android’s geocoder and the weather provider. Choosing a city stops location checks.";
  if(on){
   msg=paused?"Paused in Manual weather mode.":!Travel.allowed(a)?"Location permission denied. Using the last area.":note+"\n"+(Travel.background(a)?"Checks during scheduled weather updates.":"Open OneWeather to update your area. For background travel, choose Permissions › Location › Allow all the time.");
   long fix=a.prefs.getLong("fixAt",0);
   if(fix>0)msg+="\nLocation fix · "+android.text.format.DateFormat.format("MMM d, HH:mm",fix);
  }else if(!note.isEmpty())msg+="\n"+note;
  access.setText(msg);
 }
 void addLocation(LinearLayout settings){

  LinearLayout box=card(settings);
  place=text("",15,ICE,true);add(box,place,0);
  access=text("",13,DIM,false);add(box,access,6);
  follow=style(make(Loc.get(a,"use_my_location","Use my location")),ICE,BG,15,14);add(box,follow,12);
  follow.setOnClickListener(v->{
   if(Travel.auto(a.prefs)){Travel.stop(a);return;}
   new android.app.AlertDialog.Builder(a).setTitle("Follow your location?")
    .setMessage("OneWeather uses occasional approximate location checks. Android resolves the city. NWS or Open-Meteo receives rounded coordinates for weather. If you allow background location, checks can continue when the app is closed. You can stop here anytime. This enables network weather, or updates the backup if Samsung is selected.")
    .setNegativeButton(Loc.get(a,"cancel","Cancel"),null).setPositiveButton(Loc.get(a,"continue_label","Continue"),(dialog,which)->Travel.start(a)).show();
  });
  locate=style(make(Loc.get(a,"check_location_now","Check location now")),0xff253b54,ICE,14,14);
  locate.setOnClickListener(v->{if(!Travel.allowed(a))Travel.settings(a);else Travel.poll(a,null,true,()->Update.refresh(a,null));});
  add(box,locate,8);
  Button city=style(make(Loc.get(a,"choose_fixed_city","Choose fixed city")),0xff253b54,ICE,14,14);city.setOnClickListener(v->City.choose(a));add(box,city,8);
  Button perm=make(Loc.get(a,"app_permissions","App permissions"));perm.setOnClickListener(v->Travel.settings(a));add(box,perm,5);
  refreshLocation();
 }
 Switch custom;
 Button sunTime,moonTime;
 TextView scheduleLabel,origin;
 LinearLayout times;
 final Runnable minuteTick=new Runnable(){public void run(){
  if(a.visible&&(page==0||page==2&&scheduleLabel.isShown()))refreshTimes();
 }};
 void refreshTimes(){
  if(scheduleLabel==null)return;
  boolean manual=a.prefs.getInt("customSky",0)==1;
  String spec=Feed.schedule(a.prefs);
  Sky.configure(spec,false);
  long now=System.currentTimeMillis(); Solar s=Solar.at(spec,now);landscape.sync(s,now);summary(s);
  times.setVisibility(manual?VISIBLE:GONE);
  sunTime.setText(Loc.get(a,"sun_starts","Sun starts")+"\n"+Solar.clock(a.prefs.getInt("sunStart",360)));
  moonTime.setText(Loc.get(a,"moon_starts","Moon starts")+"\n"+Solar.clock(a.prefs.getInt("moonStart",1080)));
  String zone=Route.zone(a.prefs.getString("placeZone",""));
  scheduleLabel.setText((s.day?"Day":"Night")+(manual?" · Custom schedule":" · "+Route.label(s,zone)));
  origin.setText(manual?"24 hour phone time. Changes save automatically.":s.label.startsWith("Default")?"Choose a network city for automatic times. Using 06:00 to 18:00 until then.":"Automatic · "+a.prefs.getString("city","Saved city")+"\n"+(zone.isEmpty()?"Estimated times on your phone clock":"Local estimates · "+zone));
  outer.removeCallbacks(minuteTick);
  if(page==0||page==2)outer.postDelayed(minuteTick,60050-System.currentTimeMillis()%60000);
 }
 void changeTime(String key,int value){
  a.prefs.edit().putInt(key,value).apply();
  refreshTimes();Sync.apply(a);
 }
 void pick(boolean sun){
  String key=sun?"sunStart":"moonStart";
  int start=a.prefs.getInt(key,sun?360:1080);
  android.app.TimePickerDialog picker=new android.app.TimePickerDialog(a,(view,h,m)->{
   int value=h*60+m;
   if(value==a.prefs.getInt(sun?"moonStart":"sunStart",sun?1080:360)){
    Toast.makeText(a,"Choose different times for sun and moon.",Toast.LENGTH_LONG).show();return;
   }
   changeTime(key,value);
  },start/60,start%60,true);
  picker.setTitle(sun?Loc.get(a,"sun_starts","Sun starts"):Loc.get(a,"moon_starts","Moon starts"));picker.show();
 }
 void addSchedule(LinearLayout settings){

  LinearLayout box=card(settings);
  scheduleLabel=text("",15,ICE,true);add(box,scheduleLabel,0);
  origin=text("",13,DIM,false);add(box,origin,6);
  custom=new Switch(a);custom.setText(Loc.get(a,"custom_schedule","Custom schedule"));type(custom,15,WHITE,false);
  custom.setMinHeight(dp(52));custom.setChecked(a.prefs.getInt("customSky",0)==1);
  custom.setThumbTintList(a.sun.getThumbTintList());custom.setTrackTintList(a.sun.getTrackTintList());
  add(box,custom,6);
  times=stack(true);add(box,times,4);
  sunTime=style(make(""),0xff253b54,PEACH,15,14);
  moonTime=style(make(""),0xff253b54,ICE,15,14);
  share(times,sunTime,0);share(times,moonTime,8);
  sunTime.setOnClickListener(v->pick(true));moonTime.setOnClickListener(v->pick(false));
  custom.setOnCheckedChangeListener((b,on)->changeTime("customSky",on?1:0));
  refreshTimes();
 }
 void select(int n){
  if(page!=n && page==1)a.preview.end();
  for(int i=0;i<3;i++){
   boolean on=n==i;pages[i].setVisibility(on?VISIBLE:GONE);
   nav[i].setSelected(on);nav[i].setTextColor(on?ICE:DIM);
   nav[i].getCompoundDrawables()[1].setTint(on?ICE:DIM);
   nav[i].setBackgroundTintList(ColorStateList.valueOf(on?0xff203952:0xff101c2e));
  }
  if(page>=0&&page!=n){
   View dest=pages[n];dest.animate().cancel();dest.setAlpha(.45f);dest.setTranslationX(dp(n>page?14:-14));
   dest.animate().alpha(1f).translationX(0).setDuration(190).start();
  }
  page=n;refreshTimes();scroll.scrollTo(0,0);if(n==1)resume(a);
 }
 Dashboard(Main a,LinearLayout old){
  this.a=a;
  Button probe=null,stop=null,credit=null;
  for(int i=0;i<old.getChildCount();i++){
   View v=old.getChildAt(i);if(!(v instanceof Button))continue;
   Button b=(Button)v;String s=b.getText().toString();
   if(s.startsWith("Check Home"))probe=b;
   if(s.startsWith("Stop effects"))stop=b;
   if(s.startsWith("Weather data"))credit=b;
  }
  outer=stack(false);outer.setBackgroundColor(BG);
  a.getWindow().setBackgroundDrawable(new ColorDrawable(BG));
  outer.setOnApplyWindowInsetsListener((v,w)->{
   Insets z=w.getInsets(WindowInsets.Type.systemBars()|WindowInsets.Type.displayCutout());
   v.setPadding(z.left,z.top,z.right,z.bottom);return w;
  });
  scroll=new ScrollView(a);scroll.setVerticalScrollBarEnabled(false);
  LinearLayout content=stack(false);content.setPadding(dp(18),dp(16),dp(18),dp(24));scroll.addView(content);
  outer.addView(scroll,new LinearLayout.LayoutParams(-1,0,1));
  for(int i=0;i<3;i++){pages[i]=stack(false);add(content,pages[i],0);}
  LinearLayout home=pages[0],studio=pages[1],settings=pages[2];
  LinearLayout brand=stack(true);add(home,brand,2);
  ImageView mark=new ImageView(a);mark.setImageResource(a.getApplicationInfo().icon);
  brand.addView(mark,dp(39),dp(39));share(brand,text("  OneWeather",24,WHITE,true),0);
  hero=stack(false);add(home,hero,18);landscape=new DashboardScene(this,hero);hero.setBackground(landscape);
  scroll.setOnScrollChangeListener((v,x,y,u,w)->{if(page==0)hero.invalidate();});
  hero.setMinimumHeight(dp(252));pad(hero,18,18);
  caption=text("",15,WHITE,true);add(hero,caption,0);
  manual=text("",30,WHITE,true);add(hero,manual,25);
  degree=text("",50,WHITE,true);add(hero,degree,16);
  condition=text("",21,WHITE,true);add(hero,condition,3);
  wind=text("",14,WHITE,false);add(hero,wind,7);
  hero.addView(new View(a),new LinearLayout.LayoutParams(-1,dp(16),1));
  stamp=text("",13,WHITE,true);add(hero,stamp,0);
  for(TextView t:new TextView[]{caption,degree,manual,condition,wind,stamp})t.setShadowLayer(dp(4),0,1,BG);
  title(home,Loc.get(a,"weather_source","Weather source"),23);
  LinearLayout segments=stack(true);segments.setBackground(shape(CARD,18));pad(segments,4,4);add(home,segments,12);
  for(int i=0;i<3;i++)share(segments,style(a.sources[i],CARD,DIM,13,14),i==0?0:2);
  LinearLayout infoBox=card(home);
  station=text("",16,ICE,true);add(infoBox,station,0);
  provider=style(make(""),CARD,ICE,14,14);
  provider.setOnClickListener(v->{
   Update.seq++;
   a.prefs.edit().putBoolean("openOnly",!a.prefs.getBoolean("openOnly",false)).apply();
   Update.refresh(a,null);
  });add(infoBox,provider,5);
  a.check.setOnClickListener(v->{
   if(Sync.source(a.prefs)==1)a.checkWeather(a.diagnostics);
   if(Feed.effective(a.prefs)==2)Update.refresh(a,null);
  });
  help=text("",13,DIM,false);add(infoBox,help,6);
  next=text("",14,DIM,true);next.setGravity(CENTER);add(home,next,12);
  LinearLayout actions=stack(true);add(home,actions,10);
  share(actions,style(a.check,ICE,BG,14,16),0);share(actions,style(a.city,CARD,ICE,14,16),8);
  go=style(make(Loc.get(a,"open_studio","Open Studio")),CARD,ICE,15,17);go.setOnClickListener(v->select(1));add(home,go,12);
  LinearLayout more=card(home);more.setVisibility(GONE);
  type(a.heading,14,ICE,true);add(more,a.heading,0);
  type(a.current,16,WHITE,true);add(more,a.current,6);
  type(a.details,13,DIM,false);add(more,a.details,8);
  detail=make(Loc.get(a,"reading_details","Reading details")+"   ›");detail.setOnClickListener(v->{boolean show=more.getVisibility()!=VISIBLE;more.setVisibility(show?VISIBLE:GONE);detail.setText(show?Loc.get(a,"hide_details","Hide details"):Loc.get(a,"reading_details","Reading details")+"   ›");});add(home,detail,8);
  LinearLayout top=stack(true);add(studio,top,4);share(top,text(Loc.get(a,"nav_studio","Studio"),27,WHITE,true),0);top.addView(text(Loc.get(a,"effects_count_18","18 effects"),14,ICE,true));
  type(a.note,14,ICE,false);a.note.setGravity(CENTER_VERTICAL);add(studio,a.note,5);
  a.stage.setTag(this);a.stage.setBackground(new Peaks());a.stage.setClipToOutline(true);
  add(studio,a.stage,8);
  a.stage.getLayoutParams().height=dp(235);
  a.stage.addOnLayoutChangeListener((v,l,t,r,b,ol,ot,or,ob)->{
    int target=Math.round((r-l)*.71f);
    if(target>0&&v.getLayoutParams().height!=target){v.getLayoutParams().height=target;v.requestLayout();}
  });
  density=new DashboardDensity(this,studio);density.sync();
  a.start.setText(Loc.get(a,"try_on_home","Try on Home · 60 seconds"));add(studio,style(a.start,ICE,BG,15,16),14);
  stop.setText(Loc.get(a,"stop_effects","Stop effects and switch to Manual"));add(studio,style(stop,CARD,PEACH,14,16),8);
  studioHint=text("",13,DIM,false);add(studio,studioHint,10);
  title(studio,Loc.get(a,"choose_effect","Choose an effect"),20);
  int[] order={1,12,17,4,5,0,15,13,14,16,6,11,7,8,3,9,10,2};
  LinearLayout row=null;
  for(int n=0;n<18;n++){
   if(n%3==0){row=stack(true);add(studio,row,9);}
   Button b=style(a.weatherButtons[order[n]],CARD,WHITE,13,16);
   b.setText(Loc.effect(a,order[n]));
   icon(b,order[n],25);share(row,b,n%3==0?0:8);
   b.setOnClickListener(v->{a.mode=index(a.weatherButtons,v);a.show();scroll.smoothScrollTo(0,0);});
  }
  add(settings,text(Loc.get(a,"nav_settings","Settings"),27,WHITE,true),4);
  LinearLayout mainSettings=settings;
  LinearLayout group=section(mainSettings,Loc.get(a,"sec_effects","Effects"));
  DashboardEffects effects=new DashboardEffects(this,group);
  row(group,density.title(),0).setOnClickListener(v->density.open());
  LinearLayout appearance=stack(false),power=stack(false),location=stack(false),day=stack(false),device=stack(false),about=stack(false);
  row(group,Loc.get(a,"row_appearance","Appearance & motion"),20).setOnClickListener(v->open(appearance,Loc.get(a,"row_appearance","Appearance & motion")));
  row(group,Loc.get(a,"row_home_drawer","Home & app drawer"),19).setOnClickListener(v->effects.open(true));
  group=section(mainSettings,Loc.get(a,"sec_weather_power","Weather & power"));
  locationRow=row(group,Loc.get(a,"row_location","Location"),23);locationRow.setOnClickListener(v->open(location,Loc.get(a,"row_location","Location")));
  row(group,Loc.get(a,"row_day_night","Day & night"),6).setOnClickListener(v->open(day,Loc.get(a,"row_day_night","Day & night")));
  powerRow=row(group,Loc.get(a,"row_battery_refresh","Battery & refresh"),24);powerRow.setOnClickListener(v->open(power,Loc.get(a,"row_battery_refresh","Battery & refresh")));
  group=section(mainSettings,Loc.get(a,"sec_support","Support"));
  row(group,Loc.get(a,"row_check_home","Check One UI Home"),21).setOnClickListener(v->open(device,"One UI Home"));
  row(group,Loc.get(a,"row_logs","Logs & diagnostics"),25).setOnClickListener(v->diagnostics());
  row(group,Loc.get(a,"row_about","About OneWeather")+"   ·   1.1.13",26).setOnClickListener(v->open(about,Loc.get(a,"row_about","About OneWeather")));
  settings=appearance;
  LinearLayout toggles=card(settings);pad(toggles,16,4);
  a.lens.setText(Loc.get(a,"glass_lens","Simulated glass lens"));
  for(Switch s:new Switch[]{a.tilt,a.lens,a.sun,a.cloud}){
   type(s,15,WHITE,false);s.setMinHeight(dp(55));add(toggles,s,0);
   int[][] states={{android.R.attr.state_checked},{}};
   s.setThumbTintList(new ColorStateList(states,new int[]{ICE,DIM}));
   s.setTrackTintList(new ColorStateList(states,new int[]{0xff417994,0xff3a4b61}));
  }
  new DashboardAlignment(this,settings);
  settings=power;
  LinearLayout battery=card(settings);pad(battery,16,12);
  Switch saver=new Switch(a);saver.setText(Loc.get(a,"battery_saver","Battery saver"));type(saver,16,WHITE,true);
  saver.setMinHeight(dp(48));saver.setChecked(a.prefs.getInt("owSaver",0)==1);
  saver.setOnCheckedChangeListener((button,on)->{
   a.prefs.edit().putInt("owSaver",on?1:0).apply();
   Sync.apply(a);
  });
  add(battery,saver,0);
  add(battery,text("Slows Home effects to about 20 frames per second. Weather checks keep the same schedule.",13,DIM,false),3);
  add(battery,text(Loc.get(a,"weather_checks","Weather checks"),15,ICE,true),14);
  add(battery,text("Normal · 30 min\nPrecipitation or storms · 15 min\nScreen off or locked · 60 min\nUnlock · check if due",14,WHITE,false),6);
  add(battery,text("Android can delay background checks. Manual mode stops them.",13,DIM,false),8);
  addLocation(location);
  addSchedule(day);
  settings=device;LinearLayout info=card(settings);
  type(a.status,14,DIM,false);add(info,a.status,0);
  add(info,style(probe,0xff253b54,ICE,14,14),13);
  Button logs=make(Loc.get(a,"row_logs","Logs & diagnostics"));logs.setOnClickListener(v->diagnostics());add(settings,logs,10);
  type(a.diagnostics,13,DIM,false);add(settings,a.diagnostics,16);
  settings=mainSettings;
  Button reset=style(make(Loc.get(a,"reset_defaults","Reset settings to defaults")),CARD,PEACH,14,16);
  reset.setOnClickListener(v->effects.reset());add(settings,reset,16);
  LinearLayout art=card(about);art.setBackground(new Peaks());art.setGravity(CENTER_HORIZONTAL);
  ImageView logo=new ImageView(a);logo.setImageResource(a.getApplicationInfo().icon);art.addView(logo,dp(76),dp(76));
  for(String line:new String[]{"OneWeather","Version 1.1.13","Created by WarWeasel & Nyx"}){
   TextView t=text(line,line.equals("OneWeather")?25:15,WHITE,true);t.setGravity(CENTER);t.setShadowLayer(dp(4),0,1,BG);add(art,t,12);
  }
  title(about,Loc.get(a,"whats_new","What’s new"),20);LinearLayout changes=card(about);
  String[] versions={"1.1.13","1.1.12","1.1.11","1.1.10","1.1.9","1.1","1.0","17.11.6f.14","17.11.6f.13","17.11.6f.12","17.11.6f.11","17.11.6f.10","17.11.6f.9","17.11.6f.8","17.11.6f.7","17.11.6f.6","17.11.6f.5","17.11.6f.4","17.11.6f.3","17.11.6f","17.11.5"};
  String[] notes={"About 35% of passing raindrops now appear in front of icons and 65% behind them in Rain.","Regular rain deposits 15% more water on icons per direct hit. Swipe behavior and capacity stay the same.","Fuller, faster snowfall. Passing flakes can drift in front of icons or behind them.","Regular snow falls 15% faster with a 20% higher flake target. Blizzard is unchanged.","Particle density controls for 12 effects. Preview in Studio and reset each effect individually.","Added automatic phone-language support across 28 languages with English fallback and RTL layout support while keeping all backend weather logic in English","v1.0 release: road-tested Samsung Weather DB sync, 30-min backup to Open-Meteo/NWS, accurate wind & gusts, automatic travel city switching","Changed Samsung scan backup window back from 2 hours to 30 minutes (keeps wind fix and DB guard)","Fixed double-converted hourly wind speed (km/h stored in DB) and added wind source tag to logs","Piggybacked Samsung DB re-read on existing 15/30/60-min wake cycle and prioritized DB reads over screen scanner","Fixed 1-minute refresh loop after 30 min in Samsung mode and incomplete-scan same-timestamp guard","Allowed travel city switch with older timestamp and scoped publish time query to active city key","Fixed stale Samsung scan expiry check and same-timestamp city switching","Hardened travel safety: prefer GPS city, require verified match for gusts, clear stale wind on city change","Travel-safe wind matching by active city key and closest hourly forecast","Restored variable wind speed and gust visuals in Samsung mode using WeatherClock DB + NWS gust fallback","Instant snow puff and water shedding on fast OneFluid/swipe bursts","Improved snow and water shedding for OneFluid and Home Bounce animations","Background Samsung Weather database reader, 2-hour backup window and clearer status text","Smoother snow buildup on icons and improved Home return","Home, app drawer and individual effect controls"};
  for(int i=0;i<versions.length;i++){add(changes,text(versions[i],15,ICE,true),i==0?0:16);add(changes,text(notes[i],14,WHITE,false),5);}
  add(about,style(credit,CARD,ICE,14,14),14);
  LinearLayout bar=stack(true);bar.setBackgroundColor(0xff101c2e);pad(bar,12,7);add(outer,bar,0);
  for(int i=0;i<3;i++){
   int pos=i;Button b=nav[i]=style(make(new String[]{Loc.get(a,"nav_weather","Weather"),Loc.get(a,"nav_studio","Studio"),Loc.get(a,"nav_settings","Settings")}[i]),CARD,DIM,12,18);
   icon(b,18+i,22);pad(b,3,7);share(bar,b,4);b.setOnClickListener(v->select(pos));
  }
  a.setContentView(outer);outer.requestApplyInsets();select(0);
 }
 int index(Button[] list,View v){for(int i=0;i<list.length;i++)if(v==list[i])return i;return 0;}
 void icon(Button b,int kind,int size){
  Glyph g=new Glyph(kind);g.setBounds(0,0,dp(size),dp(size));b.setCompoundDrawables(null,g,null,null);b.setCompoundDrawablePadding(dp(6));
 }
 static abstract class Art extends Drawable{
  final Paint p=new Paint(3);
  public int getOpacity(){return PixelFormat.TRANSLUCENT;}
  public void setAlpha(int a){p.setAlpha(a);}
  public void setColorFilter(ColorFilter f){p.setColorFilter(f);}
  public void setTint(int color){p.setColor(color);invalidateSelf();}
 }
 static final class Glyph extends Art{
  final int k;
  Glyph(int k){this.k=k;p.setColor(ICE);p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(1.65f);p.setStrokeCap(Paint.Cap.ROUND);p.setStrokeJoin(Paint.Join.ROUND);}
  void line(Canvas c,float x,float y,float u,float v){c.drawLine(x,y,u,v,p);}
  void cloud(Canvas c){
   Path q=new Path();q.moveTo(6,15);q.cubicTo(.5f,15,1,7,6.5f,7);
   q.cubicTo(8,1,17,2,17.7f,8);q.cubicTo(23,7,24,15,18,15);q.close();c.drawPath(q,p);
  }
  public void draw(Canvas c){
   c.save();Rect r=getBounds();c.translate(r.left,r.top);c.scale(r.width()/24f,r.height()/24f);
   switch(k){
    case 22:line(c,9,6,15,12);line(c,15,12,9,18);break;
    case 23:c.drawCircle(12,10,3,p);c.drawArc(4,2,20,18,140,260,false,p);line(c,6,15,12,22);line(c,18,15,12,22);break;
    case 24:c.drawRoundRect(2,6,19,18,2,2,p);line(c,22,10,22,14);line(c,6,10,6,14);line(c,10,10,10,14);break;
    case 25:line(c,2,12,7,12);line(c,7,12,10,3);line(c,10,3,14,21);line(c,14,21,17,12);line(c,17,12,22,12);break;
    case 26:c.drawCircle(12,12,9,p);line(c,12,11,12,16);c.drawPoint(12,7,p);break;
    case 21:
     Path home=new Path();home.moveTo(3,10);home.lineTo(12,3);home.lineTo(21,10);home.lineTo(21,21);home.lineTo(14,21);home.lineTo(14,15);home.lineTo(10,15);home.lineTo(10,21);home.lineTo(3,21);home.close();c.drawPath(home,p);break;
    case 0:case 15:
     for(int n=0;n<6;n++){line(c,12,12,12,2);line(c,12,6,9.6f,4);line(c,12,6,14.4f,4);c.rotate(60,12,12);}
     if(k==15){line(c,2,19,5,19);line(c,19,5,22,5);}break;
    case 2:case 9:case 10:
     if(k==10)c.drawArc(7,3,17,13,180,180,false,p);
     for(int n=0;n<(k==10?3:4);n++){float y=(k==10?11:6)+n*4;line(c,n%2==0?3:6,y,n%2==0?18:21,y);}
     if(k==2){c.drawPoint(21,6,p);c.drawPoint(3,10,p);c.drawPoint(21,14,p);}break;
    case 3:
     line(c,3,8,12,8);c.drawArc(7,2,13,8,90,-230,false,p);
     line(c,2,12,19,12);c.drawArc(16,6,22,12,90,-210,false,p);
     line(c,5,16,15,16);c.drawArc(12,16,18,22,270,220,false,p);break;
    case 5:for(int i=0;i<5;i++)line(c,2+i*2,4+i*4,22-i*2.4f,4+i*4);break;
    case 6: c.drawCircle(12,12,4.8f,p);for(int i=0;i<8;i++){line(c,12,2,12,4);c.rotate(45,12,12);}break;
    case 11:Path m=new Path();m.moveTo(14,2);m.cubicTo(-3,4,2,27,17,20);m.lineTo(21,16);m.cubicTo(12,18,8,8,14,2);c.drawPath(m,p);line(c,19,3,19,9);line(c,16,6,22,6);break;
    case 19:for(int i=0;i<2;i++)for(int j=0;j<2;j++)c.drawRoundRect(3+i*10,3+j*10,10+i*10,10+j*10,2,2,p);break;
    case 20:for(int i=0;i<3;i++){int x=i==1?15:8,y=5+i*7;line(c,2,y,x-2,y);c.drawCircle(x,y,2,p);line(c,x+2,y,22,y);}break;
    case 7:case 18:case 8:
     if(k!=8){c.drawCircle(16,8,4,p);line(c,16,1,16,2);line(c,21,3,22,2);line(c,22,8,23,8);}
     else c.drawArc(8,4,21,14,180,190,false,p);
     c.translate(0,6);c.scale(.88f,1);cloud(c);break;
    default:
     cloud(c);
     if(k==4){line(c,13,13,9,18);line(c,9,18,14,18);line(c,14,18,10,23);}
     else for(int n=0;n<3;n++){
      int x=7+n*5;
      if(k==14||k==13&&n==1)c.drawCircle(x,19,1,p);
      else if(k==12)c.drawPoint(x,18+n%2*2,p);
      else if(k==16&&n==1){line(c,x-2,20,x+2,20);line(c,x,18,x,22);}
      else line(c,x,18,x-(k==17?3:1),n==1?22:20);
     }
   }
   c.restore();
  }
 }
 final class Peaks extends Art {
  final Path clip=new Path(),ridge=new Path();
  Shader sky,glow,shade;
  public void getOutline(Outline o){o.setRoundRect(getBounds(),dp(23));}
  protected void onBoundsChange(Rect r){
   clip.reset();clip.addRoundRect(new RectF(r),dp(23),dp(23),Path.Direction.CW);
   sky=new LinearGradient(0,0,0,200,new int[]{0xff172946,0xff34547c,0xffba8893,0xffffb880},new float[]{0,.44f,.72f,1},Shader.TileMode.CLAMP);
   glow=new RadialGradient(269,128,85,0xbbffb875,0x00ffbb78,Shader.TileMode.CLAMP);
   shade=new LinearGradient(0,0,298,0,new int[]{0xd609152b,0xaa101c33,0x00162644},null,Shader.TileMode.CLAMP);
  }
  void layer(Canvas c,int color,float... xy){
   ridge.rewind();ridge.moveTo(0,200);for(int i=0;i<xy.length;i+=2)ridge.lineTo(xy[i],xy[i+1]);ridge.lineTo(340,200);ridge.close();p.setColor(color);c.drawPath(ridge,p);
  }
  public void draw(Canvas c){
   Rect r=getBounds();c.save();c.clipPath(clip);c.translate(r.left,r.top);c.scale(r.width()/340f,r.height()/200f);
   p.setShader(sky);c.drawRect(0,0,340,200,p);p.setShader(glow);c.drawRect(0,0,340,200,p);
   p.setShader(null);p.setColor(0xffffdfaf);c.drawCircle(269,127,25,p);
   p.setColor(0x99ffebcf);for(int i=0;i<24;i++)c.drawCircle(151+(i*83)%182,8+(i*37)%77,i%4==0?1:.55f,p);
   layer(c,0xff6d6b89,0,169,86,125,124,144,180,117,208,136,242,126,272,149,316,115,340,133);
   layer(c,0xff374d70,0,137,40,159,80,141,116,161,173,131,194,143,208,139,249,166,295,147,323,108,340,125);
   layer(c,0xff223756,0,145,60,170,102,155,161,178,198,160,221,173,270,162,314,130,340,143);
   layer(c,0xff101e36,0,160,76,185,140,175,208,193,276,174,340,149);
   for(int i=0;i<42;i++){
    float x=216+i*3.1f,y=199-(x-216)*.36f,h=4+(i*17)%12;
    ridge.rewind();ridge.moveTo(x-3,y);ridge.lineTo(x,y-h);ridge.lineTo(x+3,y);c.drawPath(ridge,p);
   }
   p.setShader(shade);c.drawRect(0,0,340,200,p);p.setShader(null);c.restore();
  }
 }
}
