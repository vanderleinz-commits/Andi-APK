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
        int sky;
        switch (style) {
            case MOMO: sky = 0xffffccab; break;
            case PIKO: sky = 0xffa0e7d9; break;
            case LUMI: sky = 0xffd7c5ff; break;
            default: sky = 0xffb2c7ff;
        }
        GradientDrawable backdrop = new GradientDrawable();
        backdrop.setCornerRadius(26 * density);
        backdrop.setColor(sky);
        setBackground(backdrop);
    }

    @Override protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        float w = getWidth();
        float h = getHeight();
        brush.setColor(0x23142139);
        for (float x = 8 * density; x < w; x += 15 * density) {
            for (float y = 8 * density; y < h; y += 15 * density) {
                canvas.drawCircle(x, y, density * .85f, brush);
            }
        }
        brush.setColor(0xfffff9e6);
        canvas.drawCircle(.04f * w, h, h * .33f, brush);
        canvas.drawCircle(.19f * w, h, h * .18f, brush);
        canvas.drawCircle(.99f * w, h, h * .42f, brush);
        canvas.drawCircle(.81f * w, h, h * .23f, brush);
        sparkle(canvas, w * .20f, h * .33f, 14, 0xffffdf67);
        sparkle(canvas, w * .13f, h * .51f, 6, 0xffffffff);
        sparkle(canvas, w * .83f, h * .24f, 8, 0xffffffff);
        sparkle(canvas, w * .77f, h * .45f, 12, 0xffffdf67);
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
