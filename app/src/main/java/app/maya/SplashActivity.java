package app.maya;

import android.app.Activity;
import android.content.Intent;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.Gravity;
import android.widget.FrameLayout;
import android.widget.TextView;

public class SplashActivity extends Activity {
    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        FrameLayout f = new FrameLayout(this);
        f.setBackgroundColor(0xFF050914);
        RingView rv = new RingView(this);
        rv.startSpin();
        f.addView(rv, new FrameLayout.LayoutParams(Ui.dp(this, 260), Ui.dp(this, 260), Gravity.CENTER));
        TextView t = Ui.text(this, "M A Y A", 18, 0xFFCFE0FF, true);
        t.setGravity(Gravity.CENTER);
        FrameLayout.LayoutParams tl = new FrameLayout.LayoutParams(-2, -2, Gravity.CENTER_HORIZONTAL | Gravity.BOTTOM);
        tl.bottomMargin = Ui.dp(this, 120);
        f.addView(t, tl);
        setContentView(f);

        new Handler(Looper.getMainLooper()).postDelayed(() -> {
            Class<?> next = (Prefs.hasKey(this) && Prefs.onboarded(this)) ? MainActivity.class : OnboardActivity.class;
            startActivity(new Intent(this, next));
            finish();
        }, 2600);
    }
}
