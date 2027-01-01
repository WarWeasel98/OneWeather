package dev.oneweather.trial;

// The reporting interval is not a guarantee that a reading is still current.
final class FeedAge {
 static boolean precip(int m){
  return m==0||m==1||m==4||m==5||(m>=12&&m<=17);
 }
 static long left(long now,long at,int mode){
  if(at<=0||at>now+900000L||mode<0)return 0;
  long limit=precip(mode)?2700000L:5400000L;
  return Math.max(0,limit-Math.max(0,now-at));
 }
}
