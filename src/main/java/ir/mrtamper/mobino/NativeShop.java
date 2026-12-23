package ir.mrtamper.mobino;
import android.app.*;
import android.widget.*;
import android.net.Uri;
import android.content.SharedPreferences;
import org.json.*;
import java.io.*;
import java.net.*;
import java.util.*;
import java.util.concurrent.*;
import java.math.BigDecimal;
import java.text.NumberFormat;

final class NativeShop {
 final MainActivity a;
 final SharedPreferences prefs;
 final ExecutorService worker=Executors.newSingleThreadExecutor();
 final Map<String,Integer> attrs=new LinkedHashMap<>();
 boolean inCart,stock,sale;
 final Account account;
 NativeShop(MainActivity activity){a=activity;account=new Account(this);prefs=a.getSharedPreferences("guest",0);}
 LinearLayout navigation(){
  LinearLayout row=a.box(true);a.paint(row,a.ink);
  a.flex(row,a.action("خانه",v->{a.search="";a.query.setText("");a.category=0;a.categoryName="همه محصولات";reset();}));
  a.flex(row,a.action("دسته‌ها",v->a.categories(1)));
  a.flex(row,a.action("سبد",v->cart("",0,"")));
  a.flex(row,a.action("حساب",v->account.show()));
  return row;
 }
 void reset(){attrs.clear();stock=sale=false;a.reload();}
 String filterTitle(){int n=attrs.size()+(stock?1:0)+(sale?1:0);return n==0?"فیلتر":"فیلتر ("+n+")";}
 String params(){StringBuilder s=new StringBuilder();if(stock)s.append("&stock_status%5B0%5D=instock");if(sale)s.append("&on_sale=true");int i=0;
  for(Map.Entry<String,Integer> e:attrs.entrySet()){
   String k="&attributes%5B"+(i++)+"%5D";
   s.append(k+"%5Battribute%5D="+Uri.encode(e.getKey())+k+"%5Bterm_id%5D="+e.getValue());
  }return s.toString();}
 void filters(){String[] choices={(stock?"✓ ":"")+"فقط موجود",(sale?"✓ ":"")+"تخفیف‌دار","ویژگی‌های فروشگاه","حذف همه فیلترها"};
  new AlertDialog.Builder(a).setTitle("فیلتر محصولات").setItems(choices,(d,i)->{
   if(i==3){reset();return;}if(i==2){attributes();return;}if(i==0)stock=!stock;else sale=!sale;a.reload();}).show();}
 void attributes(){a.fetch("products/attributes",(arr,p)->{
  if(arr.length()==0){toast("ویژگی عمومی ثبت نشده است");return;}String[] names=new String[arr.length()];
  for(int i=0;i<names.length;i++){JSONObject o=arr.getJSONObject(i);names[i]=(attrs.containsKey(o.getString("taxonomy"))?"✓ ":"")+a.clean(o.getString("name"));}
  new AlertDialog.Builder(a).setItems(names,(d,i)->terms(arr.optJSONObject(i),1)).show();},this::attributes);}
 void terms(JSONObject attr,int page){String key=attr.optString("taxonomy");a.fetch("products/attributes/"+attr.optInt("id")+"/terms?per_page=50&page="+page,(arr,p)->{
  int n=arr.length();String[] names=new String[n+1+(p>page||p<0&&n==50?1:0)];names[0]="همه";
  for(int i=0;i<n;i++){JSONObject t=arr.getJSONObject(i);names[i+1]=(Objects.equals(attrs.get(key),t.getInt("id"))?"✓ ":"")+a.clean(t.getString("name"));}
  if(names.length>n+1)names[n+1]="بیشتر…";
  new AlertDialog.Builder(a).setTitle(attr.optString("name")).setItems(names,(d,i)->{if(i>n){terms(attr,page+1);return;}if(i==0)attrs.remove(key);else attrs.put(key,arr.optJSONObject(i-1).optInt("id"));a.reload();}).show();},()->terms(attr,page));}
 void toast(String s){Toast.makeText(a,s,Toast.LENGTH_LONG).show();}
 void purchase(LinearLayout detail,JSONObject product,AlertDialog dialog){
  if(!product.optBoolean("is_in_stock"))return;
  String type=product.optString("type");
  if(type.equals("simple")&&product.optBoolean("is_purchasable"))detail.addView(a.action("افزودن به سبد خرید",v->{dialog.dismiss();cart("add-item",product.optInt("id"),"");}),3);
  else if(type.equals("variable"))detail.addView(a.action("انتخاب مدل",v->variants(product,dialog)),3);
 }
 void variants(JSONObject product,AlertDialog dialog){JSONArray items=product.optJSONArray("variations");if(items==null||items.length()==0){toast("مدل‌ها از فروشگاه دریافت نشد");return;}
  String[] labels=new String[items.length()];for(int i=0;i<labels.length;i++){
   JSONObject item=items.optJSONObject(i);JSONArray fields=item==null?null:item.optJSONArray("attributes");StringJoiner text=new StringJoiner(" • ");
   if(fields!=null)for(int j=0;j<fields.length();j++){JSONObject f=fields.optJSONObject(j);if(f!=null)text.add(f.optString("name")+": "+f.optString("value"));}
   labels[i]=a.clean(text.toString());if(labels[i].trim().isEmpty())labels[i]="مشخصات مدل در دسترس نیست";}
  new AlertDialog.Builder(a).setTitle("مدل را انتخاب کنید").setItems(labels,(d,i)->{JSONObject chosen=items.optJSONObject(i);if(chosen==null||chosen.optInt("id")<=0||labels[i].startsWith("مشخصات مدل")){toast("مدل قابل انتخاب نیست");return;}dialog.dismiss();cart("add-item",chosen.optInt("id"),"");}).show();}
 // Keep guest cart requests serialized. Never repeat a mutation on a network error.
 JSONObject request(String op,int value,String key)throws Exception{
  String token=prefs.getString("token","");
  if(!op.isEmpty()&&token.isEmpty()){request("",0,"");token=prefs.getString("token","");if(token.isEmpty())throw new IOException();}
  HttpURLConnection c=(HttpURLConnection)new URL(a.api+"cart"+(op.isEmpty()?"":"/"+op)).openConnection();
  try{c.setInstanceFollowRedirects(false);c.setUseCaches(false);c.setConnectTimeout(12000);c.setReadTimeout(20000);c.setRequestProperty("Cache-Control","no-store");if(!token.isEmpty())c.setRequestProperty("Cart-Token",token);
   if(!op.isEmpty()){JSONObject body=new JSONObject();if(op.equals("add-item"))body.put("id",value).put("quantity",1);else{body.put("key",key);if(op.equals("update-item"))body.put("quantity",value);}
    c.setRequestMethod("POST");c.setDoOutput(true);c.setRequestProperty("Content-Type","application/json");byte[] bytes=body.toString().getBytes("UTF-8");c.setFixedLengthStreamingMode(bytes.length);try(OutputStream out=c.getOutputStream()){out.write(bytes);}}
   int status=c.getResponseCode();if(status==401)prefs.edit().remove("token").apply();
   InputStream in=status>=400?c.getErrorStream():c.getInputStream();if(in==null)throw new IOException();
   try(BufferedReader reader=new BufferedReader(new InputStreamReader(in,"UTF-8"))){StringBuilder data=new StringBuilder();String line;while((line=reader.readLine())!=null)data.append(line);JSONObject result=new JSONObject(data.toString());
    if(status>=400&&result.has("message"))return result;
    if(status<200||status>=300||!result.has("items"))throw new IOException();String fresh=c.getHeaderField("Cart-Token");if(fresh!=null&&!fresh.isEmpty())prefs.edit().putString("token",fresh).apply();return result;}
  }finally{c.disconnect();}}
 void cart(String op,int value,String key){if(op.isEmpty()||op.equals("add-item")){account.open(true,value);return;}a.ui.tabs(2);inCart=true;int ticket=++a.generation;a.list.removeAllViews();a.scroll.scrollTo(0,0);a.list.addView(a.label("در حال دریافت سبد خرید…",16));
  worker.execute(()->{try{JSONObject result=request(op,value,key);a.runOnUiThread(()->{if(ticket!=a.generation||a.isDestroyed())return;try{if(result.has("message"))failure(a.clean(result.optString("message")));else render(result);}catch(Exception e){failure("اطلاعات سبد ناقص است");}});}catch(Exception e){a.runOnUiThread(()->{if(ticket==a.generation&&!a.isDestroyed())failure("وضعیت سبد مشخص نیست. پیش از افزودن دوباره، سبد را بررسی کنید.");});}});}
 void failure(String message){a.list.removeAllViews();a.list.addView(a.label(message,16));a.list.addView(a.action("بررسی سبد",v->cart("",0,"")));}
 String total(JSONObject t,String field)throws Exception{int decimals=t.getInt("currency_minor_unit");NumberFormat f=NumberFormat.getNumberInstance(new Locale("fa"));f.setMaximumFractionDigits(decimals);return f.format(new BigDecimal(t.getString(field)).movePointLeft(decimals))+" "+t.getString("currency_symbol");}
 void render(JSONObject data)throws Exception{a.list.removeAllViews();JSONArray items=data.getJSONArray("items");a.list.addView(a.label(items.length()==0?"سبد خرید خالی است":"سبد خرید",21));
  for(int i=0;i<items.length();i++){JSONObject item=items.getJSONObject(i);String key=item.getString("key");int q=item.getInt("quantity");LinearLayout panel=a.box(false);a.paint(panel,0xffffffff);LinearLayout row=a.box(true);row.addView(a.image(item,80),a.dp(80),a.dp(80));a.flex(row,a.label(a.clean(item.getString("name")),16));panel.addView(row);
   JSONArray variation=item.optJSONArray("variation");if(variation!=null)for(int j=0;j<variation.length();j++){JSONObject attr=variation.getJSONObject(j);panel.addView(a.label(a.clean(attr.optString("attribute")+": "+attr.optString("value")),14));}
   panel.addView(a.label(total(item.getJSONObject("totals"),"line_total"),16));LinearLayout controls=a.box(true);a.flex(controls,a.action("+",v->cart("update-item",q+1,key)));controls.addView(a.label(String.valueOf(q),18));if(q>1)a.flex(controls,a.action("−",v->cart("update-item",q-1,key)));TextView remove=a.action("حذف",v->cart("remove-item",0,key));a.paint(remove,a.coral);a.flex(controls,remove);panel.addView(controls);a.list.addView(panel);a.list.addView(new Space(a),1,a.dp(12));}
  if(items.length()>0){a.list.addView(a.label("جمع فعلی: "+total(data.getJSONObject("totals"),"total_price"),18));a.list.addView(a.action("بررسی و تسویه در مرورگر",v->account.checkout(items)));a.list.addView(a.label("سبد برنامه پس از پرداخت خودکار پاک نمی‌شود. پیش از خرید دوباره وضعیت سفارش را ببینید.",14));}a.list.addView(a.action("ادامه خرید",v->a.reload()));}
}
