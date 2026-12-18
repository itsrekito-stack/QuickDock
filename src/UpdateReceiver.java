package dev.quickdock.island;

import android.app.NotificationManager;
import android.content.*;
import android.content.pm.PackageInstaller;
import android.os.Build;

public final class UpdateReceiver extends BroadcastReceiver {
 static final String RESULT="dev.quickdock.UPDATE_RESULT";
 @Override public void onReceive(Context c,Intent i){
  if(Intent.ACTION_MY_PACKAGE_REPLACED.equals(i.getAction())){
   UpdateJob.confirmation=null;UpdateJob.awaitingInstaller=false;
   UpdateJob.status(c,"QuickDock обновлён");
   UpdateJob.prefs(c).edit().putLong("lastUpdateCheck",System.currentTimeMillis()).apply();
   UpdateJob.schedule(c);return;
  }
  if(!RESULT.equals(i.getAction()))return;
  int status=i.getIntExtra(PackageInstaller.EXTRA_STATUS,PackageInstaller.STATUS_FAILURE);
  if(status==PackageInstaller.STATUS_PENDING_USER_ACTION){
   Intent confirm=Build.VERSION.SDK_INT>=33?i.getParcelableExtra(Intent.EXTRA_INTENT,Intent.class):i.getParcelableExtra(Intent.EXTRA_INTENT);
   if(confirm!=null){UpdateJob.notifyConfirmation(c,confirm);return;}
  }
  UpdateJob.confirmation=null;UpdateJob.awaitingInstaller=false;
  c.getSystemService(NotificationManager.class).cancel(UpdateJob.NOTICE);
  UpdateJob.status(c,status==PackageInstaller.STATUS_SUCCESS?"QuickDock обновлён":"Установка не завершена. Проверь обновления ещё раз.");
 }
}
