package dev.quickdock.island;
import android.hardware.camera2.*;
import android.content.pm.PackageManager;
import android.widget.TextView;
class Torch extends CameraManager.TorchCallback {
 final DockOverlay dock;
 CameraManager manager;
 String id;
 boolean on;
 TextView button;
 Torch(DockOverlay d){dock=d;}
 void bind(TextView b){
  button=b;
  if(dock.checkSelfPermission(android.Manifest.permission.CAMERA)!=PackageManager.PERMISSION_GRANTED)return;
  try{
   if(manager==null){
    CameraManager cm=dock.getSystemService(CameraManager.class);
    for(String k:cm.getCameraIdList()){
     CameraCharacteristics c=cm.getCameraCharacteristics(k);
     if(Boolean.TRUE.equals(c.get(CameraCharacteristics.FLASH_INFO_AVAILABLE))&&Integer.valueOf(1).equals(c.get(CameraCharacteristics.LENS_FACING))){
      id=k;cm.registerTorchCallback(this,dock.h);manager=cm;break;
     }
    }
   }
   update();
  }catch(Exception ignored){}
 }
 void update(){if(button!=null)button.setTextColor(on?dock.accent:-1);}
 public void onTorchModeChanged(String k,boolean b){if(k.equals(id)){on=b;update();}}
 public void onTorchModeUnavailable(String k){onTorchModeChanged(k,false);}
 void toggle(){
  try{
   if(manager==null||id==null)throw new IllegalStateException();
   manager.setTorchMode(id,!on);
  }catch(Exception e){dock.toast("Фонарик недоступен. Проверь доступ к камере.");}
 }
 void release(){button=null;if(manager!=null)manager.unregisterTorchCallback(this);manager=null;id=null;}
}
