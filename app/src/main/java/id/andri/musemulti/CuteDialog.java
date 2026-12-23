package id.andri.musemulti;

import android.app.Activity;
import android.app.Dialog;
import android.graphics.Color;
import android.graphics.drawable.ColorDrawable;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

/**
 * Dialog custom cute v2.3: kartu membulat mengikuti palet tema + mode gelap,
 * menggantikan AlertDialog sistem yang putih polos di semua tema.
 */
public class CuteDialog {
    public interface Action { boolean run(); }       // false = dialog tetap terbuka
    public interface Pick { void onPick(int index); }

    private final Activity a;
    private final Palette pal;
    private final Dialog dialog;
    private final LinearLayout card;

    public CuteDialog(Activity a, Palette pal) {
        this.a = a;
        this.pal = pal;
        dialog = new Dialog(a);
        dialog.requestWindowFeature(Window.FEATURE_NO_TITLE);
        card = new LinearLayout(a);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setBackground(Cute.roundRect(pal.card, Cute.dp(a, 28)));
        card.setElevation(Cute.dp(a, 8));
        card.setPadding(Cute.dp(a, 22), Cute.dp(a, 20), Cute.dp(a, 22), Cute.dp(a, 20));
    }

    public CuteDialog title(String s) {
        TextView t = Cute.text(a, s, 18, pal.deep, true);
        card.addView(t);
        return this;
    }

    public CuteDialog message(String s) {
        TextView t = Cute.text(a, s, 14, pal.muted, false);
        t.setPadding(0, Cute.dp(a, 8), 0, 0);
        t.setLineSpacing(0, 1.15f);
        card.addView(t);
        return this;
    }

    public CuteDialog content(View v) {
        LinearLayout.LayoutParams lp = Cute.wrap();
        lp.topMargin = Cute.dp(a, 14);
        card.addView(v, lp);
        return this;
    }

    /** Maskot + hati kecil di atas judul, buat PIN gate & dialog sambutan. */
    public CuteDialog mascotHeader() {
        LinearLayout row = new LinearLayout(a);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER);
        CircleImageView mascot = new CircleImageView(a);
        mascot.setImageResource(R.drawable.mascot);
        mascot.setElevation(Cute.dp(a, 3));
        row.addView(mascot, new LinearLayout.LayoutParams(Cute.dp(a, 84), Cute.dp(a, 84)));
        ImageView heart = new ImageView(a);
        heart.setImageResource(R.drawable.heart);
        LinearLayout.LayoutParams hLp = new LinearLayout.LayoutParams(Cute.dp(a, 34), Cute.dp(a, 30));
        hLp.leftMargin = Cute.dp(a, 8);
        hLp.gravity = Gravity.CENTER_VERTICAL;
        row.addView(heart, hLp);
        Cute.floatLoop(mascot, 4, 1800);
        Cute.pulse(heart);
        LinearLayout.LayoutParams lp = Cute.wrap();
        lp.bottomMargin = Cute.dp(a, 14);
        card.addView(row, lp);
        return this;
    }

    /** Daftar pilihan baris cute (pengganti setItems). */
    public CuteDialog items(String[] labels, final Pick pick) {
        LinearLayout box = new LinearLayout(a);
        box.setOrientation(LinearLayout.VERTICAL);
        for (int i = 0; i < labels.length; i++) {
            final int idx = i;
            TextView row = Cute.text(a, labels[i], 15, pal.text, false);
            row.setBackground(Cute.roundRect(pal.soft, Cute.dp(a, 16)));
            row.setPadding(Cute.dp(a, 16), Cute.dp(a, 13), Cute.dp(a, 16), Cute.dp(a, 13));
            row.setSingleLine(true);
            row.setEllipsize(android.text.TextUtils.TruncateAt.END);
            row.setOnClickListener(v -> { dismiss(); pick.onPick(idx); });
            Cute.pressable(row);
            LinearLayout.LayoutParams lp = Cute.wrap();
            if (i > 0) lp.topMargin = Cute.dp(a, 8);
            box.addView(row, lp);
            Cute.popIn(row, i * 40L);
        }
        return content(box);
    }

    /** Pilihan radio cute (pengganti setSingleChoiceItems), titik warna palet. */
    public CuteDialog singleChoice(String[] labels, int checked, final Pick pick) {
        LinearLayout box = new LinearLayout(a);
        box.setOrientation(LinearLayout.VERTICAL);
        for (int i = 0; i < labels.length; i++) {
            final int idx = i;
            boolean on = i == checked;
            LinearLayout row = new LinearLayout(a);
            row.setOrientation(LinearLayout.HORIZONTAL);
            row.setGravity(Gravity.CENTER_VERTICAL);
            row.setBackground(Cute.roundRect(on ? pal.soft : pal.bg, Cute.dp(a, 16)));
            row.setPadding(Cute.dp(a, 16), Cute.dp(a, 13), Cute.dp(a, 16), Cute.dp(a, 13));
            TextView dot = Cute.text(a, on ? "●" : "○", 16,
                    on ? pal.primaryBtn : pal.muted, true);
            row.addView(dot);
            TextView label = Cute.text(a, labels[i], 15, pal.text, on);
            label.setPadding(Cute.dp(a, 10), 0, 0, 0);
            label.setSingleLine(true);
            label.setEllipsize(android.text.TextUtils.TruncateAt.END);
            row.addView(label, new LinearLayout.LayoutParams(0,
                    ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
            row.setOnClickListener(v -> { dismiss(); pick.onPick(idx); });
            Cute.pressable(row);
            LinearLayout.LayoutParams lp = Cute.wrap();
            if (i > 0) lp.topMargin = Cute.dp(a, 8);
            box.addView(row, lp);
            Cute.popIn(row, i * 40L);
        }
        return content(box);
    }

    public CuteDialog buttons(String negLabel, final Action neg,
                              String posLabel, final Action pos, boolean danger) {
        LinearLayout row = new LinearLayout(a);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.END | Gravity.CENTER_VERTICAL);
        LinearLayout.LayoutParams lp = Cute.wrap();
        lp.topMargin = Cute.dp(a, 18);
        if (negLabel != null) {
            TextView negBtn = Cute.pill(a, pal, negLabel, pal.deep, pal.soft);
            negBtn.setOnClickListener(v -> {
                if (neg == null || neg.run()) dismiss();
            });
            Cute.pressable(negBtn);
            LinearLayout.LayoutParams nLp = posLabel != null
                    ? new LinearLayout.LayoutParams(0, Cute.dp(a, 44), 1f)
                    : new LinearLayout.LayoutParams(
                            ViewGroup.LayoutParams.WRAP_CONTENT, Cute.dp(a, 44));
            nLp.rightMargin = Cute.dp(a, 8);
            row.addView(negBtn, nLp);
        }
        if (posLabel != null) {
            int bg = danger ? Color.parseColor("#C93A54") : pal.primaryBtn;
            TextView posBtn = Cute.pill(a, pal, posLabel, Color.WHITE, bg);
            posBtn.setOnClickListener(v -> {
                if (pos == null || pos.run()) dismiss();
            });
            Cute.pressable(posBtn);
            row.addView(posBtn, negLabel != null
                    ? new LinearLayout.LayoutParams(0, Cute.dp(a, 44), 1f)
                    : new LinearLayout.LayoutParams(
                            ViewGroup.LayoutParams.WRAP_CONTENT, Cute.dp(a, 44)));
        }
        card.addView(row, lp);
        return this;
    }

    public CuteDialog cancelable(boolean c) {
        dialog.setCancelable(c);
        dialog.setCanceledOnTouchOutside(c);
        return this;
    }

    public void show() {
        ScrollView scroll = new ScrollView(a);
        scroll.addView(card);
        dialog.setContentView(scroll);
        Window w = dialog.getWindow();
        if (w != null) {
            w.setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
            int width = (int) (a.getResources().getDisplayMetrics().widthPixels * 0.88f);
            w.setLayout(width, ViewGroup.LayoutParams.WRAP_CONTENT);
        }
        dialog.show();
        card.setAlpha(0f);
        card.setScaleX(0.92f);
        card.setScaleY(0.92f);
        card.animate().alpha(1f).scaleX(1f).scaleY(1f).setDuration(220).start();
    }

    public void dismiss() {
        if (dialog.isShowing()) dialog.dismiss();
    }

    public boolean isShowing() { return dialog.isShowing(); }

    /** Goyang halus buat PIN salah. */
    public void shake() {
        card.animate().translationX(Cute.dp(a, 10)).setDuration(50)
                .withEndAction(() -> card.animate().translationX(-Cute.dp(a, 10))
                        .setDuration(70)
                        .withEndAction(() -> card.animate().translationX(0)
                                .setDuration(70).start()).start()).start();
    }

    /** EditText gaya cute: latar soft membulat, ikut palet. */
    public static EditText input(Activity a, Palette pal, String hint) {
        EditText input = new EditText(a);
        input.setHint(hint);
        input.setHintTextColor(pal.muted);
        input.setTextColor(pal.text);
        input.setTextSize(15);
        input.setBackground(Cute.roundRect(pal.soft, Cute.dp(a, 16)));
        input.setPadding(Cute.dp(a, 16), Cute.dp(a, 12), Cute.dp(a, 16), Cute.dp(a, 12));
        return input;
    }
}
