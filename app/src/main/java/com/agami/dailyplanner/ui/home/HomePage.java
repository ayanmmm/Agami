package com.agami.dailyplanner.ui.home;

import android.content.Context;
import android.graphics.Typeface;
import android.os.Bundle;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.core.content.ContextCompat;
import androidx.lifecycle.Observer;

import com.agami.dailyplanner.R;
import com.agami.dailyplanner.data.OccasionMath;
import com.agami.dailyplanner.data.Recurrence;
import com.agami.dailyplanner.data.entity.Occasion;
import com.agami.dailyplanner.data.entity.Routine;
import com.agami.dailyplanner.data.entity.RoutineOccurrence;
import com.agami.dailyplanner.data.entity.Task;
import com.agami.dailyplanner.data.entity.TaskOccurrence;
import com.agami.dailyplanner.ui.kit.AgamiFragment;
import com.agami.dailyplanner.ui.kit.QuickAdd;
import com.agami.dailyplanner.ui.kit.Ui;

import com.google.android.material.bottomsheet.BottomSheetDialog;
import com.google.android.material.floatingactionbutton.FloatingActionButton;
import com.google.android.material.materialswitch.MaterialSwitch;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Collections;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.time.LocalDate;
import java.time.ZoneId;

/**
 * The dashboard: greeting card, Today's Tasks, Routines, and Upcoming
 * Occasions widgets, plus a terracotta Quick-Add FAB. Every list is driven
 * from the database, so each row is a real record.
 */
public class HomePage extends AgamiFragment {

    private static final int MAX_TASK_ROWS = 5;
    private static final int MAX_ROUTINE_ROWS = 5;
    private static final int MAX_OCCASION_ROWS = 3;

    private long todayEpochDay;

    private FrameLayout tasksWidget;
    private FrameLayout routinesWidget;
    private FrameLayout occasionsWidget;

    @Override
    public View onCreateView(LayoutInflater inf, ViewGroup p, Bundle s) {
        View root = inf.inflate(R.layout.page_home, p, false);
        todayEpochDay = Recurrence.epochDayOf(System.currentTimeMillis());

        root.findViewById(R.id.home_calendar).setOnClickListener(v -> go("calendar"));
        root.findViewById(R.id.home_settings).setOnClickListener(v -> goToSettings());
        return root;
    }

    @Override
    public void onViewCreated(View view, Bundle saved) {
        super.onViewCreated(view, saved);
        View root = getView();
        if (root == null) {
            return;
        }

        bindGreeting(root);

        tasksWidget = root.findViewById(R.id.widget_tasks);
        routinesWidget = root.findViewById(R.id.widget_routines);
        occasionsWidget = root.findViewById(R.id.widget_occasions);

        Observer<List<Task>> taskObs = tasks -> renderTasks(tasks);
        observe(db().taskDao().activeTasks(), taskObs);

        Observer<List<RoutineOccurrence>> routineObs = occurrences -> renderRoutines(occurrences);
        observe(db().routineDao().occurrencesForDay(todayEpochDay), routineObs);

        Observer<List<Occasion>> occasionObs = occasions -> renderOccasions(occasions);
        observe(db().occasionDao().activeOccasions(), occasionObs);

        setupFab(root);
    }

    // ------------------------------------------------------------------
    // Greeting card
    // ------------------------------------------------------------------

    private void bindGreeting(View root) {
        Context ctx = requireContext();
        Calendar now = Calendar.getInstance();
        SimpleDateFormat dateFmt = new SimpleDateFormat("EEEE, d MMMM", Locale.getDefault());
        ((TextView) root.findViewById(R.id.greeting_date))
                .setText(dateFmt.format(now.getTime()));

        int hour = now.get(Calendar.HOUR_OF_DAY);
        int greetingRes;
        if (hour < 12) {
            greetingRes = R.string.greeting_morning;
        } else if (hour < 16) {
            greetingRes = R.string.greeting_afternoon;
        } else if (hour < 20) {
            greetingRes = R.string.greeting_evening;
        } else {
            greetingRes = R.string.greeting_night;
        }

        StringBuilder main = new StringBuilder(ctx.getString(greetingRes));
        String name = settings().profileName();
        if (name != null && !name.trim().isEmpty()) {
            main.append(", ").append(name.trim());
        }
        ((TextView) root.findViewById(R.id.greeting_main)).setText(main.toString());

        ((TextView) root.findViewById(R.id.greeting_sub))
                .setText("Focus on what matters today");
    }

    // ------------------------------------------------------------------
    // Today's Tasks widget
    // ------------------------------------------------------------------

    private void renderTasks(List<Task> all) {
        Context ctx = requireContext();

        List<Task> due = new ArrayList<>();
        int completed = 0;
        for (Task t : all) {
            if (t.archived || !isDueTodayOrOverdue(t)) {
                continue;
            }
            due.add(t);
            if (isTaskDoneToday(t)) {
                completed++;
            }
        }
        due.sort((a, b) -> {
            boolean da = isTaskDoneToday(a);
            boolean db2 = isTaskDoneToday(b);
            if (da != db2) {
                return da ? 1 : -1; // incomplete first
            }
            int c = Integer.compare(a.priorityQuadrant, b.priorityQuadrant);
            if (c != 0) {
                return c;
            }
            return Long.compare(a.dueEpochMs, b.dueEpochMs);
        });

        Widget w = buildWidget(
                "Today's tasks",
                due.isEmpty() ? null : completed + " of " + due.size() + " done",
                () -> go("planner"));

        if (due.isEmpty()) {
            w.body.addView(plainEmptyRow(all.isEmpty()
                    ? "Nothing scheduled yet." : "Nothing due today.",
                    "Add task", () -> go("planner")));
        } else {
            for (int i = 0; i < due.size() && i < MAX_TASK_ROWS; i++) {
                w.body.addView(taskRow(due.get(i)));
            }
            if (due.size() > MAX_TASK_ROWS) {
                w.body.addView(actionRow("View all " + due.size() + " tasks",
                        () -> go("planner")));
            }
            w.body.addView(actionRow("Add task", () -> go("planner")));
        }

        tasksWidget.removeAllViews();
        tasksWidget.addView(w.card, new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.WRAP_CONTENT));
    }

    /** Due today, or due earlier and incomplete (overdue). */
    private boolean isDueTodayOrOverdue(Task t) {
        if (t.dueEpochMs == 0) {
            return false;
        }
        long dueDay = Recurrence.epochDayOf(t.dueEpochMs);
        if (dueDay == todayEpochDay) {
            return true;
        }
        if (dueDay < todayEpochDay) {
            if (t.repeats != 0) {
                LocalDate ld = LocalDate.ofEpochDay(todayEpochDay);
                return Recurrence.occursOn(t, todayEpochDay,
                        ld.getDayOfMonth(), ld.getMonthValue(),
                        Recurrence.dowOf(todayEpochDay));
            }
            return t.status != Task.STATUS_COMPLETED;
        }
        return false;
    }

    private boolean isTaskDoneToday(Task t) {
        if (t.repeats != 0) {
            TaskOccurrence occ = db().taskDao().occurrence(t.id, todayEpochDay);
            return occ != null && occ.completed;
        }
        return t.status == Task.STATUS_COMPLETED;
    }

    private View taskRow(Task t) {
        Context ctx = requireContext();
        View row = Ui.inflate(ctx, R.layout.item_home_task);

        View dot = row.findViewById(R.id.task_quadrant);
        android.graphics.drawable.GradientDrawable dotBg =
                (android.graphics.drawable.GradientDrawable)
                        ContextCompat.getDrawable(ctx, R.drawable.stitch_quadrant_dot);
        dotBg.mutate();
        dotBg.setColor(ContextCompat.getColor(ctx, quadrantColor(t.priorityQuadrant)));
        dot.setBackground(dotBg);

        boolean done = isTaskDoneToday(t);
        TextView title = row.findViewById(R.id.task_title);
        title.setText(t.title);
        title.setTextColor(ContextCompat.getColor(ctx,
                done ? R.color.text_secondary : R.color.text_primary));

        ((TextView) row.findViewById(R.id.task_sub)).setText(taskSubText(t));

        MaterialSwitch sw = row.findViewById(R.id.task_done);
        sw.setChecked(done);
        row.setOnClickListener(v -> toggleTask(t));

        LinearLayout.LayoutParams lp =
                new LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT,
                        LinearLayout.LayoutParams.WRAP_CONTENT);
        lp.topMargin = Ui.dp(ctx, 8);
        row.setLayoutParams(lp);
        return row;
    }

    private String taskSubText(Task t) {
        StringBuilder sb = new StringBuilder();
        if (t.dueEpochMs != 0) {
            boolean overdue =
                    Recurrence.epochDayOf(t.dueEpochMs) < todayEpochDay
                            && !isTaskDoneToday(t);
            sb.append(overdue ? "Overdue · " : "Due ")
              .append(formatTime(t.dueEpochMs));
        } else {
            sb.append("No due time");
        }
        if (t.repeats != 0) {
            sb.append(" · ").append(repeatLabel(t.repeats));
        }
        return sb.toString();
    }

    private String repeatLabel(int repeats) {
        switch (repeats) {
            case Recurrence.REPS_DAILY: return "Daily";
            case Recurrence.REPS_WEEKLY: return "Weekly";
            case Recurrence.REPS_WEEKDAYS: return "Weekdays";
            case Recurrence.REPS_MONTHLY: return "Monthly";
            case Recurrence.REPS_YEARLY: return "Yearly";
            case Recurrence.REPS_CUSTOM_DAYS: return "Repeats";
            default: return "Repeats";
        }
    }

    private String formatTime(long ms) {
        SimpleDateFormat f = new SimpleDateFormat(
                settings().use24h() ? "HH:mm" : "h:mm a", Locale.getDefault());
        return f.format(new Date(ms));
    }

    /**
     * Toggle completion. Recurring tasks keep a per-occurrence record;
     * one-time tasks flip their status.
     */
    private void toggleTask(Task t) {
        boolean nowDone = !isTaskDoneToday(t);
        long at = nowDone ? System.currentTimeMillis() : 0;
        if (t.repeats != 0) {
            TaskOccurrence occ = db().taskDao().occurrence(t.id, todayEpochDay);
            if (occ == null) {
                TaskOccurrence created = new TaskOccurrence();
                created.taskId = t.id;
                created.occurrenceEpochDay = todayEpochDay;
                created.completed = nowDone;
                created.completedAt = at;
                db().taskDao().insertOccurrences(
                        Collections.singletonList(created));
            } else {
                db().taskDao().setOccurrenceCompleted(
                        t.id, todayEpochDay, nowDone, at);
            }
        } else {
            t.status = nowDone
                    ? Task.STATUS_COMPLETED
                    : Task.STATUS_NOT_STARTED;
            t.updatedAt = System.currentTimeMillis();
            db().taskDao().updateTask(t);
        }
    }

    private int quadrantColor(int q) {
        switch (q) {
            case 1: return R.color.q1_red;
            case 2: return R.color.q2_amber;
            case 3: return R.color.q3_green;
            default: return R.color.q4_blue;
        }
    }

    // ------------------------------------------------------------------
    // Routines widget
    // ------------------------------------------------------------------

    private void renderRoutines(List<RoutineOccurrence> occurrences) {
        Context ctx = requireContext();

        Map<Long, Routine> byId = new HashMap<>();
        List<RoutineOccurrence> visible = new ArrayList<>();
        int completed = 0;
        for (RoutineOccurrence o : occurrences) {
            Routine r = db().routineDao().routineByIdSync(o.routineId);
            if (r == null || r.archived || r.paused) {
                continue;
            }
            byId.putIfAbsent(o.routineId, r);
            visible.add(o);
            if (o.status == RoutineOccurrence.STATUS_COMPLETED) {
                completed++;
            }
        }

        Widget w = buildWidget(
                "Routines",
                visible.isEmpty() ? null : completed + " of " + visible.size() + " done",
                () -> go("routines"));

        if (visible.isEmpty()) {
            w.body.addView(plainEmptyRow(
                    "No routines scheduled today.",
                    "Add routine", () -> go("routines")));
        } else {
            int shown = 0;
            for (RoutineOccurrence o : visible) {
                if (shown < MAX_ROUTINE_ROWS) {
                    w.body.addView(routineRow(o, byId.get(o.routineId)));
                    shown++;
                }
            }
            if (visible.size() > MAX_ROUTINE_ROWS) {
                w.body.addView(actionRow(
                        "View all " + visible.size() + " routines",
                        () -> go("routines")));
            }
        }

        routinesWidget.removeAllViews();
        routinesWidget.addView(w.card, new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.WRAP_CONTENT));
    }

    private View routineRow(RoutineOccurrence occ, Routine r) {
        Context ctx = requireContext();
        View row = Ui.inflate(ctx, R.layout.item_home_routine);

        String name = r.name;
        if (r.type == Routine.TYPE_MEDICINE
                && r.dosage != null && !r.dosage.isEmpty()) {
            name += " " + r.dosage
                    + (r.dosageUnit != null && !r.dosageUnit.isEmpty()
                    ? " " + r.dosageUnit : "");
        }
        ((TextView) row.findViewById(R.id.routine_name)).setText(name);

        String sub = formatMinutes(occ.timeOfDayMinutes) + " · "
                + (r.type == Routine.TYPE_MEDICINE ? "Medicine" : "Habit");
        ((TextView) row.findViewById(R.id.routine_sub)).setText(sub);

        boolean done = occ.status == RoutineOccurrence.STATUS_COMPLETED;
        MaterialSwitch sw = row.findViewById(R.id.routine_done);
        sw.setChecked(done);
        row.setOnClickListener(v -> toggleRoutine(occ));

        LinearLayout.LayoutParams lp =
                new LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT,
                        LinearLayout.LayoutParams.WRAP_CONTENT);
        lp.topMargin = Ui.dp(ctx, 8);
        row.setLayoutParams(lp);
        return row;
    }

    private String formatMinutes(int minutes) {
        int h = minutes / 60;
        int m = minutes % 60;
        if (settings().use24h()) {
            return String.format(Locale.getDefault(), "%02d:%02d", h, m);
        }
        int hh = h % 12;
        if (hh == 0) {
            hh = 12;
        }
        String ap = h < 12 ? "AM" : "PM";
        return hh + ":" + String.format(Locale.getDefault(), "%02d", m) + " " + ap;
    }

    private void toggleRoutine(RoutineOccurrence occ) {
        int target = occ.status == RoutineOccurrence.STATUS_COMPLETED
                ? RoutineOccurrence.STATUS_PENDING
                : RoutineOccurrence.STATUS_COMPLETED;
        long at = target == RoutineOccurrence.STATUS_COMPLETED
                ? System.currentTimeMillis() : 0;
        db().routineDao().setOccurrenceStatus(
                occ.routineId, occ.epochDay, occ.timeOfDayMinutes, target, at);
        // The LiveData re-emits and re-renders this widget.
    }

    // ------------------------------------------------------------------
    // Upcoming Occasions widget
    // ------------------------------------------------------------------

    private void renderOccasions(List<Occasion> all) {
        Context ctx = requireContext();
        LocalDate today = LocalDate.now();
        int window = settings().occasionWindow();

        List<Occasion> upcoming = new ArrayList<>();
        for (Occasion o : all) {
            if (o.archived || !OccasionMath.isUpcoming(o, today, window)) {
                continue;
            }
            upcoming.add(o);
        }
        upcoming.sort((a, b) -> {
            int c = Long.compare(
                    OccasionMath.daysRemaining(a, today),
                    OccasionMath.daysRemaining(b, today));
            return c != 0 ? c : a.name.compareToIgnoreCase(b.name);
        });

        Widget w = buildWidget(
                "Upcoming",
                upcoming.isEmpty() ? null : upcoming.size() + " in " + window + " days",
                () -> go("occasions"));

        if (upcoming.isEmpty()) {
            w.body.addView(plainEmptyRow(
                    "No occasions in " + window + " days.",
                    "Add occasion", () -> go("occasions")));
        } else {
            for (int i = 0; i < upcoming.size() && i < MAX_OCCASION_ROWS; i++) {
                w.body.addView(occasionRow(upcoming.get(i), today));
            }
            if (upcoming.size() > MAX_OCCASION_ROWS) {
                w.body.addView(actionRow(
                        "View all " + upcoming.size() + " occasions",
                        () -> go("occasions")));
            }
        }

        occasionsWidget.removeAllViews();
        occasionsWidget.addView(w.card, new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.WRAP_CONTENT));
    }

    private View occasionRow(Occasion o, LocalDate today) {
        Context ctx = requireContext();
        View row = Ui.inflate(ctx, R.layout.item_home_occasion);

        ((TextView) row.findViewById(R.id.occasion_name)).setText(o.name);

        LocalDate next = OccasionMath.nextOccurrence(o, today);
        SimpleDateFormat f = new SimpleDateFormat(
                next.getYear() == today.getYear() ? "d MMM" : "d MMM yyyy",
                Locale.getDefault());
        String dateText = f.format(
                Date.from(next.atStartOfDay(ZoneId.systemDefault()).toInstant()));

        int age = OccasionMath.ageOrAnniversary(o, next);
        if (age >= 0
                && (o.type == Occasion.TYPE_BIRTHDAY
                || o.type == Occasion.TYPE_ANNIVERSARY)) {
            dateText += " · " + age + " yrs";
        }
        ((TextView) row.findViewById(R.id.occasion_sub)).setText(dateText);

        long days = OccasionMath.daysRemaining(o, today);
        ((TextView) row.findViewById(R.id.occasion_countdown))
                .setText(days == 0 ? "Today" : days + " days");

        LinearLayout.LayoutParams lp =
                new LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT,
                        LinearLayout.LayoutParams.WRAP_CONTENT);
        lp.topMargin = Ui.dp(ctx, 8);
        row.setLayoutParams(lp);
        return row;
    }

    // ------------------------------------------------------------------
    // Shared card / row builders
    // ------------------------------------------------------------------

    /** Spec P2.10: tappable text actions render as Text.Agami.Action
     *  (14sp / medium-500 / action colour). */
    private static void asAction(TextView t) {
        t.setTextSize(14f); // sp
        t.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
    }

    /** A glass widget: title + "All" header, optional summary, body rows. */
    private Widget buildWidget(String title, String summary, Runnable onAll) {
        Context ctx = requireContext();
        LinearLayout card = new LinearLayout(ctx);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setBackground(
                ContextCompat.getDrawable(ctx, R.drawable.glass_card));
        // Inner padding so the header ("All"), summary and rows keep a
        // comfortable margin from the card's rounded edges.
        card.setPadding(Ui.dp(ctx, 14), Ui.dp(ctx, 12), Ui.dp(ctx, 10), Ui.dp(ctx, 12));

        LinearLayout header = new LinearLayout(ctx);
        header.setOrientation(LinearLayout.HORIZONTAL);
        header.setGravity(Gravity.CENTER_VERTICAL);
        card.addView(header);

        TextView tv = new TextView(ctx);
        tv.setText(title);
        tv.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14);
        tv.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        tv.setTextColor(ContextCompat.getColor(ctx, R.color.text_primary));
        header.addView(tv, new LinearLayout.LayoutParams(
                0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));

        TextView allBtn = new TextView(ctx);
        allBtn.setText("All");
        allBtn.setTextColor(ContextCompat.getColor(ctx, R.color.action));
        allBtn.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13);
        allBtn.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        allBtn.setPadding(Ui.dp(ctx, 8), Ui.dp(ctx, 4), 0, Ui.dp(ctx, 4));
        allBtn.setOnClickListener(v -> onAll.run());
        header.addView(allBtn);

        if (summary != null) {
            TextView sum = new TextView(ctx);
            sum.setText(summary);
            sum.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12);
            sum.setTextColor(ContextCompat.getColor(ctx, R.color.text_secondary));
            sum.setPadding(0, Ui.dp(ctx, 4), 0, 0);
            card.addView(sum);
        }

        LinearLayout body = new LinearLayout(ctx);
        body.setOrientation(LinearLayout.VERTICAL);
        card.addView(body);
        return new Widget(card, body);
    }

    /** In-card empty row: a short message with a terracotta action link. */
    private View plainEmptyRow(String message, String actionLabel,
                               Runnable onAction) {
        Context ctx = requireContext();
        LinearLayout row = new LinearLayout(ctx);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setBackground(ContextCompat.getDrawable(ctx, R.drawable.chip_glass));
        row.setPadding(Ui.dp(ctx, 16), Ui.dp(ctx, 14), Ui.dp(ctx, 16), Ui.dp(ctx, 14));

        TextView msg = new TextView(ctx);
        msg.setText(message);
        msg.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13);
        msg.setTextColor(ContextCompat.getColor(ctx, R.color.text_secondary));
        row.addView(msg, new LinearLayout.LayoutParams(0,
                LinearLayout.LayoutParams.WRAP_CONTENT, 1f));

        TextView btn = new TextView(ctx);
        btn.setText(actionLabel);
        btn.setTextColor(ContextCompat.getColor(ctx, R.color.action));
        asAction(btn);
        LinearLayout.LayoutParams blp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT,
                LinearLayout.LayoutParams.WRAP_CONTENT);
        blp.leftMargin = Ui.dp(ctx, 16);
        blp.setMargins(Ui.dp(ctx, 16), 0, 0, 0);
        btn.setLayoutParams(blp);
        btn.setOnClickListener(v -> onAction.run());
        row.addView(btn);
        return row;
    }

    private View actionRow(String label, Runnable onAction) {
        Context ctx = requireContext();
        TextView row = new TextView(ctx);
        row.setText(label);
        row.setTextColor(ContextCompat.getColor(ctx, R.color.action));
        asAction(row);
        row.setPadding(0, Ui.dp(ctx, 10), 0, 0);
        row.setOnClickListener(v -> onAction.run());
        return row;
    }

    private static final class Widget {
        final LinearLayout card;
        final LinearLayout body;

        Widget(LinearLayout card, LinearLayout body) {
            this.card = card;
            this.body = body;
        }
    }

    // ------------------------------------------------------------------
    // Quick-Add FAB
    // ------------------------------------------------------------------

    private void setupFab(View root) {
        FloatingActionButton fab = root.findViewById(R.id.home_fab);
        FrameLayout.LayoutParams lp =
                (FrameLayout.LayoutParams) fab.getLayoutParams();
        // Right-handed keeps the FAB on the right (matches Home.png);
        // left-handed mirrors it to the left.
        int side = settings().leftHanded()
                ? Gravity.START
                : Gravity.END;
        lp.gravity = Gravity.BOTTOM | side;
        fab.setLayoutParams(lp);
        fab.setOnClickListener(v -> openQuickAdd());
    }

    private void openQuickAdd() {
        Context ctx = requireContext();
        QuickAdd.Item[] raw = QuickAdd.enabledItems(ctx);
        if (raw.length == 0) {
            return;
        }
        final BottomSheetDialog dialog = new BottomSheetDialog(ctx);
        QuickAdd.Item[] items = new QuickAdd.Item[raw.length];
        for (int i = 0; i < raw.length; i++) {
            final QuickAdd.Item src = raw[i];
            items[i] = new QuickAdd.Item(src.label, src.icon, src.moduleKey, () -> {
                dialog.dismiss();
                openCreateForm(ctx, src);
            });
        }
        dialog.setContentView(QuickAdd.sheet(ctx, dialog::dismiss, items));
        dialog.show();
    }

    /**
     * Open the selected module's creation form directly, in place of the home
     * page (no navigation away from home). Each save lands in the shared DB,
     * so the item appears in its module and on home's widgets as soon as the
     * form closes.
     */
    private void openCreateForm(Context ctx, QuickAdd.Item item) {
        switch (item.moduleKey) {
            case "planner":
                com.agami.dailyplanner.ui.planner.PlannerPage.quickCreate(ctx);
                break;
            case "notes":
                com.agami.dailyplanner.ui.notes.NotesPage.quickCreate(ctx);
                break;
            case "routines":
                com.agami.dailyplanner.ui.routines.RoutinesPage.quickCreate(
                        ctx, "Add Medicine".equals(item.label));
                break;
            case "occasions":
                com.agami.dailyplanner.ui.occasions.OccasionsPage.quickCreate(ctx);
                break;
            case "budget":
                com.agami.dailyplanner.ui.budget.BudgetPage.quickCreate(ctx);
                break;
            case "grocery":
                com.agami.dailyplanner.ui.grocery.GroceryPage.quickCreate(ctx);
                break;
            default:
                go(item.moduleKey);
                return;
        }
        // Reminders are only re-synced on activity resume; re-run the sync now
        // so a just-created reminder (e.g. a task time on home) is scheduled
        // even if the user stays on the home page.
        com.agami.dailyplanner.ui.notify.ReminderSync.scheduleAll(ctx);
    }
}
