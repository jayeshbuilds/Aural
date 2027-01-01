package app.aural.buds;
import android.app.*;
import android.media.*;
import android.content.*;
import android.os.*;
import android.webkit.*;
import android.net.Uri;
import android.view.*;
import android.graphics.Color;
import org.json.*;
import java.util.*;
public class Main extends Activity {
 WebView web;ValueCallback<Uri[]> pending;boolean loaded;
 int[] previewLevels;
 boolean checking;
 int failures;
 Runnable poll=()->{if(Link.screen==this&&loaded&&allowed()&&!checking){checking=true;Link.run(this,"read",null,false,null);}};
 void reconnecting(){if(loaded)web.evaluateJavascript("linkRetry()",null);}
 boolean allowed(){return checkSelfPermission("android.permission.BLUETOOTH_CONNECT")==0;}
 public void onCreate(Bundle b){
  super.onCreate(b);web=new WebView(this);web.setBackgroundColor(Color.BLACK);

  android.widget.FrameLayout root=new android.widget.FrameLayout(this);
  root.setBackgroundColor(Color.BLACK);root.addView(web);root.setOnApplyWindowInsetsListener((v,w)->{android.graphics.Insets x=w.getInsets(WindowInsets.Type.systemBars()|WindowInsets.Type.displayCutout());v.setPadding(x.left,x.top,x.right,x.bottom);return WindowInsets.CONSUMED;});setContentView(root);
  WebSettings settings=web.getSettings();settings.setJavaScriptEnabled(true);settings.setDomStorageEnabled(true);settings.setBlockNetworkLoads(true);settings.setAllowContentAccess(true);
  web.addJavascriptInterface(new Bridge(),"Phone");
  web.setWebViewClient(new WebViewClient(){
   public boolean shouldOverrideUrlLoading(WebView w,WebResourceRequest r){return true;}
   public void onPageFinished(WebView w,String url){loaded=true;wiredChanged();refresh();}
  });
  web.setWebChromeClient(new WebChromeClient(){
   public boolean onShowFileChooser(WebView view,ValueCallback<Uri[]> callback,FileChooserParams params){
    if(pending!=null)pending.onReceiveValue(null);pending=callback;
    try{startActivityForResult(new Intent(Intent.ACTION_OPEN_DOCUMENT).setType("audio/*").addCategory(Intent.CATEGORY_OPENABLE),7);}catch(Exception e){pending.onReceiveValue(null);pending=null;}return true;
   }
  });
  getSystemService(AudioManager.class).registerAudioDeviceCallback(routes,Link.ui);
  web.loadUrl("file:///android_asset/index.html");
 }
 protected void onActivityResult(int request,int result,Intent i){
  if(request==7&&pending!=null){Uri uri=result==RESULT_OK&&i!=null?i.getData():null;
   pending.onReceiveValue(uri!=null&&"content".equals(uri.getScheme())?new Uri[]{uri}:null);pending=null;}
 }
 void refresh(){Link.ui.removeCallbacks(poll);if(loaded&&Link.screen==this){if(allowed())poll.run();else update(null,"Allow Nearby devices to connect",0);}}
 protected void onStart(){super.onStart();Popup.hide();Link.attach(this);syncMix();checking=false;refresh();}
 protected void onStop(){if(loaded)web.evaluateJavascript("if(typeof cancelPending==='function')cancelPending()",null);super.onStop();Link.ui.removeCallbacks(poll);Link.detach(this);}
 final AudioDeviceCallback routes=new AudioDeviceCallback(){
  public void onAudioDevicesAdded(AudioDeviceInfo[] devices){wiredChanged();}
  public void onAudioDevicesRemoved(AudioDeviceInfo[] devices){wiredChanged();}
 };
 void wiredChanged(){
  if(!loaded)return;
  int route=JackService.route(this);
  web.evaluateJavascript("window.wiredStatus?.("+(route!=0)+","+(route==2)+")",null);
  if("app.aural.buds.WIRED".equals(getIntent().getAction())){
   getIntent().setAction(null);web.evaluateJavascript("openWired()",null);
  }
 }
 protected void onNewIntent(Intent i){super.onNewIntent(i);setIntent(i);wiredChanged();}
 boolean pendingJack;
 void syncMix(){
  String data=JackService.prefs(this).getString("mix","");
  if(loaded&&!data.isEmpty())web.evaluateJavascript("window.widgetMix?.("+JSONObject.quote(data)+")",null);
 }
 void refreshJack(){
  if(loaded)web.evaluateJavascript("window.refreshJack?.()",null);
 }
 void monitor(boolean enable){
  Intent service=new Intent(this,JackService.class);
  JackService.prefs(this).edit().putBoolean("enabled",enable).apply();
  if(enable){
   try{startForegroundService(service);}
   catch(RuntimeException e){
    JackService.prefs(this).edit().putBoolean("enabled",false).apply();
    web.evaluateJavascript("toast('Could not start wired pop-up')",null);
   }
  }else{stopService(service);Popup.hideJack();}
  refreshJack();
 }
 protected void onDestroy(){loaded=false;getSystemService(AudioManager.class).unregisterAudioDeviceCallback(routes);web.destroy();PlayerEq.setLocal(false);super.onDestroy();}
 public void onBackPressed(){web.evaluateJavascript("back()",v->{if(!"true".equals(v))finish();});}
 public void onRequestPermissionsResult(int n,String[] p,int[] results){refresh();}
 void update(int[] s,String message,int ticket){
  if(!loaded)return;
  if(ticket==0)checking=false;
  if(ticket>=0){
  if(s!=null)failures=0;else failures=Math.min(failures+1,4);
  Link.ui.removeCallbacks(poll);
  if(allowed())Link.ui.postDelayed(poll,s==null?(1500L<<failures):15000);
  }
  previewLevels=s==null?null:Arrays.copyOf(s,4);
  String data="null";
  if(s!=null){
   int[] copy=Arrays.copyOf(s,79);Arrays.fill(copy,16,32,0);
   data=Arrays.toString(copy);
  }
  web.evaluateJavascript("receive("+data+","+JSONObject.quote(message==null?"Reconnect":message)+","+ticket+")",null);
 }
 protected void onResume(){super.onResume();if(loaded)web.evaluateJavascript("window.renderTarget?.()",null);
  boolean overlay=android.provider.Settings.canDrawOverlays(this);
  if(pendingJack){
   pendingJack=false;
   if(overlay)monitor(true);
   else web.evaluateJavascript("toast('Allow display over other apps to enable wired pop-ups')",null);
  }else if(JackService.enabled(this)&&!JackService.running)monitor(true);
  else if(!overlay&&JackService.running)monitor(false);
  refreshJack();if(loaded)web.evaluateJavascript("if(view==='settings')render()",null);}
 final class Bridge {
  @JavascriptInterface public void playerMode(int mode){runOnUiThread(()->PlayerEq.select(Main.this,mode));}
  @JavascriptInterface public void localPlaying(boolean playing){runOnUiThread(()->PlayerEq.setLocal(playing));}
  @JavascriptInterface public String wiredMix(){return JackService.prefs(Main.this).getString("mix","");}
  @JavascriptInterface public void playerCurve(String levels,int pan,int width,int depth){
   if(pan< -100||pan>100||width<50||width>170||depth<0||depth>100)return;
   try{int[] parsed=EqCurve.parse(levels);runOnUiThread(()->{
    PlayerEq.setCurve(parsed,pan,depth);
    SoundWidget.save(Main.this,levels,pan,width,depth);
   });}catch(IllegalArgumentException ignored){}
  }
  @JavascriptInterface public int eqTarget(){return PlayerEq.mode;}
  @JavascriptInterface public String eqStatus(){return PlayerEq.status;}
  @JavascriptInterface public boolean jackEnabled(){return JackService.enabled(Main.this);}
  @JavascriptInterface public void saveJack(String name){
   if(name!=null&&name.matches("Flat|Clarity|More bass|Less bass|Cinema|Vocals|Custom"))
    JackService.prefs(Main.this).edit().putString("preset",name).apply();
  }
  @JavascriptInterface public void toggleJack(){runOnUiThread(()->{
   if(Link.screen!=Main.this)return;
   if(!android.provider.Settings.canDrawOverlays(Main.this)){
    pendingJack=true;
    try{startActivity(new Intent(android.provider.Settings.ACTION_MANAGE_OVERLAY_PERMISSION,Uri.parse("package:"+getPackageName())));}
    catch(ActivityNotFoundException e){pendingJack=false;web.evaluateJavascript("toast('Open Display over other apps in Android settings')",null);}
   }else monitor(!JackService.enabled(Main.this));
  });}
  @JavascriptInterface public void previewJack(){runOnUiThread(()->{
   if(Link.screen==Main.this&&!Popup.jack(getApplicationContext(),true))
    web.evaluateJavascript("toast('Enable wired pop-up first')",null);
  });}
  @JavascriptInterface public void previewOverlay(){runOnUiThread(()->{
   if(Link.screen!=Main.this)return;
   if(!Popup.preview(getApplicationContext(),previewLevels))
    web.evaluateJavascript("toast('Enable Show over other apps to test the overlay')",null);
  });}
  @JavascriptInterface public boolean popupEnabled(){return Popup.enabled(Main.this);}
  @JavascriptInterface public void popup(){runOnUiThread(()->{
   boolean enable=!Popup.enabled(Main.this);
   getSharedPreferences("popup",0).edit().putBoolean("enabled",enable).apply();
   if(enable&&!android.provider.Settings.canDrawOverlays(Main.this)){
    try{startActivity(new Intent(android.provider.Settings.ACTION_MANAGE_OVERLAY_PERMISSION,Uri.parse("package:"+getPackageName())));}
    catch(ActivityNotFoundException e){web.evaluateJavascript("toast('Open Display over other apps in Android settings')",null);}
   }
   web.evaluateJavascript("if(view==='settings')render()",null);
  });}
  @JavascriptInterface public void connect(){runOnUiThread(()->{
   if(!allowed())requestPermissions(new String[]{"android.permission.BLUETOOTH_CONNECT"},1);
   else refresh();
  });}
  @JavascriptInterface public void alerts(){runOnUiThread(()->{
   if(Build.VERSION.SDK_INT>=33&&checkSelfPermission("android.permission.POST_NOTIFICATIONS")!=0)requestPermissions(new String[]{"android.permission.POST_NOTIFICATIONS"},2);
   else startActivity(new Intent("android.settings.APP_NOTIFICATION_SETTINGS").putExtra("android.provider.extra.APP_PACKAGE",getPackageName()));
  });}
  @JavascriptInterface public void bluetooth(){runOnUiThread(()->startActivity(new Intent(android.provider.Settings.ACTION_BLUETOOTH_SETTINGS)));}
  @JavascriptInterface public void send(String key,String json,int ticket){
   try{JSONArray a=new JSONArray(json);if(a.length()<1||a.length()>8)return;int[] v=new int[a.length()];for(int j=0;j<v.length;j++)v[j]=a.getInt(j);Link.run(Main.this,key,v,false,null,ticket);}catch(Exception ignored){}
  }
 }
}
