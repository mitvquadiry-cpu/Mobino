package ir.mrtamper.mobino;
import android.widget.TextView;
import java.io.*;
import java.util.*;
import org.json.JSONObject;

final class Showcase {
 final MainActivity a;
 final String[] titles={"منتخب اپل و سامسونگ","پرچم‌داران شیائومی و سایر برندها","پرچم‌داران نسل‌های قبل","میان‌رده‌های قدرتمند و گیمینگ","میان‌رده‌های معمولی","گوشی‌های اقتصادی"};
 final ArrayList<String> groups=new ArrayList<>();
 int pos,last=-1;
 Showcase(MainActivity activity){
  a=activity;
  try(BufferedReader in=new BufferedReader(new InputStreamReader(a.getAssets().open("showcase.txt"),"UTF-8"))){
   String s;while((s=in.readLine())!=null)groups.add(s);
  }catch(IOException e){groups.clear();}
 }
 void next(){
  if(pos>=groups.size()){
   a.list.addView(a.action("همه محصولات فروشگاه",v->a.categories(1)));return;
  }
  ArrayList<String> ids=new ArrayList<>();int end=pos;
  while(end<groups.size()&&end-pos<12){
   String[] skus=groups.get(end).substring(2).split(",");
   if(ids.size()+skus.length>60)break;
   Collections.addAll(ids,skus);end++;
  }
  final int stop=end;
  TextView busy=a.label("دریافت گوشی‌ها…",14);busy.setTag("catalog-loading");busy.setGravity(android.view.Gravity.CENTER);a.list.addView(busy);
  a.fetch("products?per_page=60&sku="+android.text.TextUtils.join(",",ids),(rows,pages)->{
   a.list.removeView(busy);HashMap<String,JSONObject> available=new HashMap<>();
   for(int i=0;i<rows.length();i++){
    JSONObject o=rows.getJSONObject(i);if(o.optBoolean("is_in_stock"))available.put(o.optString("sku"),o);
   }
   int start=pos;boolean shown=false;
   for(;pos<stop;pos++){
    String line=groups.get(pos);int tier=line.charAt(0)-'0';
    for(String sku:line.substring(2).split(",")){
     JSONObject o=available.get(sku);if(o==null)continue;
     if(last!=tier){if(last!=-1)a.list.addView(a.label(titles[tier],18));last=tier;}
     a.card(o);shown=true;break;
    }
   }
   if(pos==groups.size()||(!shown&&start>0)){next();return;}
   TextView more=a.action("گوشی‌های بیشتر",v->{a.list.removeView(v);next();});a.list.addView(more);
   a.scroll.setOnScrollChangeListener((v,x,y,ox,oy)->{
    if(y>oy&&more.getParent()!=null&&a.ui.home()&&!a.shop.inCart&&y+v.getHeight()+a.dp(240)>=more.getTop())more.performClick();
   });
  },()->{a.list.removeView(busy);next();});
 }
}
