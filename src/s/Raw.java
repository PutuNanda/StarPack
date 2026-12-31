package s;
import android.opengl.*; import java.io.*; import java.nio.*; import java.util.*; import java.util.concurrent.*; import java.util.zip.*;
import javax.microedition.khronos.egl.EGLConfig; import javax.microedition.khronos.opengles.GL10;
public class Raw implements GLSurfaceView.Renderer {
 static class F{boolean rgb;ByteBuffer px;android.graphics.Bitmap bm;int w,h,orient=1;float black,white=65535;float[] wb={1,1,1},cm;int[] cfa={0,1,1,2};}
 final Player p;final Queue<android.graphics.Bitmap> pool=new ConcurrentLinkedQueue<android.graphics.Bitmap>();
 final ThreadLocal<F> scratch=new ThreadLocal<F>();final ThreadLocal<byte[]> raw=new ThreadLocal<byte[]>();ByteBuffer stage;
 final java.util.concurrent.atomic.AtomicReference<F> next=new java.util.concurrent.atomic.AtomicReference<F>();F cur;int prog,tex,prog2,tex2,vw,vh,tw,th;
 Raw(Player player){p=player;}
 void push(F x){F old=next.getAndSet(x);if(old!=null&&old.bm!=null)pool.add(old.bm);}
 F load(ZipFile z,String name)throws Exception{
  if(name.toLowerCase(Locale.US).endsWith(".dng"))try{return dng(z,name);}catch(IOException e){/* DNG lain: pakai decoder Android */}
  F x=new F();x.rgb=true;x.bm=p.m.frame(z,name,8192,"orig"+Thread.currentThread().getId());x.w=x.bm.getWidth();x.h=x.bm.getHeight();return x;
 }
 F dng(ZipFile z,String name)throws Exception{
  ZipEntry e=z.getEntry(name);int len=(int)e.getSize();byte[] data=raw.get();if(data==null||data.length<len){data=new byte[len];raw.set(data);}
  DataInputStream in=new DataInputStream(z.getInputStream(e));in.readFully(data,0,len);in.close();
  F s=scratch.get();if(s==null){s=new F();scratch.set(s);}
  F x=new F();x.px=s.px;parse(data,len,x);s.px=x.px;x.px=null;
  // Bitmap RGB_565 = 2 byte per piksel di memori native, dipakai sebagai wadah RAW 16-bit
  android.graphics.Bitmap b=pool.poll();if(b==null||b.getWidth()!=x.w||b.getHeight()!=x.h)b=android.graphics.Bitmap.createBitmap(x.w,x.h,android.graphics.Bitmap.Config.RGB_565);
  b.copyPixelsFromBuffer(s.px);x.bm=b;return x;
 }
 // ambil nilai tag TIFF sebagai angka
 static double[] vals(ByteBuffer b,int entry){
  int type=b.getShort(entry+2)&65535,n=b.getInt(entry+4),size=type==3||type==8?2:type==4||type==9||type==13?4:type==5||type==10?8:1;
  int at=n*size<=4?entry+8:b.getInt(entry+8);double[] v=new double[n];
  for(int i=0;i<n;i++){int p=at+i*size;v[i]=size==1?b.get(p)&255:size==2?b.getShort(p)&65535:type==5?(b.getInt(p)&0xffffffffL)/(double)(b.getInt(p+4)&0xffffffffL):type==10?b.getInt(p)/(double)b.getInt(p+4):b.getInt(p)&0xffffffffL;}
  return v;
 }
 static void parse(byte[] d,int len,F f)throws IOException{
  if(len<8||(d[0]!='I'&&d[0]!='M'))throw new IOException("Not a DNG. RAW mode is DNG only.");
  ByteOrder order=d[0]=='I'?ByteOrder.LITTLE_ENDIAN:ByteOrder.BIG_ENDIAN;ByteBuffer b=ByteBuffer.wrap(d,0,len).order(order);
  ArrayDeque<Integer> ifds=new ArrayDeque<Integer>();ifds.add(b.getInt(4));Map<Integer,Integer> raw=null,first=null;
  for(int guard=0;!ifds.isEmpty()&&guard<16;guard++){int at=ifds.poll(),n=b.getShort(at)&65535;Map<Integer,Integer> m=new HashMap<Integer,Integer>();
   for(int i=0;i<n;i++){int e=at+2+i*12;m.put(b.getShort(e)&65535,e);}
   if(first==null)first=m;if(m.containsKey(330))for(double s:vals(b,m.get(330)))ifds.add((int)s);
   if(m.containsKey(262)&&vals(b,m.get(262))[0]==32803)raw=m;}
  if(raw==null||vals(b,raw.get(259))[0]!=1||vals(b,raw.get(258))[0]!=16||!raw.containsKey(273))throw new IOException("Only uncompressed 16-bit DNG.");
  f.w=(int)vals(b,raw.get(256))[0];f.h=(int)vals(b,raw.get(257))[0];
  if(f.px==null||f.px.capacity()<f.w*f.h*2)f.px=ByteBuffer.allocateDirect(f.w*f.h*2).order(ByteOrder.nativeOrder());
  f.px.clear();double[] off=vals(b,raw.get(273)),cnt=vals(b,raw.get(279));
  for(int i=0;i<off.length;i++)f.px.put(d,(int)off[i],Math.min((int)cnt[i],f.px.remaining()));
  if(order==ByteOrder.BIG_ENDIAN)for(int i=0;i+1<f.px.position();i+=2){byte x=f.px.get(i);f.px.put(i,f.px.get(i+1));f.px.put(i+1,x);}
  f.px.flip();
  if(raw.containsKey(33422)){double[] c=vals(b,raw.get(33422));for(int i=0;i<4;i++)f.cfa[i]=(int)c[i];}
  if(raw.containsKey(50714)){double s=0;double[] v=vals(b,raw.get(50714));
   for(double x:v)s+=x;f.black=(float)(s/v.length);}
  if(raw.containsKey(50717))f.white=(float)vals(b,raw.get(50717))[0];
  if(first.containsKey(274))f.orient=(int)vals(b,first.get(274))[0];
  if(first.containsKey(50728)){double[] v=vals(b,first.get(50728));for(int i=0;i<3;i++)f.wb[i]=(float)(v[1]/v[i]);}
  Integer c=first.containsKey(50722)?first.get(50722):first.get(50721);f.cm=matrix(c==null?null:vals(b,c));
 }
 // matriks kamera -> sRGB (cara dcraw), urutan kolom untuk OpenGL
 static float[] matrix(double[] c){
  float[] id={1,0,0,0,1,0,0,0,1};if(c==null)return id;
  double[][] x={{.4124,.3576,.1805},{.2126,.7152,.0722},{.0193,.1192,.9505}},m=new double[3][3];
  for(int r=0;r<3;r++){double s=0;for(int k=0;k<3;k++){for(int j=0;j<3;j++)m[r][k]+=c[r*3+j]*x[j][k];s+=m[r][k];}for(int k=0;k<3;k++)m[r][k]/=s;}
  double det=0;for(int k=0;k<3;k++)det+=m[0][k]*(m[1][(k+1)%3]*m[2][(k+2)%3]-m[1][(k+2)%3]*m[2][(k+1)%3]);
  float[] out=new float[9];
  for(int r=0;r<3;r++)for(int k=0;k<3;k++)out[r*3+k]=(float)((m[(r+1)%3][(k+1)%3]*m[(r+2)%3][(k+2)%3]-m[(r+1)%3][(k+2)%3]*m[(r+2)%3][(k+1)%3])/det);
  // out[r*3+k] adalah transpos kofaktor per kolom
  return out;
 }
 static int shader(int type,String src){int s=GLES30.glCreateShader(type);GLES30.glShaderSource(s,src);GLES30.glCompileShader(s);return s;}
 public void onSurfaceCreated(GL10 g,EGLConfig c){
  prog=GLES30.glCreateProgram();
  GLES30.glAttachShader(prog,shader(GLES30.GL_VERTEX_SHADER,"#version 300 es\nuniform int o;out vec2 uv;void main(){vec2 p=vec2(gl_VertexID&1,gl_VertexID>>1);gl_Position=vec4(p*2.-1.,0,1);vec2 t=vec2(p.x,1.-p.y);uv=o==6?vec2(t.y,1.-t.x):o==8?vec2(1.-t.y,t.x):o==3?1.-t:t;}"));
  GLES30.glAttachShader(prog,shader(GLES30.GL_FRAGMENT_SHADER,"#version 300 es\nprecision highp float;precision highp int;precision highp usampler2D;uniform usampler2D s;uniform ivec4 cfa;uniform float bl,wl;uniform vec3 wb;uniform mat3 cm;in vec2 uv;out vec4 col;void main(){ivec2 sz=textureSize(s,0);ivec2 q=min(ivec2(uv*vec2(sz/2)),sz/2-1)*2;vec3 v=vec3(0),n=vec3(0);for(int i=0;i<4;i++){int k=cfa[i];v[k]+=float(texelFetch(s,q+ivec2(i&1,i>>1),0).r);n[k]+=1.;}v=clamp((v/n-bl)/(wl-bl)*wb,0.,1.);v=clamp(cm*v,0.,1.);col=vec4(mix(v*12.92,1.055*pow(v,vec3(1./2.4))-.055,step(.0031308,v)),1);}"));
  GLES30.glLinkProgram(prog);int[] ok=new int[1];GLES30.glGetProgramiv(prog,GLES30.GL_LINK_STATUS,ok,0);if(ok[0]==0)p.m.say("Shader failed: "+GLES30.glGetProgramInfoLog(prog));
  int[] t=new int[1];GLES30.glGenTextures(1,t,0);tex=t[0];GLES30.glBindTexture(GLES30.GL_TEXTURE_2D,tex);
  GLES30.glTexParameteri(GLES30.GL_TEXTURE_2D,GLES30.GL_TEXTURE_MIN_FILTER,GLES30.GL_NEAREST);GLES30.glTexParameteri(GLES30.GL_TEXTURE_2D,GLES30.GL_TEXTURE_MAG_FILTER,GLES30.GL_NEAREST);
  tw=th=0;cur=null;
  prog2=GLES30.glCreateProgram();
  GLES30.glAttachShader(prog2,shader(GLES30.GL_VERTEX_SHADER,"#version 300 es\nout vec2 uv;void main(){vec2 p=vec2(gl_VertexID&1,gl_VertexID>>1);gl_Position=vec4(p*2.-1.,0,1);uv=vec2(p.x,1.-p.y);}"));
  GLES30.glAttachShader(prog2,shader(GLES30.GL_FRAGMENT_SHADER,"#version 300 es\nprecision mediump float;uniform sampler2D s;in vec2 uv;out vec4 col;void main(){col=texture(s,uv);}"));
  GLES30.glLinkProgram(prog2);GLES30.glGenTextures(1,t,0);tex2=t[0];GLES30.glBindTexture(GLES30.GL_TEXTURE_2D,tex2);
  for(int k:new int[]{GLES30.GL_TEXTURE_MIN_FILTER,GLES30.GL_TEXTURE_MAG_FILTER})GLES30.glTexParameteri(GLES30.GL_TEXTURE_2D,k,GLES30.GL_LINEAR);
  for(int k:new int[]{GLES30.GL_TEXTURE_WRAP_S,GLES30.GL_TEXTURE_WRAP_T})GLES30.glTexParameteri(GLES30.GL_TEXTURE_2D,k,GLES30.GL_CLAMP_TO_EDGE);
 }
 public void onSurfaceChanged(GL10 g,int w,int h){vw=w;vh=h;}
 public void onDrawFrame(GL10 g){
  GLES30.glViewport(0,0,vw,vh);GLES30.glClearColor(0,0,0,1);GLES30.glClear(GLES30.GL_COLOR_BUFFER_BIT);
  F x=next.getAndSet(null);
  if(x!=null&&x.rgb){
   GLES30.glBindTexture(GLES30.GL_TEXTURE_2D,tex2);GLES30.glPixelStorei(GLES30.GL_UNPACK_ALIGNMENT,4);GLUtils.texImage2D(GLES30.GL_TEXTURE_2D,0,x.bm,0);x.bm.recycle();x.bm=null;cur=x;
  }else if(x!=null){
   GLES30.glBindTexture(GLES30.GL_TEXTURE_2D,tex);
   if(stage==null||stage.capacity()<x.w*x.h*2)stage=ByteBuffer.allocateDirect(x.w*x.h*2).order(ByteOrder.nativeOrder());
   stage.clear();x.bm.copyPixelsToBuffer(stage);stage.flip();GLES30.glPixelStorei(GLES30.GL_UNPACK_ALIGNMENT,2);
   if(x.w!=tw||x.h!=th){tw=x.w;th=x.h;GLES30.glTexImage2D(GLES30.GL_TEXTURE_2D,0,GLES30.GL_R16UI,tw,th,0,GLES30.GL_RED_INTEGER,GLES30.GL_UNSIGNED_SHORT,null);}
   GLES30.glTexSubImage2D(GLES30.GL_TEXTURE_2D,0,0,0,tw,th,GLES30.GL_RED_INTEGER,GLES30.GL_UNSIGNED_SHORT,stage);
   pool.add(x.bm);x.bm=null;cur=x;
  }
  if(cur!=null){
   boolean turn=cur.orient==6||cur.orient==8;float iw=turn?cur.h:cur.w,ih=turn?cur.w:cur.h,k=Math.min(vw/iw,vh/ih);
   GLES30.glViewport((int)(vw-iw*k)/2,(int)(vh-ih*k)/2,(int)(iw*k),(int)(ih*k));
   if(cur.rgb){GLES30.glUseProgram(prog2);GLES30.glBindTexture(GLES30.GL_TEXTURE_2D,tex2);GLES30.glDrawArrays(GLES30.GL_TRIANGLE_STRIP,0,4);return;}
   GLES30.glBindTexture(GLES30.GL_TEXTURE_2D,tex);GLES30.glUseProgram(prog);
   GLES30.glUniform1i(loc("o"),cur.orient);GLES30.glUniform4i(loc("cfa"),cur.cfa[0],cur.cfa[1],cur.cfa[2],cur.cfa[3]);
   GLES30.glUniform1f(loc("bl"),cur.black);GLES30.glUniform1f(loc("wl"),cur.white);GLES30.glUniform3fv(loc("wb"),1,cur.wb,0);GLES30.glUniformMatrix3fv(loc("cm"),1,false,cur.cm,0);
   GLES30.glDrawArrays(GLES30.GL_TRIANGLE_STRIP,0,4);
  }
 }
 int loc(String n){return GLES30.glGetUniformLocation(prog,n);}
}
