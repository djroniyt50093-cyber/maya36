package app.maya;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.Service;
import android.content.Context;
import android.content.Intent;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.IBinder;
import android.os.Looper;
import android.provider.Settings;
import android.speech.RecognitionListener;
import android.speech.RecognizerIntent;
import android.speech.SpeechRecognizer;
import java.util.ArrayList;

public class MayaService extends Service implements GeminiLive.Ui {
    static GeminiLive live;
    static GeminiLive.Ui sink;
    static MayaService inst;
    private boolean paused = false;
    static final String GREET = "রনিকে এখন স্বাগত জানাও। আদুরে, ছোট করে বলো: আমি শুনছি, বলো কী করতে হবে।";
    private static final Handler MAIN = new Handler(Looper.getMainLooper());
    private SpeechRecognizer sr;
    private Context app;

    static void startSession(Context c, String greet) {
        Context a = c.getApplicationContext();
        if (live == null) live = new GeminiLive(a, new Relay(a));
        if (live.isRunning()) return;
        a.startService(new Intent(a, MayaService.class));
        if (android.provider.Settings.canDrawOverlays(a)) a.startService(new Intent(a, OverlayService.class));
        MAIN.post(() -> { if (inst != null) inst.stopWake(); });
        live.start(greet);
    }

    static void stopSession(Context c) {
        if (live != null) live.stop();
    }

    @Override public void onCreate() {
        super.onCreate();
        app = getApplicationContext();
        inst = this;
        startInForeground();
    }

    @Override public int onStartCommand(Intent i, int flags, int startId) {
        paused = false;
        if (Prefs.wake(this)) MAIN.post(this::listenWake);
        return START_STICKY;
    }

    @Override public IBinder onBind(Intent i) { return null; }

    private void startInForeground() {
        NotificationManager nm = (NotificationManager) getSystemService(Context.NOTIFICATION_SERVICE);
        Notification n;
        if (Build.VERSION.SDK_INT >= 26) {
            NotificationChannel ch = new NotificationChannel("maya", "Maya", NotificationManager.IMPORTANCE_LOW);
            nm.createNotificationChannel(ch);
            n = new Notification.Builder(this, "maya").setContentTitle("Maya শুনছে")
                    .setContentText("'হেই মায়া' বললে জেগে উঠবো").setSmallIcon(R.drawable.ic_logo_fg).build();
        } else {
            n = new Notification.Builder(this).setContentTitle("Maya").setSmallIcon(R.drawable.ic_logo_fg).build();
        }
        startForeground(41, n);
    }

    void stopWake() {
        paused = true;
        if (sr != null) sr.cancel();
    }

    private void listenWake() {
        if (paused || (live != null && live.isRunning())) return;
        if (sr == null) {
            sr = SpeechRecognizer.createSpeechRecognizer(this);
            sr.setRecognitionListener(new RecognitionListener() {
                @Override public void onResults(Bundle b) { check(b); }
                @Override public void onPartialResults(Bundle b) { check(b); }
                @Override public void onError(int e) { MAIN.postDelayed(MayaService.this::listenWake, 4000); }
                @Override public void onReadyForSpeech(Bundle b) { }
                @Override public void onBeginningOfSpeech() { }
                @Override public void onRmsChanged(float v) { }
                @Override public void onBufferReceived(byte[] b) { }
                @Override public void onEndOfSpeech() { }
                @Override public void onEvent(int t, Bundle b) { }
            });
        }
        Intent i = new Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH);
        i.putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM);
        i.putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true);
        i.putExtra(RecognizerIntent.EXTRA_LANGUAGE, "bn-BD");
        try { sr.startListening(i); } catch (Exception e) { MAIN.postDelayed(this::listenWake, 2000); }
    }

    private void check(Bundle b) {
        ArrayList<String> r = b == null ? null : b.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION);
        if (r == null || r.isEmpty()) return;
        String s = r.get(0).toLowerCase();
        boolean wake = s.contains("hey maya") || s.contains("hello maya") || s.contains("hi maya") || s.contains("wake up maya")
                || (s.contains("মায়া") && (s.contains("হেই") || s.contains("হাই") || s.contains("হ্যালো")
                || s.contains("শুনছো") || s.contains("কেমন আছো") || s.contains("জাগো")));
        if (wake) {
            sr.cancel();
            startSession(app, GREET);
        } else if (live == null || !live.isRunning()) {
            MAIN.postDelayed(this::listenWake, 300);
        }
    }

    @Override public void onDestroy() {
        inst = null;
        if (sr != null) sr.destroy();
        super.onDestroy();
    }

    // GeminiLive-এর ইভেন্ট UI, Overlay আর wake-listener-এ পৌঁছে দেয়
    static final class Relay implements GeminiLive.Ui {
        private final Context c;
        Relay(Context c) { this.c = c; }
        @Override public void state(String s) { if (sink != null) sink.state(s); }
        @Override public void transcript(String role, String text) { if (sink != null) sink.transcript(role, text); }
        @Override public void level(float v) { if (sink != null) sink.level(v); }
        @Override public void ended() {
            if (sink != null) sink.ended();
            if (Settings.canDrawOverlays(c)) c.stopService(new Intent(c, OverlayService.class));
            MAIN.post(() -> c.startService(new Intent(c, MayaService.class)));
        }
    }

    @Override public void state(String s) { }
    @Override public void transcript(String r, String t) { }
    @Override public void level(float v) { }
    @Override public void ended() { }
}
