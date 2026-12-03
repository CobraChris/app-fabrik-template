package com.cobrachris.fahrcockpit;

import android.content.Intent;
import android.content.ClipData;
import android.net.Uri;
import android.os.Build;
import java.util.ArrayList;

/** Only the first bugreport attachment; Android appends screenshots separately.
 * Generic multiple ZIPs are rejected rather than selecting the wrong report.
 */
final class RadioShareInput {
    private RadioShareInput(){}
    static final String BUGREPORT="application/vnd.android.bugreport";
    static boolean supported(String mime){
        return BUGREPORT.equals(mime)||"application/zip".equals(mime)||"application/x-zip-compressed".equals(mime);
    }
    static Uri select(Intent intent){
        if(intent==null||!supported(intent.getType()))return null;
        String action=intent.getAction();
        try {
            if(Intent.ACTION_SEND.equals(action)){
                Uri u=Build.VERSION.SDK_INT>=33?intent.getParcelableExtra(Intent.EXTRA_STREAM,Uri.class):intent.getParcelableExtra(Intent.EXTRA_STREAM);
                if(u!=null)return u;
                ClipData clip=intent.getClipData();
                return clip!=null&&clip.getItemCount()==1?clip.getItemAt(0).getUri():null;
            }
            if(!Intent.ACTION_SEND_MULTIPLE.equals(action))return null;
            boolean report=BUGREPORT.equals(intent.getType());
            ArrayList<Uri> streams=Build.VERSION.SDK_INT>=33?intent.getParcelableArrayListExtra(Intent.EXTRA_STREAM,Uri.class):intent.getParcelableArrayListExtra(Intent.EXTRA_STREAM);
            if(streams!=null&&!streams.isEmpty())return report||streams.size()==1?streams.get(0):null;
            ClipData clip=intent.getClipData();
            return clip!=null&&clip.getItemCount()>0&&(report||clip.getItemCount()==1)?clip.getItemAt(0).getUri():null;
        }catch(RuntimeException malformed){return null;}
    }
}
