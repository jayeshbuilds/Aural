package app.aural.buds;

// Snapshot on start, then react only to unplugged -> plugged edges.
final class JackState {
 private boolean plugged;
 JackState(boolean initial){plugged=initial;}
 boolean inserted(boolean now,boolean inApp){
  boolean rise=now&&!plugged;
  plugged=now;
  return rise&&!inApp;
 }
}
