package dev.oneweather.trial;
import java.time.*;
import java.util.Locale;
import static java.lang.Math.*;

final class Solar {
 final long rise,set;
 final String label;
 final boolean day;
 Solar(long r,long s,boolean d,String l){rise=r;set=s;day=d;label=l;}
 static String clock(int m){return String.format(Locale.US,"%02d:%02d",m/60,m%60);}
 static String local(long t){
  ZonedDateTime z=Instant.ofEpochMilli(t).atZone(ZoneId.systemDefault());
  return clock(z.getHour()*60+z.getMinute());
 }
 static boolean within(int m,int a,int b){return a<b?m>=a&&m<b:m>=a||m<b;}
 static Solar at(String spec,long now){
  try{
   if(spec.startsWith("@")){
    String[] p=spec.substring(1).split(",");
    int a=Integer.parseInt(p[0]),b=Integer.parseInt(p[1]);
    if(a>=0&&a<1440&&b>=0&&b<1440&&a!=b)return fixed(a,b,now,"Custom");
   }else{
    String[] p=spec.split("&longitude=");
    double lat=Double.parseDouble(p[0]),lon=Double.parseDouble(p[1]);
    if(abs(lat)<=90&&abs(lon)<=180)return city(lat,lon,now);
   }
  }catch(RuntimeException ignored){}
  return fixed(360,1080,now,"Default");
 }
 static Solar fixed(int a,int b,long now,String label){
  ZonedDateTime z=Instant.ofEpochMilli(now).atZone(ZoneId.systemDefault());
  return new Solar(-1,-1,within(z.getHour()*60+z.getMinute(),a,b),label+" · "+clock(a)+" / "+clock(b));
 }
 // NOAA fractional-year approximation. Use the city's solar date, independent of phone time zone.
 static Solar city(double lat,double lon,long now){
  long date=Math.floorDiv(now+Math.round(lon*240000),86400000L);
  LocalDate d=LocalDate.ofEpochDay(date);
  double g=2*PI*(d.getDayOfYear()-1)/d.lengthOfYear();
  double eq=229.18*(.000075+.001868*cos(g)-.032077*sin(g)-.014615*cos(2*g)-.040849*sin(2*g));
  double dec=.006918-.399912*cos(g)+.070257*sin(g)-.006758*cos(2*g)+.000907*sin(2*g)-.002697*cos(3*g)+.00148*sin(3*g);
  double l=toRadians(lat);
  double cosH=(cos(toRadians(90.833))-sin(l)*sin(dec))/(cos(l)*cos(dec));
  if(abs(cosH)>=1)return new Solar(-1,-1,cosH<0,cosH<0?"Polar day":"Polar night");
  double noon=720-4*lon-eq, half=4*toDegrees(acos(cosH));
  long r=date*86400000L+round(noon-half)*60000L,s=date*86400000L+round(noon+half)*60000L;
  return new Solar(r,s,now>=r&&now<s,"Sunrise "+local(r)+"   ·   Sunset "+local(s));
 }
}
