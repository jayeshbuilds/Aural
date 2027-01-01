package app.aural.buds;

// Android EQ bands vary by device. Interpolate on a log frequency axis.
final class EqCurve {
 static float panDb(int position,int channel){
  int cut=Math.max(0,channel==0?position:-position);
  return (float)(20*Math.log10(Math.max(.0001,1-cut/100.0)));
 }
 static int[] parse(String text){
  String[] parts=text.split(",",-1);
  if(parts.length!=8)throw new IllegalArgumentException();
  int[] db=new int[8];
  for(int i=0;i<8;i++){
   int value=Integer.parseInt(parts[i]);
   if(value < -6 || value > 6)throw new IllegalArgumentException();
   db[i]=value;
  }
  return db;
 }
 static short level(int[] db,int milliHz,short min,short max){
  double x=Math.max(0,Math.min(7,Math.log(Math.max(1,milliHz)/100000.0)/Math.log(2)));
  int i=(int)x;
  double gain=db[i]+(x-i)*(db[Math.min(7,i+1)]-db[i]);
  return (short)Math.max(min,Math.min(max,Math.round(100*gain)));
 }
}
