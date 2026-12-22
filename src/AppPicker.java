package dev.quickdock.island;

import android.app.Dialog;
import android.content.*;
import android.content.pm.*;
import android.graphics.Color;
import android.graphics.drawable.Drawable;
import android.text.*;
import android.util.LruCache;
import android.view.*;
import android.widget.*;
import java.util.*;

final class AppPicker {
 private final Main host;
 private final UI ui;
 private final String key;
 private final boolean single;
 private final Map<String,String> names=new HashMap<>();
 private final ArrayList<String> all=new ArrayList<>(), shown=new ArrayList<>();
 private final LinkedHashSet<String> selected=new LinkedHashSet<>();
 private final LruCache<String,Drawable> icons=new LruCache<>(32);
 private final Dialog dialog;
 private TextView save;

 AppPicker(Main host,String key){
  this.host=host;this.key=key;ui=host.u;single=key.equals("preferred");
  dialog=new Dialog(host);
  dialog.requestWindowFeature(Window.FEATURE_NO_TITLE);
  PackageManager pm=host.getPackageManager();
  Intent launcher=new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER);
  for(ResolveInfo item:pm.queryIntentActivities(launcher,0)){
   String id=item.activityInfo.packageName;
   if(!id.equals(host.getPackageName()))names.put(id,item.loadLabel(pm).toString());
  }
  selected.addAll(Arrays.asList(ui.p.getString(key,"").split(",")));
  selected.retainAll(names.keySet());
  all.addAll(names.keySet());
  all.sort((a,b)->names.get(a).compareToIgnoreCase(names.get(b)));
  if(single){
   names.put("","Автоматически");all.add(0,"");
   if(selected.isEmpty())selected.add("");
  }
  shown.addAll(all);
 }
 private void commit(){
  String value=String.join(",",selected);
  ui.p.edit().putString(key,value).apply();
  if(single){
   if(!value.isEmpty()&&!value.equals(ui.p.getString("package","")))DockOverlay.clear(host);
   if(DockOverlay.live!=null)DockOverlay.live.sync();
  }
  DockOverlay.refresh();dialog.dismiss();host.draw();
 }
 private void count(){
  save.setText(single?"Готово":"Готово  ·  "+selected.size());
 }
 void show(){
  LinearLayout box=ui.box(true);ui.bg(box,ui.paper,26);ui.pad(box,16,16);
  String title=single?"Плеер":key.equals("hidden")?"Скрывать в приложениях":key.equals("videoApps")?"Сборки YouTube":"Приложения";
  TextView heading=ui.label(title,21,ui.text);heading.setGravity(Gravity.START);
  box.addView(heading,-1,-2);ui.gap(box,14);
  EditText search=new EditText(host);search.setSingleLine();search.setTextSize(15);
  search.setHint("Поиск по названию");search.setHintTextColor(ui.subtle);
  search.setTextColor(ui.text);ui.bg(search,ui.surface,18);ui.pad(search,15,8);
  box.addView(search,-1,ui.d(48));ui.gap(box,8);
  ListView list=new ListView(host);list.setDivider(null);
  Rows rows=new Rows();list.setAdapter(rows);
  list.setOnItemClickListener((parent,v,i,id)->{
   String item=shown.get(i);
   if(single)selected.clear();
   if(!selected.remove(item))selected.add(item);
   rows.notifyDataSetChanged();count();
  });
  TextView empty=ui.label("Ничего не найдено",15,ui.subtle);
  list.setEmptyView(empty);
  box.addView(list,new LinearLayout.LayoutParams(-1,0,1));
  box.addView(empty,new LinearLayout.LayoutParams(-1,0,1));
  search.addTextChangedListener(new TextWatcher(){
   public void beforeTextChanged(CharSequence s,int start,int count,int after){}
   public void onTextChanged(CharSequence s,int start,int before,int count){}
   public void afterTextChanged(Editable s){
    String query=s.toString().trim().toLowerCase(Locale.ROOT);
    shown.clear();
    for(String id:all)if(names.get(id).toLowerCase(Locale.ROOT).contains(query)||id.contains(query))shown.add(id);
    rows.notifyDataSetChanged();list.setSelection(0);
   }
  });
  LinearLayout footer=ui.box(false);ui.gap(box,10);
  ui.flex(footer,ui.btn("Отмена",dialog::dismiss));ui.gap(footer,8);
  save=ui.btn("",this::commit);count();ui.bg(save,ui.primary,16);
  save.setTextColor(ui.light?Color.WHITE:Color.BLACK);ui.flex(footer,save);
  box.addView(footer,-1,-2);dialog.setContentView(box);
  Window window=dialog.getWindow();
  window.setBackgroundDrawableResource(android.R.color.transparent);
  window.setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE|WindowManager.LayoutParams.SOFT_INPUT_STATE_ALWAYS_HIDDEN);
  android.graphics.Rect bounds=host.getWindowManager().getCurrentWindowMetrics().getBounds();
  window.setLayout(Math.min(ui.d(490),bounds.width()-ui.d(24)),(int)(bounds.height()*.82f));
  dialog.show();
 }
 private final class Rows extends BaseAdapter {
  public int getCount(){return shown.size();}
  public String getItem(int i){return shown.get(i);}
  public long getItemId(int i){return i;}
  public View getView(int i,View recycled,ViewGroup parent){
   LinearLayout row=(LinearLayout)recycled;
   if(row==null){
    row=ui.box(false);ui.pad(row,6,9);
    row.addView(new ImageView(host),ui.d(36),ui.d(36));
    TextView title=ui.label("",15,ui.text);title.setGravity(Gravity.START|Gravity.CENTER_VERTICAL);
    title.setMaxLines(2);title.setEllipsize(TextUtils.TruncateAt.END);ui.pad(title,12,0);ui.flex(row,title);
    row.addView(ui.label("",14,ui.text),ui.d(30),ui.d(30));
   }
   String id=getItem(i);
   Drawable icon=icons.get(id);
   if(icon==null&&!id.isEmpty())try{
    icon=host.getPackageManager().getApplicationIcon(id);icons.put(id,icon);
   }catch(PackageManager.NameNotFoundException ignored){}
   ((ImageView)row.getChildAt(0)).setImageDrawable(icon);
   ((TextView)row.getChildAt(1)).setText(names.get(id));
   boolean active=selected.contains(id);
   TextView mark=(TextView)row.getChildAt(2);
   mark.setText(active?(single?"✓":String.valueOf(new ArrayList<>(selected).indexOf(id)+1)):"");
   mark.setTextColor(ui.light?Color.WHITE:Color.BLACK);
   ui.bg(mark,active?ui.primary:ui.surface,15);
   row.setContentDescription(names.get(id)+(active?", выбрано":""));
   return row;
  }
 }
}
