package dev.oneweather.trial;

// No Android dependencies. Observation timestamps and successful fetch times differ.
final class Plan {
 static final long MIN=60000L;
 static int minutes(boolean awake,int mode){
  if(!awake)return 60;
  switch(mode){
   case 0:case 1:case 4:case 5:case 12:case 13:case 14:case 15:case 16:case 17:return 15;
   default:return 30;
  }
 }
 static long due(long now,long fetched,long observed,long attempted,int minutes,boolean awake){
  long target=now;
  if(observed>0&&fetched>0&&fetched<=now){
   target=fetched+minutes*MIN;
   if(awake)target=Math.min(target,observed+90*MIN);
  }
  // Avoid tight wake loops after failures, expired observations or an older response.
  if(attempted>fetched&&attempted<=now)target=Math.max(target,attempted+minutes*MIN);
  return Math.max(target,now);
 }
 static boolean duplicate(long now,long previous,String key,String last){
  return previous>0&&previous<=now&&now-previous<MIN&&key.equals(last);
 }
 static String attempts(String prior,String stamp,String detail){
  String[] rows=prior.split("\n\n");
  int end=rows.length;
  if(end>0&&rows[end-1].endsWith("\n"+detail))end--;
  StringBuilder out=new StringBuilder();
  for(int i=Math.max(0,end-4);i<end;i++)if(!rows[i].isEmpty())out.append(rows[i]).append("\n\n");
  return out.append(stamp).append("\n").append(detail).toString();
 }
}
