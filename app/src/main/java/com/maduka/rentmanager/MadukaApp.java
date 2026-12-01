package com.maduka.rentmanager;

import android.app.Application;
import com.google.firebase.database.FirebaseDatabase;
import com.maduka.rentmanager.notifications.NotificationHelper;
import com.maduka.rentmanager.notifications.NotificationScheduler;

public class MadukaApp extends Application {
    @Override
    public void onCreate() {
        super.onCreate();
        // Realtime Database disk cache. Firebase Auth keeps its own local session
        // (the Android default) and is only cleared by an explicit sign-out.
        FirebaseDatabase.getInstance().setPersistenceEnabled(true);
        NotificationHelper.createChannels(this);
        NotificationScheduler.ensureScheduled(this);
    }
}
