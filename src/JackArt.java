package app.aural.buds;
import android.content.Context;
import android.graphics.*;
import android.os.SystemClock;
import android.view.View;
import android.animation.ValueAnimator;

// Draw in the overlay's own window, independent of the activity and WebView.
final class JackArt extends View {
 private final Paint paint=new Paint(Paint.ANTI_ALIAS_FLAG);
 private final Shader metal=new LinearGradient(0,-27,0,27,new int[]{0xff515156,0xffdfdfe0,0xff696969,0xff171719,0xff535356},null,Shader.TileMode.CLAMP);
 private final Shader gold=new LinearGradient(-9,0,9,0,new int[]{0xff935905,0xffffda66,0xffeba91a,0xff854409},null,Shader.TileMode.CLAMP);
 private final Shader rubber=new RadialGradient(57,-14,46,0xff555559,0xff070708,Shader.TileMode.CLAMP);
 JackArt(Context c){super(c);setContentDescription("Black and yellow wired earphones");}
 void color(int value){paint.setShader(null);paint.setColor(value);}
 void bud(Canvas g){
  g.save();g.translate(98,42);g.rotate(-16);
  color(0xff545459);g.drawRoundRect(-3,46,3,104,3,3,paint);
  paint.setShader(rubber);g.drawRoundRect(15,-29,64,29,24,24,paint);
  color(0xff0c0c0d);g.drawOval(14,-29,46,29,paint);
  paint.setShader(metal);g.drawRoundRect(0,-26,34,26,9,9,paint);
  paint.setShader(gold);g.drawRoundRect(-8,16,8,54,4,4,paint);
  paint.setShader(metal);g.drawCircle(0,0,28,paint);
  color(0xff111114);g.drawCircle(0,0,25,paint);
  paint.setShader(metal);g.drawCircle(0,0,23,paint);
  color(0x7707070a);g.drawCircle(0,0,23,paint);g.restore();
 }
 protected void onDraw(Canvas g){
  float scale=Math.min(getWidth()/320f,getHeight()/140f);
  g.translate((getWidth()-320*scale)/2,0);g.scale(scale,scale);
  bud(g);g.save();g.translate(320,0);g.scale(-1,1);bud(g);g.restore();
  boolean animate=ValueAnimator.areAnimatorsEnabled();
  double t=animate?SystemClock.uptimeMillis()*.007:0;
  color(0xffffc443);
  for(int i=-8;i<=8;i++){
   float x=160+6*i,h=(float)(2+(10-Math.abs(i))*(.6+.4*Math.sin(t+i*1.4)));
   g.drawRoundRect(x-1.6f,114-h,x+1.6f,114+h,2,2,paint);
  }
  if(animate)postInvalidateOnAnimation();
 }
}
