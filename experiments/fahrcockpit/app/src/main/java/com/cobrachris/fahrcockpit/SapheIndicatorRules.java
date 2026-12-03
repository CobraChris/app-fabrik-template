package com.cobrachris.fahrcockpit;

/**
 * Device connection and FahrCockpit's optional notification detection are
 * independent. RED only for Saphe app missing or selected device not observed,
 * AMBER for unknown status; GREEN for GATT connection or recent genuine
 * package notification. Neither proves continuous warning readiness.
 */
final class SapheIndicatorRules {
    enum State {
        ACTION_REQUIRED,          // Red: official Saphe Link app missing.
        DETECTION_READY_UNKNOWN,  // Amber: BT identity/observation unknown.
        DEVICE_NOT_OBSERVED,      // Red: selected device absent from GATT.
        DEVICE_OBSERVED_CONNECTED, // Green: explicitly chosen device in GATT.
        RECENT_NOTIFICATION       // Green: recent genuine Saphe package event.
    }

    enum Evidence { UNKNOWN, OBSERVED_CONNECTED, NOT_OBSERVED }

    static final long NOTIFICATION_GREEN_MS = 15L * 60_000L;

    private SapheIndicatorRules() {}

    static boolean recentNotification(boolean access, long observedAt, long now) {
        return access && observedAt > 0 && now >= observedAt
            && now - observedAt < NOTIFICATION_GREEN_MS;
    }

    static State state(boolean appInstalled, boolean notificationAccess,
                       boolean optedIntoProbe) {
        return state(appInstalled, notificationAccess, optedIntoProbe,
            Evidence.UNKNOWN);
    }

    static State state(boolean appInstalled, boolean notificationAccess,
                       boolean optedIntoProbe, Evidence evidence) {
        return state(appInstalled, notificationAccess, optedIntoProbe, evidence, 0, 0);
    }

    static State state(boolean appInstalled, boolean notificationAccess,
                       boolean optedIntoProbe, Evidence evidence, long observedAt, long now) {
        // Do not mistake missing FahrCockpit notification access for a BLE
        // disconnect: Saphe may still be connected and work independently.
        if (!appInstalled) return State.ACTION_REQUIRED;
        if (evidence == Evidence.OBSERVED_CONNECTED)
            return State.DEVICE_OBSERVED_CONNECTED;
        if (recentNotification(notificationAccess, observedAt, now))
            return State.RECENT_NOTIFICATION;
        if (evidence == Evidence.NOT_OBSERVED)
            return State.DEVICE_NOT_OBSERVED;
        return State.DETECTION_READY_UNKNOWN;
    }

    static String description(boolean appInstalled, boolean notificationAccess,
                              boolean optedIntoProbe) {
        return description(appInstalled, notificationAccess, optedIntoProbe,
            Evidence.UNKNOWN);
    }

    static String description(boolean appInstalled, boolean notificationAccess,
                              boolean optedIntoProbe, Evidence evidence) {
        return description(appInstalled, notificationAccess, optedIntoProbe, evidence, 0, 0);
    }

    static String description(boolean appInstalled, boolean notificationAccess,
                              boolean optedIntoProbe, Evidence evidence, long observedAt, long now) {
        if (!appInstalled) return "Saphe-App nicht installiert; Verbindung unbekannt";
        String detector = !notificationAccess
            ? " FahrCockpit-Benachrichtigungszugriff fehlt."
            : !optedIntoProbe
                ? " FahrCockpit-Saphe-Warnanzeige ausgeschaltet."
                : "";
        if (evidence == Evidence.OBSERVED_CONNECTED)
            return "Gewähltes Saphe-Bluetooth-Gerät laut Android verbunden. "
                + "Saphe-Warnbereitschaft nicht überprüft." + detector;
        if (recentNotification(notificationAccess, observedAt, now)) {
            long minutes = (now - observedAt) / 60_000L;
            return "Saphe-Mitteilung vor " + minutes + " Min. empfangen. "
                + (evidence == Evidence.NOT_OBSERVED
                    ? "Gewähltes Bluetooth-Gerät nicht in Androids GATT-Liste. "
                    : "Bluetooth-Verbindung nicht bestätigt. ")
                + "Keine Bestätigung dauerhafter Warnbereitschaft.";
        }
        if (evidence == Evidence.NOT_OBSERVED)
            return "Gewähltes Saphe-Bluetooth-Gerät derzeit nicht in Androids "
                + "GATT-Verbindungsliste; keine sichere Aussage über Saphe Link."
                + detector;
        return "Bluetooth-Geräteverbindung nicht bestätigt." + detector;
    }
}
