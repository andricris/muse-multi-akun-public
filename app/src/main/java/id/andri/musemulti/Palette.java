package id.andri.musemulti;

import android.content.Context;
import android.content.SharedPreferences;
import android.graphics.Color;

/** Palet warna cute pastel. Tema dipilih user, disimpan di prefs "akun". */
public class Palette {
    public final String name;
    public final int bg;        // latar halaman
    public final int card;      // kartu putih
    public final int primary;   // warna utama (aksen, donut)
    public final int primaryBtn; // primary digelapkan buat tombol teks putih (kontras >=4.5)
    public final int deep;      // versi gelap primary (judul)
    public final int soft;      // primary sangat muda (chip, lingkaran)
    public final int text;      // teks utama
    public final int muted;     // teks sekunder
    public final int track;     // rel donut / garis halus

    public final boolean dark;

    private Palette(String name, String bg, String primary, String primaryBtn, String deep,
                    String soft, String text, String muted, String track) {
        this(name, bg, Color.WHITE, primary, primaryBtn, deep, soft, text, muted, track, false);
    }

    private Palette(String name, String bg, int card, String primary, String primaryBtn,
                    String deep, String soft, String text, String muted, String track,
                    boolean dark) {
        this.name = name;
        this.bg = Color.parseColor(bg);
        this.card = card;
        this.dark = dark;
        this.primary = Color.parseColor(primary);
        this.primaryBtn = Color.parseColor(primaryBtn);
        this.deep = Color.parseColor(deep);
        this.soft = Color.parseColor(soft);
        this.text = Color.parseColor(text);
        this.muted = Color.parseColor(muted);
        this.track = Color.parseColor(track);
    }

    public static final Palette[] ALL = {
            new Palette("Pink Sakura", "#FFF3F6", "#F06292", "#BF4E74", "#BE2C60", "#FCE0EA",
                    "#5C2340", "#7E5B6F", "#F6D3E0"),
            new Palette("Mint Segar", "#EFFAF4", "#2FBF8F", "#208362", "#147A57", "#D7F3E6",
                    "#17453A", "#4C7063", "#CBEEDD"),
            new Palette("Lavender", "#F4F0FF", "#8B7CF0", "#7366C7", "#5B4BC4", "#E4DEFD",
                    "#352A63", "#635D87", "#DCD3FA"),
            new Palette("Biru Langit", "#EEF6FF", "#4A9BE0", "#3978AE", "#2563A8", "#DCEFFF",
                    "#1D3A57", "#546A82", "#CFE6FA"),
    };

    /** Varian gelap tiap tema (urutan sama dengan ALL). */
    public static final Palette[] ALL_DARK = {
            new Palette("Pink Sakura", "#221118", Color.parseColor("#33202A"), "#F06292", "#BF4E74", "#F8A9C4",
                    "#4A2A3A", "#F7E3EC", "#C79AAD", "#4A3040", true),
            new Palette("Mint Segar", "#0F1F1A", Color.parseColor("#1C332B"), "#2FBF8F", "#208362", "#8FE3C6",
                    "#23453A", "#E2F5EC", "#93BCA9", "#2A4A3E", true),
            new Palette("Lavender", "#17142B", Color.parseColor("#262145"), "#9D8FF5", "#7366C7", "#C4B9FA",
                    "#362E5E", "#ECE8FD", "#A79ED1", "#38305F", true),
            new Palette("Biru Langit", "#101C2B", Color.parseColor("#1D2F47"), "#5FADE8", "#3978AE", "#A5D2F5",
                    "#2A425F", "#E4F0FC", "#97B2CE", "#2C435F", true),
    };

    private static final String PREFS = "akun";
    private static final String KEY = "tema";

    public static Palette current(Context ctx) {
        int i = currentIndex(ctx);
        return Store.darkMode(ctx) ? ALL_DARK[i] : ALL[i];
    }

    public static int currentIndex(Context ctx) {
        int i = ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getInt(KEY, 0);
        return (i < 0 || i >= ALL.length) ? 0 : i;
    }

    public static void save(Context ctx, int index) {
        SharedPreferences.Editor e = ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit();
        e.putInt(KEY, index);
        e.apply();
    }
}
