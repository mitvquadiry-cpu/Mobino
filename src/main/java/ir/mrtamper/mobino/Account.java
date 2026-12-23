package ir.mrtamper.mobino;
import android.app.AlertDialog;
import android.graphics.drawable.GradientDrawable;
import android.text.InputType;
import android.widget.*;
import java.io.*;
import java.net.*;
import org.json.*;

final class Account {
 final NativeShop shop; final MainActivity a;
 final CookieManager jar=new CookieManager(null,CookiePolicy.ACCEPT_ORIGINAL_SERVER);
 final URI endpoint=URI.create(MainActivity.SITE+"wp-admin/admin-ajax.php");
 String nonce="";
 Account(NativeShop s){shop=s;a=s.a;}
 interface Done {void accept(JSONObject data);}
 void page(String title){
  ++a.generation;shop.inCart=true;a.ui.tabs(3);a.list.removeAllViews();a.scroll.scrollTo(0,0);a.list.addView(a.label(title,22));
 }
 LinearLayout card(){LinearLayout p=a.box(false);a.paint(p,0xffffffff);int d=a.dp(14);p.setPadding(d,d,d,d);LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,-2);lp.topMargin=d;a.list.addView(p,lp);return p;}
 void show(){page("حساب کاربری");request("action=mba_native&op=panel",this::panel);}
 void request(String body,Done done){
  int ticket=++a.generation;ProgressBar progress=new ProgressBar(a);a.list.addView(progress);
  shop.worker.execute(()->{
   JSONObject result=null;
   try{
    HttpURLConnection c=(HttpURLConnection)endpoint.toURL().openConnection();
    try{
     c.setInstanceFollowRedirects(false);c.setConnectTimeout(10000);c.setReadTimeout(25000);c.setDoOutput(true);c.setRequestMethod("POST");
     c.setRequestProperty("User-Agent","Android MobinoAndroid/1");c.setRequestProperty("Content-Type","application/x-www-form-urlencoded; charset=UTF-8");
     for(java.util.Map.Entry<String,java.util.List<String>> h:jar.get(endpoint,java.util.Collections.emptyMap()).entrySet())c.setRequestProperty(h.getKey(),String.join("; ",h.getValue()));
     try(OutputStream out=c.getOutputStream()){out.write(body.getBytes("UTF-8"));}
     int status=c.getResponseCode();jar.put(endpoint,c.getHeaderFields());
     if(status==403)jar.getCookieStore().removeAll();
     if(status==200){try(BufferedReader in=new BufferedReader(new InputStreamReader(c.getInputStream(),"UTF-8"))){StringBuilder b=new StringBuilder();String line;while((line=in.readLine())!=null)b.append(line);result=new JSONObject(b.toString());}}
    }finally{c.disconnect();}
   }catch(Exception ignored){}
   JSONObject r=result;a.runOnUiThread(()->{
    if(a.isDestroyed())return;a.list.removeView(progress);if(ticket!=a.generation)return;
    JSONObject data=r==null?null:r.optJSONObject("data");
    if(r==null||!r.optBoolean("success")){
     a.list.addView(a.label(data==null?"درخواست تأیید نشد. پیش از تکرار پرداخت، وضعیت سفارش را بررسی کنید.":a.clean(data.optString("message","ورود تأیید نشد")),15));
     a.list.addView(a.action("بررسی حساب",v->show()));return;
    }
    done.accept(data==null?new JSONObject():data);
   });
  });
 }
 void login(String csrf,String phone){
  boolean verify=!phone.isEmpty();page(verify?"تأیید شماره موبایل":"ورود به موبینو");LinearLayout p=card();
  p.addView(a.label(verify?"کد پیامک‌شده به ۰"+phone:"شماره موبایل حساب خود را وارد کنید",16));
  EditText input=new EditText(a);input.setHint(verify?"کد تأیید":"09xxxxxxxxx");input.setInputType(InputType.TYPE_CLASS_NUMBER|(verify?InputType.TYPE_NUMBER_VARIATION_PASSWORD:0));input.setSaveEnabled(false);p.addView(input);
  p.addView(a.action(verify?"تأیید و ورود":"ارسال کد",v->{
   StringBuilder b=new StringBuilder();for(char ch:input.getText().toString().toCharArray()){int n=Character.digit(ch,10);if(n>=0)b.append(n);}
   String num=verify?phone:b.toString().replaceFirst("^0","");
   if(!num.matches("9[0-9]{9}")||(verify&&(b.length()<4||b.length()>10))){shop.toast("ورودی را بررسی کنید");return;}
   v.setEnabled(false);
   request("action=digits_forms_ajax&type=login&digits_form="+csrf+"&action_type=phone&login_digt_countrycode=%2B98&digits_phone="+num+"&digits_step_1_type=sms_otp&digits_step_1_value="+(verify?b.toString():"&sub_action=sms_otp"),data->{
    if(data.optBoolean("verify_firebase")||(verify&&data.has("html"))){shop.toast("روش ورود فعلی به مرحله دیگری نیاز دارد");return;}
    if(verify)show();else login(csrf,num);
   });
  }));p.addView(a.action(verify?"تغییر شماره یا ارسال دوباره":"شروع دوباره",v->show()));
 }
 void panel(JSONObject data){
  if(data.has("login")){login(data.optString("login"),"");return;}
  nonce=data.optString("nonce");page(data.optString("name")+"، خوش آمدید");
  if(!data.optString("balance").isEmpty()){
   LinearLayout wallet=card();GradientDrawable g=new GradientDrawable(GradientDrawable.Orientation.TL_BR,new int[]{0xff075e65,0xff0c9286});g.setCornerRadius(a.dp(22));wallet.setBackground(g);
   for(String s:new String[]{"موجودی کیف پول",data.optString("balance")}){TextView t=a.label(s,s.equals("موجودی کیف پول")?14:23);t.setTextColor(0xffffffff);wallet.addView(t);}
   wallet.addView(a.action("تراکنش‌های اخیر",v->{JSONArray tx=data.optJSONArray("transactions");info("کیف پول",tx==null||tx.length()==0?"تراکنشی ثبت نشده":android.text.TextUtils.join("\n\n",array(tx)));}));
  }
  LinearLayout menu=a.box(true);a.list.addView(menu);a.flex(menu,a.action("مشخصات من",v->info("مشخصات من",data.optString("name")+"\n"+data.optString("phone")+"\n"+data.optString("email"))));
  a.flex(menu,a.action("نشانی‌ها",v->info("نشانی‌ها","صورتحساب\n"+data.optString("billing")+"\n\nارسال\n"+data.optString("shipping"))));
  a.list.addView(a.label("سفارش‌های من",20));JSONArray rows=data.optJSONArray("orders");
  if(rows==null||rows.length()==0)a.list.addView(a.label("هنوز سفارشی ندارید",15));
  else for(int i=0;i<rows.length();i++){
   JSONObject o=rows.optJSONObject(i);if(o==null)continue;LinearLayout p=card();String title="سفارش #"+o.optString("number");
   p.addView(a.label(title+"   •   "+o.optString("status"),16));p.addView(a.label(o.optString("total"),18));
   p.addView(a.action("مشاهده جزئیات",v->info(title,o.optString("items"))));
   if(o.optBoolean("pay"))p.addView(a.action("پرداخت سفارش",v->new AlertDialog.Builder(a).setTitle(title).setMessage("پرداخت "+o.optString("total")+" با زرین‌پال؟").setNegativeButton("انصراف",null).setPositiveButton("ادامه",(d,k)->{v.setEnabled(false);int id=o.optInt("id");request(op("pay",id),r->new Payment(this,id).open(r.optString("url")));}).show()));
  }
  a.list.addView(a.action("خروج از حساب",v->request(op("logout",0),r->{nonce="";jar.getCookieStore().removeAll();show();})));
 }
 String[] array(JSONArray ar){String[] s=new String[ar.length()];for(int i=0;i<s.length;i++)s[i]=ar.optString(i);return s;}
 void info(String title,String msg){new AlertDialog.Builder(a).setTitle(title).setMessage(msg).setPositiveButton("بستن",null).show();}
 String op(String name,int id){return "action=mba_native&op="+name+"&nonce="+nonce+"&order="+id;}
 void result(int id){page("نتیجه پرداخت");request(op("result",id),r->{LinearLayout p=card();p.addView(a.label(r.optBoolean("paid")?"پرداخت تأیید شد":"پرداخت تأیید نشده است",20));p.addView(a.label("سفارش #"+r.optString("number")+" • "+r.optString("status"),16));if(!r.optBoolean("paid"))p.addView(a.action("استعلام دوباره",v->result(id)));p.addView(a.action("سفارش‌های من",v->show()));});}
}
