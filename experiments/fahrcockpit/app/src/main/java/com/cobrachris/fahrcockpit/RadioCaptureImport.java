package com.cobrachris.fahrcockpit;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Intent;
import android.net.Uri;
import android.provider.Settings;
import android.widget.Toast;
import java.io.InputStream;

/** User-selected document, no persistent grant, no uploads or raw file copies. */
final class RadioCaptureImport {
    static final int REQUEST = 423;
    private final Activity host;
    private Thread worker;
    private boolean closed;
    RadioCaptureImport(Activity host) {this.host=host;}
    void show() {
        new AlertDialog.Builder(host).setTitle("Bluetooth-Radiotastendiagnose")
            .setMessage("Nur im Stand: Radiotasten-Beta deaktivieren. In Android-Entwickleroptionen Bluetooth-HCI-Snoop-Protokoll vollständig aktivieren. Bluetooth aus/an, nur Mercedes verbinden und Spotify starten. Vor/Zurück kurz und jeweils 5 Sekunden halten, dazwischen 3 Sekunden warten. Android-Fehlerbericht (vollständig) erstellen und lokal speichern. Danach HCI-Aufzeichnung wieder ausschalten und Bluetooth aus/an.\n\nZIP oder btsnoop_hci.log hier auswählen. Nur passende Tastenereignisse werden lokal ausgewertet; vollständiger Fehlerbericht bleibt auf dem Gerät. Nicht jeder Samsung-Fehlerbericht enthält einen vollständigen H4-Mitschnitt.")
            .setPositiveButton("Datei importieren",(d,w)->pick())
            .setNeutralButton("Entwickleroptionen",(d,w)->{
                try {host.startActivity(new Intent(Settings.ACTION_APPLICATION_DEVELOPMENT_SETTINGS));}
                catch(RuntimeException ignored){Toast.makeText(host,"Entwickleroptionen in Einstellungen öffnen.",Toast.LENGTH_LONG).show();}
            })
            .setNegativeButton("Schließen",null).show();
    }
    private void pick() {
        try {
            Intent i=new Intent(Intent.ACTION_OPEN_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE)
                .setType("*/*").putExtra(Intent.EXTRA_LOCAL_ONLY,true)
                .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
            host.startActivityForResult(i,REQUEST);
        } catch(RuntimeException unavailable) {
            Toast.makeText(host,"Dateiauswahl nicht verfügbar.",Toast.LENGTH_LONG).show();
        }
    }
    void importDocument(Uri uri) {
        if(closed||uri==null||!"content".equals(uri.getScheme()))return;
        if(worker!=null){Toast.makeText(host,"Auswertung läuft bereits.",Toast.LENGTH_SHORT).show();return;}
        Toast.makeText(host,"Lokale Auswertung gestartet.",Toast.LENGTH_SHORT).show();
        worker=new Thread(()->{
            String report;
            try(InputStream in=host.getContentResolver().openInputStream(uri)) {
                if(in==null)throw new java.io.IOException();
                RadioCaptureParser.Result result=RadioCaptureParser.parse(in);
                report=result.report();
                if(result.files==0)report+="Kein unterstütztes H4-BTSnoop-Log gefunden. Vollständigen Android-Fehlerbericht prüfen.";
            } catch(Exception failure) {
                report="Auswertung nicht möglich: Datei unlesbar, Format nicht unterstützt, beschädigt oder Größen-/Zeitgrenze erreicht. Kein vollständiger Fehlerbericht kopiert.";
            }
            final String result=report;
            host.runOnUiThread(()->{
                worker=null;
                if(closed||host.isFinishing()||host.isDestroyed())return;
                new AlertDialog.Builder(host).setTitle("Gefilterte Radiotasten-Diagnose")
                    .setMessage(result).setPositiveButton("Diagnose kopieren",(d,w)->{
                        ClipboardManager c=host.getSystemService(ClipboardManager.class);
                        if(c!=null)c.setPrimaryClip(ClipData.newPlainText("Radiotasten",result));
                    }).setNegativeButton("Schließen",null).show();
            });
        },"fahrcockpit-hci-import");
        worker.start();
    }
    void close(){closed=true;if(worker!=null)worker.interrupt();}
}
