package com.agami.dailyplanner.ui.kit;

import android.os.Bundle;
import android.view.View;

import androidx.annotation.NonNull;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.Observer;

import com.agami.dailyplanner.AgamiApp;
import com.agami.dailyplanner.data.AgamiDatabase;
import com.agami.dailyplanner.data.AppSettings;
import com.agami.dailyplanner.ui.MainActivity;

/**
 * Base class for module fragments. Gives every screen the same access to the
 * shared database, settings, and the host activity's navigation, so module
 * code stays thin and consistent.
 */
public abstract class AgamiFragment extends Fragment {

    protected AgamiDatabase db() {
        return ((AgamiApp) requireContext().getApplicationContext()).db();
    }

    protected AppSettings settings() {
        return ((AgamiApp) requireContext().getApplicationContext()).settings();
    }

    protected MainActivity host() {
        return (MainActivity) requireActivity();
    }

    /** Navigate to another module (resolves through the host activity). */
    protected void go(String moduleKey) {
        host().openModule(moduleKey);
    }

    protected void goToSettings() {
        host().navigateTo("settings");
    }

    /**
     * Observe a LiveData stream for the fragment's view lifetime.
     * Generic so the caller's concrete LiveData/Observer types flow through.
     */
    protected <T> void observe(@NonNull LiveData<T> live, @NonNull Observer<? super T> observer) {
        live.observe(getViewLifecycleOwner(), observer);
    }

    protected boolean isResumedNow() {
        return isAdded() && isResumed();
    }

    @Override
    public void onViewCreated(@NonNull View view, Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        if (isAdded()) {
            host().refreshDock();
        }
    }
}
