package dev.quickdock.island;
import android.content.Context;
import android.graphics.*;
import android.view.View;

final class Glyph extends View {
 static final int GRID=2,PAUSE=3,SUN=4,MOON=5;
 private final Paint ink=new Paint(Paint.ANTI_ALIAS_FLAG);
 private final int kind;
 Glyph(Context c,int kind,int color){
  super(c);this.kind=kind;ink.setColor(color);
 }
 @Override protected void onDraw(Canvas c){
  float size=Math.min(getWidth(),getHeight());
  if(kind!=GRID)size=Math.min(size,getResources().getDisplayMetrics().density*26);
  c.translate((getWidth()-size)/2,(getHeight()-size)/2);
  c.scale(size/24f,size/24f);
  if(kind==SUN){
   ink.setStyle(Paint.Style.STROKE);ink.setStrokeWidth(1.65f);ink.setStrokeCap(Paint.Cap.ROUND);
   c.drawCircle(12,12,4,ink);
   for(int i=0;i<8;i++){c.drawLine(12,3,12,4.7f,ink);c.rotate(45,12,12);}
  }else if(kind==MOON){
   Path moon=new Path();moon.moveTo(10,4);
   moon.cubicTo(0,7,4,23,15,20);moon.quadTo(19,19,20,15);
   moon.cubicTo(13,18,6,10,10,4);moon.close();
   ink.setStyle(Paint.Style.STROKE);ink.setStrokeWidth(1.6f);ink.setStrokeJoin(Paint.Join.ROUND);
   c.drawPath(moon,ink);
  }else if(kind==GRID){
   for(int y=1;y<=14;y+=13)for(int x=1;x<=14;x+=13)
    c.drawRoundRect(x,y,x+9,y+9,2.7f,2.7f,ink);
  }else if(kind==PAUSE){
   c.drawRoundRect(5,4,10,20,1.5f,1.5f,ink);
   c.drawRoundRect(14,4,19,20,1.5f,1.5f,ink);
  }else{
   if(kind<0)c.scale(-1,1,12,12);
   Path path=new Path();
   path.moveTo(kind==0?6:4,4);path.lineTo(kind==0?20:16,12);
   path.lineTo(kind==0?6:4,20);path.close();c.drawPath(path,ink);
   if(kind!=0)c.drawRoundRect(17,4,20,20,1,1,ink);
  }
 }
}
