package id.andri.musemulti;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.view.View;

/** Donut chart persen slot terpakai. */
public class DonutView extends View {
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Palette pal;
    private float fraction; // 0..1

    public DonutView(Context ctx, Palette pal) {
        super(ctx);
        this.pal = pal;
    }

    public void setFraction(float f) {
        fraction = Math.max(0f, Math.min(1f, f));
        invalidate();
    }

    /** Animasi sweep dari 0 ke fraksi tujuan (pertama tampil). */
    public void animateTo(float target) {
        final float to = Math.max(0f, Math.min(1f, target));
        android.animation.ValueAnimator anim =
                android.animation.ValueAnimator.ofFloat(0f, to);
        anim.setDuration(800);
        anim.setInterpolator(new android.view.animation.DecelerateInterpolator());
        anim.addUpdateListener(a -> setFraction((Float) a.getAnimatedValue()));
        anim.start();
    }

    @Override
    protected void onDraw(Canvas c) {
        super.onDraw(c);
        float w = getWidth(), h = getHeight();
        float stroke = Math.min(w, h) * 0.16f;
        float pad = stroke / 2f + 2f;
        RectF oval = new RectF(pad, pad, w - pad, h - pad);
        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeWidth(stroke);
        paint.setStrokeCap(Paint.Cap.ROUND);
        paint.setColor(pal.track);
        c.drawArc(oval, 0, 360, false, paint);
        if (fraction > 0f) {
            paint.setColor(pal.primary);
            c.drawArc(oval, -90, 360f * fraction, false, paint);
        }
        paint.setStyle(Paint.Style.FILL);
    }
}
