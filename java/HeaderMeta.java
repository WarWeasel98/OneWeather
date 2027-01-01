package dev.oneweather.trial;
import java.util.Locale;
import java.util.regex.*;
import java.text.Normalizer;

// Only read short, explicitly identified weather labels from the visible header.
final class HeaderMeta {
 static final Pattern PLACE=Pattern.compile("(?iu)^(?:city|location|current location|weather for)\\s*[:：,]\\s*(.+)$");
 static final Pattern WHEN=Pattern.compile("(?iu)^(observed|observation time|last updated|updated|refreshed)\\s*(?:at|on|[:：,])?\\s*(.+)$");
 static final Pattern CLOCK=Pattern.compile(".*\\d{1,2}[:.]\\d{2}.*");
 static final Pattern NAME=Pattern.compile("[\\p{L}\\p{M}][\\p{L}\\p{M} .’,·'\\-]{0,74}");
 String city="",observed="",updated="";
 boolean conflict;
 void label(String id,String raw){
  if(raw==null||raw.length()>100)return;
  String s=raw.trim().replaceAll("\\s+"," ");
  Matcher m=PLACE.matcher(s),t=WHEN.matcher(s);
  String key=id.toLowerCase(Locale.ROOT);
  if(CLOCK.matcher(s).matches()&&s.length()<=64){
   if(t.matches()){
    if(t.group(1).toLowerCase(Locale.ROOT).startsWith("obs"))observed=t.group(2);
    else updated=t.group(2);
   }else if(key.contains("observation_time"))observed=s;
   else if(key.contains("update_time")||key.contains("updated_at"))updated=s;
   return;
  }
  if(m.matches())s=m.group(1);
  else if(!key.matches(".*(?:^|_)(?:city|location|place)(?:_name|_text|_title)?$"))return;
  s=clean(s);if(s.isEmpty())return;
  if(city.isEmpty()||city.equalsIgnoreCase(s))city=s;
  else if(!norm(city.split(",")[0]).equals(norm(s.split(",")[0])))conflict=true;
  else if(s.length()>city.length())city=s;
 }
 static String clean(String s){
  if(s==null||!NAME.matcher(s).matches()||s.matches("(?i)current location|my location|location|current city|weather|add location|manage locations"))return "";
  return s.trim();
 }
 static String norm(String s){return Normalizer.normalize(s,Normalizer.Form.NFD).toLowerCase(Locale.ROOT).replaceAll("[^\\p{L}0-9]","");}
 // Compare city names only unless both sides identify the region.
 static int compare(String reported,String target){
  if(reported.isEmpty()||target.isEmpty()||target.startsWith("Approximate area")||target.startsWith("Current area"))return 0;
  String[] a=reported.split("[,·]"),b=target.split("[,·]");
  if(a.length==0||b.length==0)return 0;
  if(!norm(a[0]).equals(norm(b[0])))return -1;
  if(a.length>1&&b.length>1){
   String state=b[1].trim().replaceFirst(" [A-Z]{2}$","");
   String given=a[1].trim();
   if(!norm(state).equals(norm(given))){
    if(state.length()>2&&given.length()>2)return -1;
    if("Oklahoma".equalsIgnoreCase(state))return "OK".equalsIgnoreCase(given)?1:-1;
    return 0;
   }
  }
  return 1;
 }
}
