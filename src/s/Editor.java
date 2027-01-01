package s;
import android.app.*; import android.graphics.*; import android.media.*; import android.view.*; import android.widget.*;
import java.io.*; import java.util.*; import org.json.*;
// editor video sederhana; file .spe hanya menyimpan data edit, bukan videonya
class Editor {
 final Main m;static File file;JSONObject p;int sel;
 Editor(Main main){m=main;}
 Spinner spin(LinearLayout box,String... items){Spinner s=new Spinner(m);s.setAdapter(new ArrayAdapter<String>(m,android.R.layout.simple_spinner_dropdown_item,items));box.addView(s);return s;}
 void create(){
  LinearLayout b=m.col();final EditText name=new EditText(m);name.setHint("Project name");name.setSingleLine();b.addView(name);
  final Spinner res=spin(b,"720p","1080p","1440p"),ratio=spin(b,"16:9","9:16","1:1","4:3");res.setSelection(1);
  Ui.modal(m,Ui.INFO,"New project",null,b,"Create",new Runnable(){public void run(){try{
   int q=new int[]{720,1080,1440}[res.getSelectedItemPosition()];String[] r=((String)ratio.getSelectedItem()).split(":");int a=Integer.parseInt(r[0]),c=Integer.parseInt(r[1]);
   int w=a>=c?q*a/c:q,h=a>=c?q:q*c/a;String n=name.getText().toString().trim();if(n.length()==0)n="Project";
   file=Main.unique(m.media("projects"),n+".spe");p=new JSONObject().put("w",w&~1).put("h",h&~1).put("fps",30).put("clips",new JSONArray());save();show();
  }catch(Exception e){m.toast("Failed: "+e.getMessage());}}});
 }
 void save()throws Exception{OutputStream o=new FileOutputStream(file);o.write(p.toString().getBytes("UTF-8"));o.close();}
 void open(File f){file=f;sel=0;p=null;m.page(2);}
 static double length(JSONObject c){return (c.optDouble("end")-c.optDouble("start"))/c.optDouble("speed");}
 void show(){
  LinearLayout box=m.editList;box.removeAllViews();
  try{
   if(file!=null&&!file.exists()){file=null;p=null;}
   if(file==null){m.btn(box,"Create new project",new Runnable(){public void run(){create();}});m.label(box,"Or open one from My Projects on Home.",14,Main.GREY);return;}
   if(p==null){ByteArrayOutputStream o=new ByteArrayOutputStream();Main.copy(new FileInputStream(file),o);p=new JSONObject(o.toString("UTF-8"));}
   final JSONArray clips=p.getJSONArray("clips");sel=Math.max(0,Math.min(sel,clips.length()-1));
   LinearLayout c=m.card(box);m.label(c,file.getName(),16,Main.INK);m.label(c,p.getInt("w")+"×"+p.getInt("h")+" · 30 fps",12,Main.GREY);
   if(clips.length()>0){final JSONObject k=clips.getJSONObject(sel);
    final VideoView v=new VideoView(m);c.addView(v,new LinearLayout.LayoutParams(-1,m.dp(200)));v.setVideoPath(new File(m.media("mp4"),k.getString("name")).getPath());
    v.setOnPreparedListener(new MediaPlayer.OnPreparedListener(){public void onPrepared(MediaPlayer mp){try{mp.setPlaybackParams(mp.getPlaybackParams().setSpeed((float)k.optDouble("speed")));}catch(Exception e){}v.seekTo((int)(k.optDouble("start")*1000));}});
    v.setOnClickListener(new View.OnClickListener(){public void onClick(View x){if(v.isPlaying())v.pause();else v.start();}});
   }
   HorizontalScrollView hs=new HorizontalScrollView(m);LinearLayout line=new LinearLayout(m);hs.addView(line);c.addView(hs);
   for(int i=0;i<clips.length();i++){final int at=i;JSONObject k=clips.getJSONObject(i);TextView t=new TextView(m);t.setText(k.getString("name")+"\n"+String.format(Locale.US,"%.1fs · %.2gx",length(k),k.getDouble("speed")));t.setTextSize(11);t.setMaxLines(3);t.setPadding(m.dp(8),m.dp(8),m.dp(8),m.dp(8));t.setTextColor(i==sel?-1:Main.INK);t.setBackground(m.bg(8,i==sel?Main.BLUE:0xffe3e5ff));
    t.setOnClickListener(new View.OnClickListener(){public void onClick(View v){sel=at;show();}});LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(m.dp((float)Math.max(90,Math.min(260,length(k)*14))),m.dp(64));lp.rightMargin=m.dp(3);line.addView(t,lp);}
   m.btn(box,"Add video from My MP4",new Runnable(){public void run(){add();}});
   if(clips.length()==0)return;
   LinearLayout r=new LinearLayout(m),r2=new LinearLayout(m);box.addView(r);box.addView(r2);
   m.btn(r,"◀ Move",new Runnable(){public void run(){move(-1);}});m.btn(r,"Move ▶",new Runnable(){public void run(){move(1);}});
   m.btn(r,"Remove",new Runnable(){public void run(){try{p.getJSONArray("clips").remove(sel);save();show();}catch(Exception e){}}});
   m.btn(r2,"Trim",new Runnable(){public void run(){trim();}});
   m.btn(r2,"Speed",new Runnable(){public void run(){LinearLayout b=m.col();final Spinner s=spin(b,"0.25","0.5","1","1.5","2","4","8");s.setSelection(2);Ui.modal(m,Ui.INFO,"Speed",null,b,"Apply",new Runnable(){public void run(){try{p.getJSONArray("clips").getJSONObject(sel).put("speed",Double.parseDouble((String)s.getSelectedItem()));save();show();}catch(Exception e){}}});}});
   m.btn(box,"Export MP4",new Runnable(){public void run(){export();}});
  }catch(Exception e){m.label(box,"Cannot open project: "+e.getMessage(),14,Main.GREY);}
 }
 void move(int by){try{JSONArray a=p.getJSONArray("clips");int to=sel+by;if(to<0||to>=a.length())return;Object x=a.get(sel);a.put(sel,a.get(to));a.put(to,x);sel=to;save();show();}catch(Exception e){}}
 void add(){
  final List<File> l=m.files(1);if(l.isEmpty()){m.toast("My MP4 is empty. Convert or import a video first.");return;}
  String[] names=new String[l.size()];for(int i=0;i<names.length;i++)names[i]=l.get(i).getName();
  LinearLayout b=m.col();final Spinner s=spin(b,names);
  Ui.modal(m,Ui.INFO,"Add video",null,b,"Add",new Runnable(){public void run(){try{
   File f=l.get(s.getSelectedItemPosition());MediaMetadataRetriever r=new MediaMetadataRetriever();r.setDataSource(f.getPath());double d=Long.parseLong(r.extractMetadata(9))/1000.0;r.release();
   p.getJSONArray("clips").put(new JSONObject().put("name",f.getName()).put("start",0).put("end",d).put("length",d).put("speed",1));sel=p.getJSONArray("clips").length()-1;save();show();
  }catch(Exception e){m.toast("Failed: "+e.getMessage());}}});
 }
 void trim(){
  try{final JSONObject k=p.getJSONArray("clips").getJSONObject(sel);LinearLayout b=m.col();final EditText a=new EditText(m),z=new EditText(m);
   for(EditText e:new EditText[]{a,z}){e.setInputType(2|8192);b.addView(e);}a.setText(""+k.getDouble("start"));z.setText(""+k.getDouble("end"));
   Ui.modal(m,Ui.INFO,"Trim (start and end, seconds)",null,b,"Apply",new Runnable(){public void run(){try{
    double s=Double.parseDouble(a.getText().toString()),e=Double.parseDouble(z.getText().toString());if(!(s>=0&&e>s&&e<=k.getDouble("length")+0.01))throw new Exception();
    k.put("start",s).put("end",e);save();show();}catch(Exception x){m.toast("Invalid trim range");}}});
  }catch(Exception e){}
 }
 void export(){
  if(Main.busy)return;final JSONObject pr;try{pr=new JSONObject(p.toString());}catch(Exception e){return;}final File src=file;
  m.work(new Main.Job(){public void run()throws Exception{
   m.cancellable(2);JSONArray clips=pr.getJSONArray("clips");int w=pr.getInt("w"),h=pr.getInt("h"),fps=30,total=0,done=0;
   for(int i=0;i<clips.length();i++)total+=(int)Math.ceil(length(clips.getJSONObject(i))*fps);
   MediaFormat f=MediaFormat.createVideoFormat("video/avc",w,h);f.setInteger(MediaFormat.KEY_COLOR_FORMAT,MediaCodecInfo.CodecCapabilities.COLOR_FormatSurface);
   f.setInteger(MediaFormat.KEY_BIT_RATE,Math.min(40000000,w*h*6));f.setInteger(MediaFormat.KEY_FRAME_RATE,fps);f.setInteger(MediaFormat.KEY_I_FRAME_INTERVAL,1);
   File out=new File(m.getCacheDir(),"edit.mp4");MediaCodec c=MediaCodec.createEncoderByType("video/avc");c.configure(f,null,null,1);android.view.Surface su=c.createInputSurface();c.start();
   Gpu g=new Gpu(su,w,h);MediaMuxer mx=new MediaMuxer(out.getPath(),0);MediaCodec.BufferInfo info=new MediaCodec.BufferInfo();int[] track={-1};MediaMetadataRetriever r=new MediaMetadataRetriever();boolean ok=false;
   try{
    for(int i=0;i<clips.length();i++){JSONObject k=clips.getJSONObject(i);r.setDataSource(new File(m.media("mp4"),k.getString("name")).getPath());
     int n=(int)Math.ceil(length(k)*fps);for(int j=0;j<n;j++,done++){m.say("Rendering "+(done+1)+"/"+total);
      Bitmap b=r.getFrameAtTime((long)((k.getDouble("start")+j*k.getDouble("speed")/fps)*1e6),3);if(b!=null){g.upload(b);b.recycle();}
      Main.drain(c,mx,info,track,0);g.draw();g.submit(done*1000000000L/fps);}}
    c.signalEndOfInputStream();long limit=android.os.SystemClock.uptimeMillis()+60000;
    while(!Main.drain(c,mx,info,track,10000))if(android.os.SystemClock.uptimeMillis()>limit)throw new IOException("The encoder did not finish");
    mx.stop();ok=true;
   }finally{r.release();g.release();c.release();su.release();mx.release();if(!ok)out.delete();}
   String n=src.getName().replace(".spe",".mp4");if(!out.renameTo(Main.unique(m.media("mp4"),n)))throw new IOException("Could not save the video");
   m.cancellable=false;m.toast("Exported to My MP4 ✅");
  }});
 }
}
