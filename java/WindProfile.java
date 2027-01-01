package dev.oneweather.trial;
import java.util.regex.Pattern;

// Low two bits are sustained strength. A separate bit enables short gusts.
final class WindProfile {
 static final int GUST=4;
 private static final Pattern EXPLICIT=Pattern.compile("(?i)\\b(windy|winds?|breezy)\\b");
 static boolean eligible(int m){return m==6||m==7||m==8||m==11;}
 static int select(int m,String label,double kph,double peak){
  if(!eligible(m)&&m!=3)return 0;
  double speed=kph>=0&&kph<600?kph/1.609344:0;
  int level=speed>=30?3:speed>=20?2:speed>=15?1:0;
  if(level==0&&(m==3||label!=null&&EXPLICIT.matcher(label).find()))level=1;
  return level|((peak>=30*1.609344&&peak<600)?GUST:0);
 }
 static String describe(int profile){
  String s=new String[]{"","Light wind","Medium wind","Heavy wind"}[profile&3];
  return (profile&GUST)==0?s:s.isEmpty()?"Gusts":s+" + gusts";
 }
}
