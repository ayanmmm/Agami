package com.agami.dailyplanner.ui.notify;

import android.app.AlarmManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.os.Handler;
import android.os.Looper;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.Observer;

import com.agami.dailyplanner.AgamiApp;
import com.agami.dailyplanner.data.AgamiDatabase;
import com.agami.dailyplanner.data.AppSettings;
import com.agami.dailyplanner.data.OccasionMath;
import com.agami.dailyplanner.data.Recurrence;
import com.agami.dailyplanner.data.entity.Note;
import com.agami.dailyplanner.data.entity.Occasion;
import com.agami.dailyplanner.data.entity.Routine;
import com.agami.dailyplanner.data.entity.RoutineOccurrence;
import com.agami.dailyplanner.data.entity.Task;
import com.agami.dailyplanner.data.entity.TaskOccurrence;

import org.json.JSONArray;

import java.time.LocalDate;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Collections;
import java.util.List;
import java.util.Locale;

/**
 * Recomputes and re-schedules the full set of "today" reminders into
 * {@link AlarmManager} via {@code setAndAllowWhileIdle} (inexact, so no
 * exact-alarm permission prompt is needed). Call it on app resume and after
 * boot; it is idempotent — previously-scheduled alarms for today are cancelled
 * first, then the new set is written.
 *
 * <p>Reminder set =
 * <ul>
 *   <li>due tasks: one-time tasks due today (at their due time), and
 *       recurring tasks whose series occurs today (at the time-of-day of
 *       their due time, or immediately when no time is set);</li>
 *   <li>routines due today (daily/weekly/monthly/custom, mirroring the
 *       Routines page), one alarm per entry of {@code reminderTimesJson};</li>
 *   <li>occasions whose next occurrence (per {@link OccasionMath}) is within
 *       2 days.</li>
 * </ul>
 *
 * <p>Stable request-code scheme (one {@link PendingIntent} per alarm, all
 * carrying type/id/title/time extras to {@link ReminderReceiver}):
 * <pre>
 *   tasks      100000 + index   (0..499)
 *   routines   200000 + index   (0..499)
 *   occasions  300000 + index   (0..499)
 * </pre>
 * The whole reserved range is cancelled on every schedule, so old codes never
 * linger.
 */
public final class ReminderSync {

    public static final int BASE_TASK = 100_000;
    public static final int BASE_ROUTINE = 200_000;
    public static final int BASE_OCCASION = 300_000;
    public static final int BASE_NOTE = 400_000;

    /** Reserved request-codes per category; the full range is cancelled first. */
    private static final int CODE_SPAN = 500;

    private ReminderSync() {
    }

    /**
     * Cancel today's alarms and schedule the fresh reminder set. May be called
     * from any thread; it hops to the main thread when needed (the task list
     * is read through a {@link LiveData} stream, which requires a main-thread
     * query under {@code allowMainThreadQueries()}).
     */
    public static void scheduleAll(Context context) {
        if (AgamiApp.get() == null || AgamiApp.get().db() == null) {
            return;
        }
        if (Looper.myLooper() != Looper.getMainLooper()) {
            Context appContext = context.getApplicationContext();
            new Handler(Looper.getMainLooper()).post(() -> scheduleAll(appContext));
            return;
        }
        Context appContext = context.getApplicationContext();
        AgamiDatabase db = AgamiApp.get().db();
        AppSettings settings = AgamiApp.get().settings();
        boolean taskRoutineOn = settings.notificationsEnabled(
                AppSettings.KEY_NOTIF_TASK_ROUTINE);
        boolean occasionOn = settings.notificationsEnabled(
                AppSettings.KEY_NOTIF_OCCASIONS);

        long today = LocalDate.now().toEpochDay();
        long nowMs = System.currentTimeMillis();
        long midnight = midnightOf(today);

        List<Reminder> reminders = new ArrayList<>();

        // ---- Tasks due / recurring today ----
        int taskIdx = 0;
        if (taskRoutineOn) {
        for (Task t : listNow(db.taskDao().allTasks())) {
            if (t.archived || taskIdx >= CODE_SPAN) {
                continue;
            }
            long fireAt;
            String detail;
            if (t.repeats != 0) {
                LocalDate ld = LocalDate.ofEpochDay(today);
                if (!Recurrence.occursOn(t, today, ld.getDayOfMonth(),
                        ld.getMonthValue(), Recurrence.dowOf(today))) {
                    continue;
                }
                TaskOccurrence occ = db.taskDao().occurrence(t.id, today);
                if (occ != null && occ.completed) {
                    continue; // already done today
                }
                fireAt = t.dueEpochMs != 0
                        ? midnight + timeOfDayMillis(t.dueEpochMs)
                        : nowMs; // no time set: remind immediately
                detail = "Recurring task due";
            } else {
                if (t.dueEpochMs == 0 || t.status == Task.STATUS_COMPLETED) {
                    continue;
                }
                if (Recurrence.epochDayOf(t.dueEpochMs) != today) {
                    continue;
                }
                fireAt = t.dueEpochMs;
                detail = "Task due";
            }
            if (fireAt < nowMs) {
                continue; // already past today — nothing to fire
            }
            reminders.add(new Reminder(BASE_TASK + taskIdx++, fireAt,
                    ReminderReceiver.TYPE_TASK, t.id, t.title, detail));
        }
        }

        // ---- Explicit task & note reminders (Task.reminderEpochMs /
        //      Note.reminderEpochMs) — the user-picked "Reminder" field that
        //      the UI has always saved but the engine never scheduled. ----
        if (taskRoutineOn) {
            for (Task t : listNow(db.taskDao().allTasks())) {
                if (t.archived || t.reminderEpochMs == 0 || t.reminderEpochMs < nowMs
                        || taskIdx >= CODE_SPAN) {
                    continue;
                }
                reminders.add(new Reminder(BASE_TASK + taskIdx++, t.reminderEpochMs,
                        ReminderReceiver.TYPE_TASK, t.id, t.title, "Task reminder"));
            }
            int noteIdx = 0;
            for (Note n : visibleNotesSync(db)) {
                if (n.reminderEpochMs == 0 || n.reminderEpochMs < nowMs
                        || noteIdx >= CODE_SPAN) {
                    continue;
                }
                String title = n.title.isEmpty() ? "Note reminder" : n.title;
                reminders.add(new Reminder(BASE_NOTE + noteIdx++,
                        n.reminderEpochMs, ReminderReceiver.TYPE_NOTE, n.id,
                        title, "Note reminder"));
            }
        }

        // ---- Routines due today, one alarm per reminder time ----
        if (taskRoutineOn) {
        int routineIdx = 0;
        for (Routine r : db.routineDao().activeRoutinesSync()) {
            if (r.paused || routineIdx >= CODE_SPAN || !routineDueToday(r, today)) {
                continue;
            }
            String label = r.type == Routine.TYPE_MEDICINE && !r.medicineName.isEmpty()
                    ? r.medicineName : r.name;
            String kind = r.type == Routine.TYPE_MEDICINE ? "Medicine" : "Habit";
            for (int tod : parseTimes(r.reminderTimesJson)) {
                if (routineIdx >= CODE_SPAN) {
                    break;
                }
                RoutineOccurrence ex = db.routineDao().occurrenceSync(r.id, today, tod);
                if (ex != null && ex.status == RoutineOccurrence.STATUS_COMPLETED) {
                    continue; // this slot already done today
                }
                long fireAt = midnight + tod * 60_000L;
                if (fireAt < nowMs) {
                    continue; // that time has passed today
                }
                String timeText = String.format(Locale.getDefault(),
                        "%02d:%02d", tod / 60, tod % 60);
                reminders.add(new Reminder(BASE_ROUTINE + routineIdx++, fireAt,
                        ReminderReceiver.TYPE_ROUTINE, r.id, label,
                        kind + " reminder at " + timeText));
            }
        }
        }

        // ---- Occasions with the next occurrence within 2 days ----
        int occasionIdx = 0;
        LocalDate todayLd = LocalDate.now();
        if (occasionOn) {
        for (Occasion o : db.occasionDao().activeOccasionsSync()) {
            if (occasionIdx >= CODE_SPAN) {
                continue;
            }
            long days = OccasionMath.daysRemaining(o, todayLd);
            if (days > 2) {
                continue;
            }
            long fireAt = Math.max(midnight + 9 * 3_600_000L, nowMs);
            String title = days == 0 ? o.name + " is today"
                    : o.name + " is in " + days + " days";
            reminders.add(new Reminder(BASE_OCCASION + occasionIdx++, fireAt,
                    ReminderReceiver.TYPE_OCCASION, o.id, title, "Occasion"));
        }
        }

        AlarmManager am = (AlarmManager) appContext.getSystemService(Context.ALARM_SERVICE);
        if (am == null) {
            return;
        }
        cancelRange(am, appContext, BASE_TASK, CODE_SPAN);
        cancelRange(am, appContext, BASE_ROUTINE, CODE_SPAN);
        cancelRange(am, appContext, BASE_NOTE, CODE_SPAN);
        cancelRange(am, appContext, BASE_OCCASION, CODE_SPAN);

        for (Reminder r : reminders) {
            Intent intent = new Intent(appContext, ReminderReceiver.class);
            intent.putExtra(ReminderReceiver.EXTRA_TYPE, r.type);
            intent.putExtra(ReminderReceiver.EXTRA_ID, r.id);
            intent.putExtra(ReminderReceiver.EXTRA_TITLE, r.title);
            intent.putExtra(ReminderReceiver.EXTRA_DETAIL, r.detail);
            intent.putExtra(ReminderReceiver.EXTRA_CODE, r.code);
            PendingIntent pi = PendingIntent.getBroadcast(appContext, r.code, intent,
                    PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
            am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, r.fireAt, pi);
        }
    }

    /** Cancel everything in [base, base+span). No-creates when nothing is set. */
    private static void cancelRange(AlarmManager am, Context ctx, int base, int span) {
        for (int i = 0; i < span; i++) {
            Intent intent = new Intent(ctx, ReminderReceiver.class);
            PendingIntent pi = PendingIntent.getBroadcast(ctx, base + i, intent,
                    PendingIntent.FLAG_NO_CREATE | PendingIntent.FLAG_IMMUTABLE);
            if (pi != null) {
                am.cancel(pi);
            }
        }
    }

    // ------------------------------------------------------------------
    // Helpers
    // ------------------------------------------------------------------

    /**
     * Mirror of the Routines page's "due today" rule: start/end date window
     * plus the repeat mode (daily / weekday mask / monthly / custom interval).
     */
    private static boolean routineDueToday(Routine r, long epochDay) {
        if (r.startDateEpochDay > 0 && epochDay < r.startDateEpochDay) {
            return false;
        }
        if (r.endDateEpochDay > 0 && epochDay > r.endDateEpochDay) {
            return false;
        }
        switch (r.repeatMode) {
            case Routine.REP_DAILY:
                return true;
            case Routine.REP_WEEKLY:
            case Routine.REP_WEEKDAYS: {
                int dow = Recurrence.dowOf(epochDay); // 0=Sun..6=Sat
                int monIndex = (dow == 0) ? 6 : dow - 1;
                return (r.weekdays & (1 << monIndex)) != 0;
            }
            case Routine.REP_MONTHLY:
                return LocalDate.ofEpochDay(epochDay).getDayOfMonth() == r.monthlyDay;
            case Routine.REP_CUSTOM: {
                int interval = Math.max(1, r.intervalDays);
                // Mirror RoutinesPage: without a start date, anchor to the
                // local day the routine was created. Anchoring to today made
                // every day "due" and fired daily reminders.
                long base = r.startDateEpochDay > 0 ? r.startDateEpochDay
                        : LocalDate.ofInstant(
                                java.time.Instant.ofEpochMilli(r.createdAt),
                                ZoneId.systemDefault()).toEpochDay();
                return base > 0 && (epochDay - base) % interval == 0;
            }
            default:
                return false;
        }
    }

    /** Parse {@code reminderTimesJson} ("[540,1020]") to minutes-of-day. */
    private static List<Integer> parseTimes(String json) {
        List<Integer> out = new ArrayList<>();
        try {
            JSONArray arr = new JSONArray(json == null ? "[]" : json);
            for (int i = 0; i < arr.length(); i++) {
                out.add(arr.getInt(i));
            }
        } catch (Exception ignored) {
        }
        return out;
    }

    private static long midnightOf(long epochDay) {
        return LocalDate.ofEpochDay(epochDay)
                .atStartOfDay(ZoneId.systemDefault())
                .toInstant().toEpochMilli();
    }

    /** Seconds-of-day component of an epoch-milli timestamp, in millis. */
    private static long timeOfDayMillis(long epochMs) {
        Calendar c = Calendar.getInstance();
        c.setTimeInMillis(epochMs);
        return c.get(Calendar.HOUR_OF_DAY) * 3_600_000L
                + c.get(Calendar.MINUTE) * 60_000L
                + c.get(Calendar.SECOND) * 1_000L;
    }

    /** Non-archived, non-trashed notes read on the main thread. */
    private static List<Note> visibleNotesSync(AgamiDatabase db) {
        List<Note> rows = db.noteDao().visibleNotesSync();
        return rows != null ? rows : Collections.emptyList();
    }

    /**
     * Force an immediate main-thread value out of a {@link LiveData} Room
     * stream (the app allows main-thread queries by design). Must be called
     * on the main thread.
     */
    private static <T> List<T> listNow(LiveData<List<T>> live) {
        List<T> value = live.getValue();
        if (value != null) {
            return value;
        }
        final Observer<List<T>> probe = v -> {
        };
        live.observeForever(probe);
        live.removeObserver(probe);
        value = live.getValue();
        return value != null ? value : Collections.emptyList();
    }

    /** One alarm to schedule: stable code + fire time + receiver extras. */
    private static final class Reminder {
        final int code;
        final long fireAt;
        final int type;
        final long id;
        final String title;
        final String detail;

        Reminder(int code, long fireAt, int type, long id, String title, String detail) {
            this.code = code;
            this.fireAt = fireAt;
            this.type = type;
            this.id = id;
            this.title = title;
            this.detail = detail;
        }
    }
}
