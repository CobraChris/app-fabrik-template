package com.cobrachris.fahrcockpit;

import org.junit.Test;
import static org.junit.Assert.*;

/**
 * Accelerated two-hour replay of actual app rule classes with a synthetic
 * monotonic clock. No Android device, SDK guidance, cloud, or third-party apps.
 * This is a rule regression, NOT a Google Navigation SDK runtime soak test.
 */
public final class DrivingReplayTest {
    private static final long START = 1000L;
    private static final long TWO_HOURS = 7_200_000L;

    @Test public void twoHourRuleReplayWithConcurrentDrivingInputs() {
        NavigationSoak soak = new NavigationSoak();
        ParkingTripTracker parking = new ParkingTripTracker();
        SapheBluetoothEvidenceGate saphe = new SapheBluetoothEvidenceGate();
        RadioKeyHold radio = new RadioKeyHold();
        soak.observe(true, START);
        parking.start(START);
        int gpsSamples=0, sapheSamples=0, mediaSamples=0, radioCycles=0;
        for (int second=0; second<7200; second++) {
            long now=START + second*1000L;
            // Synthetic motion; no actual destinations or geocoding.
            if (second%10==0) {
                parking.observe(now, 0d, 0.0007d*(second/10), 8f, 8f);
                gpsSamples++;
                assertNull("must not save parking while moving",parking.takeArrivedParking(now));
            }
            if (second%5==0) {
                int phase=(second/5)%6;
                SapheBluetoothStatus.Link link=phase==1||phase==2
                    ? SapheBluetoothStatus.Link.NOT_OBSERVED
                    : phase==3 ? SapheBluetoothStatus.Link.UNKNOWN
                    : SapheBluetoothStatus.Link.OBSERVED_CONNECTED;
                SapheIndicatorRules.Evidence e=saphe.sample(link);
                SapheIndicatorRules.State state=SapheIndicatorRules.state(true,true,true,e);
                assertEquals(phase==2 ? SapheIndicatorRules.State.DEVICE_NOT_OBSERVED
                    : phase==1||phase==3 ? SapheIndicatorRules.State.DETECTION_READY_UNKNOWN
                    : SapheIndicatorRules.State.DEVICE_OBSERVED_CONNECTED,state);
                sapheSamples++;
            }
            long duration=180_000L, reported=(second%180)*1000L;
            boolean playing=second%13!=0;
            long target=SpotifySeekRules.seekTarget(reported,playing,1f,now,now+250L,duration,15000);
            assertEquals(Math.min(duration, reported+15000L+(playing?250L:0L)),target);
            int progress=TrackProgressRules.sliderPosition(target,duration);
            assertTrue(progress>=0&&progress<=TrackProgressRules.MAX);
            assertTrue(Math.abs(TrackProgressRules.targetPosition(progress,duration)-target)<=90L);
            mediaSamples++;
            if(second%60==0) {
                radio.down(RadioKeyHold.Key.NEXT,false,now);
                assertEquals(RadioKeyHold.Command.NEXT,radio.up(RadioKeyHold.Key.NEXT,false,now+150L));
                radio.down(RadioKeyHold.Key.PREVIOUS,false,now+200L);
                assertEquals(RadioKeyHold.Command.SEEK_BACK,radio.tick(now+800L));
                assertEquals(RadioKeyHold.Command.NONE,radio.up(RadioKeyHold.Key.PREVIOUS,false,now+900L));
                assertFalse(radio.pending());
                radioCycles++;
            }
            assertFalse("automatic fuel API remains unapproved",FuelAutoRefreshPolicy.PROVIDER_APPROVED);
            assertEquals(second*1000L,soak.current(now));
        }
        long end=START+TWO_HOURS;
        assertEquals(720,gpsSamples);
        assertEquals(1440,sapheSamples);
        assertEquals(7200,mediaSamples);
        assertEquals(120,radioCycles);
        assertEquals(TWO_HOURS,soak.longest(end));
        parking.onFinalArrival(end);
        assertNull(parking.takeArrivedParking(end));
        parking.observe(end+1000L,0d,0.0007d*720,8f,0f);
        assertNotNull(parking.takeArrivedParking(end+1000L));
        assertNull(parking.takeArrivedParking(end+2000L));
        soak.observe(false,end);
        assertEquals(0L,soak.current(end+1000L));
        assertEquals(TWO_HOURS,soak.longest(end+1000L));
    }

    @Test public void repeatedPauseResumeAndLostRadioReleaseDoNotCarryOldState() {
        NavigationSoak soak=new NavigationSoak();
        RadioKeyHold radio=new RadioKeyHold();
        SapheBluetoothEvidenceGate gate=new SapheBluetoothEvidenceGate();
        for(int i=0;i<120;i++) {
            long now=START+i*60_000L;
            soak.observe(true,now);
            radio.down(RadioKeyHold.Key.NEXT,false,now);
            assertEquals(RadioKeyHold.Command.SEEK_FORWARD,radio.tick(now+600L));
            assertEquals(RadioKeyHold.Command.NONE,radio.tick(now+8000L));
            assertFalse(radio.pending());
            assertEquals(RadioKeyHold.Command.NONE,radio.up(RadioKeyHold.Key.NEXT,false,now+9000L));
            gate.sample(SapheBluetoothStatus.Link.NOT_OBSERVED);
            gate.reset();
            assertEquals(SapheIndicatorRules.Evidence.UNKNOWN,gate.sample(SapheBluetoothStatus.Link.NOT_OBSERVED));
            gate.reset();
            soak.observe(false,now+50_000L);
            assertEquals(0L,soak.current(now+59_999L));
            assertEquals(50_000L,soak.longest(now+59_999L));
        }
    }

    @Test public void sdkFailureEvidenceIsBoundedAndProviderFallbackStillRequiresPolicy() {
        UnsupportedOperationException failure=new UnsupportedOperationException("PRIVATE_TEST_DATA");
        failure.setStackTrace(new StackTraceElement[]{
            new StackTraceElement("com.google.android.libraries.navigation.internal.TestFrame","a","Unknown",1)
        });
        String diagnostic=CrashSummary.format(failure);
        assertTrue(diagnostic.contains("java.lang.UnsupportedOperationException"));
        assertTrue(diagnostic.contains("com.google.android.libraries.navigation.internal.TestFrame"));
        assertFalse(diagnostic.contains("PRIVATE_TEST_DATA"));
        assertTrue(diagnostic.length()<=8192);
        // No real process death is injected; these are pure policy checks only.
        assertEquals(NavigationProviderPolicy.Provider.GOOGLE_MAPS_EXTERNAL,
            NavigationProviderPolicy.fallback(NavigationProviderPolicy.Failure.GOOGLE_SERVICE_UNAVAILABLE,false));
        assertTrue(NavigationProviderPolicy.routeRequiresExplicitApproval(
            NavigationProviderPolicy.Provider.GOOGLE_NAVIGATION_SDK));
        assertFalse(NavigationRequestBudget.mayReserve(42L,NavigationRequestBudget.MAX_DAILY_REQUESTS,42L));
        assertFalse(NavigationRequestBudget.mayReserve(42L,0,41L));
        assertFalse(FuelAutoRefreshPolicy.PROVIDER_APPROVED);
    }
}
