package id.vanderleinz.lumo;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.drawable.GradientDrawable;
import android.widget.FrameLayout;

/** Small illustrated sky behind the dashboard preview. */
final class PetStage extends FrameLayout {
    private final Paint brush = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path star = new Path();
    private final float density = getResources().getDisplayMetrics().density;

    PetStage(Context context) {
        super(context);
        setClipToOutline(true);
        setWillNotDraw(false);
        for (int i = 0; i < 8; i++) {
            double angle = i * Math.PI / 4;
            float radius = i % 2 == 0 ? 1 : .36f;
            if (i == 0) star.moveTo(1, 0);
            else star.lineTo(radius * (float) Math.cos(angle), radius * (float) Math.sin(angle));
        }
        star.close();
    }

    void setSky(PetStyle style) {
        int sky = style.sky;
        GradientDrawable backdrop = new GradientDrawable();
        backdrop.setCornerRadius(26 * density);
        backdrop.setColor(sky);
        backdrop.setStroke(Math.round(2 * density), 0xff101530);
        setBackground(backdrop);
    }

    @Override protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        float w = getWidth();
        float h = getHeight();
        canvas.save();
        canvas.clipRect(2 * density, 2 * density, w - 2 * density, h - 2 * density);
        brush.setColor(0x29ffffff);
        brush.setStrokeWidth(density);
        for (float x = w / 2 % (24 * density); x < w; x += 24 * density) {
            canvas.drawLine(x, 2 * density, x, h - 2 * density, brush);
        }
        for (float y = 12 * density; y < h; y += 24 * density) {
            canvas.drawLine(2 * density, y, w - 2 * density, y, brush);
        }
        brush.setColor(0x45ffffff);
        canvas.drawCircle(w / 2f, h * .48f, h * .43f, brush);
        brush.setColor(0x86ffffff);
        canvas.drawCircle(.02f * w, h, h * .30f, brush);
        canvas.drawCircle(.15f * w, h, h * .15f, brush);
        canvas.drawCircle(.99f * w, h, h * .34f, brush);
        canvas.drawCircle(.86f * w, h, h * .17f, brush);
        sparkle(canvas, w * .20f, h * .33f, 14, 0xffffdf67);
        sparkle(canvas, w * .13f, h * .51f, 6, 0xffffffff);
        sparkle(canvas, w * .83f, h * .24f, 8, 0xffffffff);
        sparkle(canvas, w * .77f, h * .45f, 12, 0xffffdf67);
        canvas.restore();
    }

    private void sparkle(Canvas canvas, float x, float y, float size, int color) {
        canvas.save();
        canvas.translate(x, y);
        canvas.scale(size * density, size * density);
        brush.setColor(color);
        canvas.drawPath(star, brush);
        brush.setStyle(Paint.Style.STROKE);
        brush.setStrokeWidth(1.35f / size);
        brush.setColor(0xff142139);
        canvas.drawPath(star, brush);
        brush.setStyle(Paint.Style.FILL);
        canvas.restore();
    }
}
