package com.cobrachris.fahrcockpit;

import org.junit.Test;
import static org.junit.Assert.*;

public final class StabilityRecoveryTest {
    @Test public void acceptsOnlyMatchingFreshFatalExit(){
        assertTrue(RouteRecoveryRules.eligible(21,22,21,1000,2000,3000,true));
        assertFalse(RouteRecoveryRules.eligible(21,22,21,1000,2000,3000,false));
        assertFalse(RouteRecoveryRules.eligible(21,21,21,1000,2000,3000,true));
        assertFalse(RouteRecoveryRules.eligible(21,22,23,1000,2000,3000,true));
        assertFalse(RouteRecoveryRules.eligible(21,22,21,2000,1000,3000,true));
        assertFalse(RouteRecoveryRules.eligible(21,22,21,1000,2000,1500,true));
        assertFalse(RouteRecoveryRules.eligible(21,22,21,1000,2000,1001+RouteRecoveryRules.MAX_AGE_MS,true));
        assertFalse(RouteRecoveryRules.eligible(0,22,0,1000,2000,3000,true));
    }
    @Test public void traceIsBoundedAndUsesOnlyFixedEvents(){
        SdkEventTrace t=new SdkEventTrace();
        t.mark(SdkEventTrace.Event.SDK_READY,1);
        for(int i=0;i<100;i++)t.mark(SdkEventTrace.Event.PROGRESS,100+i);
        t.mark(SdkEventTrace.Event.STOP_GUIDANCE,999);
        String s=t.report();
        assertFalse(s.contains("SDK_READY"));
        assertTrue(s.contains("999 ms | STOP_GUIDANCE"));
        assertEquals(SdkEventTrace.CAPACITY,s.split("\n").length-1);
        assertTrue(s.length()<2048);
    }
}
