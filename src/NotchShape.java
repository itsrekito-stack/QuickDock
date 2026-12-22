package dev.quickdock.island;
import android.graphics.*;
import android.graphics.drawable.Drawable;

// Low-profile tapered silhouette. A single continuous cubic on each side
// joins both horizontal edges tangentially; there is no vertical shoulder.
final class NotchShape extends Drawable {
 private final Paint ink=new Paint(Paint.ANTI_ALIAS_FLAG);
 private final float density;
 private final Path path=new Path();
 NotchShape(float density){this.density=density;ink.setColor(Color.BLACK);}
 static void outline(Path p,float w,float h,float unit){
  p.reset();
  if(w<=0||h<=0)return;
  float shoulder=Math.min(w*.16f,20*unit);
  p.moveTo(0,0);p.lineTo(w,0);
  p.cubicTo(w-shoulder*.32f,0,w-shoulder*.30f,h,w-shoulder,h);
  p.lineTo(shoulder,h);
  p.cubicTo(shoulder*.30f,h,shoulder*.32f,0,0,0);
  p.close();
 }
 @Override public void draw(Canvas canvas){
  Rect r=getBounds();outline(path,r.width(),r.height(),density);
  int save=canvas.save();canvas.translate(r.left,r.top);canvas.drawPath(path,ink);canvas.restoreToCount(save);
 }
 @Override public void setAlpha(int alpha){ink.setAlpha(alpha);invalidateSelf();}
 @Override public void setColorFilter(ColorFilter filter){ink.setColorFilter(filter);invalidateSelf();}
 @Override public int getOpacity(){return PixelFormat.TRANSLUCENT;}
}
