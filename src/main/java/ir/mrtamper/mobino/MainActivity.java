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
 static final String SITE="https://mobile.mr-tamper.ir/", PRETTY=SITE+"wp-json/wc/store/v1/", PLAIN=SITE+"index.php?rest_route=/wc/store/v1/";
 volatile String api=PRETTY;
 String summaryUrl(){return (api.equals(PLAIN)?SITE+"index.php?rest_route=/":SITE+"wp-json/")+"mobino/v1/summary";}
 final int ink=0xff122044, coral=0xffe54331;
 LinearLayout list; ScrollView scroll; EditText query;
 volatile int generation;int category,sort;
 NativeShop shop;Studio ui;final Gallery gallery=new Gallery(this);
 String search="",categoryName="همه محصولات";
 final String[] sorts={"جدیدترین","ارزان‌ترین","گران‌ترین","پرفروش‌ترین"};
 int dp(int n){return Math.round(n*getResources().getDisplayMetrics().density);}
 LinearLayout box(boolean h){LinearLayout l=new LinearLayout(this);l.setOrientation(h?0:1);l.setGravity(Gravity.CENTER_VERTICAL);return l;}
 void paint(View v,int c){GradientDrawable bg=new GradientDrawable();bg.setColor(c);bg.setCornerRadius(dp(17));v.setBackground(bg);}
 TextView label(String name,int size){TextView t=new TextView(this);t.setTypeface(size>=16?ui.bold:ui.font);t.setText(name);t.setTextSize(size);t.setTextColor(ink);t.setPadding(dp(10),dp(9),dp(10),dp(9));return t;}
 TextView action(String name,View.OnClickListener click){TextView t=label(name,14);t.setTypeface(ui.bold);t.setGravity(Gravity.CENTER);t.setMinHeight(dp(48));t.setTextColor(Color.WHITE);paint(t,ink);t.setOnClickListener(click);return t;}
 void flex(LinearLayout row,View v){row.addView(v,new LinearLayout.LayoutParams(0,-2,1));}
 public void onCreate(Bundle state){super.onCreate(state);shop=new NativeShop(this);ui=new Studio(this);ui.mount();reload();}
 String clean(String v){return Html.fromHtml(v,0).toString().trim();}
 interface Result{void show(JSONArray data,int pages)throws Exception;}
 void fetch(String path,Result result,Runnable retry){int token=generation;
  pool.execute(()->{String first=api;StringBuilder report=new StringBuilder();
   for(String base:new String[]{first,first.equals(PRETTY)?PLAIN:PRETTY}){
    if(token!=generation)return;
    HttpURLConnection c=null;String reason="";
    try{c=(HttpURLConnection)new URL(base+(base.equals(PLAIN)?path.replace('?', '&'):path)).openConnection();c.setConnectTimeout(9000);c.setReadTimeout(17000);c.setRequestProperty("Accept","application/json");
     int status=c.getResponseCode();if(status!=200){reason="HTTP "+status;if(status==429||status==403||status==401){report.append(reason);break;}throw new IOException();}
     try(BufferedReader r=new BufferedReader(new InputStreamReader(c.getInputStream(),"UTF-8"))){StringBuilder b=new StringBuilder();String line;while((line=r.readLine())!=null)b.append(line);
      String body=b.toString().trim();JSONArray data=body.startsWith("{")?new JSONArray().put(new JSONObject(body)):new JSONArray(body);int pages=c.getHeaderFieldInt("X-WP-TotalPages",-1);
      runOnUiThread(()->{if(token!=generation||isDestroyed())return;api=base;try{result.show(data,pages);}catch(Exception e){ui.error(retry,e.getClass().getSimpleName());}});return;}
    }catch(Exception e){report.append(base.equals(PRETTY)?"wp-json: ":"rest_route: ").append(reason.isEmpty()?e.getClass().getSimpleName():reason).append('\n');}finally{if(c!=null)c.disconnect();}
   }
   runOnUiThread(()->{if(token==generation&&!isDestroyed()&&!path.matches("products/[0-9]+"))ui.error(retry,report.toString());});
  });
 }
 void categories(int page){fetch("products/categories?per_page=50&page="+page,(a,pages)->{
  int n=a.length();String[] items=new String[1+n+((pages>page||pages<0&&n==50)?1:0)];items[0]="همه محصولات";for(int i=0;i<n;i++)items[i+1]=clean(a.getJSONObject(i).getString("name"));if(items.length>n+1)items[n+1]="دسته‌های بیشتر…";
  gallery.categories(items,i->{if(i>n){categories(page+1);return;}category=i==0?0:a.optJSONObject(i-1).optInt("id");categoryName=items[i];ui.saved=false;search="";query.setText("");sort=0;shop.reset();});},()->categories(page));}
 void reload(){shop.inCart=false;generation++;list.removeAllViews();scroll.scrollTo(0,0);if(ui.start()){if(ui.home())flagships();else load(1);}}
 void flagships(){
  String[] picks={"MBN2-0-256-0","MBN2-17-512-0","MBN2-9-512-0","MBN2-5-256-0","MBN2-7-256-0","MBN2-82-512-0"};
  TextView busy=label("دریافت پرچم‌دارها…",14);list.addView(busy);
  TextView all=action("مشاهده همه محصولات",v->{generation++;list.removeView(busy);list.removeView(v);list.addView(label("همه محصولات",19));load(1);});
  list.addView(all);
  fetch("products?per_page=30&sku="+android.text.TextUtils.join(",",picks),(rows,p)->{
   list.removeView(busy);list.removeView(all);int n=0;
   for(String sku:picks)for(int i=0;i<rows.length();i++){JSONObject o=rows.getJSONObject(i);if(sku.equals(o.optString("sku"))){card(o);n++;break;}}
   if(n==0){list.addView(label("همه محصولات",19));load(1);}else list.addView(all);
  },this::reload);
 }
 void load(int page){TextView busy=label("در حال دریافت محصولات…",14);busy.setGravity(Gravity.CENTER);list.addView(busy);String[] orders={"date&order=desc","price&order=asc","price&order=desc","popularity&order=desc"};
  fetch("products?per_page=16&page="+page+"&orderby="+orders[sort]+"&search="+Uri.encode(search)+ui.includes()+shop.params()+(category>0?"&category="+category:""),(a,pages)->{list.removeView(busy);if(a.length()==0)list.addView(label("محصولی پیدا نشد",16));for(int i=0;i<a.length();i++)card(a.getJSONObject(i));if(page<pages||pages<0&&a.length()==16)list.addView(action("محصولات بیشتر",v->{list.removeView(v);load(page+1);}));},this::reload);
 }
 String price(JSONObject o){try{JSONObject p=o.getJSONObject("prices");BigDecimal amount=new BigDecimal(p.getString("price")).movePointLeft(p.getInt("currency_minor_unit"));NumberFormat fmt=NumberFormat.getNumberInstance(new Locale("fa"));fmt.setMaximumFractionDigits(p.getInt("currency_minor_unit"));return ("variable".equals(o.optString("type"))?"از ":"")+fmt.format(amount)+" "+p.getString("currency_symbol");}catch(Exception e){return "قیمت اعلام نشده";}}
 final android.util.LruCache<String,Bitmap> cache=new android.util.LruCache<String,Bitmap>(12*1024*1024){protected int sizeOf(String k,Bitmap b){return b.getByteCount();}};
 ImageView image(JSONObject o,int size){return gallery.photo(o,size);}
 private ImageView legacyImage(JSONObject o,int size){ImageView iv=new ImageView(this);iv.setScaleType(ImageView.ScaleType.FIT_CENTER);iv.setPadding(8,8,8,8);JSONArray images=o.optJSONArray("images");JSONObject img=images==null?null:images.optJSONObject(0);if(img==null)return iv;String url=size<150?img.optString("thumbnail",img.optString("src")):img.optString("src");if(!url.startsWith("https://"))return iv;
  Bitmap hit=cache.get(url);if(hit!=null){iv.setImageBitmap(hit);return iv;}
  int token=generation;pool.execute(()->{if(token!=generation)return;try{URLConnection c=new URL(url).openConnection();c.setConnectTimeout(7000);c.setReadTimeout(9000);try(InputStream in=c.getInputStream()){Bitmap b=BitmapFactory.decodeStream(in);if(b==null)return;cache.put(url,b);runOnUiThread(()->{if(token!=generation)return;iv.setAlpha(0f);iv.setImageBitmap(b);iv.animate().alpha(1).setDuration(190);});}}catch(Exception ignored){}});return iv;
 }
 void card(JSONObject o){gallery.card(o);}
 private void legacyCard(JSONObject o){String name=clean(o.optString("name")),cost=o.optBoolean("is_in_stock")?price(o):"ناموجود";LinearLayout row=ui.tile(o,name,cost);
  row.setOnClickListener(v->{ScrollView sc=new ScrollView(this);LinearLayout detail=box(false);detail.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);detail.setPadding(dp(12),dp(14),dp(12),dp(18));detail.addView(image(o,240),-1,dp(240));detail.addView(label(name,18));TextView price=label(cost,17);price.setTextColor(coral);detail.addView(price);detail.addView(label(clean(o.optString("short_description")),15));detail.addView(label(clean(o.optString("description")),15));sc.addView(detail);AlertDialog dialog=new AlertDialog.Builder(this).setView(sc).setPositiveButton("بازگشت",null).create();shop.purchase(detail,o,dialog);dialog.show();Window w=dialog.getWindow();if(w!=null){w.setGravity(Gravity.BOTTOM);w.setLayout(-1,-2);}});
 }
 public void onBackPressed(){if(shop.inCart||ui.saved||!search.isEmpty()||category!=0||sort!=0||!shop.params().isEmpty())ui.browse("",0,false);else super.onBackPressed();}
 protected void onDestroy(){shop.worker.shutdown();generation++;pool.shutdownNow();super.onDestroy();}
}
