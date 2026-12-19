package id.vanderleinz.lumo;

import android.content.Context;
import android.content.res.ColorStateList;
import android.media.session.PlaybackState;
import android.os.SystemClock;
import android.view.Gravity;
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
        bar = new SeekBar(context);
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
        refresh();
    }

    void setCardVisible(boolean active) {
        if (visible == active) return;
        visible = active;
        if (!active) scrubbing = false;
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

    @Override public void onStartTrackingTouch(SeekBar seekBar) {
        scrubbing = true;
        scrubTrack = track;
        removeCallbacks(tick);
    }

    @Override public void onProgressChanged(SeekBar seekBar, int progress, boolean fromUser) {
        if (!fromUser || !visible) return;
        long position = Math.round(duration * (progress / 1000.0));
        elapsed.setText(TrackTime.format(position));
        if (!scrubbing) PhoneEvents.seekTo(position);
    }

    @Override public void onStopTrackingTouch(SeekBar seekBar) {
        if (scrubbing && visible && bar.isEnabled() && track.equals(scrubTrack)) {
            PhoneEvents.seekTo(Math.round(duration * (bar.getProgress() / 1000.0)));
        }
        scrubbing = false;
        removeCallbacks(tick);
        if (visible) postDelayed(tick, 700);
    }
}
