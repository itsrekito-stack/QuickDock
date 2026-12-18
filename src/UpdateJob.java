package dev.quickdock.island;

import android.app.*;
import android.app.job.*;
import android.content.*;
import android.content.pm.*;
import android.os.*;
import android.provider.Settings;
import android.net.Uri;
import java.io.*;
import java.net.*;
import java.security.MessageDigest;
import java.util.*;
import java.util.concurrent.atomic.AtomicBoolean;
import org.json.JSONObject;

/** Self-update only. The system installer verifies the APK again before replacing us. */
public final class UpdateJob extends JobService {
 static final String BASE="https://github.com/itsrekito-stack/QuickDock/releases/";
 static final String STATUS="updateStatus", AUTO="autoUpdate";
 static final int PERIODIC=40281, NOW=40282, NOTICE=40283, MAX_APK=32*1024*1024;
 static final long INTERVAL=12L*60*60*1000;
 static final AtomicBoolean busy=new AtomicBoolean();
 static volatile Intent confirmation;
 static volatile boolean awaitingInstaller;
 private volatile Thread worker;
 static SharedPreferences prefs(Context c){return c.getSharedPreferences("dock",0);}
 static void status(Context c,String message){prefs(c).edit().putString(STATUS,message).apply();}
 static boolean allowed(Context c){return c.getPackageManager().canRequestPackageInstalls();}
 static void schedule(Context c){
  try{scheduleInternal(c);}catch(RuntimeException e){
   android.util.Log.w("QuickDockUpdate","Could not schedule background update",e);
   status(c,"Фоновая проверка недоступна");
  }
 }
 private static void scheduleInternal(Context c){
  JobScheduler s=c.getSystemService(JobScheduler.class);
  if(!prefs(c).getBoolean(AUTO,true)){s.cancel(PERIODIC);s.cancel(NOW);return;}
  if(s.getPendingJob(PERIODIC)==null&&s.schedule(new JobInfo.Builder(PERIODIC,new ComponentName(c,UpdateJob.class))
   .setRequiredNetworkType(JobInfo.NETWORK_TYPE_ANY).setPeriodic(INTERVAL).setPersisted(true).build())!=JobScheduler.RESULT_SUCCESS){
   status(c,"Фоновая проверка не запланирована");
  }
  if(allowed(c)&&System.currentTimeMillis()-prefs(c).getLong("lastUpdateCheck",0)>INTERVAL&&s.getPendingJob(NOW)==null)check(c);
 }
 static void check(Context c){
  try{checkInternal(c);}catch(RuntimeException e){
   android.util.Log.w("QuickDockUpdate","Could not schedule manual update",e);
   status(c,"Не удалось запланировать проверку");
  }
 }
 private static void checkInternal(Context c){
  if(!allowed(c)){status(c,"Разреши установку обновлений");return;}
  if(busy.get()||awaitingInstaller){status(c,"Обновление уже выполняется");return;}
  JobScheduler s=c.getSystemService(JobScheduler.class);
  if(s.getPendingJob(NOW)!=null)return;
  status(c,"Проверка обновлений…");
  int result=s.schedule(new JobInfo.Builder(NOW,new ComponentName(c,UpdateJob.class))
   .setRequiredNetworkType(JobInfo.NETWORK_TYPE_ANY).build());
  if(result!=JobScheduler.RESULT_SUCCESS)status(c,"Проверка не запланирована");
 }
 static void openPermission(Activity a){
  a.startActivity(new Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,Uri.parse("package:"+a.getPackageName())));
 }
 static void prompt(Activity a){
  Intent i=confirmation;
  if(i==null)return;
  confirmation=null;
  a.getSystemService(NotificationManager.class).cancel(NOTICE);
  try{a.startActivity(i);}catch(ActivityNotFoundException e){awaitingInstaller=false;status(a,"Не удалось открыть установщик");}
 }
 static void notifyConfirmation(Context c,Intent intent){
  confirmation=intent;
  status(c,"Нужно системное подтверждение установки");
  NotificationManager n=c.getSystemService(NotificationManager.class);
  if(!n.areNotificationsEnabled())return;
  try{
   n.createNotificationChannel(new NotificationChannel("updates","Обновления QuickDock",NotificationManager.IMPORTANCE_HIGH));
   PendingIntent p=PendingIntent.getActivity(c,NOTICE,intent,PendingIntent.FLAG_UPDATE_CURRENT|PendingIntent.FLAG_IMMUTABLE);
   n.notify(NOTICE,new Notification.Builder(c,"updates").setSmallIcon(android.R.drawable.stat_sys_download_done)
    .setContentTitle("Обновление QuickDock").setContentText("Нажми для подтверждения установки").setContentIntent(p).setAutoCancel(true).build());
  }catch(SecurityException ignored){}
 }
 @Override public boolean onStartJob(JobParameters params){
  if((params.getJobId()==PERIODIC&&!prefs(this).getBoolean(AUTO,true))||!allowed(this)||awaitingInstaller)return false;
  if(!busy.compareAndSet(false,true))return false;
  worker=new Thread(()->{
   boolean retry=false;
   try{perform();}
   catch(InterruptedException e){retry=true;}
   catch(Exception e){android.util.Log.w("QuickDockUpdate","Check failed",e);status(this,"Не удалось проверить обновления; повторим позже");retry=true;}
   finally{busy.set(false);worker=null;jobFinished(params,retry);}
  },"quickdock-update");
  worker.start();return true;
 }
 @Override public boolean onStopJob(JobParameters params){
  Thread t=worker;if(t!=null)t.interrupt();return true;
 }
 private static void notCancelled() throws InterruptedException {if(Thread.currentThread().isInterrupted())throw new InterruptedException();}
 private static HttpURLConnection connection(String url) throws IOException {
  URL u=new URL(url);
  if(!"https".equals(u.getProtocol())||!"github.com".equals(u.getHost()))throw new IOException("Unexpected source");
  HttpURLConnection h=(HttpURLConnection)u.openConnection();
  h.setConnectTimeout(15000);h.setReadTimeout(20000);h.setInstanceFollowRedirects(true);
  h.setRequestProperty("User-Agent","QuickDock-Updater");h.setRequestProperty("Cache-Control","no-cache");
  return h;
 }
 private static String manifest() throws Exception {
  HttpURLConnection h=connection(BASE+"latest/download/update.json");
  try{
   if(h.getResponseCode()!=200)throw new IOException("Update manifest HTTP "+h.getResponseCode());
   ByteArrayOutputStream out=new ByteArrayOutputStream();
   try(InputStream in=h.getInputStream()){
    byte[] b=new byte[4096];int n;while((n=in.read(b))!=-1){notCancelled();if(out.size()+n>65536)throw new IOException("Manifest too large");out.write(b,0,n);}
   }
   return out.toString("UTF-8");
  }finally{h.disconnect();}
 }
 private static String hex(byte[] data){
  StringBuilder b=new StringBuilder();for(byte v:data)b.append(String.format(Locale.ROOT,"%02x",v&255));return b.toString();
 }
 private void download(String url,File apk,String expected) throws Exception {
  HttpURLConnection h=connection(url);
  try{
   if(h.getResponseCode()!=200)throw new IOException("APK HTTP "+h.getResponseCode());
   if(h.getContentLengthLong()>MAX_APK)throw new IOException("APK too large");
   MessageDigest sha=MessageDigest.getInstance("SHA-256");int size=0;
   try(InputStream in=h.getInputStream();FileOutputStream out=new FileOutputStream(apk)){
    byte[] b=new byte[16384];int n;while((n=in.read(b))!=-1){notCancelled();size+=n;if(size>MAX_APK)throw new IOException("APK too large");sha.update(b,0,n);out.write(b,0,n);}
   }
   if(size==0||!hex(sha.digest()).equalsIgnoreCase(expected))throw new SecurityException("Invalid APK hash");
  }finally{h.disconnect();}
 }
 private void perform() throws Exception {
  status(this,"Проверка обновлений…");
  JSONObject meta=new JSONObject(manifest());
  long code=meta.getLong("versionCode");String version=meta.getString("versionName");
  PackageManager pm=getPackageManager();
  PackageInfo current=pm.getPackageInfo(getPackageName(),PackageManager.GET_SIGNING_CERTIFICATES);
  prefs(this).edit().putLong("lastUpdateCheck",System.currentTimeMillis()).apply();
  if(code<=current.getLongVersionCode()){status(this,"Установлена последняя версия");return;}
  if(!version.matches("[0-9]+\\.[0-9]+\\.[0-9]+"))throw new SecurityException("Invalid version");
  String asset="dev.quickdock.preview".equals(getPackageName())?"QuickDock-preview.apk":"QuickDock-island.apk";
  String hash=meta.getJSONObject("sha256").getString(asset);
  if(!hash.matches("[a-fA-F0-9]{64}"))throw new SecurityException("Invalid SHA-256");
  File apk=new File(getCacheDir(),"quickdock-update.apk");apk.delete();
  try{
   status(this,"Загрузка QuickDock "+version+"…");
   download(BASE+"download/v"+version+"/"+asset,apk,hash);
   PackageInfo next=pm.getPackageArchiveInfo(apk.getAbsolutePath(),PackageManager.GET_SIGNING_CERTIFICATES);
   if(next==null||!getPackageName().equals(next.packageName)||next.getLongVersionCode()!=code||
       next.signingInfo==null||current.signingInfo==null||
       !new HashSet<>(Arrays.asList(next.signingInfo.getApkContentsSigners())).equals(new HashSet<>(Arrays.asList(current.signingInfo.getApkContentsSigners())))){
    status(this,"Подпись или пакет обновления не совпадают");return;
   }
   notCancelled();
   PackageInstaller installer=pm.getPackageInstaller();
   PackageInstaller.SessionParams params=new PackageInstaller.SessionParams(PackageInstaller.SessionParams.MODE_FULL_INSTALL);
   params.setAppPackageName(getPackageName());params.setSize(apk.length());
   if(Build.VERSION.SDK_INT>=31)params.setRequireUserAction(PackageInstaller.SessionParams.USER_ACTION_NOT_REQUIRED);
   int id=installer.createSession(params);boolean committed=false;
   try(PackageInstaller.Session session=installer.openSession(id);InputStream in=new FileInputStream(apk)){
    try(OutputStream out=session.openWrite("base.apk",0,apk.length())){
     byte[] b=new byte[16384];int n;while((n=in.read(b))!=-1){notCancelled();out.write(b,0,n);}session.fsync(out);
    }
    notCancelled();
    Intent callback=new Intent(this,UpdateReceiver.class).setAction(UpdateReceiver.RESULT);
    PendingIntent pending=PendingIntent.getBroadcast(this,id,callback,PendingIntent.FLAG_UPDATE_CURRENT|PendingIntent.FLAG_MUTABLE);
    status(this,"Установка QuickDock "+version+"…");awaitingInstaller=true;
    try{session.commit(pending.getIntentSender());committed=true;}
    catch(RuntimeException e){awaitingInstaller=false;throw e;}
   }finally{if(!committed){try{installer.abandonSession(id);}catch(RuntimeException ignored){}}}
  }finally{apk.delete();}
 }
}
