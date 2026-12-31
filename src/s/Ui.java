package s;
import android.app.Dialog; import android.graphics.drawable.*; import android.view.*; import android.widget.*;
// menu kecil, kartu modal, dan kartu notifikasi
class Ui {
 static final int INFO=0,OK=1,WARN=2,ERR=3;
 static final int[] TINT={0xff1ea7e1,0xff22b455,0xffe8a317,0xffe5484d},SOFT={0xffe3f5fd,0xffe4f8ea,0xfffdf3d6,0xfffde8e8};
 static final String[] ICON={"info","circle_check","warning","alert"};
 static Drawable icon(Main m,String n,int color,int size){Drawable d=m.getResources().getDrawable(m.getResources().getIdentifier("ic_"+n,"drawable",m.getPackageName())).mutate();d.setTint(color);d.setBounds(0,0,m.dp(size),m.dp(size));return d;}
 static GradientDrawable box(Main m,int... c){GradientDrawable g=m.bg(16,c);if(c.length>1)g.setOrientation(GradientDrawable.Orientation.LEFT_RIGHT);g.setStroke(m.dp(1),0xffe6e7ef);return g;}
 static TextView text(Main m,String s,int size,int color){TextView t=new TextView(m);t.setText(s);t.setTextSize(size);t.setTextColor(color);return t;}
 static LinearLayout card(Main m,int type,String title,String msg,final Runnable close){
  LinearLayout c=m.col();c.setPadding(m.dp(14),m.dp(14),m.dp(14),m.dp(14));c.setBackground(box(m,SOFT[type],0xffffffff,0xffffffff));
  LinearLayout r=new LinearLayout(m);c.addView(r);
  ImageView i=new ImageView(m);i.setImageDrawable(icon(m,ICON[type],TINT[type],22));i.setScaleType(ImageView.ScaleType.CENTER);i.setBackground(box(m,0xffffffff));r.addView(i,new LinearLayout.LayoutParams(m.dp(44),m.dp(44)));
  LinearLayout t=m.col();t.setPadding(m.dp(12),0,m.dp(8),0);r.addView(t,new LinearLayout.LayoutParams(0,-2,1));
  TextView h=text(m,title,16,Main.INK);h.setTypeface(null,1);t.addView(h);if(msg!=null)t.addView(text(m,msg,13,Main.GREY));
  TextView x=text(m,"✕",16,Main.GREY);x.setPadding(m.dp(8),0,m.dp(2),m.dp(8));x.setOnClickListener(new View.OnClickListener(){public void onClick(View v){close.run();}});r.addView(x);
  return c;
 }
 static void modal(Main m,int type,String title,String msg,View body,String ok,final Runnable action){
  final Dialog d=new Dialog(m);d.requestWindowFeature(Window.FEATURE_NO_TITLE);
  LinearLayout c=card(m,type,title,msg,new Runnable(){public void run(){d.dismiss();}});if(body!=null)c.addView(body,new LinearLayout.LayoutParams(-1,-2));
  TextView b=text(m,ok,14,-1);b.setGravity(17);b.setBackground(m.bg(12,type==ERR?TINT[ERR]:Main.BLUE));b.setOnClickListener(new View.OnClickListener(){public void onClick(View v){d.dismiss();action.run();}});
  LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(-1,m.dp(42));p.topMargin=m.dp(12);c.addView(b,p);
  d.setContentView(c);d.getWindow().setBackgroundDrawable(new ColorDrawable(0));d.show();d.getWindow().setLayout((int)Math.min(m.getResources().getDisplayMetrics().widthPixels*.9f,m.dp(380)),-2);
 }
 static void banner(final Main m,String s){
  String l=s.toLowerCase();int type=l.contains("fail")||l.contains("damaged")?ERR:l.contains("skipped")||l.contains("finish")||l.contains("cannot")||l.contains("invalid")||l.contains("must")||l.contains("already")||l.contains("still")?WARN:s.contains("✅")||l.contains("saved")||l.contains("verified")||l.contains("updated")||l.contains("extracted")?OK:INFO;
  final View old=m.screen.findViewWithTag("banner");if(old!=null)m.screen.removeView(old);
  final View[] v={null};final Runnable close=new Runnable(){public void run(){m.screen.removeView(v[0]);}};
  v[0]=card(m,type,new String[]{"Information","Success","Warning","Error"}[type],s.replace(" ✅",""),close);v[0].setTag("banner");v[0].setElevation(m.dp(8));
  FrameLayout.LayoutParams p=new FrameLayout.LayoutParams(-1,-2,48);p.setMargins(m.dp(14),m.dp(12),m.dp(14),0);m.screen.addView(v[0],p);m.ui.postDelayed(close,5000);
 }
 // menu kecil di dekat tombol, selebar teksnya
 static void menu(Main m,View anchor,String[] items,String[] icons,final Runnable[] actions){
  LinearLayout c=m.col();c.setPadding(m.dp(6),m.dp(6),m.dp(6),m.dp(6));c.setBackground(box(m,0xffffffff));
  final PopupWindow w=new PopupWindow(c,-2,-2,true);w.setBackgroundDrawable(new ColorDrawable(0));w.setElevation(m.dp(8));
  for(int i=0;i<items.length;i++){final int k=i;boolean del=icons[i].equals("trash");TextView t=text(m,items[i],14,del?TINT[ERR]:Main.INK);t.setGravity(16);t.setSingleLine();
   t.setCompoundDrawables(icon(m,icons[i],del?TINT[ERR]:Main.BLUE,18),null,null,null);t.setCompoundDrawablePadding(m.dp(10));t.setPadding(m.dp(10),m.dp(10),m.dp(16),m.dp(10));
   t.setOnClickListener(new View.OnClickListener(){public void onClick(View v){w.dismiss();actions[k].run();}});c.addView(t,new LinearLayout.LayoutParams(-1,-2));}
  c.measure(0,0);w.setWidth(c.getMeasuredWidth());w.showAsDropDown(anchor,anchor.getWidth()-c.getMeasuredWidth(),0);
 }
}
