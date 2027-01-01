package app.aural.buds;
import java.io.*;
import java.util.*;
class Check{
 static String hex(byte[] b){StringBuilder x=new StringBuilder();for(byte v:b)x.append(String.format("%02x",v));return x.toString();}
 static void check(byte[] packet,String target){String s=hex(packet);if(!s.substring(10,14).concat(s.substring(18,s.length()-2)).equals(target))throw new AssertionError(s);}
 static int[] read(byte[] packet)throws Exception{return Wire.read(new DataInputStream(new ByteArrayInputStream(packet)));}
 public static void main(String[] args)throws Exception{
  assert hex(Wire.frame(257)).equals("08ee00000001010a0002");
  int[] data=new int[91];data[1]=1;data[2]=7;data[3]=6;data[56]=255;data[65]=81;data[69]=255;
  for(int i=0;i<14;i++)data[6+i]="01.6501.653959".charAt(i);
  byte[] packet=Wire.frame(257,data);packet[0]=9;packet[1]=-1;packet[4]=1;packet[packet.length-1]=Wire.sum(packet);
  int[] s=read(packet);assert Arrays.equals(data,s);
  check(Wire.command(s,"kind",1),"068100510001000000");
  check(Wire.command(s,"tap",1,6),"04810102f6");
  check(Wire.command(s,"space",1),"028601");
  check(Wire.command(s,"game",1),"018701");
  check(Wire.command(s,"eq",60,-20,5,10,15,30,15,30),"0283fefeb4647d8287968796787881717b78787b777c7800");
  s[64]=2;s[65]=0x55;s[67]=2;
  for(int i=1;i<=5;i++)check(Wire.command(s,"level",i),"068100"+i+"50000000000");
  for(int n:new int[]{0,6})try{Wire.command(s,"level",n);throw new AssertionError();}catch(IllegalArgumentException ok){}
  packet[26]++;try{read(packet);throw new AssertionError();}catch(EOFException ok){}
  packet[packet.length-1]=Wire.sum(packet);try{read(packet);throw new AssertionError();}catch(IOException ok){}
  System.out.println("Wire tests passed");
 }
}
