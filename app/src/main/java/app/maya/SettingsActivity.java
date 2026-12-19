package app.maya;

import android.app.Activity;
import android.content.Intent;
import android.os.Bundle;
import android.text.InputType;
import android.view.Gravity;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.SeekBar;
import android.widget.Spinner;
import android.widget.Switch;
import android.widget.TextView;
import android.widget.Toast;

public class SettingsActivity extends Activity {
    private EditText name, city, key;
    private Spinner lang, voice;
    private SeekBar warmth, playful, care;
    private Switch wake;

    private static final String[] LANG_KEY = {"bn", "banglish", "en"};
    private static final String[] LANG_LABEL = {"বাংলা", "বাংলা + English", "English"};
    private static final String[] VOICES = {"Aoede", "Kore", "Leda", "Zephyr", "Callirrhoe", "Sulafat"};

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        ScrollView sv = new ScrollView(this);
        sv.setBackgroundColor(0xFF050914);
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(Ui.dp(this, 20), Ui.dp(this, 36), Ui.dp(this, 20), Ui.dp(this, 40));
        sv.addView(root);
        setContentView(sv);

        root.addView(Ui.text(this, "সেটিং", 26, 0xFFFFFFFF, true));

        root.addView(section("পার্সোনাল সেটিং"));
        name = field(root, "আমাকে যে নামে ডাকবে", Prefs.name(this), false);
        city = field(root, "আমার শহর (আবহাওয়া ও সময়)", Prefs.city(this), false);
        root.addView(Ui.text(this, "কথার ভাষা", 14, 0xFF9FB4FF, false));
        lang = spinner(LANG_LABEL, indexOf(LANG_KEY, Prefs.lang(this)));
        root.addView(lang);

        root.addView(section("API Key সেটিং"));
        key = field(root, "Gemini API Key (নতুন দিলে বদলাবে)", "", true);
        key.setHint(Prefs.hasKey(this) ? "••• সেভ আছে" : "AIza…");
        Button check = Ui.button(this, "💾  সেভ ও চেক", 0xFF5B7BFF, 0xFFFF6BB5);
        check.setOnClickListener(v -> save(true));
        root.addView(check);

        root.addView(section("মায়ার ভয়েস"));
        root.addView(Ui.text(this, "কণ্ঠ", 14, 0xFF9FB4FF, false));
        voice = spinner(VOICES, indexOf(VOICES, Prefs.voice(this)));
        root.addView(voice);
        warmth = slider(root, "উষ্ণতা", Prefs.warmth(this));
        playful = slider(root, "দুষ্টুমি", Prefs.playful(this));
        care = slider(root, "যত্ন", Prefs.care(this));

        root.addView(section("হেই মায়া"));
        wake = new Switch(this);
        wake.setText("'হেই মায়া' বললে জাগবে");
        wake.setTextColor(0xFFFFFFFF);
        wake.setChecked(Prefs.wake(this));
        root.addView(wake, Ui.topMargin(this, 6));

        Button save = Ui.button(this, "✅  সব সেভ করো", 0xFF5B7BFF, 0xFF2B3FA0);
        save.setOnClickListener(v -> save(false));
        root.addView(save);

        Button reset = Ui.button(this, "↺  নতুন করে শুরু (চাবি মুছবে)", 0xFF3A1D2C, 0xFF6B2D4A);
        reset.setOnClickListener(v -> {
            Prefs.p(this).edit().remove("api_key").putBoolean("onboarded", false).apply();
            startActivity(new Intent(this, OnboardActivity.class));
            finish();
        });
        root.addView(reset);
    }

    private TextView section(String t) {
        TextView v = Ui.text(this, t, 18, 0xFFCFE0FF, true);
        v.setPadding(0, Ui.dp(this, 26), 0, Ui.dp(this, 6));
        return v;
    }

    private EditText field(LinearLayout root, String hint, String value, boolean secret) {
        TextView l = Ui.text(this, hint, 14, 0xFF9FB4FF, false);
        root.addView(l, Ui.topMargin(this, 8));
        EditText e = new EditText(this);
        e.setText(value);
        e.setTextColor(0xFFFFFFFF);
        e.setHintTextColor(0xFF6B7AA8);
        e.setSingleLine(true);
        e.setInputType(secret ? InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_VISIBLE_PASSWORD : InputType.TYPE_CLASS_TEXT);
        e.setBackground(Ui.glass(this, 16));
        e.setPadding(Ui.dp(this, 16), Ui.dp(this, 14), Ui.dp(this, 16), Ui.dp(this, 14));
        root.addView(e, Ui.topMargin(this, 4));
        return e;
    }

    private Spinner spinner(String[] items, int sel) {
        Spinner s = new Spinner(this);
        ArrayAdapter<String> a = new ArrayAdapter<>(this, android.R.layout.simple_spinner_dropdown_item, items);
        s.setAdapter(a);
        s.setSelection(Math.max(0, sel));
        return s;
    }

    private SeekBar slider(LinearLayout root, String label, int val) {
        TextView t = Ui.text(this, label, 14, 0xFF9FB4FF, false);
        root.addView(t, Ui.topMargin(this, 10));
        SeekBar s = new SeekBar(this);
        s.setMax(100);
        s.setProgress(val);
        root.addView(s, Ui.topMargin(this, 2));
        return s;
    }

    private static int indexOf(String[] arr, String v) {
        for (int i = 0; i < arr.length; i++) if (arr[i].equals(v)) return i;
        return 0;
    }

    private void save(boolean withKey) {
        String k = key.getText().toString().trim();
        if (withKey && k.length() >= 20) {
            if (Prefs.saveKey(this, k)) {
                key.setText("");
                Toast.makeText(this, "API Key নিরাপদভাবে সেভ হলো", Toast.LENGTH_SHORT).show();
            } else {
                Toast.makeText(this, "API Key নিরাপদভাবে সেভ করা যায়নি", Toast.LENGTH_LONG).show();
            }
        }
        Prefs.p(this).edit()
                .putString("user_name", name.getText().toString().trim().isEmpty() ? "রনি" : name.getText().toString().trim())
                .putString("city", city.getText().toString().trim())
                .putString("lang", LANG_KEY[lang.getSelectedItemPosition()])
                .putString("voice", VOICES[voice.getSelectedItemPosition()])
                .putInt("warmth", warmth.getProgress())
                .putInt("playful", playful.getProgress())
                .putInt("care", care.getProgress())
                .putBoolean("wake", wake.isChecked())
                .apply();
        if (!withKey) Toast.makeText(this, "সেটিং সেভ হলো", Toast.LENGTH_SHORT).show();
    }
}
