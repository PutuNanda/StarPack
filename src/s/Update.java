package s;
import android.app.*; import android.content.*; import android.content.pm.PackageInstaller; import android.os.Build;
import java.io.*; import java.net.*; import org.json.JSONObject;
// update lewat GitHub: baca apps/version.json, unduh, cocokkan SHA-256, lalu minta Android memasang
public class Update {
 static final String BASE="https://raw.githubusercontent.com/PutuNanda/StarPack/main/apps/";
 static InputStream open(String file)throws IOException{HttpURLConnection c=(HttpURLConnection)new URL(BASE+file).openConnection();c.setConnectTimeout(10000);c.setReadTimeout(30000);c.setUseCaches(false);if(c.getResponseCode()!=200)throw new IOException("HTTP "+c.getResponseCode());return c.getInputStream();}
 static void check(final Main m,final boolean manual){
  new Thread(){public void run(){
   try{ByteArrayOutputStream o=new ByteArrayOutputStream();Main.copy(open("version.json?t="+System.currentTimeMillis()),o);final JSONObject v=new JSONObject(o.toString("UTF-8"));
    final boolean newer=v.getInt("versionCode")>m.getPackageManager().getPackageInfo(m.getPackageName(),0).versionCode;
    m.ui.post(new Runnable(){public void run(){
     if(!newer){if(manual)m.toast("You have the latest version");return;}
     if(Main.busy||m.isFinishing()){if(manual)m.toast("Finish the current task first");return;}
     new AlertDialog.Builder(m).setTitle("Update available").setMessage("Do you want to update to version "+v.optString("versionName")+"?").setPositiveButton("Update",new DialogInterface.OnClickListener(){public void onClick(DialogInterface d,int w){install(m,v);}}).setNegativeButton("Later",null).show();
    }});
   }catch(Exception e){if(manual)m.toast("Could not check for updates");}
  }}.start();
 }
 static void install(final Main m,final JSONObject v){
  m.work(new Main.Job(){public void run()throws Exception{
   String file=v.getString("file");if(!file.matches("[A-Za-z0-9._-]+\\.apk"))throw new IOException("Bad file name");
   m.say("Downloading update...");File apk=new File(m.getCacheDir(),"update.apk");
   String h=Main.hash(open(file),new FileOutputStream(apk));if(!h.equals(v.getString("sha256")))throw new IOException("Download is damaged, try again later");
   PackageInstaller pi=m.getPackageManager().getPackageInstaller();int id=pi.createSession(new PackageInstaller.SessionParams(PackageInstaller.SessionParams.MODE_FULL_INSTALL));
   PackageInstaller.Session s=pi.openSession(id);
   try{OutputStream o=s.openWrite("app",0,apk.length());Main.copy(new FileInputStream(apk),o);s.fsync(o);o.close();
    s.commit(PendingIntent.getActivity(m,id,new Intent(m,Main.class).setAction("update"),Build.VERSION.SDK_INT>=31?0x0A000000:0x08000000).getIntentSender());
   }finally{s.close();}
   m.say("Confirm the installation to finish");
  }});
 }
}
