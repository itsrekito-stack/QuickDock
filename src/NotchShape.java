package dev.quickdock.island;
import android.graphics.*;
import android.graphics.drawable.Drawable;

// QuickDock's own tapered, edge-attached silhouette. No floating top corners.
final class NotchShape extends Drawable {
 private final Paint ink=new Paint(Paint.ANTI_ALIAS_FLAG);
 private final float density,neck;
 private final boolean expanded;
 private final Path path=new Path();
 NotchShape(float density,boolean expanded,float neck){
  this.density=density;this.expanded=expanded;this.neck=neck;ink.setColor(Color.BLACK);
 }
 static void outline(Path p,float w,float h,float unit,boolean expanded,float neck){
  p.reset();
  if(w<=0||h<=0)return;
  float inset=Math.min(w*.17f,17*unit);
  float lower=Math.min(13*unit,h*.29f);
  if(!expanded){
   float shoulder=Math.min(h*.50f,20*unit);
   p.moveTo(0,0);p.lineTo(w,0);
   p.cubicTo(w-inset*.40f,0,w-inset*.65f,shoulder*.48f,w-inset,shoulder);
   p.lineTo(w-inset,h-lower);
   p.quadTo(w-inset,h,w-inset-lower,h);
   p.lineTo(inset+lower,h);
   p.quadTo(inset,h,inset,h-lower);
   p.lineTo(inset,shoulder);
   p.cubicTo(inset*.65f,shoulder*.48f,inset*.40f,0,0,0);
  }else{
   float side=Math.max(0,(w-Math.min(w,neck))/2);
   float shoulder=Math.min(h*.38f,43*unit);
   p.moveTo(side,0);p.lineTo(w-side,0);
   p.cubicTo(w-side*.7f,shoulder*.50f,w,shoulder*.46f,w,shoulder);
   p.lineTo(w,h-lower);p.quadTo(w,h,w-lower,h);p.lineTo(lower,h);
   p.quadTo(0,h,0,h-lower);p.lineTo(0,shoulder);
   p.cubicTo(0,shoulder*.46f,side*.7f,shoulder*.50f,side,0);
  }
  p.close();
 }
 @Override public void draw(Canvas canvas){
  Rect r=getBounds();outline(path,r.width(),r.height(),density,expanded,neck);
  int save=canvas.save();canvas.translate(r.left,r.top);canvas.drawPath(path,ink);canvas.restoreToCount(save);
 }
 @Override public void setAlpha(int alpha){ink.setAlpha(alpha);invalidateSelf();}
 @Override public void setColorFilter(ColorFilter filter){ink.setColorFilter(filter);invalidateSelf();}
 @Override public int getOpacity(){return PixelFormat.TRANSLUCENT;}
}
