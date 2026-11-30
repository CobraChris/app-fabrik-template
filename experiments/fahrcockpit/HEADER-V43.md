# v43 – native Navigation header

Querformat: öffentliche StylingOptions-Schnittstelle von Google Navigation SDK 7.6.1. Schriftgröße erste Zeile 24sp, zweite Zeile 22sp, Entfernung 24sp. Einheiten, nächste Abzweigung, Spurassistent, Farbgestaltung und Symbole behalten SDK-Vorgaben; Hochformat unverändert. Kein Eingriff in SDK-interne View-Hierarchie, keine neue Routenanfrage oder SDK-Aktualisierung. Bei Fehler bleibt Standardheader verfügbar.

Die Headerbreite bleibt SDK-gesteuert, die tatsächliche Höhe hängt von Manöver, Text, Schriftgrößeneinstellung und Spurhinweisen ab. Gerätetest: aktives Routing, kurze/lange Straßennamen, Autobahnspuren, komplexe Kreuzungen, Umleitung, Tag/Nacht, Hoch-/Querformat, große Systemschrift sowie 70/30 und eingeklappte Leiste. Keine bestätigte optische Einsparung vor Live-Abnahme.

v44 separat: verfügbare offizielle Layout-/Maneuver-Schnittstellen prüfen; keine native Abbiegekarte ausblenden, bevor vollständige sicherheitsrelevante Informationen und Rückfall auf native Karte nachgewiesen sind. Kein Upgrade ohne separate Prüfung.
