package id.andri.musemulti;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Path;
import android.widget.ImageView;

/** ImageView crop lingkaran dengan cincin putih, buat maskot 2D. */
public class CircleImageView extends ImageView {
    private final Paint ring = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path clip = new Path();

    public CircleImageView(Context ctx) {
        super(ctx);
        setScaleType(ScaleType.CENTER_CROP);
        ring.setStyle(Paint.Style.STROKE);
        ring.setColor(Color.WHITE);
    }

    @Override
    protected void onDraw(Canvas c) {
        float w = getWidth(), h = getHeight();
        float cx = w / 2f, cy = h / 2f;
        float r = Math.min(w, h) / 2f;
        float ringW = Math.max(2f, r * 0.045f);
        clip.reset();
        clip.addCircle(cx, cy, r - ringW, Path.Direction.CW);
        c.save();
        c.clipPath(clip);
        super.onDraw(c);
        c.restore();
        ring.setStrokeWidth(ringW);
        c.drawCircle(cx, cy, r - ringW / 2f, ring);
    }
}
