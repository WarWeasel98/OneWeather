package dev.oneweather.trial;

import android.graphics.*;
import android.widget.*;
import android.view.View;
import static dev.oneweather.trial.Dashboard.*;
import static dev.oneweather.trial.HomePulseRules.*;

final class DashboardAlignment {
 final String[] keys={"roofX","roofY","roofWidth","roofCurve"};
 final String[] keys2={"align_horizontal","align_vertical","align_width","align_curve"};
 final String[] titles={"Horizontal","Vertical","Buildup width","Corner curve"};
 final int[] values=new int[4];
 final SeekBar[] bars=new SeekBar[4];
 final Dashboard ui;
 final View sample;
 DashboardAlignment(Dashboard d,LinearLayout page){
  ui=d;
  d.title(page,Loc.get(d.a,"icon_alignment","Icon alignment"),21);
  LinearLayout box=d.card(page);d.pad(box,16,14);
  d.add(box,d.text("Fine tune rain, snow, ice and dust on all icons. Offsets use a percentage of each icon’s width.",14,DIM,false),0);
  sample=new View(d.a){
   final Path rim=new Path();
   final Paint p=new Paint(Paint.ANTI_ALIAS_FLAG);
   protected void onDraw(Canvas c){
    float w=Math.min(getWidth()*.24f,getHeight()*.51f),y=getHeight()*.35f;
    for(int i=0;i<3;i++){
     float x=getWidth()*(.18f+.32f*i)-w/2;
     p.setColor(0xff345270);c.drawRoundRect(x,y,x+w,y+w,w*.26f,w*.26f,p);
     p.setColor(0xffa0c1da);c.drawCircle(x+w/2,y+w*.53f,w*.16f,p);
     float l=left(x,w,values[0],values[2]),t=top(y,w,values[1]),r=l+span(w,values[2]);
     p.setColor(i==0?ICE:i==1?WHITE:0xffe2bd8e);
     float h=w*(i==1?.15f:.08f);
     float dip=bend((r-l)*(i==1?.08f:.14f),values[3]);
     float q=(r-l)*.22f;
     rim.reset();rim.moveTo(l,t+dip);
     rim.quadTo(l+q*.32f,t,l+q,t);rim.lineTo(r-q,t);rim.quadTo(r-q*.32f,t,r,t+dip);
     p.setStyle(Paint.Style.STROKE);p.setStrokeCap(Paint.Cap.ROUND);p.setStrokeWidth(h);
     c.drawPath(rim,p);p.setStyle(Paint.Style.FILL);
     if(i==0)c.drawCircle(r-q,t+h*.52f,h*.58f,p);
     if(i==1)c.drawOval(l+(r-l)*.17f,t-h,r-(r-l)*.28f,t,p);
    }
   }
  };
  box.addView(sample,new LinearLayout.LayoutParams(-1,d.dp(122)));
  for(int i=0;i<4;i++)slider(box,i);
  Button reset=d.style(d.make(Loc.get(d.a,"default_label","Default")),BG,ICE,15,14);
  d.add(box,reset,8);
  reset.setOnClickListener(v->{
   android.content.SharedPreferences.Editor e=d.a.prefs.edit();
   for(int i=0;i<4;i++){bars[i].setProgress(bars[i].getMax()/2);e.remove(keys[i]);}
   e.apply();refresh();
  });
 }
 void refresh(){
  if(Sync.source(ui.a.prefs)!=0)Sync.apply(ui.a);
 }
 void slider(LinearLayout box,final int i){
  int range=i==3?100:i==2?30:25;
  TextView label=ui.text("",15,WHITE,true);ui.add(box,label,3);
  SeekBar bar=bars[i]=new SeekBar(ui.a);bar.setMax(range*2);bar.setMinHeight(ui.dp(48));
  bar.setProgress(range+limit(ui.a.prefs.getInt(keys[i],0),range));
  bar.setContentDescription(Loc.get(ui.a,keys2[i],titles[i]));ui.add(box,bar,0);
  SeekBar.OnSeekBarChangeListener listener=new SeekBar.OnSeekBarChangeListener(){
   boolean tracking;
   public void onStartTrackingTouch(SeekBar s){tracking=true;}
   public void onStopTrackingTouch(SeekBar s){tracking=false;save();}
   void save(){ui.a.prefs.edit().putInt(keys[i],values[i]).apply();refresh();}
   public void onProgressChanged(SeekBar s,int progress,boolean user){
    int n=values[i]=progress-range;
    String value=i==3?(n==0?Loc.get(ui.a,"default_label","Default"):Math.abs(n)+(n<0?"% flatter":"% rounder")):i==2?(100+n)+"%":n==0?"0%":Math.abs(n)+"% "+(i==0?(n<0?"left":"right"):(n<0?"up":"down"));
    label.setText(Loc.get(ui.a,keys2[i],titles[i])+"   ·   "+value);s.setStateDescription(value);sample.invalidate();
    if(user&&!tracking)save();
   }
  };
  bar.setOnSeekBarChangeListener(listener);
  listener.onProgressChanged(bar,bar.getProgress(),false);
 }
}
