package dev.quickdock.island;
import android.content.*;
import android.graphics.*;
import android.graphics.drawable.*;
import android.view.*;
import android.widget.*;
class UI {
 static final int grey=0xffb7b6bd, card=0xff242426;
 boolean light;
 int paper,text,subtle,surface,primary;
 void palette(){
  light=c instanceof Main&&p.getBoolean("light",false);
  paper=light?0xfff2f5fc:0xff0c0c0d;
  surface=light?Color.WHITE:0xff19191b;
  text=light?0xff172653:0xfffafafa;
  subtle=light?0xff5d6987:grey;
  primary=light?0xff2158ef:Rules.DEFAULT_ACCENT;
 }
 int dockAccent(){
  int saved=p.getInt("accent",Rules.DEFAULT_ACCENT);
  int color=Rules.dockAccent(saved);
  if(saved!=color)p.edit().putInt("accent",color).apply();
  return color;
 }
 void tint(Switch sw){
  GradientDrawable track=new GradientDrawable();
  track.setSize(d(46),d(28));track.setCornerRadius(d(14));track.setColor(Color.WHITE);
  sw.setTrackDrawable(track);
  GradientDrawable thumb=new GradientDrawable(){
   public void draw(Canvas canvas){
    Rect b=getBounds();
    int save=canvas.save();
    canvas.scale(.76f,.76f,b.exactCenterX(),b.exactCenterY());
    super.draw(canvas);canvas.restoreToCount(save);
   }
  };
  thumb.setShape(GradientDrawable.OVAL);thumb.setSize(d(28),d(28));thumb.setColor(Color.WHITE);
  sw.setThumbDrawable(thumb);
  int[][] states={{android.R.attr.state_checked},{}};
  sw.setTrackTintList(new android.content.res.ColorStateList(states,new int[]{primary,light?0xffbac3d9:0xff48484c}));
  sw.setThumbTintList(android.content.res.ColorStateList.valueOf(Color.WHITE));
  sw.setSplitTrack(false);sw.setSwitchMinWidth(d(50));sw.setSwitchPadding(d(12));
 }
 final Context c;
 final SharedPreferences p;
 UI(Context c){this.c=c;p=c.getSharedPreferences("dock",0);
  if(!p.getBoolean("lowProfileV1",false)){
   p.edit().putInt("w",Rules.NOTCH_WIDTH).putInt("h",Rules.NOTCH_HEIGHT).putBoolean("lowProfileV1",true).apply();
  }
  palette();}
 int d(int n){return Math.round(c.getResources().getDisplayMetrics().density*n);}
 LinearLayout box(boolean vertical){
  LinearLayout b=new LinearLayout(c); b.setOrientation(vertical?1:0);b.setGravity(Gravity.CENTER_VERTICAL);return b;
 }
 void pad(View v,int x,int y){v.setPadding(d(x),d(y),d(x),d(y));}
 void bg(View v,int color,int r){GradientDrawable g=new GradientDrawable();g.setColor(color);g.setCornerRadius(d(r));v.setBackground(g);
  if(c instanceof Main&&color==surface&&light)v.setElevation(d(2));}
 TextView label(String t,int size,int color){
  TextView v=new TextView(c);v.setText(t);v.setTextSize(size);v.setTextColor(color);v.setGravity(17);
  v.setTypeface(Typeface.create(size<=13?"sans-serif":"sans-serif-medium",size>=26?Typeface.BOLD:Typeface.NORMAL));return v;
 }
 TextView btn(String t,Runnable r){
  TextView v=label(t,15,text);bg(v,surface,16);pad(v,12,10);v.setMinHeight(d(48));v.setOnClickListener(x->r.run());
  GradientDrawable mask=new GradientDrawable();mask.setColor(Color.WHITE);mask.setCornerRadius(d(16));
  v.setForeground(new RippleDrawable(android.content.res.ColorStateList.valueOf(light?0x222158ef:0x25ffffff),null,mask));
  return v;
 }
 void flex(LinearLayout b,View v){b.addView(v,new LinearLayout.LayoutParams(0,-2,1));}
 void gap(LinearLayout b,int n){b.addView(new Space(c),d(n),d(n));}
}
