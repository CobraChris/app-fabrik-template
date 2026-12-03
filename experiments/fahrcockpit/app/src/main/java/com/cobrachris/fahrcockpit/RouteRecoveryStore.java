package com.cobrachris.fahrcockpit;

import android.app.ActivityManager;
import android.app.ApplicationExitInfo;
import android.content.Context;
import android.content.SharedPreferences;
import android.os.Process;
import java.util.List;

/** Single private destination checkpoint, no history, no network, no background restart. */
final class RouteRecoveryStore {
    private static final String PREF="fahrcockpit_route_recovery_v1";
    static final class Entry {
        final String label,target;
        Entry(String label,String target){this.label=label;this.target=target;}
    }
    private RouteRecoveryStore(){}
    private static SharedPreferences prefs(Context c){return c.getSharedPreferences(PREF,Context.MODE_PRIVATE);}
    static void save(Context c,double lat,double lng,String label){
        if(!BuildConfig.GOOGLE_ONLY)return;
        String target=IntegratedNavigationRules.displayCoordinates(lat,lng);
        String clean=RouteTargetRules.clean(label);
        if(target==null)return;
        try{
            prefs(c).edit().clear().putString("target",target).putString("label",clean==null?target:clean)
                .putInt("pid",Process.myPid()).putLong("saved",System.currentTimeMillis()).commit();
        }catch(RuntimeException unavailable){/* recovery is optional; do not interrupt guidance */}
    }
    static void clear(Context c){
        if(!BuildConfig.GOOGLE_ONLY)return;
        try{prefs(c).edit().clear().commit();}catch(RuntimeException unavailable){}
    }
    static Entry afterCrash(Context c){
        if(!BuildConfig.GOOGLE_ONLY)return null;
        try{
            SharedPreferences p=prefs(c);
            int pid=p.getInt("pid",0);
            long saved=p.getLong("saved",0),now=System.currentTimeMillis();
            if(pid==Process.myPid())return null;
            if(pid<=0||saved<=0||now<saved||now-saved>RouteRecoveryRules.MAX_AGE_MS){clear(c);return null;}
            String target=RouteTargetRules.clean(p.getString("target",null));
            String label=RouteTargetRules.clean(p.getString("label",null));
            if(IntegratedNavigationRules.parseCoordinates(target)==null||label==null){clear(c);return null;}
            ActivityManager m=c.getSystemService(ActivityManager.class);
            if(m==null)return null;
            List<ApplicationExitInfo> exits=m.getHistoricalProcessExitReasons(c.getPackageName(),pid,4);
            if(exits==null)return null;
            // Only the latest matching exit, never an older crash after a normal exit.
            ApplicationExitInfo latest=null;
            for(ApplicationExitInfo e:exits)
                if(e.getPid()==pid&&c.getPackageName().equals(e.getProcessName())
                    &&(latest==null||e.getTimestamp()>latest.getTimestamp()))latest=e;
            if(latest==null)return null;
            int reason=latest.getReason();
            boolean fatal=reason==ApplicationExitInfo.REASON_CRASH||reason==ApplicationExitInfo.REASON_CRASH_NATIVE
                ||reason==ApplicationExitInfo.REASON_ANR;
            if(RouteRecoveryRules.eligible(pid,Process.myPid(),latest.getPid(),saved,latest.getTimestamp(),now,fatal))
                return new Entry(label,target);
            clear(c);
        }catch(RuntimeException unavailable){}
        return null;
    }
}
