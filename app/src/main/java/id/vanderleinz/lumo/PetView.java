package id.vanderleinz.lumo;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.drawable.Drawable;
import android.os.SystemClock;
import android.view.View;

final class PetView extends View {
    private static final float CENTER = 60f;

    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path line = new Path();
    private final long born = SystemClock.uptimeMillis();

    private PetStyle style;
    private Drawable body;
    private long lastTouch = born;
    private long reactionUntil;
    private boolean dragging;
    private boolean glasses;
    private boolean floating;
    private boolean staticPreview;
    private boolean lowBattery;

    void setLowBattery(boolean low) {
        lowBattery = low;
        invalidate();
    }
    private boolean motion = true;
    private boolean dancing;
    private boolean suspended;

    void setMotion(boolean enabled) {
        motion = enabled;
        invalidate();
    }

    void setDancing(boolean active) {
        if (dancing == active) return;
        dancing = active;
        lastTouch = SystemClock.uptimeMillis();
        invalidate();
    }

    void setSuspended(boolean hidden) {
        suspended = hidden;
        if (!hidden) invalidate();
    }

    PetView(Context context) {
        super(context);
        setContentDescription("Andi");
        setCharacter(PetStyle.CLASSIC);
    }

    void setCharacter(PetStyle style) {
        if (this.style == style) return;
        this.style = style;
        body = getContext().getDrawable(style.body);
        body.setBounds(0, 0, 120, 120);
        invalidate();
    }

    void setGlasses(boolean enabled) {
        glasses = enabled;
        invalidate();
    }

    void setFloating() {
        floating = true;
        invalidate();
    }

    void setStaticPreview() {
        staticPreview = true;
        invalidate();
    }

    void react() {
        lastTouch = SystemClock.uptimeMillis();
        reactionUntil = lastTouch + 1250;
        invalidate();
    }

    void setDragging(boolean active) {
        dragging = active;
        lastTouch = SystemClock.uptimeMillis();
        invalidate();
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        long now = SystemClock.uptimeMillis();
        long elapsed = now - born;
        boolean animate = motion && !staticPreview && !suspended && android.animation.ValueAnimator.areAnimatorsEnabled();
        boolean reacting = animate && now < reactionUntil;
        boolean asleep = animate && !dancing && now - lastTouch > 24_000;
        boolean blinking = animate && elapsed % 4200 > 4050;
        float side = Math.min(getWidth(), getHeight());
        float scale = side / 120f;

        canvas.save();
        canvas.translate((getWidth() - side) / 2f, (getHeight() - side) / 2f);
        canvas.scale(scale, scale);
        if (floating) canvas.scale(.91f, .91f, CENTER, CENTER);
        float wave = animate ? (float) Math.sin(elapsed / (dancing ? 145.0 : 490.0)) : 0;
        if (!floating && !staticPreview) {
            fill(0x260a1027);
            canvas.drawOval(35 - wave, 111, 85 + wave, 116, paint);
        }
        if (!staticPreview) canvas.translate(0, -4);
        if (animate) {
            float progress = Math.min(1f, (now - lastTouch) / 720f);
            float spring = reacting ? (float) Math.sin(progress * Math.PI) : 0;
            canvas.translate(0, dragging ? -2 : wave * (asleep ? 1 : 3) - 6 * spring);
            canvas.rotate(dragging ? -9 : wave * (dancing ? 8 : 2), CENTER, CENTER);
            switch (style) {
                case CLASSIC:
                    canvas.rotate(-12 * spring, CENTER, CENTER);
                    canvas.scale(1 + .03f * wave, 1 - .045f * wave, CENTER, 70);
                    break;
                case MOMO:
                    float bounce = .04f * wave + .11f * spring;
                    canvas.scale(1 - bounce, 1 + bounce, CENTER, 82);
                    break;
                case PIKO:
                    canvas.translate(wave * 3 + spring * 5, 0);
                    if (reacting || dragging || dancing) {
                        stroke(0xffffffff, 4);
                        canvas.drawLine(0, 53, 23, 53, paint);
                        canvas.drawLine(1, 63, 12, 63, paint);
                    }
                    break;
                case LUMI:
                    if (reacting) canvas.rotate(360 * (1 - (1 - progress) * (1 - progress)), CENTER, CENTER);
                    sparkle(canvas, 99, 24, 5 + wave * 2);
                    sparkle(canvas, 21, 91, 4 - wave);
                    break;
            }
        }
        body.draw(canvas);
        drawFace(canvas, reacting, asleep || blinking, wave);
        if (glasses) drawGlasses(canvas);
        canvas.restore();
        if (animate && isShown() && getWindowVisibility() == VISIBLE) {
            postInvalidateDelayed(asleep ? 160 : dancing || reacting ? 32 : 48);
        }
    }

    private void sparkle(Canvas canvas, float x, float y, float r) {
        fill(0xfffff56e);
        line.reset();
        line.moveTo(x, y - r);
        line.quadTo(x + 1, y - 1, x + r, y);
        line.quadTo(x + 1, y + 1, x, y + r);
        line.quadTo(x - 1, y + 1, x - r, y);
        line.quadTo(x - 1, y - 1, x, y - r);
        canvas.drawPath(line, paint);
    }

    private void drawFace(Canvas canvas, boolean happy, boolean closed, float wave) {
        float y = style.eyeY;
        boolean tired = lowBattery && !happy && !dragging && !dancing;
        boolean smileEyes = happy && style != PetStyle.CLASSIC;
        drawEye(canvas, CENTER - style.eyeSpacing, y, closed || tired, smileEyes, wave);
        drawEye(canvas, CENTER + style.eyeSpacing, y, closed || tired,
                smileEyes || (happy && style == PetStyle.CLASSIC), wave);
        if (style == PetStyle.PIKO) return;
        float mouth = style == PetStyle.CLASSIC ? 75 : y + 13;
        if (dragging || tired || (!happy && style == PetStyle.MOMO)) {
            fill(style.faceColor);
            canvas.drawCircle(CENTER, mouth, tired ? 2.8f : 4.2f, paint);
        } else {
            if (smileEyes) fill(style.faceColor);
            else stroke(style.faceColor, style == PetStyle.LUMI ? 4 : 2.3f);
            float width = smileEyes ? 9 : 5;
            line.reset();
            line.moveTo(CENTER - width, mouth);
            line.quadTo(CENTER, mouth + (smileEyes ? 18 : 5), CENTER + width, mouth);
            canvas.drawPath(line, paint);
        }
    }

    private void drawEye(Canvas canvas, float x, float y, boolean closed, boolean happy, float wave) {
        if ((happy && style != PetStyle.PIKO) || closed) {
            stroke(style.faceColor, 3.3f);
            line.reset();
            line.moveTo(x - 6, y + 1);
            line.quadTo(x, happy ? y - 9 : y + 3, x + 6, y + 1);
            canvas.drawPath(line, paint);
            return;
        }
        fill(style.faceColor);
        switch (style) {
            case CLASSIC:
                canvas.drawRoundRect(x - 6.6f, y - 11, x + 6.6f, y + 11, 7, 7, paint);
                break;
            case MOMO:
                canvas.drawCircle(x, y, 7.5f, paint);
                break;
            case PIKO:
                stroke(style.faceColor, 2.2f);
                canvas.drawArc(x - 14, y - 14, x + 14, y + 14, 200, 284, false, paint);
                fill(style.faceColor);
                float offset = dragging || happy ? 6 : 4 * wave + 2;
                canvas.drawOval(x + offset - 8, y - 12, x + offset + 8, y + 12, paint);
                break;
            case LUMI:
                canvas.save();
                canvas.rotate(17, x, y);
                canvas.drawRoundRect(x - 4.5f, y - 10, x + 4.5f, y + 10, 2, 2, paint);
                canvas.restore();
                break;
        }
    }

    private void drawGlasses(Canvas canvas) {
        float y = style.eyeY;
        float width = style.eyeSpacing - 2;
        float left = CENTER - style.eyeSpacing;
        float right = CENTER + style.eyeSpacing;
        stroke(style == PetStyle.CLASSIC ? 0xffd59455 : style.faceColor, 1.6f);
        canvas.drawRoundRect(left - width, y - 14, left + width, y + 14, 10, 10, paint);
        canvas.drawRoundRect(right - width, y - 14, right + width, y + 14, 10, 10, paint);
        canvas.drawLine(left + width, y, right - width, y, paint);
    }

    @Override protected void onVisibilityChanged(View changed, int visibility) {
        super.onVisibilityChanged(changed, visibility);
        if (visibility == VISIBLE) invalidate();
    }

    @Override
    protected void onWindowVisibilityChanged(int visibility) {
        super.onWindowVisibilityChanged(visibility);
        if (visibility == VISIBLE) invalidate();
    }

    private void fill(int color) {
        paint.setStyle(Paint.Style.FILL);
        paint.setColor(color);
    }

    private void stroke(int color, float width) {
        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeWidth(width);
        paint.setStrokeCap(Paint.Cap.ROUND);
        paint.setStrokeJoin(Paint.Join.ROUND);
        paint.setColor(color);
    }
}
