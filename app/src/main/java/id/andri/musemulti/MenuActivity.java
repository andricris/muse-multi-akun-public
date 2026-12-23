package id.andri.musemulti;

import android.app.Activity;
import android.content.Intent;
import android.graphics.Color;
import android.net.Uri;
import android.os.Bundle;
import android.text.InputType;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Layar Atur/Menu: Broadcast, Catatan, Tema + mode gelap, kunci PIN,
 * backup/restore daftar akun, info, hapus semua data.
 */
public class MenuActivity extends Activity {
    private static final int REQ_EXPORT = 2001;
    private static final int REQ_IMPORT = 2002;

    private Palette pal;
    private LinearLayout col;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        buildUi();
    }

    @Override
    protected void onResume() {
        super.onResume();
        buildUi();
    }

    private void buildUi() {
        pal = Palette.current(this);
        getWindow().setStatusBarColor(pal.bg);
        getWindow().setNavigationBarColor(pal.bg);
        if (!pal.dark) getWindow().getDecorView().setSystemUiVisibility(
                View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR);

        android.widget.FrameLayout root = new android.widget.FrameLayout(this);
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

        col.addView(Cute.header(this, pal, "Atur ⚙"));

        int queue = Store.broadcastQueue(this).size();
        col.addView(menuRow(ServiceIconView.MEGAPHONE, "Broadcast",
                queue > 0 ? "Antrean jalan: " + queue + " akun lagi"
                        : "Satu pesan buat banyak akun (tempel manual)",
                v -> Cute.go(this, new Intent(this, BroadcastActivity.class))));
        col.addView(menuRow(ServiceIconView.NOTE, "Catatan Bersama",
                Store.loadNotes(this).size() + " catatan tersimpan",
                v -> Cute.go(this, new Intent(this, NotesActivity.class))));
        col.addView(menuRow(ServiceIconView.STACK, "Status Stack",
                "Layanan VPS, antrean Bridge & analitik job",
                v -> Cute.go(this, new Intent(this, StackActivity.class))));
        col.addView(menuRow(ServiceIconView.PALETTE, "Tema Warna",
                pal.name + (pal.dark ? " · Gelap" : " · Terang"),
                v -> showThemePicker()));
        col.addView(menuRow(pal.dark ? ServiceIconView.SUN : ServiceIconView.MOON,
                pal.dark ? "Mode Terang" : "Mode Gelap",
                pal.dark ? "Balik ke tampilan terang pastel"
                        : "Tampilan gelap buat malam hari",
                v -> {
                    Store.setDarkMode(this, !Store.darkMode(this));
                    buildUi();
                }));
        boolean pinOn = Store.pinEnabled(this);
        col.addView(menuRow(ServiceIconView.LOCK, "Kunci PIN App",
                pinOn ? "Aktif — diminta tiap app dibuka dari awal"
                        : "Mati — ketuk buat mengaktifkan",
                v -> showPinMenu()));
        col.addView(menuRow(ServiceIconView.SAVE, "Backup Daftar Akun",
                "Ekspor nama, slot, favorit, pin, catatan, tema ke file JSON",
                v -> exportBackup()));
        col.addView(menuRow(ServiceIconView.FOLDER, "Restore Daftar Akun",
                "Impor file backup (sesi login tidak ikut, harus login lagi)",
                v -> importBackup()));

        TextView info = Cute.text(this,
                "Muse Multi Akun v" + Cute.versionName(this) + "\n"
                        + "Akun: " + Accounts.load(this).size() + " dari "
                        + Accounts.MAX_SLOTS + " slot · Tema: " + pal.name
                        + (pal.dark ? " (gelap)" : "") + "\n"
                        + "Tanpa kunci aktivasi, tanpa HWID. "
                        + "Sesi tiap akun tersimpan terpisah di HP ini.",
                13, pal.muted, false);
        info.setLineSpacing(0, 1.25f);
        info.setPadding(Cute.dp(this, 4), Cute.dp(this, 22), Cute.dp(this, 4), 0);
        col.addView(info);

        TextView wipe = Cute.pill(this, pal, "🗑 Hapus Semua Data",
                Color.WHITE, Color.parseColor("#C93A54"));
        wipe.setOnClickListener(v -> confirmWipeAll());
        Cute.pressable(wipe);
        LinearLayout.LayoutParams wLp = Cute.wrap();
        wLp.topMargin = Cute.dp(this, 18);
        col.addView(wipe, wLp);

        root.addView(scroll, new android.widget.FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        setContentView(root);
        for (int i = 0; i < col.getChildCount(); i++) {
            Cute.popIn(col.getChildAt(i), Math.min(i, 8) * 45L);
        }
    }

    private View menuRow(int iconKind, String title, String subtitle,
                         View.OnClickListener click) {
        LinearLayout row = Cute.card(this, pal);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(Cute.dp(this, 16), Cute.dp(this, 14),
                Cute.dp(this, 16), Cute.dp(this, 14));
        LinearLayout.LayoutParams rLp = Cute.wrap();
        rLp.topMargin = Cute.dp(this, 12);
        row.setLayoutParams(rLp);

        ServiceIconView iconView = new ServiceIconView(this, iconKind);
        iconView.setBackground(Cute.roundRect(pal.soft, Cute.dp(this, 16)));
        iconView.setPadding(Cute.dp(this, 7), Cute.dp(this, 7),
                Cute.dp(this, 7), Cute.dp(this, 7));
        row.addView(iconView, new LinearLayout.LayoutParams(
                Cute.dp(this, 48), Cute.dp(this, 48)));

        LinearLayout mid = new LinearLayout(this);
        mid.setOrientation(LinearLayout.VERTICAL);
        mid.setPadding(Cute.dp(this, 14), 0, Cute.dp(this, 6), 0);
        TextView t = Cute.text(this, title, 16, pal.text, true);
        t.setSingleLine(true);
        t.setEllipsize(android.text.TextUtils.TruncateAt.END);
        mid.addView(t);
        TextView s = Cute.text(this, subtitle, 12, pal.muted, false);
        s.setLineSpacing(0, 1.2f);
        s.setPadding(0, Cute.dp(this, 3), 0, 0);
        mid.addView(s);
        row.addView(mid, new LinearLayout.LayoutParams(0,
                ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        TextView chevron = Cute.text(this, "›", 22, pal.deep, true);
        chevron.setGravity(Gravity.CENTER);
        row.addView(chevron, new LinearLayout.LayoutParams(
                Cute.dp(this, 30), Cute.dp(this, 44)));
        row.setOnClickListener(click);
        Cute.pressable(row);
        return row;
    }

    // ---------- Tema ----------

    private void showThemePicker() {
        String[] names = new String[Palette.ALL.length + 1];
        for (int i = 0; i < Palette.ALL.length; i++) names[i] = Palette.ALL[i].name;
        names[Palette.ALL.length] = "🌙 Mode gelap: " + (pal.dark ? "Nyala" : "Mati");
        new CuteDialog(this, pal)
                .title("Tema Warna 🎨")
                .singleChoice(names, Palette.currentIndex(this), which -> {
                    if (which == Palette.ALL.length) {
                        Store.setDarkMode(this, !Store.darkMode(this));
                    } else {
                        Palette.save(this, which);
                    }
                    buildUi();
                })
                .buttons("Batal", null, null, null, false)
                .show();
    }

    // ---------- PIN ----------

    private void showPinMenu() {
        if (!Store.pinEnabled(this)) {
            setPinDialog();
            return;
        }
        new CuteDialog(this, pal)
                .title("Kunci PIN 🔒")
                .items(new String[]{"Ganti PIN", "Matikan kunci PIN"},
                        which -> {
                            if (which == 0) verifyThen(this::setPinDialog);
                            else verifyThen(() -> {
                                Store.clearPin(this);
                                Toast.makeText(this, "Kunci PIN dimatikan.",
                                        Toast.LENGTH_SHORT).show();
                                buildUi();
                            });
                        })
                .show();
    }

    private void verifyThen(Runnable ok) {
        EditText input = pinInput("PIN saat ini");
        new CuteDialog(this, pal)
                .title("Masukkan PIN Saat Ini")
                .content(input)
                .buttons("Batal", null, "Lanjut", () -> {
                    if (Store.checkPin(this, input.getText().toString())) {
                        ok.run();
                        return true;
                    }
                    Toast.makeText(this, "PIN salah.", Toast.LENGTH_SHORT).show();
                    return false;
                }, false)
                .show();
    }

    private void setPinDialog() {
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        EditText pin1 = pinInput("PIN baru (4-6 digit)");
        EditText pin2 = pinInput("Ulangi PIN baru");
        LinearLayout.LayoutParams p2Lp = Cute.wrap();
        p2Lp.topMargin = Cute.dp(this, 10);
        box.addView(pin1);
        box.addView(pin2, p2Lp);
        new CuteDialog(this, pal)
                .mascotHeader()
                .title("Atur Kunci PIN 🔒")
                .message("PIN diminta tiap app dibuka dari awal. "
                        + "Jangan sampai lupa — tidak ada jalan pintas memulihkannya "
                        + "selain hapus data app.")
                .content(box)
                .buttons("Batal", null, "Simpan", () -> {
                    String a = pin1.getText().toString();
                    String b = pin2.getText().toString();
                    if (!a.matches("\\d{4,6}")) {
                        Toast.makeText(this, "PIN harus 4-6 digit angka.",
                                Toast.LENGTH_LONG).show();
                        return false;
                    } else if (!a.equals(b)) {
                        Toast.makeText(this, "PIN ulangan tidak sama.",
                                Toast.LENGTH_LONG).show();
                        return false;
                    } else {
                        Store.setPin(this, a);
                        App.unlocked = true;
                        Toast.makeText(this, "Kunci PIN aktif.", Toast.LENGTH_SHORT).show();
                        buildUi();
                        return true;
                    }
                }, false)
                .show();
    }

    private EditText pinInput(String hint) {
        EditText input = CuteDialog.input(this, pal, hint);
        input.setInputType(InputType.TYPE_CLASS_NUMBER
                | InputType.TYPE_NUMBER_VARIATION_PASSWORD);
        input.setSingleLine(true);
        return input;
    }

    private LinearLayout wrapInput(EditText input) {
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(Cute.dp(this, 20), Cute.dp(this, 8), Cute.dp(this, 20), 0);
        box.addView(input);
        return box;
    }

    // ---------- Backup / Restore ----------

    private void exportBackup() {
        Intent intent = new Intent(Intent.ACTION_CREATE_DOCUMENT);
        intent.addCategory(Intent.CATEGORY_OPENABLE);
        intent.setType("application/json");
        intent.putExtra(Intent.EXTRA_TITLE, "muse-multi-akun-backup.json");
        try {
            startActivityForResult(intent, REQ_EXPORT);
        } catch (Exception e) {
            Toast.makeText(this, "Tidak ada aplikasi pemilih file.",
                    Toast.LENGTH_SHORT).show();
        }
    }

    private void importBackup() {
        Intent intent = new Intent(Intent.ACTION_OPEN_DOCUMENT);
        intent.addCategory(Intent.CATEGORY_OPENABLE);
        intent.setType("*/*");
        try {
            startActivityForResult(intent, REQ_IMPORT);
        } catch (Exception e) {
            Toast.makeText(this, "Tidak ada aplikasi pemilih file.",
                    Toast.LENGTH_SHORT).show();
        }
    }

    private String buildBackupJson() throws Exception {
        JSONObject root = new JSONObject();
        root.put("app", "Muse Multi Akun");
        root.put("backupVersion", 1);
        root.put("exportedAt", System.currentTimeMillis());
        JSONArray accounts = new JSONArray();
        for (Accounts.Account a : Accounts.load(this)) {
            JSONObject o = new JSONObject();
            o.put("name", a.name);
            o.put("slot", a.slot);
            o.put("fav", a.favorite);
            o.put("last", a.lastOpened);
            o.put("pin", a.pinUrl == null ? "" : a.pinUrl);
            Quota q = Quota.load(this, a.slot);
            if (q.hasData()) o.put("quota", q.toJson());
            String detected = SlotState.load(this, a.slot).detectedName;
            if (!detected.isEmpty()) o.put("detectedName", detected);
            accounts.put(o);
        }
        root.put("accounts", accounts);
        JSONArray notes = new JSONArray();
        for (Store.Note n : Store.loadNotes(this)) {
            JSONObject o = new JSONObject();
            o.put("title", n.title);
            o.put("body", n.body);
            o.put("ts", n.ts);
            notes.put(o);
        }
        root.put("notes", notes);
        root.put("tema", Palette.currentIndex(this));
        root.put("gelap", Store.darkMode(this));
        return root.toString(2);
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (resultCode != RESULT_OK || data == null || data.getData() == null) return;
        Uri uri = data.getData();
        if (requestCode == REQ_EXPORT) {
            try (OutputStream out = getContentResolver().openOutputStream(uri)) {
                if (out == null) throw new Exception("stream kosong");
                out.write(buildBackupJson().getBytes(StandardCharsets.UTF_8));
                Toast.makeText(this,
                        "Backup tersimpan. Ingat: sesi login tidak ikut backup.",
                        Toast.LENGTH_LONG).show();
            } catch (Exception e) {
                Toast.makeText(this, "Backup gagal: " + e.getMessage(),
                        Toast.LENGTH_LONG).show();
            }
        } else if (requestCode == REQ_IMPORT) {
            try {
                StringBuilder sb = new StringBuilder();
                try (InputStream in = getContentResolver().openInputStream(uri);
                     BufferedReader reader = new BufferedReader(
                             new InputStreamReader(in, StandardCharsets.UTF_8))) {
                    String line;
                    while ((line = reader.readLine()) != null) sb.append(line);
                }
                confirmRestore(new JSONObject(sb.toString()));
            } catch (Exception e) {
                Toast.makeText(this, "File backup tidak terbaca: " + e.getMessage(),
                        Toast.LENGTH_LONG).show();
            }
        }
    }

    private void confirmRestore(JSONObject root) {
        JSONArray accounts = root.optJSONArray("accounts");
        JSONArray notes = root.optJSONArray("notes");
        int nAccounts = accounts == null ? 0 : accounts.length();
        int nNotes = notes == null ? 0 : notes.length();
        if (!"Muse Multi Akun".equals(root.optString("app", "")) && nAccounts == 0) {
            Toast.makeText(this, "Ini bukan file backup Muse Multi Akun.",
                    Toast.LENGTH_LONG).show();
            return;
        }
        new CuteDialog(this, pal)
                .title("Restore Backup? 📂")
                .message("Isi backup: " + nAccounts + " akun, " + nNotes + " catatan.\n\n"
                        + "Daftar akun & catatan saat ini akan DITIMPA. "
                        + "Sesi login tidak ikut backup — akun hasil restore "
                        + "perlu login lagi di slotnya masing-masing.")
                .buttons("Batal", null, "Restore", () -> { doRestore(root); return true; }, true)
                .show();
    }

    private void doRestore(JSONObject root) {
        List<Accounts.Account> restored = new ArrayList<>();
        Set<Integer> usedSlots = new HashSet<>();
        JSONArray accounts = root.optJSONArray("accounts");
        if (accounts != null) {
            for (int i = 0; i < accounts.length() && restored.size() < Accounts.MAX_SLOTS; i++) {
                JSONObject o = accounts.optJSONObject(i);
                if (o == null) continue;
                int slot = o.optInt("slot", 0);
                if (slot < 1 || slot > Accounts.MAX_SLOTS || usedSlots.contains(slot)) {
                    slot = Accounts.freeSlot(restored);
                    if (slot < 0) break;
                }
                usedSlots.add(slot);
                Accounts.Account a = new Accounts.Account(
                        o.optString("name", "Akun " + slot), slot);
                a.favorite = o.optBoolean("fav", false);
                a.lastOpened = o.optLong("last", 0L);
                a.pinUrl = o.optString("pin", "");
                JSONObject quotaJson = o.optJSONObject("quota");
                if (quotaJson != null) {
                    Quota q = Quota.fromJson(quotaJson);
                    if (q.hasData()) Quota.save(this, slot, q);
                }
                String detected = SlotState.validName(
                        o.optString("detectedName", ""));
                if (!detected.isEmpty()) {
                    SlotState st = SlotState.load(this, slot);
                    st.detectedName = detected;
                    SlotState.save(this, slot, st);
                }
                restored.add(a);
            }
        }
        Accounts.save(this, restored);

        List<Store.Note> notes = new ArrayList<>();
        JSONArray notesArr = root.optJSONArray("notes");
        if (notesArr != null) {
            for (int i = 0; i < notesArr.length(); i++) {
                JSONObject o = notesArr.optJSONObject(i);
                if (o == null) continue;
                notes.add(new Store.Note(o.optString("title", ""),
                        o.optString("body", ""), o.optLong("ts", i)));
            }
        }
        Store.saveNotes(this, notes);
        int tema = root.optInt("tema", 0);
        if (tema >= 0 && tema < Palette.ALL.length) Palette.save(this, tema);
        Store.setDarkMode(this, root.optBoolean("gelap", false));
        Toast.makeText(this, "Restore selesai: " + restored.size() + " akun, "
                + notes.size() + " catatan.", Toast.LENGTH_LONG).show();
        buildUi();
    }

    // ---------- Hapus semua ----------

    private void confirmWipeAll() {
        new CuteDialog(this, pal)
                .title("Hapus semua data?")
                .message("Semua akun beserta sesi login, catatan, antrean broadcast, "
                        + "dan kunci PIN dihapus dari HP. Akun Muse-nya sendiri tetap ada. "
                        + "Tindakan ini tidak bisa dibatalkan.")
                .buttons("Batal", null, "Hapus semua", () -> {
                    for (Accounts.Account a : Accounts.load(this)) {
                        Accounts.wipeProfile(this, a.slot);
                        Quota.clear(this, a.slot);
                        SlotState.clear(this, a.slot);
                        Notif.cancelAll(this, a.slot);
                    }
                    Accounts.save(this, new ArrayList<>());
                    Store.saveNotes(this, new ArrayList<>());
                    Store.clearBroadcast(this);
                    Store.clearPin(this);
                    Toast.makeText(this, "Semua data dihapus.", Toast.LENGTH_SHORT).show();
                    buildUi();
                    return true;
                }, true)
                .show();
    }
}
