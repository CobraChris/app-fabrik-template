# v45 – gezielter SDK-Stabilitätskandidat

Befund v44 auf Android API 37: fataler Java-Absturz mit `UnsupportedOperationException` in internen, obfuskierten Navigation-SDK-Frames. Kein bestätigter Low-Memory-Kill, kein belegter 30-Minuten-Timer; exakter Auslöser unbekannt. Keine persönlichen Fahrdaten oder vollständigen Nutzerprotokolle hier speichern.

Änderung: Google Navigation SDK 7.6.1 → 7.9.1, AGP 8.13.2, Gradle 8.13, desugar 2.1.5. Keine Änderung der App-Navigationslogik, UI, Paket-ID, Providerfreigaben, API-Schlüssel oder automatischen Routenanforderungen. Native SDK-Optik kann sich durch den Hersteller ändern. Die offiziellen Release Notes bestätigen keinen Fix für genau diesen Stacktrace. SDK 8.x mit API-37-Anpassungen bleibt ein separater nächster Kandidat, falls der Fehler weiter auftritt.

Referenz: https://developers.google.com/maps/documentation/navigation/android-sdk/release-notes und https://developers.google.com/maps/documentation/navigation/android-sdk/android-studio-setup.

Abnahme: exakte Source-CI, Google-only Release ohne Schlüssel, optionale inaktive Places-Kompilierung, Sicherheits-CI und geschützter Signierauftrag nach ausdrücklicher Freigabe. Danach 120 Minuten repräsentative Navigation auf Android API 37 mit Spotify, Saphe, Tankstellenanzeige und Netz-/GPS-Wechseln; keine Prozessabbrüche oder ANR. Diagnose nur im Stand. Keine kostenpflichtigen Test-Routen, kein automatisches Wiederstarten nach Crash und kein Verschlucken fataler SDK-Ausnahmen. Bis zum Gerätetest keine Behauptung, dass der Crash behoben ist.
