package id.andri.musemulti;

import android.content.Context;
import android.content.SharedPreferences;
import android.util.Base64;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.ArrayList;
import java.util.List;

/**
 * Penyimpanan fitur v2.2 di prefs "akun" (file sama dengan daftar akun,
 * kunci baru saja): catatan bersama, antrean broadcast, mode gelap, PIN.
 * URL terakhir per slot disimpan di file prefs terpisah "sloturls" karena
 * ditulis dari proses slot — supaya tidak menimpa daftar akun proses utama.
 */
public class Store {
    private static final String PREFS = "akun";

    private static SharedPreferences prefs(Context ctx) {
        return ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
    }

    // ---------- Catatan bersama ----------

    public static class Note {
        public String title;
        public String body;
        public long ts;

        Note(String title, String body, long ts) {
            this.title = title;
            this.body = body;
            this.ts = ts;
        }
    }

    public static List<Note> loadNotes(Context ctx) {
        List<Note> out = new ArrayList<>();
        String raw = prefs(ctx).getString("catatan", "[]");
        try {
            JSONArray arr = new JSONArray(raw);
            for (int i = 0; i < arr.length(); i++) {
                JSONObject o = arr.getJSONObject(i);
                out.add(new Note(o.optString("title", ""), o.optString("body", ""),
                        o.optLong("ts", 0L)));
            }
        } catch (JSONException ignored) {
        }
        return out;
    }

    public static void saveNotes(Context ctx, List<Note> notes) {
        JSONArray arr = new JSONArray();
        for (Note n : notes) {
            JSONObject o = new JSONObject();
            try {
                o.put("title", n.title);
                o.put("body", n.body);
                o.put("ts", n.ts);
            } catch (JSONException ignored) {
            }
            arr.put(o);
        }
        prefs(ctx).edit().putString("catatan", arr.toString()).apply();
    }

    // ---------- Broadcast ----------

    public static void saveBroadcast(Context ctx, String msg, List<Integer> queueSlots) {
        JSONArray arr = new JSONArray();
        for (int s : queueSlots) arr.put(s);
        prefs(ctx).edit()
                .putString("broadcast_msg", msg)
                .putString("broadcast_queue", arr.toString())
                .apply();
    }

    public static String broadcastMsg(Context ctx) {
        return prefs(ctx).getString("broadcast_msg", "");
    }

    public static List<Integer> broadcastQueue(Context ctx) {
        List<Integer> out = new ArrayList<>();
        try {
            JSONArray arr = new JSONArray(prefs(ctx).getString("broadcast_queue", "[]"));
            for (int i = 0; i < arr.length(); i++) out.add(arr.optInt(i, 0));
        } catch (JSONException ignored) {
        }
        return out;
    }

    public static void clearBroadcast(Context ctx) {
        prefs(ctx).edit().remove("broadcast_msg").remove("broadcast_queue").apply();
    }

    // ---------- Mode gelap ----------

    public static boolean darkMode(Context ctx) {
        return prefs(ctx).getBoolean("gelap", false);
    }

    public static void setDarkMode(Context ctx, boolean dark) {
        prefs(ctx).edit().putBoolean("gelap", dark).apply();
    }

    // ---------- Kunci PIN (hash SHA-256 + salt, bukan plaintext) ----------

    public static boolean pinEnabled(Context ctx) {
        return prefs(ctx).getString("pin_hash", null) != null;
    }

    public static void setPin(Context ctx, String pin) {
        byte[] salt = new byte[16];
        new SecureRandom().nextBytes(salt);
        prefs(ctx).edit()
                .putString("pin_salt", Base64.encodeToString(salt, Base64.NO_WRAP))
                .putString("pin_hash", hashPin(pin, salt))
                .apply();
    }

    public static boolean checkPin(Context ctx, String pin) {
        String saltB64 = prefs(ctx).getString("pin_salt", null);
        String hash = prefs(ctx).getString("pin_hash", null);
        if (saltB64 == null || hash == null || pin == null) return false;
        try {
            byte[] salt = Base64.decode(saltB64, Base64.NO_WRAP);
            return MessageDigest.isEqual(
                    hash.getBytes(StandardCharsets.UTF_8),
                    hashPin(pin, salt).getBytes(StandardCharsets.UTF_8));
        } catch (Exception e) {
            return false;
        }
    }

    public static void clearPin(Context ctx) {
        prefs(ctx).edit().remove("pin_hash").remove("pin_salt").apply();
    }

    private static String hashPin(String pin, byte[] salt) {
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            md.update(salt);
            byte[] digest = md.digest(pin.getBytes(StandardCharsets.UTF_8));
            StringBuilder sb = new StringBuilder();
            for (byte b : digest) sb.append(String.format("%02x", b));
            return sb.toString();
        } catch (Exception e) {
            return "";
        }
    }

    // ---------- Izin notifikasi badge (v3.0, ditanya sekali) ----------

    public static boolean notifAsked(Context ctx) {
        return prefs(ctx).getBoolean("notif_ditanya", false);
    }

    public static void setNotifAsked(Context ctx) {
        prefs(ctx).edit().putBoolean("notif_ditanya", true).apply();
    }

    // ---------- URL terakhir per slot (ditulis proses slot) ----------

    @SuppressWarnings("deprecation")
    public static void saveLastUrl(Context ctx, int slot, String url) {
        if (slot < 1 || url == null) return;
        ctx.getSharedPreferences("sloturls", Context.MODE_MULTI_PROCESS)
                .edit().putString("slot_" + slot, url).apply();
    }

    @SuppressWarnings("deprecation")
    public static String lastUrl(Context ctx, int slot) {
        return ctx.getSharedPreferences("sloturls", Context.MODE_MULTI_PROCESS)
                .getString("slot_" + slot, "");
    }
}
