package app.aural.buds;
import android.bluetooth.BluetoothDevice;
import android.content.*;
// ACL broadcasts are protected by Android. Keep widget actions private.
public class Connection extends BroadcastReceiver {
 public void onReceive(Context c, Intent i){
  boolean up=BluetoothDevice.ACTION_ACL_CONNECTED.equals(i.getAction());
  if(!up&&!BluetoothDevice.ACTION_ACL_DISCONNECTED.equals(i.getAction()))return;
  if(c.checkSelfPermission("android.permission.BLUETOOTH_CONNECT")!=0)return;
  BluetoothDevice d=i.getParcelableExtra(BluetoothDevice.EXTRA_DEVICE);
  if(d==null||!Link.matches(d))return;
  PendingResult pending=goAsync();
  Link.run(c,up?"read":"disconnect",null,up&&Link.screen==null,pending::finish);
 }
}
