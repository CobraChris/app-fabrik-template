package com.cobrachris.fahrcockpit;

import android.app.Notification;
import android.app.PendingIntent;
import android.os.Bundle;
import android.service.notification.StatusBarNotification;

/** Called exclusively by the visible radio diagnosis button. No cached notification
 * or text access, no actions on other apps, no automatic launching or grants.
 */
final class RadioBugreportAction {
    private RadioBugreportAction(){}
    static String open(){
        SpotifyNotificationListener service=SpotifyNotificationListener.connectedInstance();
        if(service==null)return "Kein bestehender Benachrichtigungszugriff verbunden. Android-Bericht direkt über Teilen öffnen.";
        try {
            StatusBarNotification[] all=service.getActiveNotifications();
            if(all==null)return "Kein aktiver Android-Fehlerbericht.";
            PendingIntent latest=null; long posted=Long.MIN_VALUE;
            for(StatusBarNotification sbn:all){
                if(sbn==null||!"com.android.shell".equals(sbn.getPackageName()))continue;
                Notification n=sbn.getNotification();
                if(n==null||!"bugreports".equals(n.getChannelId())||n.contentIntent==null
                    ||!"com.android.shell".equals(n.contentIntent.getCreatorPackage()))continue;
                Bundle e=n.extras;
                if(e==null||e.getBoolean(Notification.EXTRA_PROGRESS_INDETERMINATE,false)
                    ||e.getInt(Notification.EXTRA_PROGRESS_MAX,0)!=100
                    ||e.getInt(Notification.EXTRA_PROGRESS,0)!=100)continue;
                if(sbn.getPostTime()>posted){posted=sbn.getPostTime();latest=n.contentIntent;}
            }
            if(latest==null)return "Kein fertiger, noch verfügbarer Android-Bericht. Falls er gerade erstellt wird, erneut versuchen. Entfernte Berichte können nicht wiederhergestellt werden.";
            latest.send();
            return "Android-Bericht öffnen angefordert. Im Teilen-Menü FahrCockpit Diagnose wählen.";
        }catch(Exception unavailable){
            return "Android-Bericht lässt sich nicht direkt öffnen. Falls die Systemmeldung noch vorhanden ist, dort Teilen wählen.";
        }
    }
}
