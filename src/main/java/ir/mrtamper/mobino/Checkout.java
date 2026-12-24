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
   if(d.has("login")){acc.login(d.optString("login"),"",this::start);return;}
   acc.nonce=d.optString("nonce");LinearLayout box=acc.card();
   box.addView(a.label("موجودی کیف پول: "+d.optString("balance","—"),15));
   box.addView(a.label("اگر سبد سایت متفاوت باشد، قبل از جایگزینی هر دو سبد را می‌بینید.",14));
   for(String key:new String[]{"billing","shipping"}){
    String text=d.optString(key);if(text.trim().isEmpty())continue;
    box.addView(a.label(text,16));
    box.addView(a.action(key.equals("billing")?"ارسال به نشانی صورتحساب":"ارسال به نشانی تحویل",v->{address=key;label=text;estimate();}));
   }
   if(d.optString("billing").isEmpty())box.addView(a.label("نشانی صورتحساب را در سایت کامل کنید.",15));
  });
 }
 String body(String op){return acc.op(op,0)+"&lines="+Uri.encode(lines.toString())+"&address="+address+"&rate="+Uri.encode(rate)+"&payment_method="+Uri.encode(method);}
 void options(LinearLayout box,JSONObject opts,boolean shipping){
  if(opts==null||opts.length()==0)return;
  box.addView(a.label(shipping?"روش ارسال":"روش پرداخت",17));
  for(Iterator<String> it=opts.keys();it.hasNext();){
   String k=it.next();boolean selected=k.equals(shipping?rate:method);
   TextView choice=a.ui.button((selected?"✓  ":"")+opts.optString(k),0,selected?0xff00695c:a.ink,v->{if(selected)return;if(shipping){rate=k;method="";}else method=k;estimate();});
   choice.setTextSize(14);choice.setGravity(android.view.Gravity.RIGHT|android.view.Gravity.CENTER_VERTICAL);choice.setPadding(a.dp(12),a.dp(8),a.dp(12),a.dp(8));a.paint(choice,selected?0xffdef2ec:0xfff4f6f9);
   LinearLayout.LayoutParams gap=new LinearLayout.LayoutParams(-1,-2);gap.bottomMargin=a.dp(6);box.addView(choice,gap);
  }
 }
 void estimate(){estimate("");}
 void estimate(String replace){
  page("بررسی سفارش");
  acc.request(body("estimate")+"&replace="+Uri.encode(replace),d->{
   String token=d.optString("conflict");
   if(!token.isEmpty()){
    LinearLayout site=acc.card();
    site.addView(a.label("سبد فعلی سایت",18));
    site.addView(a.label(d.optString("site"),15));
    LinearLayout app=acc.card();
    app.addView(a.label("سبد برنامه",18));
    app.addView(a.label(d.optString("app"),15));
    app.addView(a.label("با جایگزینی، فقط اقلام و تعداد سبد برنامه در سایت می‌مانند، حتی اگر خرید را کامل نکنید. هنوز سفارشی ثبت نمی‌شود.",14));
    app.addView(a.action("جایگزینی سبد سایت و ادامه",v->{v.setEnabled(false);rate="";method="";estimate(token);}));
    app.addView(a.ui.button("انصراف و بازگشت به سبد",0,a.ink,v->acc.shop.cart("",0,"")));
    return;
   }
   rate=d.optString("rate");
   JSONObject methods=d.optJSONObject("methods");
   if(method.isEmpty()&&methods!=null&&methods.length()==1&&!methods.has("wallet")){
    String only=methods.keys().next();
    if(!only.isEmpty()){method=only;estimate();return;}
   }
   LinearLayout box=acc.card();
   box.addView(a.label(label+"\n"+d.optString("items"),15));
   options(box,d.optJSONObject("rates"),true);options(box,d.optJSONObject("methods"),false);
   TextView total=a.label("مبلغ نهایی: "+d.optString("total"),18);total.setTextColor(0xff006b61);box.addView(total);
   if(!d.optString("issue").isEmpty())box.addView(a.label(d.optString("issue"),14));
   if(methods==null||methods.length()==0)return;
   if(method.isEmpty()||!methods.has(method)){box.addView(a.label("برای ادامه، روش پرداخت را انتخاب کنید.",14));return;}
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
