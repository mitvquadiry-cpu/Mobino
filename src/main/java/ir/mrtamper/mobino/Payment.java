package ir.mrtamper.mobino;
import android.app.Dialog;
import android.net.Uri;
import android.view.*;
import android.webkit.*;
import android.widget.*;
import java.io.ByteArrayInputStream;

final class Payment {
 final Account account; final int id;
 Payment(Account account,int id){this.account=account;this.id=id;}
 boolean allowed(Uri u){
  if(!"https".equals(u.getScheme()))return false;
  String h=u.getEncodedAuthority();
  return "zarinpal.com".equals(h)||"www.zarinpal.com".equals(h)||"payment.zarinpal.com".equals(h)||"mobile.mr-tamper.ir".equals(h)||(h!=null&&h.matches("[a-zA-Z0-9-]+\\.shaparak\\.ir"));
 }
 boolean merchantPage(String s){return s!=null&&s.matches("https://mobile\\.mr-tamper\\.ir/\\?mba_go=[a-f0-9]{64}");}
 String resolve(String url){
  java.net.HttpURLConnection c=null;
  try{
   java.net.URI uri=java.net.URI.create(url);
   c=(java.net.HttpURLConnection)uri.toURL().openConnection();
   c.setInstanceFollowRedirects(false);c.setUseCaches(false);c.setConnectTimeout(10000);c.setReadTimeout(30000);
   c.setRequestProperty("User-Agent","Android MobinoAndroid/1");
   for(java.util.Map.Entry<String,java.util.List<String>> h:account.jar.get(uri,java.util.Collections.emptyMap()).entrySet())c.setRequestProperty(h.getKey(),String.join("; ",h.getValue()));
   c.setRequestProperty("X-Mobino-Payment","15");
   int code=c.getResponseCode();
   if(code==302||code==303||code==307||code==308){
    String dest=c.getHeaderField("Location");
    if(merchantPage(dest))return dest;
   }
  }catch(Exception ignored){}finally{if(c!=null)c.disconnect();}
  return "";
 }
 String orderLink(String url){
  try{
   // Bridge already checks the exact WooCommerce URL, ownership and pending state.
   // WooCommerce endpoints can be translated or supplied as query parameters.
   Uri link=Uri.parse(url.replace("&amp;","&"));
   if(id<=0||!allowed(link)||!"mobile.mr-tamper.ir".equals(link.getEncodedAuthority())||link.getFragment()!=null)return "";
   String path=link.getPath();
   if(path==null||path.contains("\\")||path.contains("/../")||path.contains("/./"))return "";
   java.util.List<String> keys=link.getQueryParameters("key");
   if(keys.size()!=1||!keys.get(0).matches("wc_order_[A-Za-z0-9_-]+"))return "";
   String number=String.valueOf(id);
   java.util.List<String> orders=link.getQueryParameters("order-pay");
   boolean matches=orders.isEmpty()?number.equals(link.getLastPathSegment()):
     orders.size()==1&&number.equals(orders.get(0))&&!link.getPathSegments().contains("order-pay");
   return matches?java.net.URI.create(link.toString()).toASCIIString():"";
  }catch(IllegalArgumentException e){return "";}
 }
 void open(String url){
  String orderUrl=orderLink(url);
  if(!orderUrl.isEmpty()){
   MainActivity screen=account.a;account.page("اتصال به زرین‌پال");int ticket=++screen.generation;
   screen.list.addView(new ProgressBar(screen));
   account.shop.worker.execute(()->{
    String link=resolve(orderUrl);
    screen.runOnUiThread(()->{
     if(screen.isDestroyed()||screen.isFinishing()||screen.generation!=ticket)return;
     if(link.isEmpty()){account.shop.toast("انتقال به درگاه انجام نشد؛ وضعیت سفارش را بررسی کنید");account.result(id);}
     else open(link);
    });
   });return;
  }
  if(!merchantPage(url)){account.shop.toast("نشانی پرداخت سفارش #"+id+" تأیید نشد (A12)؛ وضعیت سفارش را بررسی کنید");if(id>0)account.result(id);return;}
  MainActivity a=account.a;
  android.content.Intent tab=new android.content.Intent(android.content.Intent.ACTION_VIEW,Uri.parse(url));
  tab.addCategory(android.content.Intent.CATEGORY_BROWSABLE);
  android.os.Bundle extras=new android.os.Bundle();
  extras.putBinder("android.support.customtabs.extra.SESSION",null);
  tab.putExtras(extras);
  try{
   a.paymentReturn=()->account.result(id);
   a.startActivity(tab);
   return;
  }catch(android.content.ActivityNotFoundException e){a.paymentReturn=null;}
  Dialog d=new Dialog(a,android.R.style.Theme_Material_Light_NoActionBar);LinearLayout root=a.box(false);d.setContentView(root);
  root.setOnApplyWindowInsetsListener((v,i)->{v.setPadding(0,i.getSystemWindowInsetTop(),0,i.getSystemWindowInsetBottom());return i;});
  TextView header=a.action("بستن درگاه و بررسی سفارش",v->d.dismiss());root.addView(header);
  TextView host=a.label("زرین‌پال",14);root.addView(host);
  WebView w=new WebView(a);root.addView(w,new LinearLayout.LayoutParams(-1,0,1));
  WebSettings settings=w.getSettings();settings.setJavaScriptEnabled(true);settings.setAllowFileAccess(false);settings.setAllowContentAccess(false);settings.setMixedContentMode(WebSettings.MIXED_CONTENT_NEVER_ALLOW);settings.setCacheMode(WebSettings.LOAD_NO_CACHE);
  settings.setDomStorageEnabled(true);
  CookieManager.getInstance().setAcceptThirdPartyCookies(w,false);
  TextView browser=a.action("درگاه باز نشد؟ ادامه در مرورگر",button->{
   try{
    a.startActivity(new android.content.Intent(android.content.Intent.ACTION_VIEW,Uri.parse(url)).addCategory(android.content.Intent.CATEGORY_BROWSABLE));
    w.stopLoading();w.setVisibility(View.GONE);button.setVisibility(View.GONE);
    host.setText("پس از بازگشت، بررسی وضعیت سفارش را بزنید.");header.setText("بررسی وضعیت سفارش");
   }catch(android.content.ActivityNotFoundException e){host.setText("مرورگر در دسترس نیست");}
  });
  root.addView(browser,2);browser.setVisibility(View.GONE);
  Runnable fallback=()->{if(d.isShowing()&&w.getVisibility()==View.VISIBLE)browser.setVisibility(View.VISIBLE);};
  host.setText("در حال اتصال به زرین‌پال…");
  w.setWebViewClient(new WebViewClient(){
   public boolean shouldOverrideUrlLoading(WebView v,WebResourceRequest r){if(allowed(r.getUrl()))return false;if(r.isForMainFrame())host.setText("مقصد خارج از فهرست مجاز است");return true;}
   public WebResourceResponse shouldInterceptRequest(WebView v,WebResourceRequest r){
    Uri resource=r.getUrl();String authority=resource.getEncodedAuthority();
    if(allowed(resource)||(!r.isForMainFrame()&&"https".equals(resource.getScheme())&&authority!=null&&authority.matches("(?:[A-Za-z0-9-]+\\.)+zarinpal\\.com")))return null;
    return new WebResourceResponse("text/plain","UTF-8",new ByteArrayInputStream(new byte[0]));
   }
   public void onReceivedError(WebView v,WebResourceRequest r,WebResourceError error){
    if(r.isForMainFrame()&&v.getVisibility()==View.VISIBLE){host.setText("خطای اتصال به درگاه: "+error.getErrorCode());fallback.run();}
   }
   public void onReceivedHttpError(WebView v,WebResourceRequest r,WebResourceResponse response){
    if(r.isForMainFrame()&&v.getVisibility()==View.VISIBLE){host.setText("خطای درگاه: HTTP "+response.getStatusCode());fallback.run();}
   }
   public void onPageStarted(WebView v,String s,android.graphics.Bitmap b){Uri u=Uri.parse(s);if(!allowed(u)){v.stopLoading();host.setText("نشانی غیرمجاز");return;}if(v.getVisibility()==View.GONE)return;host.setText(u.getHost());boolean back="mobile.mr-tamper.ir".equals(u.getHost())&&!url.equals(s);v.setVisibility(back?View.INVISIBLE:View.VISIBLE);if(back||u.getHost().endsWith(".shaparak.ir")){v.removeCallbacks(fallback);browser.setVisibility(View.GONE);}}
   public void onPageFinished(WebView v,String s){if(!url.equals(s)&&"mobile.mr-tamper.ir".equals(Uri.parse(s).getEncodedAuthority()))d.dismiss();}
  });
  d.setOnDismissListener(x->{w.removeCallbacks(fallback);w.stopLoading();root.removeView(w);w.destroy();if(!a.isFinishing()&&!a.isDestroyed())account.result(id);});d.show();w.postDelayed(fallback,12000);w.loadUrl(url);
 }
}
