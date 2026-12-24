package com.agami.dailyplanner.ui.planner;

import android.app.AlertDialog;
import android.app.DatePickerDialog;
import android.app.TimePickerDialog;
import android.content.Context;
import android.graphics.Typeface;
import android.text.InputType;
import android.view.Gravity;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.core.content.ContextCompat;

import com.agami.dailyplanner.AgamiApp;
import com.agami.dailyplanner.R;
import com.agami.dailyplanner.data.Recurrence;
import com.agami.dailyplanner.data.dao.TaskDao;
import com.agami.dailyplanner.data.entity.Subtask;
import com.agami.dailyplanner.data.entity.Task;
import com.agami.dailyplanner.ui.kit.Ui;

import java.text.SimpleDateFormat;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.List;
import java.util.Locale;

/**
 * Task editor bottom-sheet content builder. Inflates {@code planner_editor.xml},
 * wires every field (title, description, 4-way priority chips, start/due/
 * reminder, repeat + optional end date, duration, category, labels, subtasks,
 * status chips) and persists through the {@link TaskDao}.
 *
 * <p>Subtasks are held in memory while editing; on save they are written with
 * {@code clearSubtasks} + {@code insertSubtask} so ordering and new items are
 * applied atomically.
 */
public final class TaskEditor {

    /** Quadrant labels used across the Planner (short names; the mock uses
     *  "Later" for Q4 rather than the longer "Low Priority"). */
    public static final String[] QUADRANT_NAMES = {"Do First", "Delegate", "Schedule", "Later"};

    /** Accent color resource for a quadrant (1..4). */
    public static int quadrantColorRes(int quadrant) {
        switch (quadrant) {
            case Task.Q_DELEGATE:
                return R.color.q2_amber;
            case Task.Q_SCHEDULE:
                return R.color.q3_green;
            case Task.Q_LOW:
                return R.color.q4_blue;
            case Task.Q_DO_FIRST:
            default:
                return R.color.q1_red;
        }
    }

    /**
     * Quick due-date pills (Stitch footer row): Today / Tomorrow / Weekend /
     * No date. Presets write straight to {@link Task#dueEpochMs}; a custom
     * due date picked via the Due row simply un-highlights the pills.
     */
    private static void buildDuePills(Context ctx, LinearLayout row, Task task,
                                      Runnable onRefresh) {
        row.removeAllViews();
        final String[] names = {"Today", "Tomorrow", "Weekend", "No date"};
        final LinearLayout[] pills = new LinearLayout[names.length];
        final TextView[] labels = new TextView[names.length];
        for (int i = 0; i < names.length; i++) {
            final int idx = i;
            LinearLayout pill = new LinearLayout(ctx);
            pill.setOrientation(LinearLayout.HORIZONTAL);
            pill.setGravity(Gravity.CENTER);
            pill.setBackground(ContextCompat.getDrawable(ctx, R.drawable.stitch_pill_glass));
            TextView label = new TextView(ctx);
            label.setText(names[i]);
            label.setTextSize(11);
            label.setGravity(Gravity.CENTER);
            pill.addView(label, new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT));
            pill.setPadding(Ui.dp(ctx, 8), Ui.dp(ctx, 8), Ui.dp(ctx, 8), Ui.dp(ctx, 8));
            pill.setOnClickListener(v -> {
                task.dueEpochMs = duePillMs(idx);
                paintDuePills(ctx, pills, labels, idx, false);
                onRefresh.run();
            });
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                    0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
            lp.setMargins(0, 0, Ui.dp(ctx, 6), 0);
            row.addView(pill, lp);
            pills[i] = pill;
            labels[i] = label;
        }
        paintDuePills(ctx, pills, labels, duePillIndexOf(task), false);
    }

    private static void paintDuePills(Context ctx, LinearLayout[] pills,
                                      TextView[] labels, int selected, boolean custom) {
        for (int i = 0; i < pills.length; i++) {
            boolean on = i == selected;
            if (on) {
                android.graphics.drawable.GradientDrawable gd =
                        new android.graphics.drawable.GradientDrawable();
                gd.setShape(android.graphics.drawable.GradientDrawable.RECTANGLE);
                gd.setColor(ContextCompat.getColor(ctx, R.color.action));
                gd.setCornerRadius(9999);
                pills[i].setBackground(gd);
                labels[i].setTextColor(ContextCompat.getColor(ctx, R.color.on_action));
                labels[i].setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
            } else {
                pills[i].setBackground(ContextCompat.getDrawable(ctx,
                        R.drawable.stitch_pill_glass));
                labels[i].setTextColor(ContextCompat.getColor(ctx, R.color.text_primary));
                labels[i].setTypeface(null, Typeface.NORMAL);
            }
        }
    }

    /** Epoch ms of a quick preset: 9:00 on the target day; 0 for "No date". */
    private static long duePillMs(int idx) {
        Calendar c = Calendar.getInstance();
        c.set(Calendar.HOUR_OF_DAY, 9);
        c.set(Calendar.MINUTE, 0);
        c.set(Calendar.SECOND, 0);
        c.set(Calendar.MILLISECOND, 0);
        switch (idx) {
            case 1:
                c.add(Calendar.DAY_OF_MONTH, 1);
                break;
            case 2: {
                // Weekend = the coming Saturday (today Fri/Sat keeps this one).
                int dow = c.get(Calendar.DAY_OF_WEEK);
                int toSat = (Calendar.SATURDAY - dow + 7) % 7;
                if (toSat == 0 && dow == Calendar.FRIDAY) {
                    toSat = 7; // Friday -> next Saturday
                }
                c.add(Calendar.DAY_OF_MONTH, toSat);
                break;
            }
            case 3:
                return 0L;
            default:
                break;
        }
        return c.getTimeInMillis();
    }

    /** Which pill matches the current due date (-1 = a custom / no preset). */
    private static int duePillIndexOf(Task t) {
        if (t.dueEpochMs == 0) {
            return 3;
        }
        Calendar now = Calendar.getInstance();
        now.set(Calendar.HOUR_OF_DAY, 0);
        now.set(Calendar.MINUTE, 0);
        now.set(Calendar.SECOND, 0);
        now.set(Calendar.MILLISECOND, 0);
        Calendar d = Calendar.getInstance();
        d.setTimeInMillis(t.dueEpochMs);
        d.set(Calendar.HOUR_OF_DAY, 0);
        d.set(Calendar.MINUTE, 0);
        d.set(Calendar.SECOND, 0);
        d.set(Calendar.MILLISECOND, 0);
        long day = 86_400_000L;
        if (d.getTimeInMillis() == now.getTimeInMillis()) {
            return 0;
        }
        if (d.getTimeInMillis() == now.getTimeInMillis() + day) {
            return 1;
        }
        if (d.get(Calendar.DAY_OF_WEEK) == Calendar.SATURDAY
                && d.getTimeInMillis() >= now.getTimeInMillis()) {
            return 2;
        }
        return -1;
    }

    /** Human name of a quadrant. */
    public static String quadrantName(int quadrant) {
        int idx = quadrant - 1;
        if (idx < 0 || idx >= QUADRANT_NAMES.length) {
            return QUADRANT_NAMES[0];
        }
        return QUADRANT_NAMES[idx];
    }

    private TaskEditor() {
    }

    /**
     * Show the task editor bottom sheet.
     *
     * @param ctx           context (activity)
     * @param dao           task DAO to persist through
     * @param existing      task to edit, or null for a new task
     * @param defaultQuadrant quadrant used when creating a new task
     */
    public static void show(Context ctx, TaskDao dao, Task existing, int defaultQuadrant) {
        LayoutInflater inf = LayoutInflater.from(ctx);
        View content = inf.inflate(R.layout.planner_editor, null);
        com.google.android.material.bottomsheet.BottomSheetDialog sheet =
                new com.google.android.material.bottomsheet.BottomSheetDialog(ctx);
        sheet.setContentView(content);

        final Task task = existing != null ? existing : new Task();
        if (existing == null) {
            task.priorityQuadrant = defaultQuadrant;
            task.createdAt = System.currentTimeMillis();
            task.updatedAt = task.createdAt;
        }
        final List<Subtask> subs = existing != null ? dao.subtasksSync(existing.id) : new ArrayList<>();
        boolean is24h = AgamiApp.get() != null
                && AgamiApp.get().settings().use24h();
        final SimpleDateFormat dtf = new SimpleDateFormat(
                is24h ? "dd MMM, HH:mm" : "dd MMM, hh:mm a", Locale.getDefault());

        // ---- title / description / category / labels ----
        final EditText title = content.findViewById(R.id.ed_task_title);
        final EditText desc = content.findViewById(R.id.ed_task_desc);
        final EditText category = content.findViewById(R.id.ed_task_category);
        final EditText labels = content.findViewById(R.id.ed_task_labels);
        title.setText(task.title);
        desc.setText(task.description);
        category.setText(task.category);
        labels.setText(task.labels);

        // ---- priority quadrant chips (non-drag 4-way selector) ----
        buildChips(ctx, content.findViewById(R.id.ed_priority_row),
                new String[]{QUADRANT_NAMES[0], QUADRANT_NAMES[1], QUADRANT_NAMES[2], QUADRANT_NAMES[3]},
                task.priorityQuadrant - 1,
                new int[]{quadrantColorRes(1), quadrantColorRes(2), quadrantColorRes(3), quadrantColorRes(4)},
                // Stitch: each priority pill carries its pastel card tint.
                new int[]{R.color.note_peach, R.color.note_sand,
                        R.color.note_mint, R.color.note_sky},
                i -> task.priorityQuadrant = i + 1);

        // ---- start / due / reminder / duration / repeat rows ----
        final TextView startValue = content.findViewById(R.id.ed_start_value);
        final TextView dueValue = content.findViewById(R.id.ed_due_value);
        final TextView reminderValue = content.findViewById(R.id.ed_reminder_value);
        final TextView durationValue = content.findViewById(R.id.ed_duration_value);
        final ImageView startClear = content.findViewById(R.id.ed_start_clear);
        final ImageView dueClear = content.findViewById(R.id.ed_due_clear);
        final ImageView reminderClear = content.findViewById(R.id.ed_reminder_clear);
        final ImageView durationClear = content.findViewById(R.id.ed_duration_clear);
        final TextView repeatValue = content.findViewById(R.id.ed_repeat_value);
        final View repeatEndRow = content.findViewById(R.id.ed_repeat_end_row);
        final TextView repeatEndValue = content.findViewById(R.id.ed_repeat_end_value);
        final ImageView repeatEndClear = content.findViewById(R.id.ed_repeat_end_clear);

        // ---- quick due-date pills (Stitch: Today / Tomorrow / Weekend / No
        //      date): one-tap presets written straight to dueEpochMs.
        //      Declared after the row views: the lambda captures dueValue,
        //      which must be in scope at its textual position. ----
        buildDuePills(ctx, content.findViewById(R.id.ed_due_pills_row), task,
                () -> refreshTimeValues(ctx, task, dtf, null, dueValue, null, null,
                        null, null, null, null, null, null, null, null));

        refreshTimeValues(ctx, task, dtf, startValue, dueValue, reminderValue, durationValue,
                startClear, dueClear, reminderClear, durationClear,
                repeatValue, repeatEndRow, repeatEndValue, repeatEndClear);

        content.findViewById(R.id.ed_start_row).setOnClickListener(v ->
                pickDateTime(ctx, task.startEpochMs, true, ms -> {
                    task.startEpochMs = ms;
                    refreshTimeValues(ctx, task, dtf, startValue, null, null, null,
                            startClear, null, null, null, null, null, null, null);
                }));
        startClear.setOnClickListener(v -> {
            task.startEpochMs = 0;
            refreshTimeValues(ctx, task, dtf, startValue, null, null, null,
                    startClear, null, null, null, null, null, null, null);
        });
        content.findViewById(R.id.ed_due_row).setOnClickListener(v ->
                pickDateTime(ctx, task.dueEpochMs, true, ms -> {
                    task.dueEpochMs = ms;
                    refreshTimeValues(ctx, task, dtf, null, dueValue, null, null,
                            null, dueClear, null, null, null, null, null, null);
                }));
        dueClear.setOnClickListener(v -> {
            task.dueEpochMs = 0;
            refreshTimeValues(ctx, task, dtf, null, dueValue, null, null,
                    null, dueClear, null, null, null, null, null, null);
        });
        content.findViewById(R.id.ed_reminder_row).setOnClickListener(v ->
                pickDateTime(ctx, task.reminderEpochMs, true, ms -> {
                    task.reminderEpochMs = ms;
                    refreshTimeValues(ctx, task, dtf, null, null, reminderValue, null,
                            null, null, reminderClear, null, null, null, null, null);
                }));
        reminderClear.setOnClickListener(v -> {
            task.reminderEpochMs = 0;
            refreshTimeValues(ctx, task, dtf, null, null, reminderValue, null,
                    null, null, reminderClear, null, null, null, null, null);
        });
        content.findViewById(R.id.ed_duration_row).setOnClickListener(v ->
                pickNumber(ctx, "Estimated minutes (0 = unset)",
                        task.estimatedMinutes > 0 ? String.valueOf(task.estimatedMinutes) : null,
                        0, mins -> {
                            task.estimatedMinutes = (int) Math.max(0, mins);
                            refreshTimeValues(ctx, task, dtf, null, null, null, durationValue,
                                    null, null, null, durationClear, null, null, null, null);
                        }));
        durationClear.setOnClickListener(v -> {
            task.estimatedMinutes = 0;
            refreshTimeValues(ctx, task, dtf, null, null, null, durationValue,
                    null, null, null, durationClear, null, null, null, null);
        });

        // ---- repeat: choose mode, then optional follow-ups ----
        content.findViewById(R.id.ed_repeat_row).setOnClickListener(v ->
                pickRepeat(ctx, task, () -> refreshTimeValues(ctx, task, dtf,
                        null, null, null, null, null, null, null, null,
                        repeatValue, repeatEndRow, repeatEndValue, repeatEndClear)));
        repeatEndRow.setOnClickListener(v -> pickRepeatEnd(ctx, task,
                () -> refreshTimeValues(ctx, task, dtf, null, null, null, null,
                        null, null, null, null, repeatValue, repeatEndRow,
                        repeatEndValue, repeatEndClear)));
        repeatEndClear.setOnClickListener(v -> {
            task.repeatUntilEpochDay = 0;
            refreshTimeValues(ctx, task, dtf, null, null, null, null,
                    null, null, null, null, repeatValue, repeatEndRow,
                    repeatEndValue, repeatEndClear);
        });

        // ---- subtasks ----
        final LinearLayout subList = content.findViewById(R.id.ed_subtask_list);
        refreshSubtaskView(ctx, subList, subs);
        content.findViewById(R.id.ed_subtask_add).setOnClickListener(v -> {
            final EditText subEt = new EditText(ctx);
            subEt.setHint("Subtask text");
            subEt.setSingleLine(true);
            subEt.setInputType(InputType.TYPE_CLASS_TEXT);
            subEt.setPadding(Ui.dp(ctx, 16), Ui.dp(ctx, 8), Ui.dp(ctx, 16), Ui.dp(ctx, 8));
            final AlertDialog d = new AlertDialog.Builder(ctx)
                    .setTitle(R.string.action_add)
                    .setView(subEt)
                    .setPositiveButton("Add", null)
                    .setNegativeButton(R.string.action_cancel, null)
                    .create();
            d.show();
            d.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(b -> {
                String text = subEt.getText().toString().trim();
                if (text.isEmpty()) {
                    subEt.setError("Enter a subtask");
                    return;
                }
                Subtask s = new Subtask();
                s.text = text;
                subs.add(s);
                refreshSubtaskView(ctx, subList, subs);
                d.dismiss();
            });
        });

        // ---- status chips (Overdue is computed, not a stored status) ----
        buildChips(ctx, content.findViewById(R.id.ed_status_row),
                new String[]{"Not Started", "In Progress", "Completed"},
                task.status,
                new int[]{R.color.text_primary, R.color.action, R.color.success},
                null, // no pastel tints on the status row
                s -> task.status = s);

        // ---- save / cancel ----
        content.findViewById(R.id.ed_task_save).setOnClickListener(v -> {
            String t = title.getText().toString().trim();
            if (t.isEmpty()) {
                title.setError("Title is required");
                title.requestFocus();
                return;
            }
            task.title = t;
            task.description = desc.getText().toString().trim();
            task.category = category.getText().toString().trim();
            task.labels = labels.getText().toString().trim();
            task.updatedAt = System.currentTimeMillis();

            if (existing == null) {
                long id = dao.insertTask(task);
                task.id = id;
                for (int i = 0; i < subs.size(); i++) {
                    Subtask s = subs.get(i);
                    s.id = 0;
                    s.taskId = id;
                    s.order = i;
                    dao.insertSubtask(s);
                }
            } else {
                dao.updateTask(task);
                dao.clearSubtasks(task.id);
                for (int i = 0; i < subs.size(); i++) {
                    Subtask s = subs.get(i);
                    s.id = 0;
                    s.taskId = task.id;
                    s.order = i;
                    dao.insertSubtask(s);
                }
            }
            sheet.dismiss();
        });
        content.findViewById(R.id.ed_task_cancel).setOnClickListener(v -> sheet.dismiss());
        sheet.show();
    }

    // ------------------------------------------------------------------
    //  Chip row builder (shared by priority + status)
    // ------------------------------------------------------------------

    /**
     * Stitch-style chip row: full-pill glass wells with an accent dot + 11sp
     * label; the selected chip gains a 2dp action ring over its pastel tint
     * ({@code tints}, glass when null). {@code colors} are the selected
     * accents (quadrant colours for priority, status colours for the status
     * row).
     */
    private static void buildChips(Context ctx, LinearLayout row, String[] texts,
                                   int selected, int[] colors, int[] tints,
                                   java.util.function.IntConsumer onPick) {
        row.removeAllViews();
        final LinearLayout[] chips = new LinearLayout[texts.length];
        final View[] dots = new View[texts.length];
        final TextView[] labels = new TextView[texts.length];
        for (int i = 0; i < texts.length; i++) {
            final int idx = i;
            LinearLayout chip = new LinearLayout(ctx);
            chip.setOrientation(LinearLayout.HORIZONTAL);
            chip.setGravity(Gravity.CENTER_VERTICAL);
            chip.setBackground(ContextCompat.getDrawable(ctx, R.drawable.stitch_pill_glass));
            chip.setPadding(Ui.dp(ctx, 10), Ui.dp(ctx, 6), Ui.dp(ctx, 10), Ui.dp(ctx, 6));

            View dot = new View(ctx);
            int dotColor = i < colors.length ? colors[i] : R.color.text_primary;
            android.graphics.drawable.GradientDrawable gd =
                    new android.graphics.drawable.GradientDrawable();
            gd.setShape(android.graphics.drawable.GradientDrawable.OVAL);
            gd.setColor(ContextCompat.getColor(ctx, dotColor));
            dot.setBackground(gd);
            chip.addView(dot, new LinearLayout.LayoutParams(
                    Ui.dp(ctx, 8), Ui.dp(ctx, 8)));

            TextView label = new TextView(ctx);
            label.setText(texts[i]);
            label.setTextSize(11);
            label.setPadding(Ui.dp(ctx, 5), 0, 0, 0);
            chip.addView(label);

            chip.setOnClickListener(v -> {
                onPick.accept(idx);
                paintChips(ctx, chips, dots, labels, idx, colors, tints);
            });
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.WRAP_CONTENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT);
            lp.setMargins(0, 0, Ui.dp(ctx, 8), 0);
            row.addView(chip, lp);
            chips[i] = chip;
            dots[i] = dot;
            labels[i] = label;
        }
        paintChips(ctx, chips, dots, labels, selected, colors, tints);
    }

    private static void paintChips(Context ctx, LinearLayout[] chips, View[] dots,
                                   TextView[] labels, int selected, int[] colors,
                                   int[] tints) {
        for (int i = 0; i < labels.length; i++) {
            boolean on = i == selected;
            int col = i < colors.length ? colors[i] : R.color.text_primary;
            labels[i].setTextColor(ContextCompat.getColor(ctx,
                    on ? col : R.color.text_secondary));
            if (on) {
                labels[i].setTypeface(
                        Typeface.create("sans-serif-medium", Typeface.NORMAL));
            } else {
                labels[i].setTypeface(null, Typeface.NORMAL);
            }
            if (dots[i] != null) {
                dots[i].setAlpha(on ? 1f : 0.45f);
            }
            // Selected = 2dp action ring over the pastel tint (glass when no
            // tint is provided for this slot); unselected = plain glass pill.
            android.graphics.drawable.Drawable bg =
                    ContextCompat.getDrawable(ctx, R.drawable.stitch_pill_glass);
            if (on && tints != null && i < tints.length) {
                android.graphics.drawable.GradientDrawable gd =
                        new android.graphics.drawable.GradientDrawable();
                gd.setShape(android.graphics.drawable.GradientDrawable.RECTANGLE);
                gd.setColor(ContextCompat.getColor(ctx, tints[i]));
                gd.setCornerRadii(new float[]{9999, 9999, 9999, 9999,
                        9999, 9999, 9999, 9999});
                gd.setStroke(Ui.dp(ctx, 2), ContextCompat.getColor(ctx, R.color.action));
                bg = gd;
            } else if (on) {
                android.graphics.drawable.GradientDrawable gd =
                        new android.graphics.drawable.GradientDrawable();
                gd.setShape(android.graphics.drawable.GradientDrawable.RECTANGLE);
                gd.setColor(ContextCompat.getColor(ctx, R.color.glass_bg_alt));
                gd.setCornerRadii(new float[]{9999, 9999, 9999, 9999,
                        9999, 9999, 9999, 9999});
                gd.setStroke(Ui.dp(ctx, 2), ContextCompat.getColor(ctx, R.color.action));
                bg = gd;
            }
            chips[i].setBackground(bg);
        }
    }

    // ------------------------------------------------------------------
    //  Subtask rows
    // ------------------------------------------------------------------

    private static void refreshSubtaskView(Context ctx, LinearLayout list, List<Subtask> subs) {
        list.removeAllViews();
        for (int i = 0; i < subs.size(); i++) {
            final int idx = i;
            final Subtask s = subs.get(i);
            LinearLayout row = new LinearLayout(ctx);
            row.setOrientation(LinearLayout.HORIZONTAL);
            row.setGravity(Gravity.CENTER_VERTICAL);
            row.setPadding(0, Ui.dp(ctx, 4), 0, Ui.dp(ctx, 4));

            TextView check = new TextView(ctx);
            check.setText(s.done ? "✔" : "○");
            check.setTextColor(ContextCompat.getColor(ctx, R.color.action));
            check.setTextSize(15);
            check.setPadding(0, 0, Ui.dp(ctx, 8), 0);
            check.setOnClickListener(v -> {
                s.done = !s.done;
                refreshSubtaskView(ctx, list, subs);
            });
            row.addView(check);

            final EditText et = new EditText(ctx);
            et.setHint("Subtask");
            et.setText(s.text);
            et.setSingleLine(true);
            et.setTextSize(14);
            et.setBackgroundColor(ContextCompat.getColor(ctx, R.color.glass_bg_alt));
            et.setTextColor(ContextCompat.getColor(ctx, R.color.text_primary));
            et.setPadding(Ui.dp(ctx, 10), Ui.dp(ctx, 6), Ui.dp(ctx, 10), Ui.dp(ctx, 6));
            et.setOnFocusChangeListener((v, hasFocus) -> {
                if (!hasFocus) {
                    s.text = et.getText().toString().trim();
                    refreshSubtaskView(ctx, list, subs);
                }
            });
            LinearLayout.LayoutParams tlp = new LinearLayout.LayoutParams(0,
                    LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
            row.addView(et, tlp);

            TextView del = new TextView(ctx);
            del.setText("✕");
            del.setTextColor(ContextCompat.getColor(ctx, R.color.action));
            del.setPadding(Ui.dp(ctx, 8), 0, 0, 0);
            del.setOnClickListener(v -> {
                subs.remove(idx);
                refreshSubtaskView(ctx, list, subs);
            });
            row.addView(del);

            list.addView(row);
        }
        list.setVisibility(subs.isEmpty() ? View.GONE : View.VISIBLE);
    }

    // ------------------------------------------------------------------
    //  Pickers (direct, always report their result)
    // ------------------------------------------------------------------

    private static void pickDateTime(Context ctx, long initialMs, boolean withTime,
                                     java.util.function.LongConsumer onPicked) {
        Calendar c = Calendar.getInstance();
        c.setTimeInMillis(initialMs > 0 ? initialMs : System.currentTimeMillis());
        if (withTime) {
            new DatePickerDialog(ctx, (dp, y, mo, da) -> {
                c.set(y, mo, da);
                new TimePickerDialog(ctx, (tp, h, mi) -> {
                    c.set(Calendar.HOUR_OF_DAY, h);
                    c.set(Calendar.MINUTE, mi);
                    c.set(Calendar.SECOND, 0);
                    onPicked.accept(c.getTimeInMillis());
                }, c.get(Calendar.HOUR_OF_DAY), c.get(Calendar.MINUTE), true).show();
            }, c.get(Calendar.YEAR), c.get(Calendar.MONTH), c.get(Calendar.DAY_OF_MONTH)).show();
        } else {
            new DatePickerDialog(ctx, (dp, y, mo, da) -> {
                c.set(y, mo, da);
                c.set(Calendar.HOUR_OF_DAY, 0);
                c.set(Calendar.MINUTE, 0);
                c.set(Calendar.SECOND, 0);
                onPicked.accept(c.getTimeInMillis());
            }, c.get(Calendar.YEAR), c.get(Calendar.MONTH), c.get(Calendar.DAY_OF_MONTH)).show();
        }
    }

    /** Date-only picker storing a local epoch day (0 on cancel). */
    private static void pickRepeatEnd(Context ctx, Task task, Runnable onPicked) {
        LocalDate base = task.repeatUntilEpochDay > 0
                ? LocalDate.ofEpochDay(task.repeatUntilEpochDay)
                : LocalDate.now().plusDays(30);
        Calendar c = Calendar.getInstance();
        c.clear();
        c.set(base.getYear(), base.getMonthValue() - 1, base.getDayOfMonth());
        new DatePickerDialog(ctx, (dp, y, mo, da) -> {
            task.repeatUntilEpochDay = LocalDate.of(y, mo + 1, da).toEpochDay();
            onPicked.run();
        }, c.get(Calendar.YEAR), c.get(Calendar.MONTH), c.get(Calendar.DAY_OF_MONTH)).show();
    }

    private static void pickNumber(Context ctx, String title, String initial, int max,
                                   java.util.function.LongConsumer onValue) {
        EditText et = new EditText(ctx);
        et.setHint("0 = unset");
        et.setInputType(InputType.TYPE_CLASS_NUMBER);
        et.setText(initial == null ? "" : initial);
        et.setPadding(Ui.dp(ctx, 16), Ui.dp(ctx, 8), Ui.dp(ctx, 16), Ui.dp(ctx, 8));
        new AlertDialog.Builder(ctx)
                .setTitle(title)
                .setView(et)
                .setPositiveButton("Save", (d, w) -> {
                    String v = et.getText().toString().trim();
                    long val = 0;
                    if (!v.isEmpty()) {
                        try {
                            val = Long.parseLong(v);
                        } catch (NumberFormatException e) {
                            et.setError("Enter a valid number");
                            return;
                        }
                    }
                    if (max > 0 && val > max) {
                        val = max;
                    }
                    onValue.accept(Math.max(0, val));
                })
                .setNegativeButton(R.string.action_cancel, null)
                .show();
    }

    /**
     * Repeat-mode chooser. Codes map 1:1 to {@link Recurrence} constants:
     * None=0, Daily=1, Weekly=2, Selected weekdays=3, Monthly=4, Yearly=5,
     * Custom interval (days)=6.
     */
    private static void pickRepeat(Context ctx, Task task, Runnable onChosen) {
        String[] options = {"None", "Daily", "Weekly", "Selected weekdays", "Monthly",
                "Yearly", "Custom interval (days)"};
        int index = task.repeats;
        if (index < 0 || index >= options.length) {
            index = 0;
        }
        new AlertDialog.Builder(ctx)
                .setTitle("Repeats")
                .setItems(options, (d, which) -> {
                    task.repeats = which;
                    task.repeatWeekdays = 0;
                    if (which == Recurrence.REPS_NONE) {
                        task.repeatUntilEpochDay = 0;
                    }
                    onChosen.run();
                    followUpRepeatPickers(ctx, task, onChosen);
                })
                .show();
    }

    /** Mode-specific follow-ups: weekdays mask, day-of-month, or custom interval. */
    private static void followUpRepeatPickers(Context ctx, Task task, Runnable onDone) {
        switch (task.repeats) {
            case Recurrence.REPS_WEEKLY:
            case Recurrence.REPS_WEEKDAYS: {
                final String[] days = {"Mon", "Tue", "Wed", "Thu", "Fri", "Sat", "Sun"};
                final boolean weekly = task.repeats == Recurrence.REPS_WEEKLY;
                final int[] init = new int[7];
                for (int i = 0; i < 7; i++) {
                    init[i] = (task.repeatWeekdays & (1 << weekBit(weekly, i))) != 0 ? 1 : 0;
                }
                LinearLayout box = new LinearLayout(ctx);
                box.setOrientation(LinearLayout.VERTICAL);
                box.setPadding(Ui.dp(ctx, 8), Ui.dp(ctx, 8), 0, 0);
                List<CheckBox> boxes = new ArrayList<>();
                for (int i = 0; i < 7; i++) {
                    CheckBox cb = new CheckBox(ctx);
                    cb.setText(days[i]);
                    cb.setChecked(init[i] != 0);
                    box.addView(cb);
                    boxes.add(cb);
                }
                new AlertDialog.Builder(ctx)
                        .setTitle(weekly ? "Weekly — which days?" : "Which weekdays?")
                        .setView(box)
                        .setPositiveButton("Save", (d, w) -> {
                            int mask = 0;
                            for (int i = 0; i < 7; i++) {
                                if (boxes.get(i).isChecked()) {
                                    mask |= (1 << weekBit(weekly, i));
                                }
                            }
                            task.repeatWeekdays = mask;
                            onDone.run();
                        })
                        .setNegativeButton(R.string.action_cancel, null)
                        .show();
                break;
            }
            case Recurrence.REPS_MONTHLY:
            case Recurrence.REPS_YEARLY:
                pickNumber(ctx, task.repeats == Recurrence.REPS_MONTHLY
                                ? "Monthly — repeat on day (1-31)"
                                : "Yearly — repeat on day (1-31)",
                        task.repeatWeekdays > 0 ? String.valueOf(task.repeatWeekdays) : null,
                        31, v -> {
                    task.repeatWeekdays = (int) Math.max(1, v);
                    onDone.run();
                });
                break;
            case Recurrence.REPS_CUSTOM_DAYS:
                pickNumber(ctx, "Custom — repeat every N days", null, 365, v -> {
                    task.repeatWeekdays = (int) Math.max(1, v);
                    onDone.run();
                });
                break;
            default:
                break;
        }
    }

    /** Bit index into repeatWeekdays for 0=Mon..6=Sun under the two weekday schemes. */
    private static int weekBit(boolean weekly, int dayIdx) {
        // weekly: bit0=Sun..bit6=Sat -> Mon=1..Sat=6, Sun=0
        // weekdays: bit0=Mon..bit6=Sun -> Mon=0..Sat=5, Sun=6
        if (weekly) {
            return dayIdx == 6 ? 0 : dayIdx + 1;
        }
        return dayIdx;
    }

    /** Compact label for the current repeat mode (used in rows and editor). */
    public static String describeRepeat(Context ctx, Task t) {
        switch (t.repeats) {
            case Recurrence.REPS_DAILY:
                return "Daily";
            case Recurrence.REPS_WEEKLY:
                return "Weekly";
            case Recurrence.REPS_WEEKDAYS:
                return "Selected weekdays";
            case Recurrence.REPS_MONTHLY:
                return "Monthly (day " + t.repeatWeekdays + ")";
            case Recurrence.REPS_YEARLY:
                return "Yearly (day " + t.repeatWeekdays + ")";
            case Recurrence.REPS_CUSTOM_DAYS:
                return "Every " + t.repeatWeekdays + " days";
            default:
                return "Doesn't repeat";
        }
    }

    // ------------------------------------------------------------------
    //  Row-value refresh helpers
    // ------------------------------------------------------------------

    private static void refreshTimeValues(Context ctx, Task task, SimpleDateFormat dtf,
                                          TextView startValue, TextView dueValue,
                                          TextView reminderValue, TextView durationValue,
                                          ImageView startClear, ImageView dueClear,
                                          ImageView reminderClear, ImageView durationClear,
                                          TextView repeatValue, View repeatEndRow,
                                          TextView repeatEndValue, ImageView repeatEndClear) {
        if (startValue != null) {
            startValue.setText(task.startEpochMs > 0 ? dtf.format(task.startEpochMs) : "Not set");
        }
        if (dueValue != null) {
            dueValue.setText(task.dueEpochMs > 0 ? dtf.format(task.dueEpochMs) : "Not set");
        }
        if (reminderValue != null) {
            reminderValue.setText(task.reminderEpochMs > 0 ? dtf.format(task.reminderEpochMs) : "None");
        }
        if (durationValue != null) {
            durationValue.setText(task.estimatedMinutes > 0
                    ? task.estimatedMinutes + " min" : "Not set");
        }
        if (startClear != null) {
            startClear.setVisibility(task.startEpochMs > 0 ? View.VISIBLE : View.GONE);
        }
        if (dueClear != null) {
            dueClear.setVisibility(task.dueEpochMs > 0 ? View.VISIBLE : View.GONE);
        }
        if (reminderClear != null) {
            reminderClear.setVisibility(task.reminderEpochMs > 0 ? View.VISIBLE : View.GONE);
        }
        if (durationClear != null) {
            durationClear.setVisibility(task.estimatedMinutes > 0 ? View.VISIBLE : View.GONE);
        }
        if (repeatEndRow != null) {
            boolean showsEnd = task.repeats != Recurrence.REPS_NONE;
            repeatEndRow.setVisibility(showsEnd ? View.VISIBLE : View.GONE);
        }
        if (repeatEndValue != null) {
            if (task.repeatUntilEpochDay > 0) {
                repeatEndValue.setText(LocalDate.ofEpochDay(task.repeatUntilEpochDay)
                        .format(java.time.format.DateTimeFormatter.ofPattern("dd MMM yyyy")));
                if (repeatEndClear != null) {
                    repeatEndClear.setVisibility(View.VISIBLE);
                }
            } else {
                repeatEndValue.setText("No end date");
                if (repeatEndClear != null) {
                    repeatEndClear.setVisibility(View.GONE);
                }
            }
        }
        if (repeatValue != null) {
            repeatValue.setText(describeRepeat(ctx, task));
        }
    }
}
