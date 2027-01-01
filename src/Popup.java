package app.aural.buds;
import android.app.KeyguardManager;
import android.content.Context;
import android.graphics.*;
import android.graphics.drawable.GradientDrawable;
import android.hardware.display.DisplayManager;
import android.os.*;
import android.provider.Settings;
import android.view.*;
import android.view.animation.*;
import android.widget.*;
import android.animation.*;
import static android.view.WindowManager.LayoutParams.*;

final class Popup {
 private static Popup active;
 private final boolean wired;
 static void hideBluetooth(){if(active!=null&&!active.wired)hide();}
 static void hideJack(){if(active!=null&&active.wired)hide();}
 static boolean jack(Context c,boolean preview){
  if(!JackService.enabled(c))return false;
  hide();
  try{
   if(!c.getSystemService(PowerManager.class).isInteractive()||c.getSystemService(KeyguardManager.class).isKeyguardLocked())return false;
   Popup p=new Popup(c,()->{},true,preview);p.display();active=p;return true;
  }catch(RuntimeException unavailable){return false;}
 }
 private final Context c;
 private final WindowManager manager;
 private final LinearLayout root;
 private final ImageView[] buds=new ImageView[2];
 private final TextView caption;
 private final TextView title;
 private final TextView[] levels=new TextView[2];
 private final Meter[] meter=new Meter[2];
 private final Handler handler=new Handler(Looper.getMainLooper());
 private final Runnable finish;
 static boolean enabled(Context c){return Settings.canDrawOverlays(c)&&c.getSharedPreferences("popup",0).getBoolean("enabled",false);}
 static boolean show(Context c,Runnable finish){
  if(active!=null)return false;
  try{
   if(!enabled(c)||!c.getSystemService(PowerManager.class).isInteractive()||c.getSystemService(KeyguardManager.class).isKeyguardLocked())return false;
   Popup p=new Popup(c,finish,false,false);p.display();active=p;return true;
  }catch(RuntimeException unavailable){return false;}
 }
 static boolean preview(Context app,int[] data){
  hide();
  if(!show(app,()->{}))return false;
  active.caption.setText("Overlay preview   ·   Tap to dismiss");
  status(data);
  return true;
 }
 static void status(int[] data){if(active!=null&&!active.wired&&data!=null)active.fill(data);}
 static void hide(){if(active!=null)active.remove();}
 int dp(float n){return Math.round(n*c.getResources().getDisplayMetrics().density);}
 TextView label(String s,int size,int color){
  TextView t=new TextView(c);t.setText(s);t.setTextSize(size);t.setTextColor(color);t.setGravity(Gravity.CENTER);t.setIncludeFontPadding(false);return t;
 }
 Popup(Context app,Runnable finish,boolean wired,boolean preview){
  this.wired=wired;
  this.finish=finish;
  Display d=app.getSystemService(DisplayManager.class).getDisplay(Display.DEFAULT_DISPLAY);
  c=app.createWindowContext(d,TYPE_APPLICATION_OVERLAY,null);
  manager=c.getSystemService(WindowManager.class);
  root=new LinearLayout(c);root.setGravity(Gravity.CENTER);root.setOrientation(LinearLayout.VERTICAL);
  root.setPadding(dp(20),dp(13),dp(20),dp(20));
  GradientDrawable card=new GradientDrawable();card.setColor(0xff151517);card.setStroke(dp(1),0xff343437);card.setCornerRadius(dp(34));root.setBackground(card);
  root.setElevation(dp(10));
  TextView brand=label("●   A U R A L",11,wired?0xffffc443:0xffff5349);brand.setTypeface(Typeface.MONOSPACE);root.addView(brand);
  if(wired){
   title=label("Realme Buds 3",24,Color.WHITE);title.setTypeface(Typeface.DEFAULT_BOLD);root.addView(title);
   root.addView(new JackArt(c),-1,dp(136));
   String preset=JackService.prefs(app).getString("preset","Flat");
   root.addView(label("Aural EQ   ·   "+preset,15,0xffffc443));
   caption=label(preview?"Preview   ·   Tap to dismiss":"Connected   ·   3.5 mm   ·   Tap to open",12,0xffbabac0);
   caption.setPadding(0,dp(6),0,0);root.addView(caption);
   root.setOnClickListener(v->{
    if(!preview)try{app.startActivity(JackService.launch(app));}catch(RuntimeException ignored){}
    remove();
   });
   return;
  }
  title=label("R50i NC",24,Color.WHITE);title.setTypeface(Typeface.DEFAULT_BOLD);root.addView(title);
  LinearLayout row=new LinearLayout(c);row.setGravity(Gravity.CENTER);root.addView(row,-1,-2);
  Bitmap art=BitmapFactory.decodeResource(c.getResources(),R.drawable.earbud);
  for(int i=0;i<2;i++){
   LinearLayout col=new LinearLayout(c);col.setOrientation(LinearLayout.VERTICAL);col.setGravity(Gravity.CENTER);
   row.addView(col,new LinearLayout.LayoutParams(0,-2,1));
   ImageView bud=buds[i]=new ImageView(c);
   bud.setContentDescription(i==0?"Left earbud":"Right earbud");
   bud.setScaleType(ImageView.ScaleType.FIT_CENTER);
   if(art!=null){
    bud.setImageBitmap(art);
    bud.setScaleX(i==0?-1f:1f);
   }else{
    bud.setImageBitmap(Bitmap.createBitmap(Panel.art(),i*180,0,180,156));
   }
   GradientDrawable halo=new GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM,
     new int[]{0xff55555b,0xff303035,0x00151517});
   halo.setGradientType(GradientDrawable.RADIAL_GRADIENT);
   halo.setGradientRadius(dp(62));bud.setBackground(halo);
   bud.setPadding(dp(6),dp(7),dp(6),dp(7));
   col.addView(bud,dp(114),dp(118));
   levels[i]=label((i==0?"L":"R")+"  —",16,Color.WHITE);levels[i].setTypeface(Typeface.MONOSPACE);col.addView(levels[i]);
   meter[i]=new Meter(c);col.addView(meter[i],dp(72),dp(13));
  }
  caption=label("Bluetooth connected   ·   Tap to dismiss",12,0xffbabac0);
  root.addView(caption);
  root.setOnClickListener(v->remove());
 }
 void display(){
  int width=Math.min(dp(400),manager.getCurrentWindowMetrics().getBounds().width()-dp(24));
  WindowManager.LayoutParams params=new WindowManager.LayoutParams(width,WRAP_CONTENT,TYPE_APPLICATION_OVERLAY,
   FLAG_NOT_FOCUSABLE|FLAG_NOT_TOUCH_MODAL,PixelFormat.TRANSLUCENT);
  params.gravity=Gravity.BOTTOM|Gravity.CENTER_HORIZONTAL;params.y=dp(22);
  params.setTitle("Aural earbud connection");
  manager.addView(root,params);
  // The resting layout is always visible. Motion is optional, even if interrupted.
  root.post(()->{
   if(active!=this||!root.isAttachedToWindow()||!ValueAnimator.areAnimatorsEnabled())return;
   TranslateAnimation rise=new TranslateAnimation(0,0,dp(260),0);
   rise.setDuration(460);rise.setInterpolator(new OvershootInterpolator(.65f));
   root.startAnimation(rise);
   if(wired)return;
   for(int i=0;i<buds.length;i++){
    int direction=i==0?-1:1;
    AnimationSet entrance=new AnimationSet(true);
    entrance.addAnimation(new TranslateAnimation(dp(17*direction),0,0,0));
    entrance.addAnimation(new RotateAnimation(14*direction,0,Animation.RELATIVE_TO_SELF,.5f,Animation.RELATIVE_TO_SELF,.5f));
    entrance.setInterpolator(new OvershootInterpolator(.8f));entrance.setStartOffset(95+i*55);
    entrance.setDuration(490);buds[i].startAnimation(entrance);
   }
  });
  handler.postDelayed(()->{
   if(ValueAnimator.areAnimatorsEnabled())root.animate().alpha(0).translationY(dp(60)).setDuration(220).start();
  },wired?3780:4850);
  handler.postDelayed(this::remove,wired?4000:5150);
 }
 void fill(int[] s){
  for(int i=0;i<2;i++){
   levels[i].setText((i==0?"L":"R")+"  "+Wire.battery(s[2+i]));
   if(s[2+i]<=10)meter[i].setLevel(s[2+i]);
  }
 }
 void remove(){
  if(active!=this)return;
  active=null;handler.removeCallbacksAndMessages(null);
  try{manager.removeViewImmediate(root);}catch(RuntimeException ignored){}finally{finish.run();}
 }
 static final class Meter extends View{
  Paint p=new Paint(Paint.ANTI_ALIAS_FLAG);float amount;
  Meter(Context c){super(c);}
  void setLevel(int n){
   ValueAnimator v=ValueAnimator.ofFloat(amount,n/10f);v.setDuration(510);
   v.addUpdateListener(a->{amount=(float)a.getAnimatedValue();invalidate();});v.start();
  }
  protected void onDraw(Canvas canvas){
   int w=getWidth(),h=getHeight();p.setColor(0xff37373a);canvas.drawRoundRect(0,h*.24f,w,h*.54f,8,8,p);
   p.setColor(0xffff463e);canvas.drawRoundRect(0,h*.24f,w*amount,h*.54f,8,8,p);
  }
 }
}
