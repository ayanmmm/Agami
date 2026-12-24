package com.agami.dailyplanner.ui.settings;

import android.app.AlertDialog;
import android.content.Context;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.RadioGroup;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.Observer;

import com.agami.dailyplanner.AgamiApp;
import com.agami.dailyplanner.BuildConfig;
import com.agami.dailyplanner.R;
import com.agami.dailyplanner.data.AppSettings;
import com.agami.dailyplanner.data.entity.FocusSession;
import com.agami.dailyplanner.data.entity.GroceryItem;
import com.agami.dailyplanner.data.entity.Note;
import com.agami.dailyplanner.data.entity.Occasion;
import com.agami.dailyplanner.data.entity.Routine;
import com.agami.dailyplanner.data.entity.Task;
import com.agami.dailyplanner.data.entity.Transaction;
import com.agami.dailyplanner.ui.backup.BackupManager;
import com.agami.dailyplanner.ui.kit.AgamiFragment;
import com.agami.dailyplanner.ui.kit.Ui;
import com.agami.dailyplanner.ui.more.MorePage;

import com.google.android.material.materialswitch.MaterialSwitch;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * Settings: profile, appearance, navigation, notifications, regional, and
 * data sections. Every control persists its value; theme changes apply
 * across all activities via {@link AgamiApp#applyTheme()}, and "clear
 * module data" wipes one module's records through its owning DAO.
 */
public class SettingsPage extends AgamiFragment {

    private ActivityResultLauncher<String> exportLauncher;
    private ActivityResultLauncher<String[]> restoreLauncher;
    @Override
    public void onViewCreated(View view, Bundle saved) {
        super.onViewCreated(view, saved);
        exportLauncher = registerForActivityResult(
                new ActivityResultContracts.CreateDocument("application/json"), uri -> {
                    if (uri != null) {
                        exportBackup(uri);
                    }
                });
        restoreLauncher = registerForActivityResult(
                new ActivityResultContracts.OpenDocument(), uri -> {
                    if (uri == null) {
                        return;
                    }
                    confirmRestore(uri);
                });
        bindChrome(view);
        bindProfile(view);
        bindAppearance(view);
        bindNavigation(view);
        bindNotifications(view);
        bindRegional(view);
        bindBackup(view);
        bindData(view);
    }

    /** Header chrome: the round back button routes to Home (the same target
     *  the system back handler uses); the "Edit" pill shares the profile
     *  row's handler. */
    private void bindChrome(View view) {
        view.findViewById(R.id.set_back).setOnClickListener(v ->
                host().navigateTo("home"));
        final View profileRow = view.findViewById(R.id.set_profile_name);
        final View editPill = view.findViewById(R.id.set_profile_edit);
        editPill.setOnClickListener(v -> profileRow.performClick());
    }

    @Override
    public View onCreateView(LayoutInflater inf, ViewGroup p, Bundle s) {
        return inf.inflate(R.layout.page_settings, p, false);
    }

    // ------------------------------------------------------------------
    // Profile
    // ------------------------------------------------------------------

    private void bindProfile(View view) {
        AppSettings s = settings();
        final TextView value = view.findViewById(R.id.set_profile_name_value);
        value.setText(nameOrUnset(s.profileName()));
        paintInitial(view, s.profileName());

        view.findViewById(R.id.set_profile_name).setOnClickListener(v -> {
            EditText et = new EditText(requireContext());
            et.setHint("Preferred name");
            et.setText(s.profileName());
            et.setPadding(Ui.dp(requireContext(), 16), Ui.dp(requireContext(), 8),
                    Ui.dp(requireContext(), 16), Ui.dp(requireContext(), 8));
            final AlertDialog dialog = new AlertDialog.Builder(requireContext())
                    .setTitle("Preferred name")
                    .setView(et)
                    .setPositiveButton(R.string.action_save, null)
                    .setNegativeButton(R.string.action_cancel, null)
                    .create();
            dialog.setOnShowListener(d ->
                    dialog.getButton(AlertDialog.BUTTON_POSITIVE)
                            .setOnClickListener(b -> {
                                String name = et.getText().toString().trim();
                                s.setProfileName(name);
                                value.setText(nameOrUnset(name));
                                paintInitial(view, name);
                                dialog.dismiss();
                            }));
            dialog.show();
        });
    }

    private static String nameOrUnset(String name) {
        return name == null || name.isEmpty() ? "Not set" : name;
    }

    /** First letter of the profile name in the 48dp action avatar. */
    private void paintInitial(View view, String name) {
        TextView initial = view.findViewById(R.id.set_profile_initial);
        initial.setText(name == null || name.isEmpty() ? "?"
                : name.substring(0, 1).toUpperCase());
    }

    // ------------------------------------------------------------------
    // Appearance
    // ------------------------------------------------------------------

    private void bindAppearance(View view) {
        AppSettings s = settings();

        final RadioGroup group = view.findViewById(R.id.set_theme_group);
        checkThemeRadio(group, s.theme());

        group.setOnCheckedChangeListener((g, checkedId) -> {
            int t;
            if (checkedId == R.id.theme_light) {
                t = AppSettings.THEME_LIGHT;
            } else if (checkedId == R.id.theme_dark) {
                t = AppSettings.THEME_DARK;
            } else {
                t = AppSettings.THEME_SYSTEM;
            }
            if (t == s.theme()) {
                return; // no change
            }
            s.setTheme(t);
            AgamiApp.get().applyTheme();
        });

        // Stitch: a single "Liquid Glass Theme" switch mirrors the theme
        // (on = dark). Toggling it drives the hidden radio group so the
        // existing persistence + applyTheme path stays the single source.
        MaterialSwitch themeSwitch = view.findViewById(R.id.set_theme_switch);
        themeSwitch.setChecked(s.theme() == AppSettings.THEME_DARK);
        themeSwitch.setOnCheckedChangeListener((b, checked) -> {
            int t = checked ? AppSettings.THEME_DARK : AppSettings.THEME_LIGHT;
            if (t == s.theme()) {
                return;
            }
            s.setTheme(t);
            checkThemeRadio(group, t);
            AgamiApp.get().applyTheme();
        });

        final TextView handValue = view.findViewById(R.id.set_hand_value);
        handValue.setText(s.leftHanded() ? "Left-handed" : "Right-handed");
        view.findViewById(R.id.set_hand).setOnClickListener(v -> {
            boolean nowLeft = !s.leftHanded();
            s.setLeftHanded(nowLeft);
            handValue.setText(nowLeft ? "Left-handed" : "Right-handed");
        });

        MaterialSwitch anim = view.findViewById(R.id.set_reduced_animations);
        anim.setChecked(s.reducedAnimations());
        anim.setOnCheckedChangeListener((b, checked) ->
                s.setReducedAnimations(checked));
    }

    private void checkThemeRadio(RadioGroup group, int theme) {
        switch (theme) {
            case AppSettings.THEME_LIGHT:
                group.check(R.id.theme_light);
                break;
            case AppSettings.THEME_DARK:
                group.check(R.id.theme_dark);
                break;
            default:
                group.check(R.id.theme_system);
                break;
        }
    }

    // ------------------------------------------------------------------
    // Navigation
    // ------------------------------------------------------------------

    private void bindNavigation(View view) {
        AppSettings s = settings();
        final TextView dockValue = view.findViewById(R.id.set_edit_dock_value);
        dockValue.setText(slotsToLabel(s.dockSlots()));

        view.findViewById(R.id.set_edit_dock).setOnClickListener(v ->
                MorePage.showEditDockSheet(requireContext(), s, () -> {
                    host().refreshDock();
                    dockValue.setText(slotsToLabel(s.dockSlots()));
                }));

        view.findViewById(R.id.set_reset_nav).setOnClickListener(v -> {
            s.setDockSlots(Arrays.asList("notes", "planner", "focus", "budget"));
            host().refreshDock();
            dockValue.setText(slotsToLabel(s.dockSlots()));
        });
    }

    private static String slotsToLabel(List<String> slots) {
        StringBuilder sb = new StringBuilder();
        for (String slot : slots) {
            if (sb.length() > 0) {
                sb.append(" · ");
            }
            sb.append(labelForKey(slot));
        }
        return sb.toString();
    }

    private static String labelForKey(String key) {
        switch (key) {
            case "notes": return "Notes";
            case "planner": return "Planner";
            case "focus": return "Focus";
            case "budget": return "Budget";
            case "grocery": return "Grocery";
            case "routines": return "Routines";
            case "occasions": return "Occasions";
            case "calendar": return "Calendar";
            default: return key;
        }
    }

    // ------------------------------------------------------------------
    // Notifications: gate the ReminderSync categories; reschedule so the
    // change applies to today's alarms immediately.
    // ------------------------------------------------------------------

    private void bindNotifications(View view) {
        AppSettings s = settings();
        MaterialSwitch taskRoutine = view.findViewById(R.id.set_notify_reminders);
        taskRoutine.setChecked(s.notificationsEnabled(AppSettings.KEY_NOTIF_TASK_ROUTINE));
        taskRoutine.setOnCheckedChangeListener((b, checked) -> {
            s.setNotificationsEnabled(AppSettings.KEY_NOTIF_TASK_ROUTINE, checked);
            com.agami.dailyplanner.ui.notify.ReminderSync.scheduleAll(requireContext());
        });
        MaterialSwitch occasions = view.findViewById(R.id.set_notify_occasions);
        occasions.setChecked(s.notificationsEnabled(AppSettings.KEY_NOTIF_OCCASIONS));
        occasions.setOnCheckedChangeListener((b, checked) -> {
            s.setNotificationsEnabled(AppSettings.KEY_NOTIF_OCCASIONS, checked);
            com.agami.dailyplanner.ui.notify.ReminderSync.scheduleAll(requireContext());
        });
    }

    // ------------------------------------------------------------------
    // Regional
    // ------------------------------------------------------------------

    private void bindRegional(View view) {
        AppSettings s = settings();

        MaterialSwitch h24 = view.findViewById(R.id.set_24h);
        h24.setChecked(s.use24h());
        h24.setOnCheckedChangeListener((b, checked) -> s.setUse24h(checked));

        TextView weekLabel = view.findViewById(R.id.set_first_weekday_label);
        weekLabel.setText("First day of week: "
                + (s.firstWeekday() == 1 ? "Monday" : "Sunday"));
        MaterialSwitch week = view.findViewById(R.id.set_first_weekday);
        week.setChecked(s.firstWeekday() == 1);
        week.setOnCheckedChangeListener((b, checked) -> {
            int value = checked ? 1 : 7;
            s.setFirstWeekday(value);
            weekLabel.setText("First day of week: "
                    + (checked ? "Monday" : "Sunday"));
        });
    }

    // ------------------------------------------------------------------
    // Backup & Restore (SAF: no storage permissions needed)
    // ------------------------------------------------------------------

    private void bindBackup(View view) {
        ((TextView) view.findViewById(R.id.set_last_backup))
                .setText(BackupManager.lastBackupLabel(requireContext()));

        view.findViewById(R.id.set_export_backup).setOnClickListener(v -> {
            if (exportLauncher != null) {
                String stamp = new java.text.SimpleDateFormat("yyyyMMdd",
                        java.util.Locale.getDefault()).format(new java.util.Date());
                exportLauncher.launch("agami-backup-" + stamp + ".json");
            }
        });

        view.findViewById(R.id.set_restore_backup).setOnClickListener(v ->
                restoreLauncher.launch(new String[]{"application/json",
                        "application/octet-stream"}));
    }

    private void exportBackup(Uri uri) {
        Context ctx = requireContext();
        BackupManager.export(ctx, uri,
                () -> {
                    Toast.makeText(ctx, "Backup exported",
                            Toast.LENGTH_SHORT).show();
                    refreshLastBackup();
                },
                () -> Toast.makeText(ctx, "Backup failed",
                        Toast.LENGTH_SHORT).show());
    }

    private void confirmRestore(Uri uri) {
        Context ctx = requireContext();
        new AlertDialog.Builder(ctx)
                .setTitle("Restore backup")
                .setMessage("Replace all current data? Your notes, tasks, "
                        + "routines, occasions, budgets, and more will be "
                        + "overwritten by the backup file.")
                .setPositiveButton("Restore", (d, w) -> doRestore(uri))
                .setNegativeButton(R.string.action_cancel, null)
                .show();
    }

    private void doRestore(Uri uri) {
        Context ctx = requireContext();
        BackupManager.restore(ctx, uri,
                () -> {
                    Toast.makeText(ctx, "Backup restored",
                            Toast.LENGTH_SHORT).show();
                    refreshLastBackup();
                    host().refreshDock();
                    requireActivity().recreate();
                },
                () -> Toast.makeText(ctx, "Restore failed",
                        Toast.LENGTH_SHORT).show());
    }

    private void refreshLastBackup() {
        View v = getView();
        if (v == null) {
            return;
        }
        ((TextView) v.findViewById(R.id.set_last_backup))
                .setText(BackupManager.lastBackupLabel(requireContext()));
    }

    // ------------------------------------------------------------------
    // Data + About
    // ------------------------------------------------------------------

    private void bindData(View view) {
        Context ctx = requireContext();

        final String aboutText = ctx.getString(R.string.app_full_name)
                + " · v" + BuildConfig.VERSION_NAME;
        ((TextView) view.findViewById(R.id.set_about_value)).setText(aboutText);
        view.findViewById(R.id.set_about).setOnClickListener(v ->
                new AlertDialog.Builder(ctx)
                        .setTitle(R.string.app_name)
                        .setMessage(aboutText)
                        .setPositiveButton(android.R.string.ok, null)
                        .show());

        view.findViewById(R.id.set_clear_data).setOnClickListener(v ->
                clearModuleChooser(ctx));
    }

    /**
     * Pick a module and wipe its records. Only modules that expose a real
     * delete path are offered; the confirmation is destructive and
     * irreversible.
     */
    private void clearModuleChooser(Context ctx) {
        List<String> clearable = new ArrayList<>();
        for (String key : AppSettings.MODULE_KEYS) {
            if (settings().isModuleEnabled(key) && clearableModule(key) != null) {
                clearable.add(key);
            }
        }
        if (clearable.isEmpty()) {
            Toast.makeText(ctx, "No module data to clear",
                    Toast.LENGTH_SHORT).show();
            return;
        }
        String[] options = new String[clearable.size()];
        for (int i = 0; i < clearable.size(); i++) {
            options[i] = MorePage.dockLabelPublic(ctx, clearable.get(i));
        }
        new AlertDialog.Builder(ctx)
                .setTitle("Clear module data")
                .setItems(options, (d, which) ->
                        confirmAndClear(ctx, clearable.get(which)))
                .setNegativeButton(R.string.action_cancel, null)
                .show();
    }

    private void confirmAndClear(Context ctx, String key) {
        final Runnable clear = clearableModule(key);
        if (clear == null) {
            return;
        }
        String label = MorePage.dockLabelPublic(ctx, key);
        new AlertDialog.Builder(ctx)
                .setTitle("Clear " + label + " data?")
                .setMessage("All " + label.toLowerCase()
                        + " records will be permanently deleted.")
                .setPositiveButton(R.string.action_delete, (d, w) -> {
                    clear.run();
                    Toast.makeText(ctx, "Module data cleared",
                            Toast.LENGTH_SHORT).show();
                })
                .setNegativeButton(R.string.action_cancel, null)
                .show();
    }

    /**
     * The record-wipe for a module, or null when no clear path exists.
     * Budget categories and month plans have no delete DAO, so budget
     * clearing wipes only its transactions.
     */
    private Runnable clearableModule(String key) {
        switch (key) {
            case "planner":
                return () -> {
                    for (Task t : queryNow(db().taskDao().allTasks())) {
                        db().taskDao().clearOccurrences(t.id);
                        db().taskDao().clearSubtasks(t.id);
                        db().taskDao().deleteTask(t);
                    }
                };
            case "notes":
                return () -> {
                    for (Note n : queryNow(db().noteDao().visibleNotes())) {
                        db().noteDao().purgeNote(n.id);
                    }
                    for (Note n : queryNow(db().noteDao().trashedNotes())) {
                        db().noteDao().purgeNote(n.id);
                    }
                };
            case "routines":
                return () -> {
                    for (Routine r : queryNow(db().routineDao().allRoutines())) {
                        db().routineDao().clearOccurrences(r.id);
                        db().routineDao().deleteRoutineById(r.id);
                    }
                };
            case "occasions":
                return () -> {
                    for (Occasion o : db().occasionDao().activeOccasionsSync()) {
                        db().occasionDao().clearGifts(o.id);
                        db().occasionDao().deleteOccasionById(o.id);
                    }
                };
            case "grocery":
                return () -> {
                    for (GroceryItem item : queryNow(db().groceryDao().items())) {
                        db().groceryDao().deletePurchasesForItem(item.id);
                    }
                };
            case "focus":
                return () -> {
                    for (FocusSession fs : queryNow(db().focusDao().allSessions())) {
                        db().focusDao().deleteSession(fs.id);
                    }
                };
            case "budget":
                return () -> {
                    for (Transaction tx :
                            queryNow(db().budgetDao()
                                    .transactionsIn(0, Long.MAX_VALUE / 2))) {
                        db().budgetDao().deleteTransaction(tx);
                    }
                };
            // "calendar" holds no records of its own; returning null keeps
            // it out of the chooser so it is never offered as a clear target.
            default:
                return null;
        }
    }

    /**
     * {@code LiveData.getValue()} stays null until the query has executed at
     * least once (e.g. the fragment has never been resumed). This forces an
     * immediate main-thread query and detaches when done — safe here because
     * the app runs {@code allowMainThreadQueries()}.
     */
    private static <T> List<T> queryNow(LiveData<List<T>> live) {
        List<T> value = live.getValue();
        if (value != null) {
            return value;
        }
        // First emission: run the query on the main thread (allowed by design).
        // A single shared observer so add/remove pair correctly.
        final Observer<List<T>> probe = v -> { };
        live.observeForever(probe);
        live.removeObserver(probe);
        value = live.getValue();
        return value != null ? value : java.util.Collections.emptyList();
    }
}
