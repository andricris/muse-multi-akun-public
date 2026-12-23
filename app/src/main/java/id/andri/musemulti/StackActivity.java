package id.andri.musemulti;

import android.app.Activity;
import android.graphics.Color;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;
import java.util.TimeZone;

/**
 * Panel Status Stack (v2.4): status layanan server kamu, antrean bridge,
 * dan analitik pemakaian — data dari endpoint read-only milikmu sendiri.
 *
 * GANTI ENDPOINT di bawah dengan URL server kamu yang mengembalikan JSON:
 * {
 *   "updated_at": "2026-01-01T00:00:00Z",
 *   "services": [{"label":"Router","active":true,"state":"active",
 *                 "uptime_sec":86400}],
 *   "bridge": {"pending":0,"processing":0,"oldest_pending_sec":null,
 *              "recent":[{"type":"received","at":"2026-01-01T00:00:00Z"}]},
 *   "analytics": {"today":{"received":0,"completed":0},
 *                 "total_completed":0,"recording_since":"2026-01-01T00:00:00Z",
 *                 "last7":[{"date":"2026-01-01","received":0}],
 *                 "router_history":{"total_requests":0,
 *                   "last_recorded":"2026-01-01T00:00:00Z",
 *                   "by_day":[{"date":"2026-01-01","requests":0}]}}
 * }
 * Tanpa token/secret apa pun di APK; endpoint sebaiknya hanya berisi
 * agregat (tanpa isi prompt/jawaban job).
 */
public class StackActivity extends Activity {
    private static final String ENDPOINT =
            "https://contoh-server-kamu.example/stack-summary";
    private static final long REFRESH_MS = 30_000L;

    private Palette pal;
    private LinearLayout col;
    private TextView statusLine;
    private final Handler handler = new Handler(Looper.getMainLooper());
    private boolean alive = false;
    private boolean loading = false;

    private final Runnable autoRefresh = new Runnable() {
        @Override public void run() {
            if (!alive) return;
            fetch();
            handler.postDelayed(this, REFRESH_MS);
        }
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        buildShell();
    }

    @Override
    protected void onResume() {
        super.onResume();
        alive = true;
        fetch();
        handler.removeCallbacks(autoRefresh);
        handler.postDelayed(autoRefresh, REFRESH_MS);
    }

    @Override
    protected void onPause() {
        super.onPause();
        alive = false;
        handler.removeCallbacks(autoRefresh);
    }

    private void buildShell() {
        pal = Palette.current(this);
        getWindow().setStatusBarColor(pal.bg);
        getWindow().setNavigationBarColor(pal.bg);
        if (!pal.dark) getWindow().getDecorView().setSystemUiVisibility(
                View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR);

        FrameLayout root = new FrameLayout(this);
        root.setBackgroundColor(pal.bg);
        Cute.fruitBackground(this, pal, root);

        ScrollView scroll = new ScrollView(this);
        scroll.setFillViewport(true);
        scroll.setBackgroundColor(Color.TRANSPARENT);
        col = new LinearLayout(this);
        col.setOrientation(LinearLayout.VERTICAL);
        col.setPadding(Cute.dp(this, 18), Cute.dp(this, 26),
                Cute.dp(this, 18), Cute.dp(this, 30));
        scroll.addView(col);

        LinearLayout header = Cute.header(this, pal, "Status Stack");
        // v2.6: ikon + Refresh harus muat satu baris tanpa menimpa judul.
        // Judul di Cute.header ber-weight 1 + ellipsis; ikon diperkecil dan
        // pill Refresh dibuat ringkas (padding sempit) supaya total lebar
        // tetap di bawah lebar konten 360dp (324dp) maupun 320dp (284dp).
        ServiceIconView stackIcon = new ServiceIconView(this, ServiceIconView.STACK);
        LinearLayout.LayoutParams iconLp = new LinearLayout.LayoutParams(
                Cute.dp(this, 28), Cute.dp(this, 28));
        iconLp.leftMargin = Cute.dp(this, 2);
        iconLp.rightMargin = Cute.dp(this, 8);
        header.addView(stackIcon, 1, iconLp);
        TextView refresh = Cute.pill(this, pal, "🔄 Refresh",
                Color.WHITE, pal.primaryBtn);
        refresh.setPadding(Cute.dp(this, 13), 0, Cute.dp(this, 13), 0);
        refresh.setOnClickListener(v -> fetch());
        Cute.pressable(refresh);
        header.addView(refresh, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, Cute.dp(this, 44)));
        col.addView(header);

        statusLine = Cute.text(this, "Mengambil data dari server…",
                12, pal.muted, false);
        statusLine.setLineSpacing(0, 1.2f);
        statusLine.setPadding(Cute.dp(this, 4), Cute.dp(this, 10), Cute.dp(this, 4), 0);
        col.addView(statusLine);

        root.addView(scroll, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        setContentView(root);
    }

    // ---------- Ambil data ----------

    private void fetch() {
        if (loading) return;
        loading = true;
        statusLine.setText("Mengambil data dari server…");
        new Thread(() -> {
            String body = null;
            String error = null;
            try {
                HttpURLConnection conn = (HttpURLConnection)
                        new URL(ENDPOINT).openConnection();
                conn.setConnectTimeout(10_000);
                conn.setReadTimeout(15_000);
                conn.setRequestProperty("Accept", "application/json");
                int code = conn.getResponseCode();
                if (code != 200) throw new Exception("server menjawab HTTP " + code);
                StringBuilder sb = new StringBuilder();
                try (BufferedReader reader = new BufferedReader(new InputStreamReader(
                        conn.getInputStream(), StandardCharsets.UTF_8))) {
                    String line;
                    while ((line = reader.readLine()) != null) sb.append(line);
                }
                body = sb.toString();
            } catch (Exception e) {
                error = e.getMessage() == null ? e.getClass().getSimpleName()
                        : e.getMessage();
            }
            final String fBody = body;
            final String fError = error;
            handler.post(() -> {
                loading = false;
                if (isFinishing() || isDestroyed()) return;
                if (fBody == null) {
                    showError(fError);
                } else {
                    try {
                        render(new JSONObject(fBody));
                    } catch (Exception e) {
                        showError("data server tidak terbaca");
                    }
                }
            });
        }).start();
    }

    private void showError(String error) {
        statusLine.setText("⚠️ Gagal ambil data (" + error
                + "). Cek koneksi internet, lalu ketuk Refresh.");
        // Isi lama (kalau ada) dibiarkan; hanya baris status yang berubah.
        if (col.getChildCount() <= 2) {
            LinearLayout card = Cute.card(this, pal);
            card.setOrientation(LinearLayout.VERTICAL);
            LinearLayout.LayoutParams lp = Cute.wrap();
            lp.topMargin = Cute.dp(this, 14);
            card.setLayoutParams(lp);
            card.addView(Cute.emptyState(this, pal,
                    "Server stack tidak terjangkau.\n"
                            + "Mungkin tunnel sedang mati atau HP lagi offline."));
            col.addView(card);
        }
    }

    // ---------- Render ----------

    private void render(JSONObject root) {
        while (col.getChildCount() > 2) col.removeViewAt(2);

        String updated = root.optString("updated_at", "");
        statusLine.setText("Data asli dari VPS · diperbarui "
                + formatWib(updated) + " WIB · refresh otomatis 30 detik");

        JSONArray services = root.optJSONArray("services");
        int activeCount = 0;
        if (services != null) {
            for (int i = 0; i < services.length(); i++) {
                JSONObject s = services.optJSONObject(i);
                if (s != null && s.optBoolean("active", false)) activeCount++;
            }
        }
        col.addView(sectionTitle("Layanan", ServiceIconView.SERVICES,
                services == null ? "" : activeCount + "/" + services.length() + " jalan"));
        if (services != null) {
            for (int i = 0; i < services.length(); i++) {
                JSONObject s = services.optJSONObject(i);
                if (s != null) col.addView(serviceRow(s));
            }
        }

        JSONObject bridge = root.optJSONObject("bridge");
        col.addView(sectionTitle("Antrean Bridge", ServiceIconView.BRIDGE, ""));
        col.addView(bridgeCard(bridge));

        JSONObject analytics = root.optJSONObject("analytics");
        col.addView(sectionTitle("Analitik Job Bridge", ServiceIconView.ANALYTICS, ""));
        col.addView(analyticsCard(analytics));

        if (analytics != null && !analytics.isNull("router_history")) {
            JSONObject hist = analytics.optJSONObject("router_history");
            if (hist != null) {
                col.addView(sectionTitle("Riwayat Router", ServiceIconView.HISTORY, ""));
                col.addView(routerHistoryCard(hist));
            }
        }

        for (int i = 2; i < col.getChildCount(); i++) {
            Cute.popIn(col.getChildAt(i), Math.min(i - 2, 10) * 40L);
        }
    }

    private View sectionTitle(String title, int iconKind, String right) {
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        LinearLayout.LayoutParams lp = Cute.wrap();
        lp.topMargin = Cute.dp(this, 22);
        row.setLayoutParams(lp);
        ServiceIconView icon = new ServiceIconView(this, iconKind);
        LinearLayout.LayoutParams iconLp = new LinearLayout.LayoutParams(
                Cute.dp(this, 28), Cute.dp(this, 28));
        iconLp.rightMargin = Cute.dp(this, 8);
        row.addView(icon, iconLp);
        TextView titleView = Cute.text(this, title, 18, pal.deep, true);
        titleView.setSingleLine(true);
        titleView.setEllipsize(android.text.TextUtils.TruncateAt.END);
        row.addView(titleView, new LinearLayout.LayoutParams(0,
                ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        if (!right.isEmpty()) {
            TextView rightView = Cute.text(this, right, 13, pal.deep, true);
            rightView.setSingleLine(true);
            rightView.setPadding(Cute.dp(this, 8), 0, 0, 0);
            row.addView(rightView);
        }
        return row;
    }

    /** Ikon 2D per layanan (v2.5), nyambung sama nama layanannya. */
    private int serviceIconKind(String label) {
        if (label.contains("SOCKS")) return ServiceIconView.SOCKS;
        if (label.contains("Relay")) return ServiceIconView.RELAY;
        if (label.contains("Bridge")) return ServiceIconView.BRIDGE;
        if (label.contains("Telegram")) return ServiceIconView.TELEGRAM;
        if (label.toLowerCase().contains("router")) return ServiceIconView.ROUTER;
        if (label.contains("Tunnel")) return ServiceIconView.TUNNEL;
        if (label.contains("Monitor")) return ServiceIconView.MONITOR;
        if (label.toLowerCase().contains("relay")) return ServiceIconView.RELAY;
        return ServiceIconView.GENERIC;
    }

    private View serviceRow(JSONObject s) {
        String label = s.optString("label", "?");
        boolean active = s.optBoolean("active", false);
        String state = s.optString("state", "unknown");
        long uptime = s.isNull("uptime_sec") ? -1 : s.optLong("uptime_sec", -1);

        LinearLayout row = Cute.card(this, pal);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(Cute.dp(this, 16), Cute.dp(this, 12),
                Cute.dp(this, 16), Cute.dp(this, 12));
        LinearLayout.LayoutParams lp = Cute.wrap();
        lp.topMargin = Cute.dp(this, 10);
        row.setLayoutParams(lp);

        ServiceIconView icon = new ServiceIconView(this, serviceIconKind(label));
        icon.setBackground(Cute.roundRect(pal.soft, Cute.dp(this, 16)));
        int pad = Cute.dp(this, 7);
        icon.setPadding(pad, pad, pad, pad);
        row.addView(icon, new LinearLayout.LayoutParams(
                Cute.dp(this, 46), Cute.dp(this, 46)));

        LinearLayout mid = new LinearLayout(this);
        mid.setOrientation(LinearLayout.VERTICAL);
        mid.setPadding(Cute.dp(this, 14), 0, Cute.dp(this, 8), 0);
        TextView name = Cute.text(this, label, 16, pal.text, true);
        name.setSingleLine(true);
        name.setEllipsize(android.text.TextUtils.TruncateAt.END);
        mid.addView(name);
        String sub = active
                ? (uptime >= 0 ? "Jalan " + humanDuration(uptime) : "Jalan")
                : ("unknown".equals(state) ? "Status tidak diketahui" : "Mati (" + state + ")");
        TextView subView = Cute.text(this, sub, 12, pal.muted, false);
        subView.setSingleLine(true);
        subView.setEllipsize(android.text.TextUtils.TruncateAt.END);
        subView.setPadding(0, Cute.dp(this, 3), 0, 0);
        mid.addView(subView);
        row.addView(mid, new LinearLayout.LayoutParams(0,
                ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        int dotColor = active ? Color.parseColor("#2E7D32")
                : ("unknown".equals(state) ? Color.parseColor("#9C6B1E")
                        : Color.parseColor("#C93A54"));
        TextView badge = Cute.pill(this, pal,
                active ? "● running" : ("unknown".equals(state) ? "● unknown" : "● stopped"),
                Color.WHITE, dotColor);
        badge.setTextSize(12);
        badge.setPadding(Cute.dp(this, 10), Cute.dp(this, 7),
                Cute.dp(this, 10), Cute.dp(this, 7));
        row.addView(badge);
        return row;
    }

    private View bridgeCard(JSONObject bridge) {
        LinearLayout card = Cute.card(this, pal);
        card.setOrientation(LinearLayout.VERTICAL);
        LinearLayout.LayoutParams lp = Cute.wrap();
        lp.topMargin = Cute.dp(this, 10);
        card.setLayoutParams(lp);
        if (bridge == null) {
            card.addView(Cute.text(this, "Data antrean tidak tersedia.",
                    14, pal.muted, false));
            return card;
        }
        int pending = bridge.optInt("pending", 0);
        int processing = bridge.optInt("processing", 0);
        long oldest = bridge.isNull("oldest_pending_sec")
                ? -1 : bridge.optLong("oldest_pending_sec", -1);

        LinearLayout numbers = new LinearLayout(this);
        numbers.setOrientation(LinearLayout.HORIZONTAL);
        numbers.addView(bigNumber(String.valueOf(pending), "menunggu"),
                new LinearLayout.LayoutParams(0,
                        ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        numbers.addView(bigNumber(String.valueOf(processing), "diproses"),
                new LinearLayout.LayoutParams(0,
                        ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        card.addView(numbers);

        String note;
        if (pending == 0 && processing == 0) {
            note = "Antrean kosong — bridge santai 😌";
        } else if (oldest >= 0) {
            note = "Job menunggu paling lama sudah " + humanDuration(oldest) + ".";
        } else {
            note = "Ada job yang sedang jalan.";
        }
        TextView noteView = Cute.text(this, note, 13, pal.muted, false);
        noteView.setPadding(0, Cute.dp(this, 10), 0, 0);
        card.addView(noteView);

        JSONArray recent = bridge.optJSONArray("recent");
        if (recent != null && recent.length() > 0) {
            TextView head = Cute.text(this, "Peristiwa terakhir", 13, pal.deep, true);
            head.setPadding(0, Cute.dp(this, 14), 0, Cute.dp(this, 4));
            card.addView(head);
            for (int i = 0; i < recent.length(); i++) {
                JSONObject e = recent.optJSONObject(i);
                if (e == null) continue;
                boolean received = "received".equals(e.optString("type", ""));
                TextView line = Cute.text(this,
                        (received ? "📥 Job masuk" : "✅ Job selesai")
                                + " · " + formatWib(e.optString("at", "")) + " WIB",
                        13, pal.text, false);
                line.setPadding(0, Cute.dp(this, 3), 0, 0);
                card.addView(line);
            }
        } else {
            TextView none = Cute.text(this,
                    "Belum ada peristiwa job sejak pencatatan dimulai.",
                    13, pal.muted, false);
            none.setPadding(0, Cute.dp(this, 8), 0, 0);
            card.addView(none);
        }
        return card;
    }

    private View bigNumber(String value, String label) {
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setGravity(Gravity.CENTER);
        TextView v = Cute.text(this, value, 30, pal.deep, true);
        v.setGravity(Gravity.CENTER);
        box.addView(v);
        TextView l = Cute.text(this, label, 12, pal.muted, false);
        l.setGravity(Gravity.CENTER);
        box.addView(l);
        return box;
    }

    private View analyticsCard(JSONObject a) {
        LinearLayout card = Cute.card(this, pal);
        card.setOrientation(LinearLayout.VERTICAL);
        LinearLayout.LayoutParams lp = Cute.wrap();
        lp.topMargin = Cute.dp(this, 10);
        card.setLayoutParams(lp);
        if (a == null) {
            card.addView(Cute.text(this, "Data analitik tidak tersedia.",
                    14, pal.muted, false));
            return card;
        }
        JSONObject today = a.optJSONObject("today");
        int todayReceived = today == null ? 0 : today.optInt("received", 0);
        int todayCompleted = today == null ? 0 : today.optInt("completed", 0);

        LinearLayout numbers = new LinearLayout(this);
        numbers.setOrientation(LinearLayout.HORIZONTAL);
        numbers.addView(bigNumber(String.valueOf(todayReceived), "masuk hari ini"),
                new LinearLayout.LayoutParams(0,
                        ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        numbers.addView(bigNumber(String.valueOf(todayCompleted), "selesai hari ini"),
                new LinearLayout.LayoutParams(0,
                        ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        numbers.addView(bigNumber(String.valueOf(a.optInt("total_completed", 0)),
                "total selesai"),
                new LinearLayout.LayoutParams(0,
                        ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        card.addView(numbers);

        JSONArray last7 = a.optJSONArray("last7");
        if (last7 != null && last7.length() > 0) {
            TextView head = Cute.text(this, "Job masuk 7 hari terakhir",
                    13, pal.deep, true);
            head.setPadding(0, Cute.dp(this, 16), 0, Cute.dp(this, 6));
            card.addView(head);
            int max = 1;
            for (int i = 0; i < last7.length(); i++) {
                JSONObject d = last7.optJSONObject(i);
                if (d != null) max = Math.max(max, d.optInt("received", 0));
            }
            for (int i = 0; i < last7.length(); i++) {
                JSONObject d = last7.optJSONObject(i);
                if (d != null) card.addView(barRow(
                        shortDate(d.optString("date", "")),
                        d.optInt("received", 0), max));
            }
        }

        String since = a.optString("recording_since", "");
        TextView note = Cute.text(this,
                "Pencatatan job bridge mulai " + formatWib(since)
                        + " WIB — riwayat sebelum itu memang tidak ada "
                        + "(log bridge lama hanya catatan start).",
                12, pal.muted, false);
        note.setPadding(0, Cute.dp(this, 12), 0, 0);
        note.setLineSpacing(0, 1.2f);
        card.addView(note);
        return card;
    }

    private View routerHistoryCard(JSONObject hist) {
        LinearLayout card = Cute.card(this, pal);
        card.setOrientation(LinearLayout.VERTICAL);
        LinearLayout.LayoutParams lp = Cute.wrap();
        lp.topMargin = Cute.dp(this, 10);
        card.setLayoutParams(lp);

        TextView total = Cute.text(this,
                hist.optInt("total_requests", 0) + " request tercatat",
                16, pal.text, true);
        card.addView(total);

        JSONArray byDay = hist.optJSONArray("by_day");
        if (byDay != null && byDay.length() > 0) {
            int max = 1;
            for (int i = 0; i < byDay.length(); i++) {
                JSONObject d = byDay.optJSONObject(i);
                if (d != null) max = Math.max(max, d.optInt("requests", 0));
            }
            LinearLayout bars = new LinearLayout(this);
            bars.setOrientation(LinearLayout.VERTICAL);
            bars.setPadding(0, Cute.dp(this, 10), 0, 0);
            for (int i = 0; i < byDay.length(); i++) {
                JSONObject d = byDay.optJSONObject(i);
                if (d != null) bars.addView(barRow(
                        shortDate(d.optString("date", "")),
                        d.optInt("requests", 0), max));
            }
            card.addView(bars);
        }

        TextView note = Cute.text(this,
                "Dari database pemakaian router. Catatan terakhir "
                        + formatWib(hist.optString("last_recorded", ""))
                        + " WIB — setelah itu router berhenti mencatat, "
                        + "jadi angka ini riwayat, bukan pemakaian sekarang.",
                12, pal.muted, false);
        note.setPadding(0, Cute.dp(this, 12), 0, 0);
        note.setLineSpacing(0, 1.2f);
        card.addView(note);
        return card;
    }

    /** Baris grafik batang sederhana: label tanggal + batang + angka. */
    private View barRow(String label, int value, int max) {
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(0, Cute.dp(this, 3), 0, Cute.dp(this, 3));

        TextView lab = Cute.text(this, label, 12, pal.muted, false);
        lab.setSingleLine(true);
        lab.setEllipsize(android.text.TextUtils.TruncateAt.END);
        row.addView(lab, new LinearLayout.LayoutParams(
                Cute.dp(this, 52), ViewGroup.LayoutParams.WRAP_CONTENT));

        LinearLayout track = new LinearLayout(this);
        track.setOrientation(LinearLayout.HORIZONTAL);
        track.setBackground(Cute.roundRect(pal.track, Cute.dp(this, 8)));
        View bar = new View(this);
        bar.setBackground(Cute.roundRect(pal.primary, Cute.dp(this, 8)));
        int barWeight = Math.max(value, 0);
        track.addView(bar, new LinearLayout.LayoutParams(0, Cute.dp(this, 14),
                Math.max(barWeight, 0.001f)));
        View spacer = new View(this);
        track.addView(spacer, new LinearLayout.LayoutParams(0, Cute.dp(this, 14),
                Math.max(max - barWeight, 0.001f)));
        row.addView(track, new LinearLayout.LayoutParams(0,
                ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        TextView val = Cute.text(this, String.valueOf(value), 12, pal.deep, true);
        val.setSingleLine(true);
        val.setEllipsize(android.text.TextUtils.TruncateAt.END);
        val.setGravity(Gravity.END);
        row.addView(val, new LinearLayout.LayoutParams(
                Cute.dp(this, 36), ViewGroup.LayoutParams.WRAP_CONTENT));
        return row;
    }

    // ---------- Format ----------

    private String humanDuration(long sec) {
        if (sec < 60) return sec + " detik";
        if (sec < 3600) return (sec / 60) + " menit";
        if (sec < 86400) {
            long h = sec / 3600;
            long m = (sec % 3600) / 60;
            return m > 0 ? h + " jam " + m + " menit" : h + " jam";
        }
        long d = sec / 86400;
        long h = (sec % 86400) / 3600;
        return h > 0 ? d + " hari " + h + " jam" : d + " hari";
    }

    /** ISO UTC -> "23 Des 06:15" waktu WIB. */
    private String formatWib(String iso) {
        if (iso == null || iso.isEmpty()) return "-";
        try {
            SimpleDateFormat in = new SimpleDateFormat(
                    "yyyy-MM-dd'T'HH:mm:ss", Locale.US);
            in.setTimeZone(TimeZone.getTimeZone("UTC"));
            Date date = in.parse(iso.substring(0, Math.min(19, iso.length())));
            SimpleDateFormat out = new SimpleDateFormat("d MMM HH:mm",
                    new Locale("id", "ID"));
            out.setTimeZone(TimeZone.getTimeZone("Asia/Jakarta"));
            return out.format(date);
        } catch (Exception e) {
            return iso;
        }
    }

    /** "2026-12-23" -> "23 Des". */
    private String shortDate(String dateKey) {
        try {
            SimpleDateFormat in = new SimpleDateFormat("yyyy-MM-dd", Locale.US);
            Date date = in.parse(dateKey);
            return new SimpleDateFormat("d MMM", new Locale("id", "ID")).format(date);
        } catch (Exception e) {
            return dateKey;
        }
    }
}
