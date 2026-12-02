package com.cobrachris.fahrcockpit;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.provider.Settings;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

/** Dedicated screen; Android share never opens navigation or restarts routing. */
public final class RadioDiagnosisActivity extends Activity {
    private final Handler handler=new Handler(Looper.getMainLooper());
    private TextView status, result;
    private Button copy, clear;
    private boolean visible;
    private final Runnable refresh=new Runnable(){
        @Override public void run(){
            if(!visible)return;
            render();
            if(RadioCaptureImport.busy())handler.postDelayed(this,500);
        }
    };
    @Override protected void onCreate(Bundle state){
        super.onCreate(state);
        ScrollView scroll=new ScrollView(this);
        LinearLayout root=new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        int p=(int)(16*getResources().getDisplayMetrics().density);
        root.setPadding(p,p,p,p);
        scroll.addView(root);setContentView(scroll);
        text(root,"Radiotastendiagnose",24);
        text(root,"Nur im stehenden Auto. Keine Rohdaten werden kopiert oder hochgeladen.",14);
        text(root,"1 · Aufzeichnung vorbereiten",18);
        text(root,"Radiotasten-Beta aus. Entwickleroptionen → Netzwerke → Bluetooth → Bluetooth HCI-Snoop-Protokoll aktivieren → vollständig. Bluetooth aus/an, Mercedes verbinden, Spotify starten.",15);
        button(root,"Entwickleroptionen öffnen",()->{
            try{startActivity(new Intent(Settings.ACTION_APPLICATION_DEVELOPMENT_SETTINGS));}
            catch(RuntimeException e){toast("Entwickleroptionen nicht direkt verfügbar.");}
        });
        text(root,"2 · Tasten testen",18);
        text(root,"Vor und zurück jeweils kurz drücken und 5 Sekunden halten, jeweils 3 Sekunden Abstand. In Entwickleroptionen → Fehlerbericht → Vollständiger Bericht → Melden.",15);
        text(root,"3 · Bericht übernehmen",18);
        text(root,"Fertigen Bericht hier öffnen oder auf Android-Meldung tippen → Teilen → FahrCockpit Diagnose. Keine ZIP-Suche oder Zwischenspeicherung nötig.",15);
        button(root,"Fertigen Fehlerbericht öffnen",()->new AlertDialog.Builder(this)
            .setTitle("Android-Fehlerbericht öffnen?")
            .setMessage("Nur jetzt den fertigen Bericht aus der vorhandenen Shell-Benachrichtigung suchen. Keine anderen Meldungstexte werden gelesen.")
            .setPositiveButton("Öffnen",(d,w)->new AlertDialog.Builder(this).setMessage(RadioBugreportAction.open()).setPositiveButton("OK",null).show())
            .setNegativeButton("Abbrechen",null).show());
        button(root,"Vorhandene Datei auswählen (optional)",()->{
            try{RadioCaptureImport.pick(this);}
            catch(RuntimeException e){toast("Dateiauswahl nicht verfügbar.");}
        });
        text(root,"Letzte lokale Auswertung",18);
        status=text(root,"",15);
        copy=button(root,"Diagnose kopieren",()->{
            String report=RadioCaptureImport.last(this);
            if(report.isEmpty())return;
            ClipboardManager c=getSystemService(ClipboardManager.class);
            if(c!=null){c.setPrimaryClip(ClipData.newPlainText("Radiotasten",report));toast("Gefilterte Diagnose kopiert.");}
        });
        clear=button(root,"Gespeicherte Diagnose löschen",()->new AlertDialog.Builder(this)
            .setMessage("Nur das lokale gefilterte Ergebnis löschen?")
            .setPositiveButton("Löschen",(d,w)->{RadioCaptureImport.clear(this);render();})
            .setNegativeButton("Abbrechen",null).show());
        result=text(root,"",14);
        text(root,"Nach dem Test HCI-Aufzeichnung wieder ausschalten und Bluetooth aus/an. Ein bereits vom System entfernter Bericht lässt sich nicht zurückholen.",14);
        button(root,"Schließen",this::finish);
        render();
        if(state==null)handleShare(getIntent());
    }
    private TextView text(LinearLayout root,String value,int size){
        TextView t=new TextView(this);t.setText(value);t.setTextSize(size);t.setPadding(0,8,0,8);root.addView(t);return t;
    }
    private Button button(LinearLayout root,String label,Runnable action){
        Button b=new Button(this);b.setAllCaps(false);b.setText(label);b.setOnClickListener(v->action.run());root.addView(b);return b;
    }
    private void toast(String msg){Toast.makeText(this,msg,Toast.LENGTH_LONG).show();}
    private void handleShare(Intent i){
        if(i==null||(!Intent.ACTION_SEND.equals(i.getAction())&&!Intent.ACTION_SEND_MULTIPLE.equals(i.getAction())))return;
        Uri uri=RadioShareInput.select(i);
        if(!RadioCaptureImport.permitted(this,uri)){toast("Keine lesbare Fehlerbericht-Datei übergeben.");return;}
        new AlertDialog.Builder(this).setTitle("Fehlerbericht lokal auswerten?")
            .setMessage("Nur Bluetooth-Radiotasten extrahieren. Keine Rohdatei speichern, kein Upload. Ergebnis bleibt in FahrCockpit verfügbar.")
            .setPositiveButton("Auswerten",(d,w)->start(uri))
            .setNegativeButton("Abbrechen",null).show();
    }
    private void start(Uri uri){
        if(!RadioCaptureImport.start(this,uri)){toast("Import bereits aktiv oder Datei nicht lesbar.");return;}
        // Keep the receiver's temporary grant alive while the user is on this screen.
        handler.removeCallbacks(refresh);handler.post(refresh);
    }
    @Override protected void onActivityResult(int request,int code,Intent data){
        super.onActivityResult(request,code,data);
        if(request==RadioCaptureImport.REQUEST&&code==RESULT_OK&&data!=null)start(data.getData());
    }
    @Override protected void onResume(){super.onResume();visible=true;handler.removeCallbacks(refresh);handler.post(refresh);}
    @Override protected void onPause(){visible=false;handler.removeCallbacks(refresh);super.onPause();}
    @Override protected void onDestroy(){handler.removeCallbacks(refresh);super.onDestroy();}
    private void render(){
        String report=RadioCaptureImport.last(this);
        status.setText(RadioCaptureImport.status(this));
        result.setText(report.isEmpty()?"Noch kein Ergebnis.":report);
        copy.setEnabled(!report.isEmpty());
        clear.setEnabled(!report.isEmpty()&&!RadioCaptureImport.busy());
    }
}
