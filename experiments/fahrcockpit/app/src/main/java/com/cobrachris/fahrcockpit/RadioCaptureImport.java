package com.cobrachris.fahrcockpit;

import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.Process;
import java.io.InputStream;
import java.util.concurrent.atomic.AtomicBoolean;

/** Only filtered bounded output survives; no raw document copy, network or retained URI grant. */
final class RadioCaptureImport {
    static final int REQUEST = 423;
    private static final String PREFS = "radio_diagnosis_v2";
    private static final AtomicBoolean BUSY = new AtomicBoolean();
    private static final int MAX_REPORT = 32768;
    private RadioCaptureImport() {}
    static boolean busy(){return BUSY.get();}
    private static SharedPreferences prefs(Context c){return c.getSharedPreferences(PREFS,Context.MODE_PRIVATE);}
    static String last(Context c){return prefs(c).getString("filtered","");}
    static String status(Context c){
        if(busy())return "Lokale Auswertung läuft …";
        String s=prefs(c).getString("status","Noch keine Auswertung gespeichert.");
        return "running".equals(s)?"Auswertung unterbrochen. Letztes Ergebnis bleibt erhalten.":s;
    }
    static void clear(Context c){
        if(!busy())prefs(c).edit().clear().apply();
    }
    static void pick(Activity host){
        Intent i=new Intent(Intent.ACTION_OPEN_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE)
            .setType("*/*").putExtra(Intent.EXTRA_LOCAL_ONLY,true)
            .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
        host.startActivityForResult(i,REQUEST);
    }
    static boolean permitted(Context c,Uri uri){
        return uri!=null && "content".equals(uri.getScheme()) && uri.getAuthority()!=null
            && !uri.getAuthority().startsWith(c.getPackageName())
            && c.checkUriPermission(uri,Process.myPid(),Process.myUid(),Intent.FLAG_GRANT_READ_URI_PERMISSION)
                ==PackageManager.PERMISSION_GRANTED;
    }
    static boolean start(Context context,Uri uri){
        final Context app=context.getApplicationContext();
        if(!permitted(app,uri)||!BUSY.compareAndSet(false,true))return false;
        new Thread(()->{
            SharedPreferences p=prefs(app);
            try {
                if(!p.edit().putString("status","running").commit())return;
                try(InputStream in=app.getContentResolver().openInputStream(uri)){
                    if(in==null)throw new java.io.IOException();
                    RadioCaptureParser.Result result=RadioCaptureParser.parse(in);
                    String report=result.report();
                    if(result.files==0)report+="Kein unterstütztes H4-BTSnoop-Log enthalten.\n";
                    if(report.length()>MAX_REPORT)throw new java.io.IOException("limit");
                    if(result.files==0){
                        p.edit().putString("status","Kein unterstützter Bluetooth-Mitschnitt im Bericht. Vorheriges Ergebnis bleibt erhalten.").commit();
                        return;
                    }
                    String summary=result.events.isEmpty()?"Bericht geprüft: keine passenden Tastenereignisse."
                        :"Auswertung fertig und lokal gespeichert.";
                    // Commit before UI declares success. Previous result retained on failed imports.
                    if(!p.edit().putString("filtered",report).putString("status",summary).commit())
                        p.edit().putString("status","Speichern fehlgeschlagen.").apply();
                }
            } catch(Exception failure){
                p.edit().putString("status","Import nicht möglich: keine Lesefreigabe, ungültiges Format oder Größen-/Zeitgrenze. Vorheriges Ergebnis bleibt erhalten.").commit();
            } finally {BUSY.set(false);}
        },"fahrcockpit-radio-import").start();
        return true;
    }
}
