package com.cobrachris.fahrcockpit;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.RectF;
import com.google.android.gms.maps.GoogleMap;
import com.google.android.gms.maps.model.BitmapDescriptorFactory;
import com.google.android.gms.maps.model.LatLng;
import com.google.android.gms.maps.model.Marker;
import com.google.android.gms.maps.model.MarkerOptions;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.List;
import java.util.Iterator;

/**
 * Tankerkoenig markers are separate from Google's native map POIs.
 * No extra map, no Google Places request and no route request on map refresh.
 */
final class GoogleFuelPriceMarkers {
    private final Context context;
    private final Map<List<Object>, Marker> markers = new LinkedHashMap<>();
    private GoogleMap map;

    GoogleFuelPriceMarkers(Context context) {
        this.context = context;
    }

    void display(GoogleMap active, FuelMapSnapshot.Snapshot snapshot,
                 NavigationEngine.FuelMarkerSelection listener) {
        if (map != active) {
            clear();
            map = active;
        }
        if (active == null || snapshot == null || snapshot.stations.isEmpty()) {
            clear();
            return;
        }
        boolean stale = FuelMapSnapshot.isStale(snapshot, System.currentTimeMillis());
        String checked = java.text.DateFormat.getDateTimeInstance(
            java.text.DateFormat.SHORT, java.text.DateFormat.SHORT,
            java.util.Locale.GERMANY).format(new java.util.Date(snapshot.fetchedAt));
        double min = Double.POSITIVE_INFINITY;
        double max = Double.NEGATIVE_INFINITY;
        for (FuelMapSnapshot.Station s : snapshot.stations) {
            min = Math.min(min, s.price);
            max = Math.max(max, s.price);
        }
        Map<List<Object>, FuelMapSnapshot.Station> desired = new LinkedHashMap<>();
        for (FuelMapSnapshot.Station s : snapshot.stations) {
            int color = stale ? Color.rgb(117, 122, 133) : tierColor(s, min, max);
            desired.put(FuelMarkerRenderKey.of(s.id, s.name, s.address, s.lat,
                s.lng, s.price, s.isOpen, snapshot.type, snapshot.fetchedAt,
                stale, color), s);
        }
        // Remove only obsolete markers; retained SDK markers and their bitmaps
        // are not recreated on each 250 m GPS update.
        Iterator<Map.Entry<List<Object>, Marker>> old = markers.entrySet().iterator();
        while (old.hasNext()) {
            Map.Entry<List<Object>, Marker> item = old.next();
            if (!desired.containsKey(item.getKey())) {
                try { item.getValue().remove(); } catch (RuntimeException ignored) {}
                old.remove();
            }
        }
        for (Map.Entry<List<Object>, FuelMapSnapshot.Station> item : desired.entrySet()) {
            if (markers.containsKey(item.getKey())) continue;
            FuelMapSnapshot.Station s = item.getValue();
            int color = stale ? Color.rgb(117, 122, 133) : tierColor(s, min, max);
            try {
                Marker marker = active.addMarker(new MarkerOptions()
                    .position(new LatLng(s.lat, s.lng))
                    .title(s.name)
                    .snippet((stale ? "VERALTETER PREIS · " : "Preisstand ") + checked
                        + " · " + s.priceLabel() + "/l · " + snapshot.type.toUpperCase(
                        java.util.Locale.GERMANY) + " · " + s.address
                        + "\nTippen: als Navigationsziel auswählen")
                    .icon(BitmapDescriptorFactory.fromBitmap(
                        priceBitmap(s.priceLabel(), color, stale)))
                    .anchor(0.5f, 1.0f)
                    .zIndex(9.0f));
                if (marker != null) {
                    // Track before tagging so a failed tag still gets removed.
                    markers.put(item.getKey(), marker);
                    marker.setTag(s);
                }
            } catch (RuntimeException incompatibleMap) {
                // Never disrupt guidance just because a nonessential marker fails.
                clear();
                return;
            }
        }
        // The map's normal marker tap displays Google's info window. A second
        // tap on that info window opens a confirmation; never routes silently.
        try {
            active.setOnInfoWindowClickListener(marker -> {
                Object tagged;
                try { tagged = marker.getTag(); }
                catch (RuntimeException unavailable) { return; }
                if (tagged instanceof FuelMapSnapshot.Station && listener != null) {
                    listener.onStationSelected((FuelMapSnapshot.Station) tagged);
                }
            });
        } catch (RuntimeException unavailable) {
            android.util.Log.w("FahrCockpit", "Fuel marker listener unavailable");
        }
    }

    private int tierColor(FuelMapSnapshot.Station station, double min, double max) {
        if (!station.isOpen) return Color.rgb(109, 116, 126);
        if (max - min < 0.05) return Color.rgb(30, 114, 149);
        double level = (station.price - min) / (max - min);
        if (level <= 0.333) return Color.rgb(25, 126, 80);
        if (level <= 0.666) return Color.rgb(190, 128, 19);
        return Color.rgb(171, 67, 56);
    }

    private Bitmap priceBitmap(String label, int color, boolean stale) {
        float d = context.getResources().getDisplayMetrics().density;
        int width = Math.max(1, Math.round(91 * d));
        int height = Math.max(1, Math.round(37 * d));
        Bitmap bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888);
        Canvas canvas = new Canvas(bitmap);
        Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        paint.setColor(Color.WHITE);
        canvas.drawRoundRect(new RectF(1*d, 1*d, width - 1*d, height - 5*d),
            9*d, 9*d, paint);
        paint.setColor(color);
        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeWidth(2*d);
        canvas.drawRoundRect(new RectF(2*d, 2*d, width - 2*d, height - 6*d),
            8*d, 8*d, paint);
        paint.setStyle(Paint.Style.FILL);
        paint.setTextSize(15*d);
        paint.setFakeBoldText(true);
        Paint.FontMetrics fm = paint.getFontMetrics();
        float baseline = (height - 5*d)/2f - (fm.ascent + fm.descent)/2f;
        canvas.drawText(label, (width - paint.measureText(label))/2f, baseline, paint);
        if (stale) {
            // Visible monochrome warning; never present a cached old
            // price as a current live quotation on the map.
            paint.setTextSize(8*d);
            paint.setColor(Color.rgb(105, 109, 120));
            canvas.drawText("ALT", 8*d, 9*d, paint);
        }
        return bitmap;
    }

    void clear() {
        for (Marker marker : markers.values()) {
            try { marker.remove(); } catch (RuntimeException ignored) {}
        }
        markers.clear();
        if (map != null) {
            try { map.setOnInfoWindowClickListener(null); }
            catch (RuntimeException ignored) {}
        }
        map = null;
    }
}
