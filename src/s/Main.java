package s;
import android.app.*; import android.content.*; import android.database.Cursor; import android.graphics.*; import android.media.*;
import android.net.Uri; import android.os.*; import android.provider.DocumentsContract; import android.view.*; import android.widget.*;
import java.io.*; import java.util.*; import java.util.concurrent.*; import java.util.zip.*; import org.json.*;
public class Main extends Activity {
 static class Pic { Uri u; String n; long t,size; String key; }
 static volatile boolean creating,cancel,cancellable;static boolean done;static volatile int percent;static List<Pic> pics=new ArrayList<Pic>();
 LinearLayout chooseBox,options;Button doneBtn,createBtn,navCreate;TextView picked;Spin spin;TextView bin;
 static volatile boolean busy,visible;static Main current;static File pending;static String pendingName;
 LinearLayout root,list; TextView status; EditText fps; Spinner sort; ImageView view;
 File lib,outFile; volatile boolean playing; Thread producer; Handler ui=new Handler(Looper.getMainLooper());
 ProgressBar bar;LinearLayout home,make,edit,set,header,nav,hero,stats,playerBox,editList;TextView sVid,sSize,sPic,myTitle,fab;ScrollView sv;FrameLayout screen;Player player;
 static final int INK=0xff171a3a,GREY=0xff767a99,BLUE=0xff6366f1,GLASS=0xc8ffffff;int tab;
 int dp(float v){return (int)(v*getResources().getDisplayMetrics().density+.5f);}
 android.graphics.drawable.GradientDrawable bg(int radius,int... c){android.graphics.drawable.GradientDrawable g=new android.graphics.drawable.GradientDrawable();g.setCornerRadius(dp(radius));if(c.length>1){g.setColors(c);g.setOrientation(android.graphics.drawable.GradientDrawable.Orientation.TL_BR);}else g.setColor(c[0]);return g;}
 LinearLayout card(ViewGroup p,int... c){LinearLayout l=col();l.setPadding(dp(16),dp(14),dp(16),dp(14));l.setBackground(bg(22,c.length==0?new int[]{GLASS}:c));LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,-2);lp.setMargins(0,dp(8),0,dp(8));p.addView(l,lp);return l;}
 TextView label(ViewGroup p,String s,int size,int color){TextView t=text(p,s);t.setTextSize(size);t.setTextColor(color);if(size>=18)t.setTypeface(Typeface.DEFAULT_BOLD);return t;}
 TextView stat(LinearLayout row,String name){LinearLayout l=col();l.setGravity(17);l.setPadding(0,dp(14),0,dp(14));l.setBackground(bg(20,GLASS));LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(0,-2,1);lp.setMargins(dp(3),0,dp(3),0);row.addView(l,lp);TextView v=label(l,"0",20,INK);v.setGravity(17);label(l,name,12,GREY).setGravity(17);return v;}
 SharedPreferences prefs(){return getSharedPreferences("settings",0);}
 void orient(){setRequestedOrientation(player!=null&&player.isFull?10:prefs().getBoolean("rotate",false)?4:1);}
 void icon(TextView t,String name,int color,int size){
  android.graphics.drawable.Drawable d=getResources().getDrawable(getResources().getIdentifier("ic_"+name,"drawable",getPackageName())).mutate();
  d.setTint(color);d.setBounds(0,0,dp(size),dp(size));t.setCompoundDrawables(null,d,null,null);
 }
 void navItem(String text,String name,final int page){
  btn(nav,text,new Runnable(){public void run(){page(page);}});Button b=(Button)nav.getChildAt(nav.getChildCount()-1);
  boolean main=page==1;b.setTextColor(main?-1:BLUE);b.setBackground(bg(16,main?BLUE:0xffeceeff));b.setTextSize(11);b.getLayoutParams().height=dp(56);b.setPadding(0,dp(7),0,0);b.setGravity(49);icon(b,name,main?-1:BLUE,22);
 }
 void page(int t){closePlayer();tab=t;bin.setVisibility(t==1?0:8);LinearLayout[] a={home,make,edit,set};for(int i=0;i<4;i++)a[i].setVisibility(i==t?0:8);fab.setVisibility(t==0?0:8);sv.scrollTo(0,0);if(t==2)editPage();}
 protected void onCreate(Bundle b){
  super.onCreate(b); lib=new File(getFilesDir(),"lvf"); lib.mkdirs(); current=this; if(!busy&&pending==null){wipe(getCacheDir()); for(File x:lib.listFiles())if(x.getName().endsWith(".part"))x.delete();}
  if(Build.VERSION.SDK_INT>=33)requestPermissions(new String[]{"android.permission.POST_NOTIFICATIONS"},9);
  getWindow().setStatusBarColor(0xffeef0ff);getWindow().getDecorView().setSystemUiVisibility(8192);orient();
  screen=new FrameLayout(this);setContentView(screen);
  LinearLayout all=col();all.setBackground(bg(0,0xffeef0ff,0xfff8f8fc,0xffe6e0ff));screen.addView(all);
  sv=new ScrollView(this);sv.setFillViewport(true);all.addView(sv,new LinearLayout.LayoutParams(-1,0,1));
  root=col();root.setPadding(dp(18),dp(16),dp(18),dp(90));sv.addView(root);
  header=new LinearLayout(this);header.setGravity(80);root.addView(header);label(header,"StarPack",30,INK);
  TextView sub=label(header,"  Timelapse Studio",12,GREY);sub.setPadding(0,0,0,dp(5));sub.setLayoutParams(new LinearLayout.LayoutParams(0,-2,1));
  bin=label(header,"",0,INK);bin.setTextSize(0);bin.setContentDescription("Clear or cancel");bin.setPadding(dp(10),dp(6),dp(6),dp(6));icon(bin,"trash",INK,26);
  bin.setOnClickListener(new View.OnClickListener(){public void onClick(View v){trash();}});
  TextView gear=label(header,"",0,INK);gear.setTextSize(0);gear.setContentDescription("Settings");gear.setPadding(dp(10),dp(6),dp(4),dp(6));icon(gear,"settings",INK,26);gear.setOnClickListener(new View.OnClickListener(){public void onClick(View v){page(3);}});
  hero=card(root,0xff5b7cfa,0xff8b5cf6);status=label(hero,"",16,-1);
  bar=new ProgressBar(this,null,android.R.attr.progressBarStyleHorizontal);bar.setMax(1000);bar.setProgressTintList(android.content.res.ColorStateList.valueOf(-1));hero.addView(bar,new LinearLayout.LayoutParams(-1,dp(14)));hero.setVisibility(8);
  home=col();make=col();edit=col();set=col();root.addView(home);root.addView(make);root.addView(edit);root.addView(set);
  stats=new LinearLayout(this);home.addView(stats);sVid=stat(stats,"Videos");sPic=stat(stats,"Frames");sSize=stat(stats,"GB");
  playerBox=col();home.addView(playerBox);player=new Player(this);LinearLayout.LayoutParams pp=new LinearLayout.LayoutParams(-1,dp(240));pp.setMargins(0,dp(10),0,0);playerBox.addView(player,pp);playerBox.setVisibility(8);
  myTitle=label(home,"My Videos",20,INK);list=col();home.addView(list);
  LinearLayout c=card(make);label(c,"Create new video",20,INK);
  chooseBox=col();c.addView(chooseBox);
  btn(chooseBox,"Choose photos",new Runnable(){public void run(){if(!busy)pick(1,true);}});
  btn(chooseBox,"Choose folder (best for many photos)",new Runnable(){public void run(){if(!busy)startActivityForResult(new Intent(Intent.ACTION_OPEN_DOCUMENT_TREE),5);}});
  picked=label(c,"",14,GREY);picked.setGravity(17);
  btn(c,"Done selecting",new Runnable(){public void run(){if(!busy&&!pics.isEmpty()){done=true;busyUi();}}});doneBtn=(Button)c.getChildAt(c.getChildCount()-1);
  icon(doneBtn,"check",-1,20);doneBtn.setBackground(bg(16,BLUE));doneBtn.setTextColor(-1);doneBtn.getLayoutParams().height=dp(64);doneBtn.setPadding(0,dp(8),0,0);
  options=col();c.addView(options);
  label(options,"FPS",14,GREY);fps=new EditText(this);fps.setInputType(2|8192);fps.setText("30");options.addView(fps);
  label(options,"Sort by",14,GREY);sort=new Spinner(this);sort.setAdapter(new ArrayAdapter<String>(this,android.R.layout.simple_spinner_dropdown_item,new String[]{"Name A-Z","Name Z-A","Date: oldest first","Date: newest first"}));options.addView(sort);
  btn(options,"Create video",new Runnable(){public void run(){create();}});createBtn=(Button)options.getChildAt(options.getChildCount()-1);
  label(edit,"Edit video",20,INK);btn(edit,"Import LVF from storage",new Runnable(){public void run(){if(!busy)pick(2,false);}});editList=col();edit.addView(editList);
  LinearLayout sc=card(set);label(sc,"Settings",20,INK);CheckBox cb=new CheckBox(this);cb.setText("Allow rotation on home screen");cb.setChecked(prefs().getBoolean("rotate",false));sc.addView(cb);
  cb.setOnCheckedChangeListener(new CompoundButton.OnCheckedChangeListener(){public void onCheckedChanged(CompoundButton x,boolean on){prefs().edit().putBoolean("rotate",on).commit();orient();}});
  nav=new LinearLayout(this);nav.setPadding(dp(12),dp(6),dp(12),dp(8));nav.setBackgroundColor(0xeeffffff);all.addView(nav);
  navItem("Home","house",0);navItem("Create","plus",1);navCreate=(Button)nav.getChildAt(nav.getChildCount()-1);navItem("Edit video","square_pen",2);
  fab=new TextView(this);fab.setTextSize(0);fab.setGravity(49);fab.setPadding(0,dp(16),0,0);icon(fab,"download",-1,24);fab.setContentDescription("Import");fab.setBackground(bg(28,BLUE));fab.setElevation(dp(6));
  FrameLayout.LayoutParams fp=new FrameLayout.LayoutParams(dp(56),dp(56),85);fp.setMargins(0,0,dp(20),dp(84));screen.addView(fab,fp);
  fab.setOnClickListener(new View.OnClickListener(){public void onClick(View v){if(!busy)pick(2,false);}});
  page(0);refresh();busyUi();
  btn(sc,"Check for updates",new Runnable(){public void run(){Update.check(Main.this,true);}});
  try{label(sc,"Version "+getPackageManager().getPackageInfo(getPackageName(),0).versionName,12,GREY);}catch(Exception e){}
  if(b==null&&!busy)Update.check(this,false);
 }
 protected void onNewIntent(Intent i){super.onNewIntent(i);
  if(!"update".equals(i.getAction()))return;
  int status=i.getIntExtra("android.content.pm.extra.STATUS",1);
  if(status==-1)startActivity((Intent)i.getParcelableExtra("android.intent.extra.INTENT"));
  else if(status!=0)toast("Update not installed: "+i.getStringExtra("android.content.pm.extra.STATUS_MESSAGE"));
 }
 void busyUi(){
  chooseBox.setVisibility(done?8:0);doneBtn.setVisibility(!done&&!pics.isEmpty()?0:8);options.setVisibility(done?0:8);
  picked.setText(pics.isEmpty()?"No photos selected":pics.size()+" photos selected");fps.setEnabled(!busy);sort.setEnabled(!busy);fps.setAlpha(busy?.4f:1);sort.setAlpha(busy?.4f:1);if(busy)fps.clearFocus();doneBtn.setEnabled(!busy);doneBtn.setAlpha(busy?.4f:1);for(int i=0;i<chooseBox.getChildCount();i++){chooseBox.getChildAt(i).setEnabled(!busy);chooseBox.getChildAt(i).setAlpha(busy?.4f:1);}createBtn.setEnabled(!busy);createBtn.setAlpha(busy?.4f:1);
  if(creating){if(spin==null){spin=new Spin(-1,dp(2.5f));spin.setBounds(0,0,dp(22),dp(22));navCreate.setCompoundDrawables(null,spin,null,null);}navCreate.setText(percent+"%");}
  else if(spin!=null){spin=null;navCreate.setText("Create");icon(navCreate,"plus",-1,22);}
 }
 // hanya mengosongkan pilihan; file dan folder asli tidak pernah disentuh
 void reset(){pics=new ArrayList<Pic>();done=false;busyUi();}
 void trash(){
  if(!busy){reset();hero.setVisibility(8);toast("Selection cleared");return;}
  if(!cancellable){toast("This task cannot be cancelled here");return;}
  Ui.modal(this,Ui.WARN,"Cancel task?","The selection is cleared. Your original photos are not deleted.",null,"Cancel task",new Runnable(){public void run(){if(busy&&cancellable)cancel=true;}});
 }
 static String keyOf(ContentResolver r,Uri u){
  try{ParcelFileDescriptor f=r.openFileDescriptor(u,"r");try{String p=android.system.Os.readlink("/proc/self/fd/"+f.getFd());if(p.startsWith("/storage"))return p.replace("/mnt/user/0","");return p.startsWith("/")&&!p.contains(":")?p:u.toString();}finally{f.close();}}catch(Exception e){return u.toString();}
 }
 void play(File f,boolean raw){
  if(busy)return;if(tab!=0)page(0);playerBox.setVisibility(0);stats.setVisibility(8);sv.scrollTo(0,0);getWindow().addFlags(128);
  try{player.open(f,raw);}catch(Exception e){say("Failed: "+e);}
 }
 void closePlayer(){if(player==null||playerBox.getVisibility()!=0)return;if(player.isFull)fullscreen(false);player.stop();playerBox.setVisibility(8);stats.setVisibility(0);hero.setVisibility(8);getWindow().clearFlags(128);}
 void fullscreen(boolean on){
  int v=on?8:0;header.setVisibility(v);nav.setVisibility(v);myTitle.setVisibility(v);list.setVisibility(v);fab.setVisibility(v);hero.setVisibility(on?8:0);
  player.setFull(on);root.setPadding(on?0:dp(18),on?0:dp(16),on?0:dp(18),on?0:dp(90));
  getWindow().getDecorView().setSystemUiVisibility(on?4|2|4096|1024|512|256:8192);orient();sv.scrollTo(0,0);size();
 }
 void size(){sv.post(new Runnable(){public void run(){LinearLayout.LayoutParams p=(LinearLayout.LayoutParams)player.getLayoutParams();p.height=player.isFull?sv.getHeight():dp(240);p.topMargin=player.isFull?0:dp(10);player.setLayoutParams(p);}});}
 public void onConfigurationChanged(android.content.res.Configuration c){super.onConfigurationChanged(c);sv.postDelayed(new Runnable(){public void run(){size();}},150);}
 protected void onPause(){super.onPause();visible=false;player.pause();}
 protected void onResume(){super.onResume();current=this;visible=true;player.resume();refresh();busyUi();if(busy){hero.setVisibility(0);status.setText(Bg.text);}deliver();}
 void deliver(){if(visible&&pending!=null){File f=pending;pending=null;save(f,"video/mp4",pendingName);}}
 static void wipe(File d){File[] l=d.listFiles();if(l!=null)for(File x:l){if(x.isDirectory())wipe(x);x.delete();}}
 protected void onDestroy(){if(isFinishing()){player.stop();if(!busy&&pending==null)wipe(getCacheDir());}super.onDestroy();}
 LinearLayout col(){LinearLayout l=new LinearLayout(this);l.setOrientation(1);return l;}
 TextView text(ViewGroup p,String s){TextView t=new TextView(this);t.setText(s);p.addView(t);return t;}
 void btn(ViewGroup p,String s,final Runnable r){Button b=new Button(this);b.setText(s);b.setAllCaps(false);b.setTextSize(13);b.setStateListAnimator(null);b.setMinWidth(0);b.setMinimumWidth(0);b.setPadding(dp(4),0,dp(4),0);
  boolean main=s.startsWith("Create video")||s.startsWith("Pilih")||s.startsWith("＋")||s.equals("Play");b.setTextColor(main?-1:BLUE);b.setBackground(bg(16,main?BLUE:0xffeceeff));
  b.setOnClickListener(new View.OnClickListener(){public void onClick(View v){r.run();}});
  boolean row=p instanceof LinearLayout&&((LinearLayout)p).getOrientation()==0;LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(row?0:-1,dp(46),row?1:0);lp.setMargins(dp(3),dp(5),dp(3),dp(3));p.addView(b,lp);}
 void say(final String s){
  if(cancel&&cancellable&&Looper.myLooper()!=Looper.getMainLooper())throw new RuntimeException("Cancelled");
  if(creating){java.util.regex.Matcher y=java.util.regex.Pattern.compile("(Packing|Checking) (\\d+)/(\\d+)").matcher(s);if(y.find()){percent=(int)((y.group(1).equals("Packing")?0:50)+Long.parseLong(y.group(2))*50/Math.max(1,Long.parseLong(y.group(3))));ui.post(new Runnable(){public void run(){if(creating)current.navCreate.setText(percent+"%");}});}}
  if(busy)Bg.update(s.replace(" ✅",""));ui.post(new Runnable(){public void run(){Main m=current;m.status.setText(s.replace(" ✅",""));android.graphics.drawable.Drawable ok=null;
   if(s.contains("✅")){ok=m.getResources().getDrawable(m.getResources().getIdentifier("ic_circle_check","drawable",m.getPackageName())).mutate();ok.setBounds(0,0,m.dp(22),m.dp(22));}
   m.status.setCompoundDrawables(ok,null,null,null);m.status.setCompoundDrawablePadding(m.dp(8));if(!m.player.isFull)m.hero.setVisibility(0);java.util.regex.Matcher x=java.util.regex.Pattern.compile("(\\d+)/(\\d+)").matcher(s);if(x.find())m.bar.setProgress((int)(Long.parseLong(x.group(1))*1000/Math.max(1,Long.parseLong(x.group(2)))));}});}
 static String hash(InputStream in,OutputStream out)throws Exception{
  java.security.MessageDigest d=java.security.MessageDigest.getInstance("SHA-256");byte[] b=new byte[1<<16];int n;
  try{while((n=in.read(b))>0){d.update(b,0,n);if(out!=null)out.write(b,0,n);}}finally{in.close();}
  return new java.math.BigInteger(1,d.digest()).toString(16);
 }
 void verify(File f)throws Exception{
  JSONArray a=meta(f).getJSONArray("frames");ZipFile z=new ZipFile(f);
  try{for(int i=0;i<a.length();i++){JSONObject o=a.getJSONObject(i);ZipEntry e=z.getEntry(o.getString("file"));if(e==null)throw new IOException("Missing frame: "+o.getString("file"));
    CRC32 c=new CRC32();String h=hash(new CheckedInputStream(z.getInputStream(e),c),null);
    if(c.getValue()!=e.getCrc()||(o.has("sha256")&&!h.equals(o.getString("sha256"))))throw new IOException("Damaged frame: "+o.getString("file"));
    say("Checking "+(i+1)+"/"+a.length());}
  }finally{z.close();}
 }
 void pick(int code,boolean many){startActivityForResult(new Intent(Intent.ACTION_OPEN_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE).setType(many?"image/*":"*/*").putExtra(Intent.EXTRA_ALLOW_MULTIPLE,many),code);}
 void save(File f,String type,String name){outFile=f;startActivityForResult(new Intent(Intent.ACTION_CREATE_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE).setType(type).putExtra(Intent.EXTRA_TITLE,name),3);}
 interface Job{void run()throws Exception;}
 void work(final Job j){
  if(busy)return; busy=true; closePlayer(); Bg.text="Working..."; startService(new Intent(this,Bg.class));
  final Context app=getApplicationContext();
  new Thread(){public void run(){
   try{j.run();}catch(Throwable e){cancellable=false;if(cancel){pics=new ArrayList<Pic>();done=false;say("Cancelled");}else{say("Failed: "+e.getMessage());toast("Failed: "+e.getMessage());}}
   cancel=false;cancellable=false;creating=false;
   busy=false; ui.post(new Runnable(){public void run(){Bg.finish(app);final Main m=current;m.busyUi();m.refresh();m.deliver();
    m.ui.postDelayed(new Runnable(){public void run(){if(!busy&&m.playerBox.getVisibility()!=0)m.hero.setVisibility(8);}},4000);}});
  }}.start();
  busyUi();
 }
 // serahkan izin URI ke service (per 200) supaya tetap bisa dibaca setelah aplikasi ditutup
 void hold(List<Uri> us,int flags){
  for(int i=0;i<us.size();i+=200){ClipData c=ClipData.newRawUri("u",us.get(i));for(int k=i+1;k<Math.min(us.size(),i+200);k++)c.addItem(new ClipData.Item(us.get(k)));
   Intent x=new Intent(this,Bg.class).addFlags(flags&3);x.setClipData(c);startService(x);}
 }
 static void copy(InputStream i,OutputStream o)throws IOException{byte[] b=new byte[1<<16];int n;while((n=i.read(b))>0)o.write(b,0,n);i.close();}
 protected void onActivityResult(int q,int r,final Intent d){
  if(r!=RESULT_OK||d==null)return;
  if(busy){toast("Another task is still running");return;}
  final List<Uri> us=new ArrayList<Uri>(); ClipData c=d.getClipData(); final Uri tree=q==5?d.getData():null;
  if(q==1&&c!=null)for(int i=0;i<c.getItemCount();i++)us.add(c.getItemAt(i).getUri()); else us.add(d.getData());
  hold(us,d.getFlags()|1);
  if(q==1||q==5){
   work(new Job(){public void run()throws Exception{
    cancel=false;cancellable=true;List<Pic> all=new ArrayList<Pic>(pics);Set<String> seen=new HashSet<String>();for(Pic p:all)seen.add(p.u.toString());say("Counting photos...");
    if(tree!=null){
     Cursor k=getContentResolver().query(DocumentsContract.buildChildDocumentsUriUsingTree(tree,DocumentsContract.getTreeDocumentId(tree)),new String[]{"document_id","_display_name","last_modified","_size"},null,null,null);
     try{while(k.moveToNext()){String n=k.getString(1);if(n==null||n.startsWith(".")||!n.toLowerCase(Locale.US).matches(".*[.](jpe?g|png|dng|heic|heif|webp|bmp|avif)"))continue;
       Pic p=new Pic();p.u=DocumentsContract.buildDocumentUriUsingTree(tree,k.getString(0));p.n=n;p.t=k.getLong(2);p.size=k.getLong(3);if(seen.add(p.u.toString()))all.add(p);
       if(all.size()%500==0)say("Counting photos... "+all.size());}}finally{k.close();}
    }else for(Uri u:us){Pic p=new Pic();p.u=u;if(seen.add(u.toString()))all.add(p);}
    pics=all;cancellable=false;say(all.size()+" photos selected");
   }});
  } else if(q==2) work(new Job(){public void run()throws Exception{
    say("Importing...");File t=new File(lib,"import_"+System.currentTimeMillis()+".lvf");
    try{copy(getContentResolver().openInputStream(d.getData()),new FileOutputStream(t));verify(t);toast("Imported and verified");}catch(Exception e){t.delete();throw e;}
   }});
  else if(q==4) work(new Job(){public void run()throws Exception{
    Uri tree=d.getData(),dir=DocumentsContract.buildDocumentUriUsingTree(tree,DocumentsContract.getTreeDocumentId(tree));
    JSONArray a=meta(outFile).getJSONArray("frames");ZipFile z=new ZipFile(outFile);
    try{for(int i=0;i<a.length();i++){JSONObject o=a.getJSONObject(i);String name=o.getString("file");
      Uri u=DocumentsContract.createDocument(getContentResolver(),dir,"application/octet-stream",name.substring(name.lastIndexOf('/')+1));
      OutputStream out=getContentResolver().openOutputStream(u);String h;try{h=hash(z.getInputStream(z.getEntry(name)),out);}finally{out.close();}
      if(o.has("sha256")&&!h.equals(o.getString("sha256")))throw new IOException("Damaged frame: "+name);
      say("Extracting "+(i+1)+"/"+a.length());}
    }finally{z.close();}
    toast("Extracted "+a.length()+" original images");
   }});
  else work(new Job(){public void run()throws Exception{
    final long total=outFile.length();OutputStream o=getContentResolver().openOutputStream(d.getData(),"w");
    String h=hash(new FilterInputStream(new FileInputStream(outFile)){long done,last;public int read(byte[] b)throws IOException{int n=super.read(b,0,b.length);if(n>0){done+=n;if(done-last>8<<20){last=done;say("Saving MB "+(done>>20)+"/"+(total>>20));}}return n;}},o);o.close();
    say("Checking the exported file...");
    if(!h.equals(hash(getContentResolver().openInputStream(d.getData()),null)))throw new IOException("Export does not match, try again");
    toast("Saved and verified");}});
 }
 void toast(final String s){ui.post(new Runnable(){public void run(){Ui.banner(current,s);}});}
 static int natural(String a,String b){
  int i=0,j=0;while(i<a.length()&&j<b.length()){char x=a.charAt(i),y=b.charAt(j);
   if(Character.isDigit(x)&&Character.isDigit(y)){int s=i,t=j;while(i<a.length()&&Character.isDigit(a.charAt(i)))i++;while(j<b.length()&&Character.isDigit(b.charAt(j)))j++;
    int c=new java.math.BigInteger(a.substring(s,i)).compareTo(new java.math.BigInteger(b.substring(t,j)));if(c!=0)return c;}
   else{int c=Character.toLowerCase(x)-Character.toLowerCase(y);if(c!=0)return c;i++;j++;}}
  return (a.length()-i)-(b.length()-j);
 }
 void create(){
  if(pics.isEmpty()){say("Choose photos first");return;}
  final double f; try{f=Double.parseDouble(fps.getText().toString());}catch(Exception e){say("Invalid FPS");return;}
  if(!(f>=1&&f<=120)){say("FPS must be 1-120");return;}
  final int m=sort.getSelectedItemPosition();
  if(busy)return;final List<Uri> keep=new ArrayList<Uri>();for(Pic p:pics)keep.add(p.u);
  work(new Job(){public void run()throws Exception{
   creating=true;cancellable=true;cancel=false;percent=0;ui.post(new Runnable(){public void run(){current.busyUi();}});
   List<Pic> l=new ArrayList<Pic>();Set<String> keys=new HashSet<String>();int seen=0,total=pics.size();
   for(Pic p:pics){say("Checking duplicates "+(++seen)+"/"+total);
    if(p.n==null)try{Cursor k=getContentResolver().query(p.u,null,null,null,null);try{if(k.moveToFirst()){p.n=k.getString(k.getColumnIndex("_display_name"));int x=k.getColumnIndex("last_modified");if(x>=0)p.t=k.getLong(x);x=k.getColumnIndex("_size");if(x>=0)p.size=k.getLong(x);}}finally{k.close();}}catch(Exception x){}
    if(p.n==null)p.n="photo_"+seen;
    if(p.key==null)p.key=keyOf(getContentResolver(),p.u);
    if(keys.add(p.key))l.add(p);}
   long need=100000000L;for(Pic p:l)need+=p.size;if(need>lib.getUsableSpace())throw new IOException("Not enough storage: need "+(need>>30)+" GB, free "+(lib.getUsableSpace()>>30)+" GB");
   if(m>=2){int done=0;for(Pic p:l){say("Reading dates "+(++done)+"/"+l.size());
     try{ParcelFileDescriptor pf=getContentResolver().openFileDescriptor(p.u,"r");String d=new ExifInterface("/proc/self/fd/"+pf.getFd()).getAttribute("DateTime");pf.close();if(d!=null)p.t=new java.text.SimpleDateFormat("yyyy:MM:dd HH:mm:ss",Locale.US).parse(d).getTime();}catch(Exception x){}}}
   Collections.sort(l,new Comparator<Pic>(){public int compare(Pic a,Pic b){int c=m<2?natural(a.n,b.n):Long.compare(a.t,b.t);if(c==0)c=natural(a.n,b.n);return m%2==0?c:-c;}});
   String name="timelapse_"+new java.text.SimpleDateFormat("yyyyMMdd_HHmmss",Locale.US).format(new Date())+".lvf";
   File tmp=new File(lib,name+".part");Set<String> used=new HashSet<String>();JSONArray arr=new JSONArray();final int[] skipped={0};
   try{
    ZipOutputStream z=new ZipOutputStream(new BufferedOutputStream(new FileOutputStream(tmp)));z.setLevel(0);
    for(int i=0;i<l.size();i++){Pic p=l.get(i);String n=p.n;InputStream src;
     try{src=getContentResolver().openInputStream(p.u);}catch(Exception x){skipped[0]++;continue;}if(!used.add(n)){n=i+"_"+n;used.add(n);}
     z.putNextEntry(new ZipEntry("Data/"+n));String h=hash(src,z);z.closeEntry();
     arr.put(new JSONObject().put("index",arr.length()).put("file","Data/"+n).put("sha256",h));say("Packing "+(i+1)+"/"+l.size());}
    if(arr.length()==0)throw new IOException("None of the photos could be opened");
    for(int i=0;i<arr.length();i++)arr.getJSONObject(i).put("next",i+1<arr.length()?arr.getJSONObject(i+1).getString("file"):JSONObject.NULL);
    z.putNextEntry(new ZipEntry("metadata.json"));z.write(new JSONObject().put("fps",f).put("frames",arr).toString(2).getBytes("UTF-8"));z.close();
    verify(tmp);
    if(!tmp.renameTo(new File(lib,name)))throw new IOException("rename");
   }finally{tmp.delete();}
   cancellable=false;pics=new ArrayList<Pic>();done=false;say("Verified ✅ "+name+(skipped[0]>0?" ("+skipped[0]+" unreadable skipped)":""));if(skipped[0]>0)toast(skipped[0]+" unreadable photos were skipped (trashed or unfinished files)");
  }});
  try{hold(keep,1);}catch(Exception e){}
 }
 static JSONObject meta(File f)throws Exception{ZipFile z=new ZipFile(f);try{ByteArrayOutputStream o=new ByteArrayOutputStream();copy(z.getInputStream(z.getEntry("metadata.json")),o);return new JSONObject(o.toString("UTF-8"));}finally{z.close();}}
 // decode satu frame; max=0 berarti resolusi penuh
 Bitmap frame(ZipFile z,String name,int max,String tag)throws Exception{
  File t=new File(getCacheDir(),tag);copy(z.getInputStream(z.getEntry(name)),new FileOutputStream(t));
  BitmapFactory.Options o=new BitmapFactory.Options();
  if(max>0){o.inJustDecodeBounds=true;BitmapFactory.decodeFile(t.getPath(),o);o.inJustDecodeBounds=false;o.inSampleSize=1;while(Math.max(o.outWidth,o.outHeight)/o.inSampleSize>max)o.inSampleSize*=2;}
  Bitmap b=BitmapFactory.decodeFile(t.getPath(),o);if(b==null)throw new IOException("Cannot decode "+name);
  int e=new ExifInterface(t.getPath()).getAttributeInt("Orientation",1),deg=name.toLowerCase(Locale.US).matches(".*[.](heic|heif|avif)")?0:e==6?90:e==3?180:e==8?270:0;t.delete();
  if(deg!=0){Matrix x=new Matrix();x.postRotate(deg);b=Bitmap.createBitmap(b,0,0,b.getWidth(),b.getHeight(),x,true);}
  return b;
 }
 Bitmap proxy(ZipFile z,String name,File p)throws Exception{
  if(p.exists()){Bitmap b=BitmapFactory.decodeFile(p.getPath());if(b!=null)return b;}
  Bitmap b=frame(z,name,1280,"play"+Thread.currentThread().getId());
  File t=new File(p.getPath()+Thread.currentThread().getId());OutputStream o=new FileOutputStream(t);b.compress(Bitmap.CompressFormat.JPEG,92,o);o.close();t.renameTo(p);return b;
 }
 // ubah FPS langsung di dalam file: metadata baru dibuat sama panjang, jadi foto tidak disalin
 static void setFps(File f,double v)throws Exception{
  JSONObject j=meta(f).put("fps",v);ZipFile z=new ZipFile(f);ZipEntry e=z.getEntry("metadata.json");int size=(int)e.getSize(),packed=(int)e.getCompressedSize(),method=e.getMethod();z.close();
  byte[] js=j.toString().getBytes("UTF-8");if(js.length>size)throw new IOException("Metadata has no room");
  byte[] data=new byte[size];Arrays.fill(data,(byte)' ');System.arraycopy(js,0,data,0,js.length);CRC32 c=new CRC32();c.update(data);int crc=(int)c.getValue();
  RandomAccessFile r=new RandomAccessFile(f,"rw");try{
   int n=(int)Math.min(r.length(),packed+(8L<<20));long base=r.length()-n;byte[] t=new byte[n];r.seek(base);r.readFully(t);byte[] old=t.clone();
   java.nio.ByteBuffer b=java.nio.ByteBuffer.wrap(t).order(java.nio.ByteOrder.LITTLE_ENDIAN);int local=-1,central=-1;
   for(int i=n-59;i>=0&&local<0;i--){int sig=b.getInt(i);if(sig==0x02014b50&&new String(t,i+46,13,"UTF-8").equals("metadata.json"))central=i;else if(sig==0x04034b50&&new String(t,i+30,13,"UTF-8").equals("metadata.json"))local=i;}
   if(local<0||central<0)throw new IOException("Metadata not found");
   int start=local+30+(b.getShort(local+26)&65535)+(b.getShort(local+28)&65535),at=start;
   if(method==0)System.arraycopy(data,0,t,at,size);
   else for(int done=0;done<size;){if((t[at]&6)!=0)throw new IOException("Unsupported metadata");int len=b.getShort(at+1)&65535;System.arraycopy(data,done,t,at+5,len);done+=len;at+=5+len;}
   b.putInt(central+16,crc);
   if((b.getShort(local+6)&8)!=0){int ds=start+packed;b.putInt(b.getInt(ds)==0x08074b50?ds+4:ds,crc);}else b.putInt(local+14,crc);
   r.seek(base);r.write(t);r.getFD().sync();
   try{if(meta(f).getDouble("fps")!=v)throw new IOException("Check failed");}catch(Exception x){r.seek(base);r.write(old);throw x;}
  }finally{r.close();}
 }
 void rename(final File f){
  if(busy)return;final EditText in=new EditText(this);in.setSingleLine();in.setText(f.getName().replace(".lvf",""));in.selectAll();
  Ui.modal(this,Ui.INFO,"Rename",null,in,"Save",new Runnable(){public void run(){
   String n=in.getText().toString().trim().replaceAll("[\\\\/:*?\"<>|]","_");if(n.toLowerCase(Locale.US).endsWith(".lvf"))n=n.substring(0,n.length()-4);
   if(n.length()==0||n.length()>100){toast("Invalid name");return;}
   File to=new File(lib,n+".lvf");if(to.equals(f))return;if(to.exists()){toast("That name is already used");return;}
   closePlayer();wipe(new File(getCacheDir(),"proxy/"+f.getName()));if(!f.renameTo(to))toast("Rename failed");refresh();}});
 }
 void delete(final File f){
  if(busy)return;Ui.modal(this,Ui.ERR,"Delete video?",f.getName(),null,"Delete",new Runnable(){public void run(){closePlayer();f.delete();wipe(new File(getCacheDir(),"proxy/"+f.getName()));refresh();}});
 }
 List<File> videos(){List<File> l=new ArrayList<File>();for(File f:lib.listFiles())if(f.getName().endsWith(".lvf"))l.add(f);Collections.sort(l);return l;}
 LinearLayout row(ViewGroup p,final File f){
  int count=0;double r=0;try{JSONObject m=meta(f);count=m.getJSONArray("frames").length();r=m.getDouble("fps");}catch(Exception e){}
  LinearLayout c=card(p);c.setOrientation(0);c.setGravity(16);LinearLayout info=col();c.addView(info,new LinearLayout.LayoutParams(0,-2,1));
  label(info,f.getName().replace(".lvf",""),15,INK);label(info,count+" frames · "+r+" fps · "+(f.length()>>20)+" MB",12,GREY);return c;
 }
 void editFps(final File f){
  final EditText in=new EditText(this);in.setInputType(2|8192);in.setHint("1-120");
  Ui.modal(this,Ui.INFO,"New FPS",null,in,"Save",new Runnable(){public void run(){
   try{final double n=Double.parseDouble(in.getText().toString());if(!(n>=1&&n<=120))throw new NumberFormatException();
    work(new Job(){public void run()throws Exception{setFps(f,n);toast("FPS updated ✅");ui.post(new Runnable(){public void run(){current.editPage();}});}});
   }catch(NumberFormatException x){toast("FPS must be 1-120");}}});
 }
 void editPage(){
  editList.removeAllViews();
  for(final File f:videos())row(editList,f).setOnClickListener(new View.OnClickListener(){public void onClick(View v){
   if(busy){toast("Another task is still running");return;}
   Ui.menu(Main.this,v,new String[]{"Extract original images","Edit FPS"},new String[]{"download","square_pen"},new Runnable[]{
    new Runnable(){public void run(){outFile=f;startActivityForResult(new Intent(Intent.ACTION_OPEN_DOCUMENT_TREE),4);}},
    new Runnable(){public void run(){editFps(f);}}});}});
 }
 void refresh(){
  list.removeAllViews();int n=0,frames=0;long size=0;
  for(final File f:videos()){n++;size+=f.length();try{frames+=meta(f).getJSONArray("frames").length();}catch(Exception e){}
   LinearLayout c=row(list,f);c.getChildAt(0).setOnClickListener(new View.OnClickListener(){public void onClick(View v){play(f,false);}});
   TextView dots=label(c,"",0,GREY);dots.setTextSize(0);dots.setContentDescription("Menu");dots.setGravity(49);dots.setPadding(0,dp(13),0,0);icon(dots,"ellipsis_vertical",GREY,22);dots.setLayoutParams(new LinearLayout.LayoutParams(dp(44),dp(48)));
   dots.setOnClickListener(new View.OnClickListener(){public void onClick(View v){
    Ui.menu(Main.this,v,new String[]{"Play original","Rename","Convert to MP4","Export","Delete"},new String[]{"play","square_pen","film","upload","trash"},new Runnable[]{
     new Runnable(){public void run(){play(f,true);}},new Runnable(){public void run(){rename(f);}},new Runnable(){public void run(){toMp4(f);}},
     new Runnable(){public void run(){if(!busy)save(f,"application/octet-stream",f.getName());}},new Runnable(){public void run(){delete(f);}}});}});
  }
  if(n==0)label(card(list),"No videos yet. Tap ＋ Create.",14,GREY);
  sVid.setText(""+n);sPic.setText(""+frames);sSize.setText(String.format(Locale.US,"%.1f",size/1073741824.0));
 }
 void toMp4(final File f){
  work(new Job(){public void run()throws Exception{
   JSONObject m=meta(f);JSONArray a=m.getJSONArray("frames");double rate=m.getDouble("fps");ZipFile z=new ZipFile(f);
   int[] big=largest(z,a);int sw=(Math.min(big[0],8192)+15)&~15,sh=(Math.min(big[1],8192)+15)&~15,w=0,h=0;String mime=null,codec=null;
   for(double s=1;codec==null&&s>0.1;s*=0.98){w=(int)(sw*s)&~15;h=(int)(sh*s)&~15;
    for(String t:new String[]{"video/hevc","video/avc"})for(MediaCodecInfo i:new MediaCodecList(MediaCodecList.REGULAR_CODECS).getCodecInfos()){
     if(codec!=null||!i.isEncoder())continue;
     try{if(i.getCapabilitiesForType(t).getVideoCapabilities().isSizeSupported(w,h)){codec=i.getName();mime=t;}}catch(IllegalArgumentException e){}}}
   if(codec==null)throw new IOException("No suitable encoder");
   MediaFormat fm=MediaFormat.createVideoFormat(mime,w,h);
   fm.setInteger(MediaFormat.KEY_COLOR_FORMAT,MediaCodecInfo.CodecCapabilities.COLOR_FormatYUV420Flexible);
   int max=120000000;for(MediaCodecInfo ci:new MediaCodecList(MediaCodecList.REGULAR_CODECS).getCodecInfos())if(ci.getName().equals(codec))max=Math.min(ci.getCapabilitiesForType(mime).getVideoCapabilities().getBitrateRange().getUpper(),(int)Math.min(120000000L,(long)(w*(long)h*rate*0.3)));
   fm.setInteger(MediaFormat.KEY_BIT_RATE,max);fm.setFloat(MediaFormat.KEY_FRAME_RATE,(float)rate);fm.setInteger(MediaFormat.KEY_I_FRAME_INTERVAL,1);
   File out=new File(getCacheDir(),"out.mp4");MediaCodec c=MediaCodec.createByCodecName(codec);c.configure(fm,null,null,1);c.start();
   MediaMuxer mx=new MediaMuxer(out.getPath(),0);MediaCodec.BufferInfo info=new MediaCodec.BufferInfo();int track=-1,n=a.length(),i=0,next=0;boolean sent=false;
   ActivityManager.MemoryInfo mi=new ActivityManager.MemoryInfo();((ActivityManager)getSystemService(ACTIVITY_SERVICE)).getMemoryInfo(mi);
   // semua core dipakai, kecuali RAM tidak cukup (sekitar 250 MB per worker)
   int workers=(int)Math.max(1,Math.min(Runtime.getRuntime().availableProcessors(),(mi.availMem-mi.threshold)*8/10/250000000L));
   final ZipFile zf=z;final int fw=w,fh=h;
   // satu antrean bersama: core yang selesai langsung mengambil frame berikutnya
   ExecutorService pool=Executors.newFixedThreadPool(workers);ArrayDeque<Future<byte[]>> jobs=new ArrayDeque<Future<byte[]>>();
   byte[] last=null;int bad=0,segment=0,written=0,retries=0,stuckAt=-1;Set<Integer> skip=new HashSet<Integer>();long moved=SystemClock.uptimeMillis();
   try{while(true){
    if(SystemClock.uptimeMillis()-moved>20000){
     // encoder macet: buat baru, ulangi dari frame terakhir yang tersimpan, lewati pelakunya
     String bn=a.getJSONObject(Math.min(written,n-1)).getString("file");bn=bn.substring(bn.lastIndexOf('/')+1);
     retries=written>stuckAt+40?1:retries+1;if(written>stuckAt+40)stuckAt=written;
     if(retries>4)throw new IOException("Encoder stuck near frame "+(written+1)+" of "+n+" ("+bn+")");
     if(retries>1)for(int k=written;k<Math.min(n,stuckAt+(8<<(retries-2)));k++)skip.add(k);
     try{c.release();}catch(Exception x){}
     c=MediaCodec.createByCodecName(codec);c.configure(fm,null,null,1);c.start();
     for(Future<byte[]> f2:jobs)f2.cancel(true);jobs.clear();i=next=segment=written;sent=false;moved=SystemClock.uptimeMillis();
     toast("Encoder stalled at "+bn+", still continuing");}
    while(next<n&&jobs.size()<workers*2){final String name=a.getJSONObject(next++).getString("file");
     jobs.add(pool.submit(new Callable<byte[]>(){public byte[] call()throws Exception{
      for(int tries=0;;tries++)try{
       Bitmap b=frame(zf,name,0,"conv"+Thread.currentThread().getId());
       if(b.getWidth()!=fw||b.getHeight()!=fh){Bitmap r=Bitmap.createBitmap(fw,fh,Bitmap.Config.ARGB_8888);float k=Math.min(fw/(float)b.getWidth(),fh/(float)b.getHeight()),ow=b.getWidth()*k,oh=b.getHeight()*k;new Canvas(r).drawBitmap(b,null,new RectF((fw-ow)/2,(fh-oh)/2,(fw+ow)/2,(fh+oh)/2),new Paint(2));b.recycle();b=r;}
       byte[] d=yuv(b,fw,fh);b.recycle();return d;
      }catch(OutOfMemoryError e){if(tries>=5)throw e;Thread.sleep(400*(tries+1));}}}));}
    if(!sent){int ix=c.dequeueInputBuffer(10000);if(ix>=0){
     if(i<n&&i-segment<500){byte[] d;try{d=jobs.poll().get(90,TimeUnit.SECONDS);}catch(TimeoutException x){throw new IOException("Stuck reading "+a.getJSONObject(i).getString("file"));}catch(ExecutionException x){bad++;d=last;}
      if(skip.contains(i))d=last;if(d==null){d=new byte[w*h*3/2];Arrays.fill(d,w*h,d.length,(byte)128);}last=d;
      int cap=c.getInputBuffer(ix).capacity();fill(c.getInputImage(ix),d,w,h);
      c.queueInputBuffer(ix,0,Math.min(cap,d.length),(long)(i*1000000/rate),0);i++;moved=SystemClock.uptimeMillis();say("Convert "+i+"/"+n+" ("+w+"x"+h+", "+workers+" workers)");}
     else{c.queueInputBuffer(ix,0,0,(long)(i*1000000/rate),MediaCodec.BUFFER_FLAG_END_OF_STREAM);sent=true;}}}
    boolean end=false;int o=c.dequeueOutputBuffer(info,10000);
    while(o!=MediaCodec.INFO_TRY_AGAIN_LATER&&!end){
     if(o==MediaCodec.INFO_OUTPUT_FORMAT_CHANGED){if(track<0){track=mx.addTrack(c.getOutputFormat());mx.start();}}
     else if(o>=0){if(info.size>0&&(info.flags&MediaCodec.BUFFER_FLAG_CODEC_CONFIG)==0){mx.writeSampleData(track,c.getOutputBuffer(o),info);written++;moved=SystemClock.uptimeMillis();}
      c.releaseOutputBuffer(o,false);end=(info.flags&MediaCodec.BUFFER_FLAG_END_OF_STREAM)!=0;}
     if(!end)o=c.dequeueOutputBuffer(info,0);}
    if(end){
     if(i<n){c.stop();c.release();c=MediaCodec.createByCodecName(codec);c.configure(fm,null,null,1);c.start();segment=i;sent=false;moved=SystemClock.uptimeMillis();}
     else{if(bad+skip.size()>0)toast((bad+skip.size())+" problem frames were skipped");break;}}
   }}catch(Exception e){c.release();throw e;}finally{pool.shutdownNow();pool.awaitTermination(1,TimeUnit.MINUTES);}
   c.stop();c.release();mx.stop();mx.release();z.close();
   say("MP4 ready "+w+"x"+h+(w!=sw||h!=sh?" (scaled down: encoder limit)":""));
   pending=out;pendingName=f.getName().replace(".lvf",".mp4");say("MP4 ready, open StarPack to save it");
  }});
 }
 static byte[] yuv(Bitmap b,int w,int h){
  byte[] d=new byte[w*h*3/2];int[] a=new int[w];int u=w*h,v=u+u/4;
  for(int r=0;r<h;r++){b.getPixels(a,0,w,0,r,w,1);
   for(int x=0;x<w;x++){int p=a[x],R=p>>16&255,G=p>>8&255,B=p&255;d[r*w+x]=(byte)(((47*R+157*G+16*B+128)>>8)+16);
    if((r&1)==0&&(x&1)==0){d[u++]=(byte)(((-26*R-87*G+112*B+128)>>8)+128);d[v++]=(byte)(((112*R-102*G-10*B+128)>>8)+128);}}}
  return d;
 }
 // rotasi EXIF dibaca dari awal file (JPEG atau TIFF/DNG), tanpa mengekstrak seluruh foto
 static int orientation(byte[] d,int n){
  try{int t=-1;if(d[0]=='I'||d[0]=='M')t=0;else for(int i=0;i<n-10;i++)if(d[i]=='E'&&d[i+1]=='x'&&d[i+2]=='i'&&d[i+3]=='f'&&d[i+4]==0){t=i+6;break;}
   if(t<0)return 1;java.nio.ByteBuffer b=java.nio.ByteBuffer.wrap(d,t,n-t).slice().order(d[t]=='I'?java.nio.ByteOrder.LITTLE_ENDIAN:java.nio.ByteOrder.BIG_ENDIAN);
   int at=b.getInt(4),c=b.getShort(at)&65535;for(int i=0;i<c;i++)if((b.getShort(at+2+i*12)&65535)==274)return b.getShort(at+10+i*12);
  }catch(RuntimeException e){}
  return 1;
 }
 // lebar terbesar dan tinggi terbesar dari semua frame
 int[] largest(ZipFile z,JSONArray a)throws Exception{
  int mw=0,mh=0;byte[] head=new byte[131072];Map<Long,int[]> dng=new HashMap<Long,int[]>();
  for(int i=0;i<a.length();i++){if(i%50==0||i==a.length()-1)say("Measuring "+(i+1)+"/"+a.length());
   String name=a.getJSONObject(i).getString("file"),low=name.toLowerCase(Locale.US);ZipEntry e=z.getEntry(name);int[] size=low.endsWith(".dng")?dng.get(e.getSize()):null;
   if(size==null){BitmapFactory.Options o=new BitmapFactory.Options();o.inJustDecodeBounds=true;
    if(low.endsWith(".dng")){File t=new File(getCacheDir(),"measure");copy(z.getInputStream(e),new FileOutputStream(t));BitmapFactory.decodeFile(t.getPath(),o);t.delete();}
    else{InputStream in=z.getInputStream(e);BitmapFactory.decodeStream(in,null,o);in.close();}
    if(o.outWidth<=0)continue;
    InputStream in=z.getInputStream(e);int n=0,r;while(n<head.length&&(r=in.read(head,n,head.length-n))>0)n+=r;in.close();
    int or=low.matches(".*[.](heic|heif|avif)")?1:orientation(head,n);
    size=or==6||or==8?new int[]{o.outHeight,o.outWidth}:new int[]{o.outWidth,o.outHeight};if(low.endsWith(".dng"))dng.put(e.getSize(),size);}
   mw=Math.max(mw,size[0]);mh=Math.max(mh,size[1]);}
  if(mw==0)throw new IOException("No readable photos");
  return new int[]{mw,mh};
 }
 static void fill(Image im,byte[] d,int w,int h){
  Image.Plane[] p=im.getPlanes();int at=0;
  for(int k=0;k<3;k++){int pw=k==0?w:w/2,ph=k==0?h:h/2,row=p[k].getRowStride(),step=p[k].getPixelStride();java.nio.ByteBuffer out=p[k].getBuffer();
   for(int r=0;r<ph;r++,at+=pw){if(step==1){out.position(r*row);out.put(d,at,pw);}else for(int x=0;x<pw;x++)out.put(r*row+x*step,d[at+x]);}}
 }
 public void onBackPressed(){if(player.isFull)fullscreen(false);else if(playerBox.getVisibility()==0)closePlayer();else if(tab!=0)page(0);else super.onBackPressed();}
}
