package s;
import android.app.*; import android.widget.VideoView; import android.content.*; import android.database.Cursor; import android.graphics.*; import android.media.*;
import android.net.Uri; import android.os.*; import android.provider.DocumentsContract; import android.view.*; import android.widget.*;
import java.io.*; import java.util.*; import java.util.concurrent.*; import java.util.zip.*; import org.json.*;
public class Main extends Activity {
 static class Pic { Uri u; String n; long t,size; String key; }
 static volatile boolean creating,cancel,cancellable;static boolean done;static volatile int percent;static List<Pic> pics=new ArrayList<Pic>();
 LinearLayout chooseBox,options;Button doneBtn,createBtn,navCreate;TextView picked;Spin spin;EditText fileName;TextView bin;
 static volatile boolean busy,visible;static Main current;static File pending;static String pendingName;
 LinearLayout root,list; TextView status; EditText fps; Spinner sort; ImageView view;
 File lib;static File outFile;static volatile int jobTab; volatile boolean playing; Thread producer; Handler ui=new Handler(Looper.getMainLooper());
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
 void page(int t){closePlayer();tab=t;LinearLayout[] a={home,make,edit,set};for(int i=0;i<4;i++)a[i].setVisibility(i==t?0:8);fab.setVisibility(t==0?0:8);sv.scrollTo(0,0);if(t==2)editPage();busyUi();}
 protected void onCreate(Bundle b){
  super.onCreate(b); lib=new File(getFilesDir(),"lvf"); lib.mkdirs(); current=this; if(!busy&&pending==null){wipe(getCacheDir()); for(File x:lib.listFiles())if(x.getName().endsWith(".part"))x.delete();}
  if(Build.VERSION.SDK_INT>=33)requestPermissions(new String[]{"android.permission.POST_NOTIFICATIONS","android.permission.READ_MEDIA_IMAGES","android.permission.ACCESS_MEDIA_LOCATION"},9);
  else requestPermissions(new String[]{"android.permission.READ_EXTERNAL_STORAGE","android.permission.ACCESS_MEDIA_LOCATION"},9);
  getWindow().setStatusBarColor(0xffeef0ff);getWindow().getDecorView().setSystemUiVisibility(8192);orient();
  screen=new FrameLayout(this);setContentView(screen);
  LinearLayout all=col();all.setBackground(bg(0,0xffeef0ff,0xfff8f8fc,0xffe6e0ff));screen.addView(all);
  sv=new ScrollView(this);sv.setFillViewport(true);all.addView(sv,new LinearLayout.LayoutParams(-1,0,1));
  root=col();root.setPadding(dp(18),dp(16),dp(18),dp(90));sv.addView(root);
  header=new LinearLayout(this);header.setGravity(80);root.addView(header);label(header,"StarPack",30,INK);
  TextView sub=label(header,"  Timelapse Studio",12,GREY);sub.setPadding(0,0,0,dp(5));sub.setLayoutParams(new LinearLayout.LayoutParams(0,-2,1));
  bin=label(header,"",0,INK);bin.setTextSize(0);bin.setContentDescription("Clear or cancel");bin.setPadding(dp(10),dp(6),dp(6),dp(6));icon(bin,"trash",0xffe5484d,26);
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
  options=col();c.addView(options);label(options,"File name (optional)",14,GREY);fileName=new EditText(this);fileName.setSingleLine();options.addView(fileName);
  label(options,"FPS",14,GREY);fps=new EditText(this);fps.setInputType(2|8192);fps.setText("30");options.addView(fps);
  label(options,"Sort by",14,GREY);sort=new Spinner(this);sort.setAdapter(new ArrayAdapter<String>(this,android.R.layout.simple_spinner_dropdown_item,new String[]{"Name A-Z","Name Z-A","Date: oldest first","Date: newest first"}));options.addView(sort);
  btn(options,"Create video",new Runnable(){public void run(){create();}});createBtn=(Button)options.getChildAt(options.getChildCount()-1);
  label(edit,"Edit video",20,INK);editList=col();edit.addView(editList);
  LinearLayout sc=card(set);label(sc,"Settings",20,INK);CheckBox cb=new CheckBox(this);cb.setText("Allow rotation on home screen");cb.setChecked(prefs().getBoolean("rotate",false));sc.addView(cb);
  cb.setOnCheckedChangeListener(new CompoundButton.OnCheckedChangeListener(){public void onCheckedChanged(CompoundButton x,boolean on){prefs().edit().putBoolean("rotate",on).commit();orient();}});
  nav=new LinearLayout(this);nav.setPadding(dp(12),dp(6),dp(12),dp(8));nav.setBackgroundColor(0xeeffffff);all.addView(nav);
  navItem("Home","house",0);navItem("Create","plus",1);navCreate=(Button)nav.getChildAt(nav.getChildCount()-1);navItem("Edit video","square_pen",2);
  fab=new TextView(this);fab.setTextSize(0);fab.setGravity(49);fab.setPadding(0,dp(16),0,0);icon(fab,"download",-1,24);fab.setContentDescription("Import");fab.setBackground(bg(28,BLUE));fab.setElevation(dp(6));
  FrameLayout.LayoutParams fp=new FrameLayout.LayoutParams(dp(56),dp(56),85);fp.setMargins(0,0,dp(20),dp(84));screen.addView(fab,fp);
  fab.setOnClickListener(new View.OnClickListener(){public void onClick(View v){if(busy)return;
   if(folder==1||folder==2)startActivityForResult(new Intent(Intent.ACTION_OPEN_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE).setType(folder==1?"video/*":"audio/*"),folder==1?7:8);else pick(2,false);}});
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
  // tong sampah hanya muncul kalau ada yang bisa dibuang atau dibatalkan (jobTab 3 = impor)
  boolean show=busy?cancellable&&(jobTab==3?tab==0||tab==2:tab==jobTab):tab==1&&!pics.isEmpty();bin.setVisibility(show?0:8);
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
  Ui.modal(this,Ui.WARN,"Cancel task?","The unfinished output is removed. Your original files are not deleted.",null,"Cancel task",new Runnable(){public void run(){if(busy&&cancellable)cancel=true;}});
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
 void pick(int code,boolean many){Intent i=new Intent(Intent.ACTION_OPEN_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE).setType("*/*").putExtra(Intent.EXTRA_ALLOW_MULTIPLE,many);
  if(many)i.putExtra(Intent.EXTRA_MIME_TYPES,new String[]{"image/*"});startActivityForResult(i,code);}
 void save(File f,String type,String name){outFile=f;startActivityForResult(new Intent(Intent.ACTION_CREATE_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE).setType(type).putExtra(Intent.EXTRA_TITLE,name),3);}
 interface Job{void run()throws Exception;}
 void work(final Job j){
  if(busy)return; busy=true; closePlayer(); Bg.text="Working..."; startService(new Intent(this,Bg.class));
  final Context app=getApplicationContext();
  new Thread(){public void run(){
   try{j.run();}catch(Throwable e){cancellable=false;if(cancel){if(jobTab==1){pics=new ArrayList<Pic>();done=false;}say("Cancelled");}else{say("Failed: "+e.getMessage());toast("Failed: "+e.getMessage());}}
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
  final int q_=q;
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
    cancellable(3);say("Importing...");File t=new File(lib,"import_"+System.currentTimeMillis()+".lvf.part");boolean ok=false;
    try{OutputStream o=new FileOutputStream(t);try{copy(counted(getContentResolver().openInputStream(d.getData()),"Importing",0),o);}finally{o.close();}
     verify(t);cancellable=false;if(!t.renameTo(new File(lib,t.getName().replace(".part",""))))throw new IOException("Import failed");ok=true;toast("Imported and verified ✅");
    }finally{if(!ok)t.delete();}
   }});
  else if(q==7||q==8) work(new Job(){public void run()throws Exception{
    cancellable(3);say("Importing...");String name=q_==7?"video.mp4":"audio";
    Cursor k=getContentResolver().query(d.getData(),null,null,null,null);if(k!=null){if(k.moveToFirst())name=k.getString(k.getColumnIndex("_display_name"));k.close();}
    File to=unique(media(q_==7?"mp4":"audio"),name),t=new File(to.getPath()+".part");boolean ok=false;
    try{OutputStream o=new FileOutputStream(t);try{copy(counted(getContentResolver().openInputStream(d.getData()),"Importing",0),o);}finally{o.close();}
     cancellable=false;ok=t.renameTo(to);toast(ok?"Saved "+to.getName()+" ✅":"Import failed");}finally{if(!ok)t.delete();}
   }});
  else if(q==4) work(new Job(){public void run()throws Exception{
    cancellable(0);Uri tree=d.getData(),dir=DocumentsContract.buildDocumentUriUsingTree(tree,DocumentsContract.getTreeDocumentId(tree));
    JSONArray a=meta(outFile).getJSONArray("frames");ZipFile z=new ZipFile(outFile);List<Uri> made=new ArrayList<Uri>();boolean ok=false;
    try{for(int i=0;i<a.length();i++){JSONObject o=a.getJSONObject(i);String name=o.getString("file");
      say("Extracting "+(i+1)+"/"+a.length());
      Uri u=DocumentsContract.createDocument(getContentResolver(),dir,"application/octet-stream",name.substring(name.lastIndexOf('/')+1));made.add(u);
      OutputStream out=getContentResolver().openOutputStream(u);String h;try{h=hash(z.getInputStream(z.getEntry(name)),out);}finally{out.close();}
      if(o.has("sha256")&&!h.equals(o.getString("sha256")))throw new IOException("Damaged frame: "+name);}
     cancellable=false;ok=true;
    }finally{z.close();if(!ok){cancellable=false;say("Removing unfinished files...");for(Uri u:made)remove(u);}}
    toast("Extracted "+a.length()+" original images ✅");
   }});
  else work(new Job(){public void run()throws Exception{
    cancellable(0);boolean ok=false;try{deliverTo(outFile,d.getData());ok=true;}finally{if(!ok)remove(d.getData());}
    cancellable=false;toast("Saved and verified ✅");}});
 }
 void cancellable(int where){cancel=false;jobTab=where;cancellable=true;ui.post(new Runnable(){public void run(){current.busyUi();}});}
 void remove(Uri u){try{DocumentsContract.deleteDocument(getContentResolver(),u);}catch(Exception e){}}
 InputStream counted(InputStream in,final String what,final long total){return new FilterInputStream(in){long done,last;public int read(byte[] b)throws IOException{int n=in.read(b,0,b.length);if(n>0){done+=n;if(done-last>4<<20){last=done;say(what+" MB "+(done>>20)+(total>0?"/"+(total>>20):""));}}return n;}};}
 // salin ke tujuan lalu baca ulang untuk memastikan isinya sama
 void deliverTo(File src,Uri target)throws Exception{
  OutputStream o=getContentResolver().openOutputStream(target,"w");String h;try{h=hash(counted(new FileInputStream(src),"Saving",src.length()),o);}finally{o.close();}
  if(!h.equals(hash(counted(getContentResolver().openInputStream(target),"Checking",src.length()),null)))throw new IOException("The saved file does not match, try again");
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
  final int m=sort.getSelectedItemPosition();final String typed=fileName.getText().toString().trim();
  if(busy)return;final List<Uri> keep=new ArrayList<Uri>();for(Pic p:pics)keep.add(p.u);
  work(new Job(){public void run()throws Exception{
   creating=true;cancellable(1);percent=0;ui.post(new Runnable(){public void run(){current.busyUi();}});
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
   String name="timelapse_"+new java.text.SimpleDateFormat("yyyyMMdd_HHmmss",Locale.US).format(new Date())+".lvf";if(typed.length()>0)name=unique(lib,(typed.length()>100?typed.substring(0,100):typed)+".lvf").getName();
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
  if(busy)return;String old=f.getName();int dot=old.lastIndexOf('.');final String ext=dot<0?"":old.substring(dot);
  final EditText in=new EditText(this);in.setSingleLine();in.setText(dot<0?old:old.substring(0,dot));in.selectAll();
  Ui.modal(this,Ui.INFO,"Rename",null,in,"Save",new Runnable(){public void run(){
   String n=in.getText().toString().trim().replaceAll("[\\\\/:*?\"<>|]","_");
   if(n.length()==0||n.length()>100){toast("Invalid name");return;}
   File to=new File(f.getParentFile(),n+ext);if(to.equals(f))return;if(to.exists()){toast("That name is already used");return;}
   closePlayer();wipe(new File(getCacheDir(),"proxy/"+f.getName()));if(!f.renameTo(to))toast("Rename failed");refresh();}});
 }
 void delete(final File f){
  if(busy)return;Ui.modal(this,Ui.ERR,"Delete file?",f.getName(),null,"Delete",new Runnable(){public void run(){closePlayer();f.delete();wipe(new File(getCacheDir(),"proxy/"+f.getName()));refresh();}});
 }
 static int folder=-1;static final String[] FOLDERS={"My LVF","My MP4","My Audios","My Projects"};
 File media(String n){File d=new File(getFilesDir(),n);d.mkdirs();return d;}
 static File unique(File dir,String name){name=name.replaceAll("[\\\\/:*?\"<>|]","_");int dot=name.lastIndexOf('.');String a=dot<0?name:name.substring(0,dot),b=dot<0?"":name.substring(dot);File f=new File(dir,name);for(int i=2;f.exists();i++)f=new File(dir,a+" ("+i+")"+b);return f;}
 List<File> files(int k){if(k==0)return videos();List<File> l=new ArrayList<File>();for(File f:media(k==1?"mp4":k==2?"audio":"projects").listFiles())if(!f.getName().endsWith(".part"))l.add(f);Collections.sort(l);return l;}
 // pemutar sederhana untuk MP4 dan audio
 void watch(File f){
  Dialog d=new Dialog(this,android.R.style.Theme_Black_NoTitleBar_Fullscreen);FrameLayout box=new FrameLayout(this);final VideoView v=new VideoView(this);box.addView(v,new FrameLayout.LayoutParams(-1,-1,17));d.setContentView(box);
  final MediaController mc=new MediaController(d.getContext());mc.setAnchorView(box);v.setMediaController(mc);v.setVideoPath(f.getPath());
  v.setOnPreparedListener(new MediaPlayer.OnPreparedListener(){public void onPrepared(MediaPlayer p){v.start();mc.show(0);}});d.show();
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
    work(new Job(){public void run()throws Exception{setFps(f,n);toast("FPS updated ✅");}});
   }catch(NumberFormatException x){toast("FPS must be 1-120");}}});
 }
 Editor editor;
 void editPage(){if(editor==null)editor=new Editor(this);editor.show();}
 void refresh(){
  list.removeAllViews();int n=0,frames=0;long size=0;
  for(File f:videos()){n++;size+=f.length();try{frames+=meta(f).getJSONArray("frames").length();}catch(Exception e){}}
  sVid.setText(""+n);sPic.setText(""+frames);sSize.setText(String.format(Locale.US,"%.1f",size/1073741824.0));
  fab.setVisibility(tab==0&&folder!=3?0:8);
  if(folder<0){myTitle.setText("Library");String[] icons={"folder","film","music","square_pen"};LinearLayout r=null;
   for(int i=0;i<4;i++){final int k=i;if(i%2==0){r=new LinearLayout(this);list.addView(r);}
    LinearLayout c=col();c.setPadding(dp(16),dp(18),dp(16),dp(18));c.setBackground(bg(22,GLASS));LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(0,-2,1);lp.setMargins(dp(4),dp(4),dp(4),dp(4));r.addView(c,lp);
    ImageView im=new ImageView(this);im.setImageDrawable(Ui.icon(this,icons[i],BLUE,28));c.addView(im,new LinearLayout.LayoutParams(dp(30),dp(30)));
    label(c,FOLDERS[i],16,INK).setTypeface(null,1);label(c,files(i).size()+(i==3?" projects":" files"),12,GREY);
    c.setOnClickListener(new View.OnClickListener(){public void onClick(View v){folder=k;refresh();}});}
   return;}
  myTitle.setText("‹ "+FOLDERS[folder]);myTitle.setOnClickListener(new View.OnClickListener(){public void onClick(View v){if(folder>=0){closePlayer();folder=-1;refresh();}}});
  for(final File f:files(folder)){
   LinearLayout c;if(folder==0)c=row(list,f);else{c=card(list);c.setOrientation(0);c.setGravity(16);LinearLayout info=col();c.addView(info,new LinearLayout.LayoutParams(0,-2,1));label(info,f.getName(),15,INK);label(info,String.format(Locale.US,"%.1f MB",f.length()/1048576.0),12,GREY);}
   c.getChildAt(0).setOnClickListener(new View.OnClickListener(){public void onClick(View v){if(folder==0)play(f,false);else if(folder==3){editPage();editor.open(f);}else watch(f);}});
   TextView dots=label(c,"",0,GREY);dots.setTextSize(0);dots.setContentDescription("Menu");dots.setGravity(49);dots.setPadding(0,dp(13),0,0);icon(dots,"ellipsis_vertical",GREY,22);dots.setLayoutParams(new LinearLayout.LayoutParams(dp(44),dp(48)));
   final Runnable ren=new Runnable(){public void run(){rename(f);}},del=new Runnable(){public void run(){delete(f);}},
    exp=new Runnable(){public void run(){if(!busy)save(f,folder==1?"video/mp4":"application/octet-stream",f.getName());}};
   dots.setOnClickListener(new View.OnClickListener(){public void onClick(View v){
    if(folder!=0){Ui.menu(Main.this,v,new String[]{folder==3?"Open":"Play","Rename","Export","Delete"},new String[]{"play","square_pen","upload","trash"},new Runnable[]{new Runnable(){public void run(){if(folder==3){editPage();editor.open(f);}else watch(f);}},ren,exp,del});return;}
    Ui.menu(Main.this,v,new String[]{"Play original","Rename","Convert to MP4","Extract original images","Edit FPS","Export","Delete"},new String[]{"play","square_pen","film","download","settings","upload","trash"},new Runnable[]{
     new Runnable(){public void run(){play(f,true);}},ren,new Runnable(){public void run(){toMp4(f);}},
     new Runnable(){public void run(){if(!busy){outFile=f;startActivityForResult(new Intent(Intent.ACTION_OPEN_DOCUMENT_TREE),4);}}},
     new Runnable(){public void run(){if(!busy)editFps(f);}},exp,del});}});
  }
  if(files(folder).isEmpty())label(card(list),folder==3?"No projects yet. Open Edit video to create one.":folder==0?"No videos yet. Tap ＋ Create.":"Nothing here yet. Tap the import button.",14,GREY);
 }
 void toMp4(final File f){
  work(new Job(){public void run()throws Exception{
   cancellable(0);boolean ok=false;try{
   JSONObject m=meta(f);JSONArray a=m.getJSONArray("frames");double rate=m.getDouble("fps");ZipFile z=new ZipFile(f);
   int[] big=largest(z,a);int sw=(Math.min(big[0],8192)+15)&~15,sh=(Math.min(big[1],8192)+15)&~15,w=0,h=0;String mime=null,codec=null;
   for(double s=1;codec==null&&s>0.1;s*=0.98){w=(int)(sw*s)&~15;h=(int)(sh*s)&~15;
    for(String t:new String[]{"video/hevc","video/avc"})for(MediaCodecInfo i:new MediaCodecList(MediaCodecList.REGULAR_CODECS).getCodecInfos()){
     if(codec!=null||!i.isEncoder()||(s>0.35&&!playable(t,w,h,rate)))continue;
     try{if(i.getCapabilitiesForType(t).getVideoCapabilities().isSizeSupported(w,h)){codec=i.getName();mime=t;}}catch(IllegalArgumentException e){}}}
   if(codec==null)throw new IOException("No suitable encoder");
   MediaFormat fm=MediaFormat.createVideoFormat(mime,w,h);
   fm.setInteger(MediaFormat.KEY_COLOR_FORMAT,MediaCodecInfo.CodecCapabilities.COLOR_FormatSurface);
   int max=120000000;for(MediaCodecInfo ci:new MediaCodecList(MediaCodecList.REGULAR_CODECS).getCodecInfos())if(ci.getName().equals(codec))max=Math.min(ci.getCapabilitiesForType(mime).getVideoCapabilities().getBitrateRange().getUpper(),(int)Math.min(120000000L,(long)(w*(long)h*rate*0.3)));
   fm.setInteger(MediaFormat.KEY_BIT_RATE,max);fm.setFloat(MediaFormat.KEY_FRAME_RATE,(float)rate);fm.setInteger(MediaFormat.KEY_I_FRAME_INTERVAL,1);
   File out=new File(getCacheDir(),"out.mp4");MediaCodec c=MediaCodec.createByCodecName(codec);c.configure(fm,null,null,1);
   android.view.Surface surface=c.createInputSurface();c.start();Gpu gpu=new Gpu(surface,w,h);
   MediaMuxer mx=new MediaMuxer(out.getPath(),0);final MediaCodec.BufferInfo info=new MediaCodec.BufferInfo();int[] track={-1};int n=a.length();
   ActivityManager.MemoryInfo mi=new ActivityManager.MemoryInfo();((ActivityManager)getSystemService(ACTIVITY_SERVICE)).getMemoryInfo(mi);
   final int workers=(int)Math.max(1,Math.min(Runtime.getRuntime().availableProcessors(),(mi.availMem-mi.threshold)*6/10/200000000L));
   final ZipFile zf=z;
   ExecutorService pool=Executors.newFixedThreadPool(workers);ArrayDeque<Future<Bitmap>> jobs=new ArrayDeque<Future<Bitmap>>();
   // pengawas: kalau 30 detik tidak ada kemajuan, tampilkan di tahap mana macetnya
   final String[] stage={"starting",""};final long[] moved={SystemClock.uptimeMillis()};final boolean[] over={false};
   Thread watch=new Thread(){public void run(){while(!over[0]){SystemClock.sleep(5000);if(!over[0]&&SystemClock.uptimeMillis()-moved[0]>30000)try{say("Stuck while "+stage[0]+" "+stage[1]);}catch(RuntimeException x){}}}};watch.start();
   int next=0,bad=0;
   try{
    for(int i=0;i<n;i++){
     while(next<n&&jobs.size()<workers+1){final String name=a.getJSONObject(next++).getString("file");
      jobs.add(pool.submit(new Callable<Bitmap>(){public Bitmap call()throws Exception{
       for(int tries=0;;tries++)try{return frame(zf,name,8192,"conv"+Thread.currentThread().getId());}
       catch(OutOfMemoryError e){if(tries>=5)throw e;Thread.sleep(400*(tries+1));}}}));}
     String nm=a.getJSONObject(i).getString("file");stage[1]="(frame "+(i+1)+", "+nm.substring(nm.lastIndexOf('/')+1)+")";
     stage[0]="reading the photo";Bitmap bm=null;try{bm=jobs.poll().get(90,TimeUnit.SECONDS);}catch(ExecutionException x){bad++;}
     stage[0]="drawing on the GPU";if(bm!=null){gpu.upload(bm);bm.recycle();}
     stage[0]="saving encoder output";drain(c,mx,info,track,0);
     stage[0]="waiting for the encoder";gpu.draw();gpu.submit((long)(i*1000000000.0/rate));
     moved[0]=SystemClock.uptimeMillis();say("Convert "+(i+1)+"/"+n+" ("+w+"x"+h+", "+workers+" workers, GPU)");
    }
    stage[0]="finishing the video";c.signalEndOfInputStream();
    long limit=SystemClock.uptimeMillis()+60000;
    while(!drain(c,mx,info,track,10000))if(SystemClock.uptimeMillis()>limit)throw new IOException("The encoder did not finish");
    mx.stop();
   }finally{over[0]=true;pool.shutdownNow();gpu.release();c.release();surface.release();mx.release();z.close();}
   if(bad>0)toast(bad+" unreadable frames were skipped");
   say("MP4 ready "+w+"x"+h+(w!=sw||h!=sh?" (scaled down: encoder limit)":""));
   File to=unique(media("mp4"),f.getName().replace(".lvf",".mp4"));if(!out.renameTo(to))throw new IOException("Could not save the video");ok=true;cancellable=false;toast("MP4 saved to My MP4 ✅");
   }finally{if(!ok){new File(getCacheDir(),"out.mp4").delete();}}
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
 // kosongkan semua output encoder yang sudah siap; true kalau video sudah selesai
 static boolean drain(MediaCodec c,MediaMuxer mx,MediaCodec.BufferInfo info,int[] track,long wait){
  while(true){int o=c.dequeueOutputBuffer(info,wait);
   if(o==MediaCodec.INFO_TRY_AGAIN_LATER)return false;
   if(o==MediaCodec.INFO_OUTPUT_FORMAT_CHANGED){track[0]=mx.addTrack(c.getOutputFormat());mx.start();}
   else if(o>=0){if(info.size>0&&(info.flags&MediaCodec.BUFFER_FLAG_CODEC_CONFIG)==0)mx.writeSampleData(track[0],c.getOutputBuffer(o),info);
    c.releaseOutputBuffer(o,false);if((info.flags&MediaCodec.BUFFER_FLAG_END_OF_STREAM)!=0)return true;}
  }
 }
 static boolean playable(String type,int w,int h,double rate){
  for(MediaCodecInfo i:new MediaCodecList(MediaCodecList.REGULAR_CODECS).getCodecInfos())if(!i.isEncoder())try{if(i.getCapabilitiesForType(type).getVideoCapabilities().areSizeAndRateSupported(w,h,rate))return true;}catch(IllegalArgumentException e){}
  return false;
 }
 static void fill(Image im,byte[] d,int w,int h){
  Image.Plane[] p=im.getPlanes();int at=0;
  for(int k=0;k<3;k++){int pw=k==0?w:w/2,ph=k==0?h:h/2,row=p[k].getRowStride(),step=p[k].getPixelStride();java.nio.ByteBuffer out=p[k].getBuffer();
   for(int r=0;r<ph;r++,at+=pw){if(step==1){out.position(r*row);out.put(d,at,pw);}else for(int x=0;x<pw;x++)out.put(r*row+x*step,d[at+x]);}}
 }
 public void onBackPressed(){if(player.isFull)fullscreen(false);else if(playerBox.getVisibility()==0)closePlayer();else if(tab!=0)page(0);else if(folder>=0){folder=-1;refresh();}else super.onBackPressed();}
}
