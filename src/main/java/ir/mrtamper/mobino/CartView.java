package ir.mrtamper.mobino;

import android.app.AlertDialog;
import android.view.*;
import android.widget.*;
import org.json.*;
import java.text.NumberFormat;
import java.util.Locale;

final class CartView {
 final NativeShop shop;
 final MainActivity a;
 final int teal=0xff096c61,soft=0xfff3f6fa;
 final NumberFormat numbers=NumberFormat.getIntegerInstance(new Locale("fa"));
 CartView(NativeShop shop,MainActivity a){this.shop=shop;this.a=a;}
 int d(int n){return a.dp(n);}
 LinearLayout card(){
  LinearLayout p=a.box(false);a.paint(p,0xffffffff);p.setPadding(d(14),d(14),d(14),d(14));
  LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,-2);lp.topMargin=d(12);a.list.addView(p,lp);return p;
 }
 TextView line(LinearLayout p,String s,int size,int color){
  TextView t=a.label(s,size);t.setPadding(0,d(4),0,d(4));t.setTextColor(color);p.addView(t,-1,-2);return t;
 }
 void show(JSONObject data)throws Exception{
  a.list.removeAllViews();JSONArray items=data.getJSONArray("items");int count=0;
  for(int i=0;i<items.length();i++)count+=items.getJSONObject(i).getInt("quantity");
  LinearLayout header=a.box(true);a.list.addView(header);a.flex(header,a.label("سبد خرید",21));
  if(count==0){
   LinearLayout p=card();ImageView bag=new ImageView(a);bag.setImageResource(R.drawable.ic_bag);bag.setColorFilter(teal);bag.setPadding(0,d(18),0,d(18));p.addView(bag,-1,d(96));
   line(p,"سبد خریدت خالیه",18,a.ink).setGravity(Gravity.CENTER);
   line(p,"برای شروع، گوشی مورد نظرت رو انتخاب کن.",14,a.ui.muted).setGravity(Gravity.CENTER);
   p.addView(new Space(a),1,d(14));p.addView(a.action("مشاهده گوشی‌ها",v->a.reload()));return;
  }
  TextView badge=a.label(numbers.format(count)+" کالا",13);a.paint(badge,0xffe1f4ee);badge.setTextColor(teal);header.addView(badge);
  for(int i=0;i<items.length();i++)item(items.getJSONObject(i));
  LinearLayout summary=card();a.paint(summary,0xffe1f3ef);line(summary,"جمع فعلی سبد",14,0xff345b58);
  line(summary,shop.total(data.getJSONObject("totals"),"total_price"),21,teal);
  summary.addView(new Space(a),1,d(12));summary.addView(a.action("تکمیل خرید و ثبت سفارش",v->new Checkout(shop,items).start()));
  TextView orders=a.ui.button("مشاهده سفارش‌های قبلی",0,teal,v->shop.account.show());orders.setTextSize(14);a.list.addView(orders,-1,-2);
 }
 void item(JSONObject o)throws Exception{
  String name=a.clean(o.getString("name")),key=o.getString("key");int q=o.getInt("quantity");
  LinearLayout p=card(),top=a.box(true);p.addView(top,-1,-2);
  ImageView photo=a.image(o,100);a.paint(photo,soft);photo.setPadding(d(7),d(7),d(7),d(7));top.addView(photo,d(86),d(100));
  LinearLayout info=a.box(false);info.setPadding(0,0,d(12),0);a.flex(top,info);
  line(info,name,15,a.ink).setTypeface(a.ui.bold);
  JSONArray attrs=o.optJSONArray("variation");
  for(int i=0;attrs!=null&&i<attrs.length();i++){
   JSONObject attr=attrs.getJSONObject(i);line(info,a.clean(attr.optString("attribute")+": "+attr.optString("value")),13,a.ui.muted);
  }
  line(info,shop.total(o.getJSONObject("totals"),"line_total"),16,teal);
  View divider=new View(a);divider.setBackgroundColor(0xffedf0f5);LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,d(1));lp.setMargins(0,d(12),0,d(10));p.addView(divider,lp);
  LinearLayout controls=a.box(true),step=a.box(true);p.addView(controls,-1,-2);a.paint(step,0xffecf3f6);step.setPadding(d(4),0,d(4),0);controls.addView(step);
  JSONObject limits=o.optJSONObject("quantity_limits");int by=limits==null?1:Math.max(1,limits.optInt("multiple_of",1));
  boolean editable=limits==null||limits.optBoolean("editable",true);
  adjust(step,"+","افزایش تعداد",editable&&(limits==null||q+by<=limits.optInt("maximum",Integer.MAX_VALUE)),v->shop.cart("update-item",q+by,key));
  TextView quantity=a.label(numbers.format(q),16);quantity.setGravity(Gravity.CENTER);step.addView(quantity);
  adjust(step,"−","کاهش تعداد",editable&&q-by>=(limits==null?1:Math.max(1,limits.optInt("minimum",1))),v->shop.cart("update-item",q-by,key));
  a.flex(controls,new Space(a));TextView remove=a.ui.button("حذف",0,0xffb03947,v->new AlertDialog.Builder(a).setTitle("حذف از سبد خرید؟").setMessage(name).setNegativeButton("انصراف",null).setPositiveButton("حذف",(dialog,k)->shop.cart("remove-item",0,key)).show());
  remove.setTextSize(14);remove.setMinWidth(d(52));remove.setMinHeight(d(48));controls.addView(remove);
 }
 void adjust(LinearLayout p,String symbol,String description,boolean enabled,View.OnClickListener click){
  TextView t=a.ui.button(symbol,0,teal,click);t.setContentDescription(description);t.setTextSize(19);t.setEnabled(enabled);t.setAlpha(enabled?1f:.32f);p.addView(t,d(48),d(48));
 }
}
