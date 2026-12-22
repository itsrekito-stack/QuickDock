package dev.quickdock.island;
import android.media.session.MediaController;
import android.app.*;
import android.content.*;
import android.content.pm.*;
import android.graphics.*;
import android.graphics.drawable.*;
import android.media.*;
import android.media.session.*;
import android.os.*;
import android.provider.Settings;
import android.service.notification.*;
import android.text.TextUtils;
import android.view.*;
import android.widget.*;
import java.io.*;
import java.util.*;
public class DockOverlay extends Service {
 static DockOverlay live;
 static boolean inSettings;
 boolean fallback,triedRecoveryFallback;
 String error="";
 static String startupError="";
 static void connect(Context c,boolean rebuild){
  if(!c.getSharedPreferences("dock",0).getBoolean("on",true))return;
  if(!Rules.hasOverlayAccess(Island.current!=null,Settings.canDrawOverlays(c)))return;
  DockOverlay d=live;
  if(d!=null&&d.ready){
   if(rebuild){d.snoozed=false;d.remove();d.fallback=Settings.canDrawOverlays(c);d.triedRecoveryFallback=false;d.host=null;d.show(0);}
   else refresh();
   return;
  }
  try{
   startupError="";
   c.startForegroundService(new Intent(c,DockOverlay.class));
  }catch(RuntimeException e){
   startupError=e.getClass().getSimpleName();
   android.util.Log.w("QuickDock","Start overlay from visible settings",e);
  }
 }
 static void disable(Context c){c.stopService(new Intent(c,DockOverlay.class));}
 static String status(Context c){
  if(!c.getSharedPreferences("dock",0).getBoolean("on",true))return "Островок выключен";
  if(!Rules.hasOverlayAccess(Island.current!=null,Settings.canDrawOverlays(c)))return "Нет доступа поверх окон";
  DockOverlay d=live;
  if(d==null||!d.ready)return startupError.isEmpty()?"Служба запускается":"Ошибка запуска · "+startupError;
  if(!d.unlocked())return "Экран заблокирован";
  if(!d.error.isEmpty())return "Ошибка окна · "+d.error;
  if(d.hidden)return "Островок скрыт настройками";
  if(d.root==null||!d.root.isAttachedToWindow()||!d.root.isShown()||d.root.getWidth()==0)return "Окно не отображается";
  return d.host==d.overlayHost?"Окно подключено · поверх окон":"Окно подключено · у камеры";
 }
 final BroadcastReceiver screen=new BroadcastReceiver(){
  public void onReceive(Context c,Intent i){if(Intent.ACTION_SCREEN_OFF.equals(i.getAction())){snoozed=false;mode=0;remove();}else show(0);}
 };
 boolean unlocked(){return getSystemService(PowerManager.class).isInteractive()&&!getSystemService(KeyguardManager.class).isKeyguardLocked();}
 final Handler h=new Handler(Looper.getMainLooper());
 UI u; SharedPreferences p; WindowManager wm; View root,anchor; Context host,overlayHost;
 MediaSessionManager sessions; MediaController player;
 Bitmap art; int mode,accent; boolean ready;
 Notification.Action vpn;
 final Runnable close=()->show(0);
 final Runnable paint=()->{if(!this.dragging)show(mode);};
 final MediaSessionManager.OnActiveSessionsChangedListener changed=list->select(list);
 final MediaController.Callback callback=new MediaController.Callback(){
  public void onMetadataChanged(MediaMetadata m){remember(m);refresh();}
  public void onPlaybackStateChanged(PlaybackState s){sync();}
  public void onSessionDestroyed(){sync();}
 };
 static void refresh(){DockOverlay a=live;if(a!=null){a.h.removeCallbacks(a.paint);a.h.post(a.paint);}}
 static void clear(Context c){
  c.getSharedPreferences("dock",0).edit().remove("title").remove("artist").remove("package").apply();c.deleteFile("cover.jpg");
  if(live!=null){live.art=null;refresh();}
 }
 boolean listening,screenRegistered;
 public android.os.IBinder onBind(Intent intent){return null;}
 public void onCreate(){
  super.onCreate();
  NotificationManager nm=getSystemService(NotificationManager.class);
  nm.createNotificationChannel(new NotificationChannel("island_running","Островок QuickDock",NotificationManager.IMPORTANCE_LOW));
  PendingIntent open=PendingIntent.getActivity(this,0,new Intent(this,Main.class),PendingIntent.FLAG_IMMUTABLE|PendingIntent.FLAG_UPDATE_CURRENT);
  int icon=getApplicationInfo().icon;
  Notification n=new Notification.Builder(this,"island_running").setSmallIcon(icon).setContentTitle("QuickDock")
   .setContentText("Островок включён").setOngoing(true).setContentIntent(open).build();
  try{startForeground(9044,n);}catch(RuntimeException e){startupError=e.getClass().getSimpleName();android.util.Log.e("QuickDock","Foreground service failed",e);stopSelf();return;}
  ready=true;live=this;u=new UI(this);p=u.p;
  IntentFilter f=new IntentFilter(Intent.ACTION_SCREEN_OFF);f.addAction(Intent.ACTION_USER_PRESENT);f.addAction(Intent.ACTION_SCREEN_ON);
  if(Build.VERSION.SDK_INT>=33)registerReceiver(screen,f,Context.RECEIVER_NOT_EXPORTED);
  else registerReceiver(screen,f);
  screenRegistered=true;
  art=BitmapFactory.decodeFile(getFileStreamPath("cover.jpg").getPath());
  sessions=getSystemService(MediaSessionManager.class);
  mediaChanged();
 }
 public int onStartCommand(Intent intent,int flags,int startId){
  if(!ready||!p.getBoolean("on",true)||!Rules.hasOverlayAccess(Island.current!=null,Settings.canDrawOverlays(this))){
   stopSelf();return START_NOT_STICKY;
  }
  show(0);return START_STICKY;
 }
 void mediaChanged(){
  if(!ready)return;
  boolean available=Dock.current!=null;
  if(available&&!listening){
   try{sessions.addOnActiveSessionsChangedListener(changed,new ComponentName(this,Dock.class),h);listening=true;}
   catch(RuntimeException e){android.util.Log.w("QuickDock","Media listener unavailable",e);}
  }else if(!available&&listening){
   try{sessions.removeOnActiveSessionsChangedListener(changed);}catch(RuntimeException ignored){}
   listening=false;
  }
  sync();scan();refresh();
 }
 void stopDock(){
  if(!ready)return;ready=false;if(live==this)live=null;
  torch.release();
  if(screenRegistered){unregisterReceiver(screen);screenRegistered=false;}
  h.removeCallbacksAndMessages(null);remove();
  if(listening)try{sessions.removeOnActiveSessionsChangedListener(changed);}catch(RuntimeException ignored){}
  listening=false;
  if(player!=null)player.unregisterCallback(callback);player=null;
 }
 public void onDestroy(){stopDock();stopForeground(STOP_FOREGROUND_REMOVE);super.onDestroy();}
 void sync(){
  if(!ready)return;
  if(Dock.current==null){select(Collections.emptyList());return;}
  try{select(sessions.getActiveSessions(new ComponentName(this,Dock.class)));}catch(RuntimeException ignored){select(Collections.emptyList());}
 }
 boolean playing(MediaController m){return m!=null&&m.getPlaybackState()!=null&&m.getPlaybackState().getState()==PlaybackState.STATE_PLAYING;}
 void select(List<MediaController> list){
  if(!ready)return;
  if(Dock.current==null)list=Collections.emptyList();
  MediaController best=null;int score=-1;
  String preferred=p.getString("preferred","");
  if(list!=null)for(MediaController m:list){
   int s=Rules.score(m.getPackageName(),preferred,p.getString("package",""),playing(m));
   if(s>score){best=m;score=s;}
  }
  if(preferred.isEmpty()&&best!=null&&!playing(best)&&p.contains("package")&&!best.getPackageName().equals(p.getString("package","")))best=null;
  if(player!=null&&best!=null&&player.getSessionToken().equals(best.getSessionToken())){refresh();return;}
  if(player!=null)player.unregisterCallback(callback);player=best;
  if(best!=null){best.registerCallback(callback,h);remember(best.getMetadata());}refresh();
 }
 void remember(MediaMetadata m){
  if(m==null||player==null||!ready)return;
  MediaDescription desc=m.getDescription();if(TextUtils.isEmpty(desc.getTitle()))return;
  String title=desc.getTitle().toString(),artist=desc.getSubtitle()==null?"":desc.getSubtitle().toString();
  boolean same=title.equals(p.getString("title",""))&&artist.equals(p.getString("artist",""))&&player.getPackageName().equals(p.getString("package",""));
  Bitmap b=desc.getIconBitmap();if(same&&b==null)return;
  p.edit().putString("title",title).putString("artist",artist).putString("package",player.getPackageName()).apply();
  deleteFile("cover.jpg");art=null;
  if(b!=null&&!b.isRecycled()){
   int edge=Math.min(b.getWidth(),b.getHeight());
   Bitmap crop=Bitmap.createBitmap(b,(b.getWidth()-edge)/2,(b.getHeight()-edge)/2,edge,edge);
   art=Bitmap.createScaledBitmap(crop,192,192,true);
   try(FileOutputStream f=openFileOutput("cover.jpg",0)){art.compress(Bitmap.CompressFormat.JPEG,88,f);}catch(IOException ignored){}
  }
 }
 boolean amnezia(String k){return k.equals("org.amnezia.vpn")||k.equals("org.amnezia.vpn.fdroid")||k.equals("org.amnezia.vpn.google");}
 void scan(){
  if(!ready)return;Notification.Action previous=vpn;vpn=null;
  try{
   StatusBarNotification[] all=Dock.current==null?null:Dock.current.getActiveNotifications();if(all!=null)for(StatusBarNotification s:all){
    if(!amnezia(s.getPackageName()))continue;
    Notification.Action[] actions=s.getNotification().actions;if(actions==null)continue;
    for(Notification.Action a:actions){
     if(a==null||a.actionIntent==null||a.title==null||!s.getPackageName().equals(a.actionIntent.getCreatorPackage()))continue;
     String t=a.title.toString().trim().toLowerCase(Locale.ROOT);
     if(t.matches("connect|disconnect|отключить(ся)?|подключить(ся)?|połącz|rozłącz"))vpn=a;
    }
   }
  }catch(RuntimeException ignored){}
  if(mode==2&&!Objects.equals(previous==null?null:previous.title,vpn==null?null:vpn.title))refresh();
 }
 void toast(String t){Toast.makeText(this,t,0).show();}
 void launch(Intent i){
  show(0);if(i==null){toast("Приложение недоступно");return;}
  try{startActivity(i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));}catch(Exception e){toast("Не удалось открыть приложение");}
 }
 void settings(){launch(new Intent(this,Main.class));}
 void control(int cmd){
  if(!unlocked())return;
  if(player!=null){
   MediaController.TransportControls t=player.getTransportControls();
   if(cmd<0)t.skipToPrevious();else if(cmd>0)t.skipToNext();else if(playing(player))t.pause();else t.play();
  }else if(cmd==0){
   if(!p.getString("preferred","").isEmpty()){launch(getPackageManager().getLaunchIntentForPackage(p.getString("preferred","")));return;}
   AudioManager a=getSystemService(AudioManager.class);
   for(int action:new int[]{0,1})a.dispatchMediaKeyEvent(new KeyEvent(action,KeyEvent.KEYCODE_MEDIA_PLAY));
   h.postDelayed(()->{if(ready&&!playing(player))toast("Нет активного плеера. Нажми на обложку для запуска.");},2000);
  }else toast("Сначала запусти воспроизведение");
 }
 View cover(int size){
  if(art==null){
   Glyph icon=new Glyph(this,0,accent);u.bg(icon,UI.card,size/3);return icon;
  }
  ImageView im=new ImageView(this);im.setImageBitmap(art);im.setScaleType(ImageView.ScaleType.CENTER_CROP);u.bg(im,UI.card,size/4);im.setClipToOutline(true);return im;
 }
 // The compact state contains no decorative icons. The gesture hit areas
 // still exist, even if the media service is disconnected or paused.
 LinearLayout small(int height,boolean active,boolean panelOpen){
  LinearLayout b=u.box(false);
  b.setBackground(new NotchShape(getResources().getDisplayMetrics().density));
  for(int j=1;j<=2;j++){
   int target=j;LinearLayout side=u.box(false);side.setGravity(j==1?19:21);
   side.setPadding(u.d(21),0,u.d(21),u.d(2));
   int size=Math.min(height-6,22);
   if(active){
    if(j==1){
     if(art!=null)side.addView(cover(size),u.d(size),u.d(size));
     else{
      TextView initials=line(p.getString("title","Медиа"),10,Color.WHITE);
      side.addView(initials,new LinearLayout.LayoutParams(-1,-2));
     }
    }else{
     View progress=new PlaybackMeter(this);
     progress.setContentDescription("Воспроизведение");
     side.addView(progress,u.d(28),u.d(16));
    }
   }
   side.setContentDescription(panelOpen?"Свернуть":j==1?"Музыка":"Приложения");
   side.setOnClickListener(v->{if(panelOpen)show(0);else tap(target);});
   side.setOnLongClickListener(v->{
    h.removeCallbacks(single);
    if(panelOpen||target==2){snoozed=true;show(0);toast("Островок скрыт до выключения экрана");}
    else settings();
    return true;
   });
   b.addView(side,new LinearLayout.LayoutParams(0,-1,1));
  }return b;
 }
 // Real track progress when known; otherwise a moving activity marker,
 // not a simulated audio waveform or microphone recording.
 final class PlaybackMeter extends View {
  private final Paint ink=new Paint(Paint.ANTI_ALIAS_FLAG);
  PlaybackMeter(Context c){super(c);}
  @Override protected void onDraw(Canvas c){
   MediaMetadata md=player==null?null:player.getMetadata();
   PlaybackState st=player==null?null:player.getPlaybackState();
   long duration=md==null?0:md.getLong(MediaMetadata.METADATA_KEY_DURATION);
   long now=SystemClock.elapsedRealtime();
   long pos=st==null?-1:st.getPosition();
   if(st!=null&&pos>=0&&st.getLastPositionUpdateTime()>0)
    pos+=(long)((now-st.getLastPositionUpdateTime())*st.getPlaybackSpeed());
   int count=6,lit=duration>0&&pos>=0?Math.max(1,Math.min(count,(int)Math.ceil(count*pos/(double)duration))):-1;
   float gap=getWidth()*.085f,step=(getWidth()-gap*(count-1))/count;
   for(int i=0;i<count;i++){
    boolean on=lit>=0?i<lit:i==(now/350)%count;
    ink.setColor(on?accent:0xff36383c);
    float h=getHeight()*(i%2==0?.33f:.56f),x=i*(step+gap);
    c.drawRoundRect(x,(getHeight()-h)/2,x+step,(getHeight()+h)/2,step*.35f,step*.35f,ink);
   }
   if(isAttachedToWindow()&&playing(player))postInvalidateDelayed(350);
  }
 }
 TextView line(String s,int size,int color){
  TextView t=u.label(s,size,color);t.setSingleLine();t.setEllipsize(TextUtils.TruncateAt.END);t.setGravity(19);return t;
 }
 void music(LinearLayout b){
  LinearLayout row=u.box(false);View im=cover(52);
  im.setContentDescription("Открыть плеер");
  im.setOnClickListener(v->launch(getPackageManager().getLaunchIntentForPackage(p.getString("preferred","").isEmpty()?p.getString("package","com.google.android.apps.youtube.music"):p.getString("preferred",""))));
  row.addView(im,u.d(52),u.d(52));u.gap(row,12);LinearLayout info=u.box(true);
  TextView title=line(p.getString("title","Музыка"),16,-1);
  title.setSingleLine(false);title.setMaxLines(2);info.addView(title);
  String artist=p.getString("artist","Запусти первый трек");
  if(!artist.isEmpty()){u.gap(info,3);info.addView(line(artist,13,UI.grey));}
  u.flex(row,info);b.addView(row);
  MediaMetadata md=player==null?null:player.getMetadata();
  long duration=md==null?0:md.getLong(MediaMetadata.METADATA_KEY_DURATION);
  PlaybackState st=player==null?null:player.getPlaybackState();
  if(duration>0&&st!=null&&st.getPosition()>=0)timeline(b,player,duration,st);
  else u.gap(b,8);
  LinearLayout controls=u.box(false);controls.setGravity(Gravity.CENTER);
  boolean pause=playing(player);
  for(int j=-1;j<=1;j++){
   int cmd=j;
   Glyph key=new Glyph(this,j==0&&pause?Glyph.PAUSE:j,j==0?Color.BLACK:Color.WHITE);
   key.setContentDescription(j<0?"Предыдущий":j>0?"Следующий":pause?"Пауза":"Воспроизвести");
   if(j==0)u.bg(key,accent,22);
   key.setOnClickListener(v->control(cmd));
   controls.addView(key,new LinearLayout.LayoutParams(u.d(j==0?44:48),u.d(44)));
   if(j!=1)u.gap(controls,14);
  }
  b.addView(controls);
 }
 String clock(long ms){
  long s=Math.max(0,ms/1000);
  return s>=3600?String.format(Locale.ROOT,"%d:%02d:%02d",s/3600,s/60%60,s%60):String.format(Locale.ROOT,"%d:%02d",s/60,s%60);
 }
 Runnable tick;
 boolean dragging;
 void timeline(LinearLayout b,MediaController owner,long duration,PlaybackState state){
  LinearLayout bar=u.box(false);
  TextView elapsed=u.label(clock(0),11,UI.grey);
  bar.addView(elapsed);
  SeekBar seek=new SeekBar(this);seek.setMax(10000);seek.setMinimumHeight(u.d(32));
  seek.setContentDescription("Позиция воспроизведения");
  android.content.res.ColorStateList tint=android.content.res.ColorStateList.valueOf(accent);
  seek.setProgressTintList(tint);seek.setThumbTintList(tint);
  if((state.getActions()&PlaybackState.ACTION_SEEK_TO)==0){seek.setEnabled(false);seek.setThumb(null);}
  bar.addView(seek,new LinearLayout.LayoutParams(0,u.d(32),1));bar.addView(u.label(clock(duration),11,UI.grey));b.addView(bar);
  seek.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener(){
   public void onStartTrackingTouch(SeekBar s){dragging=true;}
   public void onProgressChanged(SeekBar s,int i,boolean user){if(user)elapsed.setText(clock(i*duration/10000));}
   public void onStopTrackingTouch(SeekBar s){
    dragging=false;
    if(player==owner)owner.getTransportControls().seekTo(s.getProgress()*duration/10000);
    h.removeCallbacks(paint);h.postDelayed(paint,700);
   }
  });
  tick=new Runnable(){public void run(){
   if(mode!=1||player!=owner||!ready||tick!=this)return;
   PlaybackState st=owner.getPlaybackState();if(st==null)return;
   long pos=st.getPosition();
   boolean active=st.getState()==PlaybackState.STATE_PLAYING;
   if(active&&st.getLastPositionUpdateTime()>0)
    pos+=(long)((SystemClock.elapsedRealtime()-st.getLastPositionUpdateTime())*st.getPlaybackSpeed());
   pos=Math.max(0,Math.min(duration,pos));
   if(!dragging){seek.setProgress((int)(pos*10000/duration));elapsed.setText(clock(pos));}
   if(active)h.postDelayed(this,500);
  }};
  tick.run();
 }
 final Torch torch=new Torch(this);
 int page,pages=1;
 boolean full,navHidden,hidden,snoozed;
 // Volatile session counters only. No package names, timestamps or media details.
 int videoSignals;
 static final int INLINE=1,IMMERSIVE=2;
 final Runnable single=()->{if(ready&&mode==0&&root!=null&&!hidden&&unlocked())show(1);};
 void buzz(){if(root!=null&&p.getBoolean("haptic",true))root.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK);}
 void tap(int target){
  buzz();
  if(target==2||!p.getBoolean("double",true)){h.removeCallbacks(single);show(target);return;}
  if(h.hasCallbacks(single)){h.removeCallbacks(single);control(0);}
  else h.postDelayed(single,225);
 }
 void volume(int steps){
  AudioManager am=getSystemService(AudioManager.class);
  int stream=AudioManager.STREAM_MUSIC;
  int level=Math.max(0,Math.min(am.getStreamMaxVolume(stream),am.getStreamVolume(stream)+steps));
  try{am.setStreamVolume(stream,level,AudioManager.FLAG_SHOW_UI);}catch(SecurityException ignored){}
 }
 class Surface extends FrameLayout {
  float startX,startY,lastY;
  boolean vertical,consumed;
  int initialMode;
  Surface(Context c){super(c);}
  void cancelChild(MotionEvent e){
   MotionEvent copy=MotionEvent.obtain(e);copy.setAction(MotionEvent.ACTION_CANCEL);
   super.dispatchTouchEvent(copy);copy.recycle();consumed=true;h.removeCallbacks(single);
  }
  public boolean dispatchTouchEvent(MotionEvent e){
   int a=e.getActionMasked();
   if(a==MotionEvent.ACTION_OUTSIDE){
    h.removeCallbacks(single);
    if(mode!=0){
     int[] pos=new int[2];
     if(anchor!=null&&anchor.isAttachedToWindow()){
      anchor.getLocationOnScreen(pos);
      float x=e.getRawX(),y=e.getRawY();
      if(x>=pos[0]&&x<pos[0]+anchor.getWidth()&&y>=pos[1]&&y<pos[1]+anchor.getHeight())return false;
     }
     h.post(close);
    }
    return false;
   }
   if(a==MotionEvent.ACTION_DOWN){
    if(mode==0&&h.hasCallbacks(single)){h.removeCallbacks(single);h.postDelayed(single,650);}
    initialMode=mode;startX=e.getX();startY=lastY=e.getY();vertical=consumed=false;
    if(mode!=0)h.removeCallbacks(close);
   }
   if(a==MotionEvent.ACTION_CANCEL)h.removeCallbacks(single);
   if(a==MotionEvent.ACTION_CANCEL||a==MotionEvent.ACTION_UP)resetClose();
   if(initialMode!=mode)return true;
   float dx=e.getX()-startX,dy=e.getY()-startY;
   if(a==MotionEvent.ACTION_MOVE&&!consumed){
    if(mode!=0&&startY<u.d(70)&&dy<-u.d(16)&&Math.abs(dx)<u.d(40)){
     cancelChild(e);buzz();h.post(close);return true;
    }
    boolean swiping=(mode==0&&p.getBoolean("swipe",true))||(mode==2&&pages>1);
    if(swiping&&Rules.horizontal(dx,dy,u.d(26))){
     cancelChild(e);buzz();int dir=dx<0?1:-1;
     if(mode==0)control(dir);
     else{page=Rules.pageIndex(page,dir,pages);show(2);}
     return true;
    }
    if((mode==0||(mode==1&&startX<u.d(82)&&startY<u.d(65)))&&p.getBoolean("volume",true)&&Math.abs(dy)>u.d(14)&&Math.abs(dy)>Math.abs(dx)*1.3f){
     cancelChild(e);vertical=true;buzz();
    }
   }
   if(vertical&&a==MotionEvent.ACTION_MOVE){
    int step=(int)((lastY-e.getY())/u.d(13));
    if(step!=0){volume(step);lastY=e.getY();}
   }
   return consumed||super.dispatchTouchEvent(e);
  }
 }
 boolean shouldHide(){
  if(inSettings)return false;
  if(snoozed)return true;
  boolean landscape=getResources().getConfiguration().orientation==android.content.res.Configuration.ORIENTATION_LANDSCAPE;
  Island island=Island.current;
  boolean video=island!=null&&island.video;
  boolean immersive=video?Rules.immersive(full,navHidden,landscape):full;
  return Rules.visibilityRule(video,landscape,p.getBoolean("full",false),
   immersive,island!=null&&island.blocked(),p.getBoolean("land",false),p.getInt("videoMode",0));
 }
 final Runnable checkBars=()->{
  if(root==null||!ready)return;
  WindowInsets insets=root.getRootWindowInsets();
  if(insets==null)return;
  full=!insets.isVisible(WindowInsets.Type.statusBars());
  navHidden=!insets.isVisible(WindowInsets.Type.navigationBars());
  if(!inSettings&&Island.current!=null&&Island.current.video){
   boolean landscape=getResources().getConfiguration().orientation==android.content.res.Configuration.ORIENTATION_LANDSCAPE;
   videoSignals|=Rules.immersive(full,navHidden,landscape)?IMMERSIVE:INLINE;
  }
  visibility();
 };
 void sampleBars(){
  if(root==null)return;
  if(!h.hasCallbacks(checkBars))h.postDelayed(checkBars,180);
 }
 void visibility(){if(root!=null&&ready&&hidden!=shouldHide())show(0);}
 void quick(LinearLayout b){
  if(!p.getBoolean("quick",false))return;
  LinearLayout row=u.box(false);
  for(int j=0;j<4;j++){
   if(j==3&&!p.getBoolean("torch",false))continue;
   int index=j;
   TextView t=u.btn(new String[]{"Wi-Fi","Bluetooth","Кальк.","Свет"}[j],()->{
    buzz();
    if(index==3){torch.toggle();return;}
    Intent i=index==2?Intent.makeMainSelectorActivity(Intent.ACTION_MAIN,Intent.CATEGORY_APP_CALCULATOR):
     new Intent(index==0?Settings.ACTION_WIFI_SETTINGS:Settings.ACTION_BLUETOOTH_SETTINGS);
    launch(i);
   });
   t.setTextSize(12);u.pad(t,1,6);t.setMinHeight(u.d(42));
   if(j>0)u.gap(row,5);
   u.flex(row,t);if(j==3)torch.bind(t);
  }
  b.addView(row);u.gap(b,7);
 }
 void apps(LinearLayout b){
  PackageManager pm=getPackageManager();LinearLayout items=u.box(true),row=null;int count=0;
  int cols=p.getInt("cols",4);
  int per=cols*(getResources().getConfiguration().orientation==2?1:2);
  ArrayList<String> keys=new ArrayList<>();
  for(String k:p.getString("apps","").split(","))if(!k.isEmpty()&&pm.getLaunchIntentForPackage(k)!=null)keys.add(k);
  pages=Rules.pageCount(keys.size(),per);page=Rules.pageIndex(page,0,pages);
  for(String k:keys.subList(page*per,Math.min(keys.size(),(page+1)*per))){
   if(k.isEmpty())continue;
   try{
    ApplicationInfo a=pm.getApplicationInfo(k,0);
    if(count%cols==0){row=u.box(false);items.addView(row,-1,-2);}
    LinearLayout tile=u.box(true);tile.setGravity(17);u.pad(tile,2,4);ImageView im=new ImageView(this);im.setImageDrawable(a.loadIcon(pm));tile.addView(im,u.d(Math.min(42,48-2*cols)),u.d(Math.min(42,48-2*cols)));u.gap(tile,4);
    TextView name=line(a.loadLabel(pm).toString(),11,-1);name.setGravity(17);tile.setContentDescription(a.loadLabel(pm));
    if(p.getBoolean("labels",true))tile.addView(name,-1,-2);
    tile.setOnLongClickListener(v->{launch(new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS,android.net.Uri.parse("package:"+k)));return true;});
    tile.setOnClickListener(v->launch(pm.getLaunchIntentForPackage(k)));u.flex(row,tile);count++;
   }catch(PackageManager.NameNotFoundException ignored){}
  }
  if(count>0){while(count%cols!=0){u.flex(row,new Space(this));count++;}b.addView(items,-1,-2);u.gap(b,5);}
  if(pages>1){
   LinearLayout markers=u.box(false);markers.setGravity(Gravity.CENTER);
   for(int i=Math.max(0,Math.min(page-4,pages-9));i<Math.min(pages,Math.max(page+5,9));i++){
    int dest=i;View dot=new View(this);u.bg(dot,i==page?accent:0xff505665,4);
    dot.setOnClickListener(v->{page=dest;show(2);});u.gap(markers,4);markers.addView(dot,u.d(i==page?16:6),u.d(6));u.gap(markers,4);
   }
   b.addView(markers,-1,u.d(17));u.gap(b,4);
  }
  quick(b);
  if(count==0){b.addView(u.btn("Выбрать приложения  +",this::settings),-1,-2);u.gap(b,8);}
  Notification.Action action=vpn;
  if(action!=null){
   TextView button=u.btn("Amnezia  ·  "+action.title,()->{if(!unlocked())return;try{if(vpn==null||!Objects.equals(vpn.title,action.title)){refresh();return;}vpn.actionIntent.send();show(0);}catch(PendingIntent.CanceledException e){toast("Кнопка уже недоступна");scan();}});
   button.setTextColor(accent);u.pad(button,10,5);button.setMinHeight(u.d(40));b.addView(button,-1,u.d(42));
  }else if(pm.getLaunchIntentForPackage("org.amnezia.vpn")!=null)b.addView(u.btn("Открыть Amnezia",()->launch(pm.getLaunchIntentForPackage("org.amnezia.vpn"))),-1,-2);
 }
 void stopTimer(){if(tick!=null)h.removeCallbacks(tick);tick=null;dragging=false;}
 void resetClose(){h.removeCallbacks(close);if(mode!=0)h.postDelayed(close,p.getInt("timeout",15)*1000L);}
 void removeAnchor(){if(anchor!=null){try{wm.removeViewImmediate(anchor);}catch(Exception ignored){}anchor=null;}}
 void remove(){removeAnchor();h.removeCallbacks(checkBars);full=navHidden=hidden=false;h.removeCallbacks(single);stopTimer();h.removeCallbacks(close);if(root!=null){try{wm.removeViewImmediate(root);}catch(Exception ignored){}root=null;}}
 public void onConfigurationChanged(android.content.res.Configuration c){super.onConfigurationChanged(c);if(ready)show(0);if(root!=null){root.requestApplyInsets();sampleBars();}}
 void show(int m){
  if(!ready)return;error="";stopTimer();torch.button=null;
  if(!p.getBoolean("torch",false)||!p.getBoolean("quick",false))torch.release();
  if(m!=0)h.removeCallbacks(single);
  if(m==2&&mode!=2)page=0;
  boolean overlayAllowed=Settings.canDrawOverlays(this);
  if(!overlayAllowed)fallback=false;
  Context next=Island.current!=null&&!fallback?Island.current:null;
  if(!p.getBoolean("on",true)||!Rules.hasOverlayAccess(Island.current!=null,overlayAllowed)){mode=0;remove();stopSelf();return;}
  if(!unlocked()){mode=0;remove();return;}
  if(next==null){
   try{
    if(overlayHost==null){
     android.hardware.display.DisplayManager dm=getSystemService(android.hardware.display.DisplayManager.class);
     overlayHost=createDisplayContext(dm.getDisplay(Display.DEFAULT_DISPLAY)).createWindowContext(WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,null);
    }
    next=overlayHost;
   }catch(RuntimeException e){remove();error=e.getClass().getSimpleName();return;}
  }
  boolean animate=mode!=m;mode=m;if(animate||m==0)resetClose();accent=u.dockAccent();
  if(host!=next){remove();host=next;wm=host.getSystemService(WindowManager.class);}
  if(root!=null&&!root.isAttachedToWindow())remove();
  hidden=shouldHide();
  if(hidden){m=mode=0;h.removeCallbacks(single);h.removeCallbacks(close);}
  float density=getResources().getDisplayMetrics().density;
  int height=Rules.notchHeight(p.getInt("h",Rules.NOTCH_HEIGHT));
  // Preserve the actual physical cutout if it is taller than the chosen notch.
  try{
   DisplayCutout cut=wm.getCurrentWindowMetrics().getWindowInsets().getDisplayCutout();
   if(cut!=null&&cut.getSafeInsetTop()>0)height=Math.max(height,(int)Math.ceil(cut.getSafeInsetTop()/density)+2);
  }catch(RuntimeException ignored){}
  boolean active=playing(player);
  int screen=getResources().getDisplayMetrics().widthPixels;
  try{screen=wm.getCurrentWindowMetrics().getBounds().width();}catch(RuntimeException ignored){}
  int available=Math.max(1,screen-u.d(20));
  int neck=Math.min(u.d(Rules.notchWidth(p.getInt("w",Rules.NOTCH_WIDTH),active)),available);
  int width=m==0?neck:Math.min(available,u.d(Rules.panelWidth(Math.round(screen/density))));
  int type=host==overlayHost?WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY:WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY;
  int flags=WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE|WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN|WindowManager.LayoutParams.FLAG_WATCH_OUTSIDE_TOUCH;
  WindowManager.LayoutParams lp=new WindowManager.LayoutParams(width,m==0?u.d(height):-2,type,flags,PixelFormat.TRANSLUCENT);
  if(hidden){lp.flags|=WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE;lp.alpha=0f;}
  else lp.alpha=1f;
  boolean blur=m!=0&&Build.VERSION.SDK_INT>=31&&p.getBoolean("blur",false)&&wm.isCrossWindowBlurEnabled();
  if(blur){lp.flags|=WindowManager.LayoutParams.FLAG_BLUR_BEHIND;lp.setBlurBehindRadius(u.d(12));}
  lp.gravity=Gravity.TOP|Gravity.CENTER_HORIZONTAL;lp.layoutInDisplayCutoutMode=WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_ALWAYS;
  lp.setFitInsetsTypes(0);lp.y=m==0?0:u.d(height+6);
  LinearLayout b;
  if(m==0)b=small(height,active,false);
  else{
   b=u.box(true);
   u.bg(b,0xff101114,23);
   b.setPadding(u.d(14),u.d(14),u.d(14),u.d(12));
   if(m==1)music(b);else apps(b);
  }
  try{
   if(root==null){
    FrameLayout frame=new Surface(host);
    frame.setOnApplyWindowInsetsListener((v,insets)->{
     if(root==v)sampleBars();
     return insets;
    });
    root=frame;frame.addView(b);wm.addView(frame,lp);
   }else{FrameLayout frame=(FrameLayout)root;frame.removeAllViews();frame.addView(b);wm.updateViewLayout(frame,lp);}

   if(m==0||hidden)removeAnchor();
   else{
    // Independent compact window: transparent margins of the expanded card
    // must not intercept status-bar or camera-area touches.
    WindowManager.LayoutParams ap=new WindowManager.LayoutParams(neck,u.d(height),type,
      WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE|WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,PixelFormat.TRANSLUCENT);
    ap.gravity=Gravity.TOP|Gravity.CENTER_HORIZONTAL;ap.layoutInDisplayCutoutMode=WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_ALWAYS;
    ap.setFitInsetsTypes(0);ap.y=0;
    LinearLayout compact=small(height,active,true);
    if(anchor==null||!anchor.isAttachedToWindow()){
     removeAnchor();FrameLayout frame=new FrameLayout(host);frame.addView(compact);anchor=frame;wm.addView(frame,ap);
    }else{
     FrameLayout frame=(FrameLayout)anchor;frame.removeAllViews();frame.addView(compact);wm.updateViewLayout(frame,ap);
    }
   }
   if(animate&&!hidden&&m!=0&&android.animation.ValueAnimator.areAnimatorsEnabled()){
    b.setAlpha(0f);b.setTranslationY(-u.d(5));
    b.animate().alpha(1).translationY(0).setInterpolator(new android.view.animation.DecelerateInterpolator()).setDuration(150).start();
   }
  }catch(RuntimeException e){
   remove();error=e.getClass().getSimpleName();android.util.Log.w("QuickDock","Window unavailable",e);
   if(!triedRecoveryFallback){
    if(host!=overlayHost&&Settings.canDrawOverlays(this)){fallback=true;triedRecoveryFallback=true;h.post(close);}
    else if(host==overlayHost&&Island.current!=null){fallback=false;triedRecoveryFallback=true;h.post(close);}
   }
  }
 }
}
