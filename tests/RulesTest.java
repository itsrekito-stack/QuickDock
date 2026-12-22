package dev.quickdock.island;
public class RulesTest {
 public static void main(String[] args){
  assert Rules.notchWidth(Rules.NOTCH_WIDTH,false)==166;
  assert Rules.notchWidth(Rules.NOTCH_WIDTH,true)==200;
  assert Rules.notchWidth(210,true)==244;
  assert Rules.notchWidth(-1,false)==138;
  assert Rules.notchHeight(96)==64;
  assert Rules.notchHeight(10)==18;
  assert Rules.notchHeight(Rules.NOTCH_HEIGHT)==26;
  for(int h=Rules.NOTCH_MIN_HEIGHT;h<=Rules.NOTCH_MAX_HEIGHT;h++){
   assert Rules.notchHeight(h)==h : "The slider must preserve every selected height";
   assert Math.min(16,h-6)>0 && Math.min(16,h-6)<=h;
  }
  assert Rules.panelWidth(384)==342;
  assert Rules.panelWidth(600)==350;
  assert Rules.NOTCH_HEIGHT*6<Rules.NOTCH_WIDTH;
  assert !Rules.hasOverlayAccess(false,false);
  assert Rules.hasOverlayAccess(true,false);
  assert Rules.hasOverlayAccess(false,true);
  assert Rules.hasOverlayAccess(true,true);
  assert Rules.dockAccent(0xffff892f)==Rules.DEFAULT_ACCENT;
  assert Rules.dockAccent(0xffffcb80)==Rules.DEFAULT_ACCENT;
  for(int color:new int[]{Rules.DEFAULT_ACCENT,0xff94f5d6,0xffc7b5ff,0xffff91b1,0xffc8ceda,0xffffffff})assert Rules.dockAccent(color)==color;
  System.out.println("OK: legacy orange accent migration");
  for(int n=0;n<501;n++)for(int size:new int[]{4,5,6,8,10,12}){
   int pages=Rules.pageCount(n,size);
   assert pages>=1&&pages*size>=n&&(n==0||(pages-1)*size<n);
   assert Rules.pageIndex(0,-1,pages)==0;
   assert Rules.pageIndex(pages-1,1,pages)==pages-1;
   assert Rules.pageIndex(999,0,pages)==pages-1;
  }
  assert Rules.score("video","music","video",true)<0;
  assert Rules.score("music","music","video",false)>=0;
  assert Rules.score("video","","music",true)>Rules.score("music","","music",false);
  assert Rules.horizontal(-35,3,26)&&Rules.horizontal(35,3,26);
  assert !Rules.horizontal(4,30,26)&&!Rules.horizontal(-12,2,26);
  assert Rules.hide(true,true,false,false,false);
  assert !Rules.hide(false,true,false,false,true);
  assert Rules.hide(false,false,true,false,false);
  assert Rules.hide(false,false,false,true,true);
  for(boolean landscape:new boolean[]{false,true}){
   assert !Rules.immersive(false,false,landscape);
   assert !Rules.immersive(false,true,landscape);
   assert Rules.immersive(true,true,landscape);
   assert Rules.immersive(true,false,landscape)==landscape;
  }
  for(int bits=0;bits<16;bits++){
   boolean auto=(bits&1)!=0, bars=(bits&2)!=0, excluded=(bits&4)!=0, rotate=(bits&8)!=0;
   for(boolean landscape:new boolean[]{false,true}){
    for(int mode=0;mode<3;mode++){
     assert Rules.visibilityRule(true,landscape,auto,bars,excluded,rotate,mode)==(mode==0?bars:mode==1&&landscape);
     assert Rules.visibilityRule(false,landscape,auto,bars,excluded,rotate,mode)==Rules.hide(auto,bars,excluded,rotate,landscape);
    }
   }
  }
  System.out.println("OK: YouTube modes, orientation, insets, exclusions, global filters");
  for(String pkg:new String[]{"com.google.android.youtube","app.revanced.android.youtube","app.rvx.android.youtube","com.vanced.android.youtube","app.morphe.android.youtube"})
   assert Rules.youtube(pkg,"");
  for(String name:new String[]{"YouTube ReVanced","YT ReVanced Extended","RVX","YouTube","YouTube Vanced"})
   assert Rules.youtube("custom.client",name);
  for(String name:new String[]{"YT Music ReVanced","YouTube Music","YouTube Studio","YouTube Kids","Gmail","Telegram","QuickDock"})
   assert !Rules.youtube("custom.client",name);
  assert !Rules.youtube("app.revanced.android.apps.youtube.music","RVX");
  assert !Rules.youtube("com.google.android.youtube","YouTube Music");
  System.out.println("OK: YouTube client detection and exclusions");
  System.out.println("OK: pages, player filtering, gesture directions, visibility");
 }
}
