package dev.quickdock.island;
import android.content.*;
import android.graphics.*;
import android.graphics.drawable.*;
import android.view.*;
import android.widget.*;
class UI {
 static final int mint=0xff94f5d6, grey=0xffa4acbc, card=0xff1a1e27;
 final Context c;
 final SharedPreferences p;
 UI(Context c){this.c=c;p=c.getSharedPreferences("dock",0);}
 int d(int n){return Math.round(c.getResources().getDisplayMetrics().density*n);}
 LinearLayout box(boolean vertical){
  LinearLayout b=new LinearLayout(c); b.setOrientation(vertical?1:0);b.setGravity(Gravity.CENTER_VERTICAL);return b;
 }
 void pad(View v,int x,int y){v.setPadding(d(x),d(y),d(x),d(y));}
 void bg(View v,int color,int r){GradientDrawable g=new GradientDrawable();g.setColor(color);g.setCornerRadius(d(r));v.setBackground(g);}
 TextView label(String t,int size,int color){
  TextView v=new TextView(c);v.setText(t);v.setTextSize(size);v.setTextColor(color);v.setGravity(17);v.setTypeface(Typeface.create("sans-serif-medium",0));return v;
 }
 TextView btn(String t,Runnable r){
  TextView v=label(t,15,Color.WHITE);bg(v,card,18);pad(v,12,10);v.setMinHeight(d(46));v.setOnClickListener(x->r.run());return v;
 }
 void flex(LinearLayout b,View v){b.addView(v,new LinearLayout.LayoutParams(0,-2,1));}
 void gap(LinearLayout b,int n){b.addView(new Space(c),d(n),d(n));}
}
