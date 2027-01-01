package app.aural.buds;
import android.app.*;
import android.content.*;
import android.media.*;
import android.media.audiofx.*;
import android.os.*;
import java.util.*;
import static android.media.audiofx.AudioEffect.*;

public final class PlayerEq extends Service {
 static PlayerEq current;
 static volatile int mode;
 static volatile String status="Only Aural playback";
 static int[] curve=new int[8];
 static boolean local;
 static int pan,depth;
 final Map<Integer,Spatial> spatial=new HashMap<>();
 final Handler handler=new Handler(Looper.getMainLooper());
 final Map<Integer,Equalizer> effects=new HashMap<>();
 boolean registered;
 static void report(String message){
  status=message;
  Main screen=Link.screen;
  if(screen!=null&&screen.loaded)screen.web.evaluateJavascript("window.renderTarget?.()",null);
 }
 static void setCurve(int[] levels,int position,int amount){
  if(Arrays.equals(curve,levels)&&position==pan&&amount==depth)return;
  pan=position;depth=amount;
  curve=levels;
  if(current!=null)current.queue();
 }
 static void setLocal(boolean playing){
  local=playing;
  if(current!=null&&mode==2)current.refresh();
 }
 static void select(Main screen,int requested){
  if(requested==0){if(current!=null)current.end("Only Aural playback");else report("Only Aural playback");return;}
  if(requested<1||requested>2||Link.screen!=screen)return;
  if(JackService.route(screen)==0){report("Plug in a 3.5 mm headset first");return;}
  try{screen.startForegroundService(new Intent(screen,PlayerEq.class).putExtra("mode",requested));}
  catch(RuntimeException e){report("Android blocked the EQ service");}
 }
 final BroadcastReceiver sessions=new BroadcastReceiver(){
  public void onReceive(Context context,Intent intent){
   if(mode!=1||current!=PlayerEq.this)return;
   int id=intent.getIntExtra(EXTRA_AUDIO_SESSION,-1);
   String owner=intent.getStringExtra(EXTRA_PACKAGE_NAME);
   if(id<=0||owner==null||owner.equals(getPackageName()))return;
   if(ACTION_CLOSE_AUDIO_EFFECT_CONTROL_SESSION.equals(intent.getAction())){
    release(effects.remove(id));Spatial fx=spatial.remove(id);if(fx!=null)fx.close();
   }
   else if(ACTION_OPEN_AUDIO_EFFECT_CONTROL_SESSION.equals(intent.getAction())&&effects.size()<8)
    effects.putIfAbsent(id,null);
   else return;
   queue();
  }
 };
 final AudioDeviceCallback devices=new AudioDeviceCallback(){
  public void onAudioDevicesRemoved(AudioDeviceInfo[] ignored){if(JackService.route(PlayerEq.this)==0)end("Unplugged · EQ off");}
 };
 static void release(AudioEffect e){
  if(e==null)return;
  try{if(e.hasControl())e.setEnabled(false);}catch(RuntimeException ignored){}
  try{e.release();}catch(RuntimeException ignored){}
 }
 void clear(){
  handler.removeCallbacks(apply);
  for(Equalizer e:effects.values())release(e);
  effects.clear();
  for(Spatial fx:spatial.values())fx.close();
  spatial.clear();
 }
 void cleanup(){
  clear();
  if(registered){unregisterReceiver(sessions);getSystemService(AudioManager.class).unregisterAudioDeviceCallback(devices);registered=false;}
  if(current==this){current=null;mode=0;}
 }
 void end(String message){
  cleanup();report(message);stopForeground(STOP_FOREGROUND_REMOVE);stopSelf();
 }
 final Runnable apply=this::refresh;
 void queue(){handler.removeCallbacks(apply);handler.postDelayed(apply,60);}
 void refresh(){
  if(current!=this)return;
  if(JackService.route(this)==0){end("Unplugged · EQ off");return;}
  if(mode==2){
   if(local){clear();report("Phone EQ paused during Aural playback");return;}
   effects.putIfAbsent(0,null);
  }
  if(effects.isEmpty()){report("Waiting for player · Reopen your music app and press Play");return;}
  int count=0,pans=0,rooms=0;
  for(Map.Entry<Integer,Equalizer> entry:effects.entrySet()){
   Spatial fx=spatial.computeIfAbsent(entry.getKey(),Spatial::new);
   if(fx.pan(pan))pans++;
   if(fx.depth(depth))rooms++;
   Equalizer eq=entry.getValue();
   try{
    if(eq==null){
     eq=new Equalizer(0,entry.getKey());
     entry.setValue(eq);
     eq.setControlStatusListener((effect,control)->{
      if(current==this&&effects.containsValue(effect)){
       if(control)queue();else report("EQ control lost · Turn off other equalizers");
      }
     });
    }
    if(!eq.hasControl())continue;
    short[] range=eq.getBandLevelRange();
    short n=eq.getNumberOfBands();
    if(n<=0||n>128)throw new IllegalStateException();
    short[] levels=new short[n];
    for(short i=0;i<n;i++){
     levels[i]=EqCurve.level(curve,eq.getCenterFreq(i),range[0],range[1]);
     eq.setBandLevel(i,levels[i]);
    }
    if(eq.setEnabled(true)!=SUCCESS||!eq.getEnabled())throw new IllegalStateException();
    for(short i=0;i<n;i++)if(Math.abs(eq.getBandLevel(i)-levels[i])>60)throw new IllegalStateException();
    count++;
   }catch(RuntimeException error){release(eq);entry.setValue(null);}
  }
  int total=effects.size();
  String summary=(mode==2?"Phone mix":"Sessions "+total)+" · EQ "+availability(count,total)
   +" · Balance "+(pan==0?"centred":availability(pans,total))
   +" · Surround "+(depth==0?"off":availability(rooms,total));
  report(summary);
 }
 String availability(int n,int total){return n==0?"unavailable":n==total?"enabled":"partial";}
 public int onStartCommand(Intent intent,int flags,int startId){
  int request=intent==null?0:intent.getIntExtra("mode",0);
  if(request!=1&&request!=2){end("Only Aural playback");return START_NOT_STICKY;}
  try{
   String channel="player_eq";
   getSystemService(NotificationManager.class).createNotificationChannel(new NotificationChannel(channel,"Wired EQ",NotificationManager.IMPORTANCE_LOW));
   PendingIntent stop=PendingIntent.getService(this,0,new Intent(this,PlayerEq.class),PendingIntent.FLAG_IMMUTABLE);
   startForeground(708,new Notification.Builder(this,channel).setSmallIcon(R.drawable.mark)
    .setContentTitle(request==1?"Aural · Player sessions":"Aural · Phone EQ")
    .setContentText("Wired EQ stops when you unplug")
    .setContentIntent(PendingIntent.getActivity(this,1,JackService.launch(this),PendingIntent.FLAG_IMMUTABLE))
    .addAction(new Notification.Action.Builder(null,"Stop",stop).build()).setOngoing(true).build());
   if(!registered){
    IntentFilter filter=new IntentFilter(ACTION_OPEN_AUDIO_EFFECT_CONTROL_SESSION);
    filter.addAction(ACTION_CLOSE_AUDIO_EFFECT_CONTROL_SESSION);
    if(Build.VERSION.SDK_INT>=33)registerReceiver(sessions,filter,RECEIVER_EXPORTED);
    else registerReceiver(sessions,filter);
    registered=true;
    getSystemService(AudioManager.class).registerAudioDeviceCallback(devices,handler);
   }
   if(request!=mode)clear();
   current=this;mode=request;refresh();
  }catch(RuntimeException e){end("Could not start Android EQ");}
  return START_NOT_STICKY;
 }
 public void onDestroy(){if(current==this){cleanup();report("Only Aural playback");}super.onDestroy();}
 public IBinder onBind(Intent intent){return null;}
}
