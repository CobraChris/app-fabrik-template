package com.cobrachris.fahrcockpit;

import android.app.Activity;
import android.content.Intent;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.view.WindowInsets;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ScrollView;

/** Isolated, explicit ZIP share entry. No routing, persistence, uploads or returned data. */
public final class RadioCaptureShareActivity extends Activity {
    private RadioCaptureImport importer;
    @Override public void onCreate(Bundle state){
        super.onCreate(state);
        importer=new RadioCaptureImport(this);
        Uri uri=sharedZip(getIntent());
        ScrollView scroll=new ScrollView(this);
        LinearLayout root=Ui.column(this);
        int pad=Ui.dp(this,16);
        root.setPadding(pad,pad,pad,pad);
        root.setBackgroundColor(Ui.BG);
        root.setOnApplyWindowInsetsListener((view,insets)->{
            android.graphics.Insets bars=insets.getInsets(WindowInsets.Type.systemBars()|WindowInsets.Type.displayCutout());
            root.setPadding(pad+bars.left,pad+bars.top,pad+bars.right,pad+bars.bottom);
            return insets;
        });
        root.addView(Ui.text(this,"Bluetooth-Radiotastendiagnose",22,Ui.FG,true));
        root.addView(Ui.text(this,uri==null
            ? "Keine lesbare ZIP-Freigabe erhalten. In FahrCockpit den manuellen Dateiimport verwenden."
            : "Nur im Stand: Den ausgewählten Android-Fehlerbericht lokal auswerten. Nur relevante AVRCP-Tastenereignisse werden angezeigt. Der vollständige Bericht wird weder kopiert noch hochgeladen.",15,Ui.MUTED,false));
        if(uri!=null){
            Button confirm=Ui.button(this,"Lokal auswerten");
            confirm.setOnClickListener(v->importer.importDocument(uri));
            root.addView(confirm);
        }
        Button close=Ui.button(this,"Schließen");
        close.setOnClickListener(v->finish());
        root.addView(close);
        scroll.addView(root);
        setContentView(scroll);
        root.requestApplyInsets();
    }

    private static Uri sharedZip(Intent intent){
        try{
            if(intent==null||!Intent.ACTION_SEND.equals(intent.getAction()))return null;
            String mime=intent.getType();
            if(!"application/zip".equals(mime)&&!"application/x-zip-compressed".equals(mime))return null;
            if((intent.getFlags()&Intent.FLAG_GRANT_READ_URI_PERMISSION)==0)return null;
            Uri uri=Build.VERSION.SDK_INT>=33
                ? intent.getParcelableExtra(Intent.EXTRA_STREAM,Uri.class)
                : (Uri)intent.getParcelableExtra(Intent.EXTRA_STREAM);
            return uri!=null&&"content".equals(uri.getScheme())?uri:null;
        }catch(RuntimeException malformed){return null;}
    }
    @Override protected void onDestroy(){
        if(importer!=null)importer.close();
        super.onDestroy();
    }
}
