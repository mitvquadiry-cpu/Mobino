package ir.mrtamper.mobino;
import android.net.Uri;
import android.widget.*;
import org.json.*;
import java.util.Iterator;

final class Checkout {
 final Account acc; final MainActivity a; final JSONArray lines=new JSONArray();
 String address,rate="",method="",label;
 Checkout(NativeShop shop,JSONArray items){
  acc=shop.account;a=acc.a;
  for(int i=0;i<items.length();i++){
   JSONObject p=items.optJSONObject(i);
   lines.put(new JSONArray().put(p.optInt("id")).put(p.optInt("quantity")));
  }
 }
 void page(String title){acc.page(title);a.ui.tabs(2);}
 void start(){
  page("نشانی تحویل");
  acc.request("action=mba_native&op=panel",d->{
   if(d.has("login")){acc.panel(d);return;}
   acc.nonce=d.optString("nonce");LinearLayout box=acc.card();
   box.addView(a.label("موجودی کیف پول: "+d.optString("balance","—"),15));
   box.addView(a.label("با انتخاب نشانی، اقلام به سبد خالی حساب سایت منتقل می‌شوند.",14));
   for(String key:new String[]{"billing","shipping"}){
    String text=d.optString(key);if(text.trim().isEmpty())continue;
    box.addView(a.label(text,16));
    box.addView(a.action(key.equals("billing")?"ارسال به نشانی صورتحساب":"ارسال به نشانی تحویل",v->{address=key;label=text;estimate();}));
   }
   if(d.optString("billing").isEmpty())box.addView(a.label("نشانی صورتحساب را در سایت کامل کنید.",15));
  });
 }
 String body(String op){return acc.op(op,0)+"&lines="+Uri.encode(lines.toString())+"&address="+address+"&rate="+Uri.encode(rate)+"&method="+Uri.encode(method);}
 void options(LinearLayout box,JSONObject opts,boolean shipping){
  if(opts==null||opts.length()==0)return;
  box.addView(a.label(shipping?"روش ارسال":"روش پرداخت",17));
  for(Iterator<String> it=opts.keys();it.hasNext();){
   String k=it.next();boolean selected=k.equals(shipping?rate:method);
   box.addView(a.ui.button((selected?"✓ ":"")+opts.optString(k),0,selected?0xff00695c:a.ui.muted,v->{if(shipping){rate=k;method="";}else method=k;estimate();}));
  }
 }
 void estimate(){
  page("بررسی سفارش");
  acc.request(body("estimate"),d->{
   LinearLayout box=acc.card();rate=d.optString("rate");
   box.addView(a.label(label+"\n"+d.optString("items"),15));
   options(box,d.optJSONObject("rates"),true);options(box,d.optJSONObject("methods"),false);
   box.addView(a.label("مبلغ نهایی: "+d.optString("total"),19));
   if(method.isEmpty()||d.optJSONObject("methods")==null||!d.optJSONObject("methods").has(method))return;
   String url=d.optString("terms");
   if(url.startsWith("https://"))box.addView(a.ui.button("مطالعه قوانین فروشگاه",0,a.ui.muted,v->{try{a.startActivity(new android.content.Intent(android.content.Intent.ACTION_VIEW,Uri.parse(url)));}catch(android.content.ActivityNotFoundException ignored){}}));
   CheckBox agree=new CheckBox(a);agree.setText("قوانین فروشگاه و مبلغ نهایی را می‌پذیرم");box.addView(agree);
   box.addView(a.action("ثبت سفارش و پرداخت",v->{
    if(!agree.isChecked()){agree.setError("پذیرش قوانین لازم است");return;}
    page("در حال ثبت سفارش…");
    acc.request(body("submit")+"&key="+Uri.encode(d.optString("key")),r->{
     int id=r.optInt("id");if(id<=0){acc.show();return;}
     acc.shop.prefs.edit().remove("token").apply();
     if(r.optString("url").isEmpty())acc.result(id);else new Payment(acc,id).open(r.optString("url"));
    });
   }));
  });
 }
}
