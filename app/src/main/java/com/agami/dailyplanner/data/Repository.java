package com.agami.dailyplanner.data;

import android.content.Context;

import com.agami.dailyplanner.AgamiApp;

/**
 * Shared repository facade over the Room database. All screens read through the
 * DAOs here so records have a single source of truth; cross-module sync happens
 * by observing the same DAO streams, never by copying data.
 */
public class Repository {

    private final AgamiDatabase db;

    public Repository(Context context) {
        this.db = ((AgamiApp) context.getApplicationContext()).db();
    }

    public AgamiDatabase db() {
        return db;
    }

    /** The single Room database instance shared across the app. */
    public AgamiDatabase database() {
        return db;
    }
}
