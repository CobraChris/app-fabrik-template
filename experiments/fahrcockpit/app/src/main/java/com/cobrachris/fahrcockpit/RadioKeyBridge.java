package com.cobrachris.fahrcockpit;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.Intent;
import android.media.session.MediaSession;
import android.media.session.PlaybackState;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;
import android.view.KeyEvent;
import android.widget.Toast;
import java.util.ArrayDeque;

/**
 * Experimental, opt-in forwarding of ONLY media events Android actually routes
 * to this visible Activity/session. No Bluetooth sniffing, audio focus,
 * audio playback, privileged permissions, background service or telemetry.
 */
final class RadioKeyBridge {
    private static final String PREFS = "fahrcockpit_radio_keys_v1";
    private static final int MAX_LOG = 64;
    private final Activity host;
    private final Handler handler = new Handler(Looper.getMainLooper());
    private final RadioKeyHold hold = new RadioKeyHold();
    private final ArrayDeque<String> log = new ArrayDeque<>();
    private final long created = SystemClock.uptimeMillis();
    private boolean visible;
    private MediaSession session;
    private long lastStateAt, lastActions = -1;
    private int lastPlayback = -1;
    private long eventTime = -1;
    private int eventKey = -1, eventAction = -1;
    private final Runnable tick = new Runnable() {
        @Override public void run() {
            if (!active()) { hold.cancel(); return; }
            execute(hold.tick(SystemClock.uptimeMillis()));
            if (hold.pending()) handler.postDelayed(this, 100L);
        }
    };

    RadioKeyBridge(Activity host) { this.host = host; }
    private boolean enabled() {
        return host.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .getBoolean("enabled", false);
    }
    private boolean active() { return visible && session != null && enabled(); }
    void resume() {
        visible = true;
        if (enabled()) sync(SpotifyMedia.read(host));
    }
    void pause() {
        visible = false;
        release();
    }
    private void note(String value) {
        if (log.size() >= MAX_LOG) log.removeFirst();
        log.addLast("+" + (SystemClock.uptimeMillis() - created) + " ms | " + value);
    }
    private void release() {
        handler.removeCallbacks(tick);
        hold.cancel();
        eventTime = -1;
        MediaSession old = session;
        session = null; // Reject late callbacks before releasing resources.
        lastActions = -1; lastPlayback = -1; lastStateAt = 0;
        if (old != null) {
            try { old.setActive(false); } catch (RuntimeException ignored) {}
            try { old.release(); } catch (RuntimeException ignored) {}
            note("Mediensitzung beendet");
        }
    }
    void sync(SpotifyMedia.State state) {
        if (!visible || !enabled() || !state.connected) { release(); return; }
        try {
            if (session == null) {
                final MediaSession current = new MediaSession(host, "FahrCockpit Radio Beta");
                session = current;
                current.setCallback(new MediaSession.Callback() {
                    private boolean valid() { return session == current && active(); }
                    @Override public boolean onMediaButtonEvent(Intent intent) {
                        if (!valid() || intent == null) return false;
                        try {
                            KeyEvent event = intent.getParcelableExtra(Intent.EXTRA_KEY_EVENT);
                            return handle(event, "Session") || super.onMediaButtonEvent(intent);
                        } catch (RuntimeException unavailable) {
                            note("Medienereignis nicht verfügbar");
                            hold.cancel(); handler.removeCallbacks(tick);
                            return false;
                        }
                    }
                    @Override public void onSkipToNext() { if (valid()) direct(RadioKeyHold.Command.NEXT); }
                    @Override public void onSkipToPrevious() { if (valid()) direct(RadioKeyHold.Command.PREVIOUS); }
                    @Override public void onFastForward() { if (valid()) direct(RadioKeyHold.Command.SEEK_FORWARD); }
                    @Override public void onRewind() { if (valid()) direct(RadioKeyHold.Command.SEEK_BACK); }
                    @Override public void onPlay() { if (valid()) transport(PlaybackState.ACTION_PLAY, "PLAY"); }
                    @Override public void onPause() { if (valid()) transport(PlaybackState.ACTION_PAUSE, "PAUSE"); }
                    @Override public void onStop() { if (valid()) transport(PlaybackState.ACTION_STOP, "STOP"); }
                    @Override public void onSeekTo(long pos) {
                        if (valid()) safeSend(() -> SpotifyMedia.seekAbsolute(host, pos), "SEEK_TO");
                    }
                }, handler);
                publish(state);
                current.setActive(true);
                note("Mediensitzung aktiv; Empfang nicht garantiert");
            } else publish(state);
        } catch (RuntimeException failed) {
            note("Mediensitzung nicht verfügbar");
            release();
            // Avoid retrying every 1.8 seconds if the OS rejects the session.
            host.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
                .putBoolean("enabled", false).apply();
        }
    }
    private void publish(SpotifyMedia.State state) {
        long actions = PlaybackState.ACTION_PLAY | PlaybackState.ACTION_PAUSE
            | PlaybackState.ACTION_PLAY_PAUSE | PlaybackState.ACTION_STOP;
        if (state.canNext) actions |= PlaybackState.ACTION_SKIP_TO_NEXT;
        if (state.canPrevious) actions |= PlaybackState.ACTION_SKIP_TO_PREVIOUS;
        if (state.canSeek) actions |= PlaybackState.ACTION_SEEK_TO
            | PlaybackState.ACTION_FAST_FORWARD | PlaybackState.ACTION_REWIND;
        int playback = state.playing ? PlaybackState.STATE_PLAYING : PlaybackState.STATE_PAUSED;
        long now = SystemClock.uptimeMillis();
        if (actions == lastActions && playback == lastPlayback && now - lastStateAt < 10000L)
            return;
        session.setPlaybackState(new PlaybackState.Builder().setActions(actions)
            .setState(playback, state.positionMs, state.playing ? 1f : 0f).build());
        lastActions = actions; lastPlayback = playback; lastStateAt = now;
    }
    boolean activityKey(KeyEvent event) { return handle(event, "Activity"); }
    private static RadioKeyHold.Key key(int code) {
        switch (code) {
            case KeyEvent.KEYCODE_MEDIA_NEXT: return RadioKeyHold.Key.NEXT;
            case KeyEvent.KEYCODE_MEDIA_PREVIOUS: return RadioKeyHold.Key.PREVIOUS;
            case KeyEvent.KEYCODE_MEDIA_FAST_FORWARD: return RadioKeyHold.Key.FAST_FORWARD;
            case KeyEvent.KEYCODE_MEDIA_REWIND: return RadioKeyHold.Key.REWIND;
            default: return null;
        }
    }
    private boolean handle(KeyEvent event, String origin) {
        if (!active() || event == null) return false;
        int code = event.getKeyCode(), action = event.getAction();
        RadioKeyHold.Key k = key(code);
        boolean transportKey = code == KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE
            || code == KeyEvent.KEYCODE_MEDIA_PLAY
            || code == KeyEvent.KEYCODE_MEDIA_PAUSE || code == KeyEvent.KEYCODE_MEDIA_STOP;
        if (k == null && !transportKey) return false;
        if (action != KeyEvent.ACTION_DOWN && action != KeyEvent.ACTION_UP) return false;
        if (eventTime == event.getEventTime() && eventKey == code && eventAction == action)
            return true;
        eventTime = event.getEventTime(); eventKey = code; eventAction = action;
        long duration = Math.max(0L, event.getEventTime() - event.getDownTime());
        note(origin + " " + KeyEvent.keyCodeToString(code)
            + (action == KeyEvent.ACTION_DOWN ? " DOWN" : " UP")
            + " repeat=" + event.getRepeatCount() + " Dauer=" + duration + " ms");
        if (k != null) {
            long now = SystemClock.uptimeMillis();
            if (action == KeyEvent.ACTION_DOWN) {
                if (event.getRepeatCount() == 0) {
                    hold.down(k, false, now);
                    handler.removeCallbacks(tick);
                    handler.postDelayed(tick, RadioKeyHold.LONG_MS);
                }
            } else {
                execute(hold.up(k, event.isCanceled(), now));
                if (!hold.pending()) handler.removeCallbacks(tick);
            }
            return true;
        }
        if (action == KeyEvent.ACTION_DOWN && event.getRepeatCount() == 0) {
            hold.cancel(); handler.removeCallbacks(tick);
            if (code == KeyEvent.KEYCODE_MEDIA_PLAY)
                transport(PlaybackState.ACTION_PLAY, "PLAY");
            else if (code == KeyEvent.KEYCODE_MEDIA_PAUSE)
                transport(PlaybackState.ACTION_PAUSE, "PAUSE");
            else if (code == KeyEvent.KEYCODE_MEDIA_STOP)
                transport(PlaybackState.ACTION_STOP, "STOP");
            else safeSend(() -> SpotifyMedia.send(host, SpotifyMedia.Action.TOGGLE), "TOGGLE");
        }
        return true;
    }
    private void transport(long action, String label) {
        if (active()) note(label + (SpotifyMedia.radioTransport(host, action)
            ? " angefordert" : " nicht unterstützt"));
    }
    private void direct(RadioKeyHold.Command command) {
        hold.cancel(); handler.removeCallbacks(tick);
        note("Transport-Callback " + command + " (keine Druckdauer)");
        execute(command);
    }
    private void execute(RadioKeyHold.Command command) {
        if (!active() || command == RadioKeyHold.Command.NONE) return;
        SpotifyMedia.Action action;
        switch (command) {
            case NEXT: action = SpotifyMedia.Action.NEXT; break;
            case PREVIOUS: action = SpotifyMedia.Action.PREVIOUS; break;
            case SEEK_FORWARD: action = SpotifyMedia.Action.SEEK_FORWARD; break;
            case SEEK_BACK: action = SpotifyMedia.Action.SEEK_BACK; break;
            default: return;
        }
        safeSend(() -> SpotifyMedia.send(host, action), command.name());
    }
    private void safeSend(java.util.function.Supplier<String> send, String label) {
        if (!active()) return;
        try {
            String result = send.get();
            note(label + ": " + result); // Existing fixed messages only, no track or device data.
            if (!result.endsWith("angefordert")) {
                hold.cancel(); handler.removeCallbacks(tick);
            }
        } catch (RuntimeException unavailable) {
            note(label + ": Spotify nicht verfügbar");
            hold.cancel(); handler.removeCallbacks(tick);
        }
    }
    private String report() {
        StringBuilder text = new StringBuilder("FahrCockpit Radiotastensteuerung (Beta)\n");
        text.append("Opt-in: ").append(enabled() ? "AN" : "AUS")
            .append(" | Sitzung: ").append(session != null ? "aktiv" : "inaktiv")
            .append("\nNur empfangene Medienereignisse, kein Bluetooth-Mitschnitt.\n");
        if (log.isEmpty()) text.append("Noch keine Ereignisse.\n");
        for (String line : log) text.append(line).append('\n');
        return text.toString();
    }
    void show() {
        boolean on = enabled();
        String snapshot = report();
        new AlertDialog.Builder(host).setTitle("Radiotastensteuerung (Beta)")
            .setMessage("Im Stand testen: Spotify starten, Vor/Zurück kurz drücken und jeweils 5 Sekunden halten. Danach hier erneut öffnen. "
                + "Android entscheidet, ob FahrCockpit die Medientasten empfängt; auch andere Medienfernbedienungen können betroffen sein. "
                + "Nur bei sichtbarem FahrCockpit aktiv, nach 8 s endet ein nicht losgelassener Spulvorgang.\n\n" + snapshot)
            .setPositiveButton(on ? "Deaktivieren" : "Aktivieren", (d, which) -> {
                host.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
                    .putBoolean("enabled", !on).apply();
                if (on) release(); else sync(SpotifyMedia.read(host));
                Toast.makeText(host, on ? "Radiotasten-Beta aus" : "Radiotasten-Beta aktiviert",
                    Toast.LENGTH_SHORT).show();
            })
            .setNeutralButton("Diagnose kopieren", (d, which) -> {
                ClipboardManager cm = (ClipboardManager) host.getSystemService(Context.CLIPBOARD_SERVICE);
                if (cm != null) cm.setPrimaryClip(ClipData.newPlainText("Radiotasten", report()));
            })
            .setNegativeButton("Schließen", null).show();
    }
}
