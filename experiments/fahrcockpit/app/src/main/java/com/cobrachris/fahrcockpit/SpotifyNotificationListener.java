package com.cobrachris.fahrcockpit;

import android.service.notification.NotificationListenerService;
import android.service.notification.StatusBarNotification;

/**
 * Android notification-listener grant is used for Spotify MediaSession access.
 * In addition, with separate in-app consent, record only the TIME of a
 * notification from the exact Saphe Link package for diagnostic purposes.
 *
 * Saphe/Spotify callbacks never read, copy, log, or transmit message text.
 * Separate explicit radio-diagnosis button may query the finished Shell report action;
 * it does not inspect notification text or retain notification objects.
 * This is NOT a documented Saphe warning API and does not infer danger events.
 */
public final class SpotifyNotificationListener extends NotificationListenerService {
    private static volatile SpotifyNotificationListener connected;
    static SpotifyNotificationListener connectedInstance() { return connected; }
    @Override public void onListenerDisconnected() {
        if (connected == this) connected = null;
        super.onListenerDisconnected();
    }
    @Override public void onDestroy() {
        if (connected == this) connected = null;
        super.onDestroy();
    }
    @Override public void onListenerConnected() {
        super.onListenerConnected();
        connected = this;
        SapheDiagnosticSession.onListenerConnected(this, System.currentTimeMillis());
    }

    @Override public void onNotificationPosted(StatusBarNotification notification) {
        if (notification == null) return;
        SapheNotificationProbe.onNotificationPosted(this, notification.getPackageName());
        SapheDiagnosticSession.onNotification(this, notification.getPackageName(),
            System.currentTimeMillis());
    }
}
