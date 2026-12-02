package com.cobrachris.fahrcockpit;

/** Passive monotonic duration accounting. No timers, I/O, route requests or location. */
final class NavigationSoak {
    private long started = -1L;
    private long longest;
    synchronized void observe(boolean active, long now) {
        if (now < 0L) return;
        if (active) {
            if (started < 0L) started = now;
        } else if (started >= 0L) {
            longest = Math.max(longest, Math.max(0L, now - started));
            started = -1L;
        }
    }
    synchronized long current(long now) {
        return started < 0L ? 0L : Math.max(0L, now - started);
    }
    synchronized long longest(long now) {
        return Math.max(longest, current(now));
    }
}
