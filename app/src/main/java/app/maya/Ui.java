package app.maya;

import android.content.Context;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;

public final class Ui {
    static int dp(Context c, int v) { return Math.round(v * c.getResources().getDisplayMetrics().density); }

    static GradientDrawable glass(Context c, int radiusDp) {
        GradientDrawable g = new GradientDrawable(GradientDrawable.Orientation.TL_BR, new int[]{0x2EFFFFFF, 0x0AFFFFFF});
        g.setCornerRadius(dp(c, radiusDp));
        g.setStroke(dp(c, 1), 0x33FFFFFF);
        return g;
    }

    static GradientDrawable pill(Context c, int c1, int c2) {
        GradientDrawable g = new GradientDrawable(GradientDrawable.Orientation.LEFT_RIGHT, new int[]{c1, c2});
        g.setCornerRadius(dp(c, 30));
        return g;
    }

    static Button button(Context c, String text, int c1, int c2) {
        Button b = new Button(c);
        b.setText(text);
        b.setAllCaps(false);
        b.setTextColor(0xFFFFFFFF);
        b.setTextSize(16);
        b.setBackground(pill(c, c1, c2));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, dp(c, 54));
        lp.topMargin = dp(c, 12);
        b.setLayoutParams(lp);
        return b;
    }

    static TextView text(Context c, String t, int sp, int color, boolean bold) {
        TextView v = new TextView(c);
        v.setText(t);
        v.setTextSize(sp);
        v.setTextColor(color);
        if (bold) v.setTypeface(Typeface.DEFAULT_BOLD);
        return v;
    }

    static LinearLayout.LayoutParams topMargin(Context c, int dpTop) {
        LinearLayout.LayoutParams l = new LinearLayout.LayoutParams(-1, -2);
        l.topMargin = dp(c, dpTop);
        return l;
    }
}
