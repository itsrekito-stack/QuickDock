package dev.quickdock.island;
import android.accessibilityservice.*;
import android.view.accessibility.AccessibilityEvent;
import android.content.*;
import java.util.*;
public class Island extends AccessibilityService {
 static Island current;
 String foreground="";
 boolean video;
 SharedPreferences prefs;
 final SharedPreferences.OnSharedPreferenceChangeListener listener=(p,key)->{
  if("videoApps".equals(key)||"youtube".equals(key)||"hidden".equals(key)||"on".equals(key))configure();
 };
 protected void onServiceConnected(){
  current=this;
  prefs=getSharedPreferences("dock",0);
  prefs.registerOnSharedPreferenceChangeListener(listener);
  configure();
  DockOverlay.connect(this,false);
 }
 void configure(){
  AccessibilityServiceInfo info=getServiceInfo();
  if(info!=null){
   info.eventTypes=prefs.getBoolean("on",true)&&(prefs.getBoolean("youtube",true)||!prefs.getString("hidden","").isEmpty())?AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED:0;
   info.notificationTimeout=0;
   setServiceInfo(info);
  }
  foreground="";video=false;DockOverlay.refresh();
 }
 boolean blocked(){return !foreground.isEmpty()&&Arrays.asList(prefs.getString("hidden","").split(",")).contains(foreground);}
 public void onAccessibilityEvent(AccessibilityEvent e){
  if(e.getEventType()!=AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED||e.getPackageName()==null)return;
  String k=e.getPackageName().toString();
  if(k.equals("com.android.systemui")||k.equals("android"))return;
  if(k.equals(getPackageName())&&!DockOverlay.inSettings)return;
  DockOverlay dock=DockOverlay.live;
  if(dock!=null&&dock.root!=null){
   dock.root.requestApplyInsets();
   dock.sampleBars();
  }
  if(k.equals(foreground))return;
  boolean before=blocked(),wasVideo=video;
  boolean auto=prefs.getBoolean("youtube",true);
  String label="";
  if(auto){
   try{
    android.content.pm.PackageManager pm=getPackageManager();
    android.content.pm.ApplicationInfo ai=pm.getApplicationInfo(k,0);
    label=ai.loadLabel(pm).toString();
   }catch(android.content.pm.PackageManager.NameNotFoundException ignored){}
  }
  foreground=k;video=auto&&(Rules.youtube(k,label)||Arrays.asList(prefs.getString("videoApps","").split(",")).contains(k));
  if(before!=blocked()||wasVideo!=video)DockOverlay.refresh();
 }
 public void onInterrupt(){}
 public void onDestroy(){if(prefs!=null)prefs.unregisterOnSharedPreferenceChangeListener(listener);if(current==this)current=null;DockOverlay.refresh();super.onDestroy();}
}
