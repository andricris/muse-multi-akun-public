package id.andri.musemulti;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.graphics.Typeface;
import android.view.View;

/**
 * Ikon layanan 2D digambar sendiri (canvas, v2.5) — gaya cute konsisten,
 * tiap ikon nyambung sama layanannya. Koordinat gambar 0..100, diskalakan
 * ke ukuran view, jadi tidak gepeng di ukuran berapa pun.
 */
public class ServiceIconView extends View {
    public static final int ROUTER = 0;    // Router
    public static final int BRIDGE = 1;    // Bridge
    public static final int TELEGRAM = 2;  // Gateway
    public static final int TUNNEL = 3;    // Tunnel Client
    public static final int MONITOR = 4;   // VM Monitor
    public static final int RELAY = 5;     // Relay
    public static final int SOCKS = 6;     // SOCKS proxy
    public static final int STACK = 7;     // judul Status Stack (lapisan)
    public static final int SERVICES = 8;  // bagian Layanan (grid)
    public static final int ANALYTICS = 9; // bagian Analitik (batang)
    public static final int HISTORY = 10;  // bagian Riwayat (arsip)
    public static final int GENERIC = 11;
    public static final int MEGAPHONE = 12; // Broadcast
    public static final int NOTE = 13;      // Catatan
    public static final int PALETTE = 14;   // Tema Warna
    public static final int MOON = 15;      // Mode Gelap
    public static final int SUN = 16;       // Mode Terang
    public static final int LOCK = 17;      // Kunci PIN
    public static final int SAVE = 18;      // Backup
    public static final int FOLDER = 19;    // Restore

    private final int kind;
    private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);

    public ServiceIconView(Context ctx, int kind) {
        super(ctx);
        this.kind = kind;
        setContentDescription("ikon layanan");
    }

    @Override
    protected void onDraw(Canvas c) {
        super.onDraw(c);
        float availW = getWidth() - getPaddingLeft() - getPaddingRight();
        float availH = getHeight() - getPaddingTop() - getPaddingBottom();
        float s = Math.min(availW, availH) / 100f;
        c.save();
        c.translate(getPaddingLeft() + (availW - 100f * s) / 2f,
                getPaddingTop() + (availH - 100f * s) / 2f);
        c.scale(s, s);
        switch (kind) {
            case ROUTER: drawRouter(c); break;
            case BRIDGE: drawBridge(c); break;
            case TELEGRAM: drawTelegram(c); break;
            case TUNNEL: drawTunnel(c); break;
            case MONITOR: drawMonitor(c); break;
            case RELAY: drawRelay(c); break;
            case SOCKS: drawSocks(c); break;
            case STACK: drawStack(c); break;
            case SERVICES: drawServices(c); break;
            case ANALYTICS: drawAnalytics(c); break;
            case HISTORY: drawHistory(c); break;
            case MEGAPHONE: drawMegaphone(c); break;
            case NOTE: drawNote(c); break;
            case PALETTE: drawPalette(c); break;
            case MOON: drawMoon(c); break;
            case SUN: drawSun(c); break;
            case LOCK: drawLock(c); break;
            case SAVE: drawSave(c); break;
            case FOLDER: drawFolder(c); break;
            default: drawGeneric(c); break;
        }
        c.restore();
    }

    // ---------- helper ----------

    private void fill(Canvas c, String color) {
        p.setStyle(Paint.Style.FILL);
        p.setColor(Color.parseColor(color));
    }

    private void stroke(Canvas c, String color, float w) {
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeWidth(w);
        p.setStrokeCap(Paint.Cap.ROUND);
        p.setStrokeJoin(Paint.Join.ROUND);
        p.setColor(Color.parseColor(color));
    }

    private void roundRect(Canvas c, float l, float t, float r, float b, float rad) {
        c.drawRoundRect(new RectF(l, t, r, b), rad, rad, p);
    }

    private void circle(Canvas c, float x, float y, float r) {
        c.drawCircle(x, y, r, p);
    }

    private void line(Canvas c, float x1, float y1, float x2, float y2) {
        c.drawLine(x1, y1, x2, y2, p);
    }

    // ---------- ikon per layanan ----------

    /** Router: router berantena + sinyal wifi + angka 9. */
    private void drawRouter(Canvas c) {
        // sinyal wifi di atas
        stroke(c, "#F2A93B", 6f);
        c.drawArc(new RectF(32, 2, 68, 38), 215, 110, false, p);
        stroke(c, "#F2A93B", 6f);
        c.drawArc(new RectF(40, 10, 60, 30), 215, 110, false, p);
        fill(c, "#F2A93B");
        circle(c, 50, 27, 4.5f);
        // antena
        stroke(c, "#2563A8", 6f);
        line(c, 26, 52, 14, 26);
        line(c, 74, 52, 86, 26);
        fill(c, "#2563A8");
        circle(c, 14, 24, 5f);
        circle(c, 86, 24, 5f);
        // badan router
        fill(c, "#4A9BE0");
        roundRect(c, 12, 50, 88, 82, 12);
        fill(c, "#2F7FC4");
        roundRect(c, 12, 68, 88, 82, 12);
        c.drawRect(12, 68, 88, 74, p);
        // angka 9
        p.setStyle(Paint.Style.FILL);
        p.setColor(Color.WHITE);
        p.setTypeface(Typeface.DEFAULT_BOLD);
        p.setTextSize(26f);
        p.setTextAlign(Paint.Align.CENTER);
        c.drawText("9", 30, 76, p);
        // lampu indikator
        fill(c, "#7CE3A1"); circle(c, 52, 66, 4f);
        fill(c, "#FFE082"); circle(c, 66, 66, 4f);
        fill(c, "#FFFFFF"); circle(c, 80, 66, 4f);
    }

    /** Bridge: jembatan cute dua menara di atas air. */
    private void drawBridge(Canvas c) {
        // kabel lengkung
        stroke(c, "#8B7CF0", 5f);
        Path cable = new Path();
        cable.moveTo(6, 34);
        cable.quadTo(50, 66, 94, 34);
        c.drawPath(cable, p);
        // menara
        fill(c, "#F06292");
        roundRect(c, 20, 22, 30, 74, 4);
        roundRect(c, 70, 22, 80, 74, 4);
        fill(c, "#C22E63");
        circle(c, 25, 20, 5f);
        circle(c, 75, 20, 5f);
        // gantungan
        stroke(c, "#B39DDB", 3.5f);
        line(c, 38, 52, 38, 68);
        line(c, 50, 56, 50, 68);
        line(c, 62, 52, 62, 68);
        // dek jalan
        fill(c, "#5B4BC4");
        roundRect(c, 4, 66, 96, 76, 5);
        // air
        stroke(c, "#4A9BE0", 5f);
        Path wave = new Path();
        wave.moveTo(10, 88);
        wave.quadTo(22, 80, 34, 88);
        wave.quadTo(46, 96, 58, 88);
        wave.quadTo(70, 80, 82, 88);
        wave.quadTo(88, 92, 92, 88);
        c.drawPath(wave, p);
    }

    /** Gateway: lingkaran biru + pesawat kertas putih. */
    private void drawTelegram(Canvas c) {
        fill(c, "#2AABEE");
        circle(c, 50, 50, 42);
        // pesawat kertas
        Path plane = new Path();
        plane.moveTo(24, 50);
        plane.lineTo(78, 28);
        plane.lineTo(62, 76);
        plane.lineTo(50, 60);
        plane.close();
        fill(c, "#FFFFFF");
        c.drawPath(plane, p);
        // lipatan pesawat
        Path fold = new Path();
        fold.moveTo(50, 60);
        fold.lineTo(78, 28);
        fold.lineTo(46, 54);
        fold.close();
        fill(c, "#D6EEFB");
        c.drawPath(fold, p);
        stroke(c, "#BFE3F7", 3f);
        line(c, 50, 60, 62, 76);
    }

    /** Tunnel Client: lengkung terowongan + cahaya di ujung + jalan. */
    private void drawTunnel(Canvas c) {
        // badan terowongan
        fill(c, "#5B6B8C");
        Path outer = new Path();
        outer.moveTo(10, 88);
        outer.lineTo(10, 48);
        outer.arcTo(new RectF(10, 8, 90, 88), 180, 180);
        outer.lineTo(90, 88);
        outer.close();
        c.drawPath(outer, p);
        // mulut terowongan gelap
        fill(c, "#2E3A52");
        Path inner = new Path();
        inner.moveTo(24, 88);
        inner.lineTo(24, 50);
        inner.arcTo(new RectF(24, 22, 76, 74), 180, 180);
        inner.lineTo(76, 88);
        inner.close();
        c.drawPath(inner, p);
        // cahaya di ujung
        fill(c, "#FFE082");
        circle(c, 50, 52, 13);
        fill(c, "#FFF3C4");
        circle(c, 50, 52, 8);
        // jalan keluar
        fill(c, "#8FA3C4");
        Path road = new Path();
        road.moveTo(38, 88);
        road.lineTo(46, 64);
        road.lineTo(54, 64);
        road.lineTo(62, 88);
        road.close();
        c.drawPath(road, p);
        stroke(c, "#FFFFFF", 3.5f);
        line(c, 50, 84, 50, 78);
        line(c, 50, 73, 50, 69);
    }

    /** VM Monitor: monitor + grafik denyut status di layar. */
    private void drawMonitor(Canvas c) {
        fill(c, "#37415C");
        roundRect(c, 8, 14, 92, 72, 10);
        fill(c, "#EAF6FF");
        roundRect(c, 15, 21, 85, 65, 6);
        // denyut
        stroke(c, "#2FBF8F", 6f);
        Path pulse = new Path();
        pulse.moveTo(20, 46);
        pulse.lineTo(34, 46);
        pulse.lineTo(41, 30);
        pulse.lineTo(50, 58);
        pulse.lineTo(57, 40);
        pulse.lineTo(63, 46);
        pulse.lineTo(80, 46);
        c.drawPath(pulse, p);
        fill(c, "#F06292");
        circle(c, 80, 46, 4.5f);
        // leher + kaki
        fill(c, "#37415C");
        c.drawRect(44, 72, 56, 82, p);
        roundRect(c, 30, 82, 70, 89, 4);
    }

    /** Relay: node-node proxy berantai terhubung. */
    private void drawRelay(Canvas c) {
        stroke(c, "#9AA7C7", 6f);
        line(c, 24, 72, 50, 30);
        line(c, 50, 30, 78, 64);
        line(c, 24, 72, 78, 64);
        // node
        fill(c, "#F2A93B"); circle(c, 24, 72, 14);
        fill(c, "#8B7CF0"); circle(c, 50, 30, 16);
        fill(c, "#2FBF8F"); circle(c, 78, 64, 14);
        fill(c, "#FFFFFF");
        circle(c, 24, 72, 6);
        circle(c, 50, 30, 7);
        circle(c, 78, 64, 6);
        // panah kecil arah relay
        fill(c, "#5B4BC4");
        Path arrow = new Path();
        arrow.moveTo(66, 40);
        arrow.lineTo(76, 48);
        arrow.lineTo(62, 50);
        arrow.close();
        c.drawPath(arrow, p);
    }

    /** SOCKS: kaus kaki cute (pun SOCKS), beda jelas dari Relay. */
    private void drawSocks(Canvas c) {
        // bentuk kaus kaki
        Path sock = new Path();
        sock.moveTo(34, 10);
        sock.lineTo(62, 10);
        sock.lineTo(62, 48);
        sock.quadTo(62, 58, 70, 64);
        sock.lineTo(84, 74);
        sock.quadTo(94, 82, 88, 90);
        sock.quadTo(82, 97, 70, 95);
        sock.lineTo(44, 90);
        sock.quadTo(30, 87, 32, 72);
        sock.lineTo(34, 40);
        sock.close();
        fill(c, "#FF8A65");
        c.drawPath(sock, p);
        // manset bergaris
        c.save();
        c.clipPath(sock);
        fill(c, "#FFFFFF");
        c.drawRect(30, 10, 66, 18, p);
        fill(c, "#F06292");
        c.drawRect(30, 18, 66, 24, p);
        fill(c, "#FFFFFF");
        c.drawRect(30, 24, 66, 29, p);
        // tumit + ujung jari
        fill(c, "#F06292");
        circle(c, 34, 78, 13);
        circle(c, 86, 86, 13);
        // hati kecil di betis
        fill(c, "#FFFFFF");
        circle(c, 44, 44, 5);
        circle(c, 54, 44, 5);
        Path heart = new Path();
        heart.moveTo(39, 47);
        heart.lineTo(59, 47);
        heart.lineTo(49, 58);
        heart.close();
        c.drawPath(heart, p);
        c.restore();
    }

    /** Judul Status Stack: tumpukan lapisan server. */
    private void drawStack(Canvas c) {
        fill(c, "#F2A93B");
        Path top = new Path();
        top.moveTo(50, 8); top.lineTo(90, 28); top.lineTo(50, 48); top.lineTo(10, 28);
        top.close();
        c.drawPath(top, p);
        fill(c, "#8B7CF0");
        Path mid = new Path();
        mid.moveTo(10, 44); mid.lineTo(50, 64); mid.lineTo(90, 44);
        mid.lineTo(90, 56); mid.lineTo(50, 76); mid.lineTo(10, 56);
        mid.close();
        c.drawPath(mid, p);
        fill(c, "#4A9BE0");
        Path bot = new Path();
        bot.moveTo(10, 64); bot.lineTo(50, 84); bot.lineTo(90, 64);
        bot.lineTo(90, 76); bot.lineTo(50, 96); bot.lineTo(10, 76);
        bot.close();
        c.drawPath(bot, p);
    }

    /** Bagian Layanan: grid empat kotak layanan. */
    private void drawServices(Canvas c) {
        fill(c, "#F06292"); roundRect(c, 10, 10, 46, 46, 10);
        fill(c, "#4A9BE0"); roundRect(c, 54, 10, 90, 46, 10);
        fill(c, "#2FBF8F"); roundRect(c, 10, 54, 46, 90, 10);
        fill(c, "#F2A93B"); roundRect(c, 54, 54, 90, 90, 10);
        fill(c, "#FFFFFF");
        circle(c, 28, 28, 6);
        circle(c, 72, 28, 6);
        circle(c, 28, 72, 6);
        circle(c, 72, 72, 6);
    }

    /** Bagian Analitik: grafik batang naik. */
    private void drawAnalytics(Canvas c) {
        stroke(c, "#9AA7C7", 6f);
        line(c, 14, 88, 90, 88);
        fill(c, "#4A9BE0"); roundRect(c, 20, 58, 34, 86, 5);
        fill(c, "#8B7CF0"); roundRect(c, 43, 40, 57, 86, 5);
        fill(c, "#F06292"); roundRect(c, 66, 20, 80, 86, 5);
        fill(c, "#F2A93B");
        circle(c, 73, 14, 6);
    }

    /** Bagian Riwayat: kotak arsip + jam. */
    private void drawHistory(Canvas c) {
        fill(c, "#F2A93B");
        roundRect(c, 8, 22, 92, 40, 8);
        fill(c, "#E8A33D");
        roundRect(c, 14, 40, 86, 88, 8);
        fill(c, "#FFFFFF");
        roundRect(c, 38, 48, 62, 56, 4);
        // jam kecil
        fill(c, "#FFFFFF");
        circle(c, 50, 74, 11);
        stroke(c, "#5B4BC4", 4f);
        line(c, 50, 74, 50, 67);
        line(c, 50, 74, 55, 77);
    }


    // ---------- ikon menu Atur (v2.8, gaya sama dengan ikon layanan) ----------

    private void drawMegaphone(Canvas c) {
        fill(c, "#F06292");
        Path cone = new Path();
        cone.moveTo(18, 42); cone.lineTo(72, 20); cone.lineTo(72, 80); cone.lineTo(18, 58);
        cone.close(); c.drawPath(cone, p);
        fill(c, "#C22E63"); roundRect(c, 68, 16, 80, 84, 6);
        fill(c, "#5B4BC4"); roundRect(c, 24, 56, 38, 86, 6);
        stroke(c, "#F2A93B", 6f);
        c.drawArc(new RectF(76, 30, 98, 70), -55, 110, false, p);
    }

    private void drawNote(Canvas c) {
        fill(c, "#FFFFFF"); roundRect(c, 22, 10, 78, 90, 8);
        stroke(c, "#D9C7E7", 4f); roundRect(c, 22, 10, 78, 90, 8);
        fill(c, "#F2A93B"); c.drawRect(22, 10, 78, 26, p);
        stroke(c, "#8B7CF0", 6f);
        line(c, 34, 42, 66, 42); line(c, 34, 58, 66, 58); line(c, 34, 74, 54, 74);
    }

    private void drawPalette(Canvas c) {
        fill(c, "#F6C177");
        Path body = new Path();
        body.addCircle(50, 50, 40, Path.Direction.CW);
        c.drawPath(body, p);
        fill(c, "#FFF3F6"); circle(c, 66, 68, 13);
        fill(c, "#F06292"); circle(c, 34, 32, 9);
        fill(c, "#4A9BE0"); circle(c, 58, 26, 9);
        fill(c, "#2FBF8F"); circle(c, 26, 56, 9);
        fill(c, "#8B7CF0"); circle(c, 44, 48, 8);
    }

    private void drawMoon(Canvas c) {
        // sabit via path even-odd (tanpa perlu tahu warna latar)
        Path cut = new Path();
        cut.setFillType(Path.FillType.EVEN_ODD);
        cut.addCircle(46, 50, 38, Path.Direction.CW);
        cut.addCircle(68, 38, 32, Path.Direction.CW);
        fill(c, "#F2C94C"); c.drawPath(cut, p);
        fill(c, "#8B7CF0"); circle(c, 78, 70, 6);
        fill(c, "#F06292"); circle(c, 88, 52, 4);
    }

    private void drawSun(Canvas c) {
        stroke(c, "#F2A93B", 7f);
        for (int i = 0; i < 8; i++) {
            double a = Math.PI * i / 4;
            line(c, 50 + (float) Math.cos(a) * 30, 50 + (float) Math.sin(a) * 30,
                    50 + (float) Math.cos(a) * 42, 50 + (float) Math.sin(a) * 42);
        }
        fill(c, "#F6C177"); circle(c, 50, 50, 24);
        fill(c, "#8B5A2B"); circle(c, 42, 47, 3); circle(c, 58, 47, 3);
        stroke(c, "#8B5A2B", 4f);
        c.drawArc(new RectF(40, 48, 60, 64), 20, 140, false, p);
    }

    private void drawLock(Canvas c) {
        stroke(c, "#8B7CF0", 9f);
        c.drawArc(new RectF(28, 12, 72, 58), 180, 180, false, p);
        fill(c, "#F2A93B"); roundRect(c, 18, 42, 82, 90, 12);
        fill(c, "#5B4BC4"); circle(c, 50, 62, 8);
        c.drawRect(46, 62, 54, 78, p);
    }

    private void drawSave(Canvas c) {
        fill(c, "#4A9BE0"); roundRect(c, 14, 12, 86, 88, 10);
        fill(c, "#FFFFFF"); roundRect(c, 28, 12, 72, 44, 4);
        fill(c, "#2563A8"); roundRect(c, 56, 18, 68, 38, 3);
        fill(c, "#DCEFFF"); roundRect(c, 26, 56, 74, 88, 4);
        stroke(c, "#8B7CF0", 5f); line(c, 36, 68, 64, 68); line(c, 36, 79, 56, 79);
    }

    private void drawFolder(Canvas c) {
        fill(c, "#E8A33D");
        Path back = new Path();
        back.moveTo(10, 26); back.lineTo(42, 26); back.lineTo(52, 38);
        back.lineTo(90, 38); back.lineTo(90, 84); back.lineTo(10, 84); back.close();
        c.drawPath(back, p);
        fill(c, "#F6C177");
        Path front = new Path();
        front.moveTo(10, 46); front.lineTo(90, 46); front.lineTo(84, 88);
        front.lineTo(16, 88); front.close();
        c.drawPath(front, p);
    }

    private void drawGeneric(Canvas c) {
        fill(c, "#8B7CF0");
        roundRect(c, 14, 14, 86, 86, 18);
        fill(c, "#FFFFFF");
        circle(c, 50, 50, 12);
    }
}
