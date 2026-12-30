package s;
import android.app.*; import android.content.*; import android.os.*;
// layanan latar depan: menjaga proses tetap hidup selama pekerjaan berat
public class Bg extends Service {
 static Bg self;static String text="Working...";static long last;PowerManager.WakeLock lock;
 public IBinder onBind(Intent i){return null;}
 Notification note(String s,boolean ongoing){
  try{Notification.Builder b;
   if(Build.VERSION.SDK_INT>=26){Class<?> c=Class.forName("android.app.NotificationChannel");
    Object ch=c.getConstructor(String.class,CharSequence.class,int.class).newInstance("work","Background work",2);
    NotificationManager.class.getMethod("createNotificationChannel",c).invoke(getSystemService(NOTIFICATION_SERVICE),ch);
    b=Notification.Builder.class.getConstructor(Context.class,String.class).newInstance(this,"work");
   }else b=new Notification.Builder(this);
   return b.setSmallIcon(getResources().getIdentifier("ic_download","drawable",getPackageName())).setContentTitle("StarPack").setContentText(s).setOngoing(ongoing).setOnlyAlertOnce(true)
    .setContentIntent(PendingIntent.getActivity(this,0,new Intent(this,Main.class).addFlags(0x20000000),0x04000000)).build();
  }catch(Exception e){throw new RuntimeException(e);}
 }
 public int onStartCommand(Intent i,int f,int id){
  self=this;startForeground(1,note(text,true));
  if(lock==null){lock=((PowerManager)getSystemService(POWER_SERVICE)).newWakeLock(1,"starpack:work");lock.acquire();}
  if(!Main.busy)stopSelf();
  return START_NOT_STICKY;
 }
 static void update(String s){text=s;Bg b=self;long now=SystemClock.uptimeMillis();if(b==null||now-last<700)return;last=now;((NotificationManager)b.getSystemService(NOTIFICATION_SERVICE)).notify(1,b.note(s,true));}
 static void finish(Context c){Bg b=self;if(b!=null){Notification n=b.note(text,false);b.stopForeground(true);((NotificationManager)b.getSystemService(NOTIFICATION_SERVICE)).notify(2,n);}c.stopService(new Intent(c,Bg.class));}
 public void onDestroy(){self=null;if(lock!=null&&lock.isHeld())lock.release();}
}
