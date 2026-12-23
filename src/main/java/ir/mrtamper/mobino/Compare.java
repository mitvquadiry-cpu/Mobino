package ir.mrtamper.mobino;
import android.app.*;
import android.view.*;
import android.widget.*;
import org.json.JSONObject;
import java.util.*;

final class Compare {
 final MainActivity a; final Gallery gallery;
 final LinkedHashMap<String,JSONObject> picks=new LinkedHashMap<>();
 final WeakHashMap<TextView,String> buttons=new WeakHashMap<>();
 Compare(MainActivity a,Gallery g){this.a=a;gallery=g;}
 TextView button(JSONObject o){
  String id=o.optString("id");
  TextView b=a.ui.button("",0,a.ink,v->{
   if(!picks.containsKey(id)){
    if(picks.size()==2){new AlertDialog.Builder(a).setTitle("کدام گوشی جایگزین شود؟").setItems(names(),(dlg,i)->{picks.remove(new ArrayList<>(picks.keySet()).get(i));picks.put(id,o);refresh();show();}).show();return;}
    picks.put(id,o);refresh();if(picks.size()==1){a.shop.toast("گوشی دوم را برای مقایسه انتخاب کنید");return;}
   }
   show();
  });buttons.put(b,id);style(b,id);return b;
 }
 String[] names(){ArrayList<String> n=new ArrayList<>();for(JSONObject o:picks.values())n.add(a.clean(o.optString("name")));return n.toArray(new String[0]);}
 void style(TextView b,String id){boolean on=picks.containsKey(id);if("compact".equals(b.getTag())){b.setText(on?"✓":"⇄");b.setTypeface(android.graphics.Typeface.DEFAULT_BOLD);b.setTextSize(20);b.setContentDescription(on?"انتخاب شده برای مقایسه":"افزودن به مقایسه");b.setTextColor(on?0xffffffff:0xff476074);a.paint(b,on?0xff006b61:0xeaffffff);return;}b.setText(on?"✓ مقایسه":"＋ مقایسه");b.setTextColor(on?0xffffffff:0xff235a59);a.paint(b,on?0xff146b63:0xffe6f6f3);}
 void refresh(){for(Map.Entry<TextView,String> e:buttons.entrySet())style(e.getKey(),e.getValue());}
 TextView center(String s,int size){TextView t=a.label(s,size);t.setGravity(Gravity.CENTER);return t;}
 void show(){
  if(picks.size()==1){new AlertDialog.Builder(a).setTitle("گوشی اول").setMessage(names()[0]+"\n\nبرای ادامه، مقایسه را روی گوشی دوم بزنید.").setPositiveButton("انتخاب گوشی دوم",null).setNegativeButton("حذف انتخاب",(d,i)->{picks.clear();refresh();}).show();return;}
  if(picks.isEmpty()){a.shop.toast("روی دو محصول، گزینه مقایسه را بزنید");return;}
  JSONObject[] pair=picks.values().toArray(new JSONObject[0]);
  Dialog dlg=new Dialog(a,android.R.style.Theme_Material_Light_NoActionBar);
  LinearLayout root=a.box(false);root.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);root.setBackgroundColor(0xfff3f5fa);int pad=a.dp(10);root.setPadding(pad,pad,pad,pad);
  LinearLayout top=a.box(true);a.paint(top,a.ink);TextView title=a.label("مقایسه گوشی‌ها",18);title.setTextColor(-1);a.flex(top,title);top.addView(a.ui.button("بازگشت",0,0xffffcca6,v->dlg.dismiss()));root.addView(top);
  LinearLayout head=a.box(true);head.setGravity(Gravity.TOP);root.addView(head);
  for(JSONObject o:pair){LinearLayout col=a.box(false);a.flex(head,col);col.addView(gallery.photo(o,120),-1,a.dp(88));TextView name=center(a.clean(o.optString("name")),13);name.setMaxLines(3);col.addView(name);col.addView(a.ui.button("تغییر گوشی",0,a.coral,v->{picks.remove(o.optString("id"));refresh();dlg.dismiss();a.shop.toast("گوشی جایگزین را انتخاب کنید");}));col.setOnClickListener(v->{dlg.dismiss();gallery.detail(o);});}
  CheckBox diff=new CheckBox(a);diff.setText("فقط تفاوت‌های ثبت‌شده");diff.setTypeface(a.ui.font);root.addView(diff);
  ScrollView scroll=new ScrollView(a);LinearLayout rows=a.box(false);scroll.addView(rows);root.addView(scroll,new LinearLayout.LayoutParams(-1,0,1));rows.addView(center("در حال دریافت مشخصات…",14));
  dlg.setContentView(root);dlg.show();dlg.getWindow().setLayout(-1,-1);
  a.pool.execute(()->{List<Map<String,String>> data=new ArrayList<>();for(JSONObject o:pair){JSONObject entry=null;try{entry=gallery.record(o);}catch(Exception ignored){}Map<String,String> m=new LinkedHashMap<>();m.put("قیمت فروشگاه",a.price(o));if(o.has("is_in_stock"))m.put("وضعیت",o.optBoolean("is_in_stock")?"موجود":"ناموجود");m.putAll(gallery.specifications(o,entry));data.add(m);}
   a.runOnUiThread(()->{if(!dlg.isShowing())return;Runnable render=()->{
    rows.removeAllViews();Map<String,String> left=data.get(0),right=data.get(1);Set<String> keys=new LinkedHashSet<>(left.keySet());keys.addAll(right.keySet());
    for(String k:keys){String x=left.get(k),y=right.get(k);boolean different=x!=null&&y!=null&&!x.equals(y);if(diff.isChecked()&&(!different||k.equals("شناسه کالا")))continue;
     TextView label=center(k,13);label.setTextColor(0xff54617a);rows.addView(label);LinearLayout row=a.box(true);a.paint(row,different?0xffdaf5ed:0xffffffff);a.flex(row,center(x==null?"—":x,14));View divider=new View(a);divider.setBackgroundColor(0xffd1dbe5);row.addView(divider,a.dp(1),a.dp(28));a.flex(row,center(y==null?"—":y,14));rows.addView(row);
    }if(rows.getChildCount()==0)rows.addView(center("تفاوت قابل مقایسه‌ای ثبت نشده است.",14));scroll.scrollTo(0,0);
   };diff.setOnCheckedChangeListener((v,on)->render.run());render.run();});});
 }
}
