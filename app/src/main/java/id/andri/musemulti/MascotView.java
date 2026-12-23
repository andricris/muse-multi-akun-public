package id.andri.musemulti;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.view.View;

/**
 * Maskot orisinal: kucing chibi gambar canvas (bukan aset dari app lain).
 * Lingkaran pastel + wajah kucing krem, telinga, pita, pipi merona.
 * Mode avatar: lingkaran warna per slot + inisial nama.
 */
public class MascotView extends View {
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Palette pal;
    private final String initial; // null = maskot penuh

    private static final int[] AVATAR_COLORS = {
            0xFFF8BBD0, 0xFFC8E6C9, 0xFFD1C4E9, 0xFFBBDEFB, 0xFFFFE0B2,
            0xFFF0F4C3, 0xFFB2DFDB, 0xFFFFCDD2, 0xFFD7CCC8, 0xFFCFD8DC
    };

    public MascotView(Context ctx, Palette pal) {
        super(ctx);
        this.pal = pal;
        this.initial = null;
    }

    public MascotView(Context ctx, Palette pal, String name, int slot) {
        super(ctx);
        this.pal = pal;
        this.initial = (name == null || name.trim().isEmpty())
                ? "?" : name.trim().substring(0, 1).toUpperCase();
        setTag(slot);
    }

    @Override
    protected void onDraw(Canvas c) {
        super.onDraw(c);
        float w = getWidth(), h = getHeight();
        float cx = w / 2f, cy = h / 2f, r = Math.min(w, h) / 2f;

        if (initial != null) {
            int slot = getTag() instanceof Integer ? (Integer) getTag() : 1;
            paint.setColor(AVATAR_COLORS[Math.abs(slot - 1) % AVATAR_COLORS.length]);
            c.drawCircle(cx, cy, r, paint);
            drawEars(c, cx, cy, r * 0.62f, Color.parseColor("#FFF6EC"));
            paint.setColor(Color.parseColor("#FFF6EC"));
            c.drawCircle(cx, cy + r * 0.08f, r * 0.62f, paint);
            paint.setColor(pal.deep);
            paint.setTextAlign(Paint.Align.CENTER);
            paint.setFakeBoldText(true);
            paint.setTextSize(r * 0.85f);
            Paint.FontMetrics fm = paint.getFontMetrics();
            c.drawText(initial, cx, cy + r * 0.08f - (fm.ascent + fm.descent) / 2f, paint);
            return;
        }

        // Lingkaran latar pastel + cincin putih
        paint.setColor(Color.WHITE);
        c.drawCircle(cx, cy, r, paint);
        paint.setColor(pal.soft);
        c.drawCircle(cx, cy, r * 0.94f, paint);
        // Bintang kecil dekorasi
        paint.setColor(pal.primary);
        drawSparkle(c, cx - r * 0.62f, cy - r * 0.45f, r * 0.10f);
        drawSparkle(c, cx + r * 0.66f, cy + r * 0.30f, r * 0.08f);
        paint.setColor(Color.WHITE);
        drawSparkle(c, cx + r * 0.55f, cy - r * 0.60f, r * 0.07f);

        float fr = r * 0.58f;               // radius wajah
        float fy = cy + r * 0.10f;
        drawEars(c, cx, fy, fr, Color.parseColor("#FFF6EC"));
        // Wajah
        paint.setColor(Color.parseColor("#FFF6EC"));
        c.drawCircle(cx, fy, fr, paint);
        // Poni / bercak warna di dahi
        paint.setColor(pal.primary);
        Path tuft = new Path();
        tuft.moveTo(cx - fr * 0.55f, fy - fr * 0.78f);
        tuft.quadTo(cx, fy - fr * 1.18f, cx + fr * 0.55f, fy - fr * 0.78f);
        tuft.quadTo(cx + fr * 0.28f, fy - fr * 0.52f, cx, fy - fr * 0.72f);
        tuft.quadTo(cx - fr * 0.28f, fy - fr * 0.52f, cx - fr * 0.55f, fy - fr * 0.78f);
        tuft.close();
        c.drawPath(tuft, paint);

        // Mata bulat mengkilap
        paint.setColor(Color.parseColor("#3A2430"));
        c.drawCircle(cx - fr * 0.36f, fy - fr * 0.05f, fr * 0.13f, paint);
        c.drawCircle(cx + fr * 0.36f, fy - fr * 0.05f, fr * 0.13f, paint);
        paint.setColor(Color.WHITE);
        c.drawCircle(cx - fr * 0.32f, fy - fr * 0.10f, fr * 0.045f, paint);
        c.drawCircle(cx + fr * 0.40f, fy - fr * 0.10f, fr * 0.045f, paint);

        // Hidung + mulut kecil
        paint.setColor(pal.primary);
        c.drawOval(new RectF(cx - fr * 0.07f, fy + fr * 0.16f,
                cx + fr * 0.07f, fy + fr * 0.27f), paint);
        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeWidth(fr * 0.045f);
        paint.setStrokeCap(Paint.Cap.ROUND);
        paint.setColor(Color.parseColor("#3A2430"));
        Path mouth = new Path();
        mouth.moveTo(cx, fy + fr * 0.27f);
        mouth.quadTo(cx - fr * 0.10f, fy + fr * 0.40f, cx - fr * 0.20f, fy + fr * 0.32f);
        mouth.moveTo(cx, fy + fr * 0.27f);
        mouth.quadTo(cx + fr * 0.10f, fy + fr * 0.40f, cx + fr * 0.20f, fy + fr * 0.32f);
        c.drawPath(mouth, paint);
        paint.setStyle(Paint.Style.FILL);

        // Pipi merona
        paint.setColor(Color.argb(110, 244, 114, 182));
        c.drawOval(new RectF(cx - fr * 0.78f, fy + fr * 0.14f,
                cx - fr * 0.42f, fy + fr * 0.36f), paint);
        c.drawOval(new RectF(cx + fr * 0.42f, fy + fr * 0.14f,
                cx + fr * 0.78f, fy + fr * 0.36f), paint);

        // Pita di telinga kanan
        float bx = cx + fr * 0.72f, by = fy - fr * 0.82f;
        paint.setColor(pal.deep);
        Path bowL = new Path();
        bowL.moveTo(bx, by);
        bowL.lineTo(bx - fr * 0.34f, by - fr * 0.20f);
        bowL.lineTo(bx - fr * 0.34f, by + fr * 0.20f);
        bowL.close();
        c.drawPath(bowL, paint);
        Path bowR = new Path();
        bowR.moveTo(bx, by);
        bowR.lineTo(bx + fr * 0.34f, by - fr * 0.20f);
        bowR.lineTo(bx + fr * 0.34f, by + fr * 0.20f);
        bowR.close();
        c.drawPath(bowR, paint);
        paint.setColor(pal.primary);
        c.drawCircle(bx, by, fr * 0.12f, paint);
    }

    private void drawEars(Canvas c, float cx, float fy, float fr, int color) {
        paint.setColor(color);
        Path left = new Path();
        left.moveTo(cx - fr * 0.82f, fy - fr * 0.45f);
        left.lineTo(cx - fr * 0.95f, fy - fr * 1.15f);
        left.lineTo(cx - fr * 0.25f, fy - fr * 0.88f);
        left.close();
        c.drawPath(left, paint);
        Path right = new Path();
        right.moveTo(cx + fr * 0.82f, fy - fr * 0.45f);
        right.lineTo(cx + fr * 0.95f, fy - fr * 1.15f);
        right.lineTo(cx + fr * 0.25f, fy - fr * 0.88f);
        right.close();
        c.drawPath(right, paint);
        // Dalam telinga
        paint.setColor(Color.argb(160, 244, 114, 182));
        Path li = new Path();
        li.moveTo(cx - fr * 0.72f, fy - fr * 0.58f);
        li.lineTo(cx - fr * 0.80f, fy - fr * 0.98f);
        li.lineTo(cx - fr * 0.40f, fy - fr * 0.80f);
        li.close();
        c.drawPath(li, paint);
        Path ri = new Path();
        ri.moveTo(cx + fr * 0.72f, fy - fr * 0.58f);
        ri.lineTo(cx + fr * 0.80f, fy - fr * 0.98f);
        ri.lineTo(cx + fr * 0.40f, fy - fr * 0.80f);
        ri.close();
        c.drawPath(ri, paint);
    }

    private void drawSparkle(Canvas c, float x, float y, float s) {
        Path p = new Path();
        p.moveTo(x, y - s);
        p.quadTo(x, y, x + s, y);
        p.quadTo(x, y, x, y + s);
        p.quadTo(x, y, x - s, y);
        p.quadTo(x, y, x, y - s);
        p.close();
        c.drawPath(p, paint);
    }
}
