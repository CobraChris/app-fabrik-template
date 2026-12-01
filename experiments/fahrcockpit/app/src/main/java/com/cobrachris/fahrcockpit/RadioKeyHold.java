package com.cobrachris.fahrcockpit;

/** Pure, monotonic-time state machine; no media or Android dependency. */
final class RadioKeyHold {
    static final long LONG_MS = 600L, STEP_MS = 1000L, MAX_MS = 8000L;
    enum Key { NEXT, PREVIOUS, FAST_FORWARD, REWIND }
    enum Command { NONE, NEXT, PREVIOUS, SEEK_FORWARD, SEEK_BACK }
    private Key key;
    private long started, lastStep;
    private boolean stepped;
    boolean pending() { return key != null; }
    void cancel() { key = null; stepped = false; }
    void down(Key next, boolean repeat, long now) {
        if (repeat) return; // Orphan repeat cannot start a hold.
        key = next; started = now; lastStep = now; stepped = false;
    }
    Command tick(long now) {
        if (key == null) return Command.NONE;
        long age = now - started;
        if (age < 0 || age >= MAX_MS) { cancel(); return Command.NONE; }
        if (age < LONG_MS || (stepped && now - lastStep < STEP_MS))
            return Command.NONE;
        stepped = true; lastStep = now;
        return seek(key);
    }
    Command up(Key released, boolean canceled, long now) {
        if (key == null || key != released) return Command.NONE;
        long age = now - started;
        Command result = Command.NONE;
        if (!canceled && age >= 0 && age < MAX_MS && !stepped) {
            if (age >= LONG_MS || key == Key.FAST_FORWARD || key == Key.REWIND)
                result = seek(key);
            else result = key == Key.NEXT ? Command.NEXT : Command.PREVIOUS;
        }
        cancel();
        return result;
    }
    private static Command seek(Key k) {
        return k == Key.NEXT || k == Key.FAST_FORWARD
            ? Command.SEEK_FORWARD : Command.SEEK_BACK;
    }
}
