package ir.mrtamper.mobino;
import android.app.*;
import android.content.Intent;
import android.net.Uri;
import android.view.*;
import android.webkit.*;
import android.widget.*;
import org.json.JSONArray;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;

final class Account {
 final NativeShop shop;
 final MainActivity a;
 Account(NativeShop s){shop=s;a=s.a;}
 void show(){open(false,0);}
 void checkout(JSONArray unused){open(true,0);}
 private boolean store(Uri u){return "https".equals(u.getScheme())&&"mobile.mr-tamper.ir".equals(u.getEncodedAuthority());}
 private boolean gateway(Uri u){return "https".equals(u.getScheme())&&Arrays.asList("www.zarinpal.com","zarinpal.com","payment.zarinpal.com").contains(u.getEncodedAuthority())&&u.getPath()!=null&&u.getPath().startsWith("/pg/StartPay/");}
 void open(boolean cart,int add){
  Dialog panel=new Dialog(a,android.R.style.Theme_Material_Light_NoActionBar);
  LinearLayout root=a.box(false);root.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);root.setBackgroundColor(0xfff6f7fb);
  LinearLayout bar=a.box(true);a.paint(bar,a.ink);
  TextView title=a.label(cart?"سبد خرید":"حساب موبینو",18);title.setTextColor(0xffffffff);a.flex(bar,title);
  bar.addView(a.ui.button("بازگشت به فروشگاه",0,0xffffcca6,v->panel.dismiss()));root.addView(bar);
  ProgressBar progress=new ProgressBar(a,null,android.R.attr.progressBarStyleHorizontal);root.addView(progress,-1,a.dp(4));
  WebView web=new WebView(a);root.addView(web,new LinearLayout.LayoutParams(-1,0,1));
  WebSettings settings=web.getSettings();settings.setJavaScriptEnabled(true);settings.setDomStorageEnabled(true);settings.setAllowFileAccess(false);settings.setAllowContentAccess(false);settings.setMixedContentMode(WebSettings.MIXED_CONTENT_NEVER_ALLOW);settings.setCacheMode(WebSettings.LOAD_NO_CACHE);settings.setUserAgentString(settings.getUserAgentString()+" MobinoAndroid/1.6");
  CookieManager.getInstance().setAcceptThirdPartyCookies(web,false);
  web.setWebChromeClient(new WebChromeClient(){public void onProgressChanged(WebView v,int n){progress.setProgress(n);progress.setVisibility(n==100?View.GONE:View.VISIBLE);}});
  web.setWebViewClient(new WebViewClient(){
   public boolean shouldOverrideUrlLoading(WebView v,WebResourceRequest r){Uri u=r.getUrl();if(!r.isForMainFrame())return !store(u);
    if(store(u))return false;
    if(gateway(u)&&"GET".equals(r.getMethod())){
     new AlertDialog.Builder(a).setTitle("پرداخت امن در زرین‌پال").setMessage("برای پرداخت به مرورگر می‌روید. نتیجه پرداخت در سایت فروشگاه نمایش داده می‌شود.").setNegativeButton("انصراف",null).setPositiveButton("رفتن به درگاه",(d,i)->{try{a.startActivity(new Intent(Intent.ACTION_VIEW,u));panel.dismiss();}catch(Exception ex){shop.toast("مرورگر در دسترس نیست");}}).show();
    }else shop.toast("این مقصد در فهرست درگاه‌های مجاز نیست");return true;
   }
   public WebResourceResponse shouldInterceptRequest(WebView v,WebResourceRequest r){if(r.isForMainFrame()&&!store(r.getUrl()))return new WebResourceResponse("text/plain","UTF-8",new java.io.ByteArrayInputStream("انتقال پشتیبانی نمی‌شود".getBytes(StandardCharsets.UTF_8)));return null;}
   public void onPageFinished(WebView v,String url){CookieManager.getInstance().flush();}
   public void onReceivedError(WebView v,WebResourceRequest r,WebResourceError e){if(r.isForMainFrame())shop.toast("ارتباط برقرار نشد. قبل از تکرار خرید، سبد را بررسی کنید.");}
  });
  panel.setContentView(root);panel.setOnDismissListener(d->{web.stopLoading();root.removeView(web);web.destroy();});panel.show();panel.getWindow().setLayout(-1,-1);
  String url=MainActivity.SITE+"?mba_screen="+(cart?"cart":"account");
  if(add>0)web.postUrl(url,("add-to-cart="+add+"&quantity=1").getBytes(StandardCharsets.UTF_8));else web.loadUrl(url);
 }
}
