package id.vanderleinz.lumo;

import android.app.Instrumentation;
import android.content.Context;
import android.content.Intent;
import android.media.MediaMetadata;
import android.media.session.MediaSession;
import android.media.session.PlaybackState;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;

import androidx.test.platform.app.InstrumentationRegistry;
import androidx.test.uiautomator.By;
import androidx.test.uiautomator.BySelector;
import androidx.test.uiautomator.UiDevice;
import androidx.test.uiautomator.UiObject2;
import androidx.test.uiautomator.Until;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;

import static org.junit.Assert.*;

public class OverlayTest {
    private final Instrumentation test = InstrumentationRegistry.getInstrumentation();
    private final Context app = test.getTargetContext();
    private final UiDevice device = UiDevice.getInstance(test);
    private MediaSession player;

    @Before public void launch() throws Exception {
        device.wakeUp();
        device.executeShellCommand("wm dismiss-keyguard");
        String pkg = app.getPackageName();
        // Only for the disposable emulator used for this instrumentation run.
        device.executeShellCommand("appops set " + pkg + " SYSTEM_ALERT_WINDOW allow");
        device.executeShellCommand("cmd notification allow_listener " + pkg + "/" + PhoneEvents.class.getName());
        device.executeShellCommand("am start -W -f 0x10008000 -n " + pkg + "/" + MainActivity.class.getName());
        find(By.text("Tampilkan Andi"));
    }

    @After public void stop() {
        if (player != null) player.release();
        app.stopService(new Intent(app, FloatingPetService.class));
        device.waitForIdle();
    }

    private UiObject2 find(BySelector selector) {
        UiObject2 result = device.wait(Until.findObject(selector), 10000);
        assertNotNull("Missing " + selector, result);
        return result;
    }

    @Test public void switchTabsAndStartFocus() {
        find(By.text("Izin")).click();
        find(By.text("Agar Andi melayang"));
        find(By.text("Gaya")).click();
        find(By.textStartsWith("Ukuran Andi")).click();
        find(By.text("Kecil")).click();
        find(By.textContains("Kecil"));
        find(By.text("Beranda")).click();
        find(By.text("Mulai fokus")).click();
        find(By.text("10 menit")).click();
        find(By.textStartsWith("Akhiri fokus")).click();
        find(By.text("Mulai fokus"));
        find(By.text("Sembunyikan Andi")).click();
        find(By.text("Tampilkan Andi"));
    }

    @Test public void characterPickerAndOpacityPersistAcrossTabs() {
        for (String name : new String[]{"Momo", "Piko", "Lumi", "Andi"}) {
            find(By.desc("Pilih " + name)).click();
            find(By.descStartsWith("Pratinjau " + name + ". Ketuk untuk melihat"));
        }
        find(By.text("Gaya")).click();
        find(By.textStartsWith("Opasitas karakter")).click();
        find(By.text("75%")).click();
        find(By.textContains("· 75%"));
        find(By.text("Beranda")).click();
        find(By.text("Gaya")).click();
        find(By.textContains("· 75%")).click();
        find(By.text("100%")).click();
    }

    @Test public void quickReminderCanBeCancelledBeforeAskingForNotifications() {
        find(By.text("Kalender")).click();
        find(By.text("Ingatkan dalam beberapa menit")).click();
        find(By.text("5 menit")).click();
        find(By.text("Pengingat baru"));
        device.pressBack();
        if (device.hasObject(By.text("Pengingat baru"))) device.pressBack();
        find(By.text("Tampilkan Andi"));
        assertTrue(ReminderReceiver.list(app).isEmpty());
    }

    @Test public void notificationReturnsToMusicWithoutReplaying() throws Exception {
        player = new MediaSession(app, "MessageTest");
        track("Background song");
        player.setActive(true);
        find(By.text("Buka kartu musik")).click();
        find(By.text("Background song"));
        String post = "cmd notification post -t Preview andi-ci HelloAndi";
        device.executeShellCommand(post);
        find(By.textContains("HelloAndi"));
        device.executeShellCommand(post);
        assertTrue(device.wait(Until.hasObject(By.text("Background song")), 6500));
        assertFalse(device.hasObject(By.textContains("HelloAndi")));
    }

    private void playback(int state, long position) {
        player.setPlaybackState(new PlaybackState.Builder()
                .setActions(PlaybackState.ACTION_PAUSE | PlaybackState.ACTION_PLAY | PlaybackState.ACTION_SEEK_TO)
                .setState(state, position, state == PlaybackState.STATE_PLAYING ? 1 : 0).build());
    }

    private void track(String name) {
        player.setMetadata(new MediaMetadata.Builder()
                .putString(MediaMetadata.METADATA_KEY_TITLE, name)
                .putString(MediaMetadata.METADATA_KEY_ARTIST, "Test Artist")
                .putLong(MediaMetadata.METADATA_KEY_DURATION, 180000).build());
        playback(PlaybackState.STATE_PLAYING, 1000);
    }

    @Test public void controlAndReopenMusicDuringSessionChanges() {
        player = new MediaSession(app, "TestPlayer");
        player.setCallback(new MediaSession.Callback() {
            @Override public void onPause() { playback(PlaybackState.STATE_PAUSED, 2500); }
            @Override public void onPlay() { playback(PlaybackState.STATE_PLAYING, 2500); }
            @Override public void onSeekTo(long ms) { playback(PlaybackState.STATE_PAUSED, ms); }
        }, new Handler(Looper.getMainLooper()));
        track("Track A");
        player.setActive(true);
        find(By.text("Buka kartu musik")).click();
        find(By.text("Track A"));
        device.waitForIdle();
        find(By.desc("Jeda")).click();
        find(By.desc("Putar")).click();
        find(By.desc("Jeda"));
        device.waitForIdle();
        android.graphics.Rect slider = find(By.desc("Posisi lagu")).getVisibleBounds();
        assertTrue(device.swipe(slider.left + slider.width() / 5, slider.centerY(),
                slider.centerX(), slider.centerY(), 18));
        boolean paused = device.wait(Until.hasObject(By.desc("Putar")), 7000);
        long position = player.getController().getPlaybackState().getPosition();
        assertTrue("Seek failed, position " + position + ", bounds " + slider, position > 30000);
        assertEquals(PlaybackState.STATE_PAUSED, player.getController().getPlaybackState().getState());
        assertTrue("Player paused after seek but card did not update", paused);
        player.setMetadata(null);
        SystemClock.sleep(300);
        track("Track B");
        assertEquals("Track B", player.getController().getMetadata().getString(MediaMetadata.METADATA_KEY_TITLE));
        if (!device.wait(Until.hasObject(By.text("Track B")), 10000)) {
            fail("Replacement metadata missing. Previous title visible=" + device.hasObject(By.text("Track A"))
                    + ", artist visible=" + device.hasObject(By.text("Test Artist"))
                    + ", playing=" + device.hasObject(By.desc("Jeda")));
        }
        device.waitForIdle();
        UiObject2 pet = find(By.descStartsWith("Andi. Ketuk untuk menu cepat."));
        android.graphics.Point point = pet.getVisibleCenter();
        doubleTap(point);
        assertTrue("Double tap did not close card", device.wait(Until.gone(By.text("Track B")), 5000));
        device.waitForIdle();
        doubleTap(point);
        assertTrue("Double tap did not restore card", device.wait(Until.hasObject(By.text("Track B")), 10000));
    }

    private void doubleTap(android.graphics.Point point) {
        assertTrue(device.click(point.x, point.y));
        SystemClock.sleep(90);
        assertTrue(device.click(point.x, point.y));
    }
}
