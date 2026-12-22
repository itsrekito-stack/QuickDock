package dev.quickdock.island;
import android.service.notification.NotificationListenerService;
import android.content.*;
import android.app.NotificationManager;
import android.service.notification.StatusBarNotification;
public class Dock extends NotificationListenerService {
 static Dock current;
 static void rebind(Context context){
  ComponentName component=new ComponentName(context,Dock.class);
  if(current==null&&context.getSystemService(NotificationManager.class).isNotificationListenerAccessGranted(component)){
   try{requestRebind(component);}catch(RuntimeException ignored){}
  }
 }
 public void onListenerConnected(){
  current=this;
  DockOverlay.connect(this,false);
  if(DockOverlay.live!=null)DockOverlay.live.mediaChanged();
 }
 public void onListenerDisconnected(){disconnect();}
 public void onDestroy(){disconnect();super.onDestroy();}
 private void disconnect(){
  if(current==this){current=null;if(DockOverlay.live!=null)DockOverlay.live.mediaChanged();}
 }
 public void onNotificationPosted(StatusBarNotification s){changed(s);}
 public void onNotificationRemoved(StatusBarNotification s){changed(s);}
 private void changed(StatusBarNotification s){
  DockOverlay d=DockOverlay.live;
  if(d!=null&&s!=null&&d.amnezia(s.getPackageName()))d.scan();
 }
}
