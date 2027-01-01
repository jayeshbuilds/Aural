package app.aural.buds;
import java.io.*;
import java.util.*;
import java.util.concurrent.*;
class ModeCheck {
 static byte[] incoming(int cmd,int... v){
  byte[] b=Wire.frame(cmd,v);b[0]=9;b[1]=-1;b[4]=1;b[b.length-1]=Wire.sum(b);return b;
 }
 static class Buds extends OutputStream {
  final PipedInputStream rx=new PipedInputStream(4096);
  final PipedOutputStream out=new PipedOutputStream(rx);
  final ScheduledExecutorService clock=Executors.newSingleThreadScheduledExecutor();
  int polls,writes,delay,mode=2;
  boolean silent;
  Buds()throws IOException{}
  public void write(int x){throw new AssertionError();}
  synchronized void emit(byte[] b)throws IOException{
   out.write(b,0,4);out.flush();out.write(b,4,b.length-4);out.flush();
  }
  public void write(byte[] b)throws IOException{
   if(b[5]==1){
    polls++;byte[] s=SessionCheck.reply();s[73]=(byte)mode;s[s.length-1]=Wire.sum(s);emit(s);return;
   }
   assert (b[5]&255)==6&&(b[6]&255)==129;writes++;
   emit(incoming(0x681));
   if(silent)return;
   int[] body=new int[7];for(int i=0;i<7;i++)body[i]=b[9+i]&255;
   clock.schedule(()->{try{emit(incoming(0x601,body));}catch(IOException e){throw new AssertionError(e);}},delay,TimeUnit.MILLISECONDS);
  }
  public void close()throws IOException{clock.shutdownNow();out.close();}
 }
 public static void main(String[] args)throws Exception{
  try(Buds b=new Buds();Session s=new Session(b,b.rx,b,500)){
   int[] initial=s.status();assert initial[64]==2;
   b.delay=715;
   assert s.changeNoise("mode",0)[64]==0;
   assert initial[64]==2;
   assert s.status()[64]==0:"stale Normal poll";
   b.delay=15;
   for(int mode:new int[]{1,2,0})assert s.changeNoise("mode",mode)[64]==mode;
   for(int i=1;i<=5;i++)assert Wire.matches(s.changeNoise("level",i),"level",i);
   for(int i=0;i<3;i++)assert Wire.matches(s.changeNoise("scene",i),"scene",i);
   assert Wire.matches(s.changeNoise("kind",1),"kind",1);
   assert Wire.matches(s.changeNoise("wind",1),"wind",1);
   assert b.writes==14&&b.polls==2;
   CountDownLatch latch=new CountDownLatch(3);s.onChange=latch::countDown;
   byte[] corrupt=incoming(0x601,2,81,0,1,0,0,0);corrupt[10]++;b.emit(corrupt);
   b.emit(incoming(0x601,1));b.emit(incoming(0x601,1,85,0,1,0,0,0));
   b.emit(incoming(0x102,1,0));b.emit(incoming(0x103,255,8,255));
   assert latch.await(1,TimeUnit.SECONDS);
   int[] next=s.latest();assert next[64]==1&&next[1]==0&&next[2]==255&&next[3]==8;
   CountDownLatch paired=new CountDownLatch(1);s.onChange=paired::countDown;
   b.emit(incoming(0x102,1,1));assert paired.await(1,TimeUnit.SECONDS)&&s.latest()[1]==1;
  }
  try(Buds b=new Buds();Session s=new Session(b,b.rx,b,500)){
   b.silent=true;s.status();
   assert s.changeNoise("mode",0)[64]==2:"ack alone must not confirm ANC";
   b.mode=0;assert s.changeNoise("mode",0)[64]==0:"poll-only firmware";
   assert b.writes==2;
  }
  System.out.println("Mode tests passed: delayed ANC, stale Normal, 3 modes, 5 levels, scenes, adaptive, wind, external controls, stereo status, ACK-only and polling fallback");
 }
}
