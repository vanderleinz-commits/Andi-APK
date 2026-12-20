package id.vanderleinz.lumo;

import android.app.KeyguardManager;
import android.app.Notification;
import android.content.ComponentName;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.content.pm.ApplicationInfo;
import android.content.pm.ResolveInfo;
import android.graphics.drawable.Drawable;
import android.media.MediaDescription;
import android.media.MediaMetadata;
import android.media.session.MediaController;
import android.media.session.MediaSession;
import android.media.session.MediaSessionManager;
import android.media.session.PlaybackState;
import android.os.Handler;
import android.os.Bundle;
import android.util.Log;
import android.view.KeyEvent;
import android.os.Looper;
import android.service.notification.NotificationListenerService;
import android.service.notification.StatusBarNotification;
import android.text.TextUtils;

import android.support.v4.media.session.MediaControllerCompat;
import android.support.v4.media.session.MediaSessionCompat;
import android.support.v4.media.session.PlaybackStateCompat;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

public final class PhoneEvents extends NotificationListenerService {
    private static final List<String> KNOWN_SOCIAL_APPS = Arrays.asList(
            "com.whatsapp", "com.whatsapp.w4b", "com.instagram.android",
            "com.facebook.katana", "com.facebook.orca", "com.facebook.mlite",
            "org.telegram.messenger", "org.telegram.messenger.web", "org.thunderdog.challegram",
            "com.discord", "jp.naver.line.android", "com.snapchat.android", "com.twitter.android",
            "com.zhiliaoapp.musically", "com.ss.android.ugc.trill",
            "com.tencent.mm", "org.thoughtcrime.securesms");
    private static PhoneEvents connected;
    private static FloatingPetService overlay;
    private final Handler main = new Handler(Looper.getMainLooper());
    private final List<MediaController> controllers = new ArrayList<>();
    private MediaSessionManager manager;
    private MediaController selected;
    private MediaControllerCompat modesController;
    private android.media.session.MediaSession.Token modesToken;
    private final MediaControllerCompat.Callback modeChanges = new MediaControllerCompat.Callback() {
        @Override public void onShuffleModeChanged(int mode) { publishModes(); }
        @Override public void onRepeatModeChanged(int mode) { publishModes(); }
        @Override public void onSessionReady() { publishModes(); }
    };
    private boolean musicShown;
    private boolean clearMusicPending;
    private final Runnable clearMusic = () -> {
        clearMusicPending = false;
        musicShown = false;
        if (connected != this || overlay == null) return;
        // One last lookup before removing a stale card. A player can swap its
        // session without sending the old controller a replacement title.
        reloadActiveSessions();
        if (!musicShown) overlay.showMusic(null, null, null, false, 0);
    };
    // Re-query the session manager during a handoff. Reading only the current
    // controller can keep returning the old title on Android 11.
    private final Runnable reconcilePlayback = this::reloadActiveSessions;

    private void reconcileSoon() {
        main.removeCallbacks(reconcilePlayback);
        main.postDelayed(reconcilePlayback, 350);
        main.postDelayed(reconcilePlayback, 1200);
    }

    private final NotificationDeduplicator recentMessages = new NotificationDeduplicator();

    // Keep each callback tied to its controller. During a track transition the
    // callback may already contain the new title while getMetadata still lags.
    private final java.util.Map<MediaController, SessionChanges> callbacks = new java.util.HashMap<>();

    private final class SessionChanges extends MediaController.Callback {
        final MediaController controller;
        MediaMetadata metadata;
        boolean delivered;

        SessionChanges(MediaController controller) {
            this.controller = controller;
        }

        @Override public void onMetadataChanged(MediaMetadata value) {
            if (callbacks.get(controller) != this) return;
            metadata = value;
            delivered = true;
            publishMusic();
            if (overlay != null) reconcileSoon();
        }

        @Override public void onPlaybackStateChanged(PlaybackState value) {
            if (callbacks.get(controller) != this) return;
            publishMusic();
            if (clearMusicPending) reconcileSoon();
        }

        @Override public void onQueueChanged(List<MediaSession.QueueItem> value) {
            if (callbacks.get(controller) == this) publishMusic();
        }

        @Override public void onSessionDestroyed() {
            if (callbacks.get(controller) == this) main.post(PhoneEvents.this::reloadActiveSessions);
        }
    }

    private final MediaSessionManager.OnActiveSessionsChangedListener sessions = this::replaceControllers;

    static boolean isConnected() { return connected != null; }

    static void attach(FloatingPetService service) {
        overlay = service;
        refreshActiveMusic();
    }

    static void refreshActiveMusic() {
        if (connected != null) connected.reloadActiveSessions();
    }

    static void detach(FloatingPetService service) {
        if (overlay == service) {
            overlay = null;
            if (connected != null) {
                connected.main.removeCallbacks(connected.clearMusic);
                connected.main.removeCallbacks(connected.reconcilePlayback);
                connected.selected = null;
                connected.clearModesController();
                connected.musicShown = false;
                connected.clearMusicPending = false;
            }
        }
    }

    @Override public void onListenerConnected() {
        connected = this;
        manager = getSystemService(MediaSessionManager.class);
        ComponentName component = new ComponentName(this, PhoneEvents.class);
        try {
            manager.addOnActiveSessionsChangedListener(sessions, component, main);
            replaceControllers(manager.getActiveSessions(component));
        } catch (SecurityException ignored) {
            clearControllers();
        }
    }

    @Override public void onListenerDisconnected() { disconnect(); }
    @Override public void onDestroy() { disconnect(); super.onDestroy(); }

    private void disconnect() {
        if (manager != null) {
            try {
                manager.removeOnActiveSessionsChangedListener(sessions);
            } catch (RuntimeException error) {
                Log.w("AndiMusic", "Session listener already unavailable", error);
            }
        }
        manager = null;
        main.removeCallbacks(reconcilePlayback);
        main.removeCallbacks(clearMusic);
        clearMusicPending = false;
        musicShown = false;
        recentMessages.clear();
        selected = null;
        clearModesController();
        clearControllers();
        if (connected == this) {
            connected = null;
            if (overlay != null) {
                overlay.clearMessagePreviews();
                overlay.showMusic(null, null, null, false, 0);
            }
        }
    }

    private void reloadActiveSessions() {
        if (connected != this || manager == null) return;
        try {
            replaceControllers(manager.getActiveSessions(new ComponentName(this, PhoneEvents.class)));
        } catch (RuntimeException error) {
            Log.w("AndiMusic", "Could not reload the active media sessions", error);
            publishMusic();
        }
    }

    private void clearControllers() {
        for (MediaController controller : controllers) {
            try {
                controller.unregisterCallback(callbacks.get(controller));
            } catch (RuntimeException error) {
                Log.w("AndiMusic", "Session already closed", error);
            }
        }
        callbacks.clear();
        controllers.clear();
    }

    private void replaceControllers(List<MediaController> active) {
        if (connected != this) return;
        clearControllers();
        if (active != null) {
            for (MediaController controller : active) {
                try {
                    SessionChanges changes = new SessionChanges(controller);
                    controller.registerCallback(changes, main);
                    callbacks.put(controller, changes);
                    controllers.add(controller);
                } catch (RuntimeException error) {
                    Log.w("AndiMusic", "Skipping unavailable media session", error);
                }
            }
        }
        publishMusic();
    }

    @Override public void onNotificationPosted(StatusBarNotification posted) {
        String packageName = posted.getPackageName();
        if (overlay == null || packageName.equals(getPackageName())) return;
        Notification notification = posted.getNotification();
        if (Notification.CATEGORY_TRANSPORT.equals(notification.category)
                || Notification.CATEGORY_SYSTEM.equals(notification.category)
                || posted.isOngoing() || "android".equals(packageName) || "com.android.systemui".equals(packageName)
                || notification.visibility == Notification.VISIBILITY_SECRET
                || getSystemService(KeyguardManager.class).isKeyguardLocked()) return;
        android.content.SharedPreferences preferences = NotificationPreferences.get(this);
        int previewMode = NotificationPreferences.appPreview(preferences, packageName);
        if (previewMode == NotificationPreferences.OFF) return;
        if (preferences.getBoolean(NotificationPreferences.PRIVATE_PREVIEWS, false)) {
            previewMode = NotificationPreferences.ICON;
        }
        String source = packageName;
        boolean socialApp = KNOWN_SOCIAL_APPS.contains(packageName);
        Drawable appIcon = null;
        PackageManager packages = getPackageManager();
        try {
            ApplicationInfo app = packages.getApplicationInfo(packageName, 0);
            socialApp |= app.category == ApplicationInfo.CATEGORY_SOCIAL;
            source = packages.getApplicationLabel(app).toString();
            Intent launcher = packages.getLaunchIntentForPackage(packageName);
            if (launcher == null) {
                launcher = new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
                        .setPackage(packageName);
            }
            ResolveInfo entry = packages.resolveActivity(launcher, 0);
            if (entry != null && entry.getIconResource() != 0) appIcon = entry.loadIcon(packages);
            if (appIcon == null && app.icon != 0) appIcon = app.loadIcon(packages);
        } catch (PackageManager.NameNotFoundException | RuntimeException error) {
            Log.d("AndiNotifications", "App icon unavailable for " + packageName, error);
        }
        if (appIcon == null && notification.getSmallIcon() != null) {
            try {
                appIcon = notification.getSmallIcon().loadDrawable(this);
                if (appIcon != null) appIcon.mutate().setTint(0xff142139);
            } catch (RuntimeException ignored) {
                // The posting package may have been removed.
            }
        }
        boolean summary = (notification.flags & Notification.FLAG_GROUP_SUMMARY) != 0;
        CharSequence body = "";
        CharSequence title = null;
        CharSequence sender = null;
        boolean conversation = false;
        Notification.MessagingStyle.Message message = null;
        try {
            Bundle extras = notification.extras;
            if (extras != null) title = extras.getCharSequence(Notification.EXTRA_TITLE);
            body = notificationBody(notification);
            if (socialApp && !summary) {
                message = latestMessage(extras);
                conversation = message != null || hasConversationDetails(notification, extras);
                if (conversation) {
                    if (message != null) body = message.getText();
                    sender = senderName(title, message, body);
                }
            }
        } catch (RuntimeException error) {
            Log.w("AndiNotifications", "Could not decode notification details", error);
        }
        if (summary && body.length() == 0) return;
        CharSequence previewText = body;
        if (!summary && !conversation && !TextUtils.isEmpty(title) && !TextUtils.equals(title, body)) {
            previewText = body.length() == 0 ? title : title + "\n" + body;
        }
        String preview = previewMode == NotificationPreferences.MESSAGE ? boundedPreview(previewText, 180) : "";
        String senderPreview = previewMode >= NotificationPreferences.SENDER && sender != null
                ? boundedPreview(sender, 70) : "";
        String group = posted.isGroup() ? posted.getGroupKey() : null;
        String text = conversation || summary ? body.toString() : previewText.toString();
        String author = sender == null ? "" : sender.toString();
        long messageTime = message != null && conversation ? message.getTimestamp() : 0;
        if (!recentMessages.shouldShow(posted.getKey(), group, summary, author, text,
                messageTime, android.os.SystemClock.elapsedRealtime())) return;
        if (preferences.getBoolean(NotificationPreferences.QUIET, false)) {
            overlay.countQuietNotification(packageName, source);
        } else if (!FloatingPetService.isFocusing()) {
            overlay.showAlert(appIcon, source, senderPreview, preview, notification.contentIntent);
        }
    }

    @Override public void onNotificationRemoved(StatusBarNotification removed) {
        recentMessages.remove(removed.getKey());
    }

    private boolean hasConversationDetails(Notification notification, Bundle extras) {
        if (Notification.CATEGORY_MESSAGE.equals(notification.category)) return true;
        return extras != null && (Notification.MessagingStyle.class.getName()
                .equals(extras.getString(Notification.EXTRA_TEMPLATE))
                || !TextUtils.isEmpty(extras.getCharSequence(Notification.EXTRA_CONVERSATION_TITLE)));
    }

    private Notification.MessagingStyle.Message latestMessage(Bundle extras) {
        if (android.os.Build.VERSION.SDK_INT < 30 || extras == null) return null;
        android.os.Parcelable[] parcels = extras.getParcelableArray(Notification.EXTRA_MESSAGES);
        if (parcels == null) return null;
        List<Notification.MessagingStyle.Message> messages =
                Notification.MessagingStyle.Message.getMessagesFromBundleArray(parcels);
        for (int index = messages.size() - 1; index >= 0; index--) {
            Notification.MessagingStyle.Message message = messages.get(index);
            if (!TextUtils.isEmpty(message.getText())) return message;
        }
        return null;
    }

    private CharSequence senderName(CharSequence title, Notification.MessagingStyle.Message message,
                                    CharSequence body) {
        if (android.os.Build.VERSION.SDK_INT >= 30 && message != null) {
            android.app.Person sender = message.getSenderPerson();
            if (sender != null && !TextUtils.isEmpty(sender.getName())) return sender.getName();
        }
        return TextUtils.equals(title, body) ? null : title;
    }

    private CharSequence notificationBody(Notification notification) {
        Bundle extras = notification.extras;
        if (extras == null) return "";
        boolean summary = (notification.flags & Notification.FLAG_GROUP_SUMMARY) != 0;
        if (!summary) {
            CharSequence expanded = extras.getCharSequence(Notification.EXTRA_BIG_TEXT);
            if (expanded != null && expanded.length() > 0) return expanded;
            CharSequence text = extras.getCharSequence(Notification.EXTRA_TEXT);
            if (text != null && text.length() > 0) return text;
        }
        CharSequence[] lines = extras.getCharSequenceArray(Notification.EXTRA_TEXT_LINES);
        if (lines != null) {
            for (int index = lines.length - 1; index >= 0; index--) {
                if (lines[index] != null && lines[index].length() > 0) return lines[index];
            }
        }
        if (summary) return "";
        CharSequence title = extras.getCharSequence(Notification.EXTRA_TITLE);
        return title == null ? "" : title;
    }

    private String boundedPreview(CharSequence text, int limit) {
        return text.subSequence(0, Math.min(text.length(), limit)).toString();
    }

    private void publishMusic() {
        try {
            refreshMusic();
        } catch (RuntimeException error) {
            Log.w("AndiMusic", "Could not read the current media session", error);
        }
    }

    private void refreshMusic() {
        if (overlay == null || connected != this) return;
        Track track = selectTrack();
        selected = track == null ? null : track.controller;
        if (track != null) {
            publishTrack(track.state, track.metadata);
            publishModes();
        } else {
            clearModesController();
            if (musicShown && !clearMusicPending) {
                clearMusicPending = true;
                main.postDelayed(clearMusic, 2200);
            }
        }
    }

    private Track selectTrack() {
        Track best = null;
        int pendingPriority = -1;
        for (MediaController controller : controllers) {
            try {
                PlaybackState state = controller.getPlaybackState();
                int priority = state == null ? -1 : playbackPriority(state.getState());
                if (priority < 0) continue;
                SessionChanges changes = callbacks.get(controller);
                MediaMetadata metadata = changes != null && changes.delivered
                        ? changes.metadata : controller.getMetadata();
                CharSequence title = metadata == null ? null : songTitle(metadata);
                if (TextUtils.isEmpty(title)) {
                    pendingPriority = Math.max(pendingPriority, priority);
                    continue;
                }
                boolean wasSelected = selected != null && controller.getSessionToken().equals(selected.getSessionToken());
                if (best == null || priority > best.priority || (priority == best.priority && wasSelected)) {
                    best = new Track(controller, state, metadata, priority);
                }
            } catch (RuntimeException error) {
                Log.w("AndiMusic", "Could not read a media session", error);
            }
        }
        // Keep the old card during the grace period while a more relevant session loads its title.
        return best != null && best.priority >= pendingPriority ? best : null;
    }

    private static int playbackPriority(int state) {
        switch (state) {
            case PlaybackState.STATE_PLAYING:
            case PlaybackState.STATE_FAST_FORWARDING:
            case PlaybackState.STATE_REWINDING:
                return 2;
            case PlaybackState.STATE_BUFFERING:
            case PlaybackState.STATE_CONNECTING:
            case PlaybackState.STATE_SKIPPING_TO_PREVIOUS:
            case PlaybackState.STATE_SKIPPING_TO_NEXT:
            case PlaybackState.STATE_SKIPPING_TO_QUEUE_ITEM:
                return 1;
            case PlaybackState.STATE_PAUSED:
                return 0;
            default:
                return -1;
        }
    }

    private static final class Track {
        final MediaController controller;
        final PlaybackState state;
        final MediaMetadata metadata;
        final int priority;

        Track(MediaController controller, PlaybackState state, MediaMetadata metadata, int priority) {
            this.controller = controller;
            this.state = state;
            this.metadata = metadata;
            this.priority = priority;
        }
    }

    private CharSequence songTitle(MediaMetadata metadata) {
        CharSequence title = metadata.getText(MediaMetadata.METADATA_KEY_TITLE);
        return TextUtils.isEmpty(title) ? metadata.getDescription().getTitle() : title;
    }

    private void publishTrack(PlaybackState state, MediaMetadata metadata) {
        CharSequence title = songTitle(metadata);
        MediaDescription description = metadata.getDescription();
        android.graphics.Bitmap art = metadata.getBitmap(MediaMetadata.METADATA_KEY_ALBUM_ART);
        if (art == null) art = description.getIconBitmap();
        CharSequence artist = metadata.getText(MediaMetadata.METADATA_KEY_ARTIST);
        if (android.text.TextUtils.isEmpty(artist)) artist = metadata.getText(MediaMetadata.METADATA_KEY_ALBUM_ARTIST);
        if (android.text.TextUtils.isEmpty(artist)) artist = description.getSubtitle();
        main.removeCallbacks(clearMusic);
        clearMusicPending = false;
        musicShown = true;
        overlay.updateLyrics(title, artist, metadata.getLong(MediaMetadata.METADATA_KEY_DURATION), state);
        overlay.showMusic(title, artist, art, state.getState() == PlaybackState.STATE_PLAYING, state.getActions());
    }

    private void clearModesController() {
        if (modesController != null) {
            try {
                modesController.unregisterCallback(modeChanges);
            } catch (RuntimeException error) {
                Log.w("AndiMusic", "Playback modes no longer available", error);
            }
        }
        modesController = null;
        modesToken = null;
    }

    private PlaybackState.CustomAction customMode(boolean shuffle) {
        PlaybackState playback = selected == null ? null : selected.getPlaybackState();
        if (playback == null) return null;
        String wanted = shuffle ? "shuffle" : "repeat";
        for (PlaybackState.CustomAction candidate : playback.getCustomActions()) {
            String id = candidate.getAction().toLowerCase(java.util.Locale.ROOT);
            if (id.endsWith(wanted) || id.endsWith("_" + wanted + "_mode")) return candidate;
        }
        return null;
    }

    private void publishModes() {
        try {
            refreshModes();
        } catch (RuntimeException error) {
            Log.w("AndiMusic", "Could not read playback modes", error);
            if (overlay != null) overlay.updateMusicModes(false, false, -1, -1);
        }
    }

    private void refreshModes() {
        if (overlay == null || selected == null) return;
        PlaybackState state = selected.getPlaybackState();
        if (state == null) return;
        long actions = state.getActions();
        final boolean canShuffle = (actions & PlaybackStateCompat.ACTION_SET_SHUFFLE_MODE) != 0;
        final boolean canRepeat = (actions & PlaybackStateCompat.ACTION_SET_REPEAT_MODE) != 0;
        if (modesToken != null && !selected.getSessionToken().equals(modesToken)) clearModesController();
        if ((canShuffle || canRepeat) && modesController == null) {
            clearModesController();
            modesToken = selected.getSessionToken();
            modesController = new MediaControllerCompat(this, MediaSessionCompat.Token.fromToken(modesToken));
            modesController.registerCallback(modeChanges, main);
        }
        int shuffle = modesController == null ? -1 : modesController.getShuffleMode();
        int repeat = modesController == null ? -1 : modesController.getRepeatMode();
        overlay.updateMusicModes(canShuffle || customMode(true) != null,
                canRepeat || customMode(false) != null, shuffle, repeat);
    }

    static void changePlaybackMode(boolean shuffle) {
        PhoneEvents listener = connected;
        if (listener == null || listener.selected == null) return;
        try {
            listener.sendPlaybackMode(shuffle);
            listener.reconcileSoon();
        } catch (RuntimeException error) {
            Log.w("AndiMusic", "Player rejected a playback mode", error);
        }
    }

    private void sendPlaybackMode(boolean shuffle) {
        PlaybackState.CustomAction custom = customMode(shuffle);
        PlaybackState state = selected.getPlaybackState();
        long supportedAction = shuffle ? PlaybackStateCompat.ACTION_SET_SHUFFLE_MODE :
                PlaybackStateCompat.ACTION_SET_REPEAT_MODE;
        if (modesController != null && state != null && (state.getActions() & supportedAction) != 0) {
            MediaControllerCompat.TransportControls controls = modesController.getTransportControls();
            if (shuffle) {
                controls.setShuffleMode(modesController.getShuffleMode() > PlaybackStateCompat.SHUFFLE_MODE_NONE
                        ? PlaybackStateCompat.SHUFFLE_MODE_NONE : PlaybackStateCompat.SHUFFLE_MODE_ALL);
            } else {
                switch (modesController.getRepeatMode()) {
                    case PlaybackStateCompat.REPEAT_MODE_NONE:
                        controls.setRepeatMode(PlaybackStateCompat.REPEAT_MODE_ONE);
                        break;
                    case PlaybackStateCompat.REPEAT_MODE_ONE:
                        controls.setRepeatMode(PlaybackStateCompat.REPEAT_MODE_ALL);
                        break;
                    default:
                        controls.setRepeatMode(PlaybackStateCompat.REPEAT_MODE_NONE);
                }
            }
        } else if (custom != null) {
            selected.getTransportControls().sendCustomAction(custom, null);
        }
    }

    static void seekTo(long ms) {
        PhoneEvents listener = connected;
        if (listener == null || listener.selected == null) return;
        try {
            MediaController player = listener.selected;
            PlaybackState state = player.getPlaybackState();
            if (state == null || (state.getActions() & PlaybackState.ACTION_SEEK_TO) == 0) return;
            player.getTransportControls().seekTo(Math.max(0, ms));
            listener.reconcileSoon();
        } catch (RuntimeException error) {
            Log.w("AndiMusic", "Player rejected seek", error);
            listener.publishMusic();
        }
    }

    static void control(long action) {
        PhoneEvents listener = connected;
        if (listener == null) return;
        try {
            listener.reloadActiveSessions();
            if (listener.selected != null) listener.sendControl(action);
        } catch (RuntimeException error) {
            Log.w("AndiMusic", "Player rejected the requested control", error);
        } finally {
            listener.publishMusic();
            listener.reconcileSoon();
        }
    }

    private void sendControl(long action) {
        MediaController controller = selected;
        PlaybackState state = controller.getPlaybackState();
        if (state == null || (state.getActions() & action) == 0) return;
        MediaController.TransportControls controls = controller.getTransportControls();
        if (action == PlaybackState.ACTION_SKIP_TO_PREVIOUS) {
            controls.skipToPrevious();
        } else if (action == PlaybackState.ACTION_SKIP_TO_NEXT) {
            controls.skipToNext();
        } else {
            boolean playing = state.getState() == PlaybackState.STATE_PLAYING;
            long toggle = playing ? PlaybackState.ACTION_PAUSE : PlaybackState.ACTION_PLAY;
            if ((state.getActions() & toggle) != 0) {
                if (playing) controls.pause();
                else controls.play();
            } else if ((state.getActions() & PlaybackState.ACTION_PLAY_PAUSE) != 0) {
                int key = KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE;
                if (controller.dispatchMediaButtonEvent(new KeyEvent(KeyEvent.ACTION_DOWN, key))) {
                    controller.dispatchMediaButtonEvent(new KeyEvent(KeyEvent.ACTION_UP, key));
                }
            }
        }
    }
}
