package id.andri.musemulti;

import android.app.Activity;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.Intent;
import android.graphics.Color;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import java.util.ArrayList;
import java.util.List;

/**
 * Broadcast: satu pesan buat banyak akun. Pesan disalin ke clipboard dan
 * akun dibuka satu per satu — tempelnya manual di kolom chat Muse
 * (tidak ada injeksi script ke muse.ai).
 */
public class BroadcastActivity extends Activity {
    private Palette pal;
    private EditText messageInput;
    private final List<CheckBox> checks = new ArrayList<>();
    private final List<Accounts.Account> targets = new ArrayList<>();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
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
        LinearLayout col = new LinearLayout(this);
        col.setOrientation(LinearLayout.VERTICAL);
        col.setPadding(Cute.dp(this, 18), Cute.dp(this, 26),
                Cute.dp(this, 18), Cute.dp(this, 120));
        scroll.addView(col);
        root.addView(scroll, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));

        col.addView(Cute.header(this, pal, "Broadcast 📣"));
        TextView sub = Cute.text(this,
                "Tulis satu pesan, pilih akun tujuan. Pesan disalin ke clipboard lalu "
                        + "akun dibuka satu per satu — di dalam akun, tempel manual "
                        + "ke kolom chat Muse, kirim, lalu balik buat lanjut akun berikutnya.",
                13, pal.muted, false);
        sub.setLineSpacing(0, 1.2f);
        sub.setPadding(0, Cute.dp(this, 10), 0, 0);
        col.addView(sub);

        LinearLayout msgCard = Cute.card(this, pal);
        msgCard.setOrientation(LinearLayout.VERTICAL);
        LinearLayout.LayoutParams mLp = Cute.wrap();
        mLp.topMargin = Cute.dp(this, 16);
        msgCard.setLayoutParams(mLp);
        messageInput = new EditText(this);
        messageInput.setHint("Tulis pesan broadcast di sini...");
        messageInput.setHintTextColor(pal.muted);
        messageInput.setTextColor(pal.text);
        messageInput.setTextSize(15);
        messageInput.setMinLines(4);
        messageInput.setGravity(Gravity.TOP);
        messageInput.setBackgroundColor(Color.TRANSPARENT);
        String existing = Store.broadcastMsg(this);
        if (!existing.isEmpty() && !Store.broadcastQueue(this).isEmpty()) {
            messageInput.setText(existing);
        }
        msgCard.addView(messageInput);
        col.addView(msgCard);

        TextView label = Cute.text(this, "Akun tujuan", 16, pal.deep, true);
        label.setPadding(0, Cute.dp(this, 20), 0, Cute.dp(this, 4));
        col.addView(label);

        List<Accounts.Account> accounts = Accounts.load(this);
        if (accounts.isEmpty()) {
            col.addView(Cute.emptyState(this, pal,
                    "Belum ada akun.\nTambah akun dulu di beranda ya."));
        }
        int rowIndex = 0;
        for (Accounts.Account a : accounts) {
            LinearLayout row = Cute.card(this, pal);
            row.setOrientation(LinearLayout.HORIZONTAL);
            row.setGravity(Gravity.CENTER_VERTICAL);
            row.setPadding(Cute.dp(this, 14), Cute.dp(this, 10),
                    Cute.dp(this, 14), Cute.dp(this, 10));
            LinearLayout.LayoutParams rLp = Cute.wrap();
            rLp.topMargin = Cute.dp(this, 10);
            row.setLayoutParams(rLp);
            MascotView avatar = new MascotView(this, pal, a.name, a.slot);
            LinearLayout.LayoutParams avLp = new LinearLayout.LayoutParams(
                    Cute.dp(this, 44), Cute.dp(this, 44));
            avLp.rightMargin = Cute.dp(this, 10);
            row.addView(avatar, avLp);
            CheckBox cb = new CheckBox(this);
            cb.setChecked(true);
            cb.setButtonTintList(android.content.res.ColorStateList.valueOf(pal.primaryBtn));
            row.addView(cb, new LinearLayout.LayoutParams(Cute.dp(this, 44), Cute.dp(this, 44)));
            TextView name = Cute.text(this, a.name, 15, pal.text, true);
            name.setSingleLine(true);
            name.setEllipsize(android.text.TextUtils.TruncateAt.END);
            name.setPadding(Cute.dp(this, 6), 0, 0, 0);
            row.addView(name, new LinearLayout.LayoutParams(0,
                    ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
            TextView slot = Cute.text(this, "Slot " + a.slot, 12, pal.muted, false);
            slot.setSingleLine(true);
            row.addView(slot);
            row.setOnClickListener(v -> cb.setChecked(!cb.isChecked()));
            Cute.pressable(row);
            checks.add(cb);
            targets.add(a);
            col.addView(row);
            Cute.popIn(row, Math.min(rowIndex++, 8) * 45L);
        }

        TextView start = Cute.pill(this, pal,
                "📋 Salin & Buka Akun Berikutnya", Color.WHITE, pal.primaryBtn);
        start.setOnClickListener(v -> startBroadcast());
        Cute.pressable(start);
        FrameLayout.LayoutParams sLp = new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, Cute.dp(this, 54));
        sLp.gravity = Gravity.BOTTOM;
        sLp.setMargins(Cute.dp(this, 18), 0, Cute.dp(this, 18), Cute.dp(this, 18));
        root.addView(start, sLp);

        setContentView(root);
    }

    private void startBroadcast() {
        String msg = messageInput.getText().toString().trim();
        if (msg.isEmpty()) {
            Toast.makeText(this, "Pesan broadcast masih kosong.", Toast.LENGTH_SHORT).show();
            return;
        }
        List<Integer> queue = new ArrayList<>();
        for (int i = 0; i < targets.size(); i++) {
            if (checks.get(i).isChecked()) queue.add(targets.get(i).slot);
        }
        if (queue.isEmpty()) {
            Toast.makeText(this, "Pilih minimal satu akun tujuan.", Toast.LENGTH_SHORT).show();
            return;
        }
        Store.saveBroadcast(this, msg, queue);
        openNext(this);
        finish();
    }

    /**
     * Salin pesan, keluarkan akun pertama dari antrean, buka akun itu.
     * Dipakai BroadcastActivity dan banner lanjut di beranda.
     * @return true kalau ada akun yang dibuka.
     */
    public static boolean openNext(Activity from) {
        List<Integer> queue = Store.broadcastQueue(from);
        String msg = Store.broadcastMsg(from);
        if (queue.isEmpty() || msg.isEmpty()) return false;
        int slot = queue.remove(0);
        Store.saveBroadcast(from, msg, queue);

        ClipboardManager cm = (ClipboardManager)
                from.getSystemService(Context.CLIPBOARD_SERVICE);
        if (cm != null) cm.setPrimaryClip(ClipData.newPlainText("broadcast", msg));

        String name = "Akun " + slot;
        List<Accounts.Account> accounts = Accounts.load(from);
        for (Accounts.Account a : accounts) {
            if (a.slot == slot) {
                name = a.name;
                a.lastOpened = System.currentTimeMillis();
            }
        }
        Accounts.save(from, accounts);
        try {
            Class<?> cls = Class.forName("id.andri.musemulti.Slot" + slot + "Activity");
            Intent intent = new Intent(from, cls);
            intent.putExtra("name", name);
            intent.putExtra("slot", slot);
            intent.putExtra("broadcast_msg", msg);
            intent.putExtra("broadcast_sisa", queue.size());
            Cute.go(from, intent);
            Toast.makeText(from, "Pesan tersalin. Tempel manual di chat "
                    + name + ", lalu balik buat lanjut"
                    + (queue.isEmpty() ? " (ini akun terakhir)." :
                    " (" + queue.size() + " akun lagi)."), Toast.LENGTH_LONG).show();
            return true;
        } catch (ClassNotFoundException e) {
            Toast.makeText(from, "Slot " + slot + " tidak tersedia.",
                    Toast.LENGTH_LONG).show();
            return false;
        }
    }
}
