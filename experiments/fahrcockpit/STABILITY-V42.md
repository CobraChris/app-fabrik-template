# FahrCockpit v42 – Stabilitätsabnahme

Ausgangslage: drei Prozessabbrüche in 90 Minuten (v41); Ursache bislang nicht anhand eines Geräteprotokolls bestätigt.

- Android-Exit-Historie und ein begrenzter lokaler Java-Stack ohne Exception-Nachrichten; nur explizites Kopieren im Stand. Keine Telemetrie.
- Marker-Reconciliation, Spotify- und ETA-Fehlerisolation, GATT single-flight außerhalb des UI-Threads.
- Bestehendes Google-SDK-Routenverhalten bleibt erhalten; keine automatische neue kostenpflichtige Route nach Prozessverlust.
- Unit-/Vertragstests ersetzen keinen echten Langzeittest.

Abnahme: 120 min reale oder repräsentative Gerätefahrt mit aktiver Google-Navigation, Spotify und Saphe; verschiedene GPS-/Netzbedingungen, Tankstellenanzeige, kurzzeitiger Bluetooth-Verlust, App-Wechsel; keine Abstürze/ANR; keine sichtbare Marker-Regression. Diagnose im Stand prüfen. Nicht während der Fahrt bedienen. Ohne Gerät/API-Konfiguration keine Live-Abnahme behaupten.
