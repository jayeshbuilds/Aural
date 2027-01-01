package app.aural.buds;
import android.bluetooth.BluetoothDevice;
import android.content.*;
// ACL broadcasts are protected by Android. Keep widget actions private.
public class Connection extends BroadcastReceiver {
 public void onReceive(Context c, Intent i){
  boolean up=BluetoothDevice.ACTION_ACL_CONNECTED.equals(i.getAction());
  if(!up&&!BluetoothDevice.ACTION_ACL_DISCONNECTED.equals(i.getAction()))return;
  if(c.checkSelfPermission("android.permission.BLUETOOTH_CONNECT")!=0)return;
  if(i.getIntExtra(BluetoothDevice.EXTRA_TRANSPORT,0)==BluetoothDevice.TRANSPORT_LE)return;
  BluetoothDevice d=i.getParcelableExtra(BluetoothDevice.EXTRA_DEVICE);
  if(d==null||!Link.matches(d))return;
  PendingResult pending=goAsync();
  if(!up)Popup.hideBluetooth();
  boolean background=up&&Link.screen==null;
  // Keep the broadcast alive until both the card and the read finish, bounded by Link.
  java.util.concurrent.atomic.AtomicInteger parts=new java.util.concurrent.atomic.AtomicInteger(2);
  Runnable done=()->{if(parts.decrementAndGet()==0)pending.finish();};
  boolean visible=background&&Popup.show(c.getApplicationContext(),done);
  if(!visible)done.run();
  Link.run(c,up?"read":"disconnect",null,background&&!visible,done);
 }
}
