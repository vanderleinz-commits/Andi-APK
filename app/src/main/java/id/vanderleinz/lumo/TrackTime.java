package id.vanderleinz.lumo;

import java.util.Locale;

final class TrackTime {
    private TrackTime() { }

    static long position(long start, long updatedAt, long now, float speed, long duration) {
        if (start < 0 || duration <= 0) return 0;
        long delta = updatedAt > 0 ? Math.max(0, now - updatedAt) : 0;
        return Math.max(0, Math.min(duration, (long) (start + delta * (double) speed)));
    }

    static String format(long ms) {
        long seconds = Math.max(0, ms / 1000);
        return String.format(Locale.ROOT, "%d:%02d", seconds / 60, seconds % 60);
    }
}
