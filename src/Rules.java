package dev.quickdock.island;
final class Rules {
 static final int DEFAULT_ACCENT=0xff89b6ff;
 static int dockAccent(int saved){
  // Convert the two retired orange swatches for existing installations.
  return saved==0xffff892f||saved==0xffffcb80?DEFAULT_ACCENT:saved;
 }
 static boolean youtube(String key,String label){
  String k=key.toLowerCase(java.util.Locale.ROOT);
  String name=label.toLowerCase(java.util.Locale.ROOT).replaceAll("[^a-z0-9]","");
  if(k.contains("music")||k.contains("ytm.")||name.contains("music")||
     k.contains("studio")||name.contains("studio")||k.contains("kids")||name.contains("kids"))return false;
  return k.endsWith(".youtube")||k.endsWith(".youtube.rvx")||k.endsWith(".youtube.revanced")||
   k.equals("com.vanced.android.youtube")||k.equals("app.rvx.android.youtube")||
   name.equals("youtube")||name.equals("rvx")||name.startsWith("youtuberevanced")||
   name.startsWith("youtubevanced")||name.startsWith("youtubervx")||
   name.startsWith("ytrevanced")||name.startsWith("ytvanced")||name.startsWith("ytrvx")||
   name.startsWith("revancedyoutube")||name.startsWith("rvxyoutube");
 }
 static boolean hasOverlayAccess(boolean accessibility,boolean drawOverlays){return accessibility||drawOverlays;}
 static final int NOTCH_WIDTH=166,NOTCH_HEIGHT=26,NOTCH_MIN_HEIGHT=18,NOTCH_MAX_HEIGHT=64;
 static int notchHeight(int saved){return Math.max(NOTCH_MIN_HEIGHT,Math.min(NOTCH_MAX_HEIGHT,saved));}
 static int notchWidth(int saved,boolean active){
  int base=Math.max(138,Math.min(210,saved));
  return active?Math.min(248,base+34):base;
 }
 static int panelWidth(int screen){return Math.max(1,Math.min(350,Math.round(screen*.89f)));}
 static int pageCount(int count,int per){return Math.max(1,(count+per-1)/per);}
 static int pageIndex(int current,int delta,int pages){return Math.max(0,Math.min(pages-1,current+delta));}
 static int score(String key,String preferred,String last,boolean active){
  if(!preferred.isEmpty()&&!preferred.equals(key))return -1;
  return (active?8:0)+(key.equals(last)?4:0)+(key.equals("com.google.android.apps.youtube.music")?2:0);
 }
 // In portrait, a visible navigation bar protects the feed on devices
 // that report a hidden status bar for the camera overlay itself.
 static boolean immersive(boolean statusHidden,boolean navHidden,boolean landscape){
  return statusHidden&&(navHidden||landscape);
 }
 static boolean visibilityRule(boolean video,boolean landscape,boolean fullEnabled,boolean fullscreen,boolean blocked,boolean hideLandscape,int videoMode){
  // YouTube overrides generic filters, including legacy app exclusions.
  if(video)return videoMode==1?landscape:videoMode==0&&fullscreen;
  return hide(fullEnabled,fullscreen,blocked,hideLandscape,landscape);
 }
 static boolean hide(boolean fullEnabled,boolean fullscreen,boolean blocked,boolean hideLandscape,boolean landscape){
  return (fullEnabled&&fullscreen)||blocked||(hideLandscape&&landscape);
 }
 static boolean horizontal(float x,float y,int threshold){return Math.abs(x)>threshold&&Math.abs(x)>Math.abs(y)*1.3f;}
}
