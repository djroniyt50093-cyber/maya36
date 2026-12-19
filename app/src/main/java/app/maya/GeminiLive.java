package app.maya;

import android.content.Context;
import android.media.AudioAttributes;
import android.media.AudioFormat;
import android.media.AudioManager;
import android.media.AudioRecord;
import android.media.AudioTrack;
import android.media.MediaRecorder;
import android.os.Handler;
import android.os.Looper;
import android.util.Base64;
import org.json.JSONArray;
import org.json.JSONObject;
import java.util.ArrayList;
import java.util.Arrays;
import android.net.Uri;
import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.concurrent.TimeUnit;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.Response;
import okhttp3.WebSocket;
import okhttp3.WebSocketListener;

public class GeminiLive {
    public interface Ui {
        void state(String s);
        void transcript(String role, String text);
        void level(float v);
        void ended();
    }

    // কোন মডেল কাজ করে তা না জেনে একের পর এক চেষ্টা করা হয়
    static final String[] FALLBACK = {
        "models/gemini-2.5-flash-native-audio-preview-09-2025",
        "models/gemini-2.5-flash-native-audio-preview-12-2025",
        "models/gemini-2.0-flash-live-001"
    };
    private static final Handler MAIN = new Handler(Looper.getMainLooper());
    private final Context ctx;
    private final Ui ui;
    private OkHttpClient client;
    private WebSocket ws;
    private AudioRecord rec;
    private AudioTrack trk;
    private volatile boolean running = false;
    private volatile boolean ready = false;
    private int modelIdx = 0;
    private final ArrayList<String> cands = new ArrayList<>();
    private String pendingText;
    private final Runnable timeout = () -> { if (running && !ready) failOrNext("সংযোগ সময় শেষ হয়েছে। নেট বা API Key চেক করো"); };

    public GeminiLive(Context c, Ui u) { ctx = c.getApplicationContext(); ui = u; }

    public boolean isRunning() { return running; }

    public void start(String greetText) {
        if (running) return;
        String key0 = Prefs.key(ctx);
        if (key0.isEmpty()) { ui.state("API Key নেই"); return; }
        running = true;
        ready = false;
        modelIdx = 0;
        pendingText = greetText;
        ui.state("সংযোগ হচ্ছে");
        client = new OkHttpClient.Builder().readTimeout(0, TimeUnit.MILLISECONDS).pingInterval(20, TimeUnit.SECONDS).build();
        new Thread(() -> {
            ArrayList<String> list = discoverModels(key0);
            MAIN.post(() -> {
                if (!running) return;
                cands.clear();
                cands.addAll(list);
                connectOnce();
            });
        }).start();
    }

    // কী দিয়ে কোন মডেল Live (bidi) কথা বলতে পারে, সেটা সরাসরি Google থেকে জেনে নেওয়া হয়
    static ArrayList<String> discoverModels(String key) {
        ArrayList<String> pref = new ArrayList<>(), other = new ArrayList<>();
        try {
            URL u = new URL("https://generativelanguage.googleapis.com/v1beta/models?pageSize=200&key=" + Uri.encode(key));
            HttpURLConnection c = (HttpURLConnection) u.openConnection();
            c.setConnectTimeout(10000);
            c.setReadTimeout(10000);
            InputStream in = c.getResponseCode() == 200 ? c.getInputStream() : c.getErrorStream();
            ByteArrayOutputStream bo = new ByteArrayOutputStream();
            byte[] b = new byte[4096];
            int n;
            while (in != null && (n = in.read(b)) > 0) bo.write(b, 0, n);
            JSONArray arr = new JSONObject(bo.toString("UTF-8")).optJSONArray("models");
            if (arr != null) {
                for (int i = 0; i < arr.length(); i++) {
                    JSONObject m = arr.getJSONObject(i);
                    JSONArray ms = m.optJSONArray("supportedGenerationMethods");
                    if (ms == null) continue;
                    boolean bidi = false;
                    for (int j = 0; j < ms.length(); j++) if ("bidiGenerateContent".equals(ms.optString(j))) bidi = true;
                    if (!bidi) continue;
                    String name = m.optString("name");
                    if (name.contains("native-audio") || name.contains("live")) pref.add(name); else other.add(name);
                }
            }
        } catch (Exception e) { }
        pref.addAll(other);
        if (pref.isEmpty()) for (String f : FALLBACK) pref.add(f);
        return pref;
    }

    private void connectOnce() {
        ready = false;
        String key = Prefs.key(ctx);
        Request req = new Request.Builder().url(
                "wss://generativelanguage.googleapis.com/ws/google.ai.generativelanguage.v1beta.GenerativeService.BidiGenerateContent?key=" + Uri.encode(key)).build();
        ws = client.newWebSocket(req, new WebSocketListener() {
            @Override public void onOpen(WebSocket w, Response r) { sendSetup(); }
            @Override public void onMessage(WebSocket w, String text) { handle(text); }
            @Override public void onFailure(WebSocket w, Throwable t, Response r) {
                failOrNext("সংযোগ ব্যর্থ: " + (t == null ? "" : t.getMessage()));
            }
            @Override public void onClosed(WebSocket w, int code, String reason) {
                if (running && !ready) failOrNext("সংযোগ বন্ধ (" + code + ") " + reason + " — " + (cands.isEmpty() ? "" : cands.get(Math.min(modelIdx, cands.size() - 1))));
                else if (running) stop();
            }
        });
        MAIN.removeCallbacks(timeout);
        MAIN.postDelayed(timeout, 20000);
    }

    private void failOrNext(String msg) {
        if (!running) return;
        if (!ready && modelIdx + 1 < cands.size()) {
            modelIdx++;
            try { if (ws != null) ws.close(1000, "retry"); } catch (Exception e) { }
            ws = null;
            ui.state("আরেকটা মডেল চেষ্টা করছি");
            connectOnce();
            return;
        }
        stop();
        ui.state(msg);
    }

    private void sendSetup() {
        try {
            JSONObject setup = new JSONObject();
            setup.put("model", cands.get(modelIdx));
            JSONObject gen = new JSONObject();
            gen.put("responseModalities", new JSONArray().put("AUDIO"));
            JSONObject voice = new JSONObject().put("voiceName", Prefs.voice(ctx));
            gen.put("speechConfig", new JSONObject().put("voiceConfig", new JSONObject().put("prebuiltVoiceConfig", voice)));
            setup.put("generationConfig", gen);
            setup.put("systemInstruction", new JSONObject().put("parts",
                    new JSONArray().put(new JSONObject().put("text", Persona.prompt(ctx)))));
            JSONArray tools = new JSONArray();
            tools.put(new JSONObject().put("functionDeclarations", PhoneControl.declarations()));
            setup.put("tools", tools);
            setup.put("inputAudioTranscription", new JSONObject());
            setup.put("outputAudioTranscription", new JSONObject());
            ws.send(new JSONObject().put("setup", setup).toString());
        } catch (Exception e) {
            failOrNext("setup ব্যর্থ: " + e.getMessage());
        }
    }

    private void handle(String text) {
        try {
            JSONObject m = new JSONObject(text);
            if (m.has("error")) {
                JSONObject err = m.getJSONObject("error");
                failOrNext("মডেল ত্রুটি: " + err.optString("message", "অজানা"));
                return;
            }
            if (m.has("setupComplete")) {
                ready = true;
                MAIN.removeCallbacks(timeout);
                ui.state("শুনছি");
                startAudio();
                if (pendingText != null) { sendText(pendingText, false); pendingText = null; }
                return;
            }
            if (m.has("serverContent")) {
                JSONObject s = m.getJSONObject("serverContent");
                if (s.optBoolean("interrupted") && trk != null) trk.flush();
                if (s.has("modelTurn")) {
                    JSONArray parts = s.getJSONObject("modelTurn").optJSONArray("parts");
                    if (parts != null) {
                        for (int i = 0; i < parts.length(); i++) {
                            JSONObject p = parts.getJSONObject(i);
                            if (p.has("inlineData")) {
                                byte[] pcm = Base64.decode(p.getJSONObject("inlineData").getString("data"), Base64.DEFAULT);
                                if (trk != null) trk.write(pcm, 0, pcm.length);
                            }
                        }
                    }
                    ui.state("মায়া বলছে");
                }
                if (s.has("outputTranscription")) ui.transcript("m", s.getJSONObject("outputTranscription").optString("text"));
                if (s.has("inputTranscription")) ui.transcript("u", s.getJSONObject("inputTranscription").optString("text"));
                if (s.optBoolean("turnComplete")) ui.state("শুনছি");
                return;
            }
            if (m.has("toolCall")) {
                JSONArray calls = m.getJSONObject("toolCall").getJSONArray("functionCalls");
                JSONArray res = new JSONArray();
                for (int i = 0; i < calls.length(); i++) {
                    JSONObject call = calls.getJSONObject(i);
                    JSONObject args = call.optJSONObject("args");
                    if (args == null) args = new JSONObject();
                    String name = call.optString("name");
                    String out = PhoneControl.run(ctx, name, args);
                    res.put(new JSONObject().put("id", call.optString("id")).put("name", name)
                            .put("response", new JSONObject().put("result", out)));
                }
                if (ws != null) ws.send(new JSONObject().put("toolResponse", new JSONObject().put("functionResponses", res)).toString());
            }
        } catch (Exception e) {
            // খারাপ ফ্রেম হলে সেশন বন্ধ না করে পরেরটা নেব
        }
    }

    public void sendText(String t, boolean show) {
        if (ws == null || !ready) { pendingText = t; return; }
        try {
            ws.send(new JSONObject().put("realtimeInput", new JSONObject().put("text", t)).toString());
            if (show) ui.transcript("u", t);
        } catch (Exception e) { }
    }

    private void startAudio() {
        int minIn = AudioRecord.getMinBufferSize(16000, AudioFormat.CHANNEL_IN_MONO, AudioFormat.ENCODING_PCM_16BIT);
        rec = new AudioRecord(MediaRecorder.AudioSource.VOICE_COMMUNICATION, 16000,
                AudioFormat.CHANNEL_IN_MONO, AudioFormat.ENCODING_PCM_16BIT, Math.max(minIn, 6400));
        int minOut = AudioTrack.getMinBufferSize(24000, AudioFormat.CHANNEL_OUT_MONO, AudioFormat.ENCODING_PCM_16BIT);
        trk = new AudioTrack(
                new AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_MEDIA)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH).build(),
                new AudioFormat.Builder().setSampleRate(24000).setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                        .setChannelMask(AudioFormat.CHANNEL_OUT_MONO).build(),
                Math.max(minOut, 9600), AudioTrack.MODE_STREAM, AudioManager.AUDIO_SESSION_ID_GENERATE);
        trk.play();
        rec.startRecording();
        new Thread(() -> {
            byte[] buf = new byte[3200];
            while (running && rec != null) {
                int n = rec.read(buf, 0, buf.length);
                if (n <= 0 || !ready || ws == null) continue;
                double sum = 0;
                for (int i = 0; i + 1 < n; i += 2) {
                    int v = (short) ((buf[i] & 0xff) | (buf[i + 1] << 8));
                    sum += (double) v * v;
                }
                ui.level((float) Math.min(1.0, Math.sqrt(sum / (n / 2.0)) / 6000.0));
                String b64 = Base64.encodeToString(Arrays.copyOf(buf, n), Base64.NO_WRAP);
                try {
                    if (ws != null) ws.send(new JSONObject().put("realtimeInput", new JSONObject().put("audio",
                            new JSONObject().put("data", b64).put("mimeType", "audio/pcm;rate=16000"))).toString());
                } catch (Exception e) { }
            }
        }).start();
    }

    public void stop() {
        if (!running) return;
        running = false;
        ready = false;
        MAIN.removeCallbacks(timeout);
        try { if (ws != null) ws.close(1000, "bye"); } catch (Exception e) { }
        try { if (rec != null) { rec.stop(); rec.release(); } } catch (Exception e) { }
        try { if (trk != null) { trk.stop(); trk.release(); } } catch (Exception e) { }
        rec = null;
        trk = null;
        ws = null;
        ui.state("অফলাইন");
        ui.ended();
    }
}
