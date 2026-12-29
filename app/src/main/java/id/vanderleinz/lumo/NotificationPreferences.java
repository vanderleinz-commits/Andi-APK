package id.vanderleinz.lumo;

import android.content.Context;
import android.content.SharedPreferences;

final class NotificationPreferences {
    static final String SNAP = "snap_to_edge";
    static final String OPACITY = "pet_opacity";
    static final String PET_SIZE = "pet_size_dp";
    static final String ALERT_TIME = "alert_time_ms";
    static final String DANCE = "dance";
    static final String PRIVATE_PREVIEWS = "private_previews";
    static final String GLASSES = "andi_glasses";
    static final String CHARACTER = "andi_character";
    static final String BUBBLE_MOTION = "bubble_motion";
    static final String MUSIC_CARD_OPEN = "music_card_open";
    static final String SHORTCUTS = "quick_shortcuts";
    static final String LYRICS_CONSENT = "lyrics_consent";
    static final String[] SHORTCUT_LABELS = {"Kalender", "Home", "Senter", "Daya", "Kunci", "Screenshot",
            "Kartu musik", "Mode tenang", "Fokus 25 menit", "Ganti karakter"};
    // Preserve the first six bit positions for installations before 0.6.
    static final int DEFAULT_SHORTCUTS = 0b0111000111;
    static final String AUTO_TUCK = "auto_tuck";
    static final String QUIET = "quiet";
    static final String APP_PREFIX = "preview.";
    static final int OFF = 0;
    static final int ICON = 1;
    static final int SENDER = 2;
    static final int MESSAGE = 3;
    static final String[] LABELS = {"Sembunyikan", "Ikon saja", "Nama pengirim (percakapan)", "Pratinjau lengkap"};

    private NotificationPreferences() { }

    static SharedPreferences get(Context context) {
        return context.getSharedPreferences("notification_preferences", Context.MODE_PRIVATE);
    }

    static PetStyle character(SharedPreferences preferences) {
        return PetStyle.fromId(preferences.getString(CHARACTER, PetStyle.CLASSIC.id));
    }

    static int appPreview(SharedPreferences preferences, String packageName) {
        int mode = preferences.getInt(APP_PREFIX + packageName, MESSAGE);
        return mode >= OFF && mode <= MESSAGE ? mode : MESSAGE;
    }
}
