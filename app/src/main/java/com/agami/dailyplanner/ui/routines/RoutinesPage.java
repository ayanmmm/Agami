package com.agami.dailyplanner.ui.routines;

import android.content.Context;
import android.graphics.Typeface;
import android.os.Bundle;
import android.view.Gravity;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AlertDialog;
import androidx.core.content.ContextCompat;

import com.agami.dailyplanner.R;
import com.agami.dailyplanner.data.dao.RoutineDao;
import com.agami.dailyplanner.data.entity.Routine;
import com.agami.dailyplanner.data.entity.RoutineOccurrence;
import com.agami.dailyplanner.ui.kit.AgamiFragment;
import com.agami.dailyplanner.ui.kit.Dialogs;
import com.agami.dailyplanner.ui.kit.Ui;

import org.json.JSONArray;

import java.time.LocalDate;
import java.time.ZonedDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Routines module: lists habits and medicines, shows today's checklist
 * (occurrences toggled by epochDay + timeOfDayMinutes), and offers add/edit
 * via a form dialog.
 */
public class RoutinesPage extends AgamiFragment {

    private LinearLayout todayItems;
    private LinearLayout routinesList;
    private TextView todayProgress;
    private TextView todayEmpty;
    private TextView emptyMsg;
    private LinearLayout searchBar;
    private EditText searchInput;
    private LinearLayout slotChips;
    private TextView streakPill;
    private View progressBar;

    private final List<Routine> routines = new ArrayList<>();
    private final List<TextView> slotPills = new ArrayList<>();
    private int activeSlot = 0; // 0 all, 1 morning, 2 evening
    private long today;

    @Override
    public View onCreateView(@NonNull LayoutInflater inf, ViewGroup parent, Bundle s) {
        View root = inf.inflate(R.layout.routines_page, parent, false);
        today = ZonedDateTime.now().toLocalDate().toEpochDay();

        todayItems = root.findViewById(R.id.routines_today_items);
        todayProgress = root.findViewById(R.id.routines_today_progress);
        todayEmpty = root.findViewById(R.id.routines_today_empty);
        routinesList = root.findViewById(R.id.routines_list);
        emptyMsg = root.findViewById(R.id.routines_empty);
        searchBar = root.findViewById(R.id.routines_search_bar);
        searchInput = root.findViewById(R.id.routines_search_input);
        slotChips = root.findViewById(R.id.routines_slot_chips);
        streakPill = root.findViewById(R.id.routines_streak_pill);
        progressBar = root.findViewById(R.id.routines_progress_bar);

        TextView add = root.findViewById(R.id.routines_add);
        add.setOnClickListener(v -> showRoutineForm(null));

        root.findViewById(R.id.routines_search_toggle).setOnClickListener(v -> toggleSearch());
        root.findViewById(R.id.routines_calendar).setOnClickListener(v -> go("calendar"));
        buildSlotChips();
        root.findViewById(R.id.routines_mark_all).setOnClickListener(v -> markAllDone());
        searchInput.addTextChangedListener(new android.text.TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {
            }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
            }

            @Override
            public void afterTextChanged(android.text.Editable s) {
                renderList();
            }
        });

        observeRoutines();
        return root;
    }

    /** Stitch time-of-day filter chips: All (n) / Morning / Evening. */
    private void buildSlotChips() {
        slotPill("All", 0);
        slotPill("Morning", 1);
        slotPill("Evening", 2);
        applySlotStyle();
    }

    private View slotPill(String label, int idx) {
        Context ctx = requireContext();
        TextView pill = new TextView(ctx);
        pill.setText(label);
        pill.setTextSize(11);
        pill.setTypeface(null, Typeface.BOLD);
        pill.setPadding(Ui.dp(ctx, 12), Ui.dp(ctx, 8), Ui.dp(ctx, 12), Ui.dp(ctx, 8));
        pill.setGravity(Gravity.CENTER);
        pill.setClickable(true);
        pill.setFocusable(true);
        pill.setOnClickListener(v -> selectSlot(idx));
        slotPills.add(pill);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        if (idx > 0) {
            lp.leftMargin = Ui.dp(ctx, 8);
        }
        slotChips.addView(pill, lp);
        return pill;
    }

    private void selectSlot(int idx) {
        activeSlot = idx;
        applySlotStyle();
        renderList();
    }

    private void applySlotStyle() {
        for (int i = 0; i < slotPills.size(); i++) {
            TextView pill = slotPills.get(i);
            boolean on = i == activeSlot;
            pill.setBackground(ContextCompat.getDrawable(pill.getContext(),
                    on ? R.drawable.stitch_chip_solid : R.drawable.chip_glass));
            pill.setTextColor(ContextCompat.getColor(pill.getContext(),
                    on ? R.color.on_action : R.color.text_primary));
            if (i == 0) {
                pill.setText(on ? "All (" + routines.size() + ")" : "All");
            }
        }
    }

    /** Morning/Evening bucket for a reminder time (stitch chips use two slots). */
    private static int slotOf(int tod) {
        int h = tod / 60;
        return h >= 12 ? 2 : 1;
    }

    private boolean slotMatches(Routine r) {
        if (activeSlot == 0) {
            return true;
        }
        for (int tod : reminderTimes(r)) {
            if (slotOf(tod) == activeSlot) {
                return true;
            }
        }
        return false;
    }

    /** Completes every due occurrence for today. */
    private void markAllDone() {
        for (Routine r : routines) {
            if (r.paused || !dueToday(r, today)) {
                continue;
            }
            for (int tod : reminderTimes(r)) {
                RoutineOccurrence ex = db().routineDao().occurrenceSync(r.id, today, tod);
                boolean done = ex != null && ex.status == RoutineOccurrence.STATUS_COMPLETED;
                if (!done) {
                    toggle(r, tod, true);
                }
            }
        }
    }

    /** Longest streak of fully-completed days ending today (or yesterday when
     *  nothing is due today) — the stitch "Nnd" sand pill. */
    private int streakDays() {
        long day = today;
        if (db().routineDao().occurrencesForDaySync(day).isEmpty()) {
            day -= 1;
        }
        int streak = 0;
        while (day > 0) {
            List<RoutineOccurrence> dayOccs = db().routineDao().occurrencesForDaySync(day);
            if (dayOccs.isEmpty()) {
                break;
            }
            for (RoutineOccurrence oc : dayOccs) {
                if (oc.status != RoutineOccurrence.STATUS_COMPLETED) {
                    return streak;
                }
            }
            streak++;
            day--;
        }
        return streak;
    }

    private void toggleSearch() {
        if (searchBar == null) {
            return;
        }
        boolean show = searchBar.getVisibility() != View.VISIBLE;
        searchBar.setVisibility(show ? View.VISIBLE : View.GONE);
        if (show) {
            searchInput.requestFocus();
        }
    }

    private boolean matchesSearch(Routine r) {
        String q = searchInput == null ? "" : searchInput.getText().toString().trim().toLowerCase();
        if (q.isEmpty()) {
            return true;
        }
        StringBuilder hay = new StringBuilder(r.name.toLowerCase());
        if (!r.medicineName.isEmpty()) {
            hay.append(' ').append(r.medicineName.toLowerCase());
        }
        if (!r.instructions.isEmpty()) {
            hay.append(' ').append(r.instructions.toLowerCase());
        }
        return hay.toString().contains(q);
    }

    private void observeRoutines() {
        db().routineDao().activeRoutines().observe(getViewLifecycleOwner(), list -> {
            if (list != null) {
                routines.clear();
                routines.addAll(list);
            }
            renderAll();
        });
        db().routineDao().occurrencesForDay(today).observe(getViewLifecycleOwner(), obs -> renderToday());
    }

    private void renderAll() {
        renderToday();
        renderList();
    }

    // ---- Today checklist ----

    private void renderToday() {
        if (getView() == null) {
            return;
        }
        todayItems.removeAllViews();
        int total = 0, done = 0;
        for (Routine r : routines) {
            if (r.paused || !dueToday(r, today)) {
                continue;
            }
            for (int tod : reminderTimes(r)) {
                total++;
                RoutineOccurrence ex = db().routineDao().occurrenceSync(r.id, today, tod);
                boolean isDone = ex != null && ex.status == RoutineOccurrence.STATUS_COMPLETED;
                if (isDone) {
                    done++;
                }
                todayItems.addView(todayRow(r, tod, isDone));
            }
        }
        if (total == 0) {
            todayItems.setVisibility(View.GONE);
            todayEmpty.setVisibility(View.VISIBLE);
            todayProgress.setText("");
            updateProgressBar(0);
        } else {
            todayItems.setVisibility(View.VISIBLE);
            todayEmpty.setVisibility(View.GONE);
            // Stitch progress card: "N of M completed".
            todayProgress.setText(done + " of " + total + " completed");
            updateProgressBar(total == 0 ? 0 : done * 100 / total);
        }
        updateStreakPill();
    }

    /** Width the progress bar fill to {@code pct} (0..100) via layout weight. */
    private void updateProgressBar(int pct) {
        if (progressBar == null) {
            return;
        }
        int p = Math.max(0, Math.min(100, pct));
        ViewGroup track = (ViewGroup) progressBar.getParent();
        View filler = track.findViewById(R.id.routines_progress_bar_rest);
        LinearLayout.LayoutParams fillLp =
                (LinearLayout.LayoutParams) progressBar.getLayoutParams();
        fillLp.width = 0;
        fillLp.weight = p;
        progressBar.setLayoutParams(fillLp);
        // The filler sibling (weight = 100 - pct) keeps the track full width.
        if (filler != null) {
            LinearLayout.LayoutParams fillerLp =
                    (LinearLayout.LayoutParams) filler.getLayoutParams();
            fillerLp.width = 0;
            fillerLp.weight = 100 - p;
            filler.setLayoutParams(fillerLp);
        }
    }

    /** Show the sand "Nnd" streak pill only when the streak is positive. */
    private void updateStreakPill() {
        if (streakPill == null) {
            return;
        }
        int streak = streakDays();
        if (streak <= 0) {
            streakPill.setVisibility(View.GONE);
        } else {
            streakPill.setVisibility(View.VISIBLE);
            streakPill.setText(streak + "d");
        }
    }

    private View todayRow(Routine r, int tod, boolean isDone) {
        Context ctx = requireContext();
        // Stitch: 12dp nested glass well, 11px time + 13px title, round check
        // on the right (filled blue when done, outlined when pending).
        LinearLayout row = new LinearLayout(ctx);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setBackground(ContextCompat.getDrawable(ctx, R.drawable.chip_glass));
        int pad = Ui.dp(ctx, 12);
        row.setPadding(pad, Ui.dp(ctx, 10), pad, Ui.dp(ctx, 10));
        LinearLayout.LayoutParams rlp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        rlp.topMargin = Ui.dp(ctx, 8);
        row.setLayoutParams(rlp);

        TextView time = new TextView(ctx);
        time.setText(fmtTime(tod));
        time.setTextColor(ContextCompat.getColor(ctx, R.color.text_secondary));
        time.setTextSize(11);
        time.setWidth(Ui.dp(ctx, 40));
        row.addView(time);

        TextView name = new TextView(ctx);
        String label = r.name;
        if (r.type == Routine.TYPE_MEDICINE) {
            label = r.medicineName.isEmpty() ? label : r.medicineName;
            if (!r.dosage.isEmpty()) {
                label = label + " " + r.dosage + r.dosageUnit;
            }
        }
        name.setText(label);
        name.setTextColor(ContextCompat.getColor(ctx, R.color.text_primary));
        name.setTextSize(13);
        name.setEllipsize(android.text.TextUtils.TruncateAt.END);
        name.setMaxLines(1);
        LinearLayout.LayoutParams nlp = new LinearLayout.LayoutParams(0,
                ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        nlp.leftMargin = Ui.dp(ctx, 8);
        row.addView(name, nlp);

        // The check glyph is an image resource (a view's background is not
        // recoloured by setColorFilter, but its content is), tinted blue when
        // done, faded gray when pending.
        android.widget.ImageView check = new android.widget.ImageView(ctx);
        check.setImageResource(R.drawable.stitch_check_circle);
        check.setColorFilter(ContextCompat.getColor(ctx, isDone
                ? R.color.action : R.color.text_secondary));
        check.setAlpha(isDone ? 1f : 0.45f);
        LinearLayout.LayoutParams clp = new LinearLayout.LayoutParams(
                Ui.dp(ctx, 24), Ui.dp(ctx, 24));
        clp.leftMargin = Ui.dp(ctx, 8);
        row.addView(check, clp);

        final boolean[] done = {isDone};
        row.setOnClickListener(v -> {
            done[0] = !done[0];
            toggle(r, tod, done[0]);
        });
        return row;
    }

    private void toggle(Routine r, int tod, boolean complete) {
        RoutineOccurrence ex = db().routineDao().occurrenceSync(r.id, today, tod);
        int target = complete ? RoutineOccurrence.STATUS_COMPLETED : RoutineOccurrence.STATUS_PENDING;
        long at = complete ? System.currentTimeMillis() : 0L;
        if (ex == null) {
            RoutineOccurrence oc = new RoutineOccurrence();
            oc.routineId = r.id;
            oc.epochDay = today;
            oc.timeOfDayMinutes = tod;
            oc.status = target;
            oc.completedAt = at;
            db().routineDao().upsertOccurrences(Collections.singletonList(oc));
        } else {
            db().routineDao().setOccurrenceStatus(r.id, today, tod, target, at);
        }
    }

    // ---- All routines list ----

    private void renderList() {
        if (getView() == null) {
            return;
        }
        routinesList.removeAllViews();
        if (routines.isEmpty()) {
            emptyMsg.setVisibility(View.VISIBLE);
            return;
        }
        emptyMsg.setVisibility(View.GONE);
        for (Routine r : routines) {
            if (!matchesSearch(r) || !slotMatches(r)) {
                continue;
            }
            routinesList.addView(routineCard(r), new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        }
    }

    private View routineCard(Routine r) {
        Context ctx = requireContext();
        // Stitch routine card: pastel-tinted card (sky = habit, mint = medicine),
        // 36dp glass icon disc, 14px title, 11px "Type · slot · freq · dose"
        // meta, completion check on the right.
        boolean medicine = r.type == Routine.TYPE_MEDICINE;
        LinearLayout card = new LinearLayout(ctx);
        card.setOrientation(LinearLayout.HORIZONTAL);
        card.setGravity(Gravity.CENTER_VERTICAL);
        card.setBackground(ContextCompat.getDrawable(ctx, medicine
                ? R.drawable.stitch_tile_mint : R.drawable.stitch_tile_sky));
        int pad = Ui.dp(ctx, 12);
        card.setPadding(pad, Ui.dp(ctx, 12), pad, Ui.dp(ctx, 12));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.topMargin = Ui.dp(ctx, 8);
        card.setLayoutParams(lp);

        // Stitch: white 36dp icon disc; habits use the action-blue icon,
        // medicines the q3-green icon.
        int iconColor = medicine
                ? ContextCompat.getColor(ctx, R.color.q3_green)
                : ContextCompat.getColor(ctx, R.color.action);
        android.widget.ImageView icon = new android.widget.ImageView(ctx);
        icon.setImageResource(medicine ? R.drawable.ic_medicine : R.drawable.ic_habit);
        icon.setColorFilter(iconColor);
        icon.setBackground(ContextCompat.getDrawable(ctx, R.drawable.stitch_circle_white));
        int isz = Ui.dp(ctx, 36);
        icon.setPadding(Ui.dp(ctx, 9), Ui.dp(ctx, 9), Ui.dp(ctx, 9), Ui.dp(ctx, 9));
        card.addView(icon, new LinearLayout.LayoutParams(isz, isz));

        LinearLayout col = new LinearLayout(ctx);
        col.setOrientation(LinearLayout.VERTICAL);
        LinearLayout.LayoutParams clp = new LinearLayout.LayoutParams(0,
                ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        clp.leftMargin = Ui.dp(ctx, 12);
        card.addView(col, clp);

        TextView name = new TextView(ctx);
        String title = medicine && !r.medicineName.isEmpty()
                ? r.medicineName : r.name;
        name.setText(title);
        name.setTextColor(ContextCompat.getColor(ctx, R.color.text_primary));
        name.setTextSize(14);
        name.setEllipsize(android.text.TextUtils.TruncateAt.END);
        name.setMaxLines(1);
        col.addView(name);

        List<Integer> times = reminderTimes(r);
        int slot = times.isEmpty() ? 0 : slotOf(times.get(0));
        StringBuilder meta = new StringBuilder(typeLabel(r.type));
        if (slot > 0) {
            meta.append(" · ").append(slot == 1 ? "Morning" : "Evening");
        }
        meta.append(" · ").append(freqLabel(r));
        if (medicine && !r.dosage.isEmpty()) {
            meta.append(" · ").append(r.dosage).append(r.dosageUnit);
        }
        if (r.paused) {
            meta.append(" · Paused");
        }
        TextView sub = new TextView(ctx);
        sub.setText(meta.toString());
        sub.setTextColor(ContextCompat.getColor(ctx, R.color.text_secondary));
        sub.setTextSize(11);
        sub.setPadding(0, Ui.dp(ctx, 2), 0, 0);
        col.addView(sub);

        boolean allDone = dueToday(r, today) && !times.isEmpty()
                && allDoneToday(r, times);
        // Stitch: check circle in action blue when all today's occurrences are
        // done, faded gray otherwise (image resource + tint, not a background).
        android.widget.ImageView check = new android.widget.ImageView(ctx);
        check.setImageResource(R.drawable.stitch_check_circle);
        check.setColorFilter(ContextCompat.getColor(ctx, allDone ? R.color.action
                : R.color.text_secondary));
        check.setAlpha(allDone ? 1f : 0.45f);
        LinearLayout.LayoutParams clp2 =
                new LinearLayout.LayoutParams(Ui.dp(ctx, 24), Ui.dp(ctx, 24));
        clp2.leftMargin = Ui.dp(ctx, 12);
        card.addView(check, clp2);

        card.setOnClickListener(v -> routineMenu(r));
        return card;
    }

    /** Every due occurrence of {@code r} on today is completed. */
    private boolean allDoneToday(Routine r, List<Integer> times) {
        for (int tod : times) {
            RoutineOccurrence ex = db().routineDao().occurrenceSync(r.id, today, tod);
            if (ex == null || ex.status != RoutineOccurrence.STATUS_COMPLETED) {
                return false;
            }
        }
        return true;
    }

    private void routineMenu(Routine r) {
        Context ctx = requireContext();
        String[] actions = {"Edit", "Delete"};
        new AlertDialog.Builder(ctx)
                .setTitle(r.name)
                .setItems(actions, (d, which) -> {
                    if (which == 0) {
                        showRoutineForm(r);
                    } else {
                        confirmDelete(r);
                    }
                })
                .show();
    }

    private TextView chip(Context ctx, String text, int colorRes) {
        TextView c = new TextView(ctx);
        c.setText(text);
        c.setTextSize(11);
        c.setTypeface(null, Typeface.BOLD);
        c.setTextColor(ContextCompat.getColor(ctx, colorRes));
        c.setPadding(Ui.dp(ctx, 10), Ui.dp(ctx, 4), Ui.dp(ctx, 10), Ui.dp(ctx, 4));
        c.setBackground(ContextCompat.getDrawable(ctx, R.drawable.chip_glass));
        return c;
    }

    private void confirmDelete(Routine r) {
        Dialogs.confirm(requireContext(), R.string.action_delete, R.string.msg_delete_routine,
                "Delete", () -> {
                    db().routineDao().clearOccurrences(r.id);
                    db().routineDao().deleteRoutineById(r.id);
                });
    }

    // ---- Add / edit form ----

    /** Open the routine form with a habit/medicine preselect (Quick Add). */
    public static void quickCreate(Context ctx, boolean medicine) {
        Routine r = new Routine();
        r.type = medicine ? Routine.TYPE_MEDICINE : Routine.TYPE_HABIT;
        showRoutineForm(ctx, r, medicine ? 1 : 0);
    }

    private void showRoutineForm(Routine existing) {
        showRoutineForm(requireContext(), existing, -1);
    }

    /**
     * @param typePreselect spinner position to preselect for new routines
     *                      (0 habit, 1 medicine; -1 = default)
     */
    private static void showRoutineForm(Context ctx, Routine existing,
                                       int typePreselect) {
        boolean editing = existing != null;
        final Routine r = editing ? existing : new Routine();

        // Stitch add_routine composer: glass card (name + notes + quick templates)
        // over a sticky dock (type / slot / repeat pills + Save CTA).
        LinearLayout root = new LinearLayout(ctx);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(Ui.dp(ctx, 16), Ui.dp(ctx, 12), Ui.dp(ctx, 16), 0);

        // Card: name, notes, templates, medicine sub-fields.
        LinearLayout card = new LinearLayout(ctx);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setBackground(ContextCompat.getDrawable(ctx, R.drawable.glass_card));
        card.setPadding(Ui.dp(ctx, 16), Ui.dp(ctx, 12), Ui.dp(ctx, 16), Ui.dp(ctx, 12));
        root.addView(card);

        EditText etName = new EditText(ctx);
        etName.setHint("e.g. Morning Hydration or Vitamin D");
        etName.setHintTextColor(ContextCompat.getColor(ctx, R.color.text_secondary));
        etName.setTextColor(ContextCompat.getColor(ctx, R.color.text_primary));
        etName.setText(r.name);
        etName.setTextSize(16);
        etName.setPadding(0, 0, 0, Ui.dp(ctx, 8));
        card.addView(etName);

        EditText etInstr = new EditText(ctx);
        etInstr.setHint("Add dosage, target, or quick steps...");
        etInstr.setHintTextColor(ContextCompat.getColor(ctx, R.color.text_secondary));
        etInstr.setTextColor(ContextCompat.getColor(ctx, R.color.text_primary));
        etInstr.setText(r.instructions);
        etInstr.setMinLines(2);
        etInstr.setTextSize(14);
        card.addView(etInstr);

        // One-tap template chips.
        LinearLayout templateRow = new LinearLayout(ctx);
        templateRow.setOrientation(LinearLayout.HORIZONTAL);
        LinearLayout.LayoutParams tplLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        tplLp.topMargin = Ui.dp(ctx, 12);
        card.addView(templateRow, tplLp);

        // Medicine-only sub-fields (revealed when the type pill = Medicine).
        final boolean[] isMedicine = {r.type == Routine.TYPE_MEDICINE};
        final LinearLayout medBox = new LinearLayout(ctx);
        medBox.setOrientation(LinearLayout.VERTICAL);
        LinearLayout.LayoutParams medLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        medLp.topMargin = Ui.dp(ctx, 8);
        card.addView(medBox, medLp);
        final EditText etMedName = labeledInput(ctx, medBox, "Medicine name");
        etMedName.setText(r.medicineName);
        final EditText etDose = labeledInput(ctx, medBox, "Dosage");
        etDose.setText(r.dosage);
        final EditText etDoseUnit = labeledInput(ctx, medBox, "Dosage unit (mg, mL, ...)");
        etDoseUnit.setText(r.dosageUnit);

        // ---- Sticky dock: type pills, slot pills, repeat pills + Save. ----
        LinearLayout dock = new LinearLayout(ctx);
        dock.setOrientation(LinearLayout.VERTICAL);
        dock.setBackground(ContextCompat.getDrawable(ctx, R.drawable.glass_card));
        dock.setPadding(Ui.dp(ctx, 16), Ui.dp(ctx, 12), Ui.dp(ctx, 16), Ui.dp(ctx, 12));
        LinearLayout.LayoutParams dockLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        dockLp.topMargin = Ui.dp(ctx, 12);
        root.addView(dock, dockLp);

        // Row 1: Habit / Medicine.
        final List<TextView> typePills =
                pillRow(ctx, dock, new String[]{"Habit", "Medicine"});
        final Runnable retintType = () -> tintPills(typePills, isMedicine[0] ? 1 : 0);
        for (int i = 0; i < typePills.size(); i++) {
            final int pos = i;
            typePills.get(i).setOnClickListener(v -> {
                isMedicine[0] = pos == 1;
                medBox.setVisibility(pos == 1 ? View.VISIBLE : View.GONE);
                retintType.run();
            });
        }
        retintType.run();
        medBox.setVisibility(isMedicine[0] ? View.VISIBLE : View.GONE);
        if (typePreselect >= 0) {
            isMedicine[0] = typePreselect == 1;
            medBox.setVisibility(isMedicine[0] ? View.VISIBLE : View.GONE);
            retintType.run();
        }

        // Row 2: time-of-day slot chips (toggle reminder times).
        final int[] slotToggles = new int[4];
        int initialMask = slotSelFromTimes(r);
        for (int i = 0; i < 4; i++) {
            slotToggles[i] = (initialMask & (1 << i)) != 0 ? 1 : 0;
        }
        final List<TextView> slotPills = pillRow(ctx, dock,
                new String[]{"Morning", "Afternoon", "Evening", "Bedtime"});
        for (int i = 0; i < slotPills.size(); i++) {
            final int s = i;
            slotPills.get(i).setOnClickListener(v -> {
                slotToggles[s] = slotToggles[s] == 1 ? 0 : 1;
                repaintSlotPills(ctx, slotPills, slotToggles);
            });
        }
        repaintSlotPills(ctx, slotPills, slotToggles);

        // Row 3: repeat pills (left) + Save CTA (right, terracotta full pill).
        LinearLayout freqRow = new LinearLayout(ctx);
        freqRow.setOrientation(LinearLayout.HORIZONTAL);
        freqRow.setGravity(Gravity.CENTER_VERTICAL);
        LinearLayout.LayoutParams freqLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        freqLp.topMargin = Ui.dp(ctx, 8);
        dock.addView(freqRow, freqLp);
        LinearLayout freqPillBox = new LinearLayout(ctx);
        freqPillBox.setOrientation(LinearLayout.HORIZONTAL);
        LinearLayout.LayoutParams fpbLp = new LinearLayout.LayoutParams(0,
                ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        freqRow.addView(freqPillBox, fpbLp);
        final List<TextView> freqPills =
                pillRow(ctx, freqPillBox, new String[]{"Daily", "Weekdays", "Custom"});
        TextView save = new TextView(ctx);
        save.setText("Save");
        save.setTextColor(ContextCompat.getColor(ctx, R.color.on_action));
        save.setTextSize(13);
        save.setTypeface(null, Typeface.BOLD);
        save.setGravity(Gravity.CENTER);
        save.setBackground(ContextCompat.getDrawable(ctx, R.drawable.stitch_action_pill));
        // Terracotta primary CTA (stitch "Save routine"): tint the action pill
        // to the shared secondary color.
        save.setBackgroundTintList(android.content.res.ColorStateList.valueOf(
                ContextCompat.getColor(ctx, R.color.secondary)));
        android.graphics.drawable.Drawable checkD =
                ContextCompat.getDrawable(ctx, R.drawable.ic_check);
        if (checkD != null) {
            checkD.setColorFilter(new android.graphics.PorterDuffColorFilter(
                    ContextCompat.getColor(ctx, R.color.on_action),
                    android.graphics.PorterDuff.Mode.SRC_ATOP));
        }
        save.setCompoundDrawables(checkD, null, null, null);
        save.setCompoundDrawablePadding(Ui.dp(ctx, 4));
        save.setPadding(Ui.dp(ctx, 18), Ui.dp(ctx, 10), Ui.dp(ctx, 22), Ui.dp(ctx, 10));
        LinearLayout.LayoutParams saveLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        saveLp.leftMargin = Ui.dp(ctx, 8);
        freqRow.addView(save, saveLp);

        // Detail row (revealed by repeat choice): day picker / interval / custom times.
        final LinearLayout weekRow = weekDaysRow(ctx, r.weekdays);
        final EditText etInterval = labeledNumber(ctx, dock, "Every N days");
        etInterval.setText(r.intervalDays > 0 ? String.valueOf(r.intervalDays) : "1");
        final EditText etTimes = labeledInput(ctx, dock, "Custom reminder times (HH:mm)");
        etTimes.setText(extraTimesCsv(r, initialMask));
        dock.addView(weekRow);

        // Pill mapping: 0 Daily, 1 Weekdays (REP_WEEKDAYS + day mask),
        // 2 Custom (REP_CUSTOM every N days). Monthly routines keep their mode
        // unless the user explicitly taps a repeat pill.
        final int[] freqSel = {freqIndex(r) == 1 ? 1 : (freqIndex(r) == 0 ? 0 : 2)};
        final boolean[] freqTouched = {false};
        final Runnable refreshFreq = () -> {
            int f = freqSel[0];
            weekRow.setVisibility(f == 1 ? View.VISIBLE : View.GONE);
            etInterval.setVisibility(f == 2 ? View.VISIBLE : View.GONE);
            etTimes.setVisibility(f == 2 ? View.VISIBLE : View.GONE);
            tintPills(freqPills, f);
        };
        for (int i = 0; i < freqPills.size(); i++) {
            final int f = i;
            freqPills.get(i).setOnClickListener(v -> {
                freqSel[0] = f;
                freqTouched[0] = true;
                refreshFreq.run();
            });
        }
        refreshFreq.run();

        // Templates fill name + notes (stitch one-tap chips).
        addTemplate(ctx, templateRow, "+ Hydration", "Morning Hydration (500ml)", etName, etInstr);
        addTemplate(ctx, templateRow, "+ Vitamin D", "Vitamin D3 · 1 tab", etName, etInstr);
        addTemplate(ctx, templateRow, "+ Stretch", "10m Mobility Stretch", etName, etInstr);

        ScrollView sv = new ScrollView(ctx);
        sv.addView(root, new ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        final AlertDialog dialog = new AlertDialog.Builder(ctx)
                .setTitle(editing ? "Edit routine" : "Add routine")
                .setView(sv)
                .setNegativeButton(android.R.string.cancel, null)
                .create();

        save.setOnClickListener(v -> {
            String nm = etName.getText().toString().trim();
            if (nm.isEmpty()) {
                etName.setError("Required");
                return;
            }
            // Assemble reminder times: slot defaults + any custom extras.
            List<Integer> times = new ArrayList<>();
            String[] slotTimes = {"07:00", "14:00", "18:00", "21:30"};
            for (int i = 0; i < 4; i++) {
                if (slotToggles[i] == 1) {
                    times.add(parseHhmm(slotTimes[i]));
                }
            }
            for (int t : csvToTimesList(etTimes.getText().toString())) {
                if (!times.contains(t)) {
                    times.add(t);
                }
            }
            r.name = nm;
            r.type = isMedicine[0] ? Routine.TYPE_MEDICINE : Routine.TYPE_HABIT;
            // Repeat pills map to: 0 Daily, 1 Weekdays (REP_WEEKDAYS + day mask
            // from weekRow), 2 Custom (REP_CUSTOM every N days). If the user
            // never tapped a pill, the stored repeat mode (including monthly)
            // is preserved untouched.
            if (freqTouched[0]) {
                switch (freqSel[0]) {
                    case 1:
                        r.repeatMode = Routine.REP_WEEKDAYS;
                        r.weekdays = readMask(weekRow);
                        break;
                    case 2:
                        r.repeatMode = Routine.REP_CUSTOM;
                        r.intervalDays = clampInt(etInterval.getText().toString(), 1, 365);
                        break;
                    default:
                        r.repeatMode = Routine.REP_DAILY;
                }
            } else if (r.repeatMode == Routine.REP_MONTHLY) {
                // Untouched: keep the stored monthly day (no editor in the UI).
                r.monthlyDay = Math.max(1, Math.min(31, r.monthlyDay));
            }
            r.reminderTimesJson = timesToJson(times);
            r.medicineName = etMedName.getText().toString().trim();
            r.dosage = etDose.getText().toString().trim();
            r.dosageUnit = etDoseUnit.getText().toString().trim();
            r.instructions = etInstr.getText().toString().trim();
            r.updatedAt = System.currentTimeMillis();
            RoutineDao dao = com.agami.dailyplanner.AgamiApp.get().db().routineDao();
            if (editing) {
                dao.updateRoutine(r);
            } else {
                dao.insertRoutine(r);
            }
            dialog.dismiss();
        });

        dialog.show();
    }

    /** Map a routine's reminder times onto the 4 stitch slot bits. */
    private static int slotSelFromTimes(Routine r) {
        int mask = 0;
        for (int t : reminderTimes(r)) {
            int h = t / 60;
            int bit = (h < 12) ? 0 : (h < 17 ? 1 : (h < 20 ? 2 : 3));
            mask |= (1 << bit);
        }
        return mask;
    }

    /** Times not covered by the given slot bits (for the "custom times" editor). */
    private static String extraTimesCsv(Routine r, int slotMask) {
        StringBuilder sb = new StringBuilder();
        for (int t : reminderTimes(r)) {
            int h = t / 60;
            int bit = (h < 12) ? 0 : (h < 17 ? 1 : (h < 20 ? 2 : 3));
            if ((slotMask & (1 << bit)) == 0) {
                if (sb.length() > 0) {
                    sb.append(", ");
                }
                sb.append(fmtTime(t));
            }
        }
        return sb.toString();
    }

    private static void repaintSlotPills(Context ctx, List<TextView> pills, int[] toggles) {
        for (int j = 0; j < pills.size(); j++) {
            TextView p = pills.get(j);
            boolean on = toggles[j] == 1;
            p.setBackground(ContextCompat.getDrawable(ctx,
                    on ? R.drawable.stitch_chip_solid : R.drawable.stitch_pill_glass));
            p.setTextColor(ContextCompat.getColor(ctx,
                    on ? R.color.on_action : R.color.text_primary));
        }
    }

    /** Builds a row of pill chips (glass, untinted) and returns them for tinting. */
    private static List<TextView> pillRow(Context ctx, LinearLayout parent, String[] labels) {
        List<TextView> pills = new ArrayList<>();
        LinearLayout row = new LinearLayout(ctx);
        row.setOrientation(LinearLayout.HORIZONTAL);
        if (parent.getChildCount() > 0) {
            LinearLayout.LayoutParams rowLp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            rowLp.topMargin = Ui.dp(ctx, 8);
            parent.addView(row, rowLp);
        } else {
            parent.addView(row);
        }
        for (int i = 0; i < labels.length; i++) {
            TextView p = new TextView(ctx);
            p.setText(labels[i]);
            p.setTextSize(12);
            p.setTypeface(null, Typeface.BOLD);
            p.setGravity(Gravity.CENTER);
            p.setBackground(ContextCompat.getDrawable(ctx, R.drawable.stitch_pill_glass));
            int hpad = Ui.dp(ctx, 12);
            p.setPadding(hpad, Ui.dp(ctx, 8), hpad, Ui.dp(ctx, 8));
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            if (i > 0) {
                lp.leftMargin = Ui.dp(ctx, 8);
            }
            row.addView(p, lp);
            pills.add(p);
        }
        return pills;
    }

    /** Tints the pill at {@code active} solid (action) and the rest glass. */
    private static void tintPills(List<TextView> pills, int active) {
        for (int i = 0; i < pills.size(); i++) {
            TextView p = pills.get(i);
            boolean on = i == active;
            p.setBackground(ContextCompat.getDrawable(p.getContext(),
                    on ? R.drawable.stitch_chip_solid : R.drawable.stitch_pill_glass));
            p.setTextColor(ContextCompat.getColor(p.getContext(),
                    on ? R.color.on_action : R.color.text_primary));
        }
    }

    /** A one-tap template chip that fills the name + notes fields. */
    private static void addTemplate(Context ctx, LinearLayout parent, String label,
                                    String value, EditText name, EditText notes) {
        TextView c = new TextView(ctx);
        c.setText(label);
        c.setTextSize(11);
        c.setTypeface(null, Typeface.BOLD);
        c.setGravity(Gravity.CENTER);
        c.setBackground(ContextCompat.getDrawable(ctx, R.drawable.stitch_pill_glass));
        int hpad = Ui.dp(ctx, 10);
        c.setPadding(hpad, Ui.dp(ctx, 6), hpad, Ui.dp(ctx, 6));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        if (parent.getChildCount() > 0) {
            lp.leftMargin = Ui.dp(ctx, 8);
        }
        parent.addView(c, lp);
        c.setOnClickListener(v -> {
            name.setText(value);
            name.requestFocus();
        });
    }

    private static List<Integer> csvToTimesList(String csv) {
        List<Integer> out = new ArrayList<>();
        String json = csvToTimesJson(csv);
        try {
            org.json.JSONArray arr = new org.json.JSONArray(json);
            for (int i = 0; i < arr.length(); i++) {
                out.add(arr.getInt(i));
            }
        } catch (Exception ignored) {
        }
        return out;
    }

    private static String timesToJson(List<Integer> times) {
        StringBuilder sb = new StringBuilder("[");
        for (int i = 0; i < times.size(); i++) {
            if (i > 0) {
                sb.append(',');
            }
            sb.append(times.get(i));
        }
        sb.append(']');
        return sb.toString();
    }

    private static void applyFrequency(Routine r, int freqPos, LinearLayout weekRow, String monthDay, String interval) {
        switch (freqPos) {
            case 0:
                r.repeatMode = Routine.REP_DAILY;
                break;
            case 1:
                r.repeatMode = Routine.REP_WEEKLY;
                r.weekdays = readMask(weekRow);
                break;
            case 2:
                r.repeatMode = Routine.REP_MONTHLY;
                r.monthlyDay = clampInt(monthDay, 1, 31);
                break;
            case 3:
            default:
                r.repeatMode = Routine.REP_CUSTOM;
                r.intervalDays = clampInt(interval, 1, 365);
                break;
        }
    }

    private static int freqIndex(Routine r) {
        switch (r.repeatMode) {
            case Routine.REP_WEEKLY:
            case Routine.REP_WEEKDAYS:
                return 1;
            case Routine.REP_MONTHLY:
                return 2;
            case Routine.REP_CUSTOM:
                return 3;
            default:
                return 0;
        }
    }

    // ---- Recurrence helpers ----

    private static boolean dueToday(Routine r, long epochDay) {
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
            case Routine.REP_WEEKDAYS:
                int dow = (int) ((epochDay + 4) % 7); // 0=Sun..6=Sat
                int monIndex = (dow == 0) ? 6 : dow - 1;
                return (r.weekdays & (1 << monIndex)) != 0;
            case Routine.REP_MONTHLY:
                int md = LocalDate.ofEpochDay(epochDay).getDayOfMonth();
                return md == r.monthlyDay;
            case Routine.REP_CUSTOM: {
                int interval = Math.max(1, r.intervalDays);
                // No explicit start date: anchor the interval to the LOCAL
                // day the routine was created (createdAt/86400000L is a UTC
                // day, which drifts at the midnight boundary), otherwise
                // every day would qualify.
                long base = r.startDateEpochDay > 0 ? r.startDateEpochDay
                        : LocalDate.ofInstant(java.time.Instant.ofEpochMilli(r.createdAt),
                                java.time.ZoneId.systemDefault()).toEpochDay();
                return base > 0 && (epochDay - base) % interval == 0;
            }
            default:
                return false;
        }
    }

    private static List<Integer> reminderTimes(Routine r) {
        List<Integer> out = new ArrayList<>();
        try {
            JSONArray arr = new JSONArray(r.reminderTimesJson == null ? "[]" : r.reminderTimesJson);
            for (int i = 0; i < arr.length(); i++) {
                out.add(arr.getInt(i));
            }
        } catch (Exception ignored) {
        }
        return out;
    }

    private static String reminderTimesCsv(Routine r) {
        StringBuilder sb = new StringBuilder();
        List<Integer> times = reminderTimes(r);
        for (int i = 0; i < times.size(); i++) {
            if (i > 0) {
                sb.append(", ");
            }
            sb.append(fmtTime(times.get(i)));
        }
        return sb.toString();
    }

    private static String csvToTimesJson(String csv) {
        StringBuilder out = new StringBuilder("[");
        boolean first = true;
        for (String raw : csv.split(",")) {
            String t = raw.trim();
            if (t.isEmpty()) {
                continue;
            }
            int minutes = parseHhmm(t);
            if (minutes < 0) {
                continue;
            }
            if (!first) {
                out.append(",");
            }
            out.append(minutes);
            first = false;
        }
        out.append("]");
        return out.toString();
    }

    private static int parseHhmm(String t) {
        String[] parts = t.split(":");
        try {
            int h = Integer.parseInt(parts[0].trim());
            int m = parts.length > 1 ? Integer.parseInt(parts[1].trim()) : 0;
            if (h < 0 || h > 23 || m < 0 || m > 59) {
                return -1;
            }
            return h * 60 + m;
        } catch (Exception e) {
            return -1;
        }
    }

    private static String fmtTime(int minutesOfDay) {
        int h = minutesOfDay / 60;
        int m = minutesOfDay % 60;
        return String.format("%02d:%02d", h, m);
    }

    private static String typeLabel(int type) {
        return type == Routine.TYPE_MEDICINE ? "Medicine" : "Habit";
    }

    private static String freqLabel(Routine r) {
        switch (r.repeatMode) {
            case Routine.REP_DAILY:
                return "Daily";
            case Routine.REP_WEEKLY:
            case Routine.REP_WEEKDAYS:
                return "On " + maskToDays(r.weekdays);
            case Routine.REP_MONTHLY:
                return "Monthly, day " + r.monthlyDay;
            case Routine.REP_CUSTOM:
                return "Every " + r.intervalDays + " days";
            default:
                return "Daily";
        }
    }

    private static final String[] DOW_SHORT = {"Mon", "Tue", "Wed", "Thu", "Fri", "Sat", "Sun"};

    private static String maskToDays(int mask) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < 7; i++) {
            if ((mask & (1 << i)) != 0) {
                if (sb.length() > 0) {
                    sb.append(", ");
                }
                sb.append(DOW_SHORT[i]);
            }
        }
        return sb.length() == 0 ? "no days" : sb.toString();
    }

    // ---- View builders ----

    private static LinearLayout weekDaysRow(Context ctx, int mask) {
        LinearLayout row = new LinearLayout(ctx);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setPadding(0, Ui.dp(ctx, 8), 0, 0);
        for (int i = 0; i < 7; i++) {
            final boolean on = (mask & (1 << i)) != 0;
            final TextView t = new TextView(ctx);
            t.setText(DOW_SHORT[i].substring(0, 3));
            t.setTextSize(13);
            t.setTypeface(null, Typeface.NORMAL);
            int w = Ui.dp(ctx, 42);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(w, w);
            if (i > 0) {
                lp.leftMargin = Ui.dp(ctx, 4);
            }
            t.setGravity(Gravity.CENTER);
            t.setBackgroundColor(on
                    ? ContextCompat.getColor(ctx, R.color.action)
                    : ContextCompat.getColor(ctx, R.color.glass_bg_alt));
            t.setTextColor(ContextCompat.getColor(ctx, on ? R.color.white : R.color.text_primary));
            t.setClickable(true);
            t.setFocusable(true);
            // Primary (single-arg) tag: avoids the setTag(int key, ...) overload,
            // which requires an application resource-id key.
            t.setTag(on);
            t.setOnClickListener(v -> {
                boolean next = !Boolean.TRUE.equals(v.getTag());
                t.setTag(next);
                t.setBackgroundColor(next
                        ? ContextCompat.getColor(ctx, R.color.action)
                        : ContextCompat.getColor(ctx, R.color.glass_bg_alt));
                t.setTextColor(ContextCompat.getColor(ctx, next ? R.color.white : R.color.text_primary));
            });
            row.addView(t, lp);
        }
        return row;
    }

    private static int readMask(LinearLayout weekRow) {
        int mask = 0;
        for (int i = 0; i < weekRow.getChildCount(); i++) {
            if (Boolean.TRUE.equals(weekRow.getChildAt(i).getTag())) {
                mask |= (1 << i);
            }
        }
        return mask;
    }

    private static void syncVisibility(int freqPos, LinearLayout weekRow, EditText monthDay, EditText interval) {
        weekRow.setVisibility(freqPos == 1 ? View.VISIBLE : View.GONE);
        monthDay.setVisibility(freqPos == 2 ? View.VISIBLE : View.GONE);
        interval.setVisibility(freqPos == 3 ? View.VISIBLE : View.GONE);
    }

    private static EditText labeledInput(Context ctx, LinearLayout parent, String label) {
        TextView tv = new TextView(ctx);
        tv.setText(label);
        tv.setTextColor(ContextCompat.getColor(ctx, R.color.text_secondary));
        tv.setTextSize(13);
        tv.setTypeface(null, Typeface.NORMAL);
        tv.setPadding(0, Ui.dp(ctx, 8), 0, Ui.dp(ctx, 2));
        parent.addView(tv);
        EditText et = new EditText(ctx);
        et.setPadding(0, 0, 0, Ui.dp(ctx, 4));
        et.setTextSize(15);
        parent.addView(et);
        return et;
    }

    private static EditText labeledNumber(Context ctx, LinearLayout parent, String label) {
        EditText et = labeledInput(ctx, parent, label);
        et.setInputType(android.text.InputType.TYPE_CLASS_NUMBER);
        return et;
    }

    private static Spinner labeledSpinner(Context ctx, LinearLayout parent, String label, String[] options) {
        TextView tv = new TextView(ctx);
        tv.setText(label);
        tv.setTextColor(ContextCompat.getColor(ctx, R.color.text_secondary));
        tv.setTextSize(13);
        tv.setTypeface(null, Typeface.NORMAL);
        tv.setPadding(0, Ui.dp(ctx, 8), 0, Ui.dp(ctx, 2));
        parent.addView(tv);
        Spinner sp = new Spinner(ctx);
        sp.setAdapter(new ArrayAdapter<>(ctx, android.R.layout.simple_spinner_dropdown_item, options));
        parent.addView(sp);
        return sp;
    }

    private static int clampInt(String s, int min, int max) {
        int v;
        try {
            v = Integer.parseInt(s.trim());
        } catch (Exception e) {
            return min;
        }
        return Math.max(min, Math.min(max, v));
    }
}
