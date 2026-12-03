package com.cobrachris.fahrcockpit;

/** Pure crash checkpoint eligibility; never starts a route. */
final class RouteRecoveryRules {
    static final long MAX_AGE_MS=12L*60*60*1000;
    private RouteRecoveryRules() {}
    static boolean eligible(int storedPid,int currentPid,int exitedPid,long saved,long exit,long now,boolean fatal) {
        return fatal && storedPid>0 && storedPid!=currentPid && storedPid==exitedPid
            && saved>0 && exit>=saved && now>=exit && now-saved<=MAX_AGE_MS;
    }
}
