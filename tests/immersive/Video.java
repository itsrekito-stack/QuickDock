package dev.quickdock.test.youtube;

import android.app.Activity;
import android.os.Bundle;
import android.view.WindowInsets;
import android.view.WindowInsetsController;
import android.widget.Button;

// Exercises changes inside a single foreground activity, without a media session.
public class Video extends Activity {
 private boolean full;
 @Override public void onCreate(Bundle state){
  super.onCreate(state);
  Button surface=new Button(this);
  setContentView(surface);
  surface.setText("Inline video");
  surface.setOnClickListener(v->{
   WindowInsetsController controller=getWindow().getInsetsController();
   controller.setSystemBarsBehavior(WindowInsetsController.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE);
   full=!full;
   if(full)controller.hide(WindowInsets.Type.systemBars());
   else controller.show(WindowInsets.Type.systemBars());
   surface.setText(full?"Full screen":"Inline video");
  });
 }
}
