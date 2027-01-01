package app.aural.buds;
public class JackCheck {
 public static void main(String[] args){
  JackState s=new JackState(true);
  assert !s.inserted(true,false);
  assert !s.inserted(false,false);
  assert !s.inserted(true,true);
  assert !s.inserted(true,false);
  for(int i=0;i<100;i++){
   assert !s.inserted(false,false);
   assert s.inserted(true,false);
   assert !s.inserted(true,false);
  }
  System.out.println("PASS startup, foreground, 100 background insertions, duplicate suppression");
 }
}
