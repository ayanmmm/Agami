package com.agami.dailyplanner.ui.planner;

import android.app.AlertDialog;
import android.app.DatePickerDialog;
import android.app.TimePickerDialog;
import android.content.Context;
import android.graphics.Paint;
import android.graphics.Typeface;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.text.TextUtils;
import android.view.Gravity;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.view.ViewTreeObserver;
import android.view.animation.AccelerateDecelerateInterpolator;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.HorizontalScrollView;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import androidx.core.content.ContextCompat;

import com.agami.dailyplanner.R;
import com.agami.dailyplanner.data.Recurrence;
import com.agami.dailyplanner.data.dao.TaskDao;
import com.agami.dailyplanner.data.entity.Task;
import com.agami.dailyplanner.data.entity.TaskOccurrence;
import com.agami.dailyplanner.ui.kit.AgamiFragment;
import com.agami.dailyplanner.ui.kit.Ui;

import com.google.android.material.floatingactionbutton.FloatingActionButton;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/**
 * Planner page: an Eisenhower matrix with four interchangeable views
 * (Grid / List / Kanban / Timeline). The last view used is persisted in
 * SharedPreferences ("planner_view", 0..3). All mutations go through the
 * Room task DAO; completing a recurring task toggles today's occurrence.
 */
public class PlannerPage extends AgamiFragment {

    private static final int VIEW_GRID = 0;
    private static final int VIEW_LIST = 1;
    private static final int VIEW_KANBAN = 2;
    private static final int VIEW_TIMELINE = 3;

    private TaskDao dao;

    private final TaskDao taskDao() {
        if (dao == null) {
            dao = db().taskDao();
        }
        return dao;
    }

    /**
     * Open the task create sheet over any screen (used by Home's Quick Add,
     * so no navigation is needed). Saves straight to the shared DB.
     */
    public static void quickCreate(Context ctx) {
        com.agami.dailyplanner.ui.planner.TaskEditor.show(
                ctx,
                com.agami.dailyplanner.AgamiApp.get().db().taskDao(),
                null,
                Task.Q_SCHEDULE);
    }

    // Quick-row + search state (filter/sort chips were replaced by the
    // Stitch quick-add + "Hide done" smart bar; the mock exposes no
    // filter/sort controls).
    private String searchQuery = "";
    private final Set<String> collapsed = new HashSet<>(); // expanded groups are absent
    private List<Task> cachedTasks = new ArrayList<>();

    private View root;
    private FrameLayout content;
    private TextView subtitle;
    private TextView[] viewChips;
    private int activeView;
    // Segmented control pieces: the single glass track, its 4-label row, and
    // the gliding selected thumb (a plain View animation, 220ms).
    private FrameLayout segTrack;
    private LinearLayout segRow;
    private View segThumb;

    @Override
    public View onCreateView(LayoutInflater inflater, ViewGroup container,
                             Bundle savedInstanceState) {
        root = inflater.inflate(R.layout.planner_page, container, false);
        Context ctx = root.getContext();
        activeView = ctx.getSharedPreferences("agami_settings", Context.MODE_PRIVATE)
                .getInt("planner_view", VIEW_GRID);

        setupSearch(root);
        root.findViewById(R.id.planner_calendar).setOnClickListener(f -> go("calendar"));
        root.findViewById(R.id.planner_more).setOnClickListener(f -> go("more"));
        setupViewChips(root);
        setupQuickRow(root);
        content = root.findViewById(R.id.planner_content);
        subtitle = root.findViewById(R.id.planner_subtitle);

        FloatingActionButton fab = root.findViewById(R.id.planner_fab);
        fab.setOnClickListener(f -> TaskEditor.show(requireContext(), taskDao(), null, Task.Q_SCHEDULE));

        observe(taskDao().activeTasks(), (androidx.lifecycle.Observer<Object>) obs -> {
            if (obs == null) {
                return;
            }
            List<Task> tasks = (List<Task>) obs;
            cachedTasks = new ArrayList<>(tasks);
            render();
        });
        render();
        return root;
    }

    @Override
    public void onDestroyView() {
        root = null;
        content = null;
        subtitle = null;
        viewChips = null;
        segTrack = null;
        segRow = null;
        segThumb = null;
        super.onDestroyView();
    }

    // ------------------------------------------------------------------
    //  Top bar
    // ------------------------------------------------------------------

    private void setupSearch(View v) {
        final EditText search = v.findViewById(R.id.planner_search);
        final ImageView clear = v.findViewById(R.id.planner_search_clear);
        // Collapsible pill search bar: the header's round search button toggles
        // the whole bar; collapsing it also clears the active query.
        final LinearLayout bar = v.findViewById(R.id.planner_search_bar);
        final FrameLayout searchBtn = v.findViewById(R.id.planner_search_btn);
        searchBtn.setOnClickListener(x -> {
            boolean show = bar.getVisibility() != View.VISIBLE;
            bar.setVisibility(show ? View.VISIBLE : View.GONE);
            if (show) {
                search.requestFocus();
            } else {
                search.setText("");
                searchQuery = "";
                clear.setVisibility(View.GONE);
                render();
            }
        });
        search.addTextChangedListener(new android.text.TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int a, int b, int c) {
            }

            @Override
            public void onTextChanged(CharSequence s, int a, int b, int c) {
                searchQuery = s.toString().trim().toLowerCase(Locale.ROOT);
                clear.setVisibility(searchQuery.isEmpty() ? View.GONE : View.VISIBLE);
                render();
            }

            @Override
            public void afterTextChanged(android.text.Editable s) {
            }
        });
        clear.setOnClickListener(c -> {
            search.setText("");
            searchQuery = "";
            clear.setVisibility(View.GONE);
            render();
        });
    }

    /**
     * Build the single segmented view control into the {@code planner_views}
     * host: one glass pill track holding the three Stitch tabs
     * (Matrix / Kanban / Timeline) with a gliding white selected thumb
     * ({@code seg_thumb}) underneath the labels. The legacy "List" view is
     * not exposed in the mock's control; a persisted "planner_view" of 1 is
     * folded back into the Matrix view.
     */
    private void setupViewChips(View v) {
        Context ctx = v.getContext();
        FrameLayout host = v.findViewById(R.id.planner_views);
        host.removeAllViews();
        // Stitch: Matrix (=Grid) / Kanban / Timeline; the List view stays in
        // the render switch but is no longer a selectable tab.
        String[] labels = {"Matrix", "Kanban", "Timeline"};
        int[] viewIds = {VIEW_GRID, VIEW_KANBAN, VIEW_TIMELINE};

        // Fold a persisted legacy List (1) back into Matrix so a tab is
        // always highlighted.
        if (activeView == VIEW_LIST) {
            activeView = VIEW_GRID;
        }

        segTrack = new FrameLayout(ctx);
        segTrack.setBackground(ContextCompat.getDrawable(ctx, R.drawable.seg_track));
        int trackH = Ui.dp(ctx, 48);
        host.addView(segTrack, new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT, trackH));

        // Gliding selected thumb: a white pill inset 2dp so a glass rim shows
        // (the Stitch mock shows a light selected pill, not a solid blue one).
        segThumb = new View(ctx);
        android.graphics.drawable.GradientDrawable thumbBg =
                new android.graphics.drawable.GradientDrawable();
        thumbBg.setShape(android.graphics.drawable.GradientDrawable.RECTANGLE);
        thumbBg.setColor(ContextCompat.getColor(ctx, R.color.dock_tab_glass));
        thumbBg.setCornerRadii(new float[]{9999, 9999, 9999, 9999,
                9999, 9999, 9999, 9999});
        thumbBg.setStroke(Ui.dp(ctx, 1), ContextCompat.getColor(ctx, R.color.glass_border));
        segThumb.setBackground(thumbBg);
        int thumbInset = Ui.dp(ctx, 2);
        FrameLayout.LayoutParams tlp = new FrameLayout.LayoutParams(
                0, trackH - 2 * thumbInset);
        tlp.topMargin = thumbInset;
        segTrack.addView(segThumb);

        // Equal-width labels stacked above the thumb.
        segRow = new LinearLayout(ctx);
        segRow.setOrientation(LinearLayout.HORIZONTAL);
        segRow.setWeightSum(labels.length);
        segTrack.addView(segRow, new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT));
        viewChips = new TextView[labels.length];
        for (int i = 0; i < labels.length; i++) {
            final int viewId = viewIds[i];
            TextView chip = new TextView(ctx);
            chip.setText(labels[i]);
            chip.setTextSize(11);
            chip.setTypeface(null, Typeface.NORMAL);
            chip.setGravity(Gravity.CENTER);
            chip.setMaxLines(1);
            chip.setEllipsize(android.text.TextUtils.TruncateAt.END);
            chip.setSingleLine();
            chip.setOnClickListener(c -> {
                activeView = viewId;
                ctx.getSharedPreferences("agami_settings", Context.MODE_PRIVATE)
                        .edit().putInt("planner_view", viewId).apply();
                paintViewChips();
                render();
            });
            segRow.addView(chip, new LinearLayout.LayoutParams(0,
                    LinearLayout.LayoutParams.MATCH_PARENT, 1f));
            viewChips[i] = chip;
        }

        paintViewChips();
        // The track's pixel width is only known after layout: size the thumb
        // to a third of it and snap it to the active segment.
        segTrack.post(() -> placeThumb(false));
        ViewTreeObserver.OnGlobalLayoutListener snap =
                new ViewTreeObserver.OnGlobalLayoutListener() {
                    @Override
                    public void onGlobalLayout() {
                        if (segTrack == null || segThumb == null) {
                            return;
                        }
                        if (segTrack.getWidth() > 0) {
                            placeThumb(false); // snap once we have a real width
                        }
                        ViewTreeObserver obs = segTrack.getViewTreeObserver();
                        if (obs.isAlive()) {
                            obs.removeOnGlobalLayoutListener(this);
                        }
                    }
                };
        segTrack.getViewTreeObserver().addOnGlobalLayoutListener(snap);
    }

    private void paintViewChips() {
        if (viewChips == null || root == null) {
            return;
        }
        Context ctx = root.getContext();
        for (int i = 0; i < viewChips.length; i++) {
            int viewId = (i == 0) ? VIEW_GRID : (i == 1 ? VIEW_KANBAN : VIEW_TIMELINE);
            boolean on = viewId == activeView;
            // Selected tab: action-blue label on the white thumb; the rest
            // stay on-surface-secondary (Stitch).
            viewChips[i].setTextColor(ContextCompat.getColor(ctx,
                    on ? R.color.action : R.color.text_secondary));
            if (on) {
                viewChips[i].setTypeface(
                        Typeface.create("sans-serif-medium", Typeface.NORMAL));
            } else {
                viewChips[i].setTypeface(null, Typeface.NORMAL);
            }
        }
        placeThumb(true); // glide to the active segment
    }

    /**
     * Position the thumb under the 3-tab segment matching {@code activeView}
     * (view-id, not a tab index: Grid/List→0, Kanban→1, Timeline→2).
     * When {@code animate} is set, glide over 220ms; otherwise snap.
     */
    private void placeThumb(boolean animate) {
        if (segThumb == null || segTrack == null || segTrack.getWidth() == 0) {
            return;
        }
        int segW = segTrack.getWidth() / viewChips.length;
        FrameLayout.LayoutParams lp =
                (FrameLayout.LayoutParams) segThumb.getLayoutParams();
        if (lp.width != segW) {
            lp.width = segW;
            segThumb.setLayoutParams(lp);
        }
        int segIdx;
        if (activeView == VIEW_KANBAN) {
            segIdx = 1;
        } else if (activeView == VIEW_TIMELINE) {
            segIdx = 2;
        } else {
            segIdx = 0; // GRID / LIST / fallback
        }
        int targetX = segIdx * segW;
        if (animate && segThumb.getTranslationX() != targetX) {
            segThumb.animate()
                    .translationX(targetX)
                    .setDuration(220)
                    .setInterpolator(new AccelerateDecelerateInterpolator())
                    .start();
        } else {
            segThumb.setTranslationX(targetX);
        }
    }

    /** Stitch quick-add smart bar: bolt input adds a task to Q1 (Do First);
     *  the "Hide done" pill toggles completed tasks out of the views. */
    private void setupQuickRow(View v) {
        final EditText quick = v.findViewById(R.id.planner_quick_add);
        final TextView addBtn = v.findViewById(R.id.planner_quick_add_btn);
        final TextView hideDoneChip = v.findViewById(R.id.planner_hide_done);
        Runnable add = () -> {
            String title = quick.getText().toString().trim();
            if (!title.isEmpty()) {
                Task t = new Task(title, Task.Q_DO_FIRST,
                        System.currentTimeMillis());
                taskDao().insertTask(t);
                quick.setText("");
            }
        };
        quick.setOnEditorActionListener((tv, actionId, ev) -> {
            add.run();
            return true;
        });
        addBtn.setOnClickListener(c -> add.run());
        hideDoneChip.setOnClickListener(c -> {
            hideDone = !hideDone;
            paintHideDone(c.getContext(), hideDoneChip, hideDone);
            render();
        });
        paintHideDone(v.getContext(), hideDoneChip, hideDone);
    }

    /** Hide-done toggle: active = solid action pill (stitch behaviour). */
    private boolean hideDone = false;

    private static void paintHideDone(Context ctx, TextView chip, boolean on) {
        chip.setBackground(ContextCompat.getDrawable(ctx, on
                ? R.drawable.stitch_chip_solid : R.drawable.stitch_pill_glass));
        chip.setTextColor(ContextCompat.getColor(ctx, on
                ? R.color.on_action : R.color.text_primary));
    }

    // ------------------------------------------------------------------
    //  Rendering
    // ------------------------------------------------------------------

    /** Stitch header subtitle: "N active · M due today" (tabular 11sp). */
    private void refreshSubtitle() {
        if (subtitle == null || cachedTasks == null) {
            return;
        }
        long startOfToday = 0L;
        {
            Calendar c = Calendar.getInstance();
            c.set(Calendar.HOUR_OF_DAY, 0);
            c.set(Calendar.MINUTE, 0);
            c.set(Calendar.SECOND, 0);
            c.set(Calendar.MILLISECOND, 0);
            startOfToday = c.getTimeInMillis();
        }
        int active = 0;
        int dueToday = 0;
        for (Task t : cachedTasks) {
            if (t.archived) {
                continue;
            }
            if (t.status != Task.STATUS_COMPLETED) {
                active++;
            }
            if (t.dueEpochMs > 0 && t.dueEpochMs < startOfToday + 86_400_000L
                    && t.status != Task.STATUS_COMPLETED) {
                dueToday++;
            }
        }
        subtitle.setText(active + " active · " + dueToday + " due today");
    }

    private void render() {
        if (content == null || root == null) {
            return;
        }
        refreshSubtitle();
        content.removeAllViews();
        List<Task> tasks = filteredAndSorted(cachedTasks);

        if (cachedTasks.isEmpty()) {
            View empty = Ui.emptyState(root.getContext(), R.string.empty_planner,
                    root.getContext().getString(R.string.action_add),
                    c -> TaskEditor.show(requireContext(), taskDao(), null, Task.Q_SCHEDULE));
            content.addView(empty, new FrameLayout.LayoutParams(
                    FrameLayout.LayoutParams.MATCH_PARENT,
                    FrameLayout.LayoutParams.WRAP_CONTENT));
            return;
        }

        View body;
        switch (activeView) {
            case VIEW_LIST:
                body = listView();
                break;
            case VIEW_KANBAN:
                body = kanbanView(tasks);
                break;
            case VIEW_TIMELINE:
                body = timelineView(tasks);
                break;
            case VIEW_GRID:
            default:
                body = gridView(tasks);
                break;
        }
        if (tasks.isEmpty() && !cachedTasks.isEmpty()) {
            // Filters/search excluded everything that exists.
            View none = Ui.emptyState(root.getContext(),
                    R.string.empty_planner, null, null);
            content.addView(none, new FrameLayout.LayoutParams(
                    FrameLayout.LayoutParams.MATCH_PARENT,
                    FrameLayout.LayoutParams.WRAP_CONTENT));
            return;
        }
        content.addView(body, new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.MATCH_PARENT));
    }

    private List<Task> filteredAndSorted(List<Task> all) {
        List<Task> out = new ArrayList<>();
        for (Task t : all) {
            if (t.archived) {
                continue;
            }
            if (hideDone && t.status == Task.STATUS_COMPLETED) {
                continue;
            }
            if (!searchQuery.isEmpty()) {
                String hay = (t.title + " " + t.description + " " + t.category + " " + t.labels)
                        .toLowerCase(Locale.ROOT);
                if (!hay.contains(searchQuery)) {
                    continue;
                }
            }
            out.add(t);
        }
        out.sort(Comparator
                .comparingInt((Task t) -> t.priorityQuadrant)
                .thenComparingLong(t -> t.dueEpochMs)); // unscheduled (0) first
        return out;
    }

    // ------------------------------------------------------------------
    //  Grid view (default): 2x2 of quadrant cards
    // ------------------------------------------------------------------

    private View gridView(List<Task> tasks) {
        Context ctx = root.getContext();
        ScrollView scroll = new ScrollView(ctx);
        scroll.setFillViewport(true);
        LinearLayout outer = new LinearLayout(ctx);
        outer.setOrientation(LinearLayout.VERTICAL);
        outer.setPadding(0, 0, 0, Ui.dp(ctx, 16));
        scroll.addView(outer, new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.WRAP_CONTENT));

        int[][] rows = {{Task.Q_DO_FIRST, Task.Q_DELEGATE}, {Task.Q_SCHEDULE, Task.Q_LOW}};
        LinearLayout[] rowViews = new LinearLayout[rows.length];
        for (int r = 0; r < rows.length; r++) {
            LinearLayout row = new LinearLayout(ctx);
            row.setOrientation(LinearLayout.HORIZONTAL);
            row.setWeightSum(2);
            for (int ci = 0; ci < 2; ci++) {
                int q = rows[r][ci];
                LinearLayout card = quadrantCard(ctx, q, tasks);
                LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0,
                        LinearLayout.LayoutParams.MATCH_PARENT, 1f);
                if (ci == 0) {
                    lp.setMargins(0, 0, Ui.dp(ctx, 6), 0);
                } else {
                    lp.setMargins(Ui.dp(ctx, 6), 0, 0, 0);
                }
                row.addView(card, lp);
            }
            rowViews[r] = row;
            if (r > 0) {
                // 12dp vertical grid gap (the 6dp bottom of the prior row).
                rowViews[r - 1].setPadding(0, 0, 0, Ui.dp(ctx, 6));
            }
            outer.addView(row);
        }
        equalizeRows(outer, rowViews);
        return scroll;
    }

    /**
     * Make the two grid rows equal height. After the first layout pass the
     * scroll content has a real width, so measure each row at that width, take
     * the taller one, and fix both rows to it; the cards already use
     * MATCH_PARENT height so they stretch to fill their row.
     */
    private void equalizeRows(final LinearLayout outer, final LinearLayout[] rowViews) {
        outer.post(() -> {
            int w = outer.getWidth();
            if (w == 0) {
                return;
            }
            int maxH = 0;
            for (LinearLayout rv : rowViews) {
                rv.measure(View.MeasureSpec.makeMeasureSpec(w, View.MeasureSpec.EXACTLY),
                        View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED));
                maxH = Math.max(maxH, rv.getMeasuredHeight());
            }
            if (maxH == 0) {
                return;
            }
            for (LinearLayout rv : rowViews) {
                LinearLayout.LayoutParams lp = (LinearLayout.LayoutParams) rv.getLayoutParams();
                lp.height = maxH;
                rv.setLayoutParams(lp);
            }
        });
    }

    private LinearLayout quadrantCard(Context ctx, int q, List<Task> tasks) {
        LinearLayout card = new LinearLayout(ctx);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setBackground(ContextCompat.getDrawable(ctx, R.drawable.glass_card));
        card.setPadding(Ui.dp(ctx, 12), Ui.dp(ctx, 12), Ui.dp(ctx, 12), Ui.dp(ctx, 12));

        List<Task> inQ = new ArrayList<>();
        for (Task t : tasks) {
            if (t.priorityQuadrant == q) {
                inQ.add(t);
            }
        }

        // Stitch header row: 8dp quadrant-coloured dot + 11sp medium
        // quadrant-coloured name left, 10sp secondary count in a glass
        // pill right.
        LinearLayout headRow = new LinearLayout(ctx);
        headRow.setOrientation(LinearLayout.HORIZONTAL);
        headRow.setGravity(Gravity.CENTER_VERTICAL);

        View dot = new View(ctx);
        Drawable dotBg = ContextCompat.getDrawable(ctx,
                R.drawable.stitch_quadrant_dot).mutate();
        ((GradientDrawable) dotBg).setColor(ContextCompat.getColor(ctx,
                TaskEditor.quadrantColorRes(q)));
        dot.setBackground(dotBg);
        headRow.addView(dot, new LinearLayout.LayoutParams(
                Ui.dp(ctx, 8), Ui.dp(ctx, 8)));

        TextView heading = new TextView(ctx);
        heading.setText(TaskEditor.quadrantName(q));
        heading.setTextColor(ContextCompat.getColor(ctx, TaskEditor.quadrantColorRes(q)));
        heading.setTextSize(11);
        heading.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        heading.setPadding(Ui.dp(ctx, 6), 0, 0, 0);
        headRow.addView(heading, new LinearLayout.LayoutParams(
                0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));

        TextView count = new TextView(ctx);
        count.setText(String.valueOf(inQ.size()));
        count.setTextColor(ContextCompat.getColor(ctx, R.color.text_secondary));
        count.setTextSize(10);
        count.setBackground(ContextCompat.getDrawable(ctx, R.drawable.stitch_pill_glass));
        count.setPadding(Ui.dp(ctx, 8), Ui.dp(ctx, 2), Ui.dp(ctx, 8), Ui.dp(ctx, 2));
        headRow.addView(count, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT,
                LinearLayout.LayoutParams.WRAP_CONTENT));
        card.addView(headRow);

        int limit = 6;
        for (int i = 0; i < Math.min(limit, inQ.size()); i++) {
            card.addView(taskRow(ctx, inQ.get(i)));
        }
        if (inQ.size() > limit) {
            TextView more = new TextView(ctx);
            more.setText("+" + (inQ.size() - limit) + " more");
            more.setTextColor(ContextCompat.getColor(ctx, R.color.text_secondary));
            more.setTextSize(11);
            more.setPadding(0, Ui.dp(ctx, 4), 0, 0);
            card.addView(more);
        }

        TextView add = new TextView(ctx);
        add.setText("+ Add to " + TaskEditor.quadrantName(q));
        add.setTextColor(ContextCompat.getColor(ctx, R.color.action));
        asAction(add);
        add.setPadding(0, Ui.dp(ctx, 8), 0, 0);
        add.setOnClickListener(c -> TaskEditor.show(requireContext(), taskDao(), null, q));
        card.addView(add);
        return card;
    }

    // ------------------------------------------------------------------
    //  List view: groups by priority, expandable
    // ------------------------------------------------------------------

    private View listView() {
        Context ctx = root.getContext();
        List<Task> all = filteredAndSorted(cachedTasks);
        ScrollView scroll = new ScrollView(ctx);
        scroll.setFillViewport(true);
        LinearLayout outer = new LinearLayout(ctx);
        outer.setOrientation(LinearLayout.VERTICAL);
        outer.setPadding(0, 0, 0, Ui.dp(ctx, 16));
        scroll.addView(outer, new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.WRAP_CONTENT));

        for (int q = Task.Q_DO_FIRST; q <= Task.Q_LOW; q++) {
            List<Task> inQ = new ArrayList<>();
            for (Task t : all) {
                if (t.priorityQuadrant == q) {
                    inQ.add(t);
                }
            }
            outer.addView(priorityGroup(ctx, q, inQ));
        }
        return scroll;
    }

    private View priorityGroup(Context ctx, int q, List<Task> inQ) {
        final String key = "q" + q;
        boolean open = !collapsed.contains(key);
        LinearLayout group = new LinearLayout(ctx);
        group.setOrientation(LinearLayout.VERTICAL);
        group.setBackground(ContextCompat.getDrawable(ctx, R.drawable.glass_card));
        group.setPadding(Ui.dp(ctx, 12), Ui.dp(ctx, 10), Ui.dp(ctx, 12), Ui.dp(ctx, 10));
        LinearLayout.LayoutParams glp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        glp.setMargins(0, 0, 0, Ui.dp(ctx, 8));
        group.setLayoutParams(glp);

        LinearLayout header = new LinearLayout(ctx);
        header.setOrientation(LinearLayout.HORIZONTAL);
        header.setGravity(Gravity.CENTER_VERTICAL);
        TextView label = new TextView(ctx);
        label.setText(q + " · " + TaskEditor.quadrantName(q) + " (" + inQ.size() + ")");
        label.setTextColor(ContextCompat.getColor(ctx, TaskEditor.quadrantColorRes(q)));
        label.setTextSize(14);
        label.setTypeface(null, Typeface.BOLD);
        header.addView(label);
        if (!inQ.isEmpty()) {
            TextView toggle = new TextView(ctx);
            toggle.setText(open ? "Hide tasks" : "Show " + inQ.size() + " task"
                    + (inQ.size() == 1 ? "" : "s"));
            toggle.setTextColor(ContextCompat.getColor(ctx, R.color.action));
            asAction(toggle);
            toggle.setPadding(Ui.dp(ctx, 8), 0, 0, 0);
            header.addView(toggle, new LinearLayout.LayoutParams(0,
                    LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
            toggle.setOnClickListener(t -> {
                if (open) {
                    collapsed.add(key);
                } else {
                    collapsed.remove(key);
                }
                render();
            });
        }
        group.addView(header, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT));

        if (inQ.isEmpty()) {
            TextView empty = new TextView(ctx);
            empty.setText("No tasks in this priority");
            empty.setTextColor(ContextCompat.getColor(ctx, R.color.text_secondary));
            empty.setTextSize(12);
            empty.setPadding(0, Ui.dp(ctx, 6), 0, 0);
            group.addView(empty);
            return group;
        }
        if (open) {
            for (Task t : inQ) {
                group.addView(taskRow(ctx, t));
            }
        }
        return group;
    }

    // ------------------------------------------------------------------
    //  Kanban view: 4 horizontal columns, Move-to menu
    // ------------------------------------------------------------------

    private View kanbanView(List<Task> tasks) {
        Context ctx = root.getContext();
        ScrollView vScroll = new ScrollView(ctx);
        vScroll.setFillViewport(true);
        HorizontalScrollView hScroll = new HorizontalScrollView(ctx);
        hScroll.setFillViewport(true);
        vScroll.addView(hScroll, new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.WRAP_CONTENT));
        LinearLayout columns = new LinearLayout(ctx);
        columns.setOrientation(LinearLayout.HORIZONTAL);
        columns.setPadding(Ui.dp(ctx, 0), 0, Ui.dp(ctx, 16), Ui.dp(ctx, 16));
        hScroll.addView(columns, new ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        for (int q = Task.Q_DO_FIRST; q <= Task.Q_LOW; q++) {
            final int quadrant = q;
            List<Task> inQ = new ArrayList<>();
            for (Task t : tasks) {
                if (t.priorityQuadrant == q) {
                    inQ.add(t);
                }
            }
            LinearLayout col = new LinearLayout(ctx);
            col.setOrientation(LinearLayout.VERTICAL);
            col.setBackground(ContextCompat.getDrawable(ctx, R.drawable.glass_card));
            col.setPadding(Ui.dp(ctx, 10), Ui.dp(ctx, 10), Ui.dp(ctx, 10), Ui.dp(ctx, 10));
            LinearLayout.LayoutParams clp = new LinearLayout.LayoutParams(
                    Ui.dp(ctx, 190), LinearLayout.LayoutParams.WRAP_CONTENT);
            clp.setMargins(Ui.dp(ctx, 8), 0, 0, 0);
            col.setLayoutParams(clp);

            TextView head = new TextView(ctx);
            head.setText(quadrant + " · " + TaskEditor.quadrantName(q));
            head.setTextColor(ContextCompat.getColor(ctx, TaskEditor.quadrantColorRes(q)));
            head.setTextSize(14);
            head.setTypeface(null, Typeface.BOLD);
            col.addView(head);

            TextView count = new TextView(ctx);
            count.setText(inQ.size() + (inQ.size() == 1 ? " task" : " tasks"));
            count.setTextColor(ContextCompat.getColor(ctx, R.color.text_secondary));
            count.setTextSize(11);
            col.addView(count, new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT));
            ((LinearLayout.LayoutParams) count.getLayoutParams()).setMargins(0, 2, 0, Ui.dp(ctx, 6));

            for (Task t : inQ) {
                LinearLayout card = kanbanCard(ctx, t);
                LinearLayout.LayoutParams c2lp = new LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
                c2lp.setMargins(0, 0, 0, Ui.dp(ctx, 6));
                col.addView(card, c2lp);
                card.setOnClickListener(c -> moveMenu(ctx, t));
            }

            TextView add = new TextView(ctx);
            add.setText("+ Add task");
            add.setTextColor(ContextCompat.getColor(ctx, R.color.action));
            asAction(add);
            add.setPadding(0, Ui.dp(ctx, 4), 0, 0);
            add.setOnClickListener(c -> TaskEditor.show(requireContext(), taskDao(), null, quadrant));
            col.addView(add);
            columns.addView(col);
        }
        return vScroll;
    }

    private LinearLayout kanbanCard(Context ctx, Task t) {
        LinearLayout card = new LinearLayout(ctx);
        card.setOrientation(LinearLayout.HORIZONTAL);
        card.setGravity(Gravity.CENTER_VERTICAL);
        card.setBackground(ContextCompat.getDrawable(ctx, R.drawable.stitch_glass_chip));
        card.setPadding(Ui.dp(ctx, 10), Ui.dp(ctx, 10), Ui.dp(ctx, 10), Ui.dp(ctx, 10));

        ImageView check = quadrantCheckbox(ctx, t);
        card.addView(check, new LinearLayout.LayoutParams(Ui.dp(ctx, 15), Ui.dp(ctx, 15)));

        LinearLayout text = new LinearLayout(ctx);
        text.setOrientation(LinearLayout.VERTICAL);
        TextView ttl = new TextView(ctx);
        ttl.setText(t.title);
        ttl.setTextColor(ContextCompat.getColor(ctx, t.status == Task.STATUS_COMPLETED
                ? R.color.text_secondary : R.color.text_primary));
        ttl.setTextSize(13);
        ttl.setTypeface(null, Typeface.BOLD);
        ttl.setMaxLines(2);
        if (t.status == Task.STATUS_COMPLETED) {
            ttl.setPaintFlags(ttl.getPaintFlags() | Paint.STRIKE_THRU_TEXT_FLAG);
        }
        text.addView(ttl);

        StringBuilder sub = new StringBuilder();
        if (t.dueEpochMs > 0) {
            sub.append(isOverdue(t) ? "Overdue · " : "Due ").append(
                    new SimpleDateFormat("dd MMM", Locale.getDefault()).format(t.dueEpochMs));
        }
        if (t.repeats != Recurrence.REPS_NONE) {
            if (sub.length() > 0) {
                sub.append("  ·  ");
            }
            sub.append(TaskEditor.describeRepeat(ctx, t));
        }
        if (sub.length() > 0) {
            TextView due = new TextView(ctx);
            due.setText(sub.toString());
            due.setTextColor(ContextCompat.getColor(ctx,
                    t.dueEpochMs > 0 && isOverdue(t) && t.status != Task.STATUS_COMPLETED
                            ? R.color.error : R.color.text_secondary));
            due.setTextSize(10);
            text.addView(due);
        }
        card.addView(text, new LinearLayout.LayoutParams(0,
                LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
        ((LinearLayout.LayoutParams) text.getLayoutParams()).setMargins(Ui.dp(ctx, 6), 0, 0, 0);

        TextView move = new TextView(ctx);
        move.setText("Move");
        move.setTextColor(ContextCompat.getColor(ctx, R.color.action));
        asAction(move);
        move.setPadding(Ui.dp(ctx, 6), 0, 0, 0);
        move.setOnClickListener(c -> moveMenu(ctx, t));
        card.addView(move);
        return card;
    }

    private void moveMenu(Context ctx, Task t) {
        new AlertDialog.Builder(ctx)
                .setTitle("Move to")
                .setItems(new String[]{"1 · Do First", "2 · Delegate", "3 · Schedule",
                        "4 · Low Priority"},
                        (d, which) -> {
                            int q = which + 1;
                            if (q != t.priorityQuadrant) {
                                t.priorityQuadrant = q;
                                t.updatedAt = System.currentTimeMillis();
                                taskDao().updateTask(t);
                                render();
                            }
                        })
                .setNegativeButton(R.string.action_cancel, null)
                .show();
    }

    // ------------------------------------------------------------------
    //  Timeline view: grouped by scheduled date
    // ------------------------------------------------------------------

    private View timelineView(List<Task> tasks) {
        Context ctx = root.getContext();
        ScrollView scroll = new ScrollView(ctx);
        scroll.setFillViewport(true);
        LinearLayout outer = new LinearLayout(ctx);
        outer.setOrientation(LinearLayout.VERTICAL);
        outer.setPadding(0, 0, 0, Ui.dp(ctx, 16));
        scroll.addView(outer, new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.WRAP_CONTENT));

        String[] groupNames = {"Overdue", "Today", "Tomorrow", "Upcoming", "Unscheduled"};
        for (int g = 0; g < groupNames.length; g++) {
            final int key = g;
            final String gKey = "tl" + g;
            List<Task> inGroup = new ArrayList<>();
            for (Task t : tasks) {
                if (timelineGroupOf(t) == key) {
                    inGroup.add(t);
                }
            }
            if (inGroup.isEmpty()) {
                continue;
            }
            boolean open = !collapsed.contains(gKey);

            LinearLayout group = new LinearLayout(ctx);
            group.setOrientation(LinearLayout.VERTICAL);
            group.setBackground(ContextCompat.getDrawable(ctx, R.drawable.glass_card));
            group.setPadding(Ui.dp(ctx, 12), Ui.dp(ctx, 10), Ui.dp(ctx, 12), Ui.dp(ctx, 10));
            LinearLayout.LayoutParams glp = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
            glp.setMargins(0, 0, 0, Ui.dp(ctx, 8));
            group.setLayoutParams(glp);

            LinearLayout header = new LinearLayout(ctx);
            header.setOrientation(LinearLayout.HORIZONTAL);
            header.setGravity(Gravity.CENTER_VERTICAL);
            TextView label = new TextView(ctx);
            label.setText(groupNames[g] + " (" + inGroup.size() + ")");
            label.setTextColor(ContextCompat.getColor(ctx,
                    key == 0 ? R.color.error : R.color.text_primary));
            label.setTextSize(15);
            label.setTypeface(null, Typeface.BOLD);
            header.addView(label, new LinearLayout.LayoutParams(0,
                    LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
            TextView toggle = new TextView(ctx);
            toggle.setText(open ? "Hide tasks" : "Show " + inGroup.size() + " task"
                    + (inGroup.size() == 1 ? "" : "s"));
            toggle.setTextColor(ContextCompat.getColor(ctx, R.color.action));
            asAction(toggle);
            toggle.setPadding(Ui.dp(ctx, 8), 0, 0, 0);
            header.addView(toggle);
            toggle.setOnClickListener(t2 -> {
                if (open) {
                    collapsed.add(gKey);
                } else {
                    collapsed.remove(gKey);
                }
                render();
            });
            group.addView(header);

            if (open) {
                for (Task t : inGroup) {
                    LinearLayout row = timelineRow(ctx, t);
                    group.addView(row);
                }
            }
            outer.addView(group);
        }
        return scroll;
    }

    private LinearLayout timelineRow(Context ctx, Task t) {
        LinearLayout row = new LinearLayout(ctx);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(0, Ui.dp(ctx, 4), 0, Ui.dp(ctx, 4));

        ImageView check = quadrantCheckbox(ctx, t);
        row.addView(check, new LinearLayout.LayoutParams(Ui.dp(ctx, 15), Ui.dp(ctx, 15)));

        LinearLayout text = new LinearLayout(ctx);
        text.setOrientation(LinearLayout.VERTICAL);
        text.setPadding(Ui.dp(ctx, 8), 0, 0, 0);
        TextView ttl = new TextView(ctx);
        ttl.setText(t.title);
        ttl.setTextColor(ContextCompat.getColor(ctx, t.status == Task.STATUS_COMPLETED
                ? R.color.text_secondary : R.color.text_primary));
        ttl.setTextSize(13);
        ttl.setTypeface(null, Typeface.BOLD);
        ttl.setSingleLine(true);
        ttl.setEllipsize(TextUtils.TruncateAt.END);
        if (t.status == Task.STATUS_COMPLETED) {
            ttl.setPaintFlags(ttl.getPaintFlags() | Paint.STRIKE_THRU_TEXT_FLAG);
        }
        text.addView(ttl);
        row.addView(text, new LinearLayout.LayoutParams(0,
                LinearLayout.LayoutParams.WRAP_CONTENT, 1f));

        TextView when = new TextView(ctx);
        when.setText(t.dueEpochMs > 0
                ? new SimpleDateFormat("dd MMM", Locale.getDefault()).format(t.dueEpochMs)
                : "No date");
        when.setTextColor(ContextCompat.getColor(ctx, R.color.text_secondary));
        when.setTextSize(11);
        row.addView(when);

        TextView resched = new TextView(ctx);
        resched.setText("Reschedule");
        resched.setTextColor(ContextCompat.getColor(ctx, R.color.action));
        asAction(resched);
        resched.setPadding(Ui.dp(ctx, 8), 0, 0, 0);
        resched.setOnClickListener(c -> rescheduleMenu(ctx, t));
        row.addView(resched);
        return row;
    }

    private void rescheduleMenu(Context ctx, Task t) {
        new AlertDialog.Builder(ctx)
                .setTitle("Reschedule " + t.title)
                .setItems(new String[]{"Today", "Tomorrow", "Next week", "Unschedule",
                        "Custom date-time"},
                        (d, which) -> {
                            Calendar c = Calendar.getInstance();
                            c.set(Calendar.HOUR_OF_DAY, 0);
                            c.set(Calendar.MINUTE, 0);
                            c.set(Calendar.SECOND, 0);
                            c.set(Calendar.MILLISECOND, 0);
                            long startOfToday = c.getTimeInMillis();
                            switch (which) {
                                case 0:
                                    t.dueEpochMs = startOfToday;
                                    break;
                                case 1:
                                    t.dueEpochMs = startOfToday + 86_400_000L;
                                    break;
                                case 2:
                                    t.dueEpochMs = startOfToday + 7 * 86_400_000L;
                                    break;
                                case 3:
                                    t.dueEpochMs = 0;
                                    break;
                                case 4:
                                    pickDueDateTime(ctx, t, () -> {
                                        t.updatedAt = System.currentTimeMillis();
                                        taskDao().updateTask(t);
                                        render();
                                    });
                                    d.dismiss();
                                    return;
                                default:
                                    break;
                            }
                            t.updatedAt = System.currentTimeMillis();
                            taskDao().updateTask(t);
                            render();
                        })
                .setNegativeButton(R.string.action_cancel, null)
                .show();
    }

    private void pickDueDateTime(Context ctx, Task t, Runnable onPicked) {
        long initial = t.dueEpochMs > 0 ? t.dueEpochMs : System.currentTimeMillis();
        Calendar c = Calendar.getInstance();
        c.setTimeInMillis(initial);
        new DatePickerDialog(ctx, (dp, y, mo, da) -> {
            c.set(y, mo, da);
            new TimePickerDialog(ctx, (tp, h, mi) -> {
                c.set(Calendar.HOUR_OF_DAY, h);
                c.set(Calendar.MINUTE, mi);
                c.set(Calendar.SECOND, 0);
                t.dueEpochMs = c.getTimeInMillis();
                onPicked.run();
            }, c.get(Calendar.HOUR_OF_DAY), c.get(Calendar.MINUTE), true).show();
        }, c.get(Calendar.YEAR), c.get(Calendar.MONTH), c.get(Calendar.DAY_OF_MONTH)).show();
    }

    /** 0=Overdue, 1=Today, 2=Tomorrow, 3=Upcoming, 4=Unscheduled. */
    private int timelineGroupOf(Task t) {
        if (t.dueEpochMs == 0) {
            return 4;
        }
        Calendar c = Calendar.getInstance();
        c.set(Calendar.HOUR_OF_DAY, 0);
        c.set(Calendar.MINUTE, 0);
        c.set(Calendar.SECOND, 0);
        c.set(Calendar.MILLISECOND, 0);
        long startOfToday = c.getTimeInMillis();
        if (t.dueEpochMs < startOfToday) {
            return 0;
        }
        if (t.dueEpochMs < startOfToday + 86_400_000L) {
            return 1;
        }
        if (t.dueEpochMs < startOfToday + 2 * 86_400_000L) {
            return 2;
        }
        return 3;
    }

    // ------------------------------------------------------------------
    //  Shared task row (Grid + List)
    // ------------------------------------------------------------------

    /** 15dp round completion checkbox: quadrant-tinted ring when open,
     *  success-tinted check when done (stitch matrix task row). */
    private ImageView quadrantCheckbox(Context ctx, Task t) {
        ImageView check = new ImageView(ctx);
        if (t.status == Task.STATUS_COMPLETED) {
            check.setImageResource(R.drawable.ic_check);
            check.setColorFilter(ContextCompat.getColor(ctx, R.color.success));
        } else {
            Drawable ring = ContextCompat.getDrawable(ctx, R.drawable.stitch_circle_check);
            ((GradientDrawable) ring.mutate()).setStroke(
                    Ui.dp(ctx, 2), ContextCompat.getColor(ctx,
                            TaskEditor.quadrantColorRes(t.priorityQuadrant)));
            check.setBackground(ring);
        }
        check.setOnClickListener(c -> toggleComplete(t));
        return check;
    }

    private View taskRow(Context ctx, Task t) {
        LinearLayout row = new LinearLayout(ctx);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setBackground(ContextCompat.getDrawable(ctx, R.drawable.stitch_glass_chip));
        row.setPadding(Ui.dp(ctx, 10), Ui.dp(ctx, 10), Ui.dp(ctx, 10), Ui.dp(ctx, 10));
        LinearLayout.LayoutParams rlp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        rlp.setMargins(0, Ui.dp(ctx, 4), 0, 0);
        row.setLayoutParams(rlp);

        ImageView check = quadrantCheckbox(ctx, t);
        row.addView(check, new LinearLayout.LayoutParams(Ui.dp(ctx, 15), Ui.dp(ctx, 15)));

        LinearLayout text = new LinearLayout(ctx);
        text.setOrientation(LinearLayout.VERTICAL);
        text.setPadding(Ui.dp(ctx, 8), 0, 0, 0);
        TextView ttl = new TextView(ctx);
        ttl.setText(t.title);
        ttl.setTextColor(ContextCompat.getColor(ctx, t.status == Task.STATUS_COMPLETED
                ? R.color.text_secondary : R.color.text_primary));
        ttl.setTextSize(11);
        ttl.setTypeface(null, Typeface.BOLD);
        ttl.setSingleLine(true);
        ttl.setEllipsize(TextUtils.TruncateAt.END);
        if (t.status == Task.STATUS_COMPLETED) {
            ttl.setPaintFlags(ttl.getPaintFlags() | Paint.STRIKE_THRU_TEXT_FLAG);
        }
        text.addView(ttl);

        StringBuilder meta = new StringBuilder();
        if (t.dueEpochMs > 0) {
            meta.append(isOverdue(t) && t.status != Task.STATUS_COMPLETED ? "Overdue · " : "Due ")
                    .append(new SimpleDateFormat("dd MMM", Locale.getDefault()).format(t.dueEpochMs));
        }
        if (t.repeats != Recurrence.REPS_NONE) {
            if (meta.length() > 0) {
                meta.append("  ·  ");
            }
            meta.append(TaskEditor.describeRepeat(ctx, t));
        }
        if (t.estimatedMinutes > 0) {
            if (meta.length() > 0) {
                meta.append("  ·  ");
            }
            meta.append(t.estimatedMinutes + " min");
        }
        if (meta.length() > 0) {
            TextView due = new TextView(ctx);
            due.setText(meta.toString());
            due.setTextColor(ContextCompat.getColor(ctx,
                    t.dueEpochMs > 0 && isOverdue(t) && t.status != Task.STATUS_COMPLETED
                            ? R.color.error : R.color.text_secondary));
            due.setTextSize(10);
            text.addView(due);
        }
        row.addView(text, new LinearLayout.LayoutParams(0,
                LinearLayout.LayoutParams.WRAP_CONTENT, 1f));

        TextView more = new TextView(ctx);
        more.setText("⋮");
        more.setTextColor(ContextCompat.getColor(ctx, R.color.text_secondary));
        more.setTextSize(14);
        more.setPadding(Ui.dp(ctx, 6), 0, 0, 0);
        more.setOnClickListener(c -> taskMenu(ctx, t));
        row.addView(more);
        return row;
    }

    private void taskMenu(Context ctx, Task t) {
        new AlertDialog.Builder(ctx)
                .setTitle(t.title)
                .setItems(new String[]{"Edit", "Move to…", "Archive", "Delete"},
                        (d, which) -> {
                            switch (which) {
                                case 0:
                                    TaskEditor.show(requireContext(), taskDao(), t, t.priorityQuadrant);
                                    break;
                                case 1:
                                    moveMenu(ctx, t);
                                    break;
                                case 2:
                                    t.archived = true;
                                    t.updatedAt = System.currentTimeMillis();
                                    taskDao().updateTask(t);
                                    render();
                                    break;
                                case 3:
                                    new AlertDialog.Builder(ctx)
                                            .setTitle("Delete task?")
                                            .setMessage(t.title)
                                            .setPositiveButton(R.string.action_delete,
                                                    (dd, w) -> {
                                                        taskDao().clearOccurrences(t.id);
                                                        taskDao().deleteTask(t);
                                                        render();
                                                    })
                                            .setNegativeButton(R.string.action_cancel, null)
                                            .show();
                                    break;
                                default:
                                    break;
                            }
                        })
                .setNegativeButton(R.string.action_cancel, null)
                .show();
    }

    // ------------------------------------------------------------------
    //  Action-text styling (spec P2.10): tappable text actions render as
    //  Text.Agami.Action (14sp / medium-500 / action colour). A tiny helper
    //  since these are code-created TextViews that can't reference the style.
    // ------------------------------------------------------------------

    private static void asAction(TextView t) {
        t.setTextSize(14f); // sp
        t.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
    }

    // ------------------------------------------------------------------
    //  Completion + overdue
    // ------------------------------------------------------------------

    private boolean isOverdue(Task t) {
        if (t.dueEpochMs == 0) {
            return false;
        }
        long today = Recurrence.epochDayOf(System.currentTimeMillis());
        if (t.repeats != Recurrence.REPS_NONE) {
            java.time.LocalDate todayDate = java.time.LocalDate.ofEpochDay(today);
            if (!Recurrence.occursOn(t, today, todayDate.getDayOfMonth(),
                    todayDate.getMonthValue(), Recurrence.dowOf(today))) {
                return false; // no occurrence today, nothing to be overdue
            }
            TaskOccurrence oc = taskDao().occurrence(t.id, today);
            return oc == null || !oc.completed;
        }
        return t.status != Task.STATUS_COMPLETED
                && t.dueEpochMs < System.currentTimeMillis();
    }

    /** Toggle completion. Recurring tasks toggle today's occurrence row (inserted on first use). */
    private void toggleComplete(Task t) {
        long now = System.currentTimeMillis();
        if (t.repeats != Recurrence.REPS_NONE) {
            long day = Recurrence.epochDayOf(now);
            TaskOccurrence oc = taskDao().occurrence(t.id, day);
            if (oc == null) {
                // First time today's occurrence is touched — create the row.
                TaskOccurrence fresh = new TaskOccurrence();
                fresh.taskId = t.id;
                fresh.occurrenceEpochDay = day;
                fresh.completed = false;
                fresh.completedAt = 0;
                taskDao().insertOccurrences(java.util.List.of(fresh));
            }
            boolean wasCompleted = taskDao().occurrence(t.id, day).completed;
            if (wasCompleted) {
                taskDao().resetOccurrence(t.id, day);
            } else {
                taskDao().setOccurrenceCompleted(t.id, day, true, now);
            }
            t.status = wasCompleted ? Task.STATUS_NOT_STARTED : Task.STATUS_COMPLETED;
            t.updatedAt = now;
            taskDao().updateTask(t);
        } else {
            t.status = t.status == Task.STATUS_COMPLETED ? Task.STATUS_NOT_STARTED
                    : Task.STATUS_COMPLETED;
            t.updatedAt = now;
            taskDao().updateTask(t);
        }
        render();
    }
}
