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
  return "zarinpal.com".equals(h)||"www.zarinpal.com".equals(h)||"payment.zarinpal.com".equals(h)||"mobile.mr-tamper.ir".equals(h);
 }
 void open(String url){
  if(!url.matches("https://((www|payment)\\.)?zarinpal\\.com/pg/StartPay/[A-Za-z0-9_-]+/?")){account.shop.toast("لینک درگاه معتبر نیست");return;}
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
