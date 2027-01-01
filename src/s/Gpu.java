package s;
import android.graphics.Bitmap; import android.opengl.*; import android.view.Surface; import java.nio.*;
// menggambar foto langsung ke Surface encoder: skala, bingkai hitam, dan konversi warna dikerjakan GPU
class Gpu {
 final EGLDisplay d;final EGLContext x;final EGLSurface s;final int w,h;int iw,ih;
 Gpu(Surface surface,int w,int h){
  this.w=w;this.h=h;d=EGL14.eglGetDisplay(0);int[] v=new int[2];EGL14.eglInitialize(d,v,0,v,1);
  EGLConfig[] c=new EGLConfig[1];int[] n=new int[1];
  EGL14.eglChooseConfig(d,new int[]{EGL14.EGL_RED_SIZE,8,EGL14.EGL_GREEN_SIZE,8,EGL14.EGL_BLUE_SIZE,8,EGL14.EGL_RENDERABLE_TYPE,4,0x3142,1,EGL14.EGL_NONE},0,c,0,1,n,0);
  x=EGL14.eglCreateContext(d,c[0],EGL14.EGL_NO_CONTEXT,new int[]{EGL14.EGL_CONTEXT_CLIENT_VERSION,2,EGL14.EGL_NONE},0);
  s=EGL14.eglCreateWindowSurface(d,c[0],surface,new int[]{EGL14.EGL_NONE},0);
  if(!EGL14.eglMakeCurrent(d,s,s,x))throw new RuntimeException("GPU setup failed");
  int p=GLES20.glCreateProgram();
  GLES20.glAttachShader(p,shader(GLES20.GL_VERTEX_SHADER,"attribute vec2 a;varying vec2 t;void main(){t=vec2(a.x,1.-a.y);gl_Position=vec4(a*2.-1.,0,1);}"));
  GLES20.glAttachShader(p,shader(GLES20.GL_FRAGMENT_SHADER,"precision mediump float;uniform sampler2D u;varying vec2 t;void main(){gl_FragColor=texture2D(u,t);}"));
  GLES20.glLinkProgram(p);GLES20.glUseProgram(p);
  FloatBuffer q=ByteBuffer.allocateDirect(32).order(ByteOrder.nativeOrder()).asFloatBuffer();q.put(new float[]{0,0,1,0,0,1,1,1});q.position(0);
  int a=GLES20.glGetAttribLocation(p,"a");GLES20.glEnableVertexAttribArray(a);GLES20.glVertexAttribPointer(a,2,GLES20.GL_FLOAT,false,0,q);
  int[] tex=new int[1];GLES20.glGenTextures(1,tex,0);GLES20.glBindTexture(GLES20.GL_TEXTURE_2D,tex[0]);
  GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D,GLES20.GL_TEXTURE_MIN_FILTER,GLES20.GL_LINEAR);GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D,GLES20.GL_TEXTURE_MAG_FILTER,GLES20.GL_LINEAR);
  GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D,GLES20.GL_TEXTURE_WRAP_S,GLES20.GL_CLAMP_TO_EDGE);GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D,GLES20.GL_TEXTURE_WRAP_T,GLES20.GL_CLAMP_TO_EDGE);
 }
 static int shader(int type,String src){int k=GLES20.glCreateShader(type);GLES20.glShaderSource(k,src);GLES20.glCompileShader(k);return k;}
 void upload(Bitmap b){
  Bitmap u=b.getConfig()==Bitmap.Config.ARGB_8888?b:b.copy(Bitmap.Config.ARGB_8888,false);if(u==null)throw new RuntimeException("Not enough memory for a frame");
  iw=u.getWidth();ih=u.getHeight();GLUtils.texImage2D(GLES20.GL_TEXTURE_2D,0,u,0);int e=GLES20.glGetError();if(u!=b)u.recycle();
  if(e!=0)throw new RuntimeException("GPU rejected a "+iw+"x"+ih+" photo (error "+e+")");
 }
 void draw(){
  GLES20.glViewport(0,0,w,h);GLES20.glClearColor(0,0,0,1);GLES20.glClear(GLES20.GL_COLOR_BUFFER_BIT);
  if(iw>0){float k=Math.min(w/(float)iw,h/(float)ih);int ow=Math.round(iw*k),oh=Math.round(ih*k);GLES20.glViewport((w-ow)/2,(h-oh)/2,ow,oh);GLES20.glDrawArrays(GLES20.GL_TRIANGLE_STRIP,0,4);}
 }
 void submit(long ns){EGLExt.eglPresentationTimeANDROID(d,s,ns);if(!EGL14.eglSwapBuffers(d,s))throw new RuntimeException("GPU could not send the frame to the encoder");}
 void release(){EGL14.eglMakeCurrent(d,EGL14.EGL_NO_SURFACE,EGL14.EGL_NO_SURFACE,EGL14.EGL_NO_CONTEXT);EGL14.eglDestroySurface(d,s);EGL14.eglDestroyContext(d,x);}
}
