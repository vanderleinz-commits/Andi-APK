package id.vanderleinz.lumo;

import android.Manifest;
import android.app.Activity;
import android.app.AlertDialog;
import android.app.NotificationManager;
import android.content.ComponentName;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.provider.Settings;
import android.view.Gravity;
import android.view.View;
import android.view.WindowInsets;
import android.view.accessibility.AccessibilityManager;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Switch;
import android.widget.Toast;

import androidx.core.content.ContextCompat;

import java.text.Collator;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.Map;

public final class MainActivity extends Activity {
    static final String ACTION_LYRICS = "id.vanderleinz.andi.LYRICS";
    static final String ACTION_CALENDAR = "id.vanderleinz.andi.CALENDAR";
    static final String ACTION_QUICK_ACCESS = "id.vanderleinz.andi.QUICK_ACCESS";
    static final String ACTION_MUSIC_ACCESS = "id.vanderleinz.andi.MUSIC_ACCESS";
    private static final int REQUEST_ANDI_NOTIFICATIONS = 1;
    private static final String ASKED_FOR_NOTIFICATIONS = "asked_for_notifications";
    private static final int NAVY = 0xff101530;
    private static final int PAPER = 0xfffaf8f2;
    private static final int CREAM = 0xfffffefb;
    private static final int MUTED = 0xff48556b;
    private static final int COCOA = 0xffffcf91;
    private static final int MINT = 0xff92f2c0;
    private Button toggle;
    private TextView status;
    private Button focus;
    private Button overlayPermission;
    private Button listenerPermission;
    private Button andiNotifications;
    private Button exactAlarms;
    private Button accessibilityPermission;
    private Button lyricsPermission;
    private final Handler ui = new Handler(Looper.getMainLooper());
    private final Runnable tickFocus = this::renderFocus;

    private final BroadcastReceiver stateReceiver = new BroadcastReceiver() {
        @Override
        public void onReceive(Context context, Intent intent) {
            renderState();
        }
    };

    private static final int LILAC = 0xffded6ff;
    private final Button[] tabs = new Button[3];
    private final LinearLayout[] pages = new LinearLayout[3];
    private int selectedPage;
    private ScrollView scroll;
    private PetStage sky;
    private PetView preview;
    private final PetView[] portraits = new PetView[PetStyle.values().length];
    private Button characters;
    private Switch quietSwitch;
    private Button opacity;
    private Button nextReminder;
    private Button musicAccess;
    private Button calendar;
    private Button size;
    private Button alertTime;
    private SharedPreferences preferences;
    private String pendingAction;
    private boolean waitingForMusic;
    private Button nextPermission;
    private static final String SHOW = "show";
    private static final String MUSIC = "music";
    private static final String FOCUS = "focus";
    private int focusMinutes = 25;

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        preferences = NotificationPreferences.get(this);
        if (state != null) {
            pendingAction = state.getString("pending_action");
            waitingForMusic = state.getBoolean("waiting_for_music");
            focusMinutes = state.getInt("minutes", 25);
        }
        scroll = new ScrollView(this);
        LinearLayout shell = column();
        shell.setBackgroundColor(PAPER);
        shell.setGravity(Gravity.CENTER_HORIZONTAL);
        LinearLayout top = column();
        top.setPadding(dp(18), dp(6), dp(18), dp(4));
        shell.addView(top, new LinearLayout.LayoutParams(-1, -2));
        shell.addView(scroll, new LinearLayout.LayoutParams(-1, 0, 1));
        LinearLayout content = column();
        content.setGravity(Gravity.CENTER_HORIZONTAL);
        content.setPadding(dp(18), 0, dp(18), dp(26));
        scroll.addView(content);
        LinearLayout panel = column();
        int width = Math.min(dp(510), Math.max(1, getResources().getDisplayMetrics().widthPixels - dp(36)));
        content.addView(panel, new LinearLayout.LayoutParams(width, -2));

        LinearLayout header = new LinearLayout(this);
        header.setGravity(Gravity.CENTER_VERTICAL);
        header.addView(heading("andi.", 37), new LinearLayout.LayoutParams(0, -2, 1));
        status = label("", 13, NAVY);
        status.setTypeface(Typeface.DEFAULT_BOLD);
        status.setPadding(dp(13), dp(7), dp(13), dp(7));
        status.setAccessibilityLiveRegion(TextView.ACCESSIBILITY_LIVE_REGION_POLITE);
        header.addView(status);
        add(top, header, -2, 0);

        LinearLayout navigation = new LinearLayout(this);
        navigation.setBackground(shape(0xffeae9e6, 24));
        navigation.setPadding(dp(3), dp(3), dp(3), dp(3));
        add(top, navigation, -2, 5);
        String[] titles = {"Beranda", "Gaya", "Izin"};
        for (int i = 0; i < titles.length; i++) {
            int index = i;
            Button tab = action(titles[i], CREAM, () -> selectPage(index, true));
            tab.setPadding(dp(3), dp(4), dp(3), dp(4));
            tab.setGravity(Gravity.CENTER);
            tab.setMinHeight(dp(44));
            navigation.addView(tab, new LinearLayout.LayoutParams(0, -2, 1));
            tabs[i] = tab;
            pages[i] = column();
            add(panel, pages[i], -2, 10);
        }
        buildHome(pages[0]);
        buildStyle(pages[1]);
        buildPermissions(pages[2]);
        selectPage(state == null ? 0 : state.getInt("page"), false);
        setContentView(shell);

        if (Build.VERSION.SDK_INT >= 30) {
            getWindow().setDecorFitsSystemWindows(false);
            shell.setOnApplyWindowInsetsListener((view, insets) -> {
                android.graphics.Insets safe = insets.getInsets(
                        WindowInsets.Type.systemBars() | WindowInsets.Type.displayCutout());
                view.setPadding(safe.left, safe.top, safe.right, safe.bottom);
                return insets;
            });
            shell.requestApplyInsets();
        }
    }

    private LinearLayout column() {
        LinearLayout panel = new LinearLayout(this);
        panel.setOrientation(LinearLayout.VERTICAL);
        return panel;
    }

    private void selectPage(int index, boolean animate) {
        selectedPage = index;
        for (int i = 0; i < pages.length; i++) {
            boolean active = i == index;
            tabs[i].setSelected(active);
            tabs[i].setTextColor(active ? CREAM : MUTED);
            tabs[i].setBackground(active ? shape(NAVY, 22) : null);
            pages[i].animate().cancel();
            pages[i].setVisibility(active ? View.VISIBLE : View.GONE);
        }
        scroll.scrollTo(0, 0);
        LinearLayout page = pages[index];
        boolean motion = animate && preferences.getBoolean(NotificationPreferences.BUBBLE_MOTION, true)
                && android.animation.ValueAnimator.areAnimatorsEnabled();
        page.setAlpha(motion ? .3f : 1f);
        page.setTranslationY(motion ? dp(12) : 0);
        if (motion) page.animate().translationY(0).alpha(1f).setDuration(210).start();
    }

    private void buildHome(LinearLayout home) {
        sky = new PetStage(this);
        preview = new PetView(this);
        preview.setMotion(preferences.getBoolean(NotificationPreferences.BUBBLE_MOTION, true));
        preview.setGlasses(preferences.getBoolean(NotificationPreferences.GLASSES, false));
        preview.setOnClickListener(view -> preview.react());
        sky.addView(preview, new android.widget.FrameLayout.LayoutParams(-1, -1));
        add(home, sky, dp(174), 0);

        LinearLayout strip = new LinearLayout(this);
        for (PetStyle style : PetStyle.values()) {
            LinearLayout cell = column();
            cell.setGravity(Gravity.CENTER_HORIZONTAL);
            cell.setFocusable(true);
            cell.setContentDescription("Pilih " + style.label);
            PetView portrait = new PetView(this);
            portrait.setStaticPreview();
            portrait.setCharacter(style);
            portrait.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
            portraits[style.ordinal()] = portrait;
            cell.addView(portrait, new LinearLayout.LayoutParams(dp(54), dp(54)));
            TextView caption = label(style.label, 13, NAVY);
            caption.setGravity(Gravity.CENTER);
            caption.setTypeface(Typeface.DEFAULT_BOLD);
            caption.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
            cell.addView(caption);
            cell.setOnClickListener(view -> selectCharacter(style));
            strip.addView(cell, new LinearLayout.LayoutParams(0, -2, 1));
        }
        add(home, strip, -2, 12);
        toggle = action("", NAVY, this::toggleOverlay);
        toggle.setTextColor(CREAM);
        toggle.setMinHeight(dp(54));
        toggle.setTextSize(17);
        toggle.setGravity(Gravity.CENTER);
        toggle.setTypeface(Typeface.DEFAULT_BOLD);
        add(home, toggle, -2, 12);
        add(home, heading("Aktivitas", 21), -2, 14);
        LinearLayout pair = new LinearLayout(this);
        pair.setBaselineAligned(false);
        focus = tile("Fokus", LILAC, R.drawable.ic_andi_focus, this::toggleFocus);
        calendar = tile("Kalender", COCOA, R.drawable.ic_andi_calendar, this::showCalendar);
        pair.addView(focus, new LinearLayout.LayoutParams(0, -1, 1));
        LinearLayout.LayoutParams second = new LinearLayout.LayoutParams(0, -1, 1);
        second.leftMargin = dp(10);
        pair.addView(calendar, second);
        add(home, pair, -2, 9);
        musicAccess = action("", CREAM, () -> {
            requestOverlay(MUSIC);
        });
        withIcon(musicAccess, R.drawable.ic_andi_music);
        add(home, musicAccess, -2, 10);
        nextReminder = action("", CREAM, this::showCalendar);
        withIcon(nextReminder, R.drawable.ic_andi_calendar);
        add(home, nextReminder, -2, 9);
        quietSwitch = setting("Mode tenang", preferences, NotificationPreferences.QUIET, false);
        add(home, quietSwitch, -2, 9);
        add(home, label("Ketuk Andi untuk pintasan, dua kali untuk musik. Tahan 3 detik untuk menyembunyikan.", 13, MUTED), -2, 12);
    }

    private Button tile(String title, int color, int icon, Runnable click) {
        Button tile = action(title, color, click);
        tile.setGravity(Gravity.CENTER);
        tile.setCompoundDrawablesWithIntrinsicBounds(0, icon, 0, 0);
        tile.setCompoundDrawableTintList(android.content.res.ColorStateList.valueOf(NAVY));
        tile.setCompoundDrawablePadding(dp(6));
        tile.setMinHeight(dp(78));
        return tile;
    }

    private void withIcon(Button button, int icon) {
        button.setCompoundDrawablesRelativeWithIntrinsicBounds(icon, 0, 0, 0);
        button.setCompoundDrawableTintList(android.content.res.ColorStateList.valueOf(NAVY));
        button.setCompoundDrawablePadding(dp(12));
    }

    private void buildStyle(LinearLayout style) {
        add(style, heading("Karakter & gerakan", 21), -2, 0);
        characters = action("", LILAC, this::chooseCharacter);
        renderCharacter(NotificationPreferences.character(preferences));
        add(style, characters, -2, 10);
        size = action("", CREAM, () -> chooseValue("Ukuran Andi", NotificationPreferences.PET_SIZE,
                new int[]{80, 104, 124}, new String[]{"Kecil", "Sedang", "Besar"}, 104));
        add(style, size, -2, 8);
        opacity = action("", CREAM, () -> chooseValue("Opasitas karakter", NotificationPreferences.OPACITY,
                new int[]{55, 75, 100}, new String[]{"55%", "75%", "100%"}, 100));
        add(style, opacity, -2, 8);
        add(style, setting("Menempel ke tepi layar", preferences, NotificationPreferences.SNAP, false), -2, 8);
        Switch glasses = setting("Kacamata", preferences, NotificationPreferences.GLASSES, false);
        glasses.setOnCheckedChangeListener((button, checked) -> {
            preferences.edit().putBoolean(NotificationPreferences.GLASSES, checked).apply();
            preview.setGlasses(checked);
        });
        add(style, glasses, -2, 8);
        Switch motion = setting("Animasi Andi & kartu", preferences, NotificationPreferences.BUBBLE_MOTION, true);
        motion.setOnCheckedChangeListener((button, checked) -> {
            preferences.edit().putBoolean(NotificationPreferences.BUBBLE_MOTION, checked).apply();
            preview.setMotion(checked);
        });
        add(style, motion, -2, 8);
        add(style, setting("Menari saat musik diputar", preferences, NotificationPreferences.DANCE, true), -2, 8);
        add(style, setting("Menepi saat mengetik", preferences, NotificationPreferences.AUTO_TUCK, false), -2, 8);
        add(style, action("Pilih pintasan menu", MINT, () -> chooseShortcuts(preferences)), -2, 8);
        add(style, heading("Kartu notifikasi", 21), -2, 19);
        alertTime = action("", CREAM, () -> chooseValue("Durasi notifikasi", NotificationPreferences.ALERT_TIME,
                new int[]{2000, 3500, 5000, 8000}, new String[]{"2 detik", "3,5 detik", "5 detik", "8 detik"}, 3500));
        add(style, alertTime, -2, 9);
        Switch privacySwitch = setting("Privat · hanya ikon aplikasi", preferences, NotificationPreferences.PRIVATE_PREVIEWS, false);
        add(style, privacySwitch, -2, 8);
        add(style, action("Notifikasi per aplikasi", CREAM, () -> chooseNotificationApp(preferences)), -2, 8);
        add(style, label("Mode privat menyembunyikan isi semua pesan. Pilihan per aplikasi tersimpan.", 13, MUTED), -2, 10);
        renderOptions();
    }

    private void chooseValue(String title, String key, int[] values, String[] labels, int fallback) {
        int current = preferences.getInt(key, fallback);
        int selection = -1;
        for (int i = 0; i < values.length; i++) if (current == values[i]) selection = i;
        new AlertDialog.Builder(this).setTitle(title).setSingleChoiceItems(labels, selection, (dialog, i) -> {
            preferences.edit().putInt(key, values[i]).apply();
            renderOptions();
            dialog.dismiss();
        }).setNegativeButton("Batal", null).show();
    }

    private void renderOptions() {
        opacity.setText(getString(R.string.opacity, preferences.getInt(NotificationPreferences.OPACITY, 100)));
        int dpSize = preferences.getInt(NotificationPreferences.PET_SIZE, 104);
        size.setText(getString(R.string.pet_size, dpSize == 80 ? "Kecil" : dpSize == 124 ? "Besar" : "Sedang"));
        int ms = preferences.getInt(NotificationPreferences.ALERT_TIME, 3500);
        alertTime.setText(getString(R.string.card_duration, ms == 3500 ? "3,5" : String.valueOf(ms / 1000)));
    }

    @Override
    protected void onSaveInstanceState(Bundle state) {
        super.onSaveInstanceState(state);
        state.putInt("page", selectedPage);
        state.putString("pending_action", pendingAction);
        state.putBoolean("waiting_for_music", waitingForMusic);
        state.putInt("minutes", focusMinutes);
    }

    @Override
    protected void onStart() {
        super.onStart();
        IntentFilter filter = new IntentFilter(FloatingPetService.ACTION_STATE);
        ContextCompat.registerReceiver(this, stateReceiver, filter, ContextCompat.RECEIVER_NOT_EXPORTED);
    }

    @Override
    protected void onResume() {
        super.onResume();
        renderState();
        if (waitingForMusic) {
            waitingForMusic = false;
            if (hasListenerAccess(this)) requestOverlay(MUSIC);
            else showPermissions();
        } else if (pendingAction != null) {
            String action = pendingAction;
            pendingAction = null;
            if (Settings.canDrawOverlays(this)) requestOverlay(action);
            else showPermissions();
        }
        openRequestedPanel();
    }

    @Override
    protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        setIntent(intent);
        openRequestedPanel();
    }

    private void openRequestedPanel() {
        String action = getIntent().getAction();
        if (ACTION_QUICK_ACCESS.equals(action)) {
            getIntent().setAction(null);
            showPermissions();
            explainQuickActions();
        } else if (ACTION_MUSIC_ACCESS.equals(action)) {
            getIntent().setAction(null);
            showPermissions();
            explainListener();
        } else if (ACTION_CALENDAR.equals(action)) {
            getIntent().setAction(null);
            showCalendar();
        } else if (ACTION_LYRICS.equals(action)) {
            getIntent().setAction(null);
            showLyricsConsent();
        }
    }

    private void showLyricsConsent() {
        SharedPreferences preferences = NotificationPreferences.get(this);
        boolean allowed = preferences.getBoolean(NotificationPreferences.LYRICS_CONSENT, false);
        new AlertDialog.Builder(this).setTitle("Akses pencarian lirik")
                .setMessage("Untuk mencari lirik, Andi mengirim judul dan nama artis lagu aktif ke LRCLIB selama panel lirik ditampilkan.")
                .setNegativeButton("Kembali", null)
                .setPositiveButton(allowed ? "Nonaktifkan" : "Izinkan", (dialog, which) -> {
                    preferences.edit().putBoolean(NotificationPreferences.LYRICS_CONSENT, !allowed).apply();
                    renderPermissionStatus();
                }).show();
    }

    private void showCalendar() {
        java.util.List<ReminderReceiver.Reminder> reminders = ReminderReceiver.list(this);
        String[] rows = new String[reminders.size() + 2];
        rows[0] = "Pilih tanggal dan jam";
        rows[1] = "Ingatkan dalam beberapa menit";
        java.text.DateFormat formatter = java.text.DateFormat.getDateTimeInstance(
                java.text.DateFormat.MEDIUM, java.text.DateFormat.SHORT);
        for (int index = 0; index < reminders.size(); index++) {
            ReminderReceiver.Reminder reminder = reminders.get(index);
            rows[index + 2] = formatter.format(new java.util.Date(reminder.time)) + " · " + reminder.title;
        }
        AlertDialog.Builder dialog = new AlertDialog.Builder(this).setTitle("Kalender cepat")
                .setItems(rows, (window, index) -> {
                    if (index == 0) pickReminderDate();
                    else if (index == 1) {
                        int[] minutes = {5, 10, 15, 30, 60};
                        new AlertDialog.Builder(this).setTitle("Ingatkan dalam")
                                .setItems(new String[]{"5 menit", "10 menit", "15 menit", "30 menit", "1 jam"},
                                        (choice, i) -> saveReminder(System.currentTimeMillis() + minutes[i] * 60_000L))
                                .setNegativeButton("Batal", null).show();
                    } else {
                        ReminderReceiver.Reminder reminder = reminders.get(index - 2);
                        new AlertDialog.Builder(this).setTitle(reminder.title).setMessage(rows[index])
                                .setNegativeButton("Kembali", (confirm, which) -> showCalendar())
                                .setPositiveButton("Hapus", (confirm, which) -> {
                                    ReminderReceiver.delete(this, reminder.id);
                                    renderState();
                                    showCalendar();
                                }).show();
                    }
                }).setNegativeButton("Tutup", null);
        if (Build.VERSION.SDK_INT >= 31 && !ReminderReceiver.canScheduleExact(this)) {
            dialog.setNeutralButton("Izin pengingat", (window, which) -> openSetting(new Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM, appUri())));
        }
        dialog.show();
    }

    private void pickReminderDate() {
        java.util.Calendar date = java.util.Calendar.getInstance();
        android.app.DatePickerDialog days = new android.app.DatePickerDialog(this, (pick, year, month, day) -> {
            date.set(year, month, day);
            new android.app.TimePickerDialog(this, (clock, hour, minute) -> {
                date.set(java.util.Calendar.HOUR_OF_DAY, hour);
                date.set(java.util.Calendar.MINUTE, minute);
                date.set(java.util.Calendar.SECOND, 0);
                date.set(java.util.Calendar.MILLISECOND, 0);
                if (date.getTimeInMillis() <= System.currentTimeMillis()) {
                    Toast.makeText(this, "Pilih waktu yang masih akan datang.", Toast.LENGTH_SHORT).show();
                    return;
                }
                saveReminder(date.getTimeInMillis());
            }, date.get(java.util.Calendar.HOUR_OF_DAY), date.get(java.util.Calendar.MINUTE),
                    android.text.format.DateFormat.is24HourFormat(this)).show();
        }, date.get(java.util.Calendar.YEAR), date.get(java.util.Calendar.MONTH), date.get(java.util.Calendar.DAY_OF_MONTH));
        days.getDatePicker().setMinDate(System.currentTimeMillis());
        days.show();
    }

    private void saveReminder(long time) {
        android.widget.EditText title = new android.widget.EditText(this);
        title.setHint("Nama acara");
        title.setSingleLine(true);
        title.setFilters(new android.text.InputFilter[]{new android.text.InputFilter.LengthFilter(100)});
        AlertDialog dialog = new AlertDialog.Builder(this).setTitle("Pengingat baru").setView(title)
                .setNegativeButton("Batal", null).setPositiveButton("Simpan", null).create();
        dialog.setOnShowListener(ignored -> dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(button -> {
            String event = title.getText().toString().trim();
            if (event.isEmpty()) {
                title.setError("Isi nama acara.");
                return;
            }
            if (time <= System.currentTimeMillis()) {
                Toast.makeText(this, "Pilih waktu yang masih akan datang.", Toast.LENGTH_SHORT).show();
                dialog.dismiss();
                pickReminderDate();
                return;
            }
            boolean exact = ReminderReceiver.add(this, event, time);
            renderState();
            Toast.makeText(this, exact ? "Pengingat tersimpan." :
                    "Pengingat tersimpan. Android bisa menundanya jika izin alarm tepat waktu mati.",
                    Toast.LENGTH_LONG).show();
            dialog.dismiss();
            if (!getSystemService(NotificationManager.class).areNotificationsEnabled()) {
                new AlertDialog.Builder(this).setTitle("Terima pengingat saat layar terkunci")
                        .setMessage("Izinkan notifikasi Andi agar pengingat bisa muncul di panel Android meski Andi sedang tersembunyi.")
                        .setNegativeButton("Nanti", null)
                        .setPositiveButton("Atur notifikasi", (window, which) -> requestAndiNotifications()).show();
            }
        }));
        dialog.show();
    }

    @Override
    protected void onStop() {
        ui.removeCallbacks(tickFocus);
        unregisterReceiver(stateReceiver);
        super.onStop();
    }

    private void chooseCharacter() {
        SharedPreferences settings = preferences;
        PetStyle selected = NotificationPreferences.character(settings);
        boolean glasses = settings.getBoolean(NotificationPreferences.GLASSES, false);
        ScrollView scroll = new ScrollView(this);
        LinearLayout catalog = new LinearLayout(this);
        catalog.setOrientation(LinearLayout.VERTICAL);
        catalog.setPadding(dp(14), dp(8), dp(14), dp(12));
        scroll.addView(catalog);
        AlertDialog dialog = new AlertDialog.Builder(this)
                .setTitle("Pilih karakter Andi")
                .setView(scroll)
                .setNegativeButton("Tutup", null)
                .create();
        PetStyle[] styles = PetStyle.values();
        LinearLayout row = null;
        for (int i = 0; i < styles.length; i++) {
            if (i % 2 == 0) {
                row = new LinearLayout(this);
                add(catalog, row, -2, i == 0 ? 0 : 8);
            }
            PetStyle style = styles[i];
            boolean active = style == selected;
            LinearLayout tile = new LinearLayout(this);
            tile.setOrientation(LinearLayout.VERTICAL);
            tile.setGravity(Gravity.CENTER_HORIZONTAL);
            tile.setPadding(dp(7), dp(4), dp(10), dp(10));
            tile.setBackground(new android.graphics.drawable.RippleDrawable(
                    android.content.res.ColorStateList.valueOf(0x25142139), surface(active ? MINT : CREAM, 8), null));
            tile.setFocusable(true);
            tile.setContentDescription(style.label + (active ? ", sedang dipakai" : ""));
            tile.setAccessibilityDelegate(new android.view.View.AccessibilityDelegate() {
                @Override
                public void onInitializeAccessibilityNodeInfo(android.view.View host,
                        android.view.accessibility.AccessibilityNodeInfo info) {
                    super.onInitializeAccessibilityNodeInfo(host, info);
                    info.setClassName(Button.class.getName());
                    info.setSelected(active);
                }
            });

            PetView thumbnail = new PetView(this);
            thumbnail.setStaticPreview();
            thumbnail.setGlasses(glasses);
            thumbnail.setCharacter(style);
            thumbnail.setImportantForAccessibility(android.view.View.IMPORTANT_FOR_ACCESSIBILITY_NO);
            tile.addView(thumbnail, new LinearLayout.LayoutParams(-1, dp(83)));
            TextView name = label(style.label, 14, NAVY);
            name.setGravity(Gravity.CENTER);
            name.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
            name.setImportantForAccessibility(android.view.View.IMPORTANT_FOR_ACCESSIBILITY_NO);
            tile.addView(name, new LinearLayout.LayoutParams(-1, -2));
            LinearLayout.LayoutParams cell = new LinearLayout.LayoutParams(0, -1, 1f);
            if (i % 2 == 1) cell.setMarginStart(dp(8));
            row.addView(tile, cell);
            tile.setOnClickListener(view -> {
                selectCharacter(style);
                dialog.dismiss();
            });
        }
        dialog.show();
    }

    private void selectCharacter(PetStyle style) {
        preferences.edit().putString(NotificationPreferences.CHARACTER, style.id).apply();
        renderCharacter(style);
        preview.react();
    }

    private void renderCharacter(PetStyle style) {
        characters.setText(getString(R.string.character, style.label));
        sky.setSky(style);
        for (PetStyle candidate : PetStyle.values()) {
            PetView portrait = portraits[candidate.ordinal()];
            GradientDrawable tile = shape(candidate.sky, 18);
            boolean active = candidate == style;
            if (active) tile.setStroke(dp(3), NAVY);
            portrait.setBackground(tile);
            ((View) portrait.getParent()).setSelected(active);
        }
        preview.setCharacter(style);
        preview.setContentDescription("Pratinjau " + style.label + ". Ketuk untuk melihat ekspresinya.");
    }

    private void chooseShortcuts(SharedPreferences settings) {
        int selected = settings.getInt(NotificationPreferences.SHORTCUTS, NotificationPreferences.DEFAULT_SHORTCUTS);
        boolean[] checked = new boolean[NotificationPreferences.SHORTCUT_LABELS.length];
        for (int i = 0; i < checked.length; i++) checked[i] = (selected & (1 << i)) != 0;
        AlertDialog dialog = new AlertDialog.Builder(this).setTitle("Pilih 1–6 pintasan")
                .setMultiChoiceItems(NotificationPreferences.SHORTCUT_LABELS, checked,
                        (window, index, enabled) -> checked[index] = enabled)
                .setNegativeButton("Batal", null)
                .setPositiveButton("Simpan", null).show();
        dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(view -> {
            int enabled = 0;
            for (int i = 0; i < checked.length; i++) if (checked[i]) enabled |= 1 << i;
            if (enabled == 0 || Integer.bitCount(enabled) > 6) {
                Toast.makeText(this, "Pilih satu sampai enam pintasan.", Toast.LENGTH_SHORT).show();
                return;
            }
            settings.edit().putInt(NotificationPreferences.SHORTCUTS, enabled).apply();
            dialog.dismiss();
        });
    }

    private void showPermissions() {
        selectPage(2, true);
    }

    private void buildPermissions(LinearLayout rows) {
        add(rows, heading("Agar Andi melayang", 21), -2, 0);
        nextPermission = action("", MINT, () -> {
            if (!Settings.canDrawOverlays(this)) requestOverlay(SHOW);
            else if (!hasListenerAccess(this)) explainListener();
            else selectPage(0, true);
        });
        add(rows, nextPermission, -2, 10);
        overlayPermission = permissionRow(rows, "Cukup izin ini untuk menampilkan Andi. Pilih Andi dari daftar Android.",
                () -> {
                    if (Settings.canDrawOverlays(this)) openOverlaySettings();
                    else requestOverlay(SHOW);
                });
        add(rows, heading("Sesuai kebutuhan", 21), -2, 14);
        listenerPermission = permissionRow(rows, "Andi bisa membaca isi notifikasi dan sesi musik di perangkat. Pilih Andi untuk mengaktifkannya.",
                this::openNotificationAccess);
        andiNotifications = permissionRow(rows, "Izinkan Andi mengirim notifikasi pengingat dan statusnya.",
                this::requestAndiNotifications);
        if (Build.VERSION.SDK_INT >= 31) {
            exactAlarms = permissionRow(rows, "Aktifkan agar pengingat kalender bisa berbunyi tepat waktu.",
                    () -> openSetting(new Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM, appUri())));
        }
        accessibilityPermission = permissionRow(rows,
                "Pilih Andi · Tombol cepat untuk aksi Daya, Kunci, dan Screenshot. Kunci dan Screenshot perlu Android 9.",
                this::explainQuickActions);
        if (Build.VERSION.SDK_INT >= 33) {
            Button appInfo = permissionRow(rows,
                    "Jika akses dibatasi, buka Info aplikasi, ketuk ⋮, pilih Izinkan setelan terbatas, lalu kembali untuk mengaktifkan aksesnya.",
                    () -> openSetting(new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, appUri())));
            appInfo.setText(R.string.app_info);
        }
        lyricsPermission = permissionRow(rows, "Pilih apakah Andi boleh mencari lirik lagu lewat LRCLIB.",
                this::showLyricsConsent);
        Button install = permissionRow(rows, "Lihat langkah memasang atau memperbarui APK trial.",
                this::showInstallGuide);
        install.setText(R.string.install_guide);

    }

    private Button permissionRow(LinearLayout rows, String description, Runnable action) {
        Button button = action("", CREAM, action);
        add(rows, button, -2, 8);

        TextView explanation = label(description, 13, MUTED);
        explanation.setPadding(dp(6), 0, dp(6), dp(4));
        add(rows, explanation, -2, 1);
        return button;
    }

    private void renderPermissionStatus() {
        NotificationManager notifications = getSystemService(NotificationManager.class);
        boolean listening = hasListenerAccess(this);
        boolean floating = Settings.canDrawOverlays(this);
        overlayPermission.setVisibility(floating ? View.VISIBLE : View.GONE);
        nextPermission.setText(!floating ? "Aktifkan izin melayang" :
                listening ? "Siap digunakan · ke Beranda" : "Opsional · hubungkan musik & pesan");
        musicAccess.setText(listening ? "Buka kartu musik" : "Hubungkan musik & notifikasi");
        setPermissionStatus(overlayPermission, "Tampil di atas aplikasi", Settings.canDrawOverlays(this));
        setPermissionStatus(listenerPermission, "Akses notifikasi dan musik", listening);
        setPermissionStatus(andiNotifications, "Notifikasi dari Andi", notifications.areNotificationsEnabled());
        if (exactAlarms != null) {
            setPermissionStatus(exactAlarms, "Alarm & pengingat", ReminderReceiver.canScheduleExact(this));
        }
        boolean quickActionsEnabled = getSystemService(AccessibilityManager.class)
                .getEnabledAccessibilityServiceList(android.accessibilityservice.AccessibilityServiceInfo.FEEDBACK_ALL_MASK)
                .stream().anyMatch(service -> {
                    android.content.pm.ServiceInfo info = service.getResolveInfo().serviceInfo;
                    return getPackageName().equals(info.packageName) && QuickActionsService.class.getName().equals(info.name);
                });
        setPermissionStatus(accessibilityPermission, "Aksesibilitas tombol cepat", quickActionsEnabled);
        setPermissionStatus(lyricsPermission, "Pencarian lirik",
                NotificationPreferences.get(this).getBoolean(NotificationPreferences.LYRICS_CONSENT, false));
    }

    private void setPermissionStatus(Button button, String title, boolean enabled) {
        button.setText(getString(enabled ? R.string.permission_on : R.string.permission_off, title));
        button.setTextColor(enabled ? 0xff186556 : NAVY);
    }

    static boolean hasListenerAccess(Context context) {
        return Build.VERSION.SDK_INT >= 27
                ? context.getSystemService(NotificationManager.class).isNotificationListenerAccessGranted(
                        new ComponentName(context, PhoneEvents.class))
                : PhoneEvents.isConnected();
    }

    private void explainQuickActions() {
        new AlertDialog.Builder(this).setTitle("Tombol sistem")
                .setMessage("Untuk daya, kunci, dan screenshot, pilih Andi · Tombol cepat di Aksesibilitas. "
                        + "Andi menjalankan aksi ketika kamu mengetuk pintasannya. Layanan ini tidak membaca isi layar.")
                .setPositiveButton("Buka Aksesibilitas", (dialog, which) ->
                        openSetting(new Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)))
                .setNegativeButton("Nanti", null).show();
    }

    private void explainListener() {
        new AlertDialog.Builder(this).setTitle("Musik & notifikasi")
                .setMessage("Android memberikan akses ke sesi musik dan isi notifikasi bersama-sama. "
                        + "Andi memproses pesan di HP. Pilih Andi di Setelan. Saat kamu kembali, kartu akan dibuka jika ada lagu.")
                .setNegativeButton("Batal", null)
                .setPositiveButton("Buka Setelan", (dialog, which) -> {
                    waitingForMusic = true;
                    openNotificationAccess();
                }).show();
    }

    private void openNotificationAccess() {
        if (Build.VERSION.SDK_INT >= 30) {
            Intent details = new Intent(Settings.ACTION_NOTIFICATION_LISTENER_DETAIL_SETTINGS)
                    .putExtra(Settings.EXTRA_NOTIFICATION_LISTENER_COMPONENT_NAME,
                            new ComponentName(this, PhoneEvents.class).flattenToString());
            try {
                startActivity(details);
                return;
            } catch (android.content.ActivityNotFoundException | SecurityException ignored) {
                // Some devices expose only the list of notification listeners.
            }
        }
        openSetting(new Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS));
    }

    private void requestAndiNotifications() {
        if (Build.VERSION.SDK_INT >= 33
                && checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
            SharedPreferences preferences = getPreferences(MODE_PRIVATE);
            if (!preferences.getBoolean(ASKED_FOR_NOTIFICATIONS, false)
                    || shouldShowRequestPermissionRationale(Manifest.permission.POST_NOTIFICATIONS)) {
                preferences.edit().putBoolean(ASKED_FOR_NOTIFICATIONS, true).apply();
                requestPermissions(new String[]{Manifest.permission.POST_NOTIFICATIONS}, REQUEST_ANDI_NOTIFICATIONS);
                return;
            }
        }
        openSetting(new Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
                .putExtra(Settings.EXTRA_APP_PACKAGE, getPackageName()));
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, String[] permissions, int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode == REQUEST_ANDI_NOTIFICATIONS) renderPermissionStatus();
    }

    private void showInstallGuide() {
        new AlertDialog.Builder(this).setTitle("Pasang atau perbarui Andi")
                .setMessage("Unduh APK dari bagian Assets di rilis terbaru, lalu buka untuk memasang. "
                        + "Jika tanda tangan APK berbeda, Android bisa menolak pembaruan. "
                        + "Catat pengingat sebelum menghapus versi lama karena data lokal ikut terhapus.")
                .setNegativeButton("Kembali", null)
                .setPositiveButton("Buka unduhan GitHub", (dialog, which) -> openSetting(new Intent(
                        Intent.ACTION_VIEW, Uri.parse("https://github.com/vanderleinz-commits/Andi-APK/releases/latest")),
                        "Buka rilis Andi-APK di browser."))
                .show();
    }

    private Uri appUri() {
        return Uri.fromParts("package", getPackageName(), null);
    }

    private void openSetting(Intent intent) {
        openSetting(intent, "Buka Setelan Android untuk mengatur izin ini.");
    }

    private void openSetting(Intent intent, String fallback) {
        try {
            startActivity(intent);
        } catch (android.content.ActivityNotFoundException | SecurityException error) {
            waitingForMusic = false;
            Toast.makeText(this, fallback, Toast.LENGTH_SHORT).show();
        }
    }

    private void chooseNotificationApp(SharedPreferences settings) {
        PackageManager packages = getPackageManager();
        Intent launcher = new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER);
        Map<String, String> labels = new LinkedHashMap<>();
        for (ResolveInfo entry : packages.queryIntentActivities(launcher, 0)) {
            String packageName = entry.activityInfo.packageName;
            if (!packageName.equals(getPackageName())) {
                labels.putIfAbsent(packageName, entry.loadLabel(packages).toString());
            }
        }
        if (labels.isEmpty()) {
            Toast.makeText(this, "Belum ada aplikasi yang tersedia.", Toast.LENGTH_SHORT).show();
            return;
        }
        ArrayList<String> appIds = new ArrayList<>(labels.keySet());
        Collator order = Collator.getInstance();
        appIds.sort(Comparator.comparing(labels::get, order));
        Map<String, Integer> counts = new LinkedHashMap<>();
        for (String name : labels.values()) counts.merge(name, 1, Integer::sum);
        CharSequence[] items = new CharSequence[appIds.size()];
        for (int index = 0; index < appIds.size(); index++) {
            String appId = appIds.get(index);
            String name = labels.get(appId);
            if (counts.get(name) > 1) name += " (" + appId + ")";
            items[index] = name + " · " + NotificationPreferences.LABELS[
                    NotificationPreferences.appPreview(settings, appId)];
        }
        new AlertDialog.Builder(this).setTitle("Notifikasi per aplikasi")
                .setItems(items, (dialog, index) -> {
                    String appId = appIds.get(index);
                    new AlertDialog.Builder(this).setTitle(labels.get(appId))
                            .setSingleChoiceItems(NotificationPreferences.LABELS,
                                    NotificationPreferences.appPreview(settings, appId), null)
                            .setNegativeButton("Batal", null)
                            .setPositiveButton("Simpan", (options, button) -> {
                                int mode = ((AlertDialog) options).getListView().getCheckedItemPosition();
                                settings.edit().putInt(NotificationPreferences.APP_PREFIX + appId, mode).apply();
                            }).show();
                })
                .setNegativeButton("Tutup", null).show();
    }

    private void toggleFocus() {
        if (FloatingPetService.isFocusing()) {
            requestOverlay(FOCUS);
            return;
        }
        int[] minutes = {10, 25, 45, 60};
        new AlertDialog.Builder(this).setTitle("Fokus tanpa kartu notifikasi")
                .setItems(new String[]{"10 menit", "25 menit", "45 menit", "60 menit"}, (dialog, i) -> {
                    focusMinutes = minutes[i];
                    requestOverlay(FOCUS);
                }).setNegativeButton("Batal", null).show();
    }

    private void renderFocus() {
        ui.removeCallbacks(tickFocus);
        long remaining = (FloatingPetService.focusRemaining() + 999) / 1000;
        if (!FloatingPetService.isFocusing()) {
            focus.setText(R.string.start_focus);
        } else {
            focus.setText(String.format(java.util.Locale.getDefault(), "Akhiri fokus\n%d:%02d",
                    remaining / 60, remaining % 60));
            ui.postDelayed(tickFocus, 1000);
        }
    }

    private void toggleOverlay() {
        if (FloatingPetService.isShowing()) stopService(new Intent(this, FloatingPetService.class));
        else requestOverlay(SHOW);
    }

    private void openOverlaySettings() {
        Intent settings = new Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION);
        if (Build.VERSION.SDK_INT < 30) settings.setData(appUri());
        try {
            startActivity(settings);
        } catch (android.content.ActivityNotFoundException | SecurityException error) {
            pendingAction = null;
            openSetting(new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, appUri()));
        }
    }

    private void requestOverlay(String action) {
        if (!Settings.canDrawOverlays(this)) {
            pendingAction = action;
            Toast.makeText(this, "Pilih Andi lalu izinkan tampil di atas aplikasi lain.", Toast.LENGTH_LONG).show();
            openOverlaySettings();
            return;
        }
        if (MUSIC.equals(action) && !hasListenerAccess(this)) {
            explainListener();
            return;
        }
        Intent service = new Intent(this, FloatingPetService.class);
        if (FOCUS.equals(action)) {
            service.setAction(FloatingPetService.isFocusing()
                    ? FloatingPetService.ACTION_CANCEL_FOCUS : FloatingPetService.ACTION_START_FOCUS);
            service.putExtra("minutes", focusMinutes);
        } else if (MUSIC.equals(action)) {
            if (FloatingPetService.isFocusing()) {
                Toast.makeText(this, "Akhiri fokus untuk membuka kartu musik.", Toast.LENGTH_SHORT).show();
                return;
            }
            service.setAction(FloatingPetService.ACTION_OPEN_MUSIC);
        }
        try {
            startForegroundService(service);
        } catch (IllegalStateException | SecurityException exception) {
            Toast.makeText(this, "Andi belum bisa ditampilkan. Coba lagi.", Toast.LENGTH_SHORT).show();
        }
    }

    private void renderState() {
        renderFocus();
        renderPermissionStatus();
        renderCharacter(NotificationPreferences.character(preferences));
        quietSwitch.setChecked(preferences.getBoolean(NotificationPreferences.QUIET, false));
        java.util.List<ReminderReceiver.Reminder> reminders = ReminderReceiver.list(this);
        int count = reminders.size();
        nextReminder.setVisibility(count == 0 ? View.GONE : View.VISIBLE);
        if (count > 0) {
            ReminderReceiver.Reminder next = reminders.get(0);
            java.text.DateFormat format = java.text.DateFormat.getDateTimeInstance(
                    java.text.DateFormat.SHORT, java.text.DateFormat.SHORT);
            nextReminder.setText(getString(R.string.next_reminder, next.title, format.format(new java.util.Date(next.time))));
        }
        calendar.setText(count == 0 ? "Kalender" : getString(R.string.reminder_count, count));
        boolean showing = FloatingPetService.isShowing();
        boolean allowed = Settings.canDrawOverlays(this);
        status.setBackground(shape(showing ? MINT : LILAC, 21));
        status.setText(FloatingPetService.isFocusing() ? "Fokus" : showing ? "Melayang" : "Istirahat");
        toggle.setText(showing ? "Sembunyikan Andi" : allowed ? "Tampilkan Andi" : "Izinkan Andi melayang");
    }

    private void add(LinearLayout panel, android.view.View view, int height, int topMargin) {
        LinearLayout.LayoutParams entries = new LinearLayout.LayoutParams(-1, height);
        entries.topMargin = dp(topMargin);
        panel.addView(view, entries);
    }

    private TextView label(String text, int size, int color) {
        TextView view = new TextView(this);
        view.setText(text);
        view.setTextSize(size);
        view.setTextColor(color);
        view.setGravity(Gravity.START | Gravity.CENTER_VERTICAL);
        return view;
    }

    private TextView heading(String title, int size) {
        TextView view = label(title, size, NAVY);
        view.setTypeface(Typeface.create("sans-serif-black", Typeface.NORMAL));
        view.setLetterSpacing(-.045f);
        return view;
    }

    private Button action(String title, int color, Runnable action) {
        Button button = new Button(this);
        button.setAllCaps(false);
        button.setText(title);
        button.setTextColor(NAVY);
        button.setTextSize(15);
        button.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        button.setGravity(Gravity.START | Gravity.CENTER_VERTICAL);
        button.setMinHeight(dp(48));
        button.setBackground(new android.graphics.drawable.RippleDrawable(
                android.content.res.ColorStateList.valueOf(0x25142139), surface(color, 17), null));
        button.setPadding(dp(13), dp(8), dp(13), dp(10));
        button.setOnClickListener(view -> action.run());
        return button;
    }

    private Switch setting(String title, SharedPreferences settings, String key, boolean enabledByDefault) {
        Switch toggle = new Switch(this);
        toggle.setText(title);
        toggle.setTextSize(15);
        toggle.setTextColor(NAVY);
        toggle.setMinHeight(dp(48));
        toggle.setBackground(surface(CREAM, 17));
        toggle.setPadding(dp(13), dp(8), dp(13), dp(10));
        toggle.setChecked(settings.getBoolean(key, enabledByDefault));
        toggle.setOnCheckedChangeListener((view, enabled) -> settings.edit().putBoolean(key, enabled).apply());
        return toggle;
    }

    private android.graphics.drawable.LayerDrawable surface(int color, int radius) {
        GradientDrawable offset = shape(NAVY, radius);
        GradientDrawable face = shape(color, radius);
        face.setStroke(dp(2), NAVY);
        android.graphics.drawable.LayerDrawable background = new android.graphics.drawable.LayerDrawable(
                new android.graphics.drawable.Drawable[]{offset, face});
        background.setLayerInset(0, dp(3), dp(3), 0, 0);
        background.setLayerInset(1, 0, 0, dp(3), dp(3));
        return background;
    }

    private GradientDrawable shape(int color, int radius) {
        GradientDrawable background = new GradientDrawable();
        background.setColor(color);
        background.setCornerRadius(dp(radius));
        return background;
    }

    private int dp(int value) {
        return Math.round(value * getResources().getDisplayMetrics().density);
    }
}
