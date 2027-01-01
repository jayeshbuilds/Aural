package app.aural.buds;
import java.io.*;
import java.util.concurrent.atomic.AtomicInteger;
class SessionCheck{
 static byte[] reply(){
  int[] body=new int[91];body[1]=1;body[2]=8;body[3]=9;body[65]=53;
  for(int i=0;i<14;i++)body[6+i]="01.6501.653959".charAt(i);
  byte[] b=Wire.frame(257,body);b[0]=9;b[1]=-1;b[4]=1;b[b.length-1]=Wire.sum(b);return b;
 }
 public static void main(String[] a)throws Exception{
  PipedInputStream in=new PipedInputStream(4096);
  PipedOutputStream sink=new PipedOutputStream(in);
  AtomicInteger reads=new AtomicInteger();
  OutputStream tx=new OutputStream(){
   public void write(int x){throw new AssertionError();}
   public void write(byte[] b)throws IOException{
    if(reads.incrementAndGet()==1)return;
    sink.write(Wire.frame(0x681));
    byte[] status=reply();status[10]++;sink.write(status);
    status=reply();sink.write(status,0,13);sink.flush();sink.write(status,13,status.length-13);sink.flush();
   }
  };
  try(Session s=new Session(sink,in,tx,150)){
   assert s.status()[2]==8;assert reads.get()==2;
   for(int i=0;i<200;i++)assert s.status()[65]==53;
   assert reads.get()==202;
   sink.close();
   try{s.status();throw new AssertionError();}catch(IOException expected){}
  }
  PipedInputStream pipe=new PipedInputStream();
  PipedOutputStream end=new PipedOutputStream(pipe);
  ByteArrayOutputStream writes=new ByteArrayOutputStream();
  try(Session s=new Session(end,pipe,writes,30)){
   try{s.status();throw new AssertionError();}catch(InterruptedIOException expected){}
   assert writes.size()==20;
  }
  System.out.println("Passed missed reply, 200 refreshes, invalid checksum, fragmentation, closed socket and retry limit");
 }
}
