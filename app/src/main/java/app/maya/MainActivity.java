package app.maya;

import android.Manifest;
import android.app.Activity;
import android.app.AlertDialog;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.pm.PackageManager;
import android.graphics.drawable.GradientDrawable;
import android.os.BatteryManager;
import android.app.ActivityManager;
import android.net.ConnectivityManager;
import android.net.Network;
import android.net.NetworkCapabilities;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.ScrollView;
import android.widget.Toast;

public class MainActivity extends Activity {
    static final StringBuilder LOG = new StringBuilder();
    static String lastLine = "";
    private OrbView orb;
    private Button talk;
    private TextView quote;
    private LinearLayout healthCard, statusCard;
    private boolean warned = false;

    private final GeminiLive.Ui sink = new GeminiLive.Ui() {
        @Override public void state(String s) {
            runOnUiThread(() -> {
                if (s.contains("ব্যর্থ") || s.contains("ত্রুটি") || s.contains("সময় শেষ") || s.contains("নেই") || s.contains("বন্ধ")) {
                    if (!warned) Toast.makeText(MainActivity.this, s, Toast.LENGTH_LONG).show();
                    warned = true;
                }
                if (s.equals("মায়া বলছে")) orb.setMode(OrbView.SPEAK);
                else if (s.equals("শুনছি")) orb.setMode(OrbView.LISTEN);
                else if (s.startsWith("সংযোগ") || s.contains("মডেল")) orb.setMode(OrbView.CONNECT);
                else orb.setMode(OrbView.IDLE);
                valueOf(statusCard).setText(running() ? (s.equals("মায়া বলছে") ? "বলছে" : s.equals("শুনছি") ? "শুনছে" : "সংযোগ") : "অফলাইন");
                updateTalk();
            });
        }
        @Override public void transcript(String role, String text) {
            if (text == null || text.isEmpty()) return;
            LOG.append(role.equals("u") ? "তুমি: " : "মায়া: ").append(text).append('\n');
            if (LOG.length() > 4000) LOG.delete(0, LOG.length() - 4000);
            if (role.equals("m")) {
                lastLine = (lastLine + text).trim();
                if (lastLine.length() > 160) lastLine = lastLine.substring(lastLine.length() - 160);
                runOnUiThread(() -> quote.setText(lastLine));
            }
        }
        @Override public void level(float v) { runOnUiThread(() -> orb.setLevel(v)); }
        @Override public void ended() { runOnUiThread(MainActivity.this::updateTalk); }
    };

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        FrameLayout bg = new FrameLayout(this);
        bg.setBackground(new GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM,
                new int[]{0xFF0A1A36, 0xFF060C1C, 0xFF03050D}));

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(Ui.dp(this, 18), Ui.dp(this, 34), Ui.dp(this, 18), Ui.dp(this, 22));
        ScrollView scroll = new ScrollView(this);
        scroll.setFillViewport(true);
        scroll.setClipToPadding(false);
        scroll.addView(root);
        bg.addView(scroll, new FrameLayout.LayoutParams(-1, -1));

        // উপরের দুটো কার্ড (রেফারেন্সের মতো)
        LinearLayout top = new LinearLayout(this);
        top.setOrientation(LinearLayout.HORIZONTAL);
        top.setGravity(Gravity.CENTER_VERTICAL);
        healthCard = card("ব্যাটারি", batteryText(), 0xFF7FD8FF);
        statusCard = card("স্ট্যাটাস", "অফলাইন", 0xFF3DFF9A);
        top.addView(healthCard, new LinearLayout.LayoutParams(0, -2, 1f));
        View gap = new View(this);
        top.addView(gap, new LinearLayout.LayoutParams(Ui.dp(this, 12), 1));
        top.addView(statusCard, new LinearLayout.LayoutParams(0, -2, 1f));
        root.addView(top);

        // মাঝখানের অর্ব (টাচ করলে কথা শুরু/বন্ধ)
        FrameLayout center = new FrameLayout(this);
        orb = new OrbView(this);
        orb.setOnClickListener(v -> toggleTalk());
        center.addView(orb, new FrameLayout.LayoutParams(Ui.dp(this, 252), Ui.dp(this, 252), Gravity.CENTER));
        root.addView(center, new LinearLayout.LayoutParams(-1, Ui.dp(this, 264)));

        // মায়ার সর্বশেষ কথা (রেফারেন্সের মেসেজ বার)
        LinearLayout bar = new LinearLayout(this);
        bar.setOrientation(LinearLayout.HORIZONTAL);
        bar.setGravity(Gravity.CENTER_VERTICAL);
        bar.setBackground(Ui.glass(this, 22));
        bar.setPadding(Ui.dp(this, 16), Ui.dp(this, 14), Ui.dp(this, 16), Ui.dp(this, 14));
        TextView wave = Ui.text(this, "〰", 18, 0xFF7FD8FF, true);
        bar.addView(wave);
        quote = Ui.text(this, lastLine.isEmpty() ? "কথা বলো, আমি শুনছি…" : lastLine, 15, 0xFFDCE6FF, false);
        quote.setPadding(Ui.dp(this, 12), 0, 0, 0);
        bar.addView(quote, new LinearLayout.LayoutParams(0, -2, 1f));
        root.addView(bar, Ui.topMargin(this, 6));

        // Today's briefing: honest empty states until calendar/mail/task integrations exist.
        root.addView(sectionTitle("▦  TODAY'S BRIEFING"), Ui.topMargin(this, 14));
        LinearLayout briefing = new LinearLayout(this);
        briefing.setOrientation(LinearLayout.HORIZONTAL);
        briefing.setBackground(Ui.glass(this, 20));
        briefing.setPadding(Ui.dp(this, 8), Ui.dp(this, 14), Ui.dp(this, 8), Ui.dp(this, 14));
        briefing.addView(briefItem("▣", "0", "MEETINGS", "No calendar link"), new LinearLayout.LayoutParams(0, -2, 1));
        briefing.addView(briefItem("✉", "0", "EMAILS", "Not connected"), new LinearLayout.LayoutParams(0, -2, 1));
        briefing.addView(briefItem("✓", "0", "TASKS", "No tasks yet"), new LinearLayout.LayoutParams(0, -2, 1));
        briefing.addView(briefItem("♧", "0", "REMINDERS", "None upcoming"), new LinearLayout.LayoutParams(0, -2, 1));
        root.addView(briefing, Ui.topMargin(this, 7));

        // Live device information; unavailable metrics are explicitly shown as unavailable.
        root.addView(sectionTitle("⌁  LIVE INTELLIGENCE"), Ui.topMargin(this, 14));
        LinearLayout intel = new LinearLayout(this);
        intel.setOrientation(LinearLayout.HORIZONTAL);
        intel.setBackground(Ui.glass(this, 20));
        intel.setPadding(Ui.dp(this, 10), Ui.dp(this, 12), Ui.dp(this, 10), Ui.dp(this, 12));
        intel.addView(intelItem("MEMORY", memoryText()), new LinearLayout.LayoutParams(0, -2, 1));
        intel.addView(intelItem("NETWORK", networkText()), new LinearLayout.LayoutParams(0, -2, 1));
        intel.addView(intelItem("BATTERY", batteryText()), new LinearLayout.LayoutParams(0, -2, 1));
        intel.addView(intelItem("CPU / TEMP", "—"), new LinearLayout.LayoutParams(0, -2, 1));
        root.addView(intel, Ui.topMargin(this, 7));

        // নিচের ডক (রেফারেন্সের মতো, লেবেলসহ)
        LinearLayout dock = new LinearLayout(this);
        dock.setOrientation(LinearLayout.HORIZONTAL);
        dock.setGravity(Gravity.CENTER);
        dock.setBackground(Ui.glass(this, 34));
        dock.setPadding(Ui.dp(this, 8), Ui.dp(this, 10), Ui.dp(this, 8), Ui.dp(this, 10));
        dock.addView(dockItem("◉", "কমান্ড", v -> { }));
        dock.addView(dockItem("💬", "চ্যাট", v -> showChat()));
        LinearLayout talkBox = new LinearLayout(this);
        talkBox.setOrientation(LinearLayout.VERTICAL);
        talkBox.setGravity(Gravity.CENTER);
        talk = new Button(this);
        talk.setAllCaps(false);
        talk.setTextColor(0xFFFFFFFF);
        talk.setTextSize(24);
        talk.setOnClickListener(v -> toggleTalk());
        talkBox.addView(talk, new LinearLayout.LayoutParams(Ui.dp(this, 70), Ui.dp(this, 70)));
        talkBox.addView(Ui.text(this, "কথা বলো", 10, 0xFFAAB6E0, false));
        dock.addView(talkBox, new LinearLayout.LayoutParams(Ui.dp(this, 82), -2));
        dock.addView(dockItem("▦", "সেটিং", v -> startActivity(new Intent(this, SettingsActivity.class))));
        dock.addView(dockItem("☺", "প্রোফাইল", v -> startActivity(new Intent(this, SettingsActivity.class))));
        root.addView(dock, Ui.topMargin(this, 10));

        setContentView(bg);
        orb.setMode(OrbView.IDLE);
        updateTalk();
    }

    private TextView valueOf(LinearLayout c) { return (TextView) c.findViewWithTag("value"); }

    private LinearLayout card(String label, String value, int valueColor) {
        LinearLayout c = new LinearLayout(this);
        c.setOrientation(LinearLayout.VERTICAL);
        c.setBackground(Ui.glass(this, 20));
        c.setPadding(Ui.dp(this, 14), Ui.dp(this, 12), Ui.dp(this, 14), Ui.dp(this, 12));
        c.addView(Ui.text(this, label, 11, 0xFF9FB4FF, false));
        TextView v = Ui.text(this, value, 20, valueColor, true);
        v.setTag("value");
        c.addView(v);
        return c;
    }

    private TextView sectionTitle(String text) {
        TextView v = Ui.text(this, text, 12, 0xFF9FB4FF, true);
        v.setLetterSpacing(0.04f);
        return v;
    }

    private LinearLayout briefItem(String symbol, String count, String label, String note) {
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setGravity(Gravity.CENTER);
        box.addView(Ui.text(this, symbol, 20, 0xFF65D8FF, true));
        TextView number = Ui.text(this, count, 21, 0xFFFFFFFF, true);
        number.setPadding(0, Ui.dp(this, 5), 0, 0);
        box.addView(number);
        TextView name = Ui.text(this, label, 9, 0xFFDCE6FF, true);
        name.setGravity(Gravity.CENTER);
        box.addView(name);
        TextView desc = Ui.text(this, note, 8, 0xFF8796B8, false);
        desc.setGravity(Gravity.CENTER);
        box.addView(desc);
        return box;
    }

    private LinearLayout intelItem(String label, String value) {
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(Ui.dp(this, 4), 0, Ui.dp(this, 4), 0);
        TextView a = Ui.text(this, label, 8, 0xFF8EA4D8, true);
        box.addView(a);
        TextView b = Ui.text(this, value, 14, 0xFFFFFFFF, true);
        b.setPadding(0, Ui.dp(this, 7), 0, 0);
        box.addView(b);
        return box;
    }

    private String memoryText() {
        try {
            ActivityManager am = (ActivityManager) getSystemService(ACTIVITY_SERVICE);
            ActivityManager.MemoryInfo mi = new ActivityManager.MemoryInfo();
            am.getMemoryInfo(mi);
            long used = mi.totalMem - mi.availMem;
            return String.format(java.util.Locale.US, "%.0f%%", used * 100.0 / Math.max(1L, mi.totalMem));
        } catch (Exception e) { return "—"; }
    }

    private String networkText() {
        try {
            ConnectivityManager cm = (ConnectivityManager) getSystemService(CONNECTIVITY_SERVICE);
            Network n = cm.getActiveNetwork();
            NetworkCapabilities caps = n == null ? null : cm.getNetworkCapabilities(n);
            if (caps == null) return "OFFLINE";
            if (caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI)) return "WI-FI";
            if (caps.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR)) return "MOBILE";
            return "ONLINE";
        } catch (Exception e) { return "—"; }
    }

    private LinearLayout dockItem(String sym, String label, View.OnClickListener l) {
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setGravity(Gravity.CENTER);
        box.setOnClickListener(l);
        box.setClickable(true);
        TextView s = Ui.text(this, sym, 20, 0xFFE6EEFF, false);
        s.setGravity(Gravity.CENTER);
        box.addView(s);
        TextView t = Ui.text(this, label, 10, 0xFFAAB6E0, false);
        t.setGravity(Gravity.CENTER);
        box.addView(t);
        box.setLayoutParams(new LinearLayout.LayoutParams(0, -2, 1f));
        return box;
    }

    private String batteryText() {
        Intent i = registerReceiver(null, new IntentFilter(Intent.ACTION_BATTERY_CHANGED));
        if (i == null) return "--";
        int lvl = i.getIntExtra(BatteryManager.EXTRA_LEVEL, -1), scale = i.getIntExtra(BatteryManager.EXTRA_SCALE, 100);
        return (lvl * 100 / Math.max(1, scale)) + "%";
    }

    @Override protected void onResume() {
        super.onResume();
        MayaService.sink = sink;
        if (Prefs.wake(this)) startService(new Intent(this, MayaService.class));
        valueOf(healthCard).setText(batteryText());
        updateTalk();
    }

    @Override protected void onPause() {
        super.onPause();
        MayaService.sink = null;
    }

    private boolean running() { return MayaService.live != null && MayaService.live.isRunning(); }

    private void toggleTalk() {
        if (running()) { MayaService.stopSession(this); return; }
        if (checkSelfPermission(Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED || !Prefs.hasKey(this)) {
            startActivity(new Intent(this, OnboardActivity.class));
            return;
        }
        warned = false;
        MayaService.startSession(this, Prefs.name(this) + " এসেছে। ছোট করে স্বাগত জানিয়ে জিজ্ঞেস করো কী লাগবে।");
        updateTalk();
    }

    private void updateTalk() {
        boolean on = running();
        talk.setText(on ? "■" : "〰");
        talk.setBackground(on ? Ui.pill(this, 0xFFE5484D, 0xFFFF8A65) : Ui.pill(this, 0xFF5B7BFF, 0xFFFF6BB5));
        if (!on) {
            orb.setMode(OrbView.IDLE);
            valueOf(statusCard).setText("অফলাইন");
        }
        valueOf(statusCard).setText(on ? "LIVE" : "OFFLINE");
    }

    private void showChat() {
        String txt = LOG.length() == 0 ? "এখনো কোনো কথা হয়নি" : LOG.toString();
        new AlertDialog.Builder(this).setMessage(txt).setPositiveButton("বন্ধ", null).show();
    }
}
