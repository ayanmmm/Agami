package com.agami.dailyplanner.ui;

import android.Manifest;
import android.content.pm.PackageManager;
import android.os.Build;
import android.os.Bundle;
import android.provider.Settings;
import android.view.View;
import android.view.animation.DecelerateInterpolator;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.app.AppCompatDelegate;
import androidx.fragment.app.Fragment;
import androidx.fragment.app.FragmentManager;

import com.agami.dailyplanner.AgamiApp;
import com.agami.dailyplanner.R;
import com.agami.dailyplanner.data.AppSettings;
import com.agami.dailyplanner.ui.calendar.CalendarPage;
import com.agami.dailyplanner.ui.focus.FocusPage;
import com.agami.dailyplanner.ui.grocery.GroceryPage;
import com.agami.dailyplanner.ui.home.HomePage;
import com.agami.dailyplanner.ui.more.MorePage;
import com.agami.dailyplanner.ui.notes.NotesPage;
import com.agami.dailyplanner.ui.occasions.OccasionsPage;
import com.agami.dailyplanner.ui.planner.PlannerPage;
import com.agami.dailyplanner.ui.budget.BudgetPage;
import com.agami.dailyplanner.ui.routines.RoutinesPage;
import com.agami.dailyplanner.ui.settings.SettingsPage;
import com.agami.dailyplanner.ui.kit.GlassBottomDock;
import com.agami.dailyplanner.ui.notify.ReminderSync;

import java.util.HashMap;
import java.util.Map;
import java.util.List;

/**
 * Single-activity host. A {@link GlassBottomDock} provides the six-item
 * navigation (Home + 4 customizable + More); fragments swap into one
 * container. Module fragments are kept in memory (show/hide) to preserve
 * scroll position and filters when switching pages.
 */
public class MainActivity extends AppCompatActivity {

    private GlassBottomDock dock;
    private View container;
    private FragmentManager fm;
    private String currentModuleKey = "home";

    /** Ask about POST_NOTIFICATIONS at most once per process. */
    private boolean notificationsPromptShown;

    /** module key -> fragment (lazily created, cached). */
    private final Map<String, Fragment> fragments = new HashMap<>();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        AgamiApp app = (AgamiApp) getApplication();
        super.onCreate(savedInstanceState);
        // applyTheme() may trigger a recreate() (night-mode change), which must
        // only happen after the initial onCreate has completed.
        app.track(this);
        applyTheme();
        setContentView(R.layout.activity_main);

        fm = getSupportFragmentManager();
        container = findViewById(R.id.fragment_container);
        dock = findViewById(R.id.bottom_dock);
        dock.setListener(this::navigateTo);

        if (savedInstanceState == null) {
            // Not blocking: the fragment host is not attached until
            // onPostCreate, so commitNow here would throw
            // "transaction is already being added to the back stack".
            navigateTo("home", false);
        } else {
            dock.select(currentModule());
        }
        scheduleReminders();
    }

    @Override
    protected void onResume() {
        super.onResume();
        scheduleReminders();
    }

    /**
     * Re-sync today's task / routine / occasion reminders. The runtime
     * POST_NOTIFICATIONS prompt (API 33+) is requested once before the first
     * sync; rescheduling is idempotent, so calling this on every resume is
     * cheap.
     */
    private void scheduleReminders() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            boolean granted = checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS)
                    == PackageManager.PERMISSION_GRANTED;
            if (!granted && !notificationsPromptShown) {
                notificationsPromptShown = true;
                requestPermissions(
                        new String[]{Manifest.permission.POST_NOTIFICATIONS},
                        1001);
            }
        }
        ReminderSync.scheduleAll(this);
    }

    /** True while a navigateTo() commit is in flight; guards re-entrant calls. */
    private boolean navigating;
    /** A navigation requested mid-commit is deferred and run right after. */
    private String pendingNavigate;

    /** Navigate to a module by key (home, notes, planner, ... , more). */
    public void navigateTo(String key) {
        navigateTo(key, true);
    }

    /**
     * @param blocking {@code false} for the very first navigation in
     *                 onCreate, when the fragment host is not yet attached and
     *                 a commit-now would throw on the back stack.
     */
    public void navigateTo(String key, boolean blocking) {
        if (navigating) {
            // A fragment's view/LiveData callback re-entered us from inside the
            // current commit. Defer rather than nest a second transaction on
            // the same back stack (which throws
            // "transaction is already being added to the back stack").
            pendingNavigate = key;
            return;
        }
        navigating = true;
        try {
            Fragment fragment = fragmentFor(key);
            boolean needsAdd = fragment.isDetached() || !fragment.isAdded();

            androidx.fragment.app.FragmentTransaction tx = fm.beginTransaction();
            for (Fragment f : fm.getFragments()) {
                if (f != null && f.isAdded() && f.isVisible()) {
                    tx.hide(f);
                }
            }
            if (needsAdd) {
                tx.add(R.id.fragment_container, fragment, key);
            }
            // No addToBackStack: modules are cached show/hide, not a stack.
            // Pushing each switch onto the back stack made a re-entrant
            // LiveData/refreshDock callback throw "transaction is already
            // being added to the back stack". Back handling is done manually
            // in onBackPressed() (routes to Home).
            tx.show(fragment);
            if (blocking) {
                tx.commitNowAllowingStateLoss();
            } else {
                // Deferred until the fragment manager is attached
                // (onPostCreate), where the transaction runs synchronously.
                tx.commit();
            }

            currentModuleKey = key;
            dock.select(key);
            animatePageTransition();
        } finally {
            navigating = false;
        }
        if (pendingNavigate != null) {
            String deferred = pendingNavigate;
            pendingNavigate = null;
            navigateTo(deferred);
        }
    }

    /** Spec page transition: 220ms fade + slight rise; honors the system
     *  "remove animations" accessibility setting. */
    private void animatePageTransition() {
        if (container == null) return;
        float animScale = Settings.Global.getFloat(
                getContentResolver(), Settings.Global.ANIMATOR_DURATION_SCALE, 1f);
        if (animScale == 0f) {
            container.animate().cancel();
            container.setAlpha(1f);
            container.setTranslationY(0f);
            return;
        }
        long duration = (long) (220 * animScale);
        container.setTranslationY(12f);
        container.setAlpha(0f);
        container.animate()
                .translationY(0f)
                .alpha(1f)
                .setDuration(duration)
                .setInterpolator(new DecelerateInterpolator())
                .setListener(null)
                .start();
    }

    private Fragment fragmentFor(String key) {
        Fragment existing = fragments.get(key);
        if (existing != null) {
            return existing;
        }
        Fragment f = createFragment(key);
        fragments.put(key, f);
        return f;
    }

    private Fragment createFragment(String key) {
        switch (key) {
            case "home": return new HomePage();
            case "notes": return new NotesPage();
            case "planner": return new PlannerPage();
            case "focus": return new FocusPage();
            case "budget": return new BudgetPage();
            case "grocery": return new GroceryPage();
            case "routines": return new RoutinesPage();
            case "occasions": return new OccasionsPage();
            case "calendar": return new CalendarPage();
            case "more": return new MorePage();
            case "settings": return new SettingsPage();
            default: return new HomePage();
        }
    }

    /**
     * Build the dock from persisted settings: fixed Home, the 4 customizable
     * slots, then fixed More. Called on config changes and after the dock is
     * edited.
     */
    public void refreshDock() {
        AppSettings s = ((AgamiApp) getApplication()).settings();
        List<String> slots = s.dockSlots();
        dock.build(
                new GlassBottomDock.DockItem("home", getString(R.string.nav_home),
                        R.drawable.dock_nav_home),
                dockItem(slotOr(slots, 0), true),
                dockItem(slotOr(slots, 1), true),
                dockItem(slotOr(slots, 2), true),
                dockItem(slotOr(slots, 3), true),
                new GlassBottomDock.DockItem("more", getString(R.string.nav_more),
                        R.drawable.dock_nav_more));
        String active = currentModule();
        dock.select(active != null ? active : "home");
    }

    private GlassBottomDock.DockItem dockItem(String key, boolean customizable) {
        return dockItem(key, labelFor(key), iconFor(key));
    }

    private GlassBottomDock.DockItem dockItem(String key, String label, int icon) {
        return new GlassBottomDock.DockItem(key, label, icon);
    }

    private String slotOr(List<String> slots, int i) {
        return i < slots.size() ? slots.get(i) : "home";
    }

    private String labelFor(String key) {
        switch (key) {
            case "notes": return getString(R.string.nav_notes);
            case "planner": return getString(R.string.nav_planner);
            case "focus": return getString(R.string.nav_focus);
            case "budget": return getString(R.string.nav_budget);
            case "grocery": return getString(R.string.nav_grocery);
            case "routines": return getString(R.string.nav_routines);
            case "occasions": return getString(R.string.nav_occasions);
            case "calendar": return getString(R.string.nav_calendar);
            default: return getString(R.string.nav_home);
        }
    }

    private int iconFor(String key) {
        switch (key) {
            case "notes": return R.drawable.dock_nav_notes;
            case "planner": return R.drawable.dock_nav_planner;
            case "focus": return R.drawable.dock_nav_focus;
            case "budget": return R.drawable.dock_nav_budget;
            case "grocery": return R.drawable.dock_nav_grocery;
            case "routines": return R.drawable.dock_nav_routines;
            case "occasions": return R.drawable.dock_nav_occasions;
            case "calendar": return R.drawable.dock_nav_calendar;
            case "home": return R.drawable.dock_nav_home;
            case "more": return R.drawable.dock_nav_more;
            default: return R.drawable.dock_nav_home;
        }
    }

    public String currentModule() {
        return currentModuleKey != null ? currentModuleKey : "home";
    }

    /** Called by fragments / the More page. */
    public void openModule(String key) {
        navigateTo(key);
    }

    @Override
    public void onPostCreate(Bundle savedInstanceState) {
        super.onPostCreate(savedInstanceState);
        refreshDock();
    }

    @Override
    public void onConfigurationChanged(@NonNull android.content.res.Configuration newConfig) {
        super.onConfigurationChanged(newConfig);
        applyTheme();
        refreshDock();
    }

    private void applyTheme() {
        AgamiApp app = (AgamiApp) getApplication();
        AppSettings s = app.settings();
        if (s.theme() == AppSettings.THEME_DARK) {
            AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_YES);
        } else if (s.theme() == AppSettings.THEME_LIGHT) {
            AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_NO);
        } else {
            AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM);
        }
    }

    @Override
    protected void onDestroy() {
        ((AgamiApp) getApplication()).untrack(this);
        super.onDestroy();
    }

    @Override
    public void onBackPressed() {
        String active = currentModule();
        if (!"home".equals(active) && !"more".equals(active)) {
            navigateTo("home");
        } else {
            super.onBackPressed();
        }
    }
}
