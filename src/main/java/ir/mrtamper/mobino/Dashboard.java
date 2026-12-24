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
 final int navy=0xff142442,white=0xffffffff,muted=0xff586880;
 void tint(android.view.View v,int first,int last,int radius){
  GradientDrawable g=new GradientDrawable(GradientDrawable.Orientation.TR_BL,new int[]{first,last});g.setCornerRadius(a.dp(radius));v.setBackground(g);
 }
 LinearLayout row(LinearLayout p,int top){
  LinearLayout r=a.box(true);r.setLayoutDirection(1);LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,-2);lp.topMargin=a.dp(top);p.addView(r,lp);return r;
 }
 TextView cell(LinearLayout r,String s,int size,int color,float weight){
  TextView t=a.label(s,size);t.setTextColor(color);t.setPadding(a.dp(3),a.dp(6),a.dp(3),a.dp(6));t.setGravity(17);
  r.addView(t,new LinearLayout.LayoutParams(weight==0?-2:0,-2,weight));return t;
 }
 void header(String title,Runnable back,Runnable reload){
  c.page(title);c.parent=back;c.parentTicket=a.generation;a.list.removeViewAt(0);
  LinearLayout h=row(a.list,0);TextView b=cell(h,"→",23,navy,0);b.setMinWidth(a.dp(48));b.setMinHeight(a.dp(48));b.setContentDescription("بازگشت");b.setOnClickListener(v->back.run());tint(b,white,white,16);
  TextView caption=cell(h,title,20,navy,1);caption.setGravity(21);caption.setPadding(0,0,a.dp(12),0);
  if(reload!=null){TextView refresh=cell(h,"↻",24,teal,0);refresh.setTypeface(android.graphics.Typeface.DEFAULT);refresh.setMinWidth(a.dp(48));refresh.setMinHeight(a.dp(48));refresh.setContentDescription("تازه‌سازی سفارش‌ها");refresh.setOnClickListener(v->reload.run());tint(refresh,pale,pale,16);}
 }
 String fa(String s){StringBuilder b=new StringBuilder();for(char x:s.toCharArray())b.append(x>='0'&&x<='9'?(char)('۰'+x-'0'):x);return b.toString();}
 void watch(LinearLayout p,JSONObject o,TextView pay){
  if(group(o)!=1||o.optLong("deadline")==0)return;
  LinearLayout band=row(p,10);tint(band,0xfffff6e6,0xffffefd6,12);band.setPadding(a.dp(10),a.dp(3),a.dp(10),a.dp(3));
  TextView hint=cell(band,"مهلت پرداخت",13,0xff844309,1);hint.setGravity(21);
  TextView clock=cell(band,"",17,0xff904509,0);clock.setTextDirection(3);clock.setFontFeatureSettings("tnum");
  clock.post(new Runnable(){public void run(){
   if(!clock.isAttachedToWindow())return;
   long s=left(o);
   if(s<=0){hint.setText("مهلت پرداخت به پایان رسید");clock.setVisibility(8);if(pay!=null)pay.setVisibility(8);return;}
   clock.setText(fa(String.format(java.util.Locale.US,"%02d:%02d:%02d",s/3600,s/60%60,s%60)));clock.postDelayed(this,1000);
  }});
 }
 void summary(LinearLayout p,JSONObject o){summary(p,o,false);}
 void summary(LinearLayout p,JSONObject o,boolean hero){
  if(hero)tint(p,navy,0xff095b5b,21);
  int g=group(o);LinearLayout h=row(p,0);
  cell(h,"سفارش  "+fa(o.optString("number")),16,hero?white:navy,1).setGravity(21);
  TextView badge=cell(h,"●  "+o.optString("status"),12,g==1?0xff884409:g==2?red:teal,0);
  badge.setMaxWidth(a.dp(132));badge.setPadding(a.dp(10),a.dp(5),a.dp(10),a.dp(5));tint(badge,g==1?0xffffefd6:g==2?0xffffe9ed:pale,g==1?0xffffefd6:g==2?0xffffe9ed:pale,20);
  if(!hero){String[] lines=o.optString("items").trim().split("\n");if(!lines[0].isEmpty()){
   TextView preview=cell(row(p,4),lines[0]+(lines.length>1?fa(" و "+(lines.length-1)+" ردیف دیگر"):""),14,muted,1);preview.setGravity(21);preview.setMaxLines(2);preview.setEllipsize(android.text.TextUtils.TruncateAt.END);
  }}
  if(group(o)==0){
   boolean hold="on-hold".equals(o.optString("state"));
   int accent=hero?0xff96f3df:teal;
   LinearLayout track=row(p,12);int step=hold?1:2;
   for(int i=0;i<3;i++){
    if(i>0){android.view.View line=new android.view.View(a);line.setBackgroundColor(i<step?accent:0xffadbdca);track.addView(line,new LinearLayout.LayoutParams(0,a.dp(2),1));}
    TextView dot=cell(track,fa(""+(i+1)),12,i<2?(hero?navy:white):muted,0);dot.setMinWidth(a.dp(28));int fill=i<2?accent:0xffedf2f6;tint(dot,fill,fill,16);
   }
   LinearLayout captions=row(p,0);cell(captions,"ثبت سفارش",11,accent,1).setGravity(21);cell(captions,hold?"در انتظار تأیید":"در حال پردازش",12,accent,1.5f);cell(captions,"تکمیل",11,hero?white:muted,1).setGravity(19);
  }
  LinearLayout divider=row(p,10);divider.setMinimumHeight(a.dp(1));divider.setBackgroundColor(hero?0x40ffffff:0xffe8edf3);
  LinearLayout total=row(p,6);cell(total,"مبلغ کل",13,hero?0xffbfeae8:muted,0);cell(total,fa(o.optString("total")),19,hero?white:navy,1).setGravity(19);
 }
 void orders(boolean due){orders(due?1:0);}
 void orders(int due){
  header("سفارش‌های من",this::home,()->c.request("action=mba_native&op=panel",r->{if(r.has("login")){c.panel(r);return;}c.nonce=r.optString("nonce");new Dashboard(c,r).orders(due);}));
  String[] names={"فعال","در انتظار پرداخت","لغوشده"};LinearLayout tabs=row(a.list,16);tint(tabs,0xffe5ebf2,0xffe5ebf2,17);int d=a.dp(4);tabs.setPadding(d,d,d,d);
  for(int i=0;i<3;i++){
   final int index=i;TextView t=cell(tabs,names[i],13,i==due?white:muted,i==1?1.7f:1f);t.setMinHeight(a.dp(48));t.setTypeface(a.ui.bold);t.setOnClickListener(v->orders(index));t.setSelected(i==due);
   if(i==due)tint(t,navy,0xff105858,14);
  }
  int n=0;
  for(int i=0;i<rows.length();i++){
   JSONObject o=rows.optJSONObject(i);if(o==null||group(o)!=due)continue;
   LinearLayout p=c.card();n++;summary(p,o);watch(p,o,null);
   TextView go=cell(row(p,12),due==1&&o.optBoolean("pay")&&left(o)>0?"جزئیات و پرداخت   ←":"مشاهده جزئیات   ←",14,due==1?white:teal,1);go.setTypeface(a.ui.bold);go.setMinHeight(a.dp(48));tint(go,due==1?teal:pale,due==1?0xff095154:pale,14);go.setOnClickListener(v->detail(o,due));
  }
  if(rows.length()>=20)text(a.list,"نمایش از میان ۲۰ سفارش اخیر",12,muted).setGravity(17);
  if(n==0)text(c.card(),"در این دسته سفارشی ندارید.",15,muted).setGravity(17);
 }
 void detail(JSONObject o,int due){
  header("جزئیات سفارش",()->orders(due),null);LinearLayout p=c.card();summary(p,o,true);
  LinearLayout items=c.card();cell(row(items,0),"اقلام سفارش",17,navy,1).setGravity(21);
  String lines=o.optString("items").trim();
  if(lines.isEmpty())text(items,"جزئیات اقلام در دسترس نیست.",14,a.ui.muted);
  else {int i=0;for(String line:lines.split("\n")){
   LinearLayout item=row(items,8);TextView num=cell(item,fa(""+(++i)),14,teal,0);num.setMinWidth(a.dp(34));tint(num,pale,pale,11);
   TextView name=cell(item,line,15,navy,1);name.setGravity(21);name.setPadding(0,a.dp(6),a.dp(10),a.dp(6));name.setTextDirection(4);
  }}
  TextView pay=null;
  if(o.optBoolean("pay")&&(o.optLong("deadline")==0||left(o)>0)){
   pay=a.action("پرداخت با زرین‌پال",v->{if(o.optLong("deadline")==0||left(o)>0)c.pay(o,v);else orders(due);});tint(pay,teal,0xff094b50,16);pay.setMinHeight(a.dp(56));pay.setTextSize(16);row(a.list,14).addView(pay,new LinearLayout.LayoutParams(-1,-2));
  }
  watch(p,o,pay);
 }
}
