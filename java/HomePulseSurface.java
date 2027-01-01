package dev.oneweather.trial;
import android.view.*;
import android.graphics.Rect;
import java.util.Locale;

// Observe launcher containers only. Never inspect icon labels or widget text.
final class HomePulseSurface implements ViewTreeObserver.OnPreDrawListener,ViewTreeObserver.OnGlobalLayoutListener {
 final View root;
 final Runnable changed;
 final Rect bounds=new Rect();
 View drawer,workspace;
 int current=-1,left,last=-1;
 ViewTreeObserver tree;
 HomePulseSurface(View root,Runnable changed){this.root=root;this.changed=changed;}
 void watch(boolean enabled){
  if(tree!=null&&(!tree.isAlive()||!enabled)){
   if(tree.isAlive()){tree.removeOnPreDrawListener(this);tree.removeOnGlobalLayoutListener(this);}
   tree=null;drawer=workspace=null;current=-1;
  }
  if(enabled&&tree==null&&root.isAttachedToWindow()){
   tree=root.getViewTreeObserver();
   tree.addOnPreDrawListener(this);tree.addOnGlobalLayoutListener(this);
   discover();
  }
 }
 static int kind(String name){
  switch(name){
   case "apps":case "appsview":case "appsviewcontainer":case "allapps":case "allappsview":case "appsscreen":
   case "appscontainer":case "appdrawer":case "appsdrawer":case "appsscreencontainer":
   case "appstray":case "allappscontainer":case "allappscontainerview":case "appspagedview":case "appsscreenview":case "appsscreenviewpager":case "allappsviewcontainer":
   case "appsrecyclerview":case "appsviewpager":case "appspager":case "appscontent":
   case "appsgrid":case "appsgridview":case "appslist":case "appslayout":case "appscontentview":return 1;
   case "workspace":case "homescreen":case "homeworkspace":case "homeworkspaceview":
   case "workspaceview":case "homescreenworkspace":case "hotseat":case "homehotseat":return 0;
   default:return -1;
  }
 }
 void visit(View v,int depth){
  if(!(v instanceof ViewGroup)||depth>14||--left<0||drawer!=null&&workspace!=null)return;
  int type=-1;
  if(v.getId()>0)try{type=kind(v.getResources().getResourceEntryName(v.getId()).replace("_","").toLowerCase(Locale.ROOT));}catch(RuntimeException ignored){}
  if(type<0)type=kind(v.getClass().getSimpleName().toLowerCase(Locale.ROOT));
  if(type==1){if(drawer==null)drawer=v;return;}
  if(type==0){if(workspace==null)workspace=v;return;}
  ViewGroup g=(ViewGroup)v;
  for(int i=0;i<g.getChildCount()&&left>0&&(drawer==null||workspace==null);i++)visit(g.getChildAt(i),depth+1);
 }
 boolean shown(View v){
  if(v==null||!v.isAttachedToWindow()||!v.isShown())return false;
  for(View x=v;x!=null;x=x.getParent() instanceof View?(View)x.getParent():null){
   if(x.getAlpha()<=.05f)return false;
   if(x==root)break;
  }
  return v.getGlobalVisibleRect(bounds)&&bounds.height()>v.getHeight()*.45f&&bounds.width()>v.getWidth()*.35f;
 }
 int detect(){
  if(shown(drawer))return last=1;
  if(shown(workspace))return last=0;
  if(drawer!=null&&workspace==null)return last=0;
  return -1;
 }
 void discover(){
  left=320;workspace=drawer=null;visit(root,0);current=detect();
 }
 public void onGlobalLayout(){
  int before=current;
  if(drawer==null||workspace==null||!drawer.isAttachedToWindow()||!workspace.isAttachedToWindow())discover();
  else current=detect();
  if(current!=before)changed.run();
 }
 public boolean onPreDraw(){
  int next=detect();
  if(next!=current){current=next;changed.run();}
  return true;
 }
 String state(){return (last==1?"App drawer":last==0?"Home screen":"Screen not identified")+(drawer==null?" · drawer not found":"");}
}
