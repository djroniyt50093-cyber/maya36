package app.maya;

import android.animation.ValueAnimator;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RadialGradient;
import android.graphics.RectF;
import android.graphics.Shader;
import android.view.View;
import android.view.animation.LinearInterpolator;

public class RingView extends View {
    private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF r = new RectF();
    private float rot = 0f, level = 0f;

    public RingView(Context c) { super(c); }

    public void setLevel(float v) { level = v; invalidate(); }

    public void startSpin() {
        ValueAnimator a = ValueAnimator.ofFloat(0f, 360f);
        a.setDuration(14000);
        a.setRepeatCount(ValueAnimator.INFINITE);
        a.setInterpolator(new LinearInterpolator());
        a.addUpdateListener(x -> { rot = (float) x.getAnimatedValue(); invalidate(); });
        a.start();
    }

    @Override protected void onDraw(Canvas cv) {
        float w = getWidth(), h = getHeight();
        float cx = w / 2f, cy = h / 2f, R = Math.min(w, h) / 2f * 0.94f;

        p.setStyle(Paint.Style.FILL);
        p.setShader(new RadialGradient(cx, cy, R, new int[]{0x665B7BFF, 0x33FF6BB5, 0x00000000},
                new float[]{0.55f, 0.85f, 1f}, Shader.TileMode.CLAMP));
        cv.drawCircle(cx, cy, R, p);
        p.setShader(null);

        p.setStyle(Paint.Style.STROKE);
        for (int i = 0; i < 3; i++) {
            float rr = R * (0.58f + 0.13f * i) * (1f + level * 0.10f * (i + 1) / 3f);
            r.set(cx - rr, cy - rr, cx + rr, cy + rr);
            float dir = (i % 2 == 0) ? 1f : -1f;
            float start = rot * dir * (1f + i * 0.35f);
            p.setStrokeWidth(i == 0 ? 4f : 2.5f);
            p.setColor(i == 1 ? 0xFFFF6BB5 : 0xFF7B9BFF);
            p.setAlpha(i == 0 ? 255 : 170);
            cv.drawArc(r, start, 110, false, p);
            cv.drawArc(r, start + 180, 60, false, p);
        }

        p.setStyle(Paint.Style.FILL);
        float core = R * (0.40f + level * 0.07f);
        p.setShader(new RadialGradient(cx - core * 0.3f, cy - core * 0.3f, core * 1.4f,
                new int[]{0xFFF2F6FF, 0xFF7B9BFF, 0xFF2B3FA0}, null, Shader.TileMode.CLAMP));
        cv.drawCircle(cx, cy, core, p);
        p.setShader(null);
    }
}
