package com.cobrachris.fahrcockpit;

import android.app.Application;

public final class FahrCockpitApplication extends Application {
    @Override public void onCreate() {
        super.onCreate();
        CrashDiagnostics.install(this);
    }
}
