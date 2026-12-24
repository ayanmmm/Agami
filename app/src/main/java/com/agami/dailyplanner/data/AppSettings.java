package com.agami.dailyplanner.data;

import android.content.Context;
import android.content.SharedPreferences;
import android.content.res.Configuration;

import com.agami.dailyplanner.data.dao.BudgetDao;
import com.agami.dailyplanner.data.entity.BudgetCategory;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * Central settings store (SharedPreferences) + first-run seeding of default
 * budget categories. Also holds the six-slot bottom-dock layout.
 */
public class AppSettings {

    public static final String PREFS = "agami_settings";

    public static final String KEY_THEME = "theme";
    public static final String KEY_HAND = "hand";
    public static final String KEY_REDUCE_ANIM = "reduce_animations";
    public static final String KEY_FIRST_RUN = "first_run_done";
    public static final String KEY_24H = "time_24h";
    public static final String KEY_FIRST_WEEKDAY = "first_weekday";
    public static final String KEY_OCCASION_WINDOW = "occasion_window_days";
    public static final String KEY_DOCK = "dock_slots";
    public static final String KEY_ENABLED = "modules_enabled";
    public static final String KEY_HOME_WIDGETS = "home_widgets";
    public static final String KEY_PROFILE_NAME = "profile_name";
    public static final String KEY_NOTIF_TASK_ROUTINE = "notif_task_routine";
    public static final String KEY_NOTIF_OCCASIONS = "notif_occasions";

    public static final int THEME_LIGHT = 0;
    public static final int THEME_DARK = 1;
    public static final int THEME_SYSTEM = 2;

    /** Canonical set of optional (customizable) module keys. */
    public static final String[] MODULE_KEYS = {
            "notes", "planner", "focus", "budget", "grocery", "routines", "occasions", "calendar"
    };

    private final Context appContext;
    private final SharedPreferences p;

    public AppSettings(Context ctx) {
        this.appContext = ctx.getApplicationContext();
        p = appContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
    }

    /**
     * Populate default budget categories exactly once. Runs on the main thread
     * (the app uses {@code allowMainThreadQueries()}); the seed is idempotent
     * and guarded by a flag.
     */
    public void ensureDefaults(AgamiDatabase db) {
        if (p.getBoolean(KEY_FIRST_RUN, false)) {
            return;
        }
        p.edit().putBoolean(KEY_FIRST_RUN, true).apply();
        BudgetDao dao = db.budgetDao();
        List<BudgetCategory> seeds = new ArrayList<>();
        int o = 0;
        for (String n : spendDefaults()) {
            BudgetCategory c = new BudgetCategory();
            c.name = n;
            c.kind = BudgetCategory.KIND_SPEND;
            c.order = o++;
            seeds.add(c);
        }
        o = 0;
        for (String n : savingsDefaults()) {
            BudgetCategory c = new BudgetCategory();
            c.name = n;
            c.kind = BudgetCategory.KIND_SAVINGS;
            c.order = o++;
            seeds.add(c);
        }
        o = 0;
        for (String n : incomeDefaults()) {
            BudgetCategory c = new BudgetCategory();
            c.name = n;
            c.kind = BudgetCategory.KIND_INCOME;
            c.order = o++;
            seeds.add(c);
        }
        dao.insertCategories(seeds);
    }

    public static String[] spendDefaults() {
        return new String[]{"Rent / Home Loan EMI", "Groceries", "Transport", "Utilities",
                "Phone and Internet", "Healthcare", "Insurance", "Education", "Shopping",
                "Dining", "Entertainment", "Travel", "Family", "Personal Care", "Other"};
    }

    public static String[] savingsDefaults() {
        return new String[]{"Emergency Fund", "Investments", "Retirement", "Goal-based Savings", "Other Savings"};
    }

    public static String[] incomeDefaults() {
        return new String[]{"Salary", "Business", "Freelance", "Bonus", "Other Income"};
    }

    // ---- Theme ----
    public int theme() {
        return p.getInt(KEY_THEME, THEME_SYSTEM);
    }

    public void setTheme(int t) {
        p.edit().putInt(KEY_THEME, t).apply();
    }

    /** Resolve the theme setting to a dark/light boolean. */
    public boolean darkMode() {
        int t = theme();
        if (t == THEME_DARK) {
            return true;
        }
        if (t == THEME_LIGHT) {
            return false;
        }
        int uiMode = appContext.getResources().getConfiguration().uiMode;
        return (uiMode & Configuration.UI_MODE_NIGHT_MASK) == Configuration.UI_MODE_NIGHT_YES;
    }

    // ---- Hand ----
    public boolean leftHanded() {
        return "left".equals(p.getString(KEY_HAND, "right"));
    }

    public void setLeftHanded(boolean left) {
        p.edit().putString(KEY_HAND, left ? "left" : "right").apply();
    }

    public boolean reducedAnimations() {
        return p.getBoolean(KEY_REDUCE_ANIM, false);
    }

    public void setReducedAnimations(boolean v) {
        p.edit().putBoolean(KEY_REDUCE_ANIM, v).apply();
    }

    public boolean use24h() {
        return p.getBoolean(KEY_24H, false);
    }

    public void setUse24h(boolean v) {
        p.edit().putBoolean(KEY_24H, v).apply();
    }

    public int firstWeekday() {
        return p.getInt(KEY_FIRST_WEEKDAY, 1); // Monday
    }

    public void setFirstWeekday(int v) {
        p.edit().putInt(KEY_FIRST_WEEKDAY, v).apply();
    }

    public int occasionWindow() {
        return p.getInt(KEY_OCCASION_WINDOW, 7);
    }

    public void setOccasionWindow(int v) {
        p.edit().putInt(KEY_OCCASION_WINDOW, v).apply();
    }

    public String profileName() {
        return p.getString(KEY_PROFILE_NAME, "");
    }

    public void setProfileName(String name) {
        p.edit().putString(KEY_PROFILE_NAME, name).apply();
    }

    // ---- Reminder notification gates (default on) ----
    public boolean notificationsEnabled(String key) {
        return p.getBoolean(key, true);
    }

    public void setNotificationsEnabled(String key, boolean enabled) {
        p.edit().putBoolean(key, enabled).apply();
    }

    // ---- Dock: 4 customizable slots; Home + More are fixed ----
    public List<String> dockSlots() {
        String raw = p.getString(KEY_DOCK, "notes,planner,focus,budget");
        List<String> slots = new ArrayList<>(Arrays.asList(raw.split(",")));
        if (slots.isEmpty()) {
            slots.addAll(Arrays.asList("notes", "planner", "focus", "budget"));
        }
        return slots;
    }

    public void setDockSlots(List<String> slots) {
        p.edit().putString(KEY_DOCK, String.join(",", slots)).apply();
    }

    public boolean isModuleEnabled(String key) {
        String raw = p.getString(KEY_ENABLED, String.join(",", MODULE_KEYS));
        List<String> enabled = Arrays.asList(raw.split(","));
        return enabled.contains(key);
    }

    public void setModuleEnabled(String key, boolean enabled) {
        List<String> on = new ArrayList<>(Arrays.asList(p.getString(KEY_ENABLED, String.join(",", MODULE_KEYS)).split(",")));
        boolean present = on.contains(key);
        if (enabled && !present) {
            on.add(key);
        } else if (!enabled && present) {
            on.remove(key);
        }
        p.edit().putString(KEY_ENABLED, String.join(",", on)).apply();
    }

    public List<String> enabledModules() {
        return new ArrayList<>(Arrays.asList(
                p.getString(KEY_ENABLED, String.join(",", MODULE_KEYS)).split(",")));
    }

    // ---- Home widget ordering ----
    public List<String> homeWidgets() {
        return new ArrayList<>(Arrays.asList(
                p.getString(KEY_HOME_WIDGETS, "tasks,routines,occasions").split(",")));
    }

    public void setHomeWidgets(List<String> order) {
        p.edit().putString(KEY_HOME_WIDGETS, String.join(",", order)).apply();
    }
}
