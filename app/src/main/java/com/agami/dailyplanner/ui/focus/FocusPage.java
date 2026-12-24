package com.agami.dailyplanner.ui.focus;

import android.app.AlertDialog;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Typeface;
import android.graphics.Paint;
import android.graphics.RectF;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.util.AttributeSet;
import android.util.TypedValue;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.ImageButton;
import android.widget.LinearLayout;
import android.widget.RadioButton;
import android.widget.RadioGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.agami.dailyplanner.R;
import com.agami.dailyplanner.data.TimerMath;
import com.agami.dailyplanner.data.dao.FocusDao;
import com.agami.dailyplanner.data.entity.FocusSession;
import com.agami.dailyplanner.ui.kit.AgamiFragment;
import com.agami.dailyplanner.ui.kit.Ui;

import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

/**
 * Focus timer screen. The timer is wall-clock based: an in-progress session is
 * a {@link FocusSession} row holding (plannedMinutes, startedAt,
 * activeDurationMs) and remaining time is derived via {@link TimerMath}, so
 * backgrounding the app, rotating, or restarting the process never loses or
 * resets time. Because {@link FocusDao} has no UPDATE statements, mid-flight
 * changes are persisted with a delete + re-insert of the active row.
 *
 * <p>Row conventions:
 * <ul>
 *   <li>running  : startedAt &gt; 0, endedAt = 0, activeDurationMs = prior stretches</li>
 *   <li>paused   : startedAt = 0,  endedAt = 0, activeDurationMs = total active</li>
 *   <li>final    : endedAt &gt; 0, status COMPLETED / STOPPED</li>
 * </ul>
 */
public class FocusPage extends AgamiFragment {

    private static final String KEY_ACTIVE_ID = "focus_active_id";
    private static final String[] PRESETS = {"5", "10", "15", "20", "25", "30", "45", "60"};
    private static final int CUSTOM_INDEX = PRESETS.length; // "Custom…"
    private static final DateTimeFormatter WHEN = DateTimeFormatter.ofPattern("d MMM, HH:mm");

    // Wall-clock timer state
    private long activeId;        // 0 = no in-progress row
    private long plannedMs;
    private long startedAt;       // 0 = not in an active stretch
    private long accumulatedMs;
    private boolean running;
    private int activeType = FocusSession.TYPE_FOCUS;
    private String taskLabel = "";
    /** Wall-clock start of this session (kept even across pauses). */
    private long sessionAnchor;

    private final Handler handler = new Handler(Looper.getMainLooper());
    private final Runnable ticker = new Runnable() {
        @Override
        public void run() {
            if (running && isResumedNow() && getView() != null) {
                refreshTime();
                if (running) {
                    handler.postDelayed(this, 500L);
                }
            }
        }
    };

    // Views
    private TextView labelView;
    private TextView timeView;
    private TextView statusView;
    private FrameLayout progressHost;
    private FocusRingView progressView;
    private com.google.android.material.button.MaterialButton startBtn;
    private View pauseBtn;
    private View stopBtn;
    private View resetBtn;
    private View transportRow;
    private View dial;
    private TextView headerTodayView;
    private TextView sessionsPill;
    private TextView modeFocusPill;
    private TextView modeShortPill;
    private TextView modeLongPill;
    private TextView preset15;
    private TextView preset25;
    private TextView preset45;
    private TextView preset60;
    private View minusBtn;
    private View plusBtn;
    private View sessionsAnchor;
    private RecyclerView list;
    private View emptyView;
    private SessionAdapter adapter;

    @Override
    public View onCreateView(@NonNull LayoutInflater inf, ViewGroup parent, Bundle s) {
        View v = inf.inflate(R.layout.focus_page, parent, false);
        labelView = v.findViewById(R.id.focus_task_label);
        timeView = v.findViewById(R.id.focus_time);
        statusView = v.findViewById(R.id.focus_status);
        // The ring view is added into a plain holder (focus_progress): a nested
        // class can't be referenced directly in a layout tag.
        progressHost = v.findViewById(R.id.focus_progress);
        progressView = new FocusRingView(v.getContext());
        progressHost.addView(progressView, new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.MATCH_PARENT));
        startBtn = v.findViewById(R.id.focus_start);
        pauseBtn = v.findViewById(R.id.focus_pause);
        stopBtn = v.findViewById(R.id.focus_stop);
        resetBtn = v.findViewById(R.id.focus_reset);
        transportRow = v.findViewById(R.id.focus_transport);
        headerTodayView = v.findViewById(R.id.focus_header_today);
        sessionsPill = v.findViewById(R.id.focus_sessions_pill);
        modeFocusPill = v.findViewById(R.id.focus_mode_focus);
        modeShortPill = v.findViewById(R.id.focus_mode_short);
        modeLongPill = v.findViewById(R.id.focus_mode_long);
        preset15 = v.findViewById(R.id.focus_preset_15);
        preset25 = v.findViewById(R.id.focus_preset_25);
        preset45 = v.findViewById(R.id.focus_preset_45);
        preset60 = v.findViewById(R.id.focus_preset_60);
        minusBtn = v.findViewById(R.id.focus_minus);
        plusBtn = v.findViewById(R.id.focus_plus);
        emptyView = v.findViewById(R.id.focus_empty);
        sessionsAnchor = v.findViewById(R.id.focus_sessions_anchor);
        list = v.findViewById(R.id.focus_sessions);
        list.setLayoutManager(new LinearLayoutManager(v.getContext()));
        adapter = new SessionAdapter();
        list.setAdapter(adapter);

        startBtn.setOnClickListener(x -> startTapped());
        pauseBtn.setOnClickListener(x -> pauseTapped());
        stopBtn.setOnClickListener(x -> stopTapped());
        resetBtn.setOnClickListener(x -> resetTapped());
        dial = v.findViewById(R.id.focus_dial);
        // Tap the dial to start (or toggle the pause on the open session).
        dial.setOnClickListener(x -> {
            if (running) {
                pauseTapped();
            } else {
                startTapped();
            }
        });
        v.findViewById(R.id.focus_history).setOnClickListener(x -> scrollToShowSessions());
        v.findViewById(R.id.focus_tune).setOnClickListener(x -> goToSettings());
        // Stitch "1-tap Done": one tap finalizes the open session as completed
        // (a deliberate "mark done" as opposed to the pause/stop transport).
        v.findViewById(R.id.focus_done_task).setOnClickListener(x -> doneTapped());

        modeFocusPill.setOnClickListener(x -> selectMode(0));
        modeShortPill.setOnClickListener(x -> selectMode(1));
        modeLongPill.setOnClickListener(x -> selectMode(2));
        preset15.setOnClickListener(x -> pickPreset(15));
        preset25.setOnClickListener(x -> pickPreset(25));
        preset45.setOnClickListener(x -> pickPreset(45));
        preset60.setOnClickListener(x -> pickPreset(60));
        minusBtn.setOnClickListener(x -> nudgePreset(-5));
        plusBtn.setOnClickListener(x -> nudgePreset(+5));
        paintModes(v);
        paintPresets(v);

        activeId = s != null ? s.getLong(KEY_ACTIVE_ID, 0L) : 0L;
        rehydrate();
        updateLabel();
        refreshTime();
        refreshButtons();
        return v;
    }

    @Override
    public void onViewCreated(@NonNull View view, Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        db().focusDao().allSessions().observe(getViewLifecycleOwner(), sessions -> {
            if (sessions == null || list == null) {
                return;
            }
            adapter.submit(sessions);
            refreshTotals(sessions);
        });
    }

    @Override
    public void onResume() {
        super.onResume();
        refreshTime();
        if (running) {
            startTicker();
        }
    }

    @Override
    public void onPause() {
        stopTicker();
        super.onPause();
    }

    @Override
    public void onSaveInstanceState(@NonNull Bundle out) {
        super.onSaveInstanceState(out);
        out.putLong(KEY_ACTIVE_ID, activeId);
    }

    @Override
    public void onDestroyView() {
        stopTicker();
        super.onDestroyView();
    }

    // ------------------------------------------------------------------
    // Timer state machine
    // ------------------------------------------------------------------

    /**
     * Restore the in-flight session from its DB row after view/process death.
     * When activeId survives (config change) use it; otherwise adopt the most
     * recent still-open row so a process kill doesn't orphan a running timer.
     */
    private void rehydrate() {
        plannedMs = 0L;
        startedAt = 0L;
        accumulatedMs = 0L;
        running = false;
        activeType = FocusSession.TYPE_FOCUS;
        taskLabel = "";
        sessionAnchor = 0L;
        // Adopt any still-open row (focus or break), not just focus sessions:
        // a break row left open by a process kill would otherwise be orphaned.
        List<FocusSession> recent = db().focusDao().recentAny(5);
        FocusSession target = null;
        for (FocusSession row : recent) {
            if (row.id == activeId) {
                target = row;
                break;
            }
        }
        if (target == null && activeId == 0L) {
            for (FocusSession row : recent) {
                if (row.endedAt == 0L && row.status != FocusSession.STATUS_COMPLETED) {
                    target = row;
                    activeId = row.id;
                    break;
                }
            }
        }
        if (target == null) {
            activeId = 0L;
            return;
        }
        if (target.endedAt > 0L) {
            activeId = 0L; // was finalized before death
            return;
        }
        activeId = target.id;
        activeType = target.type;
        plannedMs = target.plannedMinutes * 60000L;
        sessionAnchor = target.startedAt > 0L ? target.startedAt : target.createdAt;
        taskLabel = target.label == null ? "" : target.label;
        if (target.startedAt > 0L) {
            // The stretch was live when the process died: the wall clock keeps
            // counting, so resume it as still running.
            startedAt = target.startedAt;
            accumulatedMs = target.activeDurationMs;
            running = true;
        } else {
            accumulatedMs = target.activeDurationMs;
        }
    }

    private void startTapped() {
        // Resume only a session of the same kind the user selected: tapping
        // "Focus" after a stale/paused break session (or vice versa) must
        // start the new kind, not silently resume the old timer.
        boolean wantBreak = modeIndex != MODE_FOCUS;
        boolean openBreak = activeType == FocusSession.TYPE_BREAK;
        if (plannedMs > 0L && wantBreak == openBreak) {
            resumeSession();
            return;
        }
        // A different kind than the open session: abandon the in-progress row
        // (so we never leave two open rows) before starting the new kind.
        if (plannedMs > 0L && activeId != 0L) {
            db().focusDao().deleteSession(activeId);
            activeId = 0L;
        }
        // Break modes start their fixed duration directly; focus falls
        // back to the setup dialog for a custom label/duration.
        if (modeIndex == MODE_SHORT_BREAK) {
            startNew(BREAK_SHORT_MIN, "Short break", FocusSession.TYPE_BREAK);
            return;
        }
        if (modeIndex == MODE_LONG_BREAK) {
            startNew(BREAK_LONG_MIN, "Long break", FocusSession.TYPE_BREAK);
            return;
        }
        showSetupDialog(FocusSession.TYPE_FOCUS);
    }

    private void resumeSession() {
        if (running) {
            return;
        }
        startedAt = System.currentTimeMillis();
        running = true;
        startTicker();
        refreshTime();
        refreshButtons();
    }

    private void pauseTapped() {
        if (!running) {
            return;
        }
        long now = System.currentTimeMillis();
        accumulatedMs = TimerMath.accumulatedOnPause(startedAt, accumulatedMs, now);
        startedAt = 0L;
        running = false;
        stopTicker();
        persistActiveRow();
        refreshTime();
        refreshButtons();
    }

    /** Save the current session as finished (completed or early-stop). */
    private void stopTapped() {
        if (activeId == 0L && plannedMs == 0L) {
            return;
        }
        long now = System.currentTimeMillis();
        long finalActive = running ? TimerMath.accumulatedOnPause(startedAt, accumulatedMs, now) : accumulatedMs;
        boolean completed = plannedMs > 0L && finalActive + 5000L >= plannedMs;
        FocusDao dao = db().focusDao();
        if (activeId != 0L) {
            dao.deleteSession(activeId);
        }
        FocusSession row = newRow(finalActive,
                sessionAnchor > 0L ? sessionAnchor : (startedAt > 0L ? startedAt : now),
                now, completed ? FocusSession.STATUS_COMPLETED : FocusSession.STATUS_STOPPED);
        dao.insertSession(row);
        activeId = 0L;
        activeType = FocusSession.TYPE_FOCUS;
        plannedMs = 0L;
        accumulatedMs = 0L;
        startedAt = 0L;
        running = false;
        sessionAnchor = 0L;
        stopTicker();
        updateLabel();
        refreshTime();
        refreshButtons();
    }

    /**
     * Stitch "1-tap Done": finalize the open session as completed and clear
     * the label so the next session starts fresh. If nothing is open yet,
     * this is a no-op (there is no task to mark done).
     */
    private void doneTapped() {
        if (activeId == 0L && plannedMs == 0L) {
            return;
        }
        long now = System.currentTimeMillis();
        long finalActive = running ? TimerMath.accumulatedOnPause(startedAt, accumulatedMs, now) : accumulatedMs;
        boolean completed = plannedMs > 0L && finalActive + 5000L >= plannedMs;
        FocusDao dao = db().focusDao();
        if (activeId != 0L) {
            dao.deleteSession(activeId);
        }
        FocusSession row = newRow(finalActive,
                sessionAnchor > 0L ? sessionAnchor : (startedAt > 0L ? startedAt : now),
                now, completed ? FocusSession.STATUS_COMPLETED : FocusSession.STATUS_STOPPED);
        dao.insertSession(row);
        activeId = 0L;
        activeType = FocusSession.TYPE_FOCUS;
        plannedMs = 0L;
        accumulatedMs = 0L;
        startedAt = 0L;
        running = false;
        sessionAnchor = 0L;
        taskLabel = "";
        stopTicker();
        updateLabel();
        refreshTime();
        refreshButtons();
    }

    /** Clear the in-progress session without saving. */
    private void resetTapped() {
        if (activeId != 0L) {
            db().focusDao().deleteSession(activeId);
        }
        activeId = 0L;
        activeType = FocusSession.TYPE_FOCUS;
        plannedMs = 0L;
        accumulatedMs = 0L;
        startedAt = 0L;
        running = false;
        taskLabel = "";
        sessionAnchor = 0L;
        stopTicker();
        updateLabel();
        refreshTime();
        refreshButtons();
    }

    private void startNew(int minutes, String label, int type) {
        activeType = type;
        plannedMs = minutes * 60000L;
        accumulatedMs = 0L;
        startedAt = System.currentTimeMillis();
        sessionAnchor = startedAt;
        running = true;
        taskLabel = label;
        FocusSession row = newRow(0L, startedAt, 0L, FocusSession.STATUS_STOPPED);
        activeId = db().focusDao().insertSession(row);
        startTicker();
        updateLabel();
        refreshTime();
        refreshButtons();
    }

    /** Persist the in-progress point as a row (delete old, insert new). */
    private void persistActiveRow() {
        if (activeId == 0L) {
            return;
        }
        FocusDao dao = db().focusDao();
        dao.deleteSession(activeId);
        activeId = dao.insertSession(newRow(accumulatedMs, 0L, 0L, FocusSession.STATUS_STOPPED));
    }

    private FocusSession newRow(long activeMs, long started, long ended, int status) {
        FocusSession row = new FocusSession();
        row.type = activeType;
        row.plannedMinutes = (int) (plannedMs / 60000L);
        row.activeDurationMs = activeMs;
        row.startedAt = started;
        row.endedAt = ended;
        long anchor = sessionAnchor > 0L ? sessionAnchor
                : (started > 0L ? started : (ended > 0L ? ended : System.currentTimeMillis()));
        row.dayEpochDay = LocalDate.ofInstant(
                Instant.ofEpochMilli(anchor), ZoneId.systemDefault()).toEpochDay();
        row.label = taskLabel == null ? "" : taskLabel;
        row.status = status;
        return row;
    }

    private void updateLabel() {
        if (labelView != null) {
            labelView.setText(plannedMs > 0L && taskLabel != null && !taskLabel.isEmpty()
                    ? taskLabel : "Ready to focus");
        }
    }

    // ------------------------------------------------------------------
    // Setup dialog (label + duration)
    // ------------------------------------------------------------------

    private void showSetupDialog(int type) {
        if (isDetached() || getContext() == null) {
            return;
        }
        Context ctx = getContext();
        LinearLayout col = new LinearLayout(ctx);
        col.setOrientation(LinearLayout.VERTICAL);
        col.setPadding(Ui.dp(ctx, 16), Ui.dp(ctx, 16), Ui.dp(ctx, 16), 0);

        EditText labelEt = new EditText(ctx);
        labelEt.setHint("Task or label (optional)");
        labelEt.setSingleLine(true);
        labelEt.setText(taskLabel);
        col.addView(labelEt);

        TextView caption = new TextView(ctx);
        caption.setText("Duration");
        caption.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12);
        caption.setTextColor(ContextCompat.getColor(ctx, R.color.text_secondary));
        caption.setTypeface(null, android.graphics.Typeface.BOLD);
        caption.setPadding(0, Ui.dp(ctx, 12), 0, 0);
        col.addView(caption);

        RadioGroup group = new RadioGroup(ctx);
        group.setOrientation(LinearLayout.VERTICAL);
        int[] ids = new int[PRESETS.length + 1];
        for (int i = 0; i <= CUSTOM_INDEX; i++) {
            String text = i < PRESETS.length ? PRESETS[i] + " min" : "Custom…";
            RadioButton rb = new RadioButton(ctx);
            rb.setText(text);
            rb.setTextColor(ContextCompat.getColor(ctx, R.color.text_primary));
            int id = View.generateViewId();
            rb.setId(id);
            ids[i] = id;
            rb.setPadding(0, Ui.dp(ctx, 4), 0, Ui.dp(ctx, 4));
            group.addView(rb);
        }
        int defaultIdx = 4; // 25 min default
        for (int i = 0; i < PRESETS.length; i++) {
            if (Integer.parseInt(PRESETS[i]) == presetMinutes) {
                defaultIdx = i;
                break;
            }
        }
        group.check(ids[defaultIdx]);
        col.addView(group);

        EditText minEt = new EditText(ctx);
        minEt.setHint("Custom minutes");
        minEt.setInputType(android.text.InputType.TYPE_CLASS_NUMBER);
        minEt.setVisibility(View.GONE);
        col.addView(minEt);
        group.setOnCheckedChangeListener((g, checkedId) -> {
            int which = -1;
            for (int i = 0; i < ids.length; i++) {
                if (ids[i] == checkedId) {
                    which = i;
                    break;
                }
            }
            minEt.setVisibility(which == CUSTOM_INDEX ? View.VISIBLE : View.GONE);
        });

        new AlertDialog.Builder(ctx)
                .setTitle("New focus session")
                .setView(col)
                .setPositiveButton("Start", (d, w) -> {
                    int which = -1;
                    for (int i = 0; i < ids.length; i++) {
                        if (ids[i] == group.getCheckedRadioButtonId()) {
                            which = i;
                            break;
                        }
                    }
                    int minutes;
                    if (which == CUSTOM_INDEX) {
                        String s = minEt.getText().toString().trim();
                        minutes = s.isEmpty() ? 0 : parseLong(s);
                        if (minutes < 1) {
                            minEt.setError("Enter at least 1 minute");
                            return;
                        }
                    } else {
                        minutes = Integer.parseInt(PRESETS[which]);
                    }
                    startNew(minutes, labelEt.getText().toString().trim(), type);
                })
                .setNegativeButton(R.string.action_cancel, null)
                .show();
    }

    private static int parseLong(String s) {
        try {
            return Integer.parseInt(s);
        } catch (NumberFormatException e) {
            return 0;
        }
    }

    // ------------------------------------------------------------------
    // Mode pills + duration presets (stitch focus dial controls)
    // ------------------------------------------------------------------

    private static final int MODE_FOCUS = 0;
    private static final int MODE_SHORT_BREAK = 1;
    private static final int MODE_LONG_BREAK = 2;
    private static final int BREAK_SHORT_MIN = 5;
    private static final int BREAK_LONG_MIN = 15;
    private int modeIndex = MODE_FOCUS;
    private int presetMinutes = 25;

    private void paintModes(View root) {
        paintModePill(root, modeFocusPill, modeIndex == MODE_FOCUS);
        paintModePill(root, modeShortPill, modeIndex == MODE_SHORT_BREAK);
        paintModePill(root, modeLongPill, modeIndex == MODE_LONG_BREAK);
    }

    private void paintModePill(View root, TextView pill, boolean selected) {
        Context ctx = root.getContext();
        pill.setBackground(selected ? ContextCompat.getDrawable(ctx,
                R.drawable.stitch_mode_pill) : null);
        pill.setTextColor(ContextCompat.getColor(ctx, selected
                ? R.color.action : R.color.text_secondary));
        pill.setTypeface(Typeface.create("sans-serif-medium",
                selected ? Typeface.BOLD : Typeface.NORMAL));
    }

    /** Switch mode; a mode change resets the planned duration to its default. */
    private void selectMode(int mode) {
        modeIndex = mode;
        switch (mode) {
            case MODE_SHORT_BREAK:
                presetMinutes = BREAK_SHORT_MIN;
                break;
            case MODE_LONG_BREAK:
                presetMinutes = BREAK_LONG_MIN;
                break;
            default:
                presetMinutes = 25;
                break;
        }
        paintModes(getView());
        paintPresets(getView());
    }

    private void paintPresets(View root) {
        paintPreset(root, preset15, 15);
        paintPreset(root, preset25, 25);
        paintPreset(root, preset45, 45);
        paintPreset(root, preset60, 60);
    }

    private void paintPreset(View root, TextView pill, int minutes) {
        Context ctx = root.getContext();
        boolean on = modeIndex == MODE_FOCUS && minutes == presetMinutes;
        pill.setBackground(ContextCompat.getDrawable(ctx, on
                ? R.drawable.stitch_action_pill : R.drawable.stitch_pill_glass));
        pill.setTextColor(ContextCompat.getColor(ctx, on
                ? R.color.on_action : R.color.text_primary));
    }

    private void pickPreset(int minutes) {
        if (modeIndex != MODE_FOCUS) {
            // Presets only plan the focus mode; a tap from a break mode
            // switches back to focus and keeps the chosen length.
            modeIndex = MODE_FOCUS;
            paintModes(getView());
        }
        presetMinutes = minutes;
        paintPresets(getView());
    }

    /** ±5 min nudge, clamped to 5..60, focus mode only. */
    private void nudgePreset(int delta) {
        if (modeIndex != MODE_FOCUS) {
            modeIndex = MODE_FOCUS;
            paintModes(getView());
        }
        presetMinutes = Math.max(5, Math.min(60, presetMinutes + delta));
        paintPresets(getView());
    }

    /** The header history button scrolls the page to the recent-sessions list. */
    private void scrollToShowSessions() {
        View v = getView();
        if (v instanceof android.widget.ScrollView && sessionsAnchor != null) {
            // The fragment root is the page ScrollView; getTop() is relative
            // to its child LinearLayout, so it is the right scrollTo target.
            ((android.widget.ScrollView) v).smoothScrollTo(0, sessionsAnchor.getTop());
        }
    }

    // ------------------------------------------------------------------
    // Display
    // ------------------------------------------------------------------

    private void refreshTime() {
        if (timeView == null) {
            return;
        }
        if (plannedMs <= 0L) {
            timeView.setText(TimerMath.format(0L));
            progressView.setRingProgress(0);
            statusView.setText("Tap dial to start");
            return;
        }
        long now = System.currentTimeMillis();
        long elapsed = running ? accumulatedMs + Math.max(0L, now - startedAt) : accumulatedMs;
        long rem = Math.max(0L, plannedMs - elapsed);
        timeView.setText(TimerMath.format(rem));
        progressView.setRingProgress(TimerMath.percent(elapsed, plannedMs));
        if (rem <= 0L) {
            statusView.setText("Time's up");
            if (running) {
                stopTapped();
            }
            return;
        }
        statusView.setText(running ? "Focusing…" : "Paused — press play to resume");
    }

    private void refreshButtons() {
        if (startBtn == null) {
            return;
        }
        boolean inSession = activeId != 0L || plannedMs > 0L;
        startBtn.setEnabled(!running);
        startBtn.setText(running ? "Pause" : "Start focus");
        // Pause/stop only matter once a session exists; keep them visible
        // while one is open, hidden otherwise (stitch hides idle transport).
        transportRow.setVisibility(inSession ? View.VISIBLE : View.GONE);
        pauseBtn.setEnabled(running);
        stopBtn.setEnabled(inSession);
        resetBtn.setEnabled(inSession);
    }

    private void startTicker() {
        handler.removeCallbacks(ticker);
        handler.post(ticker);
    }

    private void stopTicker() {
        handler.removeCallbacks(ticker);
    }

    private void refreshTotals(List<FocusSession> sessions) {
        long today = 0L, week = 0L, count = 0L;
        long todayD = todayDay();
        long weekStart = isoWeekStart().toEpochDay();
        boolean any = false;
        for (FocusSession s : sessions) {
            if (s.status == FocusSession.STATUS_COMPLETED) {
                any = true;
                if (s.dayEpochDay == todayD) {
                    today += s.activeDurationMs;
                    count++;
                }
                if (s.dayEpochDay >= weekStart) {
                    week += s.activeDurationMs;
                }
            } else if (s.id == activeId) {
                any = true;
            }
        }
        // Stitch header subtitle + "N sessions" pill (the 3-up totals card
        // was folded into these readouts).
        if (headerTodayView != null) {
            headerTodayView.setText("Today · " + shorten(today) + " completed");
        }
        if (sessionsPill != null) {
            sessionsPill.setText(count + " sessions");
        }
        emptyView.setVisibility(any ? View.GONE : View.VISIBLE);
    }

    private static long todayDay() {
        return LocalDate.now().toEpochDay();
    }

    private static LocalDate isoWeekStart() {
        LocalDate t = LocalDate.now();
        return t.minusDays(t.getDayOfWeek().getValue() - 1L);
    }

    /** Compact "1h 5m" / "45m" / "0m" display. */
    private static String shorten(long ms) {
        if (ms <= 0) {
            return "0m";
        }
        long totalMin = (ms + 59999L) / 60000L;
        if (totalMin < 60) {
            return totalMin + "m";
        }
        long h = totalMin / 60;
        long m = totalMin % 60;
        return m == 0 ? h + "h" : h + "h " + m + "m";
    }

    // ------------------------------------------------------------------
    // Circular timer ring
    // ------------------------------------------------------------------

    /**
     * Ring view for the focus dial (stitch): a 5dp track
     * ({@code focus_ring_track}) with a 5dp rounded-cap progress arc
     * ({@code focus_ring_progress}) sweeping 270° from 135° clockwise —
     * the mock SVG's open-at-the-bottom gauge. A small white-rimmed thumb
     * dot marks the progress end. Plain View drawing, no dependencies.
     */
    public static class FocusRingView extends View {
        private static final float STROKE_DP = 5f;
        private static final float RING_MARGIN_DP = 22f;
        private static final float SWEEP_DEG = 270f;
        private static final float START_DEG = 135f;
        private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint thumbFill = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final RectF bounds = new RectF();
        private int progress; // 0..100

        public FocusRingView(Context context) {
            super(context);
            init(context);
        }

        public FocusRingView(Context context, AttributeSet attrs) {
            super(context, attrs);
            init(context);
        }

        public FocusRingView(Context context, AttributeSet attrs, int defStyleAttr) {
            super(context, attrs, defStyleAttr);
            init(context);
        }

        private void init(Context context) {
            float density = context.getResources().getDisplayMetrics().density;
            paint.setStrokeWidth(STROKE_DP * density);
            paint.setStyle(Paint.Style.STROKE);
            paint.setStrokeCap(Paint.Cap.ROUND);
            thumbFill.setStyle(Paint.Style.FILL);
        }

        /** 0..100 — how much of the ring is filled. */
        public void setRingProgress(int percent) {
            int clamped = Math.max(0, Math.min(100, percent));
            if (clamped == progress) {
                return;
            }
            progress = clamped;
            invalidate();
        }

        @Override
        protected void onDraw(Canvas canvas) {
            super.onDraw(canvas);
            float density = getResources().getDisplayMetrics().density;
            float stroke = paint.getStrokeWidth();
            float margin = RING_MARGIN_DP * density + stroke / 2f;
            bounds.set(margin, margin, getWidth() - margin, getHeight() - margin);
            if (bounds.width() <= 0) {
                return;
            }
            paint.setColor(ContextCompat.getColor(getContext(), R.color.focus_ring_track));
            canvas.drawArc(bounds, START_DEG, SWEEP_DEG, false, paint);

            float sweep = SWEEP_DEG * progress / 100f;
            if (sweep > 0) {
                paint.setColor(ContextCompat.getColor(getContext(), R.color.focus_ring_progress));
                canvas.drawArc(bounds, START_DEG, sweep, false, paint);
                // Thumb dot at the arc's end (skipped at a full sweep: the
                // arc closes on its start point).
                if (progress < 100) {
                    double rad = Math.toRadians(START_DEG + sweep);
                    float centerX = (bounds.left + bounds.right) / 2f;
                    float centerY = (bounds.top + bounds.bottom) / 2f;
                    float cx = (float) (centerX + bounds.width() / 2f * Math.cos(rad));
                    float cy = (float) (centerY + bounds.height() / 2f * Math.sin(rad));
                    float thumbR = 3.5f * density;
                    thumbFill.setColor(ContextCompat.getColor(getContext(),
                            R.color.white));
                    canvas.drawCircle(cx, cy, thumbR + 2.5f * density, thumbFill);
                    thumbFill.setColor(ContextCompat.getColor(getContext(),
                            R.color.focus_ring_progress));
                    canvas.drawCircle(cx, cy, thumbR, thumbFill);
                }
            }
        }
    }

    // ------------------------------------------------------------------
    // Session list
    // ------------------------------------------------------------------

    private class SessionAdapter extends RecyclerView.Adapter<SessionAdapter.Row> {
        private List<FocusSession> items = List.of();

        void submit(List<FocusSession> sessions) {
            List<FocusSession> keep = new ArrayList<>();
            for (FocusSession s : sessions) {
                if (s.status == FocusSession.STATUS_COMPLETED || s.id == activeId) {
                    keep.add(s);
                }
            }
            items = keep;
            notifyDataSetChanged();
        }

        @NonNull
        @Override
        public Row onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            View v = LayoutInflater.from(parent.getContext())
                    .inflate(R.layout.focus_session_item, parent, false);
            return new Row(v);
        }

        @Override
        public void onBindViewHolder(@NonNull Row h, int pos) {
            FocusSession s = items.get(pos);
            String when = Instant.ofEpochMilli(s.startedAt)
                    .atZone(ZoneId.systemDefault()).format(WHEN);
            h.title.setText(s.label == null || s.label.isEmpty() ? "Focus session" : s.label);
            boolean active = s.id == activeId;
            h.sub.setText(when + "  •  planned " + s.plannedMinutes + "m"
                    + (active ? "  •  in progress" : ""));
            h.dur.setText(TimerMath.format(s.activeDurationMs));
            h.delete.setOnClickListener(x -> {
                db().focusDao().deleteSession(s.id);
                if (s.id == activeId) {
                    resetTapped();
                }
            });
        }

        @Override
        public int getItemCount() {
            return items.size();
        }

        class Row extends RecyclerView.ViewHolder {
            final TextView title, sub, dur;
            final ImageButton delete;

            Row(View v) {
                super(v);
                title = v.findViewById(R.id.focus_item_title);
                sub = v.findViewById(R.id.focus_item_sub);
                dur = v.findViewById(R.id.focus_item_dur);
                delete = v.findViewById(R.id.focus_item_delete);
            }
        }
    }
}
