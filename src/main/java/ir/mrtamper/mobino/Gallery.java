package ir.mrtamper.mobino;
import android.app.AlertDialog;
import android.graphics.*;
import android.view.*;
import android.widget.*;
import org.json.*;
import java.io.*;
import java.net.*;
import java.util.*;

final class Gallery {
 final MainActivity a;
 JSONArray db;
 final Compare compare;
 Gallery(MainActivity activity){a=activity;compare=new Compare(activity,this);}
 int d(int x){return a.dp(x);}
 synchronized JSONObject record(JSONObject o) throws Exception {
  if(db==null)try(BufferedReader r=new BufferedReader(new InputStreamReader(a.getAssets().open("collection.json"),"UTF-8"))){db=new JSONArray(r.readLine());}
  String sku=o.optString("sku").trim();JSONObject index=db.getJSONObject(0),item=index.optJSONObject(sku);
  if(item==null&&sku.matches("MBN2-[0-9]+-[0-9]+-[0-9]+"))item=index.optJSONObject(sku.split("-")[1]);
  return item;
 }
 Bitmap remote(String path){
  if(path.isEmpty()||path.contains("woocommerce-placeholder"))return null;
  HttpURLConnection c=null;
  try{URL url=new URL(new URL(MainActivity.SITE),path);if(!url.getProtocol().equals("https"))return null;
   c=(HttpURLConnection)url.openConnection();c.setConnectTimeout(4500);c.setReadTimeout(6000);c.setRequestProperty("Accept","image/webp,image/jpeg,image/png");
   try(InputStream in=c.getInputStream();ByteArrayOutputStream bytes=new ByteArrayOutputStream()){
    byte[] buf=new byte[8192];int n;while((n=in.read(buf))!=-1){if(bytes.size()+n>6000000)return null;bytes.write(buf,0,n);}byte[] data=bytes.toByteArray();BitmapFactory.Options opt=new BitmapFactory.Options();opt.inJustDecodeBounds=true;BitmapFactory.decodeByteArray(data,0,data.length,opt);opt.inJustDecodeBounds=false;opt.inSampleSize=1;while(Math.max(opt.outWidth,opt.outHeight)/opt.inSampleSize>1200)opt.inSampleSize*=2;return BitmapFactory.decodeByteArray(data,0,data.length,opt);
   }
  }catch(Exception ignored){return null;}finally{if(c!=null)c.disconnect();}
 }
 void display(ImageView v,Bitmap b,int ticket){a.runOnUiThread(()->{if(ticket==a.generation&&!a.isDestroyed()){v.setImageBitmap(b);v.setAlpha(.4f);v.animate().alpha(1).setDuration(180);}});}
 ImageView photo(JSONObject o,int size){
  ImageView v=new ImageView(a);v.setImageResource(R.drawable.logo);v.setScaleType(ImageView.ScaleType.FIT_CENTER);v.setContentDescription(o.optString("name"));int ticket=a.generation;
  a.pool.execute(()->{
   if(ticket!=a.generation)return;
   boolean local=false;
   try{JSONObject row=record(o);if(row!=null){String file=row.getString("pic");Bitmap b=a.cache.get(file);if(b==null){byte[] data=android.util.Base64.decode(db.getJSONObject(1).getString(file),0);b=BitmapFactory.decodeByteArray(data,0,data.length);if(b!=null)a.cache.put(file,b);}if(b!=null){display(v,b,ticket);local=true;if(size<180&&!file.endsWith(".svg"))return;}}}catch(Exception e){android.util.Log.w("Mobino","Catalog image unavailable",e);}
   JSONArray images=o.optJSONArray("images");Set<String> urls=new LinkedHashSet<>();
   for(int i=0;images!=null&&i<Math.min(3,images.length());i++){JSONObject img=images.optJSONObject(i);if(img==null)continue;urls.add(img.optString(size<180?"thumbnail":"src"));urls.add(img.optString(size<180?"src":"thumbnail"));}
   for(String url:urls){if(ticket!=a.generation)return;Bitmap b=a.cache.get(url);if(b==null)b=remote(url);if(b!=null){a.cache.put(url,b);display(v,b,ticket);return;}}
   if(!local)a.runOnUiThread(()->v.setContentDescription("تصویر در دسترس نیست"));
  });return v;
 }
 void card(JSONObject o){
  String name=a.clean(o.optString("name")),id=o.optString("id");int width=a.getResources().getConfiguration().screenWidthDp;
  final int columns=2;
  View tail=a.list.getChildAt(a.list.getChildCount()-1);
  LinearLayout grid;
  if(tail instanceof LinearLayout && "phone-grid".equals(tail.getTag()) && ((LinearLayout)tail).getChildCount()<columns)grid=(LinearLayout)tail;
  else {grid=a.box(true);grid.setTag("phone-grid");grid.setOrientation(LinearLayout.HORIZONTAL);grid.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);grid.setWeightSum(columns);grid.setPadding(d(4),0,d(4),0);grid.setGravity(Gravity.START|Gravity.TOP);a.list.addView(grid,-1,-2);}
  LinearLayout row=a.box(false);a.paint(row,Color.WHITE);row.setGravity(Gravity.TOP);row.setPadding(d(6),d(6),d(6),d(10));
  FrameLayout photo=new FrameLayout(a);a.paint(photo,0xfff7f9fb);ImageView art=photo(o,156);art.setPadding(d(10),d(34),d(10),d(7));photo.addView(art,-1,-1);row.addView(photo,-1,d(Math.min(204,Math.max(150,width*43/100))));
  LinearLayout info=a.box(false);row.addView(info,-1,-2);
  TextView title=a.label(name,13);title.setPadding(d(4),d(9),d(4),d(4));title.setGravity(Gravity.RIGHT|Gravity.TOP);title.setLines(2);title.setTypeface(a.ui.bold);title.setTextDirection(View.TEXT_DIRECTION_RTL);title.setEllipsize(android.text.TextUtils.TruncateAt.END);info.addView(title);
  TextView price=a.label(o.optBoolean("is_in_stock")?a.price(o):"ناموجود",13);price.setPadding(d(2),d(6),d(2),d(6));price.setTypeface(a.ui.bold);boolean available=o.optBoolean("is_in_stock");price.setTextColor(available?0xff006b61:0xff79515a);price.setGravity(Gravity.LEFT|Gravity.CENTER_VERTICAL);price.setMaxLines(1);price.setAutoSizeTextTypeUniformWithConfiguration(10,14,1,android.util.TypedValue.COMPLEX_UNIT_SP);price.setPadding(d(5),0,d(5),0);info.addView(price,-1,d(36));
  TextView pick=compare.button(o);pick.setTag("compact");compare.style(pick,id);
  photo.addView(pick,new FrameLayout.LayoutParams(d(44),d(44),Gravity.RIGHT|Gravity.TOP));
  Studio ui=a.ui;TextView heart=ui.button("",R.drawable.ic_heart,ui.hearts.contains(id)?a.coral:ui.muted,v->{if(!ui.hearts.remove(id))ui.hearts.add(id);ui.prefs.edit().putStringSet("liked",new HashSet<>(ui.hearts)).apply();((TextView)v).getCompoundDrawables()[1].setTint(ui.hearts.contains(id)?a.coral:ui.muted);if(ui.saved)a.reload();});heart.setContentDescription("علاقه‌مندی");a.paint(heart,0xeaffffff);photo.addView(heart,new FrameLayout.LayoutParams(d(44),d(44),Gravity.LEFT|Gravity.TOP));
  row.setContentDescription(name+"، "+price.getText()+"، مشاهده جزئیات");
  row.setForeground(a.getDrawable(android.R.drawable.list_selector_background));
  row.setOnClickListener(v->detail(o));LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(0,-1,1);lp.setMargins(d(4),d(5),d(4),d(6));grid.addView(row,lp);
 }
 void categories(String[] names,java.util.function.IntConsumer pick){
  LinearLayout box=a.box(false);box.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);box.setPadding(d(14),d(14),d(14),d(14));box.addView(a.label("دسته‌بندی‌ها",21));ScrollView sc=new ScrollView(a);sc.addView(box);AlertDialog dialog=new AlertDialog.Builder(a).setView(sc).create();
  for(int i=0;i<names.length;i++){final int pos=i;LinearLayout line=a.box(true);a.paint(line,i%2==0?0xfff2f5fb:Color.WHITE);a.flex(line,a.label(names[i],15));line.addView(a.label("‹",20));line.setOnClickListener(v->{dialog.dismiss();pick.accept(pos);});box.addView(line);}dialog.show();
 }
 void detail(JSONObject o){
  LinearLayout page=a.box(false);page.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);page.setBackgroundColor(Color.WHITE);page.setPadding(d(16),d(8),d(16),d(12));AlertDialog dialog=new AlertDialog.Builder(a).setView(page).create();
  LinearLayout top=a.box(true);a.flex(top,a.label("جزئیات محصول",18));top.addView(compare.button(o));top.addView(a.ui.button("بازگشت",0,a.coral,v->dialog.dismiss()));page.addView(top);
  ScrollView scroll=new ScrollView(a);LinearLayout content=a.box(false);scroll.addView(content);page.addView(scroll,new LinearLayout.LayoutParams(-1,0,1));ImageView hero=photo(o,300);hero.setPadding(d(18),d(18),d(18),d(18));a.paint(hero,0xfff5f7fa);content.addView(hero,-1,d(248));content.addView(a.label(a.clean(o.optString("name")),19));TextView amount=a.label(o.optBoolean("is_in_stock")?a.price(o):"ناموجود",17);amount.setTextColor(0xff006b61);amount.setGravity(Gravity.LEFT);content.addView(amount,-1,-2);
  LinearLayout body=a.box(false);content.addView(body);a.shop.purchase(content,o,dialog);if(content.getChildCount()>4){View buy=content.getChildAt(3);content.removeView(buy);page.addView(buy,-1,-2);}
  render(body,o,null);dialog.show();dialog.getWindow().setLayout(-1,-1);
  a.pool.execute(()->{try{JSONObject entry=record(o);a.runOnUiThread(()->{if(dialog.isShowing()){render(body,o,entry);int id=o.optInt("id");if(id>0)a.fetch("products/"+id,(data,p)->{JSONObject product=data.optJSONObject(0);if(dialog.isShowing()&&product!=null&&product.optInt("id")==id){try{JSONObject merged=new JSONObject(o.toString());for(String key:new String[]{"description","short_description","attributes"})if(!product.optString(key).isEmpty()&&!product.optString(key).equals("[]"))merged.put(key,product.get(key));render(body,merged,entry);}catch(JSONException ignored){}}},()->{dialog.dismiss();detail(o);});}});}catch(Exception e){android.util.Log.w("Mobino","Catalog text unavailable",e);}});
 }
 void render(LinearLayout body,JSONObject o,JSONObject entry){
  body.removeAllViews();Set<String> texts=new LinkedHashSet<>();for(String key:new String[]{"short_description","description"}){String value=a.clean(o.optString(key).replaceAll("(?i)</(td|th|tr|li)>","<br>"));if(!value.isEmpty())texts.add(value);}
  if(entry!=null&&!entry.optString("desc").isEmpty()){String desc=entry.optString("desc");if(!android.text.TextUtils.join(" ",texts).contains(desc))texts.add(desc);}
  body.addView(a.label("معرفی محصول",18));if(texts.isEmpty())texts.add("توضیحی برای این محصول دریافت نشد.");for(String s:texts){TextView text=a.label(s,15);text.setLineSpacing(d(5),1);text.setTextIsSelectable(true);body.addView(text);}
  Map<String,String> specs=specifications(o,entry);
  if(!specs.isEmpty())body.addView(a.label("مشخصات فنی",18));int n=0;for(String k:specs.keySet()){LinearLayout line=a.box(true);a.flex(line,a.label(k,13));a.flex(line,a.label(specs.get(k),14));if(n++%2==0)a.paint(line,0xfff4f6fb);body.addView(line);}
 }
 Map<String,String> specifications(JSONObject o,JSONObject entry){
  Map<String,String> specs=new LinkedHashMap<>();JSONArray attrs=o.optJSONArray("attributes");for(int i=0;attrs!=null&&i<attrs.length();i++){JSONObject attr=attrs.optJSONObject(i);if(attr==null)continue;JSONArray terms=attr.optJSONArray("terms");List<String> values=new ArrayList<>();for(int j=0;terms!=null&&j<terms.length();j++){JSONObject term=terms.optJSONObject(j);if(term!=null)values.add(a.clean(term.optString("name")));}if(!values.isEmpty())specs.put(attr.optString("name"),android.text.TextUtils.join("، ",values));}
  JSONObject facts=entry==null?null:entry.optJSONObject("facts");if(facts!=null)for(Iterator<String> it=facts.keys();it.hasNext();){String k=it.next();specs.putIfAbsent(k,facts.optString(k));}
  if(!o.optString("sku").isEmpty())specs.put("شناسه کالا",o.optString("sku"));return specs;
 }
}
