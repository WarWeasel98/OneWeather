package dev.oneweather.trial;
import java.time.*;
import java.time.format.DateTimeFormatter;
import java.util.Locale;
final class Route {
 static String coords(double lat,double lon){
  if(!(Math.abs(lat)<=90&&Math.abs(lon)<=180))throw new IllegalArgumentException();
  return String.format(Locale.US,"%.2f&longitude=%.2f",lat,lon);
 }
 static boolean usable(long ageMs,float accuracy){
  return ageMs>=0&&ageMs<=600000L&&accuracy>0&&accuracy<=10000;
 }
 static boolean moved(String old,String next){
  try{
   String[] a=old.split("&longitude="),b=next.split("&longitude=");
   double lat=Double.parseDouble(a[0]),dy=Double.parseDouble(b[0])-lat;
   double dx=Math.IEEEremainder(Double.parseDouble(b[1])-Double.parseDouble(a[1]),360);
   return Math.hypot(dy,dx*Math.cos(Math.toRadians(lat)))*111.2>=5;
  }catch(RuntimeException bad){return true;}
 }
 static String zone(String id){
  try{return ZoneId.of(id).getId();}catch(RuntimeException bad){return "";}
 }
 static String clock(long at,String zone){
  return Instant.ofEpochMilli(at).atZone(ZoneId.of(zone)).format(DateTimeFormatter.ofPattern("HH:mm",Locale.US));
 }
 static String label(Solar s,String zone){
  if(s.rise<0||zone.isEmpty())return s.label;
  return "Sunrise "+clock(s.rise,zone)+"   ·   Sunset "+clock(s.set,zone);
 }
}
