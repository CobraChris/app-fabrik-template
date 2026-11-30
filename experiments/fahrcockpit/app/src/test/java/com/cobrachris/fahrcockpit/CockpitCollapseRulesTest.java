package com.cobrachris.fahrcockpit;
import org.junit.Test;
import static org.junit.Assert.*;
public class CockpitCollapseRulesTest {
    @Test public void arrowMirrorsWithPanePositionAndMode() {
        assertEquals("‹", CockpitCollapseRules.arrow(true, false));
        assertEquals("›", CockpitCollapseRules.arrow(true, true));
        assertEquals("›", CockpitCollapseRules.arrow(false, false));
        assertEquals("‹", CockpitCollapseRules.arrow(false, true));
    }
    @Test public void railFits44DpTouchTargets() {
        assertTrue(CockpitCollapseRules.RAIL_DP >= 44);
        assertTrue(CockpitCollapseRules.RAIL_DP <= 64);
    }
}
