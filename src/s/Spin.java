package s;
import android.graphics.*; import android.graphics.drawable.Drawable; import android.os.SystemClock;
// ikon loading berputar
public class Spin extends Drawable {
 final Paint p=new Paint(1);
 Spin(int color,float width){p.setColor(color);p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(width);p.setStrokeCap(Paint.Cap.ROUND);}
 public void draw(Canvas c){RectF r=new RectF(getBounds());r.inset(p.getStrokeWidth(),p.getStrokeWidth());c.drawArc(r,SystemClock.uptimeMillis()%900*0.4f,270,false,p);invalidateSelf();}
 public void setAlpha(int a){p.setAlpha(a);} public void setColorFilter(ColorFilter f){p.setColorFilter(f);} public int getOpacity(){return PixelFormat.TRANSLUCENT;}
}
