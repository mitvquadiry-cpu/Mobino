package ir.mrtamper.mobino;
import android.net.*;
import android.view.View;
import android.widget.*;

final class ConnectionBar {
 private MainActivity a;
 private ConnectivityManager manager;
 private LinearLayout strip;
 private TextView message,button;
 private Runnable pending;
 private boolean offline,watching;
 private int ticket;
 private final ConnectivityManager.NetworkCallback callback=new ConnectivityManager.NetworkCallback(){
  @Override public void onLost(Network n){update();}
  @Override public void onCapabilitiesChanged(Network n,NetworkCapabilities caps){update();}
  private void update(){a.runOnUiThread(()->{if(watching&&!a.isDestroyed())refresh(true);});}
 };
 void mount(MainActivity activity,LinearLayout root){
  a=activity;manager=a.getSystemService(ConnectivityManager.class);
  strip=a.box(true);strip.setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_POLITE);
  message=a.label("",13);message.setTypeface(a.ui.bold);a.flex(strip,message);
  button=a.ui.button("تلاش دوباره",0,0xff873907,v->retry());button.setTypeface(a.ui.bold);
  strip.addView(button);root.addView(strip,-1,-2);refresh(false);
 }
 void start(){if(!watching){manager.registerDefaultNetworkCallback(callback);watching=true;}refresh(true);}
 void stop(){if(watching){watching=false;manager.unregisterNetworkCallback(callback);}}
 void reset(){pending=null;refresh(false);}
 void failed(Runnable action){
  pending=action;ticket=a.generation;
  View busy=a.list.findViewWithTag("catalog-loading");if(busy!=null)busy.setVisibility(View.GONE);
  refresh(false);
 }
 private void retry(){
  Runnable action=pending;pending=null;refresh(false);
  if(action!=null&&ticket==a.generation)action.run();
 }
 private void refresh(boolean reconnect){
  NetworkCapabilities caps=manager.getNetworkCapabilities(manager.getActiveNetwork());
  boolean wasOffline=offline;
  offline=caps==null||!caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED);
  if(ticket!=a.generation)pending=null;
  strip.setVisibility(offline||pending!=null?View.VISIBLE:View.GONE);
  button.setVisibility(pending==null?View.GONE:View.VISIBLE);
  a.paint(strip,offline?0xffffedd6:0xffffe7e5);
  message.setTextColor(offline?0xff783b08:0xff902621);
  message.setText(offline?"آفلاین هستید؛ اینترنت را بررسی کنید":"ارتباط با فروشگاه برقرار نشد");
  if(reconnect&&wasOffline&&!offline&&pending!=null)retry();
 }
}
