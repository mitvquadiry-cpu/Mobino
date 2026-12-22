package ir.mrtamper.mobino;
import android.app.*;
import android.os.*;
import android.content.*;
import android.net.Uri;
import android.view.*;
import android.webkit.*;
import android.widget.*;
import java.net.URI;

public class MainActivity extends Activity {
 static final String HOST="mobile.mr-tamper.ir", HOME="https://"+HOST+"/";
 WebView web; boolean bank;
 @Override public void onCreate(Bundle state){
  super.onCreate(state);
  bank=state!=null&&state.getBoolean("bank");
  LinearLayout root=new LinearLayout(this);root.setOrientation(LinearLayout.VERTICAL);
  root.setFitsSystemWindows(true);
  ProgressBar bar=new ProgressBar(this,null,android.R.attr.progressBarStyleHorizontal);
  root.addView(bar,-1,8);
  web=new WebView(this);root.addView(web,new LinearLayout.LayoutParams(-1,0,1));setContentView(root);
  WebSettings s=web.getSettings();s.setJavaScriptEnabled(true);s.setDomStorageEnabled(true);
  s.setAllowFileAccess(false);s.setAllowContentAccess(false);s.setMixedContentMode(WebSettings.MIXED_CONTENT_NEVER_ALLOW);
  s.setUserAgentString(s.getUserAgentString()+" MobinoAndroid/1");
  CookieManager.getInstance().setAcceptThirdPartyCookies(web,false);
  web.setWebChromeClient(new WebChromeClient(){public void onProgressChanged(WebView w,int p){bar.setProgress(p);bar.setVisibility(p==100?View.GONE:View.VISIBLE);}});
  web.setWebViewClient(new WebViewClient(){
   @Override public boolean shouldOverrideUrlLoading(WebView w,WebResourceRequest r){
    if(!r.isForMainFrame())return false;
    Uri u=r.getUrl(); URI address;
    try{address=URI.create(u.toString());}catch(Exception e){return true;}
    String h=address.getHost();
    if(!"https".equals(address.getScheme())||h==null||address.getRawUserInfo()!=null||(address.getPort()!=-1&&address.getPort()!=443))return true;
    if(HOST.equalsIgnoreCase(h))return false;
    boolean pay=("www.zarinpal.com".equalsIgnoreCase(h)||"zarinpal.com".equalsIgnoreCase(h))&&address.getPath().startsWith("/pg/StartPay/");
    if(!pay&&!r.hasGesture()){Toast.makeText(MainActivity.this,"نشانی انتقال پشتیبانی نمی‌شود",Toast.LENGTH_LONG).show();return true;}
    try{CookieManager.getInstance().flush();startActivity(new Intent(Intent.ACTION_VIEW,u).addCategory(Intent.CATEGORY_BROWSABLE));bank=pay;}
    catch(ActivityNotFoundException e){Toast.makeText(MainActivity.this,"مرورگر نصب نیست",Toast.LENGTH_LONG).show();}
    return true;
   }
   @Override public void onReceivedError(WebView w,WebResourceRequest r,WebResourceError error){
    if(r.isForMainFrame()&&!isFinishing())new AlertDialog.Builder(MainActivity.this).setMessage("اتصال به فروشگاه برقرار نشد. اگر پرداخت کرده‌اید، وضعیت سفارش را بررسی کنید.").setPositiveButton("خانه",(d,i)->web.loadUrl(HOME)).setNegativeButton("بستن",null).show();
   }
  });
  if(!bank)web.loadUrl(HOME);
 }
 @Override protected void onResume(){super.onResume();if(bank){bank=false;web.loadUrl(HOME+"?mobino_app_orders=1");web.clearHistory();}}
 @Override protected void onSaveInstanceState(Bundle b){b.putBoolean("bank",bank);super.onSaveInstanceState(b);}
 @Override public void onBackPressed(){if(web.canGoBack())web.goBack();else super.onBackPressed();}
 @Override protected void onPause(){CookieManager.getInstance().flush();super.onPause();}
 @Override protected void onDestroy(){web.destroy();super.onDestroy();}
}
