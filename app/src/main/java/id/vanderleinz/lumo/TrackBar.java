package id.vanderleinz.lumo;

import android.content.Context;
import android.content.res.ColorStateList;
import android.media.session.PlaybackState;
import android.os.SystemClock;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.SeekBar;
import android.widget.TextView;

final class TrackBar extends LinearLayout implements SeekBar.OnSeekBarChangeListener {
    private final SeekBar bar;
    private final TextView elapsed;
    private final TextView total;
    private final Runnable tick = this::refresh;
    private PlaybackState state;
    private long duration;
    private boolean visible;
    private boolean scrubbing;
    private String track;
    private String scrubTrack;

    TrackBar(Context context) {
        super(context);
        setGravity(Gravity.CENTER_VERTICAL);
        elapsed = timeLabel(context);
        bar = new PositionSlider(context);
        bar.setMax(1000);
        bar.setContentDescription("Posisi lagu");
        bar.setProgressTintList(ColorStateList.valueOf(0xff236b55));
        bar.setThumbTintList(ColorStateList.valueOf(0xff236b55));
        bar.setOnSeekBarChangeListener(this);
        addView(bar, new LayoutParams(0, -1, 1));
        total = timeLabel(context);
        setVisibility(GONE);
    }

    private TextView timeLabel(Context context) {
        TextView label = new TextView(context);
        label.setTextSize(10);
        label.setTextColor(0xff40516a);
        label.setTypeface(android.graphics.Typeface.MONOSPACE);
        addView(label);
        return label;
    }

    void update(CharSequence title, CharSequence artist, long length, PlaybackState playback) {
        track = title + "\n" + artist + "\n" + length;
        duration = length;
        state = playback;
        boolean show = state != null && state.getPosition() >= 0 && duration > 0;
        setVisibility(show ? VISIBLE : GONE);
        if (show) {
            total.setText(TrackTime.format(length));
            bar.setEnabled((state.getActions() & PlaybackState.ACTION_SEEK_TO) != 0);
        }
        if (!show || !bar.isEnabled() || !track.equals(scrubTrack)) {
            scrubbing = false;
            bar.setPressed(false);
        }
        refresh();
    }

    void setCardVisible(boolean active) {
        if (visible == active) return;
        visible = active;
        if (!active) {
            scrubbing = false;
            bar.setPressed(false);
        }
        refresh();
    }

    private void refresh() {
        removeCallbacks(tick);
        if (!visible || state == null || getVisibility() != VISIBLE || scrubbing) return;
        boolean playing = state.getState() == PlaybackState.STATE_PLAYING;
        long ms = TrackTime.position(state.getPosition(), state.getLastPositionUpdateTime(),
                SystemClock.elapsedRealtime(), playing ? state.getPlaybackSpeed() : 0, duration);
        elapsed.setText(TrackTime.format(ms));
        bar.setProgress((int) (ms * 1000.0 / duration));
        if (playing && ms < duration) postDelayed(tick, 500);
    }

    // Commit a drag once on finger-up. A cancelled gesture must not seek.
    private final class PositionSlider extends SeekBar {
        PositionSlider(Context context) {
            super(context);
        }

        @Override public boolean onTouchEvent(MotionEvent event) {
            if (!isEnabled() || !visible) return false;
            switch (event.getActionMasked()) {
                case MotionEvent.ACTION_DOWN:
                    getParent().requestDisallowInterceptTouchEvent(true);
                    setPressed(true);
                    scrubbing = true;
                    scrubTrack = track;
                    TrackBar.this.removeCallbacks(tick);
                    previewPosition(event.getX());
                    return true;
                case MotionEvent.ACTION_MOVE:
                    if (scrubbing) previewPosition(event.getX());
                    return true;
                case MotionEvent.ACTION_UP:
                    if (scrubbing && track.equals(scrubTrack)) {
                        previewPosition(event.getX());
                        PhoneEvents.seekTo(Math.round(duration * (getProgress() / 1000.0)));
                        performClick();
                    }
                    finishGesture();
                    return true;
                case MotionEvent.ACTION_CANCEL:
                case MotionEvent.ACTION_POINTER_DOWN:
                    finishGesture();
                    return true;
                default:
                    return true;
            }
        }

        @Override public boolean performClick() {
            super.performClick();
            return true;
        }

        private void previewPosition(float x) {
            int width = Math.max(1, getWidth() - getPaddingLeft() - getPaddingRight());
            float ratio = Math.max(0, Math.min(1, (x - getPaddingLeft()) / width));
            if (getLayoutDirection() == View.LAYOUT_DIRECTION_RTL) ratio = 1 - ratio;
            setProgress(Math.round(ratio * getMax()));
            elapsed.setText(TrackTime.format(Math.round(duration * (double) ratio)));
        }

        private void finishGesture() {
            setPressed(false);
            getParent().requestDisallowInterceptTouchEvent(false);
            scrubbing = false;
            TrackBar.this.removeCallbacks(tick);
            if (visible) TrackBar.this.postDelayed(tick, 650);
        }
    }

    @Override public void onStartTrackingTouch(SeekBar seekBar) { }
    @Override public void onStopTrackingTouch(SeekBar seekBar) { }

    // Keyboard and accessibility actions still use the platform seek bar.
    @Override public void onProgressChanged(SeekBar seekBar, int progress, boolean fromUser) {
        if (!fromUser || !visible) return;
        long position = Math.round(duration * (progress / 1000.0));
        elapsed.setText(TrackTime.format(position));
        if (!scrubbing) PhoneEvents.seekTo(position);
    }

    @Override protected void onDetachedFromWindow() {
        removeCallbacks(tick);
        super.onDetachedFromWindow();
    }
}
