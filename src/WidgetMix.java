package app.aural.buds;
final class WidgetMix {
 static final String[] curves={"0,0,0,0,0,0,0,0","6,3,0,-1,0,0,0,0","-4,-3,-1,0,0,0,0,0","-2,-2,-1,1,2,2,0,0","3,1,-1,-1,1,2,1,1","-1,-3,-2,0,1,2,1,0"};
 static final String[] names={"Flat","More bass","Less bass","Vocals","Cinema","Clarity"};
 static final String DEFAULT=curves[0]+",0,100,0";
 static int selected(String mix){
  for(int i=0;i<curves.length;i++)if(mix.startsWith(curves[i]+","))return i;
  return -1;
 }
 static String change(String text,String action){
  String[] v=text.split(",");
  String curve=String.join(",",java.util.Arrays.copyOf(v,8));
  int pan=Integer.parseInt(v[8]),width=Integer.parseInt(v[9]),depth=Integer.parseInt(v[10]);
  switch(action){
   case "cycle":curve=curves[(selected(text)+1)%curves.length];break;
   case "bass":curve=curves[1];break;
   case "flat":curve=curves[0];break;
   case "voice":curve=curves[3];break;
   case "left":pan=Math.max(-100,pan-10);break;
   case "right":pan=Math.min(100,pan+10);break;
   case "centre":pan=0;break;
   case "room":depth=depth==0?65:0;width=depth==0?100:115;break;
   default:return null;
  }
  return curve+","+pan+","+width+","+depth;
 }
}
