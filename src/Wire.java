package app.aural.buds;
import java.io.*;
import java.util.*;
import java.nio.charset.StandardCharsets;
final class Wire {
 static byte sum(byte[] b){int n=0;for(int i=0;i<b.length-1;i++)n+=b[i];return (byte)n;}
 static byte[] frame(int command,int... args){
  byte[] b=new byte[10+args.length];b[0]=8;b[1]=-18;b[5]=(byte)(command>>8);b[6]=(byte)command;b[7]=(byte)b.length;
  for(int i=0;i<args.length;i++)b[9+i]=(byte)args[i];
  b[b.length-1]=sum(b);return b;
 }
 interface Events {void accept(int command,int[] body);}
 static int[] read(DataInputStream in)throws IOException{return read(in,(cmd,body)->{});}
 static int[] read(DataInputStream in,Events events)throws IOException{
  for(;;){
   if(in.readUnsignedByte()!=9 || in.readUnsignedByte()!=255)continue;
   byte[] h={9,-1,0,0,0,0,0,0,0};in.readFully(h,2,7);
   int n=(h[7]&255)+256*(h[8]&255);
   if(n<10||n>4096)throw new IOException("Invalid frame");
   byte[] b=Arrays.copyOf(h,n);in.readFully(b,9,n-9);
   if(sum(b)!=b[n-1])continue;
   int cmd=(b[5]&255)*256+(b[6]&255);
   if(cmd!=0x101&&cmd!=0x601&&cmd!=0x102&&cmd!=0x103)continue;
   int[] state=new int[n-10];for(int i=0;i<state.length;i++)state[i]=b[9+i]&255;
   if(cmd!=0x101){
    if(cmd==0x601&&state.length>=7&&state[0]<=2||
       cmd==0x102&&state.length>=2&&state[1]<=1||
       cmd==0x103&&state.length>=2)events.accept(cmd,state);
    continue;
   }
   if(n<89)continue;
   if(!new String(b,25,4,StandardCharsets.US_ASCII).equals("3959")||state[64]>2)
    throw new IOException("Model not confirmed");
   return state;
  }
 }
 static boolean noise(String k){
  return k.equals("mode")||k.equals("level")||k.equals("kind")||k.equals("scene")||k.equals("wind");
 }
 static boolean matches(int[] s,String k,int v){
  switch(k){
   case "mode":return s[64]==v;
   case "level":return s[64]==0&&s[67]==0&&(s[65]>>4)==v;
   case "kind":return s[64]==0&&s[67]==v;
   case "scene":return s[64]==0&&s[67]==2&&s[70]==v;
   case "wind":return (s[68]&1)==v;
   default:return false;
  }
 }
 static String battery(int x){return x<=10?x*10+"%":"—";}
 static String fw(int[] s,int offset){String v="";for(int i=0;i<5;i++)v+=(char)s[offset+i];return v.matches("[0-9]{2}[.][0-9]{2}")?v:"";}
 // DRC calibration data from SoundcoreEq / OpenSCQ30. See README.
 static final double[][] matrix={
 {1.26,-.6035,.177,-.0494,.0345,-.0197,.0075,-.00217},
 {-.6035,1.6435,-.6885,.204,-.068,.045,-.0235,.0075},
 {.177,-.6885,1.6435,-.6885,.208,-.07,.045,-.0197},
 {-.0494,.204,-.6885,1.6435,-.697,.208,-.068,.0345},
 {.0345,-.068,.208,-.697,1.6435,-.6885,.204,-.0494},
 {-.0197,.045,-.07,.208,-.6885,1.6435,-.6885,.177},
 {.0075,-.0235,.045,-.068,.204,-.6885,1.7385,-.6035},
 {-.00217,.0075,-.0197,.0345,-.0494,.177,-.6035,1.5}};
 static byte[] command(int[] s,String key,int... v){
  int a=v[0];if(a<0&&!key.equals("eq"))throw new IllegalArgumentException();
  if(key.equals("eq")&&v.length==8){
   int[] p=new int[22];Arrays.fill(p,120);p[0]=p[1]=254;p[21]=0;
   for(int i=0;i<8;i++){
    if(v[i]<-60||v[i]>60)throw new IllegalArgumentException();
    p[i+2]+=v[i];double d=0;for(int j=0;j<8;j++)d+=matrix[i][j]*v[j];
    p[12+i]+=(int)Math.copySign(Math.floor(Math.abs(d)/10+.5),d);
   }
   return frame(0x283,p);
  }
  if(key.equals("tap")&&a<8&&v[1]>=0&&(v[1]<=6||v[1]==15)){
   int shift=s[1]==1?0:4;
   return frame(0x481,a%2,new int[]{2,0,5,1}[a/2],(s[55+a]&~(15<<shift))|(v[1]<<shift));
  }
  if(a<=1)switch(key){
   case "space":return frame(0x286,a);
   case "dual":return frame(0xb84,a);
   case "tone":return frame(0x183,a);
   case "game":if(fw(s,6).compareTo("01.60")>=0&&fw(s,11).compareTo("01.60")>=0)return frame(0x187,a);break;
  }
  int[] m=Arrays.copyOfRange(s,64,71);m[4]&=1;m[5]=m[5]==1?1:0;if(m[2]>2)m[2]=0;
  if(key.equals("mode")&&a<=2)m[0]=a;
  else if(key.equals("kind")&&a<=2){m[0]=0;m[3]=a;}
  else if(key.equals("wind")&&a<=1)m[4]=a;
  else if(key.equals("level")&&a>=1&&a<=5){m[0]=0;m[3]=0;m[1]=16*a+(m[1]&15);}
  else if(key.equals("scene")&&a<=2){m[0]=0;m[3]=2;m[6]=a;}
  else throw new IllegalArgumentException();
  return frame(0x681,m);
 }
}
