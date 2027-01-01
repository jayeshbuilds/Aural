package app.aural.buds;

import static app.aural.buds.WidgetMix.*;
import android.app.*;
import android.appwidget.*;
import android.content.*;
import android.os.*;
import android.widget.RemoteViews;

public class SoundWidget extends AppWidgetProvider {
 static final Handler handler=new Handler(Looper.getMainLooper());
 static Runnable redraw;
 static String mix(Context c){return JackService.prefs(c).getString("mix",DEFAULT);}
 static void save(Context c,String curve,int pan,int width,int depth){
  String next=curve+","+pan+","+width+","+depth;
  SharedPreferences prefs=JackService.prefs(c);
  if(next.equals(prefs.getString("mix","")))return;
  int i=selected(next);
  prefs.edit().putString("mix",next).putString("preset",i<0?"Custom":names[i]).apply();
  Context app=c.getApplicationContext();
  if(redraw!=null)handler.removeCallbacks(redraw);
  redraw=()->draw(app);
  handler.postDelayed(redraw,160);
 }
 static PendingIntent action(Context c,String key){
  return PendingIntent.getBroadcast(c,0,new Intent(c,SoundWidget.class).setAction(key),PendingIntent.FLAG_IMMUTABLE);
 }
 static void draw(Context c){
  AppWidgetManager wm=AppWidgetManager.getInstance(c);
  String text=mix(c);
  String[] v=text.split(",");
  int index=selected(text),pan=Integer.parseInt(v[8]),depth=Integer.parseInt(v[10]);
  for(boolean big:new boolean[]{false,true}){
   ComponentName component=new ComponentName(c,big?SoundPanel.class:SoundWidget.class);
   if(wm.getAppWidgetIds(component).length==0)continue;
   RemoteViews r=new RemoteViews(c.getPackageName(),big?R.layout.sound_panel:R.layout.sound_chip);
   r.setTextViewText(R.id.current,index<0?"Custom":names[index]);
   r.setOnClickPendingIntent(R.id.current,action(c,"cycle"));
   r.setOnClickPendingIntent(R.id.soundOpen,PendingIntent.getActivity(c,1,JackService.launch(c),PendingIntent.FLAG_IMMUTABLE));
   if(big){
    r.setTextViewText(R.id.balance,pan==0?"Centre":(pan<0?"L ":"R ")+Math.abs(pan)+"%");
    r.setTextViewText(R.id.room,depth==0?"Stereo":"Room "+depth+"%");
    r.setOnClickPendingIntent(R.id.panLeft,action(c,"left"));
    r.setOnClickPendingIntent(R.id.panRight,action(c,"right"));
    r.setOnClickPendingIntent(R.id.balance,action(c,"centre"));
    r.setOnClickPendingIntent(R.id.room,action(c,"room"));
    r.setOnClickPendingIntent(R.id.bass,action(c,"bass"));
    r.setOnClickPendingIntent(R.id.flat,action(c,"flat"));
    r.setOnClickPendingIntent(R.id.voice,action(c,"voice"));
   }
   wm.updateAppWidget(component,r);
  }
 }
 public void onUpdate(Context c,AppWidgetManager manager,int[] ids){draw(c);}
 public void onReceive(Context c,Intent intent){
  String action=intent.getAction();
  if(action==null)return;
  String text=mix(c);
  String next=WidgetMix.change(text,action);
  if(next==null){super.onReceive(c,intent);return;}
  String[] v=next.split(",");
  String curve=String.join(",",java.util.Arrays.copyOf(v,8));
  int pan=Integer.parseInt(v[8]),width=Integer.parseInt(v[9]),depth=Integer.parseInt(v[10]);
  save(c,curve,pan,width,depth);
  PlayerEq.setCurve(EqCurve.parse(curve),pan,depth);
  draw(c);
  if(Link.screen!=null)Link.screen.syncMix();
 }
}
