package com.cobrachris.radiofixture;

import android.app.Activity;
import android.content.ClipData;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import java.util.ArrayList;

/** CI-only separate app. Delivers the actual framework grant and AOSP report MIME. */
public final class SenderActivity extends Activity {
    @Override public void onCreate(Bundle state){
        super.onCreate(state);
        if(state!=null){finish();return;}
        Uri zip=Uri.parse("content://com.cobrachris.radiofixture.files/bugreport.zip");
        Uri image=Uri.parse("content://com.cobrachris.radiofixture.files/screenshot.png");
        ArrayList<Uri> streams=new ArrayList<>();streams.add(zip);streams.add(image);
        Intent share=new Intent(Intent.ACTION_SEND_MULTIPLE);
        share.setType("application/vnd.android.bugreport");
        share.setPackage("com.cobrachris.fahrcockpit");
        share.putParcelableArrayListExtra(Intent.EXTRA_STREAM,streams);
        share.putExtra(Intent.EXTRA_TEXT,"SYNTHETIC_PRIVATE_MARKER");
        ClipData clips=ClipData.newRawUri("synthetic bugreport",zip);clips.addItem(new ClipData.Item(image));
        share.setClipData(clips);share.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
        startActivity(share);finish();
    }
}
