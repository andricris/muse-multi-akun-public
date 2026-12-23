package id.andri.musemulti;

import android.app.Activity;
import android.content.Intent;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.HorizontalScrollView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.ImageView;
import android.widget.Toast;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.hardware.biometrics.BiometricPrompt;
import android.os.CancellationSignal;
import android.text.InputType;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;

/**
 * Beranda cute pastel: sapaan + maskot, kartu total slot (donut), cari akun,
 * chip filter, kartu akun membulat, bottom nav membulat.
 * Gaya terinspirasi referensi andri; maskot/branding orisinal sendiri.
 */
public class MainActivity extends Activity {
    private Palette pal;
    private List<Accounts.Account> accounts = new ArrayList<>();
    private String filter = "semua"; // semua | favorit | sudah | belum
    private String query = "";

    private LinearLayout listBox;
    private TextView chipCount, slotInfo, donutPct, akunCount;
    private DonutView donut;
    private LinearLayout chipRow;
    private LinearLayout broadcastBanner;
    private TextView[] navLabels;
    private boolean donutAnimated = false;
    private boolean firstRender = true;
    private int pendingOpenSlot = -1; // dari ketuk notifikasi badge (v3.0)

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
        col.setPadding(dp(18), dp(26), dp(18), dp(148));
        scroll.addView(col);
        root.addView(scroll, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));

        View greeting = buildGreeting();
        View slotCard = buildSlotCard();
        col.addView(greeting);
        col.addView(slotCard);
        View stackCard = buildStackCard();
        col.addView(stackCard);
        Cute.popIn(greeting, 0);
        Cute.popIn(slotCard, 70);
        Cute.popIn(stackCard, 140);
        broadcastBanner = new LinearLayout(this);
        broadcastBanner.setOrientation(LinearLayout.VERTICAL);
        col.addView(broadcastBanner);
        col.addView(buildSearch());
        col.addView(buildListHeader());
        chipRow = new LinearLayout(this);
        chipRow.setOrientation(LinearLayout.HORIZONTAL);
        HorizontalScrollView chipScroll = new HorizontalScrollView(this);
        chipScroll.setHorizontalScrollBarEnabled(false);
        chipScroll.setFadingEdgeLength(dp(36));
        chipScroll.setHorizontalFadingEdgeEnabled(true);
        chipScroll.addView(chipRow);
        LinearLayout.LayoutParams csLp = wrap();
        csLp.topMargin = dp(12);
        col.addView(chipScroll, csLp);

        listBox = new LinearLayout(this);
        listBox.setOrientation(LinearLayout.VERTICAL);
        LinearLayout.LayoutParams lbLp = wrap();
        lbLp.topMargin = dp(10);
        col.addView(listBox, lbLp);

        root.addView(buildBottomNav());
        setContentView(root);
        refresh();
        maybePinGate();
        handleOpenIntent(getIntent());
    }

    @Override
    protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        setIntent(intent);
        handleOpenIntent(intent);
    }

    /** Ketuk notifikasi badge: buka slotnya, tetap lewat kunci PIN. */
    private void handleOpenIntent(Intent intent) {
        if (intent == null) return;
        int slot = intent.getIntExtra("open_slot", -1);
        if (slot < 1) return;
        intent.removeExtra("open_slot");
        pendingOpenSlot = slot;
        openPendingSlot();
    }

    private void openPendingSlot() {
        if (pendingOpenSlot < 1) return;
        if (Store.pinEnabled(this) && !App.unlocked) return; // tunggu PIN
        int slot = pendingOpenSlot;
        pendingOpenSlot = -1;
        accounts = Accounts.load(this);
        for (Accounts.Account a : accounts) {
            if (a.slot == slot) {
                openAccount(a);
                return;
            }
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        // Tema/mode gelap bisa berubah dari layar Atur.
        if (Store.darkMode(this) != pal.dark
                || !Palette.ALL[Palette.currentIndex(this)].name.equals(pal.name)) {
            recreate();
            return;
        }
        refresh();
        openPendingSlot();
        maybeAskNotifPermission();
    }

    /**
     * Izin notifikasi badge (Android 13+): ditanya sekali dengan dialog
     * penjelasan saat sudah ada akun. Ditolak pun app tetap jalan —
     * badge di kartu tetap tampil, hanya notifikasi yang tidak muncul.
     */
    private void maybeAskNotifPermission() {
        if (android.os.Build.VERSION.SDK_INT < 33) return;
        if (Notif.permitted(this) || Store.notifAsked(this)) return;
        if (accounts.isEmpty()) return;
        if (Store.pinEnabled(this) && !App.unlocked) return;
        Store.setNotifAsked(this);
        new CuteDialog(this, pal)
                .mascotHeader()
                .title("Notifikasi badge akun 🔔")
                .message("Biar approval tertunda dan balasan baru dari akun "
                        + "Muse lain langsung kelihatan, app perlu izin "
                        + "notifikasi. Badge di kartu Beranda tetap tampil "
                        + "walau izin ini ditolak.")
                .buttons("Nanti saja", null, "Izinkan", () -> {
                    requestPermissions(new String[]{
                            android.Manifest.permission.POST_NOTIFICATIONS},
                            1003);
                    return true;
                }, false)
                .show();
    }

    // ---------- Bagian-bagian UI ----------

    private View buildGreeting() {
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        LinearLayout.LayoutParams boxLp = wrap();
        boxLp.topMargin = dp(4);
        box.setLayoutParams(boxLp);

        LinearLayout top = hRow();
        top.setGravity(Gravity.CENTER_VERTICAL);
        LinearLayout left = new LinearLayout(this);
        left.setOrientation(LinearLayout.VERTICAL);
        LinearLayout haloRow = hRow();
        haloRow.setGravity(Gravity.CENTER_VERTICAL);
        TextView halo = text("Halo!", 24, pal.deep, true);
        halo.setSingleLine(true);
        halo.setAutoSizeTextTypeUniformWithConfiguration(15, 24, 1,
                android.util.TypedValue.COMPLEX_UNIT_SP);
        haloRow.addView(halo, new LinearLayout.LayoutParams(0,
                ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        ImageView heart = new ImageView(this);
        heart.setImageResource(R.drawable.heart);
        LinearLayout.LayoutParams heartLp = new LinearLayout.LayoutParams(dp(30), dp(26));
        heartLp.leftMargin = dp(6);
        haloRow.addView(heart, heartLp);
        Cute.pulse(heart);
        left.addView(haloRow);
        TextView sub = text("Selamat datang di laci\nakun Muse kita~", 13, pal.muted, false);
        sub.setLineSpacing(0, 1.2f);
        sub.setPadding(0, dp(4), dp(8), 0);
        left.addView(sub);
        top.addView(left, new LinearLayout.LayoutParams(0,
                ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        CircleImageView mascot = new CircleImageView(this);
        mascot.setImageResource(R.drawable.mascot);
        mascot.setElevation(dp(4));
        top.addView(mascot, new LinearLayout.LayoutParams(dp(98), dp(98)));
        Cute.floatLoop(mascot, 5, 2000);
        box.addView(top);

        LinearLayout chips = hRow();
        LinearLayout.LayoutParams chipsLp = wrap();
        chipsLp.topMargin = dp(12);
        chips.setLayoutParams(chipsLp);
        chipCount = pill("👥 0 Akun", pal.deep, pal.card);
        chips.addView(chipCount, new LinearLayout.LayoutParams(0, dp(40), 1f));
        TextView safe = pill("🛡 Tersimpan aman", pal.deep, pal.card);
        LinearLayout.LayoutParams safeLp = new LinearLayout.LayoutParams(0, dp(40), 1.25f);
        safeLp.leftMargin = dp(8);
        chips.addView(safe, safeLp);
        box.addView(chips);
        return box;
    }

    private View buildSlotCard() {
        LinearLayout card = card();
        card.setOrientation(LinearLayout.HORIZONTAL);
        card.setGravity(Gravity.CENTER_VERTICAL);
        card.setPadding(dp(14), dp(16), dp(14), dp(16));
        LinearLayout.LayoutParams cLp = wrap();
        cLp.topMargin = dp(18);
        card.setLayoutParams(cLp);

        FrameLayout donutBox = new FrameLayout(this);
        donut = new DonutView(this, pal);
        donutBox.addView(donut, new FrameLayout.LayoutParams(dp(78), dp(78)));
        LinearLayout center = new LinearLayout(this);
        center.setOrientation(LinearLayout.VERTICAL);
        center.setGravity(Gravity.CENTER);
        donutPct = text("0%", 18, pal.deep, true);
        donutPct.setGravity(Gravity.CENTER);
        donutPct.setSingleLine(true);
        TextView terpakai = text("terpakai", 10, pal.muted, false);
        terpakai.setGravity(Gravity.CENTER);
        terpakai.setSingleLine(true);
        center.addView(donutPct);
        center.addView(terpakai);
        FrameLayout.LayoutParams centerLp = new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        centerLp.gravity = Gravity.CENTER;
        donutBox.addView(center, centerLp);
        card.addView(donutBox, new LinearLayout.LayoutParams(dp(78), dp(78)));

        LinearLayout mid = new LinearLayout(this);
        mid.setOrientation(LinearLayout.VERTICAL);
        mid.setPadding(dp(12), 0, dp(8), 0);
        TextView slotTitle = text("Total Slot", 18, pal.text, true);
        slotTitle.setSingleLine(true);
        slotTitle.setEllipsize(android.text.TextUtils.TruncateAt.END);
        mid.addView(slotTitle);
        slotInfo = text("0 dari " + Accounts.MAX_SLOTS + " slot", 12, pal.muted, false);
        slotInfo.setSingleLine(true);
        slotInfo.setEllipsize(android.text.TextUtils.TruncateAt.END);
        slotInfo.setPadding(0, dp(2), 0, dp(7));
        mid.addView(slotInfo);
        mid.addView(legendDot(pal.primary, "Terpakai"));
        mid.addView(legendDot(Color.parseColor("#9575CD"), "Favorit"));
        mid.addView(legendDot(Color.parseColor("#43A047"), "Aman"));
        card.addView(mid, new LinearLayout.LayoutParams(0,
                ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        TextView kelola = pill("Kelola", Color.WHITE, pal.primaryBtn);
        kelola.setGravity(Gravity.CENTER);
        kelola.setTextSize(13);
        kelola.setPadding(0, 0, 0, 0);
        kelola.setOnClickListener(v -> showManage());
        Cute.pressable(kelola);
        card.addView(kelola, new LinearLayout.LayoutParams(dp(76), dp(44)));
        return card;
    }

    /** Pintasan panel Status Stack (v2.4): layanan VPS, antrean bridge, analitik. */
    private View buildStackCard() {
        LinearLayout card = card();
        card.setOrientation(LinearLayout.HORIZONTAL);
        card.setGravity(Gravity.CENTER_VERTICAL);
        card.setPadding(dp(16), dp(14), dp(16), dp(14));
        LinearLayout.LayoutParams cLp = wrap();
        cLp.topMargin = dp(14);
        card.setLayoutParams(cLp);

        ServiceIconView icon = new ServiceIconView(this, ServiceIconView.STACK);
        icon.setBackground(roundRect(pal.soft, dp(16)));
        icon.setPadding(dp(7), dp(7), dp(7), dp(7));
        card.addView(icon, new LinearLayout.LayoutParams(dp(46), dp(46)));

        LinearLayout mid = new LinearLayout(this);
        mid.setOrientation(LinearLayout.VERTICAL);
        mid.setPadding(dp(14), 0, dp(8), 0);
        TextView title = text("Status Stack", 16, pal.text, true);
        title.setSingleLine(true);
        title.setEllipsize(android.text.TextUtils.TruncateAt.END);
        mid.addView(title);
        TextView sub = text("Bridge, gateway, router & analitik",
                12, pal.muted, false);
        sub.setPadding(0, dp(3), 0, 0);
        mid.addView(sub);
        card.addView(mid, new LinearLayout.LayoutParams(0,
                ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        TextView chevron = text("›", 22, pal.deep, true);
        chevron.setGravity(Gravity.CENTER);
        card.addView(chevron, new LinearLayout.LayoutParams(dp(30), dp(44)));

        card.setOnClickListener(v ->
                Cute.go(this, new Intent(this, StackActivity.class)));
        Cute.pressable(card);
        return card;
    }

    private View buildSearch() {
        LinearLayout bar = hRow();
        bar.setBackground(roundRect(pal.card, dp(26)));
        bar.setElevation(dp(2));
        bar.setPadding(dp(18), 0, dp(18), 0);
        bar.setGravity(Gravity.CENTER_VERTICAL);
        LinearLayout.LayoutParams bLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(52));
        bLp.topMargin = dp(16);
        bar.setLayoutParams(bLp);
        bar.addView(text("🔍", 15, pal.muted, false));
        EditText input = new EditText(this);
        input.setHint("Cari akun...");
        input.setHintTextColor(pal.muted);
        input.setTextColor(pal.text);
        input.setTextSize(15);
        input.setBackgroundColor(Color.TRANSPARENT);
        input.setSingleLine(true);
        input.setPadding(dp(10), 0, 0, 0);
        input.addTextChangedListener(new TextWatcher() {
            public void beforeTextChanged(CharSequence s, int a, int b, int c) {}
            public void onTextChanged(CharSequence s, int a, int b, int c) {
                query = s.toString().trim().toLowerCase(Locale.ROOT);
                renderList();
            }
            public void afterTextChanged(Editable s) {}
        });
        bar.addView(input, new LinearLayout.LayoutParams(0,
                ViewGroup.LayoutParams.MATCH_PARENT, 1f));
        return bar;
    }

    private View buildListHeader() {
        LinearLayout row = hRow();
        row.setGravity(Gravity.CENTER_VERTICAL);
        LinearLayout.LayoutParams rLp = wrap();
        rLp.topMargin = dp(22);
        row.setLayoutParams(rLp);
        TextView listTitle = text("Akun Saya", 20, pal.deep, true);
        listTitle.setSingleLine(true);
        listTitle.setEllipsize(android.text.TextUtils.TruncateAt.END);
        row.addView(listTitle,
                new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        akunCount = text("0 akun", 13, pal.deep, true);
        akunCount.setSingleLine(true);
        akunCount.setPadding(dp(8), 0, 0, 0);
        row.addView(akunCount);
        return row;
    }

    private View buildBottomNav() {
        FrameLayout wrapNav = new FrameLayout(this);
        FrameLayout.LayoutParams wLp = new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        wLp.gravity = Gravity.BOTTOM;
        wLp.setMargins(dp(16), 0, dp(16), dp(14));
        wrapNav.setLayoutParams(wLp);

        LinearLayout nav = hRow();
        nav.setBackground(roundRect(pal.card, dp(34)));
        nav.setElevation(dp(8));
        nav.setPadding(dp(8), dp(8), dp(8), dp(8));
        nav.setGravity(Gravity.CENTER_VERTICAL);

        String[][] items = {
                {"🏠", "Beranda"}, {"⭐", "Favorit"}, {"+", ""},
                {"📝", "Catatan"}, {"⚙", "Atur"}};
        navLabels = new TextView[items.length];
        for (int i = 0; i < items.length; i++) {
            final int idx = i;
            if (i == 2) {
                TextView plus = circleButton("+", 30, Color.WHITE, pal.primaryBtn);
                plus.setContentDescription("Tambah akun");
                plus.setElevation(dp(6));
                plus.setOnClickListener(v -> addAccount());
                Cute.pressable(plus);
                LinearLayout.LayoutParams pLp = new LinearLayout.LayoutParams(dp(56), dp(56));
                pLp.setMargins(dp(6), 0, dp(6), 0);
                nav.addView(plus, pLp);
                navLabels[i] = plus;
                continue;
            }
            LinearLayout item = new LinearLayout(this);
            item.setOrientation(LinearLayout.VERTICAL);
            item.setGravity(Gravity.CENTER);
            item.setPadding(0, dp(6), 0, dp(6));
            TextView icon = text(items[i][0], 18, pal.muted, false);
            icon.setGravity(Gravity.CENTER);
            icon.setSingleLine(true);
            TextView label = text(items[i][1], 11, pal.muted, true);
            label.setGravity(Gravity.CENTER);
            label.setSingleLine(true);
            label.setEllipsize(android.text.TextUtils.TruncateAt.END);
            item.addView(icon);
            item.addView(label);
            navLabels[i] = label;
            item.setOnClickListener(v -> onNav(idx));
            Cute.pressable(item);
            nav.addView(item, new LinearLayout.LayoutParams(0,
                    ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        }
        wrapNav.addView(nav);
        wrapNav.setTranslationY(dp(90));
        wrapNav.animate().translationY(0).setStartDelay(200).setDuration(420)
                .setInterpolator(new android.view.animation.DecelerateInterpolator())
                .start();
        return wrapNav;
    }

    private void onNav(int idx) {
        if (idx == 0) {
            filter = "semua";
            refresh();
        } else if (idx == 1) {
            filter = "favorit";
            refresh();
        } else if (idx == 3) {
            Cute.go(this, new Intent(this, NotesActivity.class));
        } else if (idx == 4) {
            Cute.go(this, new Intent(this, MenuActivity.class));
        }
    }

    // ---------- Render daftar ----------

    private void refresh() {
        accounts = Accounts.load(this);
        int total = accounts.size();
        chipCount.setText("👥 " + total + " Akun");
        slotInfo.setText(total + " dari " + Accounts.MAX_SLOTS + " slot");
        int pct = Math.round(100f * total / Accounts.MAX_SLOTS);
        donutPct.setText(pct + "%");
        if (!donutAnimated) {
            donutAnimated = true;
            donut.animateTo((float) total / Accounts.MAX_SLOTS);
        } else {
            donut.setFraction((float) total / Accounts.MAX_SLOTS);
        }
        akunCount.setText(total + " akun");
        renderChips();
        renderBroadcastBanner();
        renderList();
        if (navLabels != null) {
            navLabels[0].setTextColor("semua".equals(filter) ? pal.deep : pal.muted);
            navLabels[1].setTextColor("favorit".equals(filter) ? pal.deep : pal.muted);
        }
    }

    private void renderChips() {
        chipRow.removeAllViews();
        String[][] defs = {
                {"semua", "Semua"}, {"favorit", "⭐ Favorit"},
                {"sudah", "● Sudah"}, {"belum", "○ Belum"}};
        for (String[] d : defs) {
            boolean active = d[0].equals(filter);
            TextView chip = pill(d[1], active ? Color.WHITE : pal.deep,
                    active ? pal.primaryBtn : pal.card);
            chip.setTextSize(12);
            chip.setPadding(dp(14), 0, dp(14), 0);
            final String f = d[0];
            chip.setOnClickListener(v -> {
                filter = f;
                refresh();
            });
            Cute.pressable(chip);
            LinearLayout.LayoutParams cLp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT, dp(44));
            cLp.rightMargin = dp(6);
            chipRow.addView(chip, cLp);
        }
    }

    private void renderList() {
        listBox.removeAllViews();
        List<Accounts.Account> shown = new ArrayList<>();
        for (Accounts.Account a : accounts) {
            if ("favorit".equals(filter) && !a.favorite) continue;
            if ("sudah".equals(filter) && a.lastOpened == 0) continue;
            if ("belum".equals(filter) && a.lastOpened != 0) continue;
            if (!query.isEmpty()
                    && !a.name.toLowerCase(Locale.ROOT).contains(query)
                    && !SlotState.load(this, a.slot).detectedName
                            .toLowerCase(Locale.ROOT).contains(query)) continue;
            shown.add(a);
        }
        if (shown.isEmpty()) {
            listBox.addView(Cute.emptyState(this, pal, accounts.isEmpty()
                    ? "Belum ada akun.\nTekan tombol + di bawah buat nambah akun pertama,\nlalu login Muse di dalamnya."
                    : "Nggak ada akun yang cocok sama filter / pencarian ini."));
            return;
        }
        for (int i = 0; i < shown.size(); i++) {
            View cardView = accountCard(shown.get(i));
            listBox.addView(cardView);
            Cute.popIn(cardView, Math.min(i, 8) * 45L);
        }
    }

    private View accountCard(final Accounts.Account a) {
        LinearLayout card = card();
        card.setOrientation(LinearLayout.HORIZONTAL);
        card.setGravity(Gravity.CENTER_VERTICAL);
        card.setPadding(dp(16), dp(14), dp(16), dp(14));
        LinearLayout.LayoutParams cLp = wrap();
        cLp.bottomMargin = dp(12);
        card.setLayoutParams(cLp);

        FrameLayout avatarBox = new FrameLayout(this);
        MascotView avatar = new MascotView(this, pal, a.name, a.slot);
        avatarBox.addView(avatar, new FrameLayout.LayoutParams(dp(56), dp(56)));
        TextView badge = text(String.format(Locale.ROOT, "%02d", a.slot), 10,
                Color.WHITE, true);
        badge.setBackground(roundRect(pal.primaryBtn, dp(10)));
        badge.setPadding(dp(7), dp(2), dp(7), dp(2));
        FrameLayout.LayoutParams bLp = new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        bLp.gravity = Gravity.BOTTOM | Gravity.END;
        avatarBox.addView(badge, bLp);
        card.addView(avatarBox);

        LinearLayout mid = new LinearLayout(this);
        mid.setOrientation(LinearLayout.VERTICAL);
        mid.setPadding(dp(14), 0, dp(6), 0);
        TextView nameView = text(a.name, 16, pal.text, true);
        nameView.setSingleLine(true);
        nameView.setEllipsize(android.text.TextUtils.TruncateAt.END);
        mid.addView(nameView);
        SlotState slotState = SlotState.load(this, a.slot);
        if (!slotState.detectedName.isEmpty()
                && !slotState.detectedName.equalsIgnoreCase(a.name)) {
            TextView detected = text("Muse: " + slotState.detectedName,
                    12, pal.deep, false);
            detected.setSingleLine(true);
            detected.setEllipsize(android.text.TextUtils.TruncateAt.END);
            detected.setPadding(0, dp(2), 0, 0);
            mid.addView(detected);
        }
        boolean opened = a.lastOpened != 0;
        TextView status = text((opened ? "● Terakhir dibuka " + formatTime(a.lastOpened)
                        : "○ Belum dibuka"),
                12, opened ? Color.parseColor(pal.dark ? "#7CE3A1" : "#27795A") : pal.muted, false);
        status.setPadding(0, dp(4), 0, 0);
        status.setSingleLine(true);
        status.setEllipsize(android.text.TextUtils.TruncateAt.END);
        mid.addView(status);
        View badgeRow = badgeRow(slotState);
        if (badgeRow != null) mid.addView(badgeRow);
        mid.addView(quotaSection(a));
        card.addView(mid, new LinearLayout.LayoutParams(0,
                ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        if (a.pinUrl != null && !a.pinUrl.isEmpty()) {
            TextView pin = text("📌", 17, pal.deep, false);
            pin.setGravity(Gravity.CENTER);
            pin.setBackground(roundRect(pal.soft, dp(22)));
            Cute.pressable(pin);
            pin.setContentDescription("Buka tautan pin " + a.name);
            pin.setOnClickListener(v -> openAccount(a, a.pinUrl));
            LinearLayout.LayoutParams pinLp = new LinearLayout.LayoutParams(dp(44), dp(44));
            pinLp.rightMargin = dp(4);
            card.addView(pin, pinLp);
        }

        TextView star = text(a.favorite ? "★" : "☆", 22,
                a.favorite ? Color.parseColor(pal.dark ? "#F5A623" : "#C77400") : pal.muted, false);
        star.setGravity(Gravity.CENTER);
        star.setContentDescription(a.favorite ? "Hapus dari favorit" : "Jadikan favorit");
        star.setOnClickListener(v -> {
            a.favorite = !a.favorite;
            Accounts.save(this, accounts);
            refresh();
        });
        Cute.pressable(star);
        card.addView(star, new LinearLayout.LayoutParams(dp(44), dp(44)));

        TextView chevron = circleButton("›", 20, pal.deep, pal.soft);
        card.addView(chevron, new LinearLayout.LayoutParams(dp(44), dp(44)));

        card.setOnClickListener(v -> openAccount(a));
        Cute.pressable(card);
        card.setOnLongClickListener(v -> {
            showAccountMenu(a);
            return true;
        });
        return card;
    }

    // ---------- Badge approval/pesan/sesi di kartu akun (v3.0) ----------

    private TextView badgePill(String label, int textColor, int bgColor) {
        TextView t = text(label, 11, textColor, true);
        t.setBackground(roundRect(bgColor, dp(11)));
        t.setPadding(dp(8), dp(3), dp(8), dp(3));
        t.setSingleLine(true);
        t.setEllipsize(android.text.TextUtils.TruncateAt.END);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT,
                ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.rightMargin = dp(6);
        t.setLayoutParams(lp);
        return t;
    }

    /**
     * Satu baris badge rapi: approval (oranye), pesan belum dibaca
     * (primary), status sesi (merah bila kedaluwarsa, hijau bila aktif).
     * Null bila tidak ada yang perlu ditampilkan.
     */
    private View badgeRow(SlotState st) {
        boolean expired = "expired".equals(st.session);
        boolean live = "live".equals(st.session);
        if (st.approvals <= 0 && st.unread <= 0 && !expired && !live) {
            return null;
        }
        LinearLayout row = hRow();
        row.setGravity(Gravity.CENTER_VERTICAL);
        LinearLayout.LayoutParams rLp = wrap();
        rLp.topMargin = dp(6);
        row.setLayoutParams(rLp);
        if (st.approvals > 0) {
            row.addView(badgePill("⚠ " + st.approvals + " approval",
                    Color.WHITE,
                    Color.parseColor(pal.dark ? "#B45309" : "#C2410C")));
        }
        if (st.unread > 0) {
            row.addView(badgePill("✉ " + st.unread + " pesan baru",
                    Color.WHITE, pal.primaryBtn));
        }
        if (expired) {
            row.addView(badgePill("sesi kedaluwarsa", Color.WHITE,
                    Color.parseColor(pal.dark ? "#B91C1C" : "#C62828")));
        } else if (live) {
            row.addView(badgePill("● sesi aktif",
                    Color.parseColor(pal.dark ? "#7CE3A1" : "#27795A"),
                    pal.soft));
        }
        // Tiga badge sekaligus di layar sempit: ber-weight + ellipsis
        // supaya tidak meluber keluar kartu.
        if (row.getChildCount() >= 3) {
            for (int i = 0; i < row.getChildCount(); i++) {
                View child = row.getChildAt(i);
                LinearLayout.LayoutParams lp =
                        (LinearLayout.LayoutParams) child.getLayoutParams();
                lp.width = 0;
                lp.weight = 1f;
                if (child instanceof TextView) {
                    ((TextView) child).setGravity(Gravity.CENTER);
                }
            }
        }
        return row;
    }

    // ---------- Kuota di kartu akun (v2.9) ----------

    private int quotaColor(int leftPct) {
        if (leftPct > 50) return Color.parseColor(pal.dark ? "#4ADE80" : "#2E9E63");
        if (leftPct >= 20) return Color.parseColor(pal.dark ? "#FBBF24" : "#D97706");
        return Color.parseColor(pal.dark ? "#F87171" : "#DC2626");
    }

    /** Bar sisa kuota: rel track + isi berwarna sesuai sisa %. */
    private View quotaBar(int leftPct) {
        LinearLayout bar = new LinearLayout(this);
        bar.setOrientation(LinearLayout.HORIZONTAL);
        bar.setBackground(roundRect(pal.track, dp(5)));
        View fill = new View(this);
        fill.setBackground(roundRect(quotaColor(leftPct), dp(5)));
        int left = Math.max(0, Math.min(100, leftPct));
        bar.addView(fill, new LinearLayout.LayoutParams(0, dp(8), left));
        bar.addView(new View(this),
                new LinearLayout.LayoutParams(0, dp(8), 100 - left));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(8));
        lp.topMargin = dp(6);
        bar.setLayoutParams(lp);
        return bar;
    }

    private TextView quotaLine(String s, int color, boolean bold) {
        TextView t = text(s, 12, color, bold);
        t.setSingleLine(true);
        t.setEllipsize(android.text.TextUtils.TruncateAt.END);
        t.setPadding(0, dp(5), 0, 0);
        return t;
    }

    private View quotaSection(final Accounts.Account a) {
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        Quota q = Quota.load(this, a.slot);
        if (!q.hasData()) {
            box.addView(quotaLine("Kuota belum sinkron — buka akunnya",
                    pal.muted, false));
            return box;
        }
        int left = q.weeklyLeft();
        if (left >= 0) {
            StringBuilder sb = new StringBuilder("Weekly sisa " + left + "%");
            if (!q.weeklyReset.isEmpty()) sb.append(" · reset ").append(q.weeklyReset);
            box.addView(quotaLine(sb.toString(), quotaColor(left), true));
            box.addView(quotaBar(left));
        }
        StringBuilder extra = new StringBuilder();
        int addLeft = q.additionalLeftPct();
        if (!q.additionalLeft.isEmpty()) {
            extra.append("Additional: ").append(q.additionalLeft);
            if (addLeft >= 0) extra.append(" (sisa ").append(addLeft).append("%)");
        } else if (addLeft >= 0) {
            extra.append("Additional sisa ").append(addLeft).append("%");
        }
        if (q.syncedAt > 0) {
            if (extra.length() > 0) extra.append(" · ");
            extra.append("sinkron ").append(formatTime(q.syncedAt));
            if (q.failedAt > q.syncedAt) extra.append(" · sync terakhir gagal");
        }
        if (extra.length() > 0) {
            box.addView(quotaLine(extra.toString(), pal.muted, false));
        }
        box.setContentDescription("Detail kuota " + a.name);
        box.setOnClickListener(v -> showQuotaDetail(a));
        return box;
    }

    private void showQuotaDetail(Accounts.Account a) {
        Quota q = Quota.load(this, a.slot);
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        if (!q.hasData()) {
            box.addView(text("Kuota belum sinkron.\nBuka akunnya, kuota tersinkron "
                    + "otomatis saat muse.ai selesai dimuat. Bisa juga tekan "
                    + "tombol Kuota di bar atas akun.", 14, pal.muted, false));
        } else {
            if (!q.plan.isEmpty()) {
                box.addView(quotaLine(q.plan, pal.deep, true));
            }
            int left = q.weeklyLeft();
            if (left >= 0) {
                box.addView(quotaLine("Weekly sisa " + left + "% (terpakai "
                        + q.weeklyUsed + "%)"
                        + (q.weeklyReset.isEmpty() ? ""
                                : " · reset " + q.weeklyReset),
                        quotaColor(left), true));
                box.addView(quotaBar(left));
            }
            int addLeft = q.additionalLeftPct();
            if (addLeft >= 0 || !q.additionalLeft.isEmpty()) {
                StringBuilder sb = new StringBuilder("Additional");
                if (q.additionalPermanent) sb.append(" permanen");
                if (!q.additionalLeft.isEmpty()) sb.append(": ").append(q.additionalLeft);
                if (addLeft >= 0) sb.append(" · sisa ").append(addLeft).append("%");
                box.addView(quotaLine(sb.toString(), pal.text, false));
                if (addLeft >= 0) box.addView(quotaBar(addLeft));
            }
            if (q.syncedAt > 0) {
                box.addView(quotaLine("Terakhir sinkron " + formatTime(q.syncedAt)
                        + (q.failedAt > q.syncedAt
                                ? " · percobaan terakhir gagal" : ""),
                        pal.muted, false));
            }
        }
        new CuteDialog(this, pal)
                .title("Kuota " + a.name)
                .content(box)
                .buttons(null, null, "Tutup", null, false)
                .show();
    }

    private String formatTime(long millis) {
        String[] bulan = {"Jan", "Feb", "Mar", "Apr", "Mei", "Jun",
                "Jul", "Agu", "Sep", "Okt", "Nov", "Des"};
        SimpleDateFormat f = new SimpleDateFormat("d/M HH:mm", Locale.ROOT);
        String s = f.format(new Date(millis));
        String[] parts = s.split("[/ ]");
        try {
            int m = Integer.parseInt(parts[1]);
            return parts[0] + " " + bulan[m - 1] + " " + parts[2];
        } catch (Exception e) {
            return s;
        }
    }

    // ---------- Aksi ----------

    private void addAccount() {
        int slot = Accounts.freeSlot(accounts);
        if (slot < 0) {
            Toast.makeText(this, "Slot penuh, maksimal " + Accounts.MAX_SLOTS + " akun.",
                    Toast.LENGTH_LONG).show();
            return;
        }
        EditText input = CuteDialog.input(this, pal, "Nama akun, mis. Akun Utama");
        input.setText("Akun " + String.format(Locale.ROOT, "%02d", slot));
        input.setSelectAllOnFocus(true);
        new CuteDialog(this, pal)
                .title("Tambah Akun")
                .content(input)
                .buttons("Batal", null, "Tambah", () -> {
                    String name = input.getText().toString().trim();
                    if (name.isEmpty()) name = "Akun " + slot;
                    accounts.add(new Accounts.Account(name, slot));
                    Accounts.save(this, accounts);
                    refresh();
                    return true;
                }, false)
                .show();
    }

    private void showAccountMenu(Accounts.Account account) {
        boolean hasPin = account.pinUrl != null && !account.pinUrl.isEmpty();
        java.util.List<String> items = new ArrayList<>();
        items.add("Buka");
        items.add("Detail kuota");
        if (hasPin) items.add("Buka tautan pin 📌");
        items.add(account.favorite ? "Hapus dari favorit" : "Jadikan favorit ⭐");
        items.add(hasPin ? "Ubah pin tautan chat" : "Pin tautan chat 📌");
        if (hasPin) items.add("Hapus pin tautan");
        items.add("Ganti nama");
        items.add("Hapus akun");
        new CuteDialog(this, pal)
                .title(account.name)
                .items(items.toArray(new String[0]), which -> {
                    String choice = items.get(which);
                    if (choice.equals("Buka")) openAccount(account);
                    else if (choice.equals("Detail kuota")) showQuotaDetail(account);
                    else if (choice.startsWith("Buka tautan pin")) openAccount(account, account.pinUrl);
                    else if (choice.contains("favorit")) {
                        account.favorite = !account.favorite;
                        Accounts.save(this, accounts);
                        refresh();
                    } else if (choice.contains("pin tautan chat")) pinLinkDialog(account);
                    else if (choice.equals("Hapus pin tautan")) {
                        account.pinUrl = "";
                        Accounts.save(this, accounts);
                        refresh();
                        Toast.makeText(this, "Pin tautan dihapus.", Toast.LENGTH_SHORT).show();
                    } else if (choice.equals("Ganti nama")) renameAccount(account);
                    else confirmDelete(account);
                })
                .show();
    }

    private void pinLinkDialog(Accounts.Account account) {
        EditText input = CuteDialog.input(this, pal, "https://muse.ai/...");
        input.setSingleLine(true);
        String current = account.pinUrl != null && !account.pinUrl.isEmpty()
                ? account.pinUrl : Store.lastUrl(this, account.slot);
        if (current != null && !current.isEmpty()) {
            input.setText(current);
            input.setSelectAllOnFocus(true);
        }
        new CuteDialog(this, pal)
                .title("Pin Tautan Chat 📌")
                .message("Tautan ini dibuka langsung saat ikon 📌 di kartu "
                        + account.name + " diketuk. Defaultnya URL terakhir akun ini.")
                .content(input)
                .buttons("Batal", null, "Pin", () -> {
                    String url = input.getText().toString().trim();
                    if (!url.startsWith("https://")) {
                        Toast.makeText(this, "Tautan harus diawali https://",
                                Toast.LENGTH_LONG).show();
                        return false;
                    }
                    account.pinUrl = url;
                    Accounts.save(this, accounts);
                    refresh();
                    Toast.makeText(this, "Tautan dipin ke " + account.name + ".",
                            Toast.LENGTH_SHORT).show();
                    return true;
                }, false)
                .show();
    }

    private void renameAccount(Accounts.Account account) {
        EditText input = CuteDialog.input(this, pal, "Nama akun");
        input.setText(account.name);
        input.setSelectAllOnFocus(true);
        new CuteDialog(this, pal)
                .title("Ganti Nama")
                .content(input)
                .buttons("Batal", null, "Simpan", () -> {
                    String name = input.getText().toString().trim();
                    if (!name.isEmpty()) {
                        account.name = name;
                        Accounts.save(this, accounts);
                        refresh();
                    }
                    return true;
                }, false)
                .show();
    }

    private void confirmDelete(Accounts.Account account) {
        new CuteDialog(this, pal)
                .title("Hapus " + account.name + "?")
                .message("Sesi login dan data profil akun ini ikut dihapus dari HP. "
                        + "Akun Muse-nya sendiri tetap ada, tinggal login lagi kalau ditambah ulang. "
                        + "Slotnya bisa dipakai akun baru.")
                .buttons("Batal", null, "Hapus", () -> {
                    accounts.remove(account);
                    Accounts.save(this, accounts);
                    Accounts.wipeProfile(this, account.slot);
                    Quota.clear(this, account.slot);
                    SlotState.clear(this, account.slot);
                    Notif.cancelAll(this, account.slot);
                    refresh();
                    Toast.makeText(this, "Akun dihapus.", Toast.LENGTH_SHORT).show();
                    return true;
                }, true)
                .show();
    }

    private void openAccount(Accounts.Account account) {
        openAccount(account, null);
    }

    private void openAccount(Accounts.Account account, String url) {
        account.lastOpened = System.currentTimeMillis();
        Accounts.save(this, accounts);
        try {
            Class<?> cls = Class.forName(
                    "id.andri.musemulti.Slot" + account.slot + "Activity");
            Intent intent = new Intent(this, cls);
            intent.putExtra("name", account.name);
            intent.putExtra("slot", account.slot);
            if (url != null) intent.putExtra("url", url);
            Cute.go(this, intent);
        } catch (ClassNotFoundException e) {
            Toast.makeText(this, "Slot " + account.slot + " tidak tersedia.",
                    Toast.LENGTH_LONG).show();
        }
    }

    private void showManage() {
        int fav = 0, opened = 0;
        for (Accounts.Account a : accounts) {
            if (a.favorite) fav++;
            if (a.lastOpened != 0) opened++;
        }
        new CuteDialog(this, pal)
                .title("Kelola Slot")
                .message("Terpakai " + accounts.size() + " dari " + Accounts.MAX_SLOTS
                        + " slot.\nFavorit: " + fav + " · Sudah dibuka: " + opened
                        + " · Belum dibuka: " + (accounts.size() - opened) + ".")
                .items(new String[]{"Tambah akun", "Lihat favorit",
                        "Hapus semua data"}, which -> {
                    if (which == 0) addAccount();
                    else if (which == 1) {
                        filter = "favorit";
                        refresh();
                    } else confirmWipeAll();
                })
                .show();
    }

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
                    recreate();
                })
                .buttons("Batal", null, null, null, false)
                .show();
    }

    private void showSettings() {
        new CuteDialog(this, pal)
                .title("Atur ⚙")
                .message("Muse Multi Akun v" + Cute.versionName(this) + "\n"
                        + "Akun: " + accounts.size() + " dari " + Accounts.MAX_SLOTS + " slot\n"
                        + "Tema: " + pal.name + "\n"
                        + "Tanpa kunci aktivasi, tanpa HWID. "
                        + "Sesi tiap akun tersimpan terpisah di HP ini.")
                .items(new String[]{"Ganti tema warna", "Hapus semua data"},
                        which -> {
                            if (which == 0) showThemePicker();
                            else confirmWipeAll();
                        })
                .buttons("Tutup", null, null, null, false)
                .show();
    }

    private void confirmWipeAll() {
        new CuteDialog(this, pal)
                .title("Hapus semua data?")
                .message("Semua akun di daftar ini beserta sesi loginnya dihapus dari HP. "
                        + "Akun Muse-nya sendiri tetap ada. Tindakan ini tidak bisa dibatalkan.")
                .buttons("Batal", null, "Hapus semua", () -> {
                    for (Accounts.Account a : accounts) {
                        Accounts.wipeProfile(this, a.slot);
                        Quota.clear(this, a.slot);
                        SlotState.clear(this, a.slot);
                        Notif.cancelAll(this, a.slot);
                    }
                    accounts.clear();
                    Accounts.save(this, accounts);
                    filter = "semua";
                    refresh();
                    Toast.makeText(this, "Semua data dihapus.", Toast.LENGTH_SHORT).show();
                    return true;
                }, true)
                .show();
    }

    // ---------- Banner broadcast ----------

    private void renderBroadcastBanner() {
        if (broadcastBanner == null) return;
        broadcastBanner.removeAllViews();
        java.util.List<Integer> queue = Store.broadcastQueue(this);
        if (queue.isEmpty()) return;
        LinearLayout card = card();
        card.setOrientation(LinearLayout.HORIZONTAL);
        card.setGravity(Gravity.CENTER_VERTICAL);
        card.setPadding(dp(16), dp(14), dp(16), dp(14));
        LinearLayout.LayoutParams cLp = wrap();
        cLp.topMargin = dp(16);
        card.setLayoutParams(cLp);
        LinearLayout mid = new LinearLayout(this);
        mid.setOrientation(LinearLayout.VERTICAL);
        TextView title = text("Broadcast jalan 📣", 15, pal.text, true);
        title.setSingleLine(true);
        title.setEllipsize(android.text.TextUtils.TruncateAt.END);
        mid.addView(title);
        TextView sub = text("Sisa " + queue.size() + " akun lagi. Pesan disalin, "
                + "tempel manual di chat Muse.", 12, pal.muted, false);
        sub.setPadding(0, dp(3), dp(8), 0);
        mid.addView(sub);
        card.addView(mid, new LinearLayout.LayoutParams(0,
                ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        TextView lanjut = pill("Lanjut", Color.WHITE, pal.primaryBtn);
        lanjut.setOnClickListener(v -> {
            BroadcastActivity.openNext(this);
            refresh();
        });
        Cute.pressable(lanjut);
        card.addView(lanjut, new LinearLayout.LayoutParams(dp(86), dp(44)));
        TextView batal = text("✕", 16, pal.muted, true);
        batal.setGravity(Gravity.CENTER);
        batal.setContentDescription("Batalkan broadcast");
        batal.setOnClickListener(v -> {
            Store.clearBroadcast(this);
            refresh();
            Toast.makeText(this, "Broadcast dibatalkan.", Toast.LENGTH_SHORT).show();
        });
        Cute.pressable(batal);
        card.addView(batal, new LinearLayout.LayoutParams(dp(44), dp(44)));
        broadcastBanner.addView(card);
        Cute.popIn(card, 0);
    }

    // ---------- Kunci PIN ----------

    private void maybePinGate() {
        if (!Store.pinEnabled(this) || App.unlocked) return;
        EditText input = CuteDialog.input(this, pal, "PIN");
        input.setInputType(InputType.TYPE_CLASS_NUMBER
                | InputType.TYPE_NUMBER_VARIATION_PASSWORD);
        input.setSingleLine(true);
        input.setGravity(Gravity.CENTER);
        input.setTextSize(20);
        final CuteDialog[] holder = new CuteDialog[1];
        CuteDialog dialog = new CuteDialog(this, pal)
                .mascotHeader()
                .title("Halo!")
                .message("Masukkan PIN buat membuka Muse Multi Akun.")
                .content(input)
                .cancelable(false)
                .buttons("Keluar", () -> { finish(); return true; },
                        "Buka", () -> {
                            if (Store.checkPin(this, input.getText().toString())) {
                                App.unlocked = true;
                                openPendingSlot();
                                return true;
                            }
                            input.setText("");
                            if (holder[0] != null) holder[0].shake();
                            Toast.makeText(this, "PIN salah, coba lagi.",
                                    Toast.LENGTH_SHORT).show();
                            return false;
                        }, false);
        holder[0] = dialog;
        dialog.show();
        tryFingerprint(dialog);
    }

    private void tryFingerprint(CuteDialog dialog) {
        try {
            android.hardware.biometrics.BiometricManager bm =
                    getSystemService(android.hardware.biometrics.BiometricManager.class);
            if (bm == null || bm.canAuthenticate()
                    != android.hardware.biometrics.BiometricManager.BIOMETRIC_SUCCESS) return;
            BiometricPrompt prompt = new BiometricPrompt.Builder(this)
                    .setTitle("Buka Muse Multi Akun")
                    .setSubtitle("Sentuh sensor sidik jari, atau pakai PIN")
                    .setNegativeButton("Pakai PIN", getMainExecutor(), (d, w) -> {})
                    .build();
            prompt.authenticate(new CancellationSignal(), getMainExecutor(),
                    new BiometricPrompt.AuthenticationCallback() {
                        @Override
                        public void onAuthenticationSucceeded(
                                BiometricPrompt.AuthenticationResult result) {
                            App.unlocked = true;
                            dialog.dismiss();
                            openPendingSlot();
                        }
                    });
        } catch (Exception ignored) {
            // Sidik jari tidak tersedia: PIN saja.
        }
    }

    // ---------- Helper tampilan ----------

    private LinearLayout hRow() {
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        return row;
    }

    private LinearLayout.LayoutParams wrap() {
        return new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
    }

    private LinearLayout card() {
        LinearLayout card = new LinearLayout(this);
        card.setBackground(roundRect(pal.card, dp(26)));
        card.setElevation(dp(3));
        card.setPadding(dp(18), dp(16), dp(18), dp(16));
        return card;
    }

    private GradientDrawable roundRect(int color, int radius) {
        GradientDrawable g = new GradientDrawable();
        g.setColor(color);
        g.setCornerRadius(radius);
        return g;
    }

    private TextView text(String s, int sp, int color, boolean bold) {
        TextView t = new TextView(this);
        t.setText(s);
        t.setTextSize(sp);
        t.setTextColor(color);
        if (bold) t.setTypeface(Typeface.DEFAULT_BOLD);
        t.setIncludeFontPadding(false);
        return t;
    }

    private TextView pill(String s, int textColor, int bgColor) {
        TextView t = text(s, 13, textColor, true);
        t.setBackground(roundRect(bgColor, dp(22)));
        t.setElevation(dp(2));
        t.setPadding(dp(14), dp(8), dp(14), dp(8));
        t.setSingleLine(true);
        t.setEllipsize(android.text.TextUtils.TruncateAt.END);
        t.setGravity(Gravity.CENTER);
        return t;
    }

    private TextView circleButton(String s, int sp, int textColor, int bgColor) {
        TextView t = text(s, sp, textColor, true);
        GradientDrawable g = new GradientDrawable();
        g.setShape(GradientDrawable.OVAL);
        g.setColor(bgColor);
        t.setBackground(g);
        t.setGravity(Gravity.CENTER);
        t.setElevation(dp(2));
        return t;
    }

    private View legendDot(int color, String label) {
        LinearLayout row = hRow();
        row.setGravity(Gravity.CENTER_VERTICAL);
        TextView dot = new TextView(this);
        GradientDrawable g = new GradientDrawable();
        g.setShape(GradientDrawable.OVAL);
        g.setColor(color);
        dot.setBackground(g);
        row.addView(dot, new LinearLayout.LayoutParams(dp(9), dp(9)));
        TextView t = text(label, 12, pal.muted, false);
        t.setSingleLine(true);
        t.setEllipsize(android.text.TextUtils.TruncateAt.END);
        t.setPadding(dp(5), 0, 0, 0);
        row.setPadding(0, dp(1), 0, dp(1));
        row.addView(t);
        return row;
    }

    private int dp(int v) {
        return Math.round(v * getResources().getDisplayMetrics().density);
    }
}
