package app.aural.buds;
public class CurveCheck {
 public static void main(String[] args){
  int[] bass=EqCurve.parse("6,3,0,-1,0,0,0,0");
  short lo=-1500, hi=1500;
  for(int i=0;i<8;i++)assert EqCurve.level(bass,100000<<i,lo,hi)==100*bass[i];
  assert EqCurve.level(bass,60000,lo,hi)==600;
  assert EqCurve.level(bass,141421,lo,hi)==450;
  assert EqCurve.level(bass,20000000,lo,hi)==0;
  assert EqCurve.level(bass,60000,lo,(short)300)==300;
  for(String invalid:new String[]{"","6,0","7,0,0,0,0,0,0,0","0,0,0,0,0,0,0,x"}){
   try{EqCurve.parse(invalid);throw new AssertionError();}catch(IllegalArgumentException expected){}
  }
  assert EqCurve.panDb(100,0)==-80&&EqCurve.panDb(100,1)==0;
  assert Math.abs(EqCurve.panDb(-50,1)+6.02)<.01;
  String m=WidgetMix.change(WidgetMix.DEFAULT,"bass");
  assert WidgetMix.selected(m)==1;
  m=WidgetMix.change(m,"room");
  for(int j=0;j<13;j++)m=WidgetMix.change(m,"left");
  assert m.equals("6,3,0,-1,0,0,0,0,-100,115,65");
  m=WidgetMix.change(m,"right");assert m.endsWith(",-90,115,65");
  m=WidgetMix.change(m,"centre");
  for(int j=0;j<6;j++)m=WidgetMix.change(m,"cycle");
  assert m.equals("6,3,0,-1,0,0,0,0,0,115,65");
  assert WidgetMix.change(WidgetMix.change(m,"room"),"flat").equals(WidgetMix.DEFAULT);
  System.out.println("Widget actions, preset cycle, room and balance passed");
  System.out.println("Android EQ interpolation, frequency bounds and gain clamps passed");
 }
}
