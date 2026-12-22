package ir.mrtamper.mobino;
import android.app.*;
import android.os.Bundle;
import android.widget.*;
import android.view.*;
import android.graphics.*;
import android.graphics.drawable.GradientDrawable;
import android.text.Html;
import android.net.Uri;
import org.json.*;
import java.net.*;
import java.io.*;
import java.util.concurrent.*;
import java.math.BigDecimal;
import java.text.NumberFormat;
import java.util.Locale;

public class MainActivity extends Activity {
 final ExecutorService pool=Executors.newFixedThreadPool(5);
 static final String SITE="https://mobile.mr-tamper.ir/";
 static final String PRETTY=SITE+"wp-json/wc/store/v1/", PLAIN=SITE+"index.php?rest_route=/wc/store/v1/";
 volatile String api=PRETTY;
 String summaryUrl(){return (api.equals(PLAIN)?SITE+"index.php?rest_route=/":SITE+"wp-json/")+"mobino/v1/summary";}
 final int ink=0xff122044, coral=0xffdf442f;
 LinearLayout list; ScrollView scroll; EditText query;
 volatile int generation=0; int category=0, sort=0;
 NativeShop shop;
 String search="", categoryName="همه محصولات";
 int dp(int v){return Math.round(v*getResources().getDisplayMetrics().density);}
 LinearLayout box(boolean horizontal){LinearLayout l=new LinearLayout(this);l.setOrientation(horizontal?0:1);l.setGravity(Gravity.CENTER_VERTICAL);return l;}
 void paint(View v,int c){GradientDrawable bg=new GradientDrawable();bg.setColor(c);bg.setCornerRadius(dp(16));v.setBackground(bg);}
 TextView label(String name,int size){TextView t=new TextView(this);t.setText(name);t.setTextSize(size);t.setTextColor(ink);t.setPadding(dp(10),dp(10),dp(10),dp(10));return t;}
 TextView action(String name,View.OnClickListener click){TextView t=label(name,15);t.setGravity(Gravity.CENTER);t.setMinHeight(dp(48));t.setTextColor(Color.WHITE);paint(t,ink);t.setOnClickListener(click);return t;}
 void flex(LinearLayout row,View v){row.addView(v,new LinearLayout.LayoutParams(0,-2,1));}
 public void onCreate(Bundle state){super.onCreate(state);
 LinearLayout root=box(false);root.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);root.setBackgroundColor(0xfff1f4fa);root.setPadding(dp(14),0,dp(14),0);
 root.setOnApplyWindowInsetsListener((v,i)->{v.setPadding(dp(14),i.getSystemWindowInsetTop(),dp(14),i.getSystemWindowInsetBottom());return i;});
 LinearLayout top=box(true);ImageView logo=new ImageView(this);logo.setImageResource(R.drawable.logo);top.addView(logo,dp(40),dp(40));TextView title=label("موبینو",25);title.setTypeface(Typeface.DEFAULT_BOLD);flex(top,title);TextView cats=label("دسته‌بندی‌ها ▾",16);cats.setOnClickListener(v->categories(1));top.addView(cats);root.addView(top);
 LinearLayout bar=box(true);query=new EditText(this);query.setHint("جست‌وجوی محصول");query.setSingleLine();query.setTextSize(16);query.setPadding(dp(12),0,dp(12),0);query.setMinHeight(dp(48));paint(query,Color.WHITE);flex(bar,query);TextView go=action("جست‌وجو",v->{search=query.getText().toString().trim();reload();});paint(go,coral);bar.addView(go);query.setOnEditorActionListener((v,id,e)->go.performClick());root.addView(bar);
 scroll=new ScrollView(this);list=box(false);scroll.addView(list);root.addView(scroll,new LinearLayout.LayoutParams(-1,0,1));shop=new NativeShop(this);root.addView(shop.navigation());setContentView(root);reload();}
 String clean(String value){return Html.fromHtml(value,0).toString().trim();}
 interface Result{void show(JSONArray data,int pages)throws Exception;}
 void fetch(String path,Result result,Runnable retry){int token=generation;
 pool.execute(()->{
  String first=api;StringBuilder report=new StringBuilder();
  for(String base:new String[]{first,first.equals(PRETTY)?PLAIN:PRETTY}){
   if(token!=generation)return;
   HttpURLConnection c=null;String reason="";
   try{
    String url=base+(base.equals(PLAIN)?path.replace('?', '&'):path);
    c=(HttpURLConnection)new URL(url).openConnection();c.setConnectTimeout(9000);c.setReadTimeout(17000);c.setRequestProperty("Accept","application/json");
    int status=c.getResponseCode();
    if(status!=200){reason="HTTP "+status;if(status==429||status==403||status==401){report.append(reason);break;}throw new IOException();}
    try(BufferedReader r=new BufferedReader(new InputStreamReader(c.getInputStream(),"UTF-8"))){
     StringBuilder b=new StringBuilder();String line;while((line=r.readLine())!=null)b.append(line);
     JSONArray data=new JSONArray(b.toString());int pages=c.getHeaderFieldInt("X-WP-TotalPages",-1);
     runOnUiThread(()->{if(token!=generation||isDestroyed())return;api=base;try{result.show(data,pages);}catch(Exception e){error(retry,"ساختار اطلاعات محصول قابل نمایش نیست: "+e.getClass().getSimpleName());}});return;
    }
   }catch(Exception e){if(reason.isEmpty())reason=e instanceof JSONException?"پاسخ غیرمنتظره به‌جای فهرست":e.getClass().getSimpleName();report.append(base.equals(PRETTY)?"wp-json: ":"rest_route: ").append(reason).append('\n');}
   finally{if(c!=null)c.disconnect();}
  }
  runOnUiThread(()->{if(token==generation&&!isDestroyed())error(retry,report.toString());});
 });}
 void error(Runnable retry,String detail){new AlertDialog.Builder(this).setMessage("دریافت اطلاعات فروشگاه انجام نشد.\n"+detail).setPositiveButton("تلاش دوباره",(d,w)->retry.run()).setNegativeButton("بستن",null).show();}
 void categories(int page){fetch("products/categories?per_page=50&page="+page,(a,pages)->{
 int n=a.length();String[] items=new String[1+n+((pages>page||pages<0&&n==50)?1:0)];items[0]="همه محصولات";for(int i=0;i<n;i++)items[i+1]=clean(a.getJSONObject(i).getString("name"));if(items.length>n+1)items[n+1]="دسته‌های بیشتر…";
 new AlertDialog.Builder(this).setTitle("دسته‌بندی‌ها").setItems(items,(d,i)->{if(i>n){categories(page+1);return;}category=i==0?0:a.optJSONObject(i-1).optInt("id");categoryName=items[i];reload();}).show();},()->categories(page));}
 final String[] sorts={"جدیدترین","ارزان‌ترین","گران‌ترین","پرفروش‌ترین"};
 void reload(){shop.inCart=false;generation++;list.removeAllViews();scroll.scrollTo(0,0);LinearLayout line=box(true);flex(line,label(categoryName,15));TextView order=label(sorts[sort]+" ▾",15);order.setTextColor(coral);order.setOnClickListener(v->new AlertDialog.Builder(this).setItems(sorts,(d,i)->{sort=i;reload();}).show());line.addView(order);line.addView(action(shop.filterTitle(),v->shop.filters()));list.addView(line);load(1);}
 void load(int page){TextView busy=label("در حال دریافت محصولات…",15);list.addView(busy);String[] orders={"date&order=desc","price&order=asc","price&order=desc","popularity&order=desc"};
 fetch("products?per_page=16&page="+page+"&orderby="+orders[sort]+"&search="+Uri.encode(search)+shop.params()+(category>0?"&category="+category:""),(a,pages)->{list.removeView(busy);if(a.length()==0)list.addView(label("محصولی پیدا نشد",16));for(int i=0;i<a.length();i++)card(a.getJSONObject(i));if(page<pages||pages<0&&a.length()==16)list.addView(action("محصولات بیشتر",v->{list.removeView(v);load(page+1);}));},this::reload);}
 String price(JSONObject o){try{JSONObject p=o.getJSONObject("prices");BigDecimal amount=new BigDecimal(p.getString("price")).movePointLeft(p.getInt("currency_minor_unit"));NumberFormat fmt=NumberFormat.getNumberInstance(new Locale("fa"));fmt.setMaximumFractionDigits(p.getInt("currency_minor_unit"));return ("variable".equals(o.optString("type"))?"از ":"")+fmt.format(amount)+" "+p.getString("currency_symbol");}catch(Exception e){return "قیمت اعلام نشده";}}
 ImageView image(JSONObject o,int size){ImageView iv=new ImageView(this);iv.setScaleType(ImageView.ScaleType.FIT_CENTER);iv.setPadding(8,8,8,8);JSONArray images=o.optJSONArray("images");if(images==null||images.length()==0)return iv;JSONObject img=images.optJSONObject(0);String url=size<150?img.optString("thumbnail",img.optString("src")):img.optString("src");if(!url.startsWith("https://"))return iv;int token=generation;pool.execute(()->{if(token!=generation)return;try{URLConnection c=new URL(url).openConnection();c.setConnectTimeout(7000);c.setReadTimeout(9000);try(InputStream in=c.getInputStream()){Bitmap b=BitmapFactory.decodeStream(in);runOnUiThread(()->iv.setImageBitmap(b));}}catch(Exception ignored){}});return iv;}
 void card(JSONObject o){String name=clean(o.optString("name"));String cost=o.optBoolean("is_in_stock")?price(o):"ناموجود";LinearLayout row=box(true);paint(row,Color.WHITE);row.addView(image(o,100),dp(100),dp(112));LinearLayout info=box(false);info.addView(label(name,15));TextView money=label(cost,16);money.setTextColor(coral);money.setTypeface(Typeface.DEFAULT_BOLD);info.addView(money);flex(row,info);LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,-2);lp.bottomMargin=dp(10);list.addView(row,lp);
 row.setOnClickListener(v->{ScrollView sc=new ScrollView(this);LinearLayout detail=box(false);detail.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);detail.addView(image(o,240),-1,dp(240));detail.addView(label(name,19));detail.addView(label(cost,17));detail.addView(label(clean(o.optString("short_description")),15));detail.addView(label(clean(o.optString("description")),15));sc.addView(detail);AlertDialog dialog=new AlertDialog.Builder(this).setView(sc).setPositiveButton("بازگشت",null).create();shop.purchase(detail,o,dialog);dialog.show();});}
 public void onBackPressed(){if(shop.inCart)reload();else super.onBackPressed();}
 protected void onDestroy(){shop.worker.shutdown();generation++;pool.shutdownNow();super.onDestroy();}
}
