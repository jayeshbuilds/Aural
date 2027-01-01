package app.aural.buds;

import android.media.audiofx.*;

final class Spatial {
 final int id;
 DynamicsProcessing balance;
 Virtualizer room;
 Spatial(int id){this.id=id;}

 boolean pan(int position){
  if(position==0){PlayerEq.release(balance);balance=null;return true;}
  try{
   if(balance==null){
    DynamicsProcessing.Config config=new DynamicsProcessing.Config.Builder(
     DynamicsProcessing.VARIANT_FAVOR_TIME_RESOLUTION,2,false,0,false,0,false,0,false).build();
    balance=new DynamicsProcessing(0,id,config);
   }
   if(!balance.hasControl()||balance.getChannelCount()!=2)throw new IllegalStateException();
   for(int i=0;i<2;i++){
    float gain=EqCurve.panDb(position,i);
    balance.setInputGainbyChannel(i,gain);
    if(Math.abs(balance.getInputGainByChannelIndex(i)-gain)>.5)throw new IllegalStateException();
   }
   if(balance.setEnabled(true)==AudioEffect.SUCCESS&&balance.getEnabled())return true;
  }catch(RuntimeException ignored){}
  PlayerEq.release(balance);balance=null;return false;
 }
 boolean depth(int amount){
  if(amount==0){PlayerEq.release(room);room=null;return true;}
  try{
   if(room==null)room=new Virtualizer(0,id);
   if(!room.hasControl()||!room.canVirtualize(android.media.AudioFormat.CHANNEL_OUT_STEREO,Virtualizer.VIRTUALIZATION_MODE_BINAURAL))throw new IllegalStateException();
   if(room.getStrengthSupported())room.setStrength((short)(amount*10));
   if(room.setEnabled(true)==AudioEffect.SUCCESS&&room.getEnabled()
     &&room.getVirtualizationMode()==Virtualizer.VIRTUALIZATION_MODE_BINAURAL)return true;
  }catch(RuntimeException ignored){}
  PlayerEq.release(room);room=null;return false;
 }
 void close(){PlayerEq.release(balance);PlayerEq.release(room);}
}
