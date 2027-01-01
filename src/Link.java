package app.aural.buds;
import android.bluetooth.*;
import android.content.*;
import android.os.*;
import java.util.*;
import java.io.*;
import java.util.concurrent.*;
class Link {
 static final ScheduledExecutorService io=Executors.newSingleThreadScheduledExecutor();
 static final Handler ui=new Handler(Looper.getMainLooper());
 static volatile Main screen;
 static Session session;
 static int[] current;
 static String address;
 static UUID lastService;
 static ScheduledFuture<?> idle;
 static boolean matches(BluetoothDevice d){
  String name=d.getName();return name!=null&&name.toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9]","").matches("(soundcore)?(r50inc|p30i)");
 }
 static void close(){if(session!=null)session.close();session=null;current=null;}
 static void deferClose(){
  if(idle!=null)idle.cancel(false);
  if(screen==null&&session!=null)idle=io.schedule(()->{if(screen==null)close();},90,TimeUnit.SECONDS);
 }
 static void attach(Main m){screen=m;io.execute(Link::deferClose);}
 static void detach(Main m){if(screen==m)screen=null;io.execute(Link::deferClose);}
 static void connect(Context c)throws Exception{
  BluetoothAdapter bt=c.getSystemService(BluetoothManager.class).getAdapter();
  if(bt==null||!bt.isEnabled())throw new Exception("Turn on Bluetooth");
  boolean paired=false,opened=false;
  boolean background=screen==null;
  List<BluetoothDevice> devices=new ArrayList<>(bt.getBondedDevices());
  devices.sort(Comparator.comparingInt(d->d.getAddress().equals(address)?0:1));
  int attempts=0;
  for(BluetoothDevice d:devices)if(matches(d)){
   paired=true;
   Set<UUID> ids=new LinkedHashSet<>();
   if(lastService!=null&&d.getAddress().equals(address))ids.add(lastService);
   ParcelUuid[] cached=d.getUuids();
   if(cached!=null)for(ParcelUuid p:cached)if(p.toString().startsWith("0cf12d31-fac3-4553-bd80-d6832e7"))ids.add(p.getUuid());
   ids.add(UUID.fromString("0cf12d31-fac3-4553-bd80-d6832e7b395b"));
   ids.add(UUID.fromString("00001101-0000-1000-8000-00805f9b34fb"));
   ids.add(UUID.fromString("0cf12d31-fac3-4553-bd80-d6832e7b3959"));
   for(UUID id:ids){
    if(attempts>=(background?1:3))break;
    attempts++;
    BluetoothSocket x=null;
    try{
     x=d.createInsecureRfcommSocketToServiceRecord(id);
     ScheduledFuture<?> limit=Session.guard(x,background?3000:5000);
     try{x.connect();}finally{limit.cancel(false);}
     opened=true;
     session=new Session(x,x.getInputStream(),x.getOutputStream(),background?1200:1750);
     Thread.sleep(200);
     Session live=session;
     live.onChange=()->io.execute(()->{
      if(session!=live||!live.healthy())return;
      int[] update=live.latest();
      if(Arrays.equals(current,update))return;
      current=update;
      ui.post(()->{
       Panel.show(c,update,false);
       Main m=screen;if(m!=null)m.update(update,"",-1);
      });
     });
     current=session.status();
     address=d.getAddress();lastService=id;
     return;
    }catch(IOException e){
     if("Model not confirmed".equals(e.getMessage()))throw new Exception("Unexpected model in status reply");
    }finally{
     if(current==null){close();if(x!=null)try{x.close();}catch(IOException ignored){}}
    }
   }
  }
  if(!paired)throw new Exception("Pair R50i NC in Bluetooth settings");
  throw new Exception(opened?"No status reply · close Soundcore and retry":"Control channel busy · retrying");
 }
 static void recover(Context c)throws Exception{
  close();
  ui.post(()->{Main m=screen;if(m!=null)m.reconnecting();});
  Thread.sleep(400);connect(c);
 }
 static void run(Context c,String key,int[] args,boolean popup,Runnable finish){
  run(c,key,args,popup,finish,0);
 }
 static void run(Context context,String key,int[] args,boolean popup,Runnable finish,int ticket){
  Context c=context.getApplicationContext();
  Main origin=screen;
  java.util.concurrent.atomic.AtomicBoolean done=new java.util.concurrent.atomic.AtomicBoolean();
  Runnable complete=()->{if(finish!=null&&done.compareAndSet(false,true))finish.run();};
  if(finish!=null)ui.postDelayed(complete,8000);
  io.execute(()->{
   String status="";
   try{
    if(key.equals("disconnect")){close();status="Waiting for earbuds";}
    else if(key.equals("read")){
     if(session==null)connect(c);
     else try{current=session.status();}catch(IOException lost){recover(c);}
    }else{
     if(origin==null||origin!=screen)throw new IllegalArgumentException();
     if(session==null||!session.healthy())recover(c);
     if(origin!=screen)throw new IllegalArgumentException();
     current=session.latest();
     try{
      if(Wire.noise(key))current=session.changeNoise(key,args[0]);
      else{
       session.send(Wire.command(current,key,args));
       Thread.sleep(350);
       current=session.status();
      }
     }catch(IOException lost){
      // Reconnect and check actual state. Never repeat a write blindly.
      recover(c);
     }
    }
   }catch(SecurityException e){close();status="Allow Nearby devices";}
    catch(IllegalArgumentException e){status="Unsupported option";}
    catch(Exception e){close();status=e.getMessage()==null?"Waiting for earbuds":e.getMessage();}
   int[] data=current;String msg=status;
   ui.post(()->{
    try{Panel.show(c,data,popup);Main m=screen;if(m!=null)m.update(data,msg,origin==m?ticket:0);}finally{ui.removeCallbacks(complete);complete.run();}
   });
   deferClose();
  });
 }
}
