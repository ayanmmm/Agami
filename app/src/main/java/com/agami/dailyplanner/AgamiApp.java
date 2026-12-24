package com.agami.dailyplanner;

import android.app.Application;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.content.Context;
import android.os.Build;

import androidx.core.content.ContextCompat;

import com.agami.dailyplanner.data.AgamiDatabase;
import com.agami.dailyplanner.data.AppSettings;

/** Application root. Owns the database, settings, and notification channels. */
public class AgamiApp extends Application {

    private static AgamiApp instance;
    private AgamiDatabase db;
    private AppSettings settings;

    @Override
    public void onCreate() {
        super.onCreate();
        instance = this;
        db = AgamiDatabase.get(this);
        settings = new AppSettings(this);
        settings.ensureDefaults(db);
        createNotificationChannels();
    }

    private void createNotificationChannels() {
        NotificationManager nm =
                (NotificationManager) getSystemService(Context.NOTIFICATION_SERVICE);
        if (nm == null) {
            return;
        }
        makeChannel(nm, "reminders", "Reminders");
        makeChannel(nm, "focus", "Focus sessions");
        makeChannel(nm, "gifts", "Gift reminders");
    }

    private static void makeChannel(NotificationManager nm, String id, String name) {
        if (nm.getNotificationChannel(id) != null) {
            return;
        }
        NotificationChannel ch = new NotificationChannel(id, name,
                NotificationManager.IMPORTANCE_DEFAULT);
        nm.createNotificationChannel(ch);
    }

    public static AgamiApp get() {
        return instance;
    }

    public AgamiDatabase db() {
        return db;
    }

    public AppSettings settings() {
        return settings;
    }

    /** Apply the persisted theme across all open activities immediately. */
    public void applyTheme() {
        int mode = settings.theme();
        int night;
        if (mode == AppSettings.THEME_DARK) {
            night = android.content.res.Configuration.UI_MODE_NIGHT_YES;
        } else if (mode == AppSettings.THEME_LIGHT) {
            night = android.content.res.Configuration.UI_MODE_NIGHT_NO;
        } else {
            // System default: read the actual system night state.
            int ui = getResources().getConfiguration().uiMode;
            night = (ui & android.content.res.Configuration.UI_MODE_NIGHT_MASK)
                    == android.content.res.Configuration.UI_MODE_NIGHT_YES
                    ? android.content.res.Configuration.UI_MODE_NIGHT_YES
                    : android.content.res.Configuration.UI_MODE_NIGHT_NO;
        }
        new android.os.Handler(getMainLooper()).post(() -> {
            for (android.app.Activity a : getActivities()) {
                if (!a.isFinishing()) {
                    a.recreate();
                }
            }
        });
    }

    private final java.util.List<android.app.Activity> activities = new java.util.ArrayList<>();

    public void track(android.app.Activity a) {
        if (!activities.contains(a)) {
            activities.add(a);
        }
    }

    public void untrack(android.app.Activity a) {
        activities.remove(a);
    }

    public java.util.List<android.app.Activity> getActivities() {
        return new java.util.ArrayList<>(activities);
    }
}
