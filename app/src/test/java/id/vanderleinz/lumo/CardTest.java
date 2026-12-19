package id.vanderleinz.lumo;

import org.junit.Test;

import static org.junit.Assert.*;

public class CardTest {
    private final NotificationDeduplicator alerts = new NotificationDeduplicator();

    @Test public void ignoresRepostedNotificationUntilRemoved() {
        assertTrue(alerts.shouldShow("chat", null, false, "A", "Halo", 0, 0));
        assertFalse(alerts.shouldShow("chat", null, false, "A", "Halo", 0, 1));
        alerts.remove("chat");
        assertTrue(alerts.shouldShow("chat", null, false, "A", "Halo", 0, 2));
    }

    @Test public void allowsRepeatedWordsWithNewMessageTime() {
        assertTrue(alerts.shouldShow("a", "chat", false, "A", "Ya", 10, 0));
        assertFalse(alerts.shouldShow("group", "chat", true, "", "A: Ya", 0, 10));
        assertTrue(alerts.shouldShow("a", "chat", false, "A", "Ya", 20, 11));
    }

    @Test public void differentSenderAndDifferentGroupAreIndependent() {
        assertTrue(alerts.shouldShow("a", "one", false, "A", "Halo", 10, 0));
        assertTrue(alerts.shouldShow("b", "one", false, "B", "Halo", 10, 1));
        assertTrue(alerts.shouldShow("group", "two", true, "", "A: Halo", 0, 2));
    }

    @Test public void elapsedTimeFollowsPlaybackSpeed() {
        assertEquals(5500, TrackTime.position(1000, 2000, 5000, 1.5f, 10000));
        assertEquals(1000, TrackTime.position(1000, 2000, 5000, 0, 10000));
        assertEquals(1000, TrackTime.position(1000, 0, 5000, 1, 10000));
    }

    @Test public void clampsInvalidAndOutOfRangeTimes() {
        assertEquals(0, TrackTime.position(-1, 1000, 3000, 1, 2000));
        assertEquals(0, TrackTime.position(100, 1000, 3000, -1, 2000));
        assertEquals(2000, TrackTime.position(100, 1000, 3000, 1, 2000));
        assertEquals(0, TrackTime.position(100, 1000, 3000, 1, -1));
    }

    @Test public void longTracksKeepAllMinutes() {
        assertEquals("0:00", TrackTime.format(-1));
        assertEquals("3:09", TrackTime.format(189999));
        assertEquals("125:03", TrackTime.format(7503000));
    }
}
