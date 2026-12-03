package com.cobrachris.fahrcockpit;

import android.app.Activity;
import android.app.ActivityManager;
import android.app.AlertDialog;
import android.app.ApplicationExitInfo;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.util.AtomicFile;
import android.widget.Toast;
import java.io.File;
import java.io.FileOutputStream;
import java.nio.charset.StandardCharsets;
import java.util.Date;
import java.util.List;
import java.util.concurrent.atomic.AtomicBoolean;

/** Private, bounded diagnostics. No network, location, API keys, or raw OS traces. */
final class CrashDiagnostics {
    private static final String FILE = "last-java-crash.txt";
    private static final AtomicBoolean recording = new AtomicBoolean();
    private static final NavigationSoak SOAK = new NavigationSoak();
    private static final SdkEventTrace TRACE = new SdkEventTrace();
    private static final long PROCESS_START = android.os.SystemClock.elapsedRealtime();
    private CrashDiagnostics() {}

    static void observeNavigation(boolean foregroundGuidance) {
        SOAK.observe(foregroundGuidance, android.os.SystemClock.elapsedRealtime());
    }

    static void mark(SdkEventTrace.Event event) {
        TRACE.mark(event, Math.max(0L, android.os.SystemClock.elapsedRealtime()-PROCESS_START));
    }

    private static String timing() {
        long now = android.os.SystemClock.elapsedRealtime();
        return "Prozesslaufzeit: " + Math.max(0L, now - PROCESS_START) / 1000L
            + " s | längste sichtbare aktive Führung (Status): "
            + SOAK.longest(now) / 1000L + " s"
            + " | aktuelle Phase: " + SOAK.current(now) / 1000L + " s\n";
    }

    static void install(Context context) {
        final Context app = context.getApplicationContext();
        final Thread.UncaughtExceptionHandler previous =
            Thread.getDefaultUncaughtExceptionHandler();
        if (previous == null) return;
        Thread.setDefaultUncaughtExceptionHandler((thread, failure) -> {
            try {
                if (recording.compareAndSet(false, true)
                        && !(failure instanceof OutOfMemoryError)) {
                    AtomicFile file = new AtomicFile(new File(app.getFilesDir(), FILE));
                    FileOutputStream out = null;
                    try {
                        out = file.startWrite();
                        String record = "Version " + BuildConfig.VERSION_CODE + "\n"
                            + new Date() + "\n" + timing() + TRACE.report() + CrashSummary.format(failure);
                        out.write(record.getBytes(StandardCharsets.UTF_8));
                        file.finishWrite(out);
                    } catch (Exception unavailable) {
                        if (out != null) file.failWrite(out);
                    }
                }
            } catch (Throwable ignored) {
                // Best effort only; never prevent Android's normal crash handling.
            } finally {
                previous.uncaughtException(thread, failure);
            }
        });
    }

    static String reason(int reason) {
        switch (reason) {
            case ApplicationExitInfo.REASON_CRASH: return "Java-Absturz";
            case ApplicationExitInfo.REASON_CRASH_NATIVE: return "Nativer Absturz";
            case ApplicationExitInfo.REASON_ANR: return "ANR / App reagiert nicht";
            case ApplicationExitInfo.REASON_LOW_MEMORY: return "Speichermangel";
            case ApplicationExitInfo.REASON_SIGNALED: return "Prozesssignal";
            case ApplicationExitInfo.REASON_USER_REQUESTED: return "Benutzer/Systemanforderung";
            case ApplicationExitInfo.REASON_USER_STOPPED: return "Benutzer gestoppt";
            case ApplicationExitInfo.REASON_EXIT_SELF: return "Prozess selbst beendet";
            default: return "Sonstiger Grund (" + reason + ")";
        }
    }

    private static String report(Context app) {
        StringBuilder out = new StringBuilder("FahrCockpit v")
            .append(BuildConfig.VERSION_CODE).append("\nAndroid API ")
            .append(android.os.Build.VERSION.SDK_INT).append("\n\n");
        try {
            ActivityManager manager = app.getSystemService(ActivityManager.class);
            List<ApplicationExitInfo> exits = manager == null ? null :
                manager.getHistoricalProcessExitReasons(app.getPackageName(), 0, 12);
            out.append("Letzte Android-Prozessbeendigungen (auch normale):\n");
            if (exits == null || exits.isEmpty()) out.append("Keine Einträge verfügbar.\n");
            else for (ApplicationExitInfo exit : exits) {
                out.append(new Date(exit.getTimestamp())).append(" | ")
                    .append(reason(exit.getReason())).append(" | Status ")
                    .append(exit.getStatus()).append(" | PSS ")
                    .append(exit.getPss()).append(" KiB | RSS ")
                    .append(exit.getRss()).append(" KiB\n");
            }
        } catch (RuntimeException unavailable) {
            out.append("Android-Beendigungsdaten nicht verfügbar.\n");
        }
        out.append("\nLaufzeitindikator (aktueller Prozess; kein ANR-Nachweis):\n")
            .append(timing()).append(TRACE.report());
        out.append("\nLetzter lokaler Java-Absturz (ab v42):\n");
        try {
            AtomicFile file = new AtomicFile(new File(app.getFilesDir(), FILE));
            if (file.getBaseFile().length() > 16384) {
                out.append("Datei zu groß; nicht gelesen.");
            } else {
                out.append(new String(file.readFully(), StandardCharsets.UTF_8));
            }
        } catch (Exception unavailable) {
            out.append("Kein lokaler Eintrag verfügbar.");
        }
        return out.toString();
    }

    static void show(Activity host) {
        Context app = host.getApplicationContext();
        // User-triggered only. No recurring background work.
        new Thread(() -> {
            String result = report(app);
            host.runOnUiThread(() -> {
                if (host.isFinishing() || host.isDestroyed()) return;
                new AlertDialog.Builder(host)
                    .setTitle("Absturzdiagnose – lokal")
                    .setMessage(result + "\n\nNur bei Bedarf im Stand kopieren. "
                        + "Keine Ziele, GPS-Daten, Schlüssel oder automatische Übertragung.")
                    .setPositiveButton("Kopieren", (dialog, which) -> {
                        ClipboardManager clipboard = host.getSystemService(ClipboardManager.class);
                        if (clipboard != null) {
                            clipboard.setPrimaryClip(ClipData.newPlainText("FahrCockpit Diagnose", result));
                            Toast.makeText(host, "Diagnose kopiert", Toast.LENGTH_SHORT).show();
                        }
                    })
                    .setNegativeButton("Schließen", null)
                    .show();
            });
        }, "fahrcockpit-diagnostics").start();
    }
}
