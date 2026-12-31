package app.aural.buds;
import android.app.*;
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
 Runnable poll=new Runnable(){public void run(){if(Link.screen==Main.this&&loaded&&allowed()){Link.run(Main.this,"read",null,false,null);Link.ui.postDelayed(this,30000);}}};
 boolean allowed(){return checkSelfPermission("android.permission.BLUETOOTH_CONNECT")==0;}
 public void onCreate(Bundle b){
  super.onCreate(b);web=new WebView(this);web.setBackgroundColor(Color.BLACK);

  android.widget.FrameLayout root=new android.widget.FrameLayout(this);
  root.setBackgroundColor(Color.BLACK);root.addView(web);root.setOnApplyWindowInsetsListener((v,w)->{android.graphics.Insets x=w.getInsets(WindowInsets.Type.systemBars()|WindowInsets.Type.displayCutout());v.setPadding(x.left,x.top,x.right,x.bottom);return WindowInsets.CONSUMED;});setContentView(root);
  WebSettings settings=web.getSettings();settings.setJavaScriptEnabled(true);settings.setDomStorageEnabled(true);settings.setBlockNetworkLoads(true);settings.setAllowContentAccess(true);
  web.addJavascriptInterface(new Bridge(),"Phone");
  web.setWebViewClient(new WebViewClient(){
   public boolean shouldOverrideUrlLoading(WebView w,WebResourceRequest r){return true;}
   public void onPageFinished(WebView w,String url){loaded=true;refresh();}
  });
  web.setWebChromeClient(new WebChromeClient(){
   public boolean onShowFileChooser(WebView view,ValueCallback<Uri[]> callback,FileChooserParams params){
    if(pending!=null)pending.onReceiveValue(null);pending=callback;
    try{startActivityForResult(new Intent(Intent.ACTION_OPEN_DOCUMENT).setType("audio/*").addCategory(Intent.CATEGORY_OPENABLE),7);}catch(Exception e){pending.onReceiveValue(null);pending=null;}return true;
   }
  });
  web.loadUrl("file:///android_asset/index.html");
 }
 protected void onActivityResult(int request,int result,Intent i){
  if(request==7&&pending!=null){Uri uri=result==RESULT_OK&&i!=null?i.getData():null;
   pending.onReceiveValue(uri!=null&&"content".equals(uri.getScheme())?new Uri[]{uri}:null);pending=null;}
 }
 void refresh(){Link.ui.removeCallbacks(poll);if(loaded&&Link.screen==this){if(allowed())poll.run();else update(null,"Allow Nearby devices to connect",0);}}
 protected void onStart(){super.onStart();Link.screen=this;refresh();}
 protected void onStop(){super.onStop();Link.ui.removeCallbacks(poll);if(Link.screen==this)Link.screen=null;Link.io.execute(()->{if(Link.screen==null)Link.close();});}
 protected void onDestroy(){web.destroy();super.onDestroy();}
 public void onBackPressed(){web.evaluateJavascript("back()",v->{if(!"true".equals(v))finish();});}
 public void onRequestPermissionsResult(int n,String[] p,int[] results){refresh();}
 void update(int[] s,String message,int ticket){
  if(!loaded)return;
  String data="null";
  if(s!=null){
   int[] copy=Arrays.copyOf(s,79);Arrays.fill(copy,16,32,0);
   data=Arrays.toString(copy);
  }
  web.evaluateJavascript("receive("+data+","+JSONObject.quote(message==null?"Reconnect":message)+","+ticket+")",null);
 }
 final class Bridge {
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
