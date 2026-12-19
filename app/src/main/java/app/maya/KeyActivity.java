package app.maya;

import android.app.Activity;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.Intent;
import android.graphics.Color;
import android.graphics.Typeface;
import android.net.Uri;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.speech.tts.TextToSpeech;
import android.text.InputType;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.Locale;

public class KeyActivity extends Activity {
    private TextView status;
    private EditText input;
    private TextToSpeech tts;
    private boolean ttsReady = false;
    private final Handler ui = new Handler(Looper.getMainLooper());

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        tts = new TextToSpeech(this, s -> {
            if (s == TextToSpeech.SUCCESS) {
                int r = tts.setLanguage(new Locale("bn", "BD"));
                if (r == TextToSpeech.LANG_MISSING_DATA || r == TextToSpeech.LANG_NOT_SUPPORTED) tts.setLanguage(Locale.US);
                tts.setPitch(1.1f);
                tts.setSpeechRate(0.95f);
                ttsReady = true;
                say("হ্যালো রনি, আমি মায়া। প্রথমে আমার চাবিটা দাও, তাহলে আমার ব্রেন চালু হবে।");
            }
        });

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(0xFF050914);
        root.setPadding(56, 120, 56, 56);
        root.setGravity(Gravity.CENTER_HORIZONTAL);

        TextView title = text("Maya", 34, 0xFFFFFFFF, true);
        title.setLetterSpacing(0.2f);
        root.addView(title);

        TextView sub = text("তোমার Gemini API Key দাও", 16, 0xFF9FB4FF, false);
        sub.setPadding(0, 12, 0, 40);
        root.addView(sub);

        Button getKey = button("🔑  Get Key (Google AI Studio)", 0xFF1E2A5C);
        getKey.setOnClickListener(v -> startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse("https://aistudio.google.com/apikey"))));
        root.addView(getKey);

        input = new EditText(this);
        input.setHint("AIza…");
        input.setHintTextColor(0xFF6B7AA8);
        input.setTextColor(0xFFFFFFFF);
        input.setSingleLine(true);
        input.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_VISIBLE_PASSWORD);
        input.setBackgroundColor(0xFF0C1430);
        input.setPadding(36, 36, 36, 36);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        lp.setMargins(0, 28, 0, 12);
        root.addView(input, lp);

        Button paste = button("📋  Paste", 0xFF1E2A5C);
        paste.setOnClickListener(v -> {
            ClipboardManager cm = (ClipboardManager) getSystemService(Context.CLIPBOARD_SERVICE);
            if (cm != null && cm.hasPrimaryClip()) {
                ClipData d = cm.getPrimaryClip();
                if (d != null && d.getItemCount() > 0) input.setText(d.getItemAt(0).coerceToText(this).toString().trim());
            }
        });
        root.addView(paste);

        Button save = button("💾  Save & Check", 0xFF5B7BFF);
        save.setOnClickListener(v -> checkAndSave());
        root.addView(save);

        status = text("", 15, 0xFFFFB3D9, false);
        status.setPadding(0, 28, 0, 0);
        root.addView(status);

        ScrollView sv = new ScrollView(this);
        sv.setBackgroundColor(0xFF050914);
        sv.addView(root);
        setContentView(sv);
    }

    private TextView text(String t, int size, int color, boolean bold) {
        TextView v = new TextView(this);
        v.setText(t);
        v.setTextSize(size);
        v.setTextColor(color);
        v.setGravity(Gravity.CENTER_HORIZONTAL);
        if (bold) v.setTypeface(Typeface.DEFAULT_BOLD);
        return v;
    }

    private Button button(String t, int color) {
        Button b = new Button(this);
        b.setText(t);
        b.setAllCaps(false);
        b.setTextColor(0xFFFFFFFF);
        b.setBackgroundColor(color);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        lp.setMargins(0, 12, 0, 0);
        b.setLayoutParams(lp);
        return b;
    }

    private void setStatus(String s) { status.setText(s); }

    private void say(String t) {
        if (ttsReady && tts != null) tts.speak(t, TextToSpeech.QUEUE_FLUSH, null, "maya");
    }

    private void checkAndSave() {
        final String k = input.getText().toString().trim();
        if (k.length() < 20) { setStatus("চাবিটা ছোট মনে হচ্ছে"); return; }
        setStatus("চেক করছি…");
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
            ui.post(() -> {
                if (fOk) {
                    if (!Prefs.saveKey(this, k)) {
                        setStatus("✗ API Key নিরাপদভাবে সংরক্ষণ করা যায়নি");
                        return;
                    }
                    input.setText("");
                    setStatus("✓ চাবি ঠিক আছে!");
                    say("বাহ! চাবিটা পেয়ে গেছি। আমার ব্রেন এখন কনফার্ম হয়েছে, এখন আমি তোমার সাথে কথা বলতে পারব!");
                    ui.postDelayed(() -> {
                        startActivity(new Intent(this, MainActivity.class));
                        finish();
                    }, 2500);
                } else {
                    setStatus("✗ " + fMsg);
                    say("উঁহু, চাবিটা ঠিক লাগছে না। আরেকবার দেখো তো?");
                }
            });
        }).start();
    }

    @Override protected void onDestroy() {
        if (tts != null) { tts.stop(); tts.shutdown(); }
        super.onDestroy();
    }
}
