package com.cobrachris.fahrcockpit;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;

/** Immutable value identity for a complete rendered fuel marker. */
final class FuelMarkerRenderKey {
    private FuelMarkerRenderKey() {}

    static List<Object> of(String id, String name, String address, double lat,
            double lng, double price, boolean open, String type, long fetchedAt,
            boolean stale, int color) {
        return Collections.unmodifiableList(Arrays.<Object>asList(id, name, address,
            lat, lng, price, open, type, fetchedAt, stale, color));
    }
}
