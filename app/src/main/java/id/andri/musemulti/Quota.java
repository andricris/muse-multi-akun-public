package id.andri.musemulti;

import android.content.Context;
import android.content.SharedPreferences;

import org.json.JSONException;
import org.json.JSONObject;

/**
 * Kuota Muse per slot (v2.9): weekly % terpakai + reset, additional
 * %/sisa, nama plan, waktu sinkron terakhir + waktu percobaan gagal
 * terakhir. Disimpan di file prefs terpisah "slotquota" (pola sama
 * dengan "sloturls") karena ditulis dari proses slot — supaya tidak
 * menimpa daftar akun proses utama.
 *
 * Data diisi dari JS baca-saja di AccountActivity (lihat QuotaJs).
 * Pendekatan pembacaan kuota diadaptasi dari proyek MIT
 * peraja/muse-multi — lihat atribusi di README.
 */
public class Quota {
    private static final String PREFS = "slotquota";

    public int weeklyUsed = -1;      // 0..100, -1 = tidak diketahui
    public String weeklyReset = "";  // teks reset apa adanya dari Muse
    public int additionalUsed = -1;  // 0..100, -1 = tidak diketahui
    public String additionalLeft = ""; // mis. "30 M tokens left"
    public boolean additionalPermanent = false;
    public String plan = "";
    public long syncedAt = 0L;       // epoch millis sinkron sukses terakhir
    public long failedAt = 0L;       // epoch millis percobaan gagal terakhir

    public boolean hasData() {
        return weeklyUsed >= 0 || additionalUsed >= 0
                || !additionalLeft.isEmpty();
    }

    public int weeklyLeft() {
        return weeklyUsed < 0 ? -1 : Math.max(0, Math.min(100, 100 - weeklyUsed));
    }

    public int additionalLeftPct() {
        return additionalUsed < 0 ? -1
                : Math.max(0, Math.min(100, 100 - additionalUsed));
    }

    // ---------- Simpan / baca per slot ----------

    @SuppressWarnings("deprecation")
    private static SharedPreferences prefs(Context ctx) {
        return ctx.getSharedPreferences(PREFS, Context.MODE_MULTI_PROCESS);
    }

    public static Quota load(Context ctx, int slot) {
        Quota q = new Quota();
        if (slot < 1) return q;
        String raw = prefs(ctx).getString("slot_" + slot, null);
        if (raw == null) return q;
        try {
            return fromJson(new JSONObject(raw));
        } catch (JSONException ignored) {
            return q;
        }
    }

    public static void save(Context ctx, int slot, Quota q) {
        if (slot < 1 || q == null) return;
        prefs(ctx).edit().putString("slot_" + slot, q.toJson().toString()).apply();
    }

    /** Catat percobaan sinkron gagal; data kuota lama tetap dipertahankan. */
    public static void markFailed(Context ctx, int slot) {
        if (slot < 1) return;
        Quota q = load(ctx, slot);
        q.failedAt = System.currentTimeMillis();
        save(ctx, slot, q);
    }

    public static void clear(Context ctx, int slot) {
        if (slot < 1) return;
        prefs(ctx).edit().remove("slot_" + slot).apply();
    }

    // ---------- JSON (prefs + backup) ----------

    public JSONObject toJson() {
        JSONObject o = new JSONObject();
        try {
            o.put("weeklyUsed", weeklyUsed);
            o.put("weeklyReset", weeklyReset == null ? "" : weeklyReset);
            o.put("additionalUsed", additionalUsed);
            o.put("additionalLeft", additionalLeft == null ? "" : additionalLeft);
            o.put("additionalPermanent", additionalPermanent);
            o.put("plan", plan == null ? "" : plan);
            o.put("syncedAt", syncedAt);
            o.put("failedAt", failedAt);
        } catch (JSONException ignored) {
        }
        return o;
    }

    /** Parse + validasi: persen dijepit 0..100, teks dibatasi panjang. */
    public static Quota fromJson(JSONObject o) {
        Quota q = new Quota();
        if (o == null) return q;
        q.weeklyUsed = clampPct(o.optInt("weeklyUsed", -1));
        q.weeklyReset = trim(o.optString("weeklyReset", ""), 60);
        q.additionalUsed = clampPct(o.optInt("additionalUsed", -1));
        q.additionalLeft = trim(o.optString("additionalLeft", ""), 60);
        q.additionalPermanent = o.optBoolean("additionalPermanent", false);
        q.plan = trim(o.optString("plan", ""), 40);
        q.syncedAt = Math.max(0L, o.optLong("syncedAt", 0L));
        q.failedAt = Math.max(0L, o.optLong("failedAt", 0L));
        return q;
    }

    private static int clampPct(int v) {
        if (v < 0) return -1;
        return Math.min(100, v);
    }

    private static String trim(String s, int max) {
        if (s == null) return "";
        s = s.trim();
        return s.length() > max ? s.substring(0, max) : s;
    }
}
