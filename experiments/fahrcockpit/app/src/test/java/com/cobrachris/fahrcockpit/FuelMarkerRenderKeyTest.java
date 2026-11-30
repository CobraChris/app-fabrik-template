package com.cobrachris.fahrcockpit;

import org.junit.Test;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import static org.junit.Assert.*;

public class FuelMarkerRenderKeyTest {
    private List<Object> key(double price, long time, boolean stale, int color) {
        return FuelMarkerRenderKey.of("id", "Station", "Street", 53.0, 10.0,
            price, true, "diesel", time, stale, color);
    }

    @Test public void stableMarkerReusedDuringRepeatedDriveUpdates() {
        Set<List<Object>> known = new HashSet<>();
        int creates = 0;
        for (int i = 0; i < 2160; i++)
            if (known.add(key(1.59, 1000, false, 1))) creates++;
        assertEquals(1, creates);
    }

    @Test public void visualOrPriceChangesRequireNewMarker() {
        List<Object> old = key(1.59, 1000, false, 1);
        assertNotEquals(old, key(1.60, 1000, false, 1));
        assertNotEquals(old, key(1.59, 2000, false, 1));
        assertNotEquals(old, key(1.59, 1000, true, 1));
        assertNotEquals(old, key(1.59, 1000, false, 2));
    }

    @Test public void identityIncludesStationAndCoordinates() {
        assertNotEquals(key(1.59, 1000, false, 1),
            FuelMarkerRenderKey.of("id", "Station", "Street", 54.0, 10.0,
                1.59, true, "diesel", 1000, false, 1));
    }
}
