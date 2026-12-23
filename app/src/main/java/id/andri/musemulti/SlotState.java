package id.andri.musemulti;

import android.content.Context;
import android.content.SharedPreferences;

import org.json.JSONException;
import org.json.JSONObject;

import java.util.HashSet;
import java.util.Set;

/**
 * Keadaan terdeteksi per slot (v3.0): nama companion/akun yang terbaca
 * dari halaman muse.ai, jumlah approval tertunda, jumlah pesan belum
 * dibaca, dan status sesi. Disimpan di prefs terpisah "slotstate"
 * (pola "slotquota"/"sloturls") karena ditulis dari proses slot —
 * supaya tidak menimpa daftar akun proses utama.
 *
 * Data diisi JS baca-saja di AccountActivity (lihat WatchJs) dan
 * divalidasi di sini sebelum disimpan. Badge approval/pesan hanya
 * hidup selama proses WebView akun masih berjalan; Android bisa
 * membunuhnya sewaktu-waktu.
 */
public class SlotState {
    private static final String PREFS = "slotstate";

    public String detectedName = ""; // nama companion terbaca, "" = belum
    public int approvals = 0;        // approval tertunda terakhir terdeteksi
    public int unread = 0;           // balasan baru belum dibuka
    public String session = "";      // "" | "live" | "expired" | "unknown"
    public String sessionDetail = "";// mis. vm_state pendek, boleh kosong
    public long updatedAt = 0L;      // epoch millis pembaruan terakhir

    private static final Set<String> GENERIC_NAMES = new HashSet<>();
    static {
        String[] g = {"muse", "muse ai", "new chat", "chat", "chats",
                "settings", "home", "login", "sign in", "welcome",
                "untitled", "loading", "meta ai", "assistant"};
        for (String s : g) GENERIC_NAMES.add(s);
    }

    /** Nama layak tampil: pendek, satu baris, bukan nilai generik. */
    public static String validName(String raw) {
        if (raw == null) return "";
        String s = raw.replaceAll("\\s+", " ").trim();
        if (s.length() < 2 || s.length() > 40) return "";
        if (s.contains("http") || s.contains("@")) return "";
        if (GENERIC_NAMES.contains(s.toLowerCase(java.util.Locale.ROOT))) return "";
        boolean hasLetter = false;
        for (int i = 0; i < s.length(); i++) {
            if (Character.isLetter(s.charAt(i))) { hasLetter = true; break; }
        }
        return hasLetter ? s : "";
    }

    public static String validSession(String raw) {
        if ("live".equals(raw) || "expired".equals(raw)
                || "unknown".equals(raw)) return raw;
        return "";
    }

    /** Detail sesi: hanya huruf/angka/-/_ pendek, tanpa data lain. */
    public static String validDetail(String raw) {
        if (raw == null) return "";
        String s = raw.trim();
        if (s.length() > 24) s = s.substring(0, 24);
        return s.matches("[A-Za-z0-9_\\- ]*") ? s : "";
    }

    // ---------- Simpan / baca per slot ----------

    @SuppressWarnings("deprecation")
    private static SharedPreferences prefs(Context ctx) {
        return ctx.getSharedPreferences(PREFS, Context.MODE_MULTI_PROCESS);
    }

    public static SlotState load(Context ctx, int slot) {
        SlotState st = new SlotState();
        if (slot < 1) return st;
        String raw = prefs(ctx).getString("slot_" + slot, null);
        if (raw == null) return st;
        try {
            JSONObject o = new JSONObject(raw);
            st.detectedName = validName(o.optString("detectedName", ""));
            st.approvals = clampCount(o.optInt("approvals", 0));
            st.unread = clampCount(o.optInt("unread", 0));
            st.session = validSession(o.optString("session", ""));
            st.sessionDetail = validDetail(o.optString("sessionDetail", ""));
            st.updatedAt = Math.max(0L, o.optLong("updatedAt", 0L));
        } catch (JSONException ignored) {
        }
        return st;
    }

    public static void save(Context ctx, int slot, SlotState st) {
        if (slot < 1 || st == null) return;
        st.updatedAt = System.currentTimeMillis();
        JSONObject o = new JSONObject();
        try {
            o.put("detectedName", st.detectedName == null ? "" : st.detectedName);
            o.put("approvals", clampCount(st.approvals));
            o.put("unread", clampCount(st.unread));
            o.put("session", validSession(st.session));
            o.put("sessionDetail", validDetail(st.sessionDetail));
            o.put("updatedAt", st.updatedAt);
        } catch (JSONException ignored) {
        }
        prefs(ctx).edit().putString("slot_" + slot, o.toString()).apply();
    }

    public static void clear(Context ctx, int slot) {
        if (slot < 1) return;
        prefs(ctx).edit().remove("slot_" + slot).apply();
    }

    private static int clampCount(int v) {
        return Math.max(0, Math.min(99, v));
    }
}
