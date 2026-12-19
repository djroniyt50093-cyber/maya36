package app.maya;

import android.content.Context;
import android.content.SharedPreferences;
import android.security.keystore.KeyGenParameterSpec;
import android.security.keystore.KeyProperties;
import android.util.Base64;

import java.nio.charset.StandardCharsets;
import java.security.KeyStore;
import javax.crypto.Cipher;
import javax.crypto.KeyGenerator;
import javax.crypto.SecretKey;
import javax.crypto.spec.GCMParameterSpec;

/** Central preferences. The Gemini key is encrypted with an Android Keystore AES-GCM key. */
public final class Prefs {
    private static final String STORE = "maya";
    private static final String KEY_ALIAS = "maya_gemini_api_key_v1";
    private static final String ENC_KEY = "api_key_ciphertext";
    private static final String ENC_IV = "api_key_iv";
    private static final String LEGACY_KEY = "api_key";
    private static final Object LOCK = new Object();

    static SharedPreferences p(Context c) { return c.getSharedPreferences(STORE, Context.MODE_PRIVATE); }

    static String key(Context c) {
        synchronized (LOCK) {
            SharedPreferences prefs = p(c);
            String cipherText = prefs.getString(ENC_KEY, null);
            String ivText = prefs.getString(ENC_IV, null);
            if (cipherText != null && ivText != null) {
                try {
                    byte[] iv = Base64.decode(ivText, Base64.NO_WRAP);
                    byte[] encrypted = Base64.decode(cipherText, Base64.NO_WRAP);
                    Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
                    cipher.init(Cipher.DECRYPT_MODE, getOrCreateSecretKey(), new GCMParameterSpec(128, iv));
                    return new String(cipher.doFinal(encrypted), StandardCharsets.UTF_8);
                } catch (Exception e) {
                    // A lost/invalid Keystore key must not silently fall back to plaintext.
                    return "";
                }
            }
            // One-time migration for existing installations from the previous plaintext format.
            String legacy = prefs.getString(LEGACY_KEY, "");
            if (legacy != null && !legacy.isEmpty()) {
                if (saveKeyInternal(prefs, legacy)) {
                    prefs.edit().remove(LEGACY_KEY).apply();
                    return legacy;
                }
            }
            return "";
        }
    }

    static boolean saveKey(Context c, String value) {
        if (value == null || value.trim().isEmpty()) return false;
        synchronized (LOCK) { return saveKeyInternal(p(c), value.trim()); }
    }

    private static boolean saveKeyInternal(SharedPreferences prefs, String value) {
        try {
            Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
            cipher.init(Cipher.ENCRYPT_MODE, getOrCreateSecretKey());
            byte[] encrypted = cipher.doFinal(value.getBytes(StandardCharsets.UTF_8));
            return prefs.edit()
                    .putString(ENC_IV, Base64.encodeToString(cipher.getIV(), Base64.NO_WRAP))
                    .putString(ENC_KEY, Base64.encodeToString(encrypted, Base64.NO_WRAP))
                    .remove(LEGACY_KEY)
                    .commit();
        } catch (Exception e) {
            return false;
        }
    }

    private static SecretKey getOrCreateSecretKey() throws Exception {
        KeyStore ks = KeyStore.getInstance("AndroidKeyStore");
        ks.load(null);
        java.security.Key existing = ks.getKey(KEY_ALIAS, null);
        if (existing instanceof SecretKey) return (SecretKey) existing;
        KeyGenerator generator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, "AndroidKeyStore");
        generator.init(new KeyGenParameterSpec.Builder(KEY_ALIAS,
                KeyProperties.PURPOSE_ENCRYPT | KeyProperties.PURPOSE_DECRYPT)
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                .setRandomizedEncryptionRequired(true)
                .build());
        return generator.generateKey();
    }

    static boolean hasKey(Context c) { return !key(c).isEmpty(); }
    static boolean onboarded(Context c) { return p(c).getBoolean("onboarded", false); }
    static String name(Context c) { return p(c).getString("user_name", "রনি"); }
    static String city(Context c) { return p(c).getString("city", "Dhaka"); }
    static String lang(Context c) { return p(c).getString("lang", "banglish"); }
    static String voice(Context c) { return p(c).getString("voice", "Aoede"); }
    static int warmth(Context c) { return p(c).getInt("warmth", 80); }
    static int playful(Context c) { return p(c).getInt("playful", 70); }
    static int care(Context c) { return p(c).getInt("care", 85); }
    static boolean wake(Context c) { return p(c).getBoolean("wake", false); }
}
