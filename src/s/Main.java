package s;
import android.app.*; import android.content.*; import android.database.Cursor; import android.graphics.*; import android.media.*;
import android.net.Uri; import android.os.*; import android.view.*; import android.widget.*;
import java.io.*; import java.util.*; import java.util.concurrent.*; import java.util.zip.*; import org.json.*;
public class Main extends Activity {
 static class Pic { Uri u; String n; long t; }
 List<Pic> pics=new ArrayList<Pic>(); LinearLayout root,list; TextView status; EditText fps; Spinner sort; ImageView view;
 File lib,outFile; volatile boolean playing,busy; Thread producer; Handler ui=new Handler(Looper.getMainLooper());
 ProgressBar bar; LinearLayout home,make,player; TextView sVid,sSize,sPic; ScrollView sv;
 static final int INK=0xff171a3a,GREY=0xff767a99,BLUE=0xff6366f1,GLASS=0xc8ffffff;
 int dp(float v){return (int)(v*getResources().getDisplayMetrics().density+.5f);}
 android.graphics.drawable.GradientDrawable bg(int radius,int... c){android.graphics.drawable.GradientDrawable g=new android.graphics.drawable.GradientDrawable();g.setCornerRadius(dp(radius));if(c.length>1){g.setColors(c);g.setOrientation(android.graphics.drawable.GradientDrawable.Orientation.TL_BR);}else g.setColor(c[0]);return g;}
 LinearLayout card(ViewGroup p,int... c){LinearLayout l=col();l.setPadding(dp(16),dp(14),dp(16),dp(14));l.setBackground(bg(22,c.length==0?new int[]{GLASS}:c));LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,-2);lp.setMargins(0,dp(8),0,dp(8));p.addView(l,lp);return l;}
 TextView label(ViewGroup p,String s,int size,int color){TextView t=text(p,s);t.setTextSize(size);t.setTextColor(color);if(size>=18)t.setTypeface(Typeface.DEFAULT_BOLD);return t;}
 TextView stat(LinearLayout row,String name){LinearLayout l=col();l.setGravity(17);l.setPadding(0,dp(14),0,dp(14));l.setBackground(bg(20,GLASS));LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(0,-2,1);lp.setMargins(dp(3),0,dp(3),0);row.addView(l,lp);TextView v=label(l,"0",20,INK);v.setGravity(17);label(l,name,12,GREY).setGravity(17);return v;}
 void page(boolean create){home.setVisibility(create?8:0);make.setVisibility(create?0:8);sv.scrollTo(0,0);}
 protected void onCreate(Bundle b){
  super.onCreate(b); lib=new File(getFilesDir(),"lvf"); lib.mkdirs(); wipe(getCacheDir()); File[] part=lib.listFiles();for(File x:part)if(x.getName().endsWith(".part"))x.delete();
  getWindow().setStatusBarColor(0xffeef0ff);getWindow().getDecorView().setSystemUiVisibility(8192);
  LinearLayout all=col();all.setBackground(bg(0,0xffeef0ff,0xfff8f8fc,0xffe6e0ff));setContentView(all);
  sv=new ScrollView(this);all.addView(sv,new LinearLayout.LayoutParams(-1,0,1));
  root=col();root.setPadding(dp(18),dp(20),dp(18),dp(20));sv.addView(root);
  label(root,"Timelapse Studio",14,GREY);label(root,"StarPack ✨",30,INK);
  LinearLayout hero=card(root,0xff5b7cfa,0xff8b5cf6);label(hero,"Status",13,0xddffffff);
  status=label(hero,"Siap membuat timelapse",18,-1);
  bar=new ProgressBar(this,null,android.R.attr.progressBarStyleHorizontal);bar.setMax(1000);bar.setProgressTintList(android.content.res.ColorStateList.valueOf(-1));hero.addView(bar,new LinearLayout.LayoutParams(-1,dp(18)));
  home=col();root.addView(home);make=col();root.addView(make);
  LinearLayout row=new LinearLayout(this);home.addView(row);sVid=stat(row,"Video");sPic=stat(row,"Frame");sSize=stat(row,"GB");
  player=card(home);view=new ImageView(this);view.setAdjustViewBounds(true);player.addView(view);btn(player,"Stop",new Runnable(){public void run(){stop();player.setVisibility(8);}});player.setVisibility(8);
  label(home,"My Videos",20,INK);list=col();home.addView(list);
  LinearLayout c=card(make);label(c,"Create new video",20,INK);
  btn(c,"Pilih foto",new Runnable(){public void run(){if(!busy)pick(1,true);}});
  label(c,"FPS",14,GREY);fps=new EditText(this);fps.setInputType(2|8192);fps.setText("30");c.addView(fps);
  label(c,"Sort by",14,GREY);sort=new Spinner(this);sort.setAdapter(new ArrayAdapter<String>(this,android.R.layout.simple_spinner_dropdown_item,new String[]{"Name A-Z","Name Z-A","Date: oldest first","Date: newest first"}));c.addView(sort);
  btn(c,"Create video",new Runnable(){public void run(){create();}});
  LinearLayout nav=new LinearLayout(this);nav.setPadding(dp(12),dp(6),dp(12),dp(8));nav.setBackgroundColor(0xeeffffff);all.addView(nav);
  btn(nav,"⌂ Home",new Runnable(){public void run(){page(false);}});
  btn(nav,"＋ Create",new Runnable(){public void run(){page(true);}});
  btn(nav,"⇩ Import",new Runnable(){public void run(){if(!busy)pick(2,false);}});
  page(false);refresh();
 }
 static void wipe(File d){File[] l=d.listFiles();if(l!=null)for(File x:l){if(x.isDirectory())wipe(x);x.delete();}}
 protected void onDestroy(){if(isFinishing()){stop();wipe(getCacheDir());}super.onDestroy();}
 LinearLayout col(){LinearLayout l=new LinearLayout(this);l.setOrientation(1);return l;}
 TextView text(ViewGroup p,String s){TextView t=new TextView(this);t.setText(s);p.addView(t);return t;}
 void btn(ViewGroup p,String s,final Runnable r){Button b=new Button(this);b.setText(s);b.setAllCaps(false);b.setTextSize(13);b.setStateListAnimator(null);b.setMinWidth(0);b.setMinimumWidth(0);b.setPadding(dp(4),0,dp(4),0);
  boolean main=s.startsWith("Create video")||s.startsWith("Pilih")||s.startsWith("＋")||s.equals("Play");b.setTextColor(main?-1:BLUE);b.setBackground(bg(16,main?BLUE:0xffeceeff));
  b.setOnClickListener(new View.OnClickListener(){public void onClick(View v){r.run();}});
  boolean row=p instanceof LinearLayout&&((LinearLayout)p).getOrientation()==0;LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(row?0:-1,dp(46),row?1:0);lp.setMargins(dp(3),dp(5),dp(3),dp(3));p.addView(b,lp);}
 void say(final String s){ui.post(new Runnable(){public void run(){status.setText(s);java.util.regex.Matcher m=java.util.regex.Pattern.compile("(\\d+)/(\\d+)").matcher(s);if(m.find())bar.setProgress((int)(Long.parseLong(m.group(1))*1000/Math.max(1,Long.parseLong(m.group(2)))));}});}
 static String hash(InputStream in,OutputStream out)throws Exception{
  java.security.MessageDigest d=java.security.MessageDigest.getInstance("SHA-256");byte[] b=new byte[1<<16];int n;
  try{while((n=in.read(b))>0){d.update(b,0,n);if(out!=null)out.write(b,0,n);}}finally{in.close();}
  return new java.math.BigInteger(1,d.digest()).toString(16);
 }
 void verify(File f)throws Exception{
  JSONArray a=meta(f).getJSONArray("frames");ZipFile z=new ZipFile(f);
  try{for(int i=0;i<a.length();i++){JSONObject o=a.getJSONObject(i);ZipEntry e=z.getEntry(o.getString("file"));if(e==null)throw new IOException("Frame hilang: "+o.getString("file"));
    CRC32 c=new CRC32();String h=hash(new CheckedInputStream(z.getInputStream(e),c),null);
    if(c.getValue()!=e.getCrc()||(o.has("sha256")&&!h.equals(o.getString("sha256"))))throw new IOException("Frame rusak: "+o.getString("file"));
    say("Memeriksa "+(i+1)+"/"+a.length());}
  }finally{z.close();}
 }
 void pick(int code,boolean many){startActivityForResult(new Intent(Intent.ACTION_OPEN_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE).setType(many?"image/*":"*/*").putExtra(Intent.EXTRA_ALLOW_MULTIPLE,many),code);}
 void save(File f,String type,String name){outFile=f;startActivityForResult(new Intent(Intent.ACTION_CREATE_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE).setType(type).putExtra(Intent.EXTRA_TITLE,name),3);}
 interface Job{void run()throws Exception;}
 void work(final Job j){
  if(busy)return; busy=true; stop(); getWindow().addFlags(128);
  new Thread(){public void run(){
   try{j.run();}catch(Throwable e){say("Gagal: "+e);}
   busy=false; ui.post(new Runnable(){public void run(){getWindow().clearFlags(128);refresh();}});
  }}.start();
 }
 static void copy(InputStream i,OutputStream o)throws IOException{byte[] b=new byte[1<<16];int n;while((n=i.read(b))>0)o.write(b,0,n);i.close();}
 protected void onActivityResult(int q,int r,final Intent d){
  if(r!=RESULT_OK||d==null)return;
  if(q==1){
   final List<Uri> us=new ArrayList<Uri>(); ClipData c=d.getClipData();
   if(c!=null)for(int i=0;i<c.getItemCount();i++)us.add(c.getItemAt(i).getUri()); else us.add(d.getData());
   work(new Job(){public void run()throws Exception{
    final List<Pic> l=new ArrayList<Pic>();
    for(Uri u:us){Pic p=new Pic();p.u=u;p.n="foto";
     Cursor k=getContentResolver().query(u,null,null,null,null);
     if(k.moveToFirst()){p.n=k.getString(k.getColumnIndex("_display_name"));int x=k.getColumnIndex("last_modified");if(x>=0)p.t=k.getLong(x);}k.close();
     try{ParcelFileDescriptor f=getContentResolver().openFileDescriptor(u,"r");String s=new ExifInterface("/proc/self/fd/"+f.getFd()).getAttribute("DateTime");f.close();
      if(s!=null)p.t=new java.text.SimpleDateFormat("yyyy:MM:dd HH:mm:ss",Locale.US).parse(s).getTime();}catch(Exception e){}
     l.add(p);say("Membaca "+l.size()+"/"+us.size());}
    pics=l;say(l.size()+" foto siap. Atur FPS & urutan, lalu Create video.");
   }});
  } else if(q==2) work(new Job(){public void run()throws Exception{
    say("Mengimpor...");File t=new File(lib,"import_"+System.currentTimeMillis()+".lvf");
    try{copy(getContentResolver().openInputStream(d.getData()),new FileOutputStream(t));verify(t);say("Impor selesai, valid ✅");}catch(Exception e){t.delete();throw e;}
   }});
  else work(new Job(){public void run()throws Exception{
    final long total=outFile.length();OutputStream o=getContentResolver().openOutputStream(d.getData(),"w");
    String h=hash(new FilterInputStream(new FileInputStream(outFile)){long done,last;public int read(byte[] b)throws IOException{int n=super.read(b,0,b.length);if(n>0){done+=n;if(done-last>8<<20){last=done;say("Menyimpan MB "+(done>>20)+"/"+(total>>20));}}return n;}},o);o.close();
    say("Memeriksa hasil export...");
    if(!h.equals(hash(getContentResolver().openInputStream(d.getData()),null)))throw new IOException("Hasil export tidak sama, coba lagi");
    say("Tersimpan & terverifikasi ✅");}});
 }
 static int natural(String a,String b){
  int i=0,j=0;while(i<a.length()&&j<b.length()){char x=a.charAt(i),y=b.charAt(j);
   if(Character.isDigit(x)&&Character.isDigit(y)){int s=i,t=j;while(i<a.length()&&Character.isDigit(a.charAt(i)))i++;while(j<b.length()&&Character.isDigit(b.charAt(j)))j++;
    int c=new java.math.BigInteger(a.substring(s,i)).compareTo(new java.math.BigInteger(b.substring(t,j)));if(c!=0)return c;}
   else{int c=Character.toLowerCase(x)-Character.toLowerCase(y);if(c!=0)return c;i++;j++;}}
  return (a.length()-i)-(b.length()-j);
 }
 void create(){
  if(pics.isEmpty()){say("Pilih foto dulu");return;}
  final double f; try{f=Double.parseDouble(fps.getText().toString());}catch(Exception e){say("FPS tidak valid");return;}
  if(!(f>=1&&f<=120)){say("FPS harus 1-120");return;}
  final int m=sort.getSelectedItemPosition();
  work(new Job(){public void run()throws Exception{
   List<Pic> l=new ArrayList<Pic>(pics);
   Collections.sort(l,new Comparator<Pic>(){public int compare(Pic a,Pic b){int c=m<2?natural(a.n,b.n):Long.compare(a.t,b.t);if(c==0)c=natural(a.n,b.n);return m%2==0?c:-c;}});
   String name="timelapse_"+new java.text.SimpleDateFormat("yyyyMMdd_HHmmss",Locale.US).format(new Date())+".lvf";
   File tmp=new File(lib,name+".part");Set<String> used=new HashSet<String>();JSONArray arr=new JSONArray();
   try{
    ZipOutputStream z=new ZipOutputStream(new BufferedOutputStream(new FileOutputStream(tmp)));z.setLevel(0);
    for(int i=0;i<l.size();i++){Pic p=l.get(i);String n=p.n;if(!used.add(n)){n=i+"_"+n;used.add(n);}
     z.putNextEntry(new ZipEntry("Data/"+n));String h=hash(getContentResolver().openInputStream(p.u),z);z.closeEntry();
     arr.put(new JSONObject().put("index",i).put("file","Data/"+n).put("sha256",h));say("Membungkus "+(i+1)+"/"+l.size());}
    for(int i=0;i<arr.length();i++)arr.getJSONObject(i).put("next",i+1<arr.length()?arr.getJSONObject(i+1).getString("file"):JSONObject.NULL);
    z.putNextEntry(new ZipEntry("metadata.json"));z.write(new JSONObject().put("fps",f).put("frames",arr).toString(2).getBytes("UTF-8"));z.close();
    verify(tmp);
    if(!tmp.renameTo(new File(lib,name)))throw new IOException("rename");
   }finally{tmp.delete();}
   say("Valid ✅ "+name);
  }});
 }
 static JSONObject meta(File f)throws Exception{ZipFile z=new ZipFile(f);try{ByteArrayOutputStream o=new ByteArrayOutputStream();copy(z.getInputStream(z.getEntry("metadata.json")),o);return new JSONObject(o.toString("UTF-8"));}finally{z.close();}}
 // decode satu frame; max=0 berarti resolusi penuh
 Bitmap frame(ZipFile z,String name,int max,String tag)throws Exception{
  File t=new File(getCacheDir(),tag);copy(z.getInputStream(z.getEntry(name)),new FileOutputStream(t));
  BitmapFactory.Options o=new BitmapFactory.Options();
  if(max>0){o.inJustDecodeBounds=true;BitmapFactory.decodeFile(t.getPath(),o);o.inJustDecodeBounds=false;o.inSampleSize=1;while(Math.max(o.outWidth,o.outHeight)/o.inSampleSize>max)o.inSampleSize*=2;}
  Bitmap b=BitmapFactory.decodeFile(t.getPath(),o);if(b==null)throw new IOException("Tidak bisa decode "+name);
  int e=new ExifInterface(t.getPath()).getAttributeInt("Orientation",1),deg=e==6?90:e==3?180:e==8?270:0;t.delete();
  if(deg!=0){Matrix x=new Matrix();x.postRotate(deg);b=Bitmap.createBitmap(b,0,0,b.getWidth(),b.getHeight(),x,true);}
  return b;
 }
 void stop(){playing=false;if(producer!=null)producer.interrupt();ui.removeCallbacksAndMessages("p");}
 Bitmap proxy(ZipFile z,String name,File p)throws Exception{
  if(p.exists()){Bitmap b=BitmapFactory.decodeFile(p.getPath());if(b!=null)return b;}
  Bitmap b=frame(z,name,1280,"play"+Thread.currentThread().getId());
  File t=new File(p.getPath()+Thread.currentThread().getId());OutputStream o=new FileOutputStream(t);b.compress(Bitmap.CompressFormat.JPEG,92,o);o.close();t.renameTo(p);return b;
 }
 void play(final File f){
  if(busy)return;stop();page(false);player.setVisibility(0);sv.smoothScrollTo(0,0);
  try{
   JSONObject m=meta(f);final JSONArray a=m.getJSONArray("frames");final double rate=m.getDouble("fps");
   final File dir=new File(getCacheDir(),"proxy/"+f.getName());dir.mkdirs();
   ZipFile z0=new ZipFile(f);Bitmap first=proxy(z0,a.getJSONObject(0).getString("file"),new File(dir,"0.jpg"));z0.close();
   ActivityManager.MemoryInfo mi=new ActivityManager.MemoryInfo();((ActivityManager)getSystemService(ACTIVITY_SERVICE)).getMemoryInfo(mi);
   final int want=(int)Math.ceil(rate*4),cap=(int)Math.min(want,Math.max(8,mi.availMem/3/first.getByteCount()));
   final BlockingQueue<Future<Bitmap>> q=new ArrayBlockingQueue<Future<Bitmap>>(cap);playing=true;view.setImageBitmap(first);say("Buffering...");
   final Thread t=new Thread(){public void run(){
    ExecutorService pool=Executors.newFixedThreadPool(3);
    try{final ZipFile z=new ZipFile(f);
     try{for(int i=0;i<a.length();i++){final String name=a.getJSONObject(i).getString("file");final File p=new File(dir,i+".jpg");
       q.put(pool.submit(new Callable<Bitmap>(){public Bitmap call()throws Exception{return proxy(z,name,p);}}));}
      pool.shutdown();pool.awaitTermination(1,TimeUnit.DAYS);
     }catch(InterruptedException e){pool.shutdownNow();pool.awaitTermination(1,TimeUnit.MINUTES);}finally{z.close();}
    }catch(Throwable e){say("Gagal: "+e);}finally{pool.shutdownNow();}
   }};producer=t;t.start();
   ui.postAtTime(new Runnable(){int shown;boolean ready;long next;public void run(){
    if(!playing||producer!=t)return;
    int done=0;for(Future<Bitmap> x:q)if(x.isDone())done++;
    if(!ready){if(done>=cap||shown+done>=a.length())ready=true;else status.setText("Buffering "+done+"/"+cap);}
    long now=SystemClock.uptimeMillis();
    if(ready){Future<Bitmap> x=q.peek();
     if(x!=null&&x.isDone()){q.poll();try{view.setImageBitmap(x.get());}catch(Exception e){status.setText("Gagal: "+e);return;}shown++;status.setText("Frame "+shown+"/"+a.length()+"  buffer "+done+"/"+cap+(cap<want?" (batas RAM)":""));if(shown>=a.length())return;}
     else if(x==null&&!t.isAlive())return;}
    next=Math.max(now,(next==0?now:next)+Math.round(1000/rate));
    ui.postAtTime(this,"p",ready?next:now+100);
   }},"p",SystemClock.uptimeMillis());
  }catch(Exception e){say("Gagal: "+e);}
 }
 void delete(final File f){
  if(busy)return;new AlertDialog.Builder(this).setMessage("Hapus "+f.getName()+"?").setPositiveButton("Hapus",new DialogInterface.OnClickListener(){public void onClick(DialogInterface d,int w){stop();player.setVisibility(8);f.delete();File[] x=new File(getCacheDir(),"proxy/"+f.getName()).listFiles();if(x!=null)for(File y:x)y.delete();refresh();}}).setNegativeButton("Batal",null).show();
 }
 void refresh(){
  list.removeAllViews();File[] fs=lib.listFiles();Arrays.sort(fs);int n=0,frames=0;long size=0;
  for(final File f:fs){if(!f.getName().endsWith(".lvf"))continue;int count=0;double r=0;try{JSONObject m=meta(f);count=m.getJSONArray("frames").length();r=m.getDouble("fps");}catch(Exception e){}
   n++;frames+=count;size+=f.length();
   LinearLayout c=card(list);c.setOrientation(0);c.setGravity(16);
   LinearLayout info=col();c.addView(info,new LinearLayout.LayoutParams(0,-2,1));
   label(info,f.getName().replace(".lvf",""),15,INK);label(info,count+" frame · "+r+" fps · "+(f.length()>>20)+" MB",12,GREY);
   info.setOnClickListener(new View.OnClickListener(){public void onClick(View v){play(f);}});
   TextView dots=label(c,"⋮",24,GREY);dots.setGravity(17);dots.setContentDescription("Menu");dots.setLayoutParams(new LinearLayout.LayoutParams(dp(44),dp(48)));
   dots.setOnClickListener(new View.OnClickListener(){public void onClick(View v){
    new AlertDialog.Builder(Main.this).setTitle(f.getName().replace(".lvf","")).setItems(new String[]{"Convert to MP4","Export","Delete","Play RAW (GPU)"},new DialogInterface.OnClickListener(){public void onClick(DialogInterface d,int which){
     if(which==3){if(!busy){stop();startActivity(new Intent(Main.this,Raw.class).putExtra("file",f.getPath()));}}else if(which==0)toMp4(f);else if(which==1){if(!busy)save(f,"application/octet-stream",f.getName());}else delete(f);}}).show();}});
  }
  if(n==0)label(card(list),"Belum ada video. Tekan ＋ Create.",14,GREY);
  sVid.setText(""+n);sPic.setText(""+frames);sSize.setText(String.format(Locale.US,"%.1f",size/1073741824.0));
 }
 void toMp4(final File f){
  work(new Job(){public void run()throws Exception{
   JSONObject m=meta(f);JSONArray a=m.getJSONArray("frames");double rate=m.getDouble("fps");ZipFile z=new ZipFile(f);
   Bitmap first=frame(z,a.getJSONObject(0).getString("file"),0,"conv");int sw=first.getWidth()&~1,sh=first.getHeight()&~1,w=0,h=0;String mime=null,codec=null;
   for(double s=1;codec==null&&s>0.1;s*=0.98){w=(int)(sw*s)&~1;h=(int)(sh*s)&~1;
    for(String t:new String[]{"video/hevc","video/avc"})for(MediaCodecInfo i:new MediaCodecList(MediaCodecList.REGULAR_CODECS).getCodecInfos()){
     if(codec!=null||!i.isEncoder())continue;
     try{if(i.getCapabilitiesForType(t).getVideoCapabilities().isSizeSupported(w,h)){codec=i.getName();mime=t;}}catch(IllegalArgumentException e){}}}
   if(codec==null)throw new IOException("Encoder tidak mendukung");
   MediaFormat fm=MediaFormat.createVideoFormat(mime,w,h);
   fm.setInteger(MediaFormat.KEY_COLOR_FORMAT,MediaCodecInfo.CodecCapabilities.COLOR_FormatYUV420Flexible);
   int max=120000000;for(MediaCodecInfo ci:new MediaCodecList(MediaCodecList.REGULAR_CODECS).getCodecInfos())if(ci.getName().equals(codec))max=Math.min(ci.getCapabilitiesForType(mime).getVideoCapabilities().getBitrateRange().getUpper(),(int)Math.min(120000000L,(long)(w*(long)h*rate*0.3)));
   fm.setInteger(MediaFormat.KEY_BIT_RATE,max);fm.setFloat(MediaFormat.KEY_FRAME_RATE,(float)rate);fm.setInteger(MediaFormat.KEY_I_FRAME_INTERVAL,1);
   File out=new File(getCacheDir(),"out.mp4");MediaCodec c=MediaCodec.createByCodecName(codec);c.configure(fm,null,null,1);c.start();
   MediaMuxer mx=new MediaMuxer(out.getPath(),0);MediaCodec.BufferInfo info=new MediaCodec.BufferInfo();int track=-1,n=a.length(),i=0,next=0;boolean sent=false;
   ActivityManager.MemoryInfo mi=new ActivityManager.MemoryInfo();((ActivityManager)getSystemService(ACTIVITY_SERVICE)).getMemoryInfo(mi);
   int workers=(int)Math.max(1,Math.min(Runtime.getRuntime().availableProcessors()-2,(mi.availMem-mi.threshold)*6/10/Math.max(200000000L,first.getByteCount()*6L)));
   first.recycle();final ZipFile zf=z;final int fw=w,fh=h;
   ExecutorService pool=Executors.newFixedThreadPool(workers);ArrayDeque<Future<byte[]>> jobs=new ArrayDeque<Future<byte[]>>();
   try{while(true){
    while(next<n&&jobs.size()<workers+1){final String name=a.getJSONObject(next++).getString("file");
     jobs.add(pool.submit(new Callable<byte[]>(){public byte[] call()throws Exception{
      Bitmap b=frame(zf,name,0,"conv"+Thread.currentThread().getId());
      if(b.getWidth()!=fw||b.getHeight()!=fh){Bitmap r=Bitmap.createScaledBitmap(b,fw,fh,true);if(r!=b)b.recycle();b=r;}
      byte[] d=yuv(b,fw,fh);b.recycle();return d;}}));}
    if(!sent){int ix=c.dequeueInputBuffer(10000);if(ix>=0){
     if(i<n){byte[] d=jobs.poll().get();int cap=c.getInputBuffer(ix).capacity();fill(c.getInputImage(ix),d,w,h);
      c.queueInputBuffer(ix,0,Math.min(cap,d.length),(long)(i*1000000/rate),0);i++;say("Convert "+i+"/"+n+" ("+w+"x"+h+", "+workers+" worker)");}
     else{c.queueInputBuffer(ix,0,0,(long)(n*1000000/rate),MediaCodec.BUFFER_FLAG_END_OF_STREAM);sent=true;}}}
    int o=c.dequeueOutputBuffer(info,10000);
    if(o==MediaCodec.INFO_OUTPUT_FORMAT_CHANGED){track=mx.addTrack(c.getOutputFormat());mx.start();}
    else if(o>=0){if(info.size>0&&(info.flags&MediaCodec.BUFFER_FLAG_CODEC_CONFIG)==0)mx.writeSampleData(track,c.getOutputBuffer(o),info);
     c.releaseOutputBuffer(o,false);if((info.flags&MediaCodec.BUFFER_FLAG_END_OF_STREAM)!=0)break;}
   }}catch(Exception e){c.release();throw e;}finally{pool.shutdownNow();pool.awaitTermination(1,TimeUnit.MINUTES);}
   c.stop();c.release();mx.stop();mx.release();z.close();
   say("MP4 jadi "+w+"x"+h+(w!=sw||h!=sh?" (diperkecil: batas encoder HP)":""));
   final File res=out;ui.post(new Runnable(){public void run(){save(res,"video/mp4",f.getName().replace(".lvf",".mp4"));}});
  }});
 }
 static byte[] yuv(Bitmap b,int w,int h){
  byte[] d=new byte[w*h*3/2];int[] a=new int[w];int u=w*h,v=u+u/4;
  for(int r=0;r<h;r++){b.getPixels(a,0,w,0,r,w,1);
   for(int x=0;x<w;x++){int p=a[x],R=p>>16&255,G=p>>8&255,B=p&255;d[r*w+x]=(byte)(((47*R+157*G+16*B+128)>>8)+16);
    if((r&1)==0&&(x&1)==0){d[u++]=(byte)(((-26*R-87*G+112*B+128)>>8)+128);d[v++]=(byte)(((112*R-102*G-10*B+128)>>8)+128);}}}
  return d;
 }
 static void fill(Image im,byte[] d,int w,int h){
  Image.Plane[] p=im.getPlanes();int at=0;
  for(int k=0;k<3;k++){int pw=k==0?w:w/2,ph=k==0?h:h/2,row=p[k].getRowStride(),step=p[k].getPixelStride();java.nio.ByteBuffer out=p[k].getBuffer();
   for(int r=0;r<ph;r++,at+=pw){if(step==1){out.position(r*row);out.put(d,at,pw);}else for(int x=0;x<pw;x++)out.put(r*row+x*step,d[at+x]);}}
 }
}
