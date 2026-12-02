package com.cobrachris.fahrcockpit;
import org.junit.Test;
import static org.junit.Assert.*;
public class NavigationSoakTest {
    @Test public void recordsTwoHoursWithoutPolling() {
        NavigationSoak s = new NavigationSoak();
        s.observe(true, 100L);
        s.observe(true, 1000L);
        assertEquals(7200000L, s.current(7200100L));
        assertEquals(7200000L, s.longest(7200100L));
    }
    @Test public void interruptionsDoNotCountAsContinuous() {
        NavigationSoak s = new NavigationSoak();
        s.observe(true, 10L);
        s.observe(false, 600010L);
        s.observe(false, 700000L);
        s.observe(true, 900000L);
        assertEquals(0L, s.current(900000L));
        assertEquals(600000L, s.longest(1000000L));
        s.observe(false, 1000000L);
        assertEquals(0L, s.current(1100000L));
        assertEquals(600000L, s.longest(1100000L));
    }
    @Test public void clampsInvalidClockAndInitialState() {
        NavigationSoak s = new NavigationSoak();
        s.observe(true, -1L);
        assertEquals(0L, s.current(100L));
        s.observe(true, 100L);
        assertEquals(0L, s.current(99L));
    }
}
