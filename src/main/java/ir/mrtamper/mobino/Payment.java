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
 String resolve(String url){
  java.net.HttpURLConnection c=null;
  try{
   java.net.URI uri=java.net.URI.create(url);
   c=(java.net.HttpURLConnection)uri.toURL().openConnection();
   c.setInstanceFollowRedirects(false);c.setUseCaches(false);c.setConnectTimeout(10000);c.setReadTimeout(30000);
   c.setRequestProperty("User-Agent","Android MobinoAndroid/1");
   for(java.util.Map.Entry<String,java.util.List<String>> h:account.jar.get(uri,java.util.Collections.emptyMap()).entrySet())c.setRequestProperty(h.getKey(),String.join("; ",h.getValue()));
   int code=c.getResponseCode();
   if(code==302||code==303||code==307||code==308){
    String dest=c.getHeaderField("Location");
    if(dest!=null&&dest.matches("https://((www|payment)\\.)?zarinpal\\.com/pg/StartPay/[A-Za-z0-9_-]+/?"))return dest;
   }
  }catch(Exception ignored){}finally{if(c!=null)c.disconnect();}
  return "";
 }
 String orderLink(String url){
  try{
   java.net.URI u=java.net.URI.create(url.replace("&amp;","&"));
   if(id<=0||!"https".equals(u.getScheme())||!"mobile.mr-tamper.ir".equals(u.getRawAuthority())||u.getRawFragment()!=null)return "";
   String path=u.getPath();
   if(path==null||!path.matches("/(?:[\\p{L}\\p{M}\\p{N}_~.‌-]+/)*order-pay/"+id+"/?")||path.contains("/../")||path.contains("/./"))return "";
   String query=u.getRawQuery();
   if(query==null)return "";
   boolean key=false;
   for(String part:query.split("&",-1)){
    if(part.matches("key=wc_order_[A-Za-z0-9_-]+")){if(key)return "";key=true;}
    else if(!part.matches("[A-Za-z0-9_-]+=[A-Za-z0-9_%.+~-]*")||part.startsWith("key="))return "";
   }
   return key?u.toASCIIString():"";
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
  if(!url.matches("https://((www|payment)\\.)?zarinpal\\.com/pg/StartPay/[A-Za-z0-9_-]+/?")){account.shop.toast("نشانی پرداخت سفارش #"+id+" تأیید نشد (A12)؛ وضعیت سفارش را بررسی کنید");if(id>0)account.result(id);return;}
  MainActivity a=account.a;Dialog d=new Dialog(a,android.R.style.Theme_Material_Light_NoActionBar);LinearLayout root=a.box(false);d.setContentView(root);
  root.setOnApplyWindowInsetsListener((v,i)->{v.setPadding(0,i.getSystemWindowInsetTop(),0,i.getSystemWindowInsetBottom());return i;});
  TextView header=a.action("بستن درگاه و بررسی سفارش",v->d.dismiss());root.addView(header);
  TextView host=a.label("زرین‌پال",14);root.addView(host);
  WebView w=new WebView(a);root.addView(w,new LinearLayout.LayoutParams(-1,0,1));
  WebSettings settings=w.getSettings();settings.setJavaScriptEnabled(true);settings.setAllowFileAccess(false);settings.setAllowContentAccess(false);settings.setMixedContentMode(WebSettings.MIXED_CONTENT_NEVER_ALLOW);settings.setCacheMode(WebSettings.LOAD_NO_CACHE);
  CookieManager.getInstance().setAcceptThirdPartyCookies(w,false);
  w.setWebViewClient(new WebViewClient(){
   public boolean shouldOverrideUrlLoading(WebView v,WebResourceRequest r){if(allowed(r.getUrl()))return false;if(r.isForMainFrame())host.setText("مقصد خارج از فهرست مجاز است");return true;}
   public WebResourceResponse shouldInterceptRequest(WebView v,WebResourceRequest r){return allowed(r.getUrl())?null:new WebResourceResponse("text/plain","UTF-8",new ByteArrayInputStream(new byte[0]));}
   public void onPageStarted(WebView v,String s,android.graphics.Bitmap b){Uri u=Uri.parse(s);if(!allowed(u)){v.stopLoading();host.setText("نشانی غیرمجاز");return;}host.setText(u.getHost());if("mobile.mr-tamper.ir".equals(u.getHost()))v.setVisibility(View.INVISIBLE);}
   public void onPageFinished(WebView v,String s){if("mobile.mr-tamper.ir".equals(Uri.parse(s).getEncodedAuthority()))d.dismiss();}
  });
  d.setOnDismissListener(x->{w.stopLoading();root.removeView(w);w.destroy();if(!a.isFinishing()&&!a.isDestroyed())account.result(id);});d.show();w.loadUrl(url);
 }
}
