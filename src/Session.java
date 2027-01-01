package app.aural.buds;
import java.io.*;
import java.util.concurrent.*;

// One continuous frame reader per control socket. Only the serial worker initiates requests.
final class Session implements Closeable {
 private final Closeable link;
 private final OutputStream tx;
 private final BlockingQueue<int[]> replies=new LinkedBlockingQueue<>(8);
 private static final int[] END=new int[0];
 private volatile IOException failure;
 private final long timeout;
 private int[] latest;
 private long modeVersion;
 private long lastMode;
 private int conflicts;
 volatile Runnable onChange=()->{};
 private synchronized void snapshot(int[] s){
  // A full poll can race a newer 06 01 event. Require two separated
  // conflicting polls before overriding that live mode.
  if(latest!=null&&modeVersion>0){
   if(s[64]==latest[64]&&s[67]==latest[67]&&s[65]>>4==latest[65]>>4&&s[70]==latest[70]&&(s[68]&1)==(latest[68]&1))conflicts=0;
   else if(System.nanoTime()-lastMode<TimeUnit.SECONDS.toNanos(5)||++conflicts<2)
    System.arraycopy(latest,64,s,64,7);
   else conflicts=0;
  }
  latest=s;
 }
 synchronized int[] latest(){return latest;}
 private void event(int command,int[] body){
  synchronized(this){
   if(latest==null)return;
   int[] update=latest.clone();
   if(command==0x601){
    System.arraycopy(body,0,update,64,7);
    modeVersion++;lastMode=System.nanoTime();conflicts=0;
   }else if(command==0x102)System.arraycopy(body,0,update,0,2);
   else if(command==0x103)System.arraycopy(body,0,update,2,2);
   latest=update;
   notifyAll();
  }
  onChange.run();
 }
 int[] changeNoise(String key,int value)throws IOException,InterruptedException{
  long before;byte[] packet;
  synchronized(this){
   before=modeVersion;
   packet=Wire.command(latest,key,value);
  }
  send(packet);
  long deadline=System.nanoTime()+TimeUnit.MILLISECONDS.toNanos(1250);
  synchronized(this){
   while(failure==null){
    if(modeVersion!=before&&Wire.matches(latest,key,value))return latest;
    long left=deadline-System.nanoTime();if(left<=0)break;
    TimeUnit.NANOSECONDS.timedWait(this,left);
   }
  }
  synchronized(this){
   // Let a new command on poll-only firmware supersede an older event.
   if(modeVersion==before){lastMode=System.nanoTime()-TimeUnit.SECONDS.toNanos(6);conflicts=0;}
  }
  int[] s=status();
  if(Wire.matches(s,key,value))return s;
  Thread.sleep(400);
  s=latest();
  return Wire.matches(s,key,value)?s:status();
 }
 private static final ScheduledExecutorService timer=Executors.newSingleThreadScheduledExecutor(r->{
  Thread t=new Thread(r,"Aural watchdog");t.setDaemon(true);return t;
 });
 Session(Closeable link,InputStream input,OutputStream output,long timeout){
  this.link=link;this.tx=output;this.timeout=timeout;
  Thread reader=new Thread(()->{
   try(DataInputStream in=new DataInputStream(input)){
    while(failure==null){
     int[] s=Wire.read(in,this::event);snapshot(s);
     if(!replies.offer(s)){replies.poll();replies.offer(s);}
    }
   }catch(IOException e){failure=e;}
   finally{if(failure==null)failure=new EOFException();replies.clear();replies.offer(END);}
  },"Aural status");
  reader.setDaemon(true);reader.start();
 }
 static ScheduledFuture<?> guard(Closeable socket,long ms){
  return timer.schedule(()->{try{socket.close();}catch(IOException ignored){}},ms,TimeUnit.MILLISECONDS);
 }
 void send(byte[] b)throws IOException{
  if(failure!=null)throw failure;
  ScheduledFuture<?> watchdog=guard(link,2000);
  try{tx.write(b);tx.flush();}finally{watchdog.cancel(false);}
 }
 int[] status()throws IOException,InterruptedException{
  replies.clear();
  for(int attempt=0;attempt<2;attempt++){
   send(Wire.frame(0x101));
   int[] s=replies.poll(timeout,TimeUnit.MILLISECONDS);
   if(s==END)throw failure;
   if(s!=null)return latest();
  }
  throw new InterruptedIOException("No status reply");
 }
 boolean healthy(){return failure==null;}
 public void close(){failure=new EOFException();try{link.close();}catch(IOException ignored){}replies.offer(END);}
}
