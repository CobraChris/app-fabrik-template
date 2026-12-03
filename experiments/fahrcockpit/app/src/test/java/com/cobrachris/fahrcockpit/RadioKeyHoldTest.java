package com.cobrachris.fahrcockpit;
import org.junit.Test;
import static org.junit.Assert.*;
import static com.cobrachris.fahrcockpit.RadioKeyHold.Key.*;
import static com.cobrachris.fahrcockpit.RadioKeyHold.Command.*;
public class RadioKeyHoldTest {
    @Test public void shortNextAndPrevious() {
        RadioKeyHold h = new RadioKeyHold();
        h.down(RadioKeyHold.Key.NEXT,false,100);
        assertEquals(RadioKeyHold.Command.NEXT,h.up(RadioKeyHold.Key.NEXT,false,699));
        h.down(RadioKeyHold.Key.PREVIOUS,false,1000);
        assertEquals(RadioKeyHold.Command.PREVIOUS,h.up(RadioKeyHold.Key.PREVIOUS,false,1100));
    }
    @Test public void longHoldSeeksNeverSkipsAndReleaseStops() {
        RadioKeyHold h = new RadioKeyHold();
        h.down(RadioKeyHold.Key.NEXT,false,0);
        assertEquals(NONE,h.tick(599));
        assertEquals(SEEK_FORWARD,h.tick(600));
        h.down(RadioKeyHold.Key.NEXT,true,700);
        assertEquals(NONE,h.tick(1599));
        assertEquals(SEEK_FORWARD,h.tick(1600));
        assertEquals(NONE,h.up(RadioKeyHold.Key.NEXT,false,1700));
        assertEquals(NONE,h.tick(2600));
    }
    @Test public void directSeekAndLongReleaseWithoutTimer() {
        RadioKeyHold h = new RadioKeyHold();
        h.down(REWIND,false,0);
        assertEquals(SEEK_BACK,h.up(REWIND,false,100));
        h.down(RadioKeyHold.Key.PREVIOUS,false,200);
        assertEquals(SEEK_BACK,h.up(RadioKeyHold.Key.PREVIOUS,false,900));
    }
    @Test public void watchdogAndOrphanEventsFailClosed() {
        RadioKeyHold h = new RadioKeyHold();
        h.down(RadioKeyHold.Key.NEXT,true,0);
        assertEquals(NONE,h.tick(1000));
        h.down(RadioKeyHold.Key.NEXT,false,0);
        assertEquals(SEEK_FORWARD,h.tick(600));
        assertEquals(NONE,h.tick(8000));
        assertFalse(h.pending());
        assertEquals(NONE,h.up(RadioKeyHold.Key.NEXT,false,9000));
    }
    @Test public void cancelAndOppositeKey() {
        RadioKeyHold h = new RadioKeyHold();
        h.down(RadioKeyHold.Key.NEXT,false,0);
        h.down(RadioKeyHold.Key.PREVIOUS,false,50);
        assertEquals(NONE,h.up(RadioKeyHold.Key.NEXT,false,100));
        assertEquals(NONE,h.up(RadioKeyHold.Key.PREVIOUS,true,200));
        h.down(REWIND,false,500);
        h.cancel();
        assertEquals(NONE,h.tick(2000));
    }
}
