package dev.quickdock.island;
import android.app.*;
import android.os.*;
import android.content.*;
import android.content.pm.*;
import android.provider.Settings;
import android.net.Uri;
import android.view.*;
import android.widget.*;
import java.util.*;
public class Main extends Activity {
 IslandPreview preview;
 UI u; LinearLayout body; SharedPreferences p;
 protected void onCreate(Bundle b){
  super.onCreate(b);if(b!=null)tab=b.getInt("tab");u=new UI(this);p=u.p;getWindow().setDecorFitsSystemWindows(false);
  ScrollView s=new ScrollView(this);s.setClipToPadding(true);
  s.setOnApplyWindowInsetsListener((v,i)->{android.graphics.Insets a=i.getInsets(WindowInsets.Type.systemBars()|WindowInsets.Type.displayCutout());v.setPadding(a.left,a.top,a.right,a.bottom);return i;});
  body=u.box(true);u.pad(body,18,18);s.addView(body);setContentView(s);
 }
 protected void onSaveInstanceState(Bundle state){
  super.onSaveInstanceState(state);state.putInt("tab",tab);
 }
 TextView statusButton;
 Switch power;
 final Handler uiHandler=new Handler(Looper.getMainLooper());
 final Runnable checkStatus=()->updateStatus();
 final Runnable retry=()->{
  if(p.getBoolean("on",true)&&(DockOverlay.live==null||DockOverlay.live.root==null||!DockOverlay.live.root.isAttachedToWindow()))
   DockOverlay.connect(this,true);
  updateStatus();
 };
 void updateStatus(){
  if(statusButton==null)return;
  String state=DockOverlay.status(this);
  boolean ok=state.startsWith("Окно подключено");
  if(ok)state="Островок включён";
  if(power!=null)power.setVisibility(View.VISIBLE);
  statusButton.setText(state+(accessOpen?"   ▴":"   ▾"));
  statusButton.setTextColor(ok?accent:u.text);
 }
 void reconnect(boolean reset){
  uiHandler.removeCallbacksAndMessages(null);
  if(p.getBoolean("on",true))DockOverlay.connect(this,reset);else DockOverlay.disable(this);
  updateStatus();
  uiHandler.postDelayed(checkStatus,400);
  uiHandler.postDelayed(retry,1700);
  uiHandler.postDelayed(checkStatus,3500);
  uiHandler.postDelayed(checkStatus,6000);
 }
 TextView updateStatusLabel;
 final SharedPreferences.OnSharedPreferenceChangeListener updateListener=(prefs,key)->{
  if(UpdateJob.STATUS.equals(key)){
   if(updateStatusLabel!=null)updateStatusLabel.setText(prefs.getString(key,""));
   UpdateJob.prompt(this);
  }
 };
 protected void onResume(){super.onResume();p.registerOnSharedPreferenceChangeListener(updateListener);UpdateJob.schedule(this);UpdateJob.prompt(this);Dock.rebind(this);DockOverlay.inSettings=true;if(DockOverlay.live!=null)DockOverlay.live.snoozed=false;draw();reconnect(false);}
 protected void onPause(){p.unregisterOnSharedPreferenceChangeListener(updateListener);uiHandler.removeCallbacksAndMessages(null);DockOverlay.inSettings=false;DockOverlay.refresh();super.onPause();}
 boolean expanded,dismissed,accessOpen,nextPermission;
 int accent;
 void heading(String t){
  TextView v=u.label(t,19,u.text);v.setGravity(Gravity.START);v.setLetterSpacing(-.02f);u.pad(v,2,14);body.addView(v,-1,-2);
 }
 void link(String t,boolean ok,Intent i){
  TextView v=u.btn(t+(ok?"    ✓":""),()->{try{startActivity(i);}catch(Exception e){startActivity(new Intent(Settings.ACTION_SETTINGS));}});
  if(ok)v.setTextColor(accent);
  if(!ok&&nextPermission){
   u.bg(v,accent,16);v.setTextColor(u.light?-1:0xff10151b);nextPermission=false;
  }
  body.addView(v,-1,-2);u.gap(body,8);
 }
 void slider(String key,String t,int min,int max,int def){
  LinearLayout row=u.box(false);u.pad(row,3,0);
  TextView caption=u.label(t,15,u.text);caption.setGravity(19);u.flex(row,caption);
  String unit=key.equals("timeout")?" с":key.equals("opacity")?"%":key.equals("h")||key.equals("w")?" dp":"";
  int n=Math.max(min,Math.min(max,p.getInt(key,def)));TextView value=u.label(n+unit,14,accent);
  u.bg(value,u.surface,9);u.pad(value,9,3);row.addView(value);body.addView(row);
  SeekBar s=new SeekBar(this);s.setMax(max-min);
  s.setProgressTintList(android.content.res.ColorStateList.valueOf(accent));
  s.setThumbTintList(android.content.res.ColorStateList.valueOf(accent));
  s.setContentDescription(t);s.setProgress(n-min);
  s.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener(){
   public void onStartTrackingTouch(SeekBar s){}
   public void onStopTrackingTouch(SeekBar s){}
   public void onProgressChanged(SeekBar s,int i,boolean user){value.setText((i+min)+unit);p.edit().putInt(key,i+min).apply();preview.invalidate();DockOverlay.refresh();}
  });body.addView(s,-1,u.d(42));
 }
 int tab,contentStart;
 void note(String s){
  TextView t=u.label(s,13,u.subtle);t.setGravity(Gravity.START);u.pad(t,5,9);body.addView(t,-1,-2);
 }
 void toggle(String key,String text,boolean def){
  Switch s=new Switch(this);s.setText(text);s.setTextSize(15);s.setTextColor(u.text);u.tint(s);u.bg(s,u.surface,17);u.pad(s,15,12);
  s.setMinHeight(u.d(51));s.setChecked(p.getBoolean(key,def));
  s.setOnCheckedChangeListener((v,on)->{
   if(key.equals("torch")&&on&&checkSelfPermission(android.Manifest.permission.CAMERA)!=PackageManager.PERMISSION_GRANTED){
    v.setChecked(false);requestPermissions(new String[]{android.Manifest.permission.CAMERA},7);return;
   }
   p.edit().putBoolean(key,on).apply();DockOverlay.refresh();
   if(key.equals("quick")||key.equals("youtube"))draw();
  });
  body.addView(s,-1,-2);u.gap(body,5);
 }
 public void onRequestPermissionsResult(int code,String[] names,int[] values){
  super.onRequestPermissionsResult(code,names,values);
  if(code==7){p.edit().putBoolean("torch",values.length>0&&values[0]==0).apply();draw();DockOverlay.refresh();}
 }
 void choice(String key,String[] labels,int base){
  LinearLayout line=u.box(false);u.bg(line,u.surface,21);u.pad(line,4,4);
  for(int j=0;j<labels.length;j++){
   int i=j;boolean selected=(key==null?tab:p.getInt(key,base))==i+base;
   TextView t=u.btn(labels[j],()->{
    boolean change=key==null&&tab!=i;
    if(key==null){tab=i;((ScrollView)body.getParent()).scrollTo(0,0);}
    else{p.edit().putInt(key,base+i).apply();DockOverlay.refresh();}
    draw();
    if(change&&android.animation.ValueAnimator.areAnimatorsEnabled()){
     for(int index=contentStart;index<body.getChildCount();index++){
      View child=body.getChildAt(index);
      child.setAlpha(0f);child.setTranslationY(u.d(6));
      child.animate().alpha(1f).translationY(0).setDuration(155).start();
     }
    }
   });
   u.pad(t,2,6);t.setMinHeight(u.d(44));t.setTextSize(key==null?13:14);t.setSelected(selected);
   t.setElevation(0);
   int fill=key==null?(u.light?0xffe7edff:0xff343437):accent;
   int ink=key==null?u.text:(u.light?0xffffffff:0xff10151b);
   u.bg(t,selected?fill:android.graphics.Color.TRANSPARENT,17);
   t.setTextColor(selected?ink:u.subtle);u.flex(line,t);
  }
  body.addView(line);u.gap(body,8);
 }
 void action(String text,Runnable run){
  TextView v=u.btn(text,run);v.setGravity(19);u.pad(v,15,14);v.setTextColor(accent);body.addView(v,-1,-2);u.gap(body,5);
 }
 void gestures(){
  heading("Управление");
  toggle("swipe","Свайп для смены трека",true);
  toggle("double","Двойной тап слева",true);
  toggle("volume","Свайп для громкости",true);
  toggle("haptic","Тактильный отклик",true);
  note("Влево — следующий трек, вправо — предыдущий. Вверх и вниз — громкость. Двойной тап слева ставит на паузу или продолжает трек. Отключи его для мгновенного открытия плеера.");
  heading("Источник музыки");
  String pref=p.getString("preferred","");String name="Автоматически";
  try{if(!pref.isEmpty())name=getPackageManager().getApplicationInfo(pref,0).loadLabel(getPackageManager()).toString();}catch(Exception ignored){}
  action(name,()->picker("preferred"));
  note("Выбери YT Music, чтобы видео из YouTube не заменяли музыку. В этом режиме островок слушает только выбранный плеер.");
  action("Забыть последнюю песню",()->{DockOverlay.clear(this);Toast.makeText(this,"История очищена",0).show();});
 }
 void appearance(){
  heading("Тема настроек");
  action(u.light?"Сменить на тёмную":"Сменить на светлую",this::theme);
  heading("Форма");
  slider("w","Ширина",138,210,Rules.NOTCH_WIDTH);slider("h","Высота",Rules.NOTCH_MIN_HEIGHT,Rules.NOTCH_MAX_HEIGHT,Rules.NOTCH_HEIGHT);
  note("Высота применяется напрямую. Если она меньше области камеры, вырез камеры может выступать за островок. В покое островок пустой; при воспроизведении появляются обложка и прогресс.");
  heading("Акцент");
  LinearLayout colors=u.box(false);
  for(int color:new int[]{Rules.DEFAULT_ACCENT,0xff94f5d6,0xffc7b5ff,0xffff91b1,0xffc8ceda,0xffffffff}){
   TextView a=u.btn("",()->{p.edit().putInt("accent",color).apply();DockOverlay.refresh();draw();});u.bg(a,color,20);a.setTextColor(0xff111111);a.setContentDescription(String.format("#%06X",color&0xffffff));if(u.dockAccent()==color)a.setText("✓");u.flex(colors,a);u.gap(colors,5);
  }body.addView(colors);u.gap(body,15);
  if(Build.VERSION.SDK_INT>=31){
   toggle("blur","Размытие за панелью",false);
   if(!getWindowManager().isCrossWindowBlurEnabled())note("Системное размытие сейчас недоступно.");
  }
  heading("Видимость");
  toggle("full","Скрывать в полном экране",false);
  toggle("land","Скрывать в альбомном режиме",false);
  String hidden=p.getString("hidden","");
  action("Скрывать в приложениях   ·   "+(hidden.isEmpty()?0:hidden.split(",").length),()->picker("hidden"));
  note("Для исключений включи спецвозможности QuickDock. Полный экран определяется по скрытию строки состояния, если система сообщает о нём.");
 }
 void reorder(){
  ArrayList<String> keys=new ArrayList<>(Arrays.asList(p.getString("apps","").split(",")));
  ScrollView scroll=new ScrollView(this);LinearLayout grid=u.box(true);grid.setBackgroundColor(u.paper);scroll.addView(grid);u.pad(grid,10,12);
  Runnable render=new Runnable(){
   public void run(){
    grid.removeAllViews();LinearLayout row=null;
    for(int j=0;j<keys.size();j++){
     if(j%4==0){row=u.box(false);grid.addView(row);}
     int index=j;String k=keys.get(j);LinearLayout cell=u.box(true);cell.setGravity(17);u.pad(cell,2,9);
     String name=k;ImageView icon=new ImageView(Main.this);
     try{ApplicationInfo ai=getPackageManager().getApplicationInfo(k,0);icon.setImageDrawable(ai.loadIcon(getPackageManager()));name=ai.loadLabel(getPackageManager()).toString();}catch(Exception ignored){}
     cell.addView(icon,u.d(42),u.d(42));u.gap(cell,4);TextView title=u.label(name,11,u.text);title.setSingleLine();title.setEllipsize(android.text.TextUtils.TruncateAt.END);cell.addView(title,-1,-2);
     cell.setOnLongClickListener(v->v.startDragAndDrop(ClipData.newPlainText("order",""),new View.DragShadowBuilder(v),index,0));
     cell.setOnDragListener((v,event)->{
      if(!(event.getLocalState() instanceof Integer))return false;
      switch(event.getAction()){
       case DragEvent.ACTION_DRAG_ENTERED:u.bg(v,0xff354655,14);break;
       case DragEvent.ACTION_DRAG_EXITED:case DragEvent.ACTION_DRAG_ENDED:v.setBackground(null);break;
       case DragEvent.ACTION_DROP:
        int from=(Integer)event.getLocalState();
        String item=keys.remove(from);keys.add(index,item);grid.post(this);break;
      }
      return true;
     });
     u.flex(row,cell);
    }
    for(int i=keys.size();i%4!=0;i++)u.flex(row,new Space(Main.this));
   }
  };
  render.run();
  new AlertDialog.Builder(this,u.light?android.R.style.Theme_Material_Light_Dialog_Alert:android.R.style.Theme_Material_Dialog_Alert).setTitle("Удерживай и перетаскивай").setView(scroll).setPositiveButton("Сохранить",(d,i)->{p.edit().putString("apps",String.join(",",keys)).apply();draw();DockOverlay.refresh();}).setNegativeButton("Отмена",null).show();
 }
 void youtube(){
  u.gap(body,6);toggle("youtube","YouTube и ReVanced",true);
  if(!p.getBoolean("youtube",true)){
   note("Действуют общие настройки видимости из раздела «Вид».");
   return;
  }
  if(Island.current==null){
   action("Включить спецвозможности",()->startActivity(new Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)));
   note("Без этого доступа QuickDock не распознаёт приложение.");
  }
  heading("Когда скрывать");
  String[] options={"На полном экране","При повороте экрана","Никогда"};
  String[] hints={"В ленте и при обычном просмотре островок виден. Когда видео скрывает системные панели, островок исчезает.",
                  "Запасной режим для прошивок, которые не сообщают о скрытии строки состояния. Работает и в ленте.",
                  "Островок остаётся даже поверх видео. Удерживай правую половину выреза, чтобы скрыть островок до выключения экрана."};
  int selected=p.getInt("videoMode",0);
  for(int j=0;j<options.length;j++){
   int mode=j;
   boolean active=mode==selected;
   LinearLayout option=u.box(false);u.bg(option,active?accent:u.surface,17);u.pad(option,16,12);
   option.setMinimumHeight(u.d(54));option.setSelected(active);
   TextView label=u.label(options[j],16,active?(u.light?-1:0xff10151b):u.text);
   label.setGravity(19);u.flex(option,label);
   TextView check=u.label(active?"✓":"",14,accent);
   android.graphics.drawable.GradientDrawable circle=new android.graphics.drawable.GradientDrawable();
   circle.setShape(android.graphics.drawable.GradientDrawable.OVAL);
   if(active){
    circle.setColor(u.light?-1:0xff10151b);
   }else circle.setStroke(u.d(1),u.light?0xffc7cfdf:0xff47474a);
   check.setBackground(circle);option.addView(check,u.d(22),u.d(22));
   option.setOnClickListener(v->{p.edit().putInt("videoMode",mode).apply();DockOverlay.refresh();draw();});
   body.addView(option,-1,-2);u.gap(body,8);
  }
  note(hints[selected]);
  action("Добавить другую сборку YouTube    +",()->picker("videoApps"));
  note("Это правило важнее общих исключений. YouTube Music работает отдельно.");
  if(Island.current!=null&&DockOverlay.live!=null){
   heading("Проверка сигнала");
   int seen=DockOverlay.live.videoSignals;
   note(seen==0?"Открой видео, разверни его и вернись сюда. Здесь появятся режимы, которые Android передал островку.":
        seen==DockOverlay.INLINE?"Замечен только обычный режим. Если уже открывал полный экран, попробуй скрытие при повороте.":
        seen==DockOverlay.IMMERSIVE?"Замечен только полный экран. Если островок пропадает в ленте, выбери режим «Никогда».":"Android передал оба режима экрана.");
   if(seen!=0)action("Повторить проверку",()->{if(DockOverlay.live!=null)DockOverlay.live.videoSignals=0;draw();});
  }
 }
 void theme(){p.edit().putBoolean("light",!u.light).apply();draw();}
 void draw(){
  updateStatusLabel=null;u.palette();accent=u.primary;
  getWindow().setStatusBarColor(u.paper);getWindow().setNavigationBarColor(u.paper);
  ((View)body.getParent()).setBackgroundColor(u.paper);
  int flags=WindowInsetsController.APPEARANCE_LIGHT_STATUS_BARS|WindowInsetsController.APPEARANCE_LIGHT_NAVIGATION_BARS;
  getWindow().getInsetsController().setSystemBarsAppearance(u.light?flags:0,flags);
  body.removeAllViews();
  LinearLayout bar=u.box(false);
  TextView brand=u.label("QuickDock",30,u.text);
  brand.setLetterSpacing(-.035f);brand.setGravity(Gravity.START|Gravity.CENTER_VERTICAL);u.flex(bar,brand);
  Glyph theme=new Glyph(this,u.light?Glyph.MOON:Glyph.SUN,u.text);
  theme.setOnClickListener(v->theme());u.bg(theme,u.surface,24);
  theme.setContentDescription(u.light?"Тёмная тема":"Светлая тема");
  bar.addView(theme,u.d(48),u.d(48));body.addView(bar);
  u.gap(body,15);
  LinearLayout hero=u.box(true);u.bg(hero,u.surface,26);hero.setClipToOutline(true);
  preview=new IslandPreview(this,u);
  preview.setOnClickListener(v->{tab=2;draw();});
  hero.addView(preview,-1,u.d(104));
  LinearLayout state=u.box(false);u.pad(state,16,6);
  statusButton=u.btn("",()->{expanded=!accessOpen;dismissed=!expanded;draw();});
  statusButton.setGravity(Gravity.START|Gravity.CENTER_VERTICAL);statusButton.setElevation(0);
  u.pad(statusButton,0,2);statusButton.setTextSize(14);u.flex(state,statusButton);
  Switch sw=new Switch(this);power=sw;u.tint(sw);sw.setMinHeight(u.d(48));
  sw.setContentDescription("Островок");sw.setChecked(p.getBoolean("on",true));
  sw.setOnCheckedChangeListener((v,b)->{p.edit().putBoolean("on",b).apply();reconnect(b);});
  state.addView(sw);hero.addView(state,-1,-2);body.addView(hero,-1,-2);
  uiHandler.removeCallbacks(checkStatus);uiHandler.postDelayed(checkStatus,300);
  u.gap(body,12);
  boolean n=getSystemService(NotificationManager.class).isNotificationListenerAccessGranted(new ComponentName(this,Dock.class));
  boolean ok=Island.current!=null||Settings.canDrawOverlays(this);
  accessOpen=expanded||(!ok&&!dismissed);updateStatus();

  nextPermission=!ok;
  if(accessOpen){
   if(!ok){
    heading("Подключение");
    note("Для островка разреши спецвозможности или показ поверх окон. Уведомления нужны только для плеера.");
   }
   link("Доступ к уведомлениям",n,new Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS));
   link("Спецвозможности",Island.current!=null,new Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS));
   link("Поверх окон · запасной режим",Settings.canDrawOverlays(this),new Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION,Uri.parse("package:"+getPackageName())));
   {
    link("Настройки батареи",getSystemService(PowerManager.class).isIgnoringBatteryOptimizations(getPackageName()),new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS,Uri.parse("package:"+getPackageName())));
    action("Восстановить островок",()->{
     p.edit().putBoolean("on",true).putBoolean("full",false).putBoolean("land",false).putInt("w",Rules.NOTCH_WIDTH).putInt("h",Rules.NOTCH_HEIGHT).apply();
     draw();reconnect(true);
    });
    note("Восстановление сбросит размеры и общее скрытие.");
   }
   u.gap(body,10);
  }
  choice(null,new String[]{"Панель","Жесты","Вид","YouTube"},0);
  contentStart=body.getChildCount();
  if(tab==3){youtube();return;}
  if(tab==1){gestures();return;}
  if(tab==2){appearance();return;}
  heading("Приложения");
  LinearLayout shortcuts=u.box(false);u.bg(shortcuts,u.surface,18);u.pad(shortcuts,14,12);
  int count=0;
  for(String k:p.getString("apps","").split(",")){
   if(k.isEmpty())continue;
   try{
    android.graphics.drawable.Drawable icon=getPackageManager().getApplicationIcon(k);
    if(count<3){ImageView im=new ImageView(this);im.setImageDrawable(icon);shortcuts.addView(im,u.d(30),u.d(30));u.gap(shortcuts,5);}
    count++;
   }catch(PackageManager.NameNotFoundException ignored){}
  }
  if(count>3)shortcuts.addView(u.label("+"+(count-3),13,u.subtle));
  if(count>0)u.flex(shortcuts,new Space(this));shortcuts.setGravity(17);shortcuts.setMinimumHeight(u.d(64));shortcuts.addView(u.label(count>0?"Изменить":"Выбрать приложения  +",15,accent));
  if(count==0&&!accessOpen){
   u.bg(shortcuts,accent,18);((TextView)shortcuts.getChildAt(0)).setTextColor(u.light?-1:0xff10151b);
   shortcuts.setMinimumHeight(u.d(54));
  }
  shortcuts.setOnClickListener(v->picker("apps"));body.addView(shortcuts,-1,-2);
  u.gap(body,6);if(count>1)action("Изменить порядок",this::reorder);
  heading("Значков в ряду");choice("cols",new String[]{"4","5","6"},4);
  toggle("labels","Подписи приложений",true);
  if(count>0)note("Листай страницы вбок. Удерживай островок, чтобы открыть настройки.");
  heading("Быстрые действия");
  toggle("quick","Wi-Fi, Bluetooth и калькулятор",false);
  if(p.getBoolean("quick",false)){
   toggle("torch","Добавить фонарик",false);
   note("Android может запросить доступ к камере для управления вспышкой. QuickDock не снимает фото и видео.");
  }
  u.gap(body,12);slider("timeout","Свернуть через",5,60,15);
  heading("Обновления");
  Switch auto=new Switch(this);auto.setText("Автообновление");auto.setTextColor(u.text);u.tint(auto);u.bg(auto,u.surface,17);u.pad(auto,15,12);
  auto.setChecked(p.getBoolean(UpdateJob.AUTO,true));auto.setOnCheckedChangeListener((v,on)->{p.edit().putBoolean(UpdateJob.AUTO,on).apply();UpdateJob.schedule(this);});
  body.addView(auto,-1,u.d(52));u.gap(body,5);
  updateStatusLabel=u.label(p.getString(UpdateJob.STATUS,"Новые версии проверяются каждые 12 часов"),13,u.subtle);
  body.addView(updateStatusLabel,-1,-2);u.gap(body,5);
  if(!UpdateJob.allowed(this))action("Разрешить установку обновлений",()->UpdateJob.openPermission(this));
  action("Проверить обновления",()->{
   if(!UpdateJob.allowed(this)){UpdateJob.openPermission(this);return;}
   if(Build.VERSION.SDK_INT>=33&&checkSelfPermission(android.Manifest.permission.POST_NOTIFICATIONS)!=PackageManager.PERMISSION_GRANTED&&!p.getBoolean("updateNoticeAsked",false)){
    p.edit().putBoolean("updateNoticeAsked",true).apply();
    requestPermissions(new String[]{android.Manifest.permission.POST_NOTIFICATIONS},8);
   }
   UpdateJob.check(this);
  });
  note("QuickDock скачивает только собственные подписанные APK из GitHub. Иногда Android запрашивает подтверждение установки.");
 }
 void picker(String key){new AppPicker(this,key).show();}
}
