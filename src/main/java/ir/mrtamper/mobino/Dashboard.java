package ir.mrtamper.mobino;

import android.app.AlertDialog;
import android.graphics.drawable.GradientDrawable;
import android.widget.*;
import org.json.*;

final class Dashboard {
 final Account c;
 final MainActivity a;
 final JSONObject data;
 final JSONArray rows;
 final int teal=0xff086960, red=0xffa13342, pale=0xffe8f6f3;
 Dashboard(Account account,JSONObject response){
  c=account;a=c.a;data=response;
  JSONArray list=data.optJSONArray("orders");rows=list==null?new JSONArray():list;
 }
 TextView text(LinearLayout p,String value,int size,int color){
  TextView t=a.label(value,size);t.setTextColor(color);p.addView(t);return t;
 }
 TextView button(String label,Runnable click){
  TextView t=a.ui.button(label,0,teal,v->click.run());t.setTextSize(14);t.setMinHeight(a.dp(48));t.setTypeface(a.ui.bold);a.paint(t,pale);return t;
 }
 void sub(String title,Runnable back){
  c.page(title);c.parent=back;c.parentTicket=a.generation;
  a.list.addView(button("بازگشت",back));
 }
 void home(){
  c.page("حساب من");LinearLayout profile=c.card();
  GradientDrawable cover=new GradientDrawable(GradientDrawable.Orientation.TL_BR,new int[]{0xff15233c,0xff214c56});cover.setCornerRadius(a.dp(20));profile.setBackground(cover);
  text(profile,"حساب کاربری",13,0xffa8dfd7);
  text(profile,data.optString("name"),20,0xffffffff);
  if(!data.optString("phone").isEmpty())text(profile,data.optString("phone"),15,0xffbcece3).setTextDirection(3);
  LinearLayout.LayoutParams gap=new LinearLayout.LayoutParams(-1,-2);gap.topMargin=a.dp(12);profile.addView(button("مشخصات و نشانی‌ها",this::profile),gap);
  balance(true);
  LinearLayout p=c.card();text(p,"سفارش‌های اخیر",18,a.ink);
  if(rows.length()==0)text(p,"هنوز سفارشی ندارید.",14,a.ui.muted);
  else {
   JSONObject o=rows.optJSONObject(0);
   if(o!=null)summary(p,o);
   p.addView(button("مشاهده سفارش‌ها",()->orders(false)));
  }
  a.list.addView(a.ui.button("به‌روزرسانی حساب",0,teal,v->c.show()));
  a.list.addView(a.ui.button("خروج از حساب",0,red,v->new AlertDialog.Builder(a).setTitle("از حساب خارج می‌شوید؟").setNegativeButton("انصراف",null).setPositiveButton("خروج",(d,k)->{
   v.setEnabled(false);c.request(c.op("logout",0),r->{c.nonce="";c.loginStore.clear(c.jar);c.show();});
  }).show()));
 }
 void profile(){
  sub("مشخصات و نشانی‌ها",this::home);
  LinearLayout p=c.card();
  String[] keys={"name","phone","billing","shipping"};
  String[] labels={"نام","موبایل","نشانی صورتحساب","نشانی تحویل"};
  for(int i=0;i<keys.length;i++){
   if(i>=2)p=c.card();
   TextView heading=text(p,labels[i],14,teal);heading.setTypeface(a.ui.bold);a.paint(heading,pale);
   String value=data.optString(keys[i]).trim();text(p,value.isEmpty()?"ثبت نشده":value,16,a.ink);
  }
 }
 void balance(boolean preview){
  String value=data.isNull("balance")?"":data.optString("balance").trim();LinearLayout p=c.card();
  if(value.isEmpty()){text(p,"موجودی کیف پول در دسترس نیست.",14,a.ui.muted);return;}
  GradientDrawable g=new GradientDrawable(GradientDrawable.Orientation.TR_BL,new int[]{0xff13284a,0xff07645f});g.setCornerRadius(a.dp(22));p.setBackground(g);
  text(p,"کیف پول من",18,0xffffffff).setTypeface(a.ui.bold);
  if(value.isEmpty()){
   text(p,"موجودی در دسترس نیست.",14,0xffccf5ea);
   p.addView(button("دریافت دوباره موجودی",c::wallet));return;
  }
  text(p,"موجودی قابل استفاده",14,0xffccf5ea);text(p,value,23,0xffffffff);
  p.addView(button("افزایش موجودی",this::charge));
  if(preview){
   LinearLayout.LayoutParams gap=new LinearLayout.LayoutParams(-1,-2);gap.topMargin=a.dp(8);
   p.addView(button("تاریخچه تراکنش‌ها",()->wallet(0)),gap);
  }
 }
 void charge(){
  sub("شارژ کیف پول",()->wallet(0));LinearLayout p=c.card();
  text(p,"مبلغ هر شارژ: ۱۰ تا ۱۰۰ میلیون تومان",15,a.ink);
  EditText input=new EditText(a);input.setHint("مبلغ به تومان");input.setInputType(android.text.InputType.TYPE_CLASS_NUMBER);p.addView(input);
  String token=java.util.UUID.randomUUID().toString();
  p.addView(a.action("ادامه با زرین‌پال",v->{
   String raw=input.getText().toString().trim();StringBuilder digits=new StringBuilder();
   for(int i=0;i<raw.length();i++){int n=Character.digit(raw.charAt(i),10);if(n<0){input.setError("فقط عدد وارد کنید");return;}digits.append(n);}
   if(!digits.toString().matches("[1-9][0-9]{7,8}")||Integer.parseInt(digits.toString())>100000000){input.setError("بین ۱۰ و ۱۰۰ میلیون تومان وارد کنید");return;}
   int amount=Integer.parseInt(digits.toString());
   new AlertDialog.Builder(a).setTitle("تأیید مبلغ شارژ").setMessage(java.text.NumberFormat.getIntegerInstance(new java.util.Locale("fa","IR")).format(amount)+" تومان برای شارژ کیف پول پرداخت می‌کنید. این پرداخت جدا از خرید است.").setNegativeButton("انصراف",null).setPositiveButton("پرداخت",(dialog,k)->{
    v.setEnabled(false);input.setEnabled(false);
    c.request(c.op("topup",0)+"&amount="+amount+"&token="+token,r->{if(r.optInt("id")<=0||r.optString("url").isEmpty()){text(p,"نسخه اتصال سایت از شارژ پشتیبانی نمی‌کند.",14,a.ink);return;}new Payment(c,r.optInt("id")).open(r.optString("url"));});
   }).show();
  }));
 }
 void wallet(int filter){
  sub("کیف پول",this::home);balance(false);
  text(a.list,"تراکنش‌های اخیر",18,a.ink);
  String[] names={"همه","واریز","برداشت"};LinearLayout tabs=a.box(true);a.list.addView(tabs);
  for(int i=0;i<names.length;i++){
   final int index=i;TextView t=button(names[i],()->wallet(index));
   if(i==filter){a.paint(t,teal);t.setTextColor(0xffffffff);}a.flex(tabs,t);
  }
  JSONArray tx=data.optJSONArray("transactions");int count=0;
  for(int i=0;tx!=null&&i<tx.length();i++){
   String[] parts=tx.optString(i).split("•",2);String line=parts[parts.length-1].trim();
   if(filter!=0&&!line.startsWith(names[filter]))continue;
   LinearLayout p=c.card();count++;
   text(p,line,17,line.startsWith("واریز")?teal:line.startsWith("برداشت")?red:a.ink);
   if(parts.length==2)text(p,parts[0].trim(),13,a.ui.muted).setTextDirection(3);
  }
  if(count==0)text(c.card(),"تراکنشی برای نمایش نیست.",15,a.ui.muted);
 }
 final long received=android.os.SystemClock.elapsedRealtime();
 int group(JSONObject o){
  switch(o.optString("state")){
   case "processing":case "on-hold":return 0;
   case "pending":return 1;
   case "cancelled":return 2;
   default:return -1;
  }
 }
 long left(JSONObject o){return o.optLong("deadline")-data.optLong("server_time")-(android.os.SystemClock.elapsedRealtime()-received)/1000;}
 void watch(LinearLayout p,JSONObject o,TextView pay){
  if(group(o)!=1||o.optLong("deadline")==0)return;
  TextView clock=text(p,"",16,0xff85440a);clock.setGravity(17);a.paint(clock,0xfffff0db);
  clock.post(new Runnable(){public void run(){
   if(!clock.isAttachedToWindow())return;
   long s=left(o);
   if(s<=0){clock.setText("مهلت پرداخت تمام شد؛ فهرست را تازه کنید");if(pay!=null)pay.setVisibility(8);return;}
   clock.setText(String.format(java.util.Locale.US,"مهلت پرداخت  ‎%02d:%02d:%02d",s/3600,s/60%60,s%60));clock.postDelayed(this,1000);
  }});
 }
 void summary(LinearLayout p,JSONObject o){
  text(p,"سفارش شماره "+o.optString("number"),16,a.ink);
  boolean pay=o.optBoolean("pay");TextView badge=text(p,o.optString("status"),13,pay?0xff85440a:teal);
  a.paint(badge,pay?0xfffff0db:pale);badge.setGravity(17);
  if(group(o)==0){
   boolean hold="on-hold".equals(o.optString("state"));
   ProgressBar bar=new ProgressBar(a,null,android.R.attr.progressBarStyleHorizontal);bar.setLayoutDirection(1);bar.setProgressTintList(android.content.res.ColorStateList.valueOf(teal));bar.setProgress(hold?35:66);p.addView(bar);
   text(p,"ثبت سفارش  ←  "+(hold?"در انتظار تأیید":"در حال پردازش")+"  ←  تکمیل سفارش",13,teal).setGravity(17);
  }
  text(p,"مبلغ کل",13,a.ui.muted);text(p,o.optString("total"),19,a.ink);
 }
 void orders(boolean due){orders(due?1:0);}
 void orders(int due){
  sub("سفارش‌های من",this::home);
  text(a.list,"حداکثر ۲۰ سفارش اخیر",13,a.ui.muted);
  String[] names={"فعال","در انتظار پرداخت","لغوشده"};LinearLayout tabs=a.box(true);a.list.addView(tabs);
  for(int i=0;i<3;i++){
   final int index=i;TextView t=button(names[i],()->orders(index));t.setTextSize(13);t.setGravity(17);
   if(i==due){a.paint(t,teal);t.setTextColor(0xffffffff);}tabs.addView(t,new LinearLayout.LayoutParams(0,-2,i==1?1.7f:1f));
  }
  a.list.addView(button("تازه‌سازی سفارش‌ها",()->c.request("action=mba_native&op=panel",r->{if(r.has("login")){c.panel(r);return;}c.nonce=r.optString("nonce");new Dashboard(c,r).orders(due); })));
  int n=0;
  for(int i=0;i<rows.length();i++){
   JSONObject o=rows.optJSONObject(i);if(o==null||group(o)!=due)continue;
   LinearLayout p=c.card();n++;summary(p,o);watch(p,o,null);
   p.addView(button("جزئیات سفارش",()->detail(o,due)));
  }
  if(n==0)text(c.card(),"در این دسته سفارشی ندارید.",15,a.ui.muted);
 }
 void detail(JSONObject o,int due){
  sub("جزئیات سفارش",()->orders(due));LinearLayout p=c.card();summary(p,o);
  LinearLayout items=c.card();text(items,"اقلام سفارش",17,a.ink);
  String lines=o.optString("items").trim();
  if(lines.isEmpty())text(items,"جزئیات اقلام در دسترس نیست.",14,a.ui.muted);
  else for(String line:lines.split("\n"))text(items,line,15,a.ink);
  TextView pay=null;
  if(o.optBoolean("pay")&&(o.optLong("deadline")==0||left(o)>0)){
   pay=a.action("پرداخت با زرین‌پال",v->{if(o.optLong("deadline")==0||left(o)>0)c.pay(o,v);else orders(due);});a.list.addView(pay);
  }
  watch(p,o,pay);
 }
}
