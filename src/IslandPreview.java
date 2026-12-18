package dev.quickdock.island;

import android.content.Context;
import android.graphics.*;
import android.view.View;

// Draw the same proportions as the live window, scaled down on narrow phones.
final class IslandPreview extends View {
 private final UI ui;
 private final Paint ink=new Paint(Paint.ANTI_ALIAS_FLAG);
 IslandPreview(Context context,UI ui){
  super(context);this.ui=ui;
  setContentDescription("Предпросмотр островка. Открыть настройки вида");
 }
 @Override protected void onDraw(Canvas c){
  float cx=getWidth()/2f,cy=getHeight()/2f;
  int color=ui.p.getInt("accent",UI.orange);
  int glow=ui.light?ui.primary:color;
  ink.setShader(new RadialGradient(cx,cy,getWidth()*.48f,
    new int[]{(ui.light?0x46000000:0x66000000)|(glow&0xffffff),glow&0xffffff},null,Shader.TileMode.CLAMP));
  c.drawPaint(ink);ink.setShader(null);
  c.translate(cx,cy);
  float unit=Math.min(getWidth()/285f, getHeight()/82f);
  c.scale(unit,unit);
  ink.setStyle(Paint.Style.STROKE);ink.setStrokeWidth(.8f);
  for(int i=0;i<4;i++){
   ink.setColor(((55-i*11)<<24)|(glow&0xffffff));
   c.save();c.rotate(-9);
   c.drawOval(-106-i*20,-28-i*6,106+i*20,28+i*6,ink);c.restore();
  }
  float w=ui.p.getInt("w",124),h=ui.p.getInt("h",40);
  int style=ui.p.getInt("style",0);
  float r=style==1?h/2:ui.p.getInt("r",14);
  c.scale(1.16f,1.16f);
  ink.setStyle(Paint.Style.FILL);ink.setColor(Color.BLACK);
  ink.setAlpha(ui.p.getInt("opacity",100)*255/100);
  c.drawRoundRect(-w/2,-h/2,w/2,h/2,r,r,ink);
  ink.setStyle(Paint.Style.STROKE);ink.setColor(style==2?color:0x35ffffff);
  c.drawRoundRect(-w/2,-h/2,w/2,h/2,r,r,ink);
  ink.setStyle(Paint.Style.FILL);ink.setColor(0xff19191b);c.drawCircle(0,0,6,ink);
  ink.setColor(0xff070709);c.drawCircle(0,0,4.7f,ink);
  float x=w/2-21;
  ink.setColor(color);
  for(int i=0;i<4;i++){
   float dx=x-8+(i%2)*9,dy=-8+(i/2)*9;
   c.drawRoundRect(dx,dy,dx+7,dy+7,2,2,ink);
  }
  c.translate(-x,0);
  for(int i=0;i<12;i++){
   ink.setColor(Color.rgb(255,97+i*10,33+i*3));
   c.drawRoundRect(-1,-(i%3==0?11:9),1,-3,1,1,ink);c.rotate(30);
  }
 }
}
