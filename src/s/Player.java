package s;
import android.app.ActivityManager; import android.content.Context; import android.graphics.*; import android.opengl.GLSurfaceView; import android.os.*; import android.view.*; import android.widget.*;
import java.io.*; import java.util.*; import java.util.concurrent.*; import java.util.zip.*; import org.json.*;
public class Player extends FrameLayout {
 final Main m;final ImageView img;GLSurfaceView gl;Raw renderer;final View mask;final FrameLayout ui;final TextView play,info,close,full;final SeekBar seek;
 final Handler h=new Handler(Looper.getMainLooper());File file;JSONArray frames;double fps;int pos,cap,need;boolean raw,playing,waiting,isFull,dragging;long next;
 Thread producer;BlockingQueue<Future<Object>> q;
 Player(Main main){
  super(main);m=main;setBackgroundColor(0xff000000);
  img=new ImageView(m);addView(img,new LayoutParams(-1,-1));
  mask=new View(m){Paint p=new Paint(1);protected void onDraw(Canvas c){Path x=new Path();x.setFillType(Path.FillType.EVEN_ODD);x.addRect(0,0,getWidth(),getHeight(),Path.Direction.CW);x.addRoundRect(new RectF(0,0,getWidth(),getHeight()),m.dp(18),m.dp(18),Path.Direction.CW);p.setColor(0xfff4f4fd);c.drawPath(x,p);}};
  addView(mask,new LayoutParams(-1,-1));
  ui=new FrameLayout(m);ui.setBackgroundColor(0x55000000);addView(ui,new LayoutParams(-1,-1));ui.setVisibility(8);
  play=key("pause",36,17,0,new Runnable(){public void run(){toggle();}});
  close=key("x",24,53,8,new Runnable(){public void run(){m.closePlayer();}});
  info=key("",12,51,8,null);
  full=key("maximize",22,85,8,new Runnable(){public void run(){m.fullscreen(!isFull);}});
  seek=new SeekBar(m);LayoutParams sp=new LayoutParams(-1,m.dp(40),80);sp.setMargins(m.dp(8),0,m.dp(56),m.dp(6));ui.addView(seek,sp);
  seek.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener(){
   public void onProgressChanged(SeekBar s,int v,boolean user){if(user)label(v);}
   public void onStartTrackingTouch(SeekBar s){dragging=true;h.removeCallbacks(hide);}
   public void onStopTrackingTouch(SeekBar s){dragging=false;seekTo(s.getProgress());show();}});
  final GestureDetector g=new GestureDetector(m,new GestureDetector.SimpleOnGestureListener(){
   public boolean onDown(MotionEvent e){return true;}
   public boolean onSingleTapConfirmed(MotionEvent e){if(ui.getVisibility()==0)ui.setVisibility(8);else show();return true;}
   public boolean onDoubleTap(MotionEvent e){seekTo(pos+(e.getX()<getWidth()/2?-1:1)*(int)Math.round(fps*10));show();return true;}});
  OnTouchListener t=new OnTouchListener(){public boolean onTouch(View v,MotionEvent e){return g.onTouchEvent(e);}};
  setOnTouchListener(t);ui.setOnTouchListener(t);
 }
 TextView key(String s,int size,int gravity,int margin,final Runnable r){TextView t=new TextView(m);t.setTextColor(-1);t.setGravity(17);if(r!=null){t.setTextSize(0);m.icon(t,s,-1,size);t.setContentDescription(s);}else{t.setText(s);t.setTextSize(size);}t.setShadowLayer(6,0,0,0xff000000);t.setPadding(m.dp(12),m.dp(8),m.dp(12),m.dp(8));
  if(r!=null)t.setOnClickListener(new OnClickListener(){public void onClick(View v){r.run();show();}});LayoutParams p=new LayoutParams(-2,-2,gravity);p.setMargins(m.dp(margin),m.dp(margin),m.dp(margin),m.dp(margin));ui.addView(t,p);return t;}
 final Runnable hide=new Runnable(){public void run(){if(playing)ui.setVisibility(8);}};
 void show(){ui.setVisibility(0);h.removeCallbacks(hide);h.postDelayed(hide,3000);}
 void setFull(boolean f){isFull=f;mask.setVisibility(f?8:0);close.setVisibility(f?8:0);m.icon(full,f?"minimize":"maximize",-1,22);}
 void open(File f,boolean rawMode)throws Exception{
  stop();JSONObject j=Main.meta(f);frames=j.getJSONArray("frames");fps=j.getDouble("fps");file=f;raw=rawMode;pos=0;cap=0;
  if(gl!=null){removeView(gl);gl=null;renderer=null;}
  if(raw){gl=new GLSurfaceView(m);gl.setEGLContextClientVersion(3);renderer=new Raw(this);gl.setRenderer(renderer);gl.setRenderMode(0);addView(gl,0,new LayoutParams(-1,-1,17));}
  img.setVisibility(raw?8:0);img.setImageBitmap(null);seek.setMax(frames.length()-1);playing=true;start(0,true);show();
 }
 void start(final int from,boolean first){
  stopEngine();pos=from;waiting=true;label(pos);seek.setProgress(pos);
  try{
   final ZipFile z=new ZipFile(file);final String head=frames.getJSONObject(0).getString("file");
   if(cap==0){ActivityManager.MemoryInfo mi=new ActivityManager.MemoryInfo();((ActivityManager)m.getSystemService(Context.ACTIVITY_SERVICE)).getMemoryInfo(mi);
    long each=raw?z.getEntry(head).getSize():1280L*960*4;
    if(raw&&!head.toLowerCase(Locale.US).endsWith(".dng")){BitmapFactory.Options o=new BitmapFactory.Options();o.inJustDecodeBounds=true;InputStream in=z.getInputStream(z.getEntry(head));BitmapFactory.decodeStream(in,null,o);in.close();each=Math.max(1,o.outWidth*(long)o.outHeight*4);}
    long max=raw?(mi.availMem-mi.threshold-700000000L)/each:Math.min((long)Math.ceil(fps*4),mi.availMem/3/each);
    cap=(int)Math.max(3,Math.min(frames.length(),max));}
   need=Math.min(raw&&!first?30:cap,frames.length()-from);
   final BlockingQueue<Future<Object>> mine=new ArrayBlockingQueue<Future<Object>>(cap);q=mine;
   final File dir=new File(m.getCacheDir(),"proxy/"+file.getName());dir.mkdirs();final boolean r=raw;final Raw rr=renderer;
   producer=new Thread(){public void run(){
    ExecutorService ex=Executors.newFixedThreadPool(3);
    try{try{for(int i=from;i<frames.length();i++){final String name=frames.getJSONObject(i).getString("file");final File p=new File(dir,i+".jpg");
       mine.put(ex.submit(new Callable<Object>(){public Object call()throws Exception{return r?rr.load(z,name):m.proxy(z,name,p);}}));}
      ex.shutdown();ex.awaitTermination(1,TimeUnit.DAYS);
     }catch(InterruptedException e){ex.shutdownNow();ex.awaitTermination(1,TimeUnit.MINUTES);}finally{z.close();}
    }catch(Exception e){m.say("Failed: "+e);}finally{ex.shutdownNow();}
   }};producer.start();tick.run();
  }catch(Exception e){m.say("Failed: "+e);}
 }
 boolean shownFirst;
 final Runnable tick=new Runnable(){public void run(){
  h.removeCallbacks(this);if(q==null)return;
  if(waiting){int done=0;for(Future<Object> f:q)if(f.isDone())done++;
   if(done>=need){waiting=false;shownFirst=false;next=0;}else m.say("Buffering "+done+"/"+need);}
  Future<Object> f=q.peek();
  if(!waiting&&(playing||!shownFirst)&&f!=null&&f.isDone()){
   q.poll();try{Object x=f.get();
    if(raw){renderer.push((Raw.F)x);gl.requestRender();}else img.setImageBitmap((Bitmap)x);
   }catch(Exception e){m.say("Failed: "+e.getCause());return;}
   if(shownFirst)pos++;shownFirst=true;if(!dragging){seek.setProgress(pos);label(pos);}
   m.say("Frame "+(pos+1)+"/"+frames.length()+(raw?"  ORIGINAL":""));
   if(pos>=frames.length()-1){playing=false;icon();show();}
  }
  long now=SystemClock.uptimeMillis();next=Math.max(now,(next==0?now:next)+Math.round(1000/fps));
  if(waiting||playing||!shownFirst)h.postAtTime(this,waiting?now+80:next);
 }};
 void label(int i){info.setText(time(i)+" / "+time(frames.length()-1)+"  ·  "+(i+1)+"/"+frames.length());}
 String time(int i){int s=(int)(i/fps);return String.format(Locale.US,"%d:%02d",s/60,s%60);}
 void icon(){m.icon(play,playing?"pause":"play",-1,36);}
 void toggle(){if(!playing&&pos>=frames.length()-1){playing=true;start(0,false);}else{playing=!playing;next=0;tick.run();}icon();}
 void seekTo(int i){i=Math.max(0,Math.min(frames.length()-1,i));start(i,false);icon();}
 void stopEngine(){h.removeCallbacks(tick);if(producer!=null)producer.interrupt();producer=null;q=null;}
 void stop(){playing=false;stopEngine();}
 // konteks GL hilang saat aplikasi ke belakang: muat ulang frame sekarang
 void resume(){if(gl!=null){gl.onResume();if(file!=null&&((View)getParent()).getVisibility()==0)seekTo(pos);}}
 void pause(){if(getVisibility()==0){playing=false;icon();}if(gl!=null)gl.onPause();}
}
