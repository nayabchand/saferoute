package com.saferoute.app2025;

import android.app.Application;
import org.osmdroid.config.Configuration;

public class SafeRouteApp extends Application {

    @Override
    public void onCreate() {
        super.onCreate();

        // Initialize OpenStreetMap
        Configuration.getInstance().setUserAgentValue(getPackageName());
        Configuration.getInstance().setOsmdroidBasePath(getFilesDir());
        Configuration.getInstance().setOsmdroidTileCache(getCacheDir());
    }
}