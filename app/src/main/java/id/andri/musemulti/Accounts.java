package id.andri.musemulti;

import android.content.Context;
import android.content.SharedPreferences;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.io.File;
import java.util.ArrayList;
import java.util.List;

/**
 * Penyimpanan daftar akun: nama + nomor slot proses (1..50) + favorit +
 * terakhir dibuka. Format prefs sama dengan v1.x (JSON di prefs "akun"/"daftar"),
 * field baru opsional — data lama tetap terbaca.
 */
public class Accounts {
    public static final int MAX_SLOTS = 50;
    private static final String PREFS = "akun";
    private static final String KEY = "daftar";

    public static class Account {
        public String name;
        public int slot;
        public boolean favorite;
        public long lastOpened; // epoch millis, 0 = belum pernah dibuka
        public String pinUrl = ""; // tautan chat yang dipin, "" = tidak ada

        Account(String name, int slot) {
            this.name = name;
            this.slot = slot;
        }
    }

    public static List<Account> load(Context ctx) {
        List<Account> out = new ArrayList<>();
        String raw = ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString(KEY, "[]");
        try {
            JSONArray arr = new JSONArray(raw);
            for (int i = 0; i < arr.length(); i++) {
                JSONObject o = arr.getJSONObject(i);
                Account a = new Account(o.optString("name", "Akun"), o.optInt("slot", 0));
                a.favorite = o.optBoolean("fav", false);
                a.lastOpened = o.optLong("last", 0L);
                a.pinUrl = o.optString("pin", "");
                out.add(a);
            }
        } catch (JSONException ignored) {
        }
        return out;
    }

    public static void save(Context ctx, List<Account> list) {
        JSONArray arr = new JSONArray();
        for (Account a : list) {
            JSONObject o = new JSONObject();
            try {
                o.put("name", a.name);
                o.put("slot", a.slot);
                o.put("fav", a.favorite);
                o.put("last", a.lastOpened);
                o.put("pin", a.pinUrl == null ? "" : a.pinUrl);
            } catch (JSONException ignored) {
            }
            arr.put(o);
        }
        SharedPreferences.Editor e = ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit();
        e.putString(KEY, arr.toString());
        e.apply();
    }

    /** Slot bebas pertama 1..50, atau -1 kalau penuh. Slot bekas hapus dipakai ulang. */
    public static int freeSlot(List<Account> list) {
        boolean[] used = new boolean[MAX_SLOTS + 1];
        for (Account a : list) {
            if (a.slot >= 1 && a.slot <= MAX_SLOTS) used[a.slot] = true;
        }
        for (int i = 1; i <= MAX_SLOTS; i++) {
            if (!used[i]) return i;
        }
        return -1;
    }

    /** Hapus data profil WebView slot ini (cookie, storage, cache). */
    public static void wipeProfile(Context ctx, int slot) {
        File base = new File(ctx.getApplicationInfo().dataDir);
        deleteRecursively(new File(base, "app_webview_akun_" + slot));
        deleteRecursively(new File(ctx.getCacheDir(), "WebView_akun_" + slot));
    }

    private static void deleteRecursively(File f) {
        if (f == null || !f.exists()) return;
        File[] kids = f.listFiles();
        if (kids != null) {
            for (File k : kids) deleteRecursively(k);
        }
        //noinspection ResultOfMethodCallIgnored
        f.delete();
    }
}
