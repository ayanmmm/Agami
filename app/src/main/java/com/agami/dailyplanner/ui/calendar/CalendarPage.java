package com.agami.dailyplanner.ui.calendar;

import android.content.Context;
import android.graphics.Typeface;
import android.os.Bundle;
import android.view.Gravity;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;

import com.agami.dailyplanner.R;
import com.agami.dailyplanner.data.Recurrence;
import com.agami.dailyplanner.data.entity.Occasion;
import com.agami.dailyplanner.data.entity.Routine;
import com.agami.dailyplanner.data.entity.Task;
import com.agami.dailyplanner.data.entity.TaskOccurrence;
import com.agami.dailyplanner.ui.kit.AgamiFragment;
import com.agami.dailyplanner.ui.kit.Ui;

import java.time.LocalDate;
import java.time.ZonedDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Calendar module: a Monday-first month grid with prev/next navigation.
 * Each day shows dots for tasks due, routines due, and occasions falling on
 * that day; tapping a day opens a read-only detail card with quick jumps to
 * the Planner and Routines modules.
 */
public class CalendarPage extends AgamiFragment {

    private LinearLayout grid;
    private TextView monthLabel;
    private LinearLayout dayCard;
    private TextView dayTitle;
    private TextView dayEmpty;
    private LinearLayout dayItems;

    private int year;
    private int month; // 1..12
    private long selectedDay; // epoch day
    private boolean hasSelection;

    private final List<Task> tasks = new ArrayList<>();
    private final List<Routine> routines = new ArrayList<>();
    private final List<Occasion> occasions = new ArrayList<>();

    private final Map<Long, DayContent> cache = new HashMap<>();

    @Override
    public View onCreateView(@NonNull LayoutInflater inf, ViewGroup parent, Bundle s) {
        View root = inf.inflate(R.layout.calendar_page, parent, false);
        LocalDate now = ZonedDateTime.now().toLocalDate();
        year = now.getYear();
        month = now.getMonthValue();
        selectedDay = now.toEpochDay();
        hasSelection = true;

        grid = root.findViewById(R.id.calendar_grid);
        monthLabel = root.findViewById(R.id.calendar_month_label);
        dayCard = root.findViewById(R.id.calendar_day_card);
        dayTitle = root.findViewById(R.id.calendar_day_title);
        dayEmpty = root.findViewById(R.id.calendar_day_empty);
        dayItems = root.findViewById(R.id.calendar_day_items);
        root.findViewById(R.id.calendar_prev).setOnClickListener(v -> shiftMonth(-1));
        root.findViewById(R.id.calendar_next).setOnClickListener(v -> shiftMonth(1));
        root.findViewById(R.id.calendar_today).setOnClickListener(v -> jumpToday());
        root.findViewById(R.id.calendar_go_planner).setOnClickListener(v -> go("planner"));
        root.findViewById(R.id.calendar_go_routines).setOnClickListener(v -> go("routines"));

        db().taskDao().activeTasks().observe(getViewLifecycleOwner(), list -> {
            if (list != null) {
                tasks.clear();
                tasks.addAll(list);
            }
            renderMonth();
        });
        db().routineDao().activeRoutines().observe(getViewLifecycleOwner(), list -> {
            if (list != null) {
                routines.clear();
                routines.addAll(list);
            }
            renderMonth();
        });
        db().occasionDao().activeOccasions().observe(getViewLifecycleOwner(), list -> {
            if (list != null) {
                occasions.clear();
                occasions.addAll(list);
            }
            renderMonth();
        });

        renderMonth();
        return root;
    }

    private void shiftMonth(int delta) {
        int m = month + delta;
        if (m < 1) {
            m = 12;
            year--;
        } else if (m > 12) {
            m = 1;
            year++;
        }
        month = m;
        if (!selectedMonthContainsSelection()) {
            selectedDay = LocalDate.of(year, month, 1).toEpochDay();
        }
        hasSelection = true;
        renderMonth();
    }

    /** Jump the selector to the current month and today, per the "Today" pill. */
    private void jumpToday() {
        LocalDate now = ZonedDateTime.now().toLocalDate();
        year = now.getYear();
        month = now.getMonthValue();
        selectedDay = now.toEpochDay();
        hasSelection = true;
        renderMonth();
    }

    private boolean selectedMonthContainsSelection() {
        if (!hasSelection) {
            return false;
        }
        LocalDate d = LocalDate.ofEpochDay(selectedDay);
        return d.getYear() == year && d.getMonthValue() == month;
    }

    private void selectDay(long epochDay, boolean scroll) {
        selectedDay = epochDay;
        hasSelection = true;
        renderMonth();
        renderDetail();
    }

    // ---- Month grid ----

    private void renderMonth() {
        if (getView() == null) {
            return;
        }
        buildCache();
        monthLabel.setText(monthName(month) + " " + year);

        grid.removeAllViews();
        LocalDate first = LocalDate.of(year, month, 1);
        int daysInMonth = first.lengthOfMonth();
        int offset = first.getDayOfWeek().getValue() - 1; // Mon-first: 0..6

        int totalSlots = offset + daysInMonth;
        int rows = (totalSlots + 6) / 7;
        for (int r = 0; r < rows; r++) {
            LinearLayout row = new LinearLayout(requireContext());
            row.setOrientation(LinearLayout.HORIZONTAL);
            for (int c = 0; c < 7; c++) {
                int idx = r * 7 + c;
                View cell;
                if (idx < offset || idx >= totalSlots) {
                    cell = new View(requireContext());
                } else {
                    LocalDate date = first.plusDays(idx - offset);
                    cell = dayCell(date.toEpochDay(), date, cache.get(date.toEpochDay()));
                }
                LinearLayout.LayoutParams lp =
                        new LinearLayout.LayoutParams(0, Ui.dp(requireContext(), 48), 1f);
                row.addView(cell, lp);
            }
            grid.addView(row);
        }

        if (hasSelection && selectedMonthContainsSelection()) {
            renderDetail();
        } else {
            dayCard.setVisibility(View.GONE);
        }
    }

    private View dayCell(long ep, LocalDate date, DayContent content) {
        Context ctx = requireContext();
        boolean selected = hasSelection && selectedDay == ep;
        boolean isToday = ZonedDateTime.now().toLocalDate().toEpochDay() == ep;

        // Outer weighted cell: transparent, click target. Inner 40dp circle
        // (stitch round day cell) carries the number and occurrence dots.
        LinearLayout cell = new LinearLayout(ctx);
        cell.setOrientation(LinearLayout.VERTICAL);
        cell.setGravity(Gravity.CENTER);
        cell.setClickable(true);
        cell.setFocusable(true);

        LinearLayout disc = new LinearLayout(ctx);
        disc.setOrientation(LinearLayout.VERTICAL);
        disc.setGravity(Gravity.CENTER);
        int size = Ui.dp(ctx, 40);
        disc.setMinimumWidth(size);
        disc.setBackground(ContextCompat.getDrawable(ctx,
                (selected || isToday) ? R.drawable.stitch_day_circle : 0));
        cell.addView(disc);

        TextView num = new TextView(ctx);
        num.setText(String.valueOf(date.getDayOfMonth()));
        num.setTextSize(13);
        num.setTypeface(null, Typeface.NORMAL);
        num.setTextColor(ContextCompat.getColor(ctx,
                (selected || isToday) ? R.color.on_action : R.color.text_primary));
        num.setGravity(Gravity.CENTER);
        disc.addView(num);

        // dots: task / routine / occasion (4dp, existing colors)
        LinearLayout dots = new LinearLayout(ctx);
        dots.setOrientation(LinearLayout.HORIZONTAL);
        dots.setGravity(Gravity.CENTER);
        dots.setPadding(0, Ui.dp(ctx, 2), 0, 0);
        DayContent c = content != null ? content : new DayContent();
        addDot(dots, R.color.accent_blue, !c.tasks.isEmpty());
        addDot(dots, R.color.action, !c.routines.isEmpty());
        addDot(dots, R.color.accent_purple, !c.occasions.isEmpty());
        disc.addView(dots);

        cell.setOnClickListener(v -> selectDay(ep, true));
        return cell;
    }

    /** 4dp occurrence dot. */
    private void addDot(LinearLayout parent, int colorRes, boolean visible) {
        Context ctx = parent.getContext();
        View dot = new View(ctx);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                Ui.dp(ctx, 4), Ui.dp(ctx, 4));
        lp.setMargins(Ui.dp(ctx, 1), 0, Ui.dp(ctx, 1), 0);
        dot.setLayoutParams(lp);
        dot.setBackground(ContextCompat.getDrawable(ctx,
                R.drawable.stitch_dot_circle));
        dot.getBackground().setTint(ContextCompat.getColor(ctx, colorRes));
        dot.setVisibility(visible ? View.VISIBLE : View.INVISIBLE);
        parent.addView(dot);
    }

    private void buildCache() {
        cache.clear();
        LocalDate first = LocalDate.of(year, month, 1);
        int daysInMonth = first.lengthOfMonth();
        for (int d = 1; d <= daysInMonth; d++) {
            long ep = first.plusDays(d - 1).toEpochDay();
            cache.put(ep, dayContent(ep, d, month, Recurrence.dowOf(ep)));
        }
    }

    private DayContent dayContent(long ep, int monthDay, int m, int dow) {
        DayContent c = new DayContent();
        for (Task t : tasks) {
            if (t.archived) {
                continue;
            }
            if (t.repeats == Recurrence.REPS_NONE) {
                if (t.dueEpochMs > 0 && Recurrence.epochDayOf(t.dueEpochMs) == ep) {
                    c.tasks.add(t);
                }
            } else if (Recurrence.occursOn(t, ep, monthDay, m, dow)) {
                c.tasks.add(t);
            }
        }
        for (Routine r : routines) {
            if (!r.paused && !reminderTimes(r).isEmpty() && routineDueOn(r, ep)) {
                c.routines.add(r);
            }
        }
        for (Occasion o : occasions) {
            if (o.month == m && o.day == monthDay) {
                if (!o.annuallyRecurring && o.originalYear > 0 && o.originalYear != year) {
                    continue; // one-off in a different year
                }
                c.occasions.add(o);
            }
        }
        return c;
    }

    // ---- Detail card ----

    private void renderDetail() {
        if (getView() == null || !hasSelection) {
            return;
        }
        dayCard.setVisibility(View.VISIBLE);
        LocalDate date = LocalDate.ofEpochDay(selectedDay);
        dayTitle.setText(date.format(DateTimeFormatter.ofPattern("EEEE, d MMM yyyy")));

        DayContent c = cache.get(selectedDay) != null ? cache.get(selectedDay) : dayContent(
                selectedDay, date.getDayOfMonth(), date.getMonthValue(), Recurrence.dowOf(selectedDay));

        dayItems.removeAllViews();
        if (c.total() == 0) {
            dayItems.setVisibility(View.GONE);
            dayEmpty.setVisibility(View.VISIBLE);
        } else {
            dayItems.setVisibility(View.VISIBLE);
            dayEmpty.setVisibility(View.GONE);
        }

        Context ctx = requireContext();
        for (Task t : c.tasks) {
            dayItems.addView(detailRow(ctx, "Task", t.title + doneMark(t, selectedDay), R.color.accent_blue));
        }
        for (Routine r : c.routines) {
            dayItems.addView(detailRow(ctx, "Routine", routineLabel(r), R.color.action));
        }
        for (Occasion o : c.occasions) {
            dayItems.addView(detailRow(ctx, "Occasion", o.name, R.color.accent_purple));
        }
    }

    private String doneMark(Task t, long ep) {
        if (t.repeats == Recurrence.REPS_NONE) {
            return t.status == Task.STATUS_COMPLETED ? "  (done)" : "";
        }
        TaskOccurrence oc = db().taskDao().occurrence(t.id, ep);
        return oc != null && oc.completed ? "  (done)" : "";
    }

    private String routineLabel(Routine r) {
        String base = r.type == Routine.TYPE_MEDICINE && !r.medicineName.isEmpty()
                ? r.medicineName : r.name;
        if (r.type == Routine.TYPE_MEDICINE && !r.dosage.isEmpty()) {
            base = base + " " + r.dosage + r.dosageUnit;
        }
        return base + "  (" + reminderTimesCsv(r) + ")";
    }

    private View detailRow(Context ctx, String kind, String text, int colorRes) {
        LinearLayout row = new LinearLayout(ctx);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(0, Ui.dp(ctx, 5), 0, 0);

        TextView dot = new TextView(ctx);
        dot.setText("●");
        dot.setTextSize(9);
        dot.setTextColor(ContextCompat.getColor(ctx, colorRes));
        row.addView(dot);

        TextView tv = new TextView(ctx);
        tv.setText(kind + ": " + text);
        tv.setTextColor(ContextCompat.getColor(ctx, R.color.text_primary));
        tv.setTextSize(14);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0,
                ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        lp.leftMargin = Ui.dp(ctx, 8);
        row.addView(tv, lp);
        return row;
    }

    // ---- Recurrence helpers (mirrors the routines module) ----

    private static List<Integer> reminderTimes(Routine r) {
        List<Integer> out = new ArrayList<>();
        try {
            org.json.JSONArray arr = new org.json.JSONArray(
                    r.reminderTimesJson == null ? "[]" : r.reminderTimesJson);
            for (int i = 0; i < arr.length(); i++) {
                out.add(arr.getInt(i));
            }
        } catch (Exception ignored) {
        }
        return out;
    }

    private static String reminderTimesCsv(Routine r) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < reminderTimes(r).size(); i++) {
            if (i > 0) {
                sb.append(", ");
            }
            int m = reminderTimes(r).get(i);
            sb.append(String.format("%02d:%02d", m / 60, m % 60));
        }
        return sb.toString();
    }

    private static boolean routineDueOn(Routine r, long ep) {
        if (r.startDateEpochDay > 0 && ep < r.startDateEpochDay) {
            return false;
        }
        if (r.endDateEpochDay > 0 && ep > r.endDateEpochDay) {
            return false;
        }
        switch (r.repeatMode) {
            case Routine.REP_DAILY:
                return true;
            case Routine.REP_WEEKLY:
            case Routine.REP_WEEKDAYS: {
                int dow = Recurrence.dowOf(ep);
                int monIndex = (dow == 0) ? 6 : dow - 1;
                return (r.weekdays & (1 << monIndex)) != 0;
            }
            case Routine.REP_MONTHLY:
                return LocalDate.ofEpochDay(ep).getDayOfMonth() == r.monthlyDay;
            case Routine.REP_CUSTOM: {
                int interval = Math.max(1, r.intervalDays);
                long base = r.startDateEpochDay > 0 ? r.startDateEpochDay : ep;
                return (ep - base) % interval == 0;
            }
            default:
                return false;
        }
    }

    private static String monthName(int m) {
        String[] names = {"January", "February", "March", "April", "May", "June",
                "July", "August", "September", "October", "November", "December"};
        return names[m - 1];
    }

    /** Per-day payload: which items fall on the day. */
    private static class DayContent {
        final List<Task> tasks = new ArrayList<>();
        final List<Routine> routines = new ArrayList<>();
        final List<Occasion> occasions = new ArrayList<>();

        int total() {
            return tasks.size() + routines.size() + occasions.size();
        }
    }
}
