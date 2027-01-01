package app.aural.buds;
import android.app.*;
import android.content.*;
import android.media.*;
import android.os.*;
import android.provider.Settings;

public final class JackService extends Service {
 static final String CHANNEL="wired_connection";
 static boolean running;
 static SharedPreferences prefs(Context c){return c.getSharedPreferences("jack",0);}
 static boolean enabled(Context c){return prefs(c).getBoolean("enabled",false)&&Settings.canDrawOverlays(c);}
 static Intent launch(Context c){
  return new Intent(c,Main.class).setAction("app.aural.buds.WIRED")
    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK|Intent.FLAG_ACTIVITY_CLEAR_TOP|Intent.FLAG_ACTIVITY_SINGLE_TOP);
 }
 static int route(Context c){
  int result=0;
  for(AudioDeviceInfo d:c.getSystemService(AudioManager.class).getDevices(AudioManager.GET_DEVICES_OUTPUTS)){
   if(d.getType()==AudioDeviceInfo.TYPE_WIRED_HEADSET)return 2;
   if(d.getType()==AudioDeviceInfo.TYPE_WIRED_HEADPHONES)result=1;
  }
  return result;
 }
 private JackState state;
 private final Handler handler=new Handler(Looper.getMainLooper());
 private void changed(){
  if(state==null)return;
  if(!enabled(this)){stopSelf();return;}
  boolean present=route(this)!=0;
  if(!present)Popup.hideJack();
  if(state.inserted(present,Link.screen!=null))Popup.jack(getApplicationContext(),false);
 }
 private final AudioDeviceCallback callback=new AudioDeviceCallback(){
  public void onAudioDevicesAdded(AudioDeviceInfo[] devices){changed();}
  public void onAudioDevicesRemoved(AudioDeviceInfo[] devices){changed();}
 };
 public int onStartCommand(Intent intent,int flags,int id){
  if((intent!=null&&"stop".equals(intent.getAction()))||!enabled(this)){
   prefs(this).edit().putBoolean("enabled",false).apply();
   stopSelf();return START_NOT_STICKY;
  }
  if(state!=null)return START_STICKY;
  try{
   NotificationManager nm=getSystemService(NotificationManager.class);
   nm.createNotificationChannel(new NotificationChannel(CHANNEL,"Wired connection",NotificationManager.IMPORTANCE_LOW));
   PendingIntent stop=PendingIntent.getService(this,0,new Intent(this,JackService.class).setAction("stop"),PendingIntent.FLAG_IMMUTABLE);
   Notification note=new Notification.Builder(this,CHANNEL).setSmallIcon(R.drawable.mark)
    .setContentTitle("Aural · Wired pop-up").setContentText("Watching for a 3.5 mm headset")
    .setContentIntent(PendingIntent.getActivity(this,1,launch(this),PendingIntent.FLAG_IMMUTABLE))
    .addAction(new Notification.Action.Builder(null,"Stop",stop).build()).setOngoing(true).build();
   startForeground(706,note);
   state=new JackState(route(this)!=0);
   getSystemService(AudioManager.class).registerAudioDeviceCallback(callback,handler);
   running=true;
   refresh();
   return START_STICKY;
  }catch(RuntimeException unavailable){
   prefs(this).edit().putBoolean("enabled",false).apply();
   android.widget.Toast.makeText(this,"Could not start wired pop-up",android.widget.Toast.LENGTH_SHORT).show();
   stopSelf();return START_NOT_STICKY;
  }
 }
 void refresh(){if(Link.screen!=null)Link.screen.refreshJack();}
 public void onDestroy(){
  if(running)getSystemService(AudioManager.class).unregisterAudioDeviceCallback(callback);
  running=false;state=null;handler.removeCallbacksAndMessages(null);Popup.hideJack();refresh();super.onDestroy();
 }
 public IBinder onBind(Intent i){return null;}
}
