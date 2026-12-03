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
    private String lastReport;
    RadioCaptureImport(Activity host) {this.host=host;}
    void show() {
        final String availableReport=lastReport;
        String[] actions=availableReport==null
            ? new String[]{"Fehlerbericht importieren","Test vorbereiten / Anleitung"}
            : new String[]{"Fehlerbericht importieren","Letzte Auswertung kopieren","Test vorbereiten / Anleitung"};
        new AlertDialog.Builder(host).setTitle("Bluetooth-Radiotastendiagnose")
            .setItems(actions,(dialog,which)->{
                if(which==0)pick();
                else if(availableReport!=null&&which==1)showReport(availableReport);
                else instructions();
            }).setNegativeButton("Schließen",null).show();
    }
    private void instructions() {
        new AlertDialog.Builder(host).setTitle("Einmalig im Stand vorbereiten")
            .setMessage("1. Radiotasten-Beta ausschalten. In Entwickleroptionen Bluetooth-HCI-Snoop-Protokoll vollständig aktivieren. Bluetooth aus/an.\n\n2. Mercedes verbinden, Spotify starten. Vor / Zurück je kurz und 5 Sekunden drücken; jeweils 3 Sekunden Pause.\n\n3. In Entwickleroptionen vollständigen Fehlerbericht erstellen. Lokal speichern, HCI-Protokoll wieder ausschalten, Bluetooth aus/an.\n\n4. Wenn Android Teilen anbietet: FahrCockpit Diagnose wählen und Auswertung bestätigen. Sonst hier Fehlerbericht importieren und im Android-Dateidialog die zuletzt gespeicherte ZIP oder btsnoop_hci.log auswählen. Nur gefilterte Ereignisse kopieren, nie den vollständigen Bericht teilen. Nicht jedes Samsung-Gerät exportiert H4-Logs.")
            .setPositiveButton("Entwickleroptionen",(d,w)->{
                try {host.startActivity(new Intent(Settings.ACTION_APPLICATION_DEVELOPMENT_SETTINGS));}
                catch(RuntimeException ignored){Toast.makeText(host,"Entwickleroptionen in Einstellungen öffnen.",Toast.LENGTH_LONG).show();}
            }).setNegativeButton("Datei importieren",(d,w)->pick()).setNeutralButton("Schließen",null).show();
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
                lastReport=result;
                showReport(result);
            });
        },"fahrcockpit-hci-import");
        worker.start();
    }
    private void showReport(String report){
        if(closed||host.isFinishing()||host.isDestroyed())return;
        new AlertDialog.Builder(host).setTitle("Gefilterte Radiotasten-Diagnose")
            .setMessage(report).setPositiveButton("Diagnose kopieren",(d,w)->{
                ClipboardManager c=host.getSystemService(ClipboardManager.class);
                if(c!=null)c.setPrimaryClip(ClipData.newPlainText("Radiotasten",report));
            }).setNegativeButton("Schließen",null).show();
    }
    void close(){closed=true;lastReport=null;if(worker!=null)worker.interrupt();}
}
