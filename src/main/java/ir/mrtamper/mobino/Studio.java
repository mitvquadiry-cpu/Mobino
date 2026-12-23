package ir.mrtamper.mobino;
import android.app.AlertDialog;
import android.graphics.*;
import android.graphics.drawable.Drawable;
import android.view.*;
import android.view.inputmethod.*;
import android.widget.*;
import android.content.SharedPreferences;
import org.json.JSONObject;
import java.util.*;

final class Studio {
 final MainActivity a;
 final Typeface bold,font;
 final SharedPreferences prefs;
 final Set<String> hearts;
 boolean saved;
 LinearLayout pair,nav,searchBar;
 final int muted=0xff62708b;
 Studio(MainActivity activity){
  a=activity;bold=Typeface.createFromAsset(a.getAssets(),"v800.ttf");font=Typeface.createFromAsset(a.getAssets(),"v450.ttf");
  prefs=a.getSharedPreferences("studio",0);hearts=new HashSet<>(prefs.getStringSet("liked",Collections.emptySet()));
 }
 int d(int x){return a.dp(x);}
 TextView button(String text,int icon,int color,View.OnClickListener click){
  TextView t=a.label(text,12);t.setGravity(Gravity.CENTER);t.setTextColor(color);t.setMinHeight(d(46));t.setPadding(d(6),d(5),d(6),d(5));
  if(icon!=0){Drawable img=a.getDrawable(icon).mutate();img.setTint(color);img.setBounds(0,0,d(21),d(21));t.setCompoundDrawables(null,img,null,null);}
  t.setOnClickListener(click);return t;
 }
 final ConnectionBar connection=new ConnectionBar();
 void mount(){
  LinearLayout root=a.box(false);root.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);root.setBackgroundColor(0xfff4f6f9);
  int width=a.getResources().getConfiguration().screenWidthDp;
  int pad=d(Math.max(width<360?8:12,(width-760)/2));
  root.setPadding(pad,0,pad,d(6));
  root.setOnApplyWindowInsetsListener((v,i)->{v.setPadding(pad+i.getSystemWindowInsetLeft(),i.getSystemWindowInsetTop(),pad+i.getSystemWindowInsetRight(),i.getSystemWindowInsetBottom()+d(6));return i;});
  connection.mount(a,root);
  root.setSystemUiVisibility(View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR|View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR);
  LinearLayout head=a.box(true);head.setPadding(0,d(5),0,d(5));ImageView logo=new ImageView(a);logo.setImageResource(R.drawable.logo);head.addView(logo,d(32),d(32));
  TextView title=a.label("موبینو",width<360?20:23);title.setSingleLine();title.setAutoSizeTextTypeUniformWithConfiguration(14,23,1,android.util.TypedValue.COMPLEX_UNIT_SP);title.setOnClickListener(v->browse("",0,false));a.flex(head,title);
  head.addView(button("",R.drawable.ic_grid,a.ink,v->a.categories(1)),d(48),d(48));((TextView)head.getChildAt(2)).setContentDescription("دسته‌بندی‌ها");TextView compareLink=button("مقایسه",0,0xff006b61,v->a.gallery.compare.show());compareLink.setTypeface(bold);compareLink.setPadding(d(12),0,d(12),0);a.paint(compareLink,0xffdef2ec);head.addView(compareLink,-2,d(44));root.addView(head);
  LinearLayout bar=searchBar=a.box(true);a.paint(bar,Color.WHITE);a.query=new EditText(a);a.query.setBackground(null);bar.setPadding(d(3),d(3),d(3),d(3));a.query.setHint(width<370?"جست‌وجو…":"جست‌وجوی گوشی یا برند…");a.query.setHintTextColor(muted);a.query.setTextColor(a.ink);a.query.setTypeface(font);a.query.setTextSize(14);a.query.setSingleLine();a.query.setImeOptions(EditorInfo.IME_ACTION_SEARCH);
  TextView go=button("",R.drawable.ic_search,muted,v->browse(a.query.getText().toString().trim(),0,false));go.setContentDescription("جست‌وجو");bar.addView(go,d(46),d(48));a.flex(bar,a.query);
  a.query.setOnEditorActionListener((v,id,e)->go.performClick());TextView filters=button("",R.drawable.ic_sliders,Color.WHITE,v->a.shop.filters());filters.setContentDescription("فیلترها");a.paint(filters,0xff006b61);bar.addView(filters,d(46),d(46));root.addView(bar,-1,-2);
  a.scroll=new ScrollView(a);a.list=a.box(false);a.list.setPadding(0,d(14),0,d(16));a.scroll.addView(a.list);root.addView(a.scroll,new LinearLayout.LayoutParams(-1,0,1));
  nav=a.box(true);a.paint(nav,Color.WHITE);nav.setPadding(d(5),d(5),d(5),d(5));nav.setMinimumHeight(d(62));nav.setElevation(d(2));root.addView(nav,-1,-2);a.setContentView(root);
 }
 void tabs(int active){nav.removeAllViews();String[] names={"خانه","علاقه‌ها","سبد خرید","حساب"};int[] icons={R.drawable.ic_home,R.drawable.ic_heart,R.drawable.ic_bag,R.drawable.ic_user};
  searchBar.setVisibility(active>=2?View.GONE:View.VISIBLE);
  if(active==3){a.query.clearFocus();a.getSystemService(InputMethodManager.class).hideSoftInputFromWindow(a.query.getWindowToken(),0);}
  connection.reset();for(int i=0;i<4;i++){final int j=i;TextView tab=button(names[i],icons[i],i==active?0xff006b61:0xff637084,v->{switch(j){case 0:browse("",0,false);break;case 1:browse("",0,true);break;case 2:a.shop.cart("",0,"");break;default:a.shop.account.show();}});tab.setCompoundDrawablePadding(d(3));tab.setTextSize(11);tab.setPadding(d(2),d(6),d(2),d(6));if(i==active){tab.setTypeface(bold);a.paint(tab,0xffdef2ec);}a.flex(nav,tab);}
 }
 void browse(String q,int order,boolean likes){saved=likes;a.search=q;a.query.setText(q);a.query.clearFocus();a.getSystemService(InputMethodManager.class).hideSoftInputFromWindow(a.query.getWindowToken(),0);a.category=0;a.categoryName="همه محصولات";a.sort=order;a.shop.reset();}
 String includes(){if(!saved)return "";StringBuilder b=new StringBuilder();for(String id:hearts)b.append("&include%5B%5D=").append(id);return b.toString();}
 void hero(){
  ImageView banner=new ImageView(a);banner.setImageResource(R.drawable.feature);banner.setAdjustViewBounds(true);banner.setScaleType(ImageView.ScaleType.FIT_CENTER);banner.setContentDescription("پرچم‌دارها؛ نمایش پرفروش‌ترین‌ها");a.paint(banner,a.ink);banner.setClipToOutline(true);banner.setOnClickListener(v->browse("",3,false));a.list.addView(banner,-1,-2);
  /*a.paint(hero,a.ink);hero.setClipToOutline(true);ImageView art=new ImageView(a);art.setScaleType(ImageView.ScaleType.FIT_XY);art.setImageResource(R.drawable.orbit);hero.addView(art,-1,-1);
  LinearLayout copy=a.box(false);copy.setGravity(Gravity.RIGHT|Gravity.CENTER_VERTICAL);copy.setPadding(0,0,d(16),0);
  TextView tag=a.label("منتخب موبینو",12);tag.setTextColor(0xffffb397);copy.addView(tag);TextView title=a.label("پرفروش‌ترین‌ها",19);title.setTextColor(Color.WHITE);title.setPadding(0,0,d(8),d(8));copy.addView(title);
  hero.setOnClickListener(v->browse("",3,false));TextView link=button("  دیدن محصولات  ←  ",0,Color.WHITE,v->hero.performClick());link.setMinHeight(d(36));a.paint(link,a.coral);copy.addView(link);hero.addView(copy,-1,-1);a.list.addView(hero,-1,d(155));
  */
  LinearLayout chips=a.box(true);chips.setPadding(0,d(12),0,0);for(String name:new String[]{"اپل","سامسونگ","شیائومی","پوکو"}){if(chips.getChildCount()>0)chips.addView(new Space(a),d(6),1);TextView chip=button(name,0,a.ink,v->browse(name.equals("اپل")?"آیفون":name.equals("سامسونگ")?"گلکسی":name,0,false));a.paint(chip,Color.WHITE);a.flex(chips,chip);}a.list.addView(chips);
 }
 boolean home(){return !saved&&a.category==0&&a.search.isEmpty()&&a.shop.params().isEmpty()&&a.sort==0;}
 boolean start(){pair=null;tabs(saved?1:0);boolean home=home();if(home){hero();a.list.addView(button("کیف پول  •  موجودی و شارژ",0,0xff006b61,v->a.shop.account.wallet()));}
  LinearLayout line=a.box(true);a.flex(line,a.label(saved?"علاقه‌مندی‌ها":home?"منتخب اپل و سامسونگ":!a.search.isEmpty()?a.search:a.categoryName,16));
  line.addView(button((home?"منتخب":a.sorts[a.sort])+" ▾",0,a.coral,v->new AlertDialog.Builder(a).setItems(a.sorts,(dlg,i)->{a.sort=i;a.reload();}).show()));a.list.addView(line);
  if(!a.shop.params().isEmpty())a.list.addView(button(a.shop.filterTitle()+"  •  حذف فیلترها ×",0,a.coral,v->a.shop.reset()));
  if(saved&&hearts.isEmpty()){a.list.addView(a.label("برای نگه داشتن گوشی‌های دلخواهت، قلب روی کارت را بزن.",15));a.list.addView(a.action("گشت‌وگذار در فروشگاه",v->browse("",0,false)));return false;}return true;
 }
 LinearLayout tile(JSONObject o,String name,String cost){
  if(pair==null){pair=a.box(true);pair.setGravity(Gravity.TOP);pair.setPadding(0,0,0,d(10));a.list.addView(pair);a.flex(pair,new Space(a));pair.addView(new Space(a),d(10),1);a.flex(pair,new Space(a));}
  LinearLayout tile=a.box(false);a.paint(tile,Color.WHITE);tile.setElevation(d(1));int index=pair.getChildAt(0) instanceof Space?0:2;pair.removeViewAt(index);pair.addView(tile,index,new LinearLayout.LayoutParams(0,-2,1));if(index==2)pair=null;
  FrameLayout photo=new FrameLayout(a);ImageView image=a.image(o,140);image.setPadding(d(12),d(16),d(12),d(4));photo.addView(image,-1,-1);String id=o.optString("id");
  TextView like=button(hearts.contains(id)?"♥":"♡",0,a.coral,v->{if(!hearts.remove(id))hearts.add(id);prefs.edit().putStringSet("liked",new HashSet<>(hearts)).apply();((TextView)v).setText(hearts.contains(id)?"♥":"♡");if(saved)a.reload();});like.setContentDescription("علاقه‌مندی: "+name);like.setTextSize(23);a.paint(like,0xecffffff);photo.addView(like,new FrameLayout.LayoutParams(d(44),d(44),Gravity.LEFT|Gravity.TOP));tile.addView(photo,-1,d(144));
  TextView title=a.label(name,13);title.setLines(2);title.setEllipsize(android.text.TextUtils.TruncateAt.END);tile.addView(title);TextView money=a.label(cost,14);money.setTypeface(bold);money.setTextColor(a.coral);money.setGravity(Gravity.LEFT);money.setPadding(d(10),0,d(10),d(12));tile.addView(money);return tile;
 }
 void error(Runnable retry,String detail){connection.failed(retry);}
}
