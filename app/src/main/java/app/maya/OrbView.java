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

public class OrbView extends View {
    static final int IDLE = 0, LISTEN = 1, SPEAK = 2, CONNECT = 3;
    private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF r = new RectF();
    private int mode = IDLE;
    private float level = 0f, rot = 0f, pulse = 0f;

    public OrbView(Context c) {
        super(c);
        ValueAnimator a = ValueAnimator.ofFloat(0f, 360f);
        a.setDuration(16000);
        a.setRepeatCount(ValueAnimator.INFINITE);
        a.setInterpolator(new LinearInterpolator());
        a.addUpdateListener(x -> { rot = (float) x.getAnimatedValue(); invalidate(); });
        a.start();
        ValueAnimator b = ValueAnimator.ofFloat(0f, 1f);
        b.setDuration(1600);
        b.setRepeatMode(ValueAnimator.REVERSE);
        b.setRepeatCount(ValueAnimator.INFINITE);
        b.addUpdateListener(x -> { pulse = (float) x.getAnimatedValue(); invalidate(); });
        b.start();
    }

    public void setMode(int m) { mode = m; invalidate(); }
    public void setLevel(float v) { level = v; invalidate(); }

    @Override protected void onDraw(Canvas cv) {
        float w = getWidth(), h = getHeight();
        float cx = w / 2f, cy = h / 2f, R = Math.min(w, h) / 2f * 0.94f;
        int c1, c2, c3;
        if (mode == SPEAK) { c1 = 0xFFFFE6F5; c2 = 0xFFFF6BB5; c3 = 0xFF5A1640; }
        else if (mode == LISTEN) { c1 = 0xFFE6FFFF; c2 = 0xFF3BE0FF; c3 = 0xFF0B4F7A; }
        else if (mode == CONNECT) { c1 = 0xFFEEF2FF; c2 = 0xFF9FB4FF; c3 = 0xFF2B3FA0; }
        else { c1 = 0xFFDDE7FF; c2 = 0xFF5B7BFF; c3 = 0xFF1E2F7A; }

        int glow = (c2 & 0x00FFFFFF) | 0x66000000;
        p.setStyle(Paint.Style.FILL);
        p.setShader(new RadialGradient(cx, cy, R, new int[]{glow, 0x00000000}, new float[]{0.45f, 1f}, Shader.TileMode.CLAMP));
        cv.drawCircle(cx, cy, R, p);
        p.setShader(null);

        p.setStyle(Paint.Style.STROKE);
        for (int i = 0; i < 4; i++) {
            float rr = R * (0.64f + 0.10f * i) * (1f + level * 0.08f * (i + 1) / 4f + pulse * 0.015f);
            r.set(cx - rr, cy - rr, cx + rr, cy + rr);
            float dir = (i % 2 == 0) ? 1f : -1f;
            float st = rot * dir * (1f + i * 0.3f);
            p.setStrokeWidth(i == 0 ? 3f : 2f);
            p.setColor(i % 2 == 0 ? c2 : 0xFF7B9BFF);
            p.setAlpha(i == 0 ? 230 : 130);
            cv.drawArc(r, st, 80 + i * 18, false, p);
            cv.drawArc(r, st + 180, 46, false, p);
        }

        p.setStyle(Paint.Style.FILL);
        float core = R * (0.40f + level * 0.10f + pulse * 0.02f);
        p.setShader(new RadialGradient(cx - core * 0.3f, cy - core * 0.35f, core * 1.5f,
                new int[]{c1, c2, c3}, null, Shader.TileMode.CLAMP));
        cv.drawCircle(cx, cy, core, p);
        p.setShader(null);
    }
}
