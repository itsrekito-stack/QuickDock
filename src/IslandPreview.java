package dev.quickdock.island;
import android.content.Context;
import android.graphics.*;
import android.view.View;
// Idle preview uses exactly the same path as the real overlay.
final class IslandPreview extends View {
 private final UI ui;
 private final Paint ink=new Paint(Paint.ANTI_ALIAS_FLAG);
 private final Path notch=new Path();
 IslandPreview(Context context,UI ui){super(context);this.ui=ui;setContentDescription("Предпросмотр островка. Открыть настройки вида");}
 @Override protected void onDraw(Canvas c){
  float w=getWidth(),h=getHeight(),unit=Math.min(w/390f,h/88f);
  if(unit<=0)return;
  float screen=368*unit,left=(w-screen)/2,top=10*unit;
  ink.setShader(new LinearGradient(left,top,left+screen,top+h,new int[]{0xff334875,0xff121c34},null,Shader.TileMode.CLAMP));
  c.drawRoundRect(left,top,left+screen,h+22*unit,17*unit,17*unit,ink);
  ink.setShader(null);
  float nw=Rules.notchWidth(ui.p.getInt("w",Rules.NOTCH_WIDTH),false)*unit;
  float nh=Rules.notchHeight(ui.p.getInt("h",Rules.NOTCH_HEIGHT))*unit;
  c.save();c.translate((w-nw)/2,top);
  NotchShape.outline(notch,nw,nh,unit);ink.setColor(Color.BLACK);c.drawPath(notch,ink);c.restore();
 }
}
