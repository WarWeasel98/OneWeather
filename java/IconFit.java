package dev.oneweather.trial;
import android.view.*;
import android.widget.*;
import android.graphics.*;
import android.graphics.drawable.Drawable;
import java.util.WeakHashMap;

// Resolve only the artwork. Labels and surrounding launcher cells are not roofs.
final class IconFit {
 static final RectF box=new RectF();
 static class Top {int frame,width,height; java.lang.ref.WeakReference<Drawable> art;}
 static final WeakHashMap<View,Top> tops=new WeakHashMap<>();
 static View edge(View v,float fallback,float[] pts,int frame){
  View owner=v;
  int width=v.getWidth(),height=v.getHeight();
  if(v instanceof ViewGroup){
   ViewGroup group=(ViewGroup)v;
   int best=0;
   for(int i=0;i<group.getChildCount();i++){
    View child=group.getChildAt(i);
    if(!(child instanceof ImageView)||child.getVisibility()!=View.VISIBLE||child.getAlpha()<=0)continue;
    int side=Math.min(child.getWidth(),child.getHeight());
    if(side>best&&side>=Math.min(width,height)*.42f&&((ImageView)child).getDrawable()!=null){
     owner=child;best=side;
    }
   }
  }
  int l=owner.getPaddingLeft(),r=owner.getPaddingRight(),t=owner.getPaddingTop();
  float available=owner.getWidth()-l-r;
  float size=Math.min(available,owner.getHeight()-t-owner.getPaddingBottom());
  if(size<=0)size=fallback;
  float x=l+(available-size)/2,y=t;
  if(owner instanceof ImageView){
   ImageView image=(ImageView)owner;
   Drawable d=image.getDrawable();
   if(d!=null&&!d.getBounds().isEmpty()){
    box.set(d.getBounds());image.getImageMatrix().mapRect(box);
    if(box.intersect(0,0,available,owner.getHeight()-t-owner.getPaddingBottom())){
     x=l+box.left;y=t+box.top;size=box.width();
    }
   }
  }else if(owner instanceof TextView){
   Top a=tops.get(owner);
   if(a==null||a.width!=width||a.height!=height||frame<a.frame||frame-a.frame>=30){
    if(a==null){a=new Top();tops.put(owner,a);}
    a.art=new java.lang.ref.WeakReference<>(((TextView)owner).getCompoundDrawables()[1]);a.frame=frame;a.width=width;a.height=height;
   }
   Drawable d=a.art.get();
   if(d!=null&&!d.getBounds().isEmpty())size=Math.min(available,d.getBounds().width());
   else size=Math.min(size,fallback);
   x=l+(available-size)/2;
  }else if(y==0&&height>size)y=(height-size)*.5f;
  pts[0]=x;pts[1]=y;pts[2]=x+size;pts[3]=y;
  return owner;
 }
}
