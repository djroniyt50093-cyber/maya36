package app.maya;

import android.Manifest;
import android.app.Activity;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.os.PowerManager;
import android.provider.Settings;
import android.text.InputType;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;
import android.speech.tts.TextToSpeech;
import java.util.Locale;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.ArrayList;

public class OnboardActivity extends Activity {
    private static final int REQ = 7;
    private static final Handler MAIN = new Handler(Looper.getMainLooper());
    private TextToSpeech setupTts;
    private boolean ttsReady = false;

    // ধাপ ১: মাইক ও লোকেশন | ধাপ ২: ক্যামেরা, কন্টাক্ট, গ্যালারি, নোটিফিকেশন, কল | ধাপ ৩: ওভারলে, ব্রাইটনেস, স্ক্রিন অ্যাক্সেস, ব্যাটারি
    private static final String[][][] RUNTIME = {
        {{"android.permission.RECORD_AUDIO", "🎙 মাইক্রোফোন", "তোমার কথা শুনতে"},
         {"android.permission.ACCESS_FINE_LOCATION", "📍 লোকেশন", "আবহাওয়া আর কাছের তথ্য বলতে"}},
        {{"android.permission.CAMERA", "📷 ক্যামেরা", "ছবি তুলতে ও ক্যামেরা খুলতে"},
         {"android.permission.READ_CONTACTS", "👥 কন্টাক্ট", "নাম বললেই মেসেজ বা কল করতে"},
         {"android.permission.READ_MEDIA_IMAGES", "🖼 গ্যালারি", "ছবি দেখাতে"},
         {"android.permission.READ_EXTERNAL_STORAGE", "🖼 ফাইল (পুরনো Android)", "ছবি দেখাতে"},
         {"android.permission.POST_NOTIFICATIONS", "🔔 নোটিফিকেশন", "WhatsApp মেসেজ পড়ে শোনাতে"},
         {"android.permission.CALL_PHONE", "📞 কল", "নাম বললেই কল করতে"}},
        {}
    };
    private static final String[][][] SPECIAL = {
        {}, {},
        {{"overlay", "✨ উপরে রিং লাইট", "কথা বলার সময় স্ক্রিনের চারপাশে আলো জ্বলবে"},
         {"write", "☀ ব্রাইটনেস কন্ট্রোল", "স্ক্রিনের আলো ঠিক করতে"},
         {"a11y", "👁 স্ক্রিন অ্যাক্সেস", "স্ক্রল, ক্লিক, টাইপ আর স্ক্রিন পড়তে"},
         {"battery", "🔋 ব্যাটারি Unrestricted", "স্ক্রিন বন্ধ থাকলেও জেগে থাকতে"}}
    };
    private static final String[] SAY = {
        "",
        "এখন মাইক্রোফোনের অনুমতি চাইব, যাতে তোমার কথা শুনতে পারি। লোকেশন চাইলে সেটি আলাদা করে কেন দরকার তা বুঝিয়ে বলবে।",
        "এবার ঐচ্ছিক ক্যামেরা, কন্টাক্ট, ছবি, নোটিফিকেশন ও কলের অনুমতি দেখাব। প্রতিটি ফিচার চালু করতে চাইলে তার কারণ বুঝিয়ে বলবে; অপ্রয়োজনীয় অনুমতি চাইবে না।",
        "শেষ ধাপে ফ্লোটিং রিং, ব্রাইটনেস এবং Accessibility-এর মতো বিশেষ অনুমতি আছে। এগুলো ঐচ্ছিক; প্রতিটির ক্ষমতা ও গোপনীয়তার প্রভাব বুঝিয়ে তারপর সেটিংস খুলবে।"
    };
    private static final String[] STAGE_TITLE = {"", "প্রথম ধাপ", "দ্বিতীয় ধাপ", "তৃতীয় ধাপ", "শেষ ধাপ"};

    private LinearLayout root;
    private TextView status;
    private EditText input;
    private int stage = 0;
    private int specialIdx = 0;
    private boolean waitingSpecial = false;
    private int spokenStage = 0;
    private ArrayList<String[]> pendingSpecial = new ArrayList<>();

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        FrameLayout bg = new FrameLayout(this);
        bg.setBackgroundColor(0xFF050914);
        ScrollView sv = new ScrollView(this);
        root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(Ui.dp(this, 22), Ui.dp(this, 50), Ui.dp(this, 22), Ui.dp(this, 40));
        sv.addView(root);
        bg.addView(sv);
        setContentView(bg);
        setupTts = new TextToSpeech(this, result -> {
            if (result == TextToSpeech.SUCCESS) {
                int language = setupTts.setLanguage(new Locale("bn", "BD"));
                ttsReady = language != TextToSpeech.LANG_MISSING_DATA && language != TextToSpeech.LANG_NOT_SUPPORTED;
            }
        });
        if (Prefs.hasKey(this)) { stage = 1; render(); } else renderKey();
    }

    private void renderKey() {
        root.removeAllViews();
        root.addView(centerText("Maya", 36, 0xFFFFFFFF, true));
        TextView s = centerText("তোমার Gemini API Key দাও", 15, 0xFF9FB4FF, false);
        s.setPadding(0, Ui.dp(this, 8), 0, Ui.dp(this, 24));
        root.addView(s);
        Button get = Ui.button(this, "🔑  Get Key", 0xFF1E2A5C, 0xFF2B3FA0);
        get.setOnClickListener(v -> startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse("https://aistudio.google.com/apikey"))));
        root.addView(get);
        input = new EditText(this);
        input.setHint("AIza…");
        input.setHintTextColor(0xFF6B7AA8);
        input.setTextColor(0xFFFFFFFF);
        input.setSingleLine(true);
        input.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_VISIBLE_PASSWORD);
        input.setBackground(Ui.glass(this, 16));
        input.setPadding(Ui.dp(this, 16), Ui.dp(this, 16), Ui.dp(this, 16), Ui.dp(this, 16));
        root.addView(input, Ui.topMargin(this, 20));
        Button paste = Ui.button(this, "📋  Paste", 0xFF1E2A5C, 0xFF1E2A5C);
        paste.setOnClickListener(v -> {
            ClipboardManager cm = (ClipboardManager) getSystemService(Context.CLIPBOARD_SERVICE);
            if (cm != null && cm.hasPrimaryClip()) {
                ClipData d = cm.getPrimaryClip();
                if (d != null && d.getItemCount() > 0) input.setText(d.getItemAt(0).coerceToText(this).toString().trim());
            }
        });
        root.addView(paste);
        Button save = Ui.button(this, "💾  Save & Check", 0xFF5B7BFF, 0xFFFF6BB5);
        save.setOnClickListener(v -> checkKey());
        root.addView(save);
        status = centerText("", 14, 0xFFFFB3D9, false);
        status.setPadding(0, Ui.dp(this, 18), 0, 0);
        root.addView(status);
    }

    private void speakSetup(String message) {
        if (setupTts != null && ttsReady) {
            setupTts.speak(message, TextToSpeech.QUEUE_FLUSH, null, "maya_setup_" + System.currentTimeMillis());
        }
    }

    private TextView centerText(String t, int sp, int color, boolean bold) {
        TextView v = Ui.text(this, t, sp, color, bold);
        v.setGravity(Gravity.CENTER);
        return v;
    }

    private void checkKey() {
        final String k = input.getText().toString().trim();
        if (k.length() < 20) { status.setText("চাবিটা ছোট মনে হচ্ছে"); return; }
        status.setText("চেক করছি…");
        new Thread(() -> {
            boolean ok = false;
            String msg = "";
            try {
                URL u = new URL("https://generativelanguage.googleapis.com/v1beta/models?pageSize=1&key=" + Uri.encode(k));
                HttpURLConnection c = (HttpURLConnection) u.openConnection();
                c.setConnectTimeout(10000);
                c.setReadTimeout(10000);
                int code = c.getResponseCode();
                ok = code == 200;
                if (!ok) msg = "চাবি ঠিক নেই বা বাতিল (HTTP " + code + ")";
                c.disconnect();
            } catch (Exception e) {
                msg = "নেট সমস্যা: " + e.getMessage();
            }
            final boolean fOk = ok;
            final String fMsg = msg;
            MAIN.post(() -> {
                if (fOk) {
                    if (!Prefs.saveKey(this, k)) {
                        status.setText("✗ API Key নিরাপদভাবে সংরক্ষণ করা যায়নি। আবার চেষ্টা করো।");
                        return;
                    }
                    input.setText(""); // Keep the secret out of the visible field after saving.
                    status.setText("✓ API Key যাচাই হয়েছে। মায়ার সঙ্গে সংযোগ তৈরি করছি…");
                    speakSetup("দারুণ! তোমার API সেটআপ সম্পন্ন হয়েছে। এবার মাইক্রোফোনসহ দরকারি অনুমতিগুলো একে একে নেব, যাতে তুমি আমার সঙ্গে কথা বলতে পারো।");
                    MAIN.postDelayed(() -> { stage = 1; render(); }, 2200);
                } else {
                    status.setText("✗ " + fMsg);
                }
            });
        }).start();
    }

    private void render() {
        root.removeAllViews();
        if (stage >= 4) { finishOnboarding(); return; }
        if (stage == 0) { renderKey(); return; }
        root.addView(centerText("অনুমতি", 28, 0xFFFFFFFF, true));
        TextView sub = centerText(STAGE_TITLE[stage] + " · ধাপ " + stage + " / 3", 13, 0xFF7FA3FF, false);
        sub.setPadding(0, Ui.dp(this, 4), 0, Ui.dp(this, 18));
        root.addView(sub);
        if (stage != spokenStage && !SAY[stage].isEmpty()) {
            speakSetup(SAY[stage]);
            spokenStage = stage;
        }
        int delay = 0;
        for (String[] p : RUNTIME[stage - 1]) {
            View row = row(p[1], p[2], hasRuntime(p[0]), () -> {
                speakSetup(p[2] + "। অনুমতি দিতে চাইলে এখন Android-এর অনুমতি চালু করো।");
                MAIN.postDelayed(() -> askRuntime(new String[]{p[0]}), 900);
            });
            fadeIn(row, delay);
            root.addView(row);
            delay += 120;
        }
        for (String[] s : SPECIAL[stage - 1]) {
            View row = row(s[1], s[2], hasSpecial(s[0]), () -> {
                speakSetup(s[2] + "। এটি ঐচ্ছিক অনুমতি। চালু করতে চাইলে পরের সেটিংসে যাও।");
                MAIN.postDelayed(() -> startActivity(specialIntent(s[0])), 1100);
            });
            fadeIn(row, delay);
            root.addView(row);
            delay += 120;
        }
        Button all = Ui.button(this, "✅  এই ধাপের সব অনুমতি দাও", 0xFF5B7BFF, 0xFFFF6BB5);
        all.setOnClickListener(v -> {
            speakSetup("এই ধাপের অনুমতিগুলো একে একে দেখাব। যেগুলো দরকার নেই সেগুলো বাদ দিতে পারো।");
            MAIN.postDelayed(this::askStage, 850);
        });
        root.addView(all);
        boolean last = stage == 3;
        Button next = Ui.button(this, last ? "শুরু করো ➜" : "নেক্সট ➜", 0xFF1E2A5C, 0xFF2B3FA0);
        next.setOnClickListener(v -> { stage++; render(); });
        root.addView(next);
    }

    private void fadeIn(View v, int delay) {
        v.setAlpha(0f);
        v.animate().alpha(1f).setStartDelay(delay).setDuration(420).start();
    }

    private View row(String title, String sub, boolean done, Runnable onTap) {
        LinearLayout r = new LinearLayout(this);
        r.setOrientation(LinearLayout.VERTICAL);
        r.setBackground(Ui.glass(this, 18));
        r.setPadding(Ui.dp(this, 18), Ui.dp(this, 14), Ui.dp(this, 18), Ui.dp(this, 14));
        TextView a = Ui.text(this, (done ? "✅  " : "⬜  ") + title, 16, 0xFFFFFFFF, true);
        r.addView(a);
        if (!sub.isEmpty()) r.addView(Ui.text(this, sub, 13, 0xFFAAB6E0, false));
        r.setOnClickListener(v -> onTap.run());
        r.setClickable(true);
        r.setLayoutParams(Ui.topMargin(this, 10));
        return r;
    }

    private boolean hasRuntime(String p) {
        return checkSelfPermission(p) == PackageManager.PERMISSION_GRANTED;
    }

    private boolean hasSpecial(String k) {
        switch (k) {
            case "overlay": return Settings.canDrawOverlays(this);
            case "write": return Settings.System.canWrite(this);
            case "a11y": return MayaAccess.I != null;
            case "battery": return ((PowerManager) getSystemService(Context.POWER_SERVICE)).isIgnoringBatteryOptimizations(getPackageName());
            default: return false;
        }
    }

    private void askRuntime(String[] perms) {
        ArrayList<String> need = new ArrayList<>();
        for (String p : perms) if (!hasRuntime(p)) need.add(p);
        if (need.isEmpty()) return;
        requestPermissions(need.toArray(new String[0]), REQ);
    }

    private void askStage() {
        ArrayList<String> need = new ArrayList<>();
        for (String[] p : RUNTIME[stage - 1]) if (!hasRuntime(p[0])) need.add(p[0]);
        pendingSpecial.clear();
        for (String[] s : SPECIAL[stage - 1]) if (!hasSpecial(s[0])) pendingSpecial.add(s);
        if (!need.isEmpty()) {
            requestPermissions(need.toArray(new String[0]), REQ);
        } else {
            openNextSpecial();
        }
    }

    @Override public void onRequestPermissionsResult(int code, String[] perms, int[] results) {
        super.onRequestPermissionsResult(code, perms, results);
        if (code != REQ) return;
        if (pendingSpecial.isEmpty()) {
            render();
        } else {
            openNextSpecial();
        }
    }

    private void openNextSpecial() {
        if (pendingSpecial.isEmpty()) { render(); return; }
        String[] s = pendingSpecial.remove(0);
        speakSetup(s[2] + "। এটি ঐচ্ছিক বিশেষ অনুমতি। চালু করতে চাইলে Android সেটিংসে অনুমতি দাও, তারপর Maya-তে ফিরে এসো।");
        Toast.makeText(this, s[1] + " — চালু করে ফিরে এসো", Toast.LENGTH_LONG).show();
        waitingSpecial = true;
        MAIN.postDelayed(() -> startActivity(specialIntent(s[0])), 1100);
    }

    private Intent specialIntent(String k) {
        switch (k) {
            case "overlay": return new Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:" + getPackageName()));
            case "write": return new Intent(Settings.ACTION_MANAGE_WRITE_SETTINGS, Uri.parse("package:" + getPackageName()));
            case "a11y": return new Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS);
            default: return new Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS, Uri.parse("package:" + getPackageName()));
        }
    }

    @Override protected void onDestroy() {
        if (setupTts != null) {
            setupTts.stop();
            setupTts.shutdown();
            setupTts = null;
        }
        super.onDestroy();
    }

    @Override protected void onResume() {
        super.onResume();
        if (waitingSpecial) {
            waitingSpecial = false;
            MAIN.postDelayed(this::openNextSpecialOrRender, 700);
        }
    }

    private void openNextSpecialOrRender() {
        if (pendingSpecial.isEmpty()) render(); else openNextSpecial();
    }

    private void finishOnboarding() {
        Prefs.p(this).edit().putBoolean("onboarded", true).apply();
        startActivity(new Intent(this, MainActivity.class));
        finish();
    }
}
