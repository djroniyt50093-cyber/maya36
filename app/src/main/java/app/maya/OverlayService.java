package app.maya;

import android.app.Service;
import android.content.Intent;
import android.graphics.BlurMaskFilter;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.PixelFormat;
import android.graphics.RectF;
import android.os.Build;
import android.os.IBinder;
import android.view.Gravity;
import android.view.View;
import android.view.WindowManager;

public class OverlayService extends Service {
    private WindowManager wm;
    private View ring;

    @Override public void onCreate() {
        super.onCreate();
        wm = (WindowManager) getSystemService(WINDOW_SERVICE);
        ring = new View(this) {
            private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
            private final RectF r = new RectF();
            @Override protected void onDraw(Canvas cv) {
                float inset = Ui.dp(OverlayService.this, 6);
                r.set(inset, inset, getWidth() - inset, getHeight() - inset);
                p.setStyle(Paint.Style.STROKE);
                p.setStrokeWidth(Ui.dp(OverlayService.this, 4));
                p.setColor(Color.argb(200, 123, 155, 255));
                p.setMaskFilter(new BlurMaskFilter(Ui.dp(OverlayService.this, 14), BlurMaskFilter.Blur.OUTER));
                cv.drawRoundRect(r, Ui.dp(OverlayService.this, 22), Ui.dp(OverlayService.this, 22), p);
                p.setMaskFilter(null);
                p.setColor(Color.argb(230, 255, 107, 181));
                p.setStrokeWidth(Ui.dp(OverlayService.this, 2));
                cv.drawRoundRect(r, Ui.dp(OverlayService.this, 22), Ui.dp(OverlayService.this, 22), p);
            }
        };
        int type = Build.VERSION.SDK_INT >= Build.VERSION_CODES.O
                ? WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY : WindowManager.LayoutParams.TYPE_PHONE;
        WindowManager.LayoutParams lp = new WindowManager.LayoutParams(-1, -1, type,
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE | WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE
                        | WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN | WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
                PixelFormat.TRANSLUCENT);
        lp.gravity = Gravity.TOP | Gravity.START;
        wm.addView(ring, lp);
    }

    @Override public int onStartCommand(Intent i, int f, int s) { return START_NOT_STICKY; }

    @Override public void onDestroy() {
        try { if (ring != null && ring.isAttachedToWindow()) wm.removeView(ring); } catch (Exception e) { }
        super.onDestroy();
    }

    @Override public IBinder onBind(Intent i) { return null; }
}
