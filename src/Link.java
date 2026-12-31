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
 static BluetoothSocket socket;
 static boolean queryOpened;
 static int[] current;
 static volatile Main screen;
 static boolean matches(BluetoothDevice d){
  String name=d.getName();return name!=null&&name.toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9]","").matches("(soundcore)?(r50inc|p30i)");
 }
 static void close(){try{if(socket!=null)socket.close();}catch(Exception ignored){}socket=null;current=null;}
 static int[] query()throws Exception{
  BluetoothSocket x=socket;Runnable timeout=()->{try{x.close();}catch(Exception ignored){}};
  ui.postDelayed(timeout,2300);
  try{
   if(!x.isConnected()){x.connect();Thread.sleep(150);}
   queryOpened=true;
   // Discard queued unsolicited updates before requesting a fresh snapshot.
   InputStream stream=x.getInputStream();
   int pending;try{pending=stream.available();}catch(IOException unsupported){pending=0;}
   while(pending>0){int count=stream.read(new byte[Math.min(pending,1024)]);if(count<=0)break;pending-=count;}
   x.getOutputStream().write(Wire.frame(257));
   return Wire.read(new DataInputStream(x.getInputStream()));
  }finally{ui.removeCallbacks(timeout);}
 }
 static int[] connect(Context c)throws Exception{
  BluetoothAdapter bt=c.getSystemService(BluetoothManager.class).getAdapter();
  if(bt==null||!bt.isEnabled())throw new Exception("Turn on Bluetooth");
  for(BluetoothDevice d:bt.getBondedDevices())if(matches(d)){
   Set<UUID> ids=new LinkedHashSet<>();
   if(d.getUuids()!=null)for(ParcelUuid p:d.getUuids())if(p.toString().startsWith("0cf12d31-fac3-4553-bd80-d6832e7"))ids.add(p.getUuid());
   ids.add(UUID.fromString("0cf12d31-fac3-4553-bd80-d6832e7b395b"));
   ids.add(UUID.fromString("00001101-0000-1000-8000-00805f9b34fb"));
   ids.add(UUID.fromString("0cf12d31-fac3-4553-bd80-d6832e7b3959"));
   int attempts=0;
   boolean opened=false;
   for(UUID id:ids)try{
    if(++attempts>3)break;
    queryOpened=false;
    socket=d.createInsecureRfcommSocketToServiceRecord(id);
    return query();
   }catch(IOException e){
    opened|=queryOpened;
    close();
    if("Model not confirmed".equals(e.getMessage()))throw new Exception("Status received · check earbud model");
   }
   if(opened)throw new Exception("Bluetooth opened · no valid status. Close Soundcore and retry.");
   throw new Exception("Close Soundcore and reconnect both buds");
  }
  throw new Exception("Pair R50i NC in Bluetooth settings");
 }
 static void run(Context context,String key,int[] args,boolean popup,Runnable finish){
  run(context,key,args,popup,finish,0);
 }
 static void run(Context context,String key,int[] args,boolean popup,Runnable finish,int ticket){
  Context c=context.getApplicationContext();
  io.execute(()->{
   String status="";
   try{
    if(key.equals("disconnect"))close();
    else if(key.equals("read"))current=socket==null?connect(c):query();
    else if(current!=null){
     byte[] b=Wire.command(current,key,args);
     socket.getOutputStream().write(b);
     Thread.sleep(330);current=query();
    }else status="Connect first";
   }catch(SecurityException e){close();status="Allow Nearby devices";}
    catch(IllegalArgumentException e){status="Unsupported option";}
    catch(Exception e){close();status=e instanceof IOException?"Link lost or model unconfirmed":e.getMessage();}
   int[] data=current;String msg=status;
   ui.post(()->{
    try{Panel.show(c,data,popup);if(screen!=null)screen.update(data,msg,ticket);}finally{if(finish!=null)finish.run();}
   });
   if(screen==null)close();
  });
 }
}
