package id.andri.musemulti;

import android.animation.ObjectAnimator;
import android.animation.ValueAnimator;
import android.app.Activity;
import android.content.Intent;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.view.animation.DecelerateInterpolator;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

/** Helper tampilan cute bersama + animasi halus v2.3 (framework saja). */
public class Cute {
    /** Nama versi dari PackageInfo (manifest) — tidak pernah hardcode/basi. */
    public static String versionName(Activity a) {
        try {
            String v = a.getPackageManager()
                    .getPackageInfo(a.getPackageName(), 0).versionName;
            return v == null ? "" : v;
        } catch (Exception e) {
            return "";
        }
    }

    public static int dp(Activity a, int v) {
        return Math.round(v * a.getResources().getDisplayMetrics().density);
    }

    public static GradientDrawable roundRect(int color, int radiusPx) {
        GradientDrawable g = new GradientDrawable();
        g.setColor(color);
        g.setCornerRadius(radiusPx);
        return g;
    }

    public static TextView text(Activity a, String s, int sp, int color, boolean bold) {
        TextView t = new TextView(a);
        t.setText(s);
        t.setTextSize(sp);
        t.setTextColor(color);
        if (bold) t.setTypeface(Typeface.DEFAULT_BOLD);
        t.setIncludeFontPadding(false);
        return t;
    }

    public static TextView pill(Activity a, Palette pal, String s, int textColor, int bgColor) {
        TextView t = text(a, s, 13, textColor, true);
        t.setBackground(roundRect(bgColor, dp(a, 22)));
        t.setElevation(dp(a, 2));
        t.setPadding(dp(a, 18), dp(a, 10), dp(a, 18), dp(a, 10));
        t.setGravity(Gravity.CENTER);
        t.setSingleLine(true);
        t.setEllipsize(android.text.TextUtils.TruncateAt.END);
        return t;
    }

    public static LinearLayout card(Activity a, Palette pal) {
        LinearLayout card = new LinearLayout(a);
        card.setBackground(roundRect(pal.card, dp(a, 26)));
        card.setElevation(dp(a, 3));
        card.setPadding(dp(a, 18), dp(a, 16), dp(a, 18), dp(a, 16));
        return card;
    }

    public static LinearLayout.LayoutParams wrap() {
        return new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
    }

    /** Baris judul layar: tombol kembali + judul besar. */
    public static LinearLayout header(Activity a, Palette pal, String title) {
        LinearLayout row = new LinearLayout(a);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        TextView back = text(a, "‹", 26, pal.deep, true);
        back.setGravity(Gravity.CENTER);
        GradientDrawable g = new GradientDrawable();
        g.setShape(GradientDrawable.OVAL);
        g.setColor(pal.card);
        back.setBackground(g);
        back.setElevation(dp(a, 2));
        back.setContentDescription("Kembali");
        back.setOnClickListener(v -> a.finish());
        pressable(back);
        row.addView(back, new LinearLayout.LayoutParams(dp(a, 44), dp(a, 44)));
        TextView t = text(a, title, 22, pal.deep, true);
        t.setSingleLine(true);
        t.setEllipsize(android.text.TextUtils.TruncateAt.END);
        t.setPadding(dp(a, 14), 0, 0, 0);
        row.addView(t, new LinearLayout.LayoutParams(0,
                ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        return row;
    }

    // ---------- Animasi cute ----------

    /** Efek tekan: menyusut kecil saat disentuh, balik saat dilepas. */
    public static void pressable(final View v) {
        v.setOnTouchListener((view, event) -> {
            switch (event.getAction()) {
                case MotionEvent.ACTION_DOWN:
                    view.animate().scaleX(0.96f).scaleY(0.96f).setDuration(90).start();
                    break;
                case MotionEvent.ACTION_UP:
                case MotionEvent.ACTION_CANCEL:
                    view.animate().scaleX(1f).scaleY(1f).setDuration(140).start();
                    break;
            }
            return false; // klik tetap jalan
        });
    }

    /** Muncul fade + naik halus, buat stagger kartu/baris. */
    public static void popIn(View v, long delayMs) {
        v.setAlpha(0f);
        v.setTranslationY(28f);
        v.animate().alpha(1f).translationY(0f)
                .setStartDelay(delayMs).setDuration(320)
                .setInterpolator(new DecelerateInterpolator()).start();
    }

    /** Melayang naik-turun pelan tanpa henti (maskot). */
    public static void floatLoop(View v, int ampDp, long durationMs) {
        float amp = ampDp * v.getResources().getDisplayMetrics().density;
        ObjectAnimator anim = ObjectAnimator.ofFloat(v, "translationY", 0f, -amp);
        anim.setDuration(durationMs);
        anim.setRepeatMode(ValueAnimator.REVERSE);
        anim.setRepeatCount(ValueAnimator.INFINITE);
        anim.setInterpolator(new DecelerateInterpolator());
        anim.start();
    }

    /** Denyut lembut (hati sapaan). */
    public static void pulse(View v) {
        ObjectAnimator sx = ObjectAnimator.ofFloat(v, "scaleX", 1f, 1.14f);
        ObjectAnimator sy = ObjectAnimator.ofFloat(v, "scaleY", 1f, 1.14f);
        for (ObjectAnimator anim : new ObjectAnimator[]{sx, sy}) {
            anim.setDuration(750);
            anim.setRepeatMode(ValueAnimator.REVERSE);
            anim.setRepeatCount(ValueAnimator.INFINITE);
            anim.start();
        }
    }

    /** Goyang sangat halus buat buah background. */
    public static void sway(View v, long durationMs, long delayMs) {
        ObjectAnimator anim = ObjectAnimator.ofFloat(v, "rotation", -4f, 4f);
        anim.setDuration(durationMs);
        anim.setStartDelay(delayMs);
        anim.setRepeatMode(ValueAnimator.REVERSE);
        anim.setRepeatCount(ValueAnimator.INFINITE);
        anim.start();
    }

    /** Pindah layar dengan transisi fade+geser ringan. */
    public static void go(Activity a, Intent intent) {
        a.startActivity(intent);
        a.overridePendingTransition(R.anim.cute_in, R.anim.cute_out);
    }

    /**
     * Taburan buah cute di tepi layar (opacity rendah, di belakang konten).
     * Posisi di tepi kiri/kanan dan bawah, menghindari teks kecil kanan atas.
     */
    public static void fruitBackground(Activity a, Palette pal, FrameLayout root) {
        int[] fruits = {
                R.drawable.fruit_cherries, R.drawable.fruit_orange,
                R.drawable.fruit_strawberry, R.drawable.fruit_watermelon,
                R.drawable.fruit_grapes, R.drawable.fruit_lemon,
                R.drawable.fruit_peach, R.drawable.fruit_blueberry,
                R.drawable.fruit_pineapple, R.drawable.fruit_apple};
        // {gravity, marginXdp, marginYdp, sizedp}
        int[][] pos = {
                {Gravity.TOP | Gravity.START, 2, 120, 40},
                {Gravity.TOP | Gravity.END, 4, 190, 38},
                {Gravity.TOP | Gravity.START, 0, 330, 44},
                {Gravity.TOP | Gravity.END, 0, 430, 42},
                {Gravity.TOP | Gravity.START, 4, 540, 40},
                {Gravity.BOTTOM | Gravity.END, 2, 210, 40},
                {Gravity.BOTTOM | Gravity.START, 0, 150, 42},
                {Gravity.BOTTOM | Gravity.END, 6, 96, 34},
                {Gravity.BOTTOM | Gravity.START, 4, 250, 36},
                {Gravity.TOP | Gravity.END, 10, 300, 32},
        };
        float alpha = pal.dark ? 0.20f : 0.38f;
        for (int i = 0; i < fruits.length; i++) {
            ImageView img = new ImageView(a);
            img.setImageResource(fruits[i]);
            img.setAlpha(alpha);
            FrameLayout.LayoutParams lp = new FrameLayout.LayoutParams(
                    dp(a, pos[i][3]), dp(a, pos[i][3]));
            lp.gravity = pos[i][0];
            if ((pos[i][0] & Gravity.START) != 0) lp.leftMargin = dp(a, pos[i][1]);
            else lp.rightMargin = dp(a, pos[i][1]);
            if ((pos[i][0] & Gravity.TOP) != 0) lp.topMargin = dp(a, pos[i][2]);
            else lp.bottomMargin = dp(a, pos[i][2]);
            root.addView(img, 0, lp);
            sway(img, 2600 + i * 220L, i * 180L);
        }
    }

    /** Maskot kecil buat empty state. */
    public static LinearLayout emptyState(Activity a, Palette pal, String message) {
        LinearLayout box = new LinearLayout(a);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setGravity(Gravity.CENTER);
        box.setPadding(dp(a, 16), dp(a, 22), dp(a, 16), dp(a, 10));
        CircleImageView mascot = new CircleImageView(a);
        mascot.setImageResource(R.drawable.mascot);
        mascot.setElevation(dp(a, 3));
        box.addView(mascot, new LinearLayout.LayoutParams(dp(a, 72), dp(a, 72)));
        floatLoop(mascot, 4, 1900);
        TextView t = text(a, message, 14, pal.muted, false);
        t.setGravity(Gravity.CENTER);
        t.setPadding(0, dp(a, 12), 0, 0);
        t.setLineSpacing(0, 1.2f);
        box.addView(t);
        popIn(box, 0);
        return box;
    }
}
