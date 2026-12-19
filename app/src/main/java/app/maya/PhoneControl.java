package app.maya;

import android.Manifest;
import android.content.ContentResolver;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.database.Cursor;
import android.hardware.camera2.CameraManager;
import android.media.AudioManager;
import android.net.Uri;
import android.os.BatteryManager;
import android.os.Handler;
import android.os.Looper;
import android.provider.ContactsContract;
import android.provider.MediaStore;
import android.provider.Settings;
import android.content.IntentFilter;
import org.json.JSONArray;
import org.json.JSONObject;
import java.net.URLEncoder;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

final class PhoneControl {
    private static final Handler MAIN = new Handler(Looper.getMainLooper());

    static JSONArray declarations() {
        JSONArray a = new JSONArray();
        try {
            a.put(fn("flashlight", "ফ্ল্যাশলাইট অন বা অফ", "on", "boolean", "true মানে অন"));
            a.put(fn("set_volume", "ফোনের মিডিয়া ভলিউম ০-১০০", "level", "integer", "০ থেকে ১০০"));
            a.put(fn("brightness", "স্ক্রিন ব্রাইটনেস ০-১০০", "level", "integer", "০ থেকে ১০০"));
            a.put(fn("battery", "ব্যাটারির অবস্থা জানাও", null, null, null));
            a.put(fn("get_time", "এখনকার সঠিক সময় ও তারিখ", null, null, null));
            a.put(fn("open_app", "অ্যাপ খোলো: whatsapp, youtube, chrome, camera, gallery, calculator, settings, maps, gmail, facebook, telegram",
                    "name", "string", "অ্যাপের নাম"));
            a.put(fn("go_home", "হোম স্ক্রিনে যাও", null, null, null));
            a.put(fn("go_back", "ব্যাক যাও", null, null, null));
            a.put(fn("recents", "সাম্প্রতিক অ্যাপ দেখাও", null, null, null));
            a.put(fn("scroll", "স্ক্রিন স্ক্রল করো", "direction", "string", "down বা up"));
            a.put(fn("read_screen", "এখন স্ক্রিনে কী লেখা ও বাটন আছে পড়ো", null, null, null));
            a.put(fn("click_text", "স্ক্রিনে লেখা থাকা বাটনে ক্লিক করো", "text", "string", "বাটনের লেখা, একাধিক হলে | দিয়ে আলাদা"));
            a.put(fn("type_text", "ফোকাস করা ঘরে লেখা টাইপ করো, ঘর না থাকলে সার্চ বক্স খুলবে", "text", "string", "যা লিখতে হবে"));
            a.put(fn("press_enter", "ফোকাস করা ঘরে Enter চাপো", null, null, null));
            a.put(fn("youtube_search", "ইউটিউবে সার্চ করো (গান চালায় না, সার্চ ফল খোলে)", "query", "string", "সার্চের লেখা"));
            a.put(fn("contact_find", "ফোনের কন্টাক্ট থেকে নাম দিয়ে নম্বর খোঁজো", "name", "string", "নাম"));
            a.put(fn("whatsapp_message", "কাউকে WhatsApp মেসেজ লিখে খুলে দাও, পাঠানো Send চাপলে হবে",
                    "name", "string", "কন্টাক্টের নাম বা নম্বর; এরপর text"));
        } catch (Exception e) { }
        return a;
    }

    private static JSONObject fn(String name, String desc, String param, String type, String pdesc) throws Exception {
        JSONObject f = new JSONObject().put("name", name).put("description", desc);
        if (param != null) {
            JSONObject props = new JSONObject().put(param, new JSONObject().put("type", type.toUpperCase(Locale.US)).put("description", pdesc));
            f.put("parameters", new JSONObject().put("type", "OBJECT").put("properties", props).put("required", new JSONArray().put(param)));
        }
        return f;
    }

    static String run(Context ctx, String name, JSONObject a) {
        try {
            switch (name) {
                case "flashlight": return torch(ctx, a.optBoolean("on", true));
                case "set_volume": return volume(ctx, a.optInt("level", 50));
                case "brightness": return bright(ctx, a.optInt("level", 50));
                case "battery": return battery(ctx);
                case "get_time": return new SimpleDateFormat("EEEE, d MMMM yyyy, h:mm a", Locale.ENGLISH).format(new Date());
                case "open_app": return openApp(ctx, a.optString("name", ""));
                case "go_home": return MayaAccess.global(android.accessibilityservice.AccessibilityService.GLOBAL_ACTION_HOME);
                case "go_back": return MayaAccess.global(android.accessibilityservice.AccessibilityService.GLOBAL_ACTION_BACK);
                case "recents": return MayaAccess.global(android.accessibilityservice.AccessibilityService.GLOBAL_ACTION_RECENTS);
                case "scroll": return MayaAccess.scroll(!"up".equalsIgnoreCase(a.optString("direction", "down")));
                case "read_screen": return MayaAccess.readScreen();
                case "click_text": return MayaAccess.click(a.optString("text", ""));
                case "type_text": return MayaAccess.type(a.optString("text", ""));
                case "press_enter": return MayaAccess.enter();
                case "youtube_search": return youtube(ctx, a.optString("query", ""));
                case "contact_find": return contact(ctx, a.optString("name", ""));
                case "whatsapp_message": return whatsapp(ctx, a.optString("name", ""), a.optString("text", ""));
                default: return "ERR অজানা টুল: " + name;
            }
        } catch (Exception e) {
            return "ERR " + e.getMessage();
        }
    }

    private static String torch(Context ctx, boolean on) throws Exception {
        CameraManager cm = (CameraManager) ctx.getSystemService(Context.CAMERA_SERVICE);
        cm.setTorchMode(cm.getCameraIdList()[0], on);
        return on ? "ফ্ল্যাশ অন" : "ফ্ল্যাশ অফ";
    }

    private static String volume(Context ctx, int pct) {
        AudioManager am = (AudioManager) ctx.getSystemService(Context.AUDIO_SERVICE);
        int max = am.getStreamMaxVolume(AudioManager.STREAM_MUSIC);
        am.setStreamVolume(AudioManager.STREAM_MUSIC, Math.round(Math.max(0, Math.min(100, pct)) / 100f * max), 0);
        return "ভলিউম " + pct + " শতাংশ";
    }

    private static String bright(Context ctx, int pct) {
        if (!Settings.System.canWrite(ctx)) return "ERR ব্রাইটনেসের অনুমতি নেই";
        Settings.System.putInt(ctx.getContentResolver(), Settings.System.SCREEN_BRIGHTNESS_MODE, Settings.System.SCREEN_BRIGHTNESS_MODE_MANUAL);
        Settings.System.putInt(ctx.getContentResolver(), Settings.System.SCREEN_BRIGHTNESS, Math.round(Math.max(0, Math.min(100, pct)) * 2.55f));
        return "ব্রাইটনেস " + pct + " শতাংশ";
    }

    private static String battery(Context ctx) {
        Intent i = ctx.registerReceiver(null, new IntentFilter(Intent.ACTION_BATTERY_CHANGED));
        if (i == null) return "ব্যাটারির তথ্য পাওয়া যায়নি";
        int lvl = i.getIntExtra(BatteryManager.EXTRA_LEVEL, -1), scale = i.getIntExtra(BatteryManager.EXTRA_SCALE, 100);
        int st = i.getIntExtra(BatteryManager.EXTRA_STATUS, -1);
        boolean charging = st == BatteryManager.BATTERY_STATUS_CHARGING || st == BatteryManager.BATTERY_STATUS_FULL;
        return "ব্যাটারি " + (lvl * 100 / Math.max(1, scale)) + " শতাংশ" + (charging ? ", চার্জ হচ্ছে" : "");
    }

    private static void launch(Context ctx, Intent i) {
        i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        ctx.startActivity(i);
    }

    private static String openApp(Context ctx, String raw) {
        String n = raw.trim().toLowerCase(Locale.ROOT);
        if (n.contains("ক্যামেরা") || n.equals("camera")) { launch(ctx, new Intent(MediaStore.ACTION_IMAGE_CAPTURE)); return "ক্যামেরা খুলেছি"; }
        if (n.contains("গ্যালারি") || n.equals("gallery")) {
            launch(ctx, new Intent(Intent.ACTION_VIEW).setType("image/*")); return "গ্যালারি খুলেছি";
        }
        if (n.contains("ক্যালকুলেটর") || n.contains("calc")) {
            launch(ctx, new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_APP_CALCULATOR)); return "ক্যালকুলেটর খুলেছি";
        }
        String pkg;
        if (n.contains("whatsapp") || n.contains("হোয়াটসঅ্যাপ")) pkg = "com.whatsapp";
        else if (n.contains("youtube") || n.contains("ইউটিউব")) pkg = "com.google.android.youtube";
        else if (n.contains("chrome") || n.contains("ক্রোম")) pkg = "com.android.chrome";
        else if (n.contains("setting") || n.contains("সেটিং")) { launch(ctx, new Intent(Settings.ACTION_SETTINGS)); return "সেটিংস খুলেছি"; }
        else if (n.contains("map") || n.contains("ম্যাপ")) pkg = "com.google.android.apps.maps";
        else if (n.contains("gmail")) pkg = "com.google.android.gm";
        else if (n.contains("facebook")) pkg = "com.facebook.katana";
        else if (n.contains("telegram")) pkg = "org.telegram.messenger";
        else pkg = raw.contains(".") ? raw.trim() : null;
        if (pkg == null) return "ERR অজানা অ্যাপ";
        Intent i = ctx.getPackageManager().getLaunchIntentForPackage(pkg);
        if (i == null) return "ERR অ্যাপটি ফোনে নেই";
        launch(ctx, i);
        return "খুলেছি: " + raw;
    }

    private static String youtube(Context ctx, String q) throws Exception {
        Intent i = new Intent(Intent.ACTION_VIEW, Uri.parse("https://www.youtube.com/results?search_query=" + URLEncoder.encode(q, "UTF-8")));
        i.setPackage("com.google.android.youtube");
        launch(ctx, i);
        return "ইউটিউবে সার্চ খুলেছি: " + q;
    }

    private static String contact(Context ctx, String name) {
        if (ctx.checkSelfPermission(Manifest.permission.READ_CONTACTS) != PackageManager.PERMISSION_GRANTED) return "ERR কন্টাক্ট অনুমতি নেই";
        ContentResolver cr = ctx.getContentResolver();
        StringBuilder sb = new StringBuilder();
        try (Cursor c = cr.query(ContactsContract.CommonDataKinds.Phone.CONTENT_URI,
                new String[]{ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME, ContactsContract.CommonDataKinds.Phone.NUMBER},
                ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME + " LIKE ?", new String[]{"%" + name + "%"}, null)) {
            while (c != null && c.moveToNext() && sb.length() < 600) {
                sb.append(c.getString(0)).append(": ").append(c.getString(1)).append('\n');
            }
        }
        return sb.length() == 0 ? "ERR কন্টাক্ট পাওয়া যায়নি" : sb.toString();
    }

    static String normalize(String num) {
        String d = num.replaceAll("[^\\d+]", "");
        if (d.startsWith("+")) return d.substring(1);
        if (d.startsWith("00")) return d.substring(2);
        if (d.startsWith("0")) return "880" + d.substring(1);
        return d;
    }

    private static String whatsapp(Context ctx, String who, String text) throws Exception {
        String num = who.replaceAll("[^\\d+]", "").length() >= 8 ? normalize(who) : "";
        if (num.isEmpty()) {
            String found = contact(ctx, who);
            if (found.startsWith("ERR")) return found;
            String first = found.split("\n")[0];
            num = normalize(first.substring(first.lastIndexOf(':') + 1));
        }
        Intent i = new Intent(Intent.ACTION_VIEW, Uri.parse("https://wa.me/" + num + "?text=" + URLEncoder.encode(text, "UTF-8")));
        i.setPackage("com.whatsapp");
        launch(ctx, i);
        MAIN.postDelayed(() -> MayaAccess.click("Send|পাঠান"), 2500);
        return "WhatsApp চ্যাট খুলেছি, মেসেজ লেখা আছে, Send চাপছি";
    }
}
