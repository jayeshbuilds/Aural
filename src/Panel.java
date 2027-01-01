package app.aural.buds;
import android.app.*;
import android.appwidget.*;
import android.content.*;
import android.bluetooth.*;
import android.widget.*;
import android.graphics.*;
import android.content.pm.PackageManager;
import java.text.*;
import java.util.*;
public class Panel extends AppWidgetProvider {
 static Bitmap art(){
  Bitmap b=Bitmap.createBitmap(360,156,Bitmap.Config.ARGB_8888);Canvas c=new Canvas(b);
  Paint p=new Paint(3);
  for(int i:new int[]{-1,1}){
   c.save();c.translate(180+i*56,50);c.rotate(-i*13);
   p.setShader(new RadialGradient(i*33,10,55,0xff67676a,0xff111113,Shader.TileMode.CLAMP));c.drawOval(i*35-28,0,i*35+28,50,p);
   p.setShader(new RadialGradient(-12,-26,61,0xff848488,0xff141417,Shader.TileMode.CLAMP));c.drawCircle(0,0,42,p);
   p.setShader(new LinearGradient(-24,0,24,0,new int[]{0xff161618,0xff555559,0xff343437,0xff161618},null,Shader.TileMode.CLAMP));c.drawRoundRect(-24,-30,24,94,24,24,p);
   p.setShader(null);p.setColor(0xff111111);c.drawCircle(0,0,6,p);c.restore();
  }return b;
 }
 static void show(Context c,int[] s,boolean alert){
  Popup.status(s);
  AppWidgetManager wm=AppWidgetManager.getInstance(c);
  PendingIntent open=PendingIntent.getActivity(c,0,new Intent(c,Main.class),PendingIntent.FLAG_IMMUTABLE);
  String levels=s==null?"L —     R —":"L "+Wire.battery(s[2])+"     R "+Wire.battery(s[3]);
  RemoteViews v=new RemoteViews(c.getPackageName(),R.layout.panel);
  v.setTextViewText(R.id.levels,levels);
  v.setTextViewText(R.id.refresh,"Case —   ·   "+(s==null?"Refresh":new SimpleDateFormat("HH:mm",Locale.US).format(new Date()))+"  ↻");
  v.setImageViewBitmap(R.id.art,art());v.setOnClickPendingIntent(R.id.open,open);
  v.setOnClickPendingIntent(R.id.refresh,PendingIntent.getBroadcast(c,1,new Intent(c,Panel.class).setAction("refresh"),PendingIntent.FLAG_IMMUTABLE));
  wm.updateAppWidget(new ComponentName(c,Panel.class),v);
  if(alert&&s!=null&&(android.os.Build.VERSION.SDK_INT<33||c.checkSelfPermission("android.permission.POST_NOTIFICATIONS")==0)){
   NotificationManager nm=c.getSystemService(NotificationManager.class);
   nm.createNotificationChannel(new NotificationChannel("buds","Earbud connections",NotificationManager.IMPORTANCE_HIGH));
   nm.notify(5,new Notification.Builder(c,"buds").setSmallIcon(R.drawable.mark).setLargeIcon(art()).setContentTitle("R50i NC connected").setContentText(levels+"    ·    Case —").setContentIntent(open).setTimeoutAfter(9000).setAutoCancel(true).build());
  }
 }
 public void onReceive(Context c,Intent i){
  String a=i.getAction();
  if(!"refresh".equals(a)&&!AppWidgetManager.ACTION_APPWIDGET_UPDATE.equals(a))return;
  if(c.checkSelfPermission("android.permission.BLUETOOTH_CONNECT")!=0){show(c,null,false);return;}
  PendingResult r=goAsync();
  Link.run(c,"read",null,false,r::finish);
 }
}
