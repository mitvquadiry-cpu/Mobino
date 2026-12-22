package ir.mrtamper.mobino;
import android.net.Uri;
import android.content.Intent;
import android.widget.EditText;
import android.text.InputType;
import android.view.View;
import org.json.*;
import java.net.*;
import java.io.*;
import java.util.StringJoiner;

final class Account {
 final NativeShop shop;
 final MainActivity a;
 final String site="https://mobile.mr-tamper.ir/";
 String code="";
 Account(NativeShop s){shop=s;a=s.a;}
 void open(String target,String basket){
  Uri.Builder u=Uri.parse(site).buildUpon().appendQueryParameter("mba_go",target);
  if(basket!=null)u.appendQueryParameter("basket",basket);
  try{a.startActivity(new Intent(Intent.ACTION_VIEW,u.build()));}catch(Exception e){shop.toast("مرورگر در دسترس نیست");}
 }
 void checkout(JSONArray items){
  StringJoiner rows=new StringJoiner(",");
  try{if(items.length()>50)throw new IOException();
   for(int i=0;i<items.length();i++){JSONObject o=items.getJSONObject(i);rows.add(o.getInt("id")+":"+o.getInt("quantity"));}
   open("checkout",rows.toString());
  }catch(Exception e){shop.toast("انتقال سبد ممکن نیست؛ حداکثر ۵۰ ردیف مجاز است.");}
 }
 void show(){shop.inCart=true;++a.generation;a.list.removeAllViews();a.scroll.scrollTo(0,0);
  a.list.addView(a.label("حساب موبینو",22));
  if(code.isEmpty()){
   a.list.addView(a.label("در مرورگر وارد شوید و کد خصوصی مشاهده حساب را بگیرید. این کد با پیامک ورود فرق دارد و فقط ۱۵ دقیقه معتبر است.",15));
   a.list.addView(a.action("ورود پیامکی و دریافت کد در مرورگر",v->open("pair",null)));
   EditText field=new EditText(a);field.setHint("کد خصوصی حساب");field.setSingleLine();field.setSaveEnabled(false);field.setImportantForAutofill(View.IMPORTANT_FOR_AUTOFILL_NO);field.setInputType(InputType.TYPE_CLASS_TEXT|InputType.TYPE_TEXT_VARIATION_PASSWORD);a.list.addView(field);
   a.list.addView(a.action("نمایش حساب",v->{String key=field.getText().toString().trim();if(!key.matches("[0-9a-f]{48}")){shop.toast("کد خصوصی را کامل وارد کنید");return;}field.setText("");code=key;show();}));
  }else{
   a.list.addView(a.action("تازه‌سازی",v->show()));
   a.list.addView(a.action("قطع دسترسی برنامه",v->{String key=code;code="";show();load(key,true);}));
  }
  a.list.addView(a.label("خدمات سایت در مرورگر",16));
  a.list.addView(a.action("ویرایش حساب",v->open("profile",null)));
  a.list.addView(a.action("پیگیری و جزئیات سفارش‌ها",v->open("orders",null)));
  a.list.addView(a.action("شارژ کیف پول",v->open("wallet",null)));
  if(!code.isEmpty())load(code,false);
 }
 void load(String key,boolean revoke){int ticket=a.generation;
  shop.worker.execute(()->{try{
   HttpURLConnection c=(HttpURLConnection)new URL(site+"wp-json/mobino/v1/summary").openConnection();
   try{c.setRequestMethod("POST");c.setInstanceFollowRedirects(false);c.setUseCaches(false);c.setConnectTimeout(10000);c.setReadTimeout(15000);c.setRequestProperty("X-Mobino-Read",key);
    c.setRequestProperty("Content-Type","application/x-www-form-urlencoded");c.setDoOutput(true);try(OutputStream out=c.getOutputStream()){out.write((revoke?"revoke=1":"revoke=0").getBytes("UTF-8"));}
    if(c.getResponseCode()!=200)throw new IOException();
    try(BufferedReader in=new BufferedReader(new InputStreamReader(c.getInputStream(),"UTF-8"))){StringBuilder text=new StringBuilder();String line;while((line=in.readLine())!=null)text.append(line);JSONObject data=new JSONObject(text.toString());
     if(revoke){if(!data.getBoolean("ok"))throw new IOException();return;}
     String name=data.getString("name");JSONArray orders=data.getJSONArray("orders"),tx=data.getJSONArray("transactions");
     a.runOnUiThread(()->{if(ticket!=a.generation||a.isDestroyed())return;
      a.list.addView(a.label(name,20),1);a.list.addView(a.label(data.isNull("balance")?"موجودی در دسترس نیست":"موجودی: "+data.optString("balance"),17),2);
      section("آخرین سفارش‌ها",orders);section("گردش اخیر کیف پول",tx);
     });
    }
   }finally{c.disconnect();}
  }catch(Exception e){a.runOnUiThread(()->{if(a.isDestroyed())return;if(revoke){shop.toast("خروج محلی انجام شد؛ لغو سمت سرور تأیید نشد. از سایت نیز خارج شوید.");return;}if(ticket==a.generation){code="";show();shop.toast("کد یا اتصال افزونه را بررسی کنید.");}});}});
 }
 void section(String title,JSONArray rows){a.list.addView(a.label(title,19));if(rows.length()==0)a.list.addView(a.label("موردی برای نمایش نیست",14));for(int i=0;i<rows.length();i++)a.list.addView(a.label(rows.optString(i),15));}
}
