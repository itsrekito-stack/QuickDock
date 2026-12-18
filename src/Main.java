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
 UI u; LinearLayout body; SharedPreferences p;
 protected void onCreate(Bundle b){
  super.onCreate(b);u=new UI(this);p=u.p;getWindow().setStatusBarColor(0xff0e1016);
  ScrollView s=new ScrollView(this);s.setBackgroundColor(0xff0e1016);
  s.setOnApplyWindowInsetsListener((v,i)->{android.graphics.Insets a=i.getInsets(WindowInsets.Type.systemBars()|WindowInsets.Type.displayCutout());v.setPadding(a.left,a.top,a.right,a.bottom);return i;});
  body=u.box(true);u.pad(body,19,24);s.addView(body);setContentView(s);
 }
 TextView statusButton;
 final Handler uiHandler=new Handler(Looper.getMainLooper());
 final Runnable checkStatus=()->updateStatus();
 final Runnable retry=()->{
  if(p.getBoolean("on",true)&&(Dock.live==null||Dock.live.root==null||!Dock.live.root.isAttachedToWindow()))
   Dock.connect(this,true);
  updateStatus();
 };
 void updateStatus(){
  if(statusButton==null)return;
  String state=Dock.status(this);
  boolean ok=state.startsWith("Окно подключено");
  statusButton.setText(state+(expanded?"   ▴":"   ▾"));
  statusButton.setTextColor(ok?accent:0xffffcd83);
 }
 void reconnect(boolean reset){
  uiHandler.removeCallbacksAndMessages(null);
  if(p.getBoolean("on",true))Dock.connect(this,reset);else Dock.refresh();
  updateStatus();
  uiHandler.postDelayed(checkStatus,400);
  uiHandler.postDelayed(retry,1700);
  uiHandler.postDelayed(checkStatus,3500);
 }
 protected void onResume(){super.onResume();Dock.inSettings=true;if(Dock.live!=null)Dock.live.snoozed=false;draw();reconnect(false);}
 protected void onPause(){uiHandler.removeCallbacksAndMessages(null);Dock.inSettings=false;Dock.refresh();super.onPause();}
 boolean expanded;
 int accent;
 void heading(String t){
  TextView v=u.label(t,14,accent);v.setGravity(Gravity.START);v.setLetterSpacing(.04f);u.pad(v,2,12);body.addView(v,-1,-2);
 }
 void link(String t,boolean ok,Intent i){
  TextView v=u.btn(t+(ok?"    ✓":"    ↗"),()->{try{startActivity(i);}catch(Exception e){startActivity(new Intent(Settings.ACTION_SETTINGS));}});
  if(ok)v.setTextColor(accent);body.addView(v,-1,-2);u.gap(body,5);
 }
 void slider(String key,String t,int min,int max,int def){
  LinearLayout row=u.box(false);u.pad(row,3,0);
  row.addView(u.label(t,15,-1));u.flex(row,new Space(this));
  String unit=key.equals("timeout")?" с":key.equals("opacity")?"%":"";
  int n=p.getInt(key,def);TextView value=u.label(n+unit,14,accent);
  u.bg(value,UI.card,9);u.pad(value,9,3);row.addView(value);body.addView(row);
  SeekBar s=new SeekBar(this);s.setMax(max-min);
  s.setProgressTintList(android.content.res.ColorStateList.valueOf(accent));
  s.setThumbTintList(android.content.res.ColorStateList.valueOf(accent));
  s.setContentDescription(t);s.setProgress(n-min);
  s.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener(){
   public void onStartTrackingTouch(SeekBar s){}
   public void onStopTrackingTouch(SeekBar s){}
   public void onProgressChanged(SeekBar s,int i,boolean user){value.setText((i+min)+unit);p.edit().putInt(key,i+min).apply();Dock.refresh();}
  });body.addView(s,-1,u.d(42));
 }
 int tab;
 void note(String s){
  TextView t=u.label(s,13,UI.grey);t.setGravity(Gravity.START);u.pad(t,5,9);body.addView(t,-1,-2);
 }
 void toggle(String key,String text,boolean def){
  Switch s=new Switch(this);s.setText(text);s.setTextSize(15);s.setTextColor(-1);u.bg(s,UI.card,17);u.pad(s,15,12);
  s.setMinHeight(u.d(51));s.setChecked(p.getBoolean(key,def));
  s.setOnCheckedChangeListener((v,on)->{
   if(key.equals("torch")&&on&&checkSelfPermission(android.Manifest.permission.CAMERA)!=PackageManager.PERMISSION_GRANTED){
    v.setChecked(false);requestPermissions(new String[]{android.Manifest.permission.CAMERA},7);return;
   }
   p.edit().putBoolean(key,on).apply();Dock.refresh();
   if(key.equals("quick"))draw();
  });
  body.addView(s,-1,-2);u.gap(body,5);
 }
 public void onRequestPermissionsResult(int code,String[] names,int[] values){
  super.onRequestPermissionsResult(code,names,values);
  if(code==7){p.edit().putBoolean("torch",values.length>0&&values[0]==0).apply();draw();Dock.refresh();}
 }
 void choice(String key,String[] labels,int base){
  LinearLayout line=u.box(false);u.bg(line,UI.card,20);u.pad(line,4,4);
  for(int j=0;j<labels.length;j++){
   int i=j;boolean selected=(key==null?tab:p.getInt(key,base))==i+base;
   TextView t=u.btn(labels[j],()->{
    if(key==null){tab=i;((ScrollView)body.getParent()).scrollTo(0,0);}
    else{p.edit().putInt(key,base+i).apply();Dock.refresh();}
    draw();
   });
   u.pad(t,2,6);t.setMinHeight(u.d(39));t.setTextSize(14);
   u.bg(t,selected?accent:UI.card,17);t.setTextColor(selected?0xff0a1216:UI.grey);u.flex(line,t);
  }
  body.addView(line);u.gap(body,8);
 }
 void action(String text,Runnable run){
  TextView v=u.btn(text,run);v.setGravity(19);u.pad(v,15,14);v.setTextColor(accent);body.addView(v,-1,-2);u.gap(body,5);
 }
 void gestures(){
  heading("УПРАВЛЕНИЕ");
  toggle("swipe","Свайп для смены трека",true);
  toggle("double","Двойной тап по обложке",true);
  toggle("volume","Свайп для громкости",true);
  toggle("haptic","Тактильный отклик",true);
  note("Влево — следующий трек, вправо — предыдущий. Вверх и вниз — громкость. Двойной тап слева ставит на паузу или продолжает трек. Отключи его для мгновенного открытия плеера.");
  heading("ИСТОЧНИК МУЗЫКИ");
  String pref=p.getString("preferred","");String name="Автоматически";
  try{if(!pref.isEmpty())name=getPackageManager().getApplicationInfo(pref,0).loadLabel(getPackageManager()).toString();}catch(Exception ignored){}
  action(name+"    ›",()->picker("preferred"));
  note("Выбери YT Music, чтобы видео из YouTube не заменяли музыку. В этом режиме островок слушает только выбранный плеер.");
  action("Забыть последнюю песню",()->{Dock.clear(this);Toast.makeText(this,"История очищена",0).show();});
 }
 void appearance(){
  heading("ФОРМА");
  choice("style",new String[]{"Своя","Капсула","Контур"},0);
  slider("w","Ширина",100,230,124);slider("h","Высота",30,60,40);slider("y","Отступ сверху",0,160,0);
  if(p.getInt("style",0)!=1)slider("r","Скругление",0,32,14);
  slider("opacity","Непрозрачность",55,100,100);
  heading("АКЦЕНТ");
  LinearLayout colors=u.box(false);
  for(int color:new int[]{UI.mint,0xffa9afff,0xffff91b1,0xffffcb80,0xffffffff}){
   TextView a=u.btn("",()->{p.edit().putInt("accent",color).apply();Dock.refresh();draw();});u.bg(a,color,20);a.setTextColor(0xff111111);if(accent==color)a.setText("✓");u.flex(colors,a);u.gap(colors,5);
  }body.addView(colors);u.gap(body,15);
  if(Build.VERSION.SDK_INT>=31){
   toggle("blur","Размытие за панелью",false);
   if(!getWindowManager().isCrossWindowBlurEnabled())note("Системное размытие сейчас недоступно.");
  }
  heading("ВИДИМОСТЬ");
  toggle("youtube","YouTube · скрывать при повороте",true);
  if(Island.current==null)link("Включить спецвозможности QuickDock",false,new Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS));
  note("YouTube и ReVanced · вертикально островок виден, горизонтально скрыт. Правило важнее списка исключений. Если сборка не распозналась, выбери её ниже.");
  action("Добавить свою сборку YouTube    ›",()->picker("videoApps"));
  toggle("full","Скрывать в полном экране",false);
  toggle("land","Скрывать в альбомном режиме",false);
  String hidden=p.getString("hidden","");
  action("Скрывать в приложениях   ·   "+(hidden.isEmpty()?0:hidden.split(",").length)+"    ›",()->picker("hidden"));
  note("Для исключений включи спецвозможности QuickDock. Полный экран определяется по скрытию строки состояния, если система сообщает о нём.");
 }
 void reorder(){
  ArrayList<String> keys=new ArrayList<>(Arrays.asList(p.getString("apps","").split(",")));
  ScrollView scroll=new ScrollView(this);LinearLayout grid=u.box(true);scroll.addView(grid);u.pad(grid,10,12);
  Runnable render=new Runnable(){
   public void run(){
    grid.removeAllViews();LinearLayout row=null;
    for(int j=0;j<keys.size();j++){
     if(j%4==0){row=u.box(false);grid.addView(row);}
     int index=j;String k=keys.get(j);LinearLayout cell=u.box(true);cell.setGravity(17);u.pad(cell,2,9);
     String name=k;ImageView icon=new ImageView(Main.this);
     try{ApplicationInfo ai=getPackageManager().getApplicationInfo(k,0);icon.setImageDrawable(ai.loadIcon(getPackageManager()));name=ai.loadLabel(getPackageManager()).toString();}catch(Exception ignored){}
     cell.addView(icon,u.d(42),u.d(42));u.gap(cell,4);TextView title=u.label(name,11,-1);title.setSingleLine();title.setEllipsize(android.text.TextUtils.TruncateAt.END);cell.addView(title,-1,-2);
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
  new AlertDialog.Builder(this).setTitle("Удерживай и перетаскивай").setView(scroll).setPositiveButton("Сохранить",(d,i)->{p.edit().putString("apps",String.join(",",keys)).apply();draw();Dock.refresh();}).setNegativeButton("Отмена",null).show();
 }
 void draw(){
  accent=p.getInt("accent",UI.mint);
  body.removeAllViews();LinearLayout bar=u.box(false);bar.addView(u.label("QuickDock",30,-1));u.flex(bar,new Space(this));
  Switch sw=new Switch(this);sw.setContentDescription("Островок");sw.setChecked(p.getBoolean("on",true));sw.setOnCheckedChangeListener((v,b)->{p.edit().putBoolean("on",b).apply();reconnect(b);});bar.addView(sw);body.addView(bar);
  u.gap(body,16);
  boolean n=getSystemService(NotificationManager.class).isNotificationListenerAccessGranted(new ComponentName(this,Dock.class));
  boolean ok=n&&(Island.current!=null||Settings.canDrawOverlays(this));
  boolean open=expanded||!ok;
  statusButton=u.btn("",()->{expanded=!expanded;draw();});
  body.addView(statusButton,-1,-2);updateStatus();uiHandler.postDelayed(checkStatus,300);
  if(open){
   u.gap(body,6);
   action("Восстановить островок",()->{
    p.edit().putBoolean("on",true).putBoolean("full",false).putBoolean("land",false).apply();
    draw();reconnect(true);
   });
   note("Повторное подключение отключит скрытие в полном экране и при повороте. Если служба не подключилась, выключи и снова включи доступ QuickDock к уведомлениям.");
   link("Доступ к уведомлениям",n,new Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS));
   body.addView(u.label("Для показа островка достаточно одного из двух разрешений ниже.",14,UI.grey),-1,-2);u.gap(body,10);
   link("Спецвозможности · у камеры",Island.current!=null,new Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS));
   link("Поверх окон · запасной вариант",Settings.canDrawOverlays(this),new Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION,Uri.parse("package:"+getPackageName())));
   link("Батарея · параметры приложения",getSystemService(PowerManager.class).isIgnoringBatteryOptimizations(getPackageName()),new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS,Uri.parse("package:"+getPackageName())));
  }
  u.gap(body,10);choice(null,new String[]{"Панель","Жесты","Вид"},0);
  if(tab==1){gestures();return;}
  if(tab==2){appearance();return;}
  heading("ПРИЛОЖЕНИЯ");
  LinearLayout shortcuts=u.box(false);u.bg(shortcuts,UI.card,18);u.pad(shortcuts,14,12);
  int count=0;
  for(String k:p.getString("apps","").split(",")){
   if(k.isEmpty())continue;
   try{
    android.graphics.drawable.Drawable icon=getPackageManager().getApplicationIcon(k);
    if(count<4){ImageView im=new ImageView(this);im.setImageDrawable(icon);shortcuts.addView(im,u.d(30),u.d(30));u.gap(shortcuts,5);}
    count++;
   }catch(PackageManager.NameNotFoundException ignored){}
  }
  if(count>4)shortcuts.addView(u.label("+"+(count-4),13,UI.grey));
  u.flex(shortcuts,new Space(this));shortcuts.addView(u.label(count>0?"Изменить":"Выбрать приложения  +",15,accent));
  shortcuts.setOnClickListener(v->picker("apps"));body.addView(shortcuts,-1,-2);
  u.gap(body,6);if(count>1)action("Изменить порядок    ›",this::reorder);
  heading("ЗНАЧКОВ В РЯДУ");choice("cols",new String[]{"4","5","6"},4);
  toggle("labels","Подписи приложений",true);
  note("Два ряда на страницу. Листай приложения вбок. Удерживай островок для настроек.");
  heading("БЫСТРЫЕ ДЕЙСТВИЯ");
  toggle("quick","Wi-Fi, Bluetooth и калькулятор",false);
  if(p.getBoolean("quick",false)){
   toggle("torch","Добавить фонарик",false);
   note("Android может запросить доступ к камере для управления вспышкой. QuickDock не снимает фото и видео.");
  }
  u.gap(body,12);slider("timeout","Свернуть через",5,60,15);
 }
 void picker(String key){
  PackageManager pm=getPackageManager();Map<String,String> names=new HashMap<>();
  for(ResolveInfo r:pm.queryIntentActivities(new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER),0)){
   String k=r.activityInfo.packageName;if(!k.equals(getPackageName()))names.put(k,r.loadLabel(pm).toString());
  }
  ArrayList<String> keys=new ArrayList<>(names.keySet());keys.sort((a,b)->names.get(a).compareToIgnoreCase(names.get(b)));
  if(key.equals("preferred")){
   String[] options=new String[keys.size()+1];options[0]="Автоматически";
   for(int i=0;i<keys.size();i++)options[i+1]=names.get(keys.get(i));
   new AlertDialog.Builder(this).setTitle("Музыкальный плеер").setSingleChoiceItems(options,keys.indexOf(p.getString(key,""))+1,(dlg,i)->{
    String selected=i==0?"":keys.get(i-1);p.edit().putString(key,selected).apply();
    if(!selected.isEmpty()&&!selected.equals(p.getString("package","")))Dock.clear(this);
    if(Dock.live!=null)Dock.live.sync();
    Dock.refresh();draw();dlg.dismiss();
   }).setNegativeButton("Отмена",null).show();return;
  }
  LinkedHashSet<String> chosen=new LinkedHashSet<>(Arrays.asList(p.getString(key,"").split(",")));chosen.retainAll(keys);
  String[] labels=new String[keys.size()];boolean[] state=new boolean[keys.size()];
  for(int j=0;j<keys.size();j++){labels[j]=names.get(keys.get(j));state[j]=chosen.contains(keys.get(j));}
  new AlertDialog.Builder(this).setTitle(key.equals("hidden")?"Скрывать островок":key.equals("videoApps")?"Сборки YouTube":"В порядке выбора").setMultiChoiceItems(labels,state,(dlg,i,b)->{if(b)chosen.add(keys.get(i));else chosen.remove(keys.get(i));}).setPositiveButton("Готово",(dlg,i)->{p.edit().putString(key,String.join(",",chosen)).apply();Dock.refresh();draw();}).setNegativeButton("Отмена",null).show();
 }
}
