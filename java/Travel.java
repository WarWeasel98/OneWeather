package dev.oneweather.trial;
import android.Manifest;
import android.content.*;
import android.location.*;
import android.os.*;
import android.widget.Toast;
import java.util.*;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicReference;

final class Travel {
 static final int REQUEST=17112;
 static boolean visible;
 static volatile int generation;
 static int running=-1;
 static final Handler ui=new Handler(Looper.getMainLooper());
 static boolean granted(Context c,String permission){
  return c.checkSelfPermission(permission)==android.content.pm.PackageManager.PERMISSION_GRANTED;
 }
 static boolean allowed(Context c){return granted(c,Manifest.permission.ACCESS_COARSE_LOCATION);}
 static boolean background(Context c){return granted(c,Manifest.permission.ACCESS_BACKGROUND_LOCATION);}
 static boolean auto(SharedPreferences p){return p.getBoolean("follow",false);}
 static void resume(Main a){
  visible=true;
  if(auto(a.prefs)&&Sync.source(a.prefs)!=0)poll(a,null,false,null);
 }
 static void pause(Main a){visible=false;}
 static void manual(Main a){
  generation++;
  a.prefs.edit().putBoolean("follow",false).remove("locNote").remove("fixAt").remove("priorCity").remove("priorCoords").remove("locCheck").remove("locTrace").remove("locTraceAt").remove("locState").remove("locStateAt").apply();
 }
 static void stop(Main a){
  SharedPreferences p=a.prefs;
  String saved=p.getString("priorCoords",""),city=p.getString("priorCity","");
  generation++; Update.seq++;
  SharedPreferences.Editor e=p.edit();
  Update.clearCity(e);
  e.putString("coords",saved).putString("city",city).putBoolean("follow",false)
   .remove("priorCoords").remove("priorCity").remove("locCheck").remove("locTrace").remove("locTraceAt").remove("locState").remove("locStateAt").remove("locNote").remove("fixAt").apply();
  int source=Sync.source(p);
  a.select(source==2&&saved.isEmpty()?0:source);
 }
 static void start(Main a){
  if(!allowed(a)){((android.app.Activity)a).requestPermissions(new String[]{Manifest.permission.ACCESS_COARSE_LOCATION},REQUEST);return;}
  poll(a,a,true,null);
 }
 static void permission(Main a,int id){
  if(id!=REQUEST)return;
  if(allowed(a))start(a);
  else Toast.makeText(a,"Location denied. Your city stays unchanged. You can enable access in App permissions.",Toast.LENGTH_LONG).show();
 }
 static void settings(Main a){
  try{a.startActivity(new Intent(android.provider.Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
    android.net.Uri.fromParts("package",((Context)a).getPackageName(),null)));}
  catch(RuntimeException ex){Toast.makeText(a,"Open OneWeather permissions in Android Settings.",Toast.LENGTH_LONG).show();}
 }
 static String describe(Context c,double lat,double lon){
  try{
   if(!Geocoder.isPresent())return "";
   CountDownLatch done=new CountDownLatch(1);
   AtomicReference<Address> found=new AtomicReference<>();
   new Geocoder(c,Locale.US).getFromLocation(lat,lon,1,new Geocoder.GeocodeListener(){
    public void onGeocode(List<Address> addresses){if(!addresses.isEmpty())found.set(addresses.get(0));done.countDown();}
    public void onError(String message){done.countDown();}
   });
   if(!done.await(4,TimeUnit.SECONDS))return "";
   Address a=found.get();if(a==null||a.getCountryCode()==null)return "";
   String place=a.getLocality();
   if(place==null)place=a.getSubAdminArea();
   if(place==null)place="Current area";
   return place+(a.getAdminArea()==null?"":" · "+a.getAdminArea())+" "+a.getCountryCode().toUpperCase(Locale.US);
  }catch(Exception ignored){return "";}
 }
 static boolean usable(Location l){
  return l!=null&&Math.abs(l.getLatitude())<=90&&Math.abs(l.getLongitude())<=180
    &&Route.usable(l.getElapsedRealtimeAgeMillis(),l.getAccuracy());
 }
 static String describeFix(Location l){
  if(l==null)return "no fix";
  long age=l.getElapsedRealtimeAgeMillis();
  return (usable(l)?"accepted":"rejected")+" · "+age/1000+" s old · ±"+Math.round(l.getAccuracy())+" m";
 }
 static Location fix(Context c,StringBuilder log,boolean user,int ticket)throws Exception{
  LocationManager lm=c.getSystemService(LocationManager.class);
  if(lm==null){log.append("Location service missing");return null;}
  if(!lm.isLocationEnabled()){log.append("Phone location is off");return null;}
  String network=LocationManager.NETWORK_PROVIDER,fused=LocationManager.FUSED_PROVIDER;
  List<String> active=new ArrayList<>();
  Location best=null;
  for(String provider:new String[]{fused,network,LocationManager.PASSIVE_PROVIDER}){
   if(ticket!=generation)return null;
   try{
    if(!lm.hasProvider(provider)||!lm.isProviderEnabled(provider)){
     log.append(provider+" · disabled or missing\n");continue;
    }
    if(!provider.equals(LocationManager.PASSIVE_PROVIDER))active.add(provider);
    Location last=lm.getLastKnownLocation(provider);
    log.append(provider+" cache · "+describeFix(last)+"\n");
    if(usable(last)&&(best==null||last.getElapsedRealtimeAgeMillis()<best.getElapsedRealtimeAgeMillis()))best=last;
   }catch(RuntimeException e){log.append(provider+" cache · "+e.getClass().getSimpleName()+"\n");}
  }
  if(best!=null&&(!user||best.getElapsedRealtimeAgeMillis()<60000))return best;
  for(String provider:active){
   if(ticket!=generation||!allowed(c))return null;
   CancellationSignal cancel=new CancellationSignal();
   CountDownLatch done=new CountDownLatch(1);
   AtomicReference<Location> value=new AtomicReference<>();
   try{
    int wait=user?8000:4000;
    LocationRequest request=new LocationRequest.Builder(1000)
     .setQuality(user?LocationRequest.QUALITY_BALANCED_POWER_ACCURACY:LocationRequest.QUALITY_LOW_POWER)
     .setDurationMillis(wait).build();
    lm.getCurrentLocation(provider,request,cancel,Runnable::run,l->{value.set(l);done.countDown();});
    boolean returned=done.await(wait,TimeUnit.MILLISECONDS);
    Location l=value.get();
    log.append(provider+" live · "+(returned?describeFix(l):"timeout")+"\n");
    if(usable(l))return l;
   }catch(RuntimeException e){log.append(provider+" live · "+e.getClass().getSimpleName()+"\n");}
   finally{cancel.cancel();}
  }
  if(usable(best)){log.append("Using recent cached fix");return best;}
  return null;
 }
 static String diagnostics(SharedPreferences p){
  long check=p.getLong("locCheck",0),at=p.getLong("locStateAt",check);
  String trace=p.getString("locTrace","").trim();
  String state=p.getString("locState","");
  if(state.equals("pending"))state=running==generation?"Checking approximate location…":"Interrupted before a result was saved";
  if(state.isEmpty()&&trace.isEmpty())
   state=check>0?"Earlier check has no saved details":auto(p)?"Waiting for first location check":"Automatic location off";
  StringBuilder b=new StringBuilder();
  if(!state.isEmpty()){
   if(at>0)b.append(Logs.time(at)).append('\n');
   b.append(state);
  }
  if(!trace.isEmpty()&&check>0){
   if(b.length()>0)b.append("\nLast completed check · ");
   b.append(Logs.time(p.getLong("locTraceAt",check))).append('\n').append(trace);
  }
  return b.toString();
 }
 static void poll(Context c,Main start,boolean force,Runnable after){
  Context app=c.getApplicationContext();SharedPreferences p=Update.prefs(app);
  long now=System.currentTimeMillis(),age=now-p.getLong("locCheck",0);
  if(start==null&&(!auto(p)||Sync.source(p)==0)){
   if(after!=null)after.run();return;
  }
  if(!allowed(app)||(!visible&&start==null&&!background(app))){
   boolean denied=!allowed(app);
   p.edit().putString("locNote",denied?"Permission denied · using last area":"Last area · open OneWeather to update")
    .putLong("locStateAt",now).putString("locState",denied?"Skipped · permission denied":"Skipped · no background location access").apply();
   if(after!=null)after.run();return;
  }
  if(running==generation||(!force&&age>=0&&age<300000L)){
   if(after!=null)after.run();return;
  }
  int ticket=++generation;running=ticket;
  String old=p.getString("coords",""),previous=p.getString("city","");
  int source=Sync.source(p);
  p.edit().putLong("locTraceAt",p.getLong("locTraceAt",p.getLong("locCheck",0)))
   .putLong("locStateAt",now).putString("locState","pending").putLong("locCheck",now).putString("locNote","Checking approximate location…").apply();
  new Thread(()->{
   Location loc=null;
   StringBuilder log=new StringBuilder();
   try{loc=fix(app,log,force,ticket);}catch(Exception e){log.append(e.getClass().getSimpleName());}
   if(ticket!=generation)loc=null;
   if(loc!=null&&!(Math.abs(loc.getLatitude())<=90&&Math.abs(loc.getLongitude())<=180))loc=null;
   String next=loc==null?"":Route.coords(loc.getLatitude(),loc.getLongitude());
   long fixed=loc==null?0:loc.getTime();
   boolean move=!next.isEmpty()&&(start!=null||Route.moved(old,next)||previous.equals("Approximate area"));
   String place=move&&allowed(app)?describe(app,Math.rint(loc.getLatitude()*100)/100,Math.rint(loc.getLongitude()*100)/100):"";
   ui.post(()->{
    if(running==ticket)running=-1;
    if(ticket!=generation||source!=Sync.source(p)||!old.equals(p.getString("coords",""))||
        (start!=null&&(start.isDestroyed()||start.isFinishing()))){
     if(ticket==generation)p.edit().putString("locState","Cancelled · source, city or screen changed")
       .putString("locNote","Location check cancelled").apply();
     if(after!=null)after.run();return;
    }
    SharedPreferences.Editor e=p.edit();
    String details=log.toString().trim();
    if(details.isEmpty())details=allowed(app)?"No usable location returned":"Permission unavailable during check";
    e.remove("locState").remove("locStateAt").putLong("locTraceAt",now).putString("locTrace",details);
    boolean changed=false;
    if(next.isEmpty()||!allowed(app)){
     String note=!allowed(app)?"Location permission unavailable":log.toString().startsWith("Phone location is off")?
      "Turn on Location in phone settings, then retry.":"No usable location yet. Retry or see Logs & crashes › Location check.";
     e.putString("locNote",note).apply();
     if(start!=null)Toast.makeText(start,note,Toast.LENGTH_LONG).show();
    }else{
     e.putLong("fixAt",fixed).putString("locNote","Approximate location");
     if(move){
      if(place.isEmpty())e.putString("locNote","Location received · city name unavailable");
      if(start!=null&&!auto(p))e.putString("priorCity",previous).putString("priorCoords",old);
      String name=place.isEmpty()?"Approximate area":place;
      changed=!old.equals(next)||!previous.equals(name);
      if(changed){Update.seq++;Update.clearCity(e);}
      e.putString("coords",next).putString("city",name).putBoolean("follow",true);
     }
     e.apply();
     if(start!=null){start.select(source==1?1:2);return;}
     if(changed){Sync.apply(app);if(after==null)Update.refresh(app,null);}
    }
    if(after!=null)after.run();
   });
  },"OneWeatherLocation").start();
 }
}
