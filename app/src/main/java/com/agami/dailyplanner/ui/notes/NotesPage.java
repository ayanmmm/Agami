package com.agami.dailyplanner.ui.notes;

import android.app.AlertDialog;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.Typeface;
import android.os.Bundle;
import android.text.TextUtils;
import android.view.Gravity;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.GridLayout;
import android.widget.HorizontalScrollView;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import androidx.core.content.ContextCompat;

import com.agami.dailyplanner.R;
import com.agami.dailyplanner.data.dao.NoteDao;
import com.agami.dailyplanner.data.entity.Note;
import com.agami.dailyplanner.ui.kit.AgamiFragment;
import com.agami.dailyplanner.ui.kit.Ui;

import com.google.android.material.floatingactionbutton.FloatingActionButton;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Notes page, Google-Keep style: the Stitch search pill (search input +
 * checklist quick-capture + mic), a filter chip row (All / Pinned /
 * Checklists / Ideas, persisted), "Pinned"/"Others" sections over a
 * 2-column grid of pastel-tinted cards or a list (choice persisted in
 * SharedPreferences), and a terracotta FAB that opens the note editor.
 * The round label button reaches the Trash and bulk label edits.
 */
public class NotesPage extends AgamiFragment {

    private static final int LAYOUT_GRID = 0;
    private static final int LAYOUT_LIST = 1;
    private static final int FILTER_ALL = 0;
    private static final int FILTER_PINNED = 1;
    private static final int FILTER_CHECKLISTS = 2;
    private static final int FILTER_IDEAS = 3;

    /** Note-card pastel tints, cycled round-robin by card position. */
    private static final int[] CARD_TINTS = {
            R.drawable.stitch_note_tint_0,
            R.drawable.stitch_note_tint_1,
            R.drawable.stitch_note_tint_2,
            R.drawable.stitch_note_tint_3,
            R.drawable.stitch_note_tint_4};

    private NoteDao dao;

    private NoteDao noteDao() {
        if (dao == null) {
            dao = db().noteDao();
        }
        return dao;
    }

    /**
     * Open the note editor over any screen (used by Home's Quick Add, so the
     * user can create a note without leaving the home page).
     */
    public static void quickCreate(Context ctx) {
        NoteEditor.show(ctx,
                com.agami.dailyplanner.AgamiApp.get().db().noteDao(),
                null);
    }

    private View root;
    private TextView title;
    private TextView countLabel;
    private ImageView layoutToggle;
    private ImageView labelsBtn;
    private TextView chipAll;
    private TextView chipPinned;
    private TextView chipLists;
    private TextView chipIdeas;
    private boolean inTrash = false;
    private int layoutMode = LAYOUT_GRID;
    private int activeFilter = FILTER_ALL;
    private String searchQuery = "";
    private List<Note> cachedVisible = new ArrayList<>();
    private List<Note> cachedTrash = new ArrayList<>();

    @Override
    public View onCreateView(LayoutInflater inflater, ViewGroup container,
                             Bundle savedInstanceState) {
        root = inflater.inflate(R.layout.skeleton_page, container, false);
        // Replace the stub content with our own chrome.
        FrameLayout host = (FrameLayout) root;
        host.removeAllViews();

        Context ctx = root.getContext();
        SharedPreferences prefs = ctx.getSharedPreferences("agami_settings", Context.MODE_PRIVATE);
        layoutMode = prefs.getInt("notes_layout", LAYOUT_GRID);
        activeFilter = prefs.getInt("notes_filter", FILTER_ALL);

        // The skeleton root already carries the single 16dp screen gutter
        // (sp_screen); add only vertical space here, plus the dock clearance.
        LinearLayout outer = new LinearLayout(ctx);
        outer.setOrientation(LinearLayout.VERTICAL);
        int clearance = ctx.getResources().getDimensionPixelSize(R.dimen.sp_bottom_clearance);
        outer.setPadding(0, Ui.dp(ctx, 8), 0, clearance);

        // Header row: "Notes" 22sp title + a live count line underneath
        // (Stitch: "6 notes · 2 pinned", 11sp secondary), then the two
        // 36dp round glass buttons (layout toggle, label manager).
        LinearLayout titleCol = new LinearLayout(ctx);
        titleCol.setOrientation(LinearLayout.VERTICAL);
        title = new TextView(ctx);
        title.setText("Notes");
        applyStyle(title, R.style.Text_Agami_PageTitle);
        countLabel = new TextView(ctx);
        countLabel.setTextColor(ContextCompat.getColor(ctx, R.color.text_secondary));
        countLabel.setTextSize(android.util.TypedValue.COMPLEX_UNIT_SP, 11);
        LinearLayout.LayoutParams clc = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        clc.topMargin = Ui.dp(ctx, 2);
        titleCol.addView(countLabel, clc);
        layoutToggle = roundGlassButton(ctx,
                layoutMode == LAYOUT_GRID ? R.drawable.stitch_list : R.drawable.stitch_grid,
                "Switch to list view", c -> switchLayout());
        labelsBtn = roundGlassButton(ctx, R.drawable.ic_label, "Manage labels",
                c -> labelsManager(ctx));

        LinearLayout headerRow = new LinearLayout(ctx);
        headerRow.setOrientation(LinearLayout.HORIZONTAL);
        headerRow.setGravity(Gravity.CENTER_VERTICAL);
        LinearLayout.LayoutParams titleLp = new LinearLayout.LayoutParams(0,
                LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
        titleLp.gravity = Gravity.CENTER_VERTICAL;
        headerRow.addView(titleCol, titleLp);
        int btnSize = Ui.dp(ctx, 36);
        LinearLayout.LayoutParams tgLp = new LinearLayout.LayoutParams(
                btnSize, btnSize);
        tgLp.gravity = Gravity.CENTER_VERTICAL;
        tgLp.leftMargin = Ui.dp(ctx, 8);
        headerRow.addView(layoutToggle, tgLp);
        LinearLayout.LayoutParams lbLp = new LinearLayout.LayoutParams(
                btnSize, btnSize);
        lbLp.gravity = Gravity.CENTER_VERTICAL;
        lbLp.leftMargin = Ui.dp(ctx, 8);
        headerRow.addView(labelsBtn, lbLp);
        LinearLayout.LayoutParams hlp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        hlp.topMargin = Ui.dp(ctx, 4);
        hlp.bottomMargin = Ui.dp(ctx, 10);
        outer.addView(headerRow, hlp);

        // Search pill: glass 48dp bar, search icon, input, checklist + mic.
        LinearLayout searchBar = buildSearchBar(ctx);
        LinearLayout.LayoutParams slp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT);
        slp.bottomMargin = Ui.dp(ctx, 10);
        outer.addView(searchBar, slp);

        // Filter chip row (All / Pinned / Checklists / Ideas).
        chipAll = filterChip(ctx, "All", c -> setFilter(FILTER_ALL));
        chipPinned = filterChip(ctx, "Pinned", c -> setFilter(FILTER_PINNED));
        chipLists = filterChip(ctx, "Checklists", c -> setFilter(FILTER_CHECKLISTS));
        chipIdeas = filterChip(ctx, "Ideas", c -> setFilter(FILTER_IDEAS));
        LinearLayout chips = new LinearLayout(ctx);
        chips.setOrientation(LinearLayout.HORIZONTAL);
        chips.setGravity(Gravity.CENTER_VERTICAL);
        chips.addView(chipAll);
        chips.addView(chipPinned, chipLp(ctx));
        chips.addView(chipLists, chipLp(ctx));
        chips.addView(chipIdeas, chipLp(ctx));
        // Horizontally scrollable so long labels (e.g. "Checklists") never wrap
        // to a second line on narrow viewports (Stitch: overflow-x-auto chip row).
        HorizontalScrollView chipScroll = new HorizontalScrollView(ctx);
        chipScroll.setFillViewport(true);
        chipScroll.setOverScrollMode(View.OVER_SCROLL_NEVER);
        chipScroll.setHorizontalScrollBarEnabled(false);
        chipScroll.setPadding(0, 0, 0, Ui.dp(ctx, 4));
        chipScroll.addView(chips);
        LinearLayout.LayoutParams clp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        clp.bottomMargin = Ui.dp(ctx, 10);
        outer.addView(chipScroll, clp);
        paintFilterChips(ctx);

        // Content container.
        FrameLayout content = new FrameLayout(ctx);
        content.setId(View.generateViewId());
        outer.addView(content, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f));

        host.addView(outer, new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT));

        // Terracotta FAB (Stitch: 56dp circle, fab_action, 16dp side margin;
        // the fragment container already reserves dock + 16dp clearance).
        FloatingActionButton fab = new FloatingActionButton(ctx);
        fab.setShapeAppearanceModel(
                com.google.android.material.shape.ShapeAppearanceModel.builder()
                        .setAllCornerSizes(50)
                        .build());
        fab.setImageResource(R.drawable.ic_add);
        fab.setBackgroundTintList(android.content.res.ColorStateList.valueOf(
                ContextCompat.getColor(ctx, R.color.fab_action)));
        fab.setOnClickListener(f -> NoteEditor.show(requireContext(), noteDao(), null));
        FrameLayout.LayoutParams flp = new FrameLayout.LayoutParams(
                Ui.dp(ctx, 56), Ui.dp(ctx, 56));
        flp.gravity = Gravity.BOTTOM | Gravity.END;
        flp.setMargins(0, 0, Ui.dp(ctx, 16), 0);
        host.addView(fab, flp);

        this.content = content;
        refreshHeaderUi();

        observe(noteDao().visibleNotes(), (androidx.lifecycle.Observer<Object>) obs -> {
            List<Note> notes = (List<Note>) obs;
            cachedVisible = notes == null ? new ArrayList<Note>() : new ArrayList<>(notes);
            render();
        });
        observe(noteDao().trashedNotes(), (androidx.lifecycle.Observer<Object>) obs -> {
            List<Note> notes = (List<Note>) obs;
            cachedTrash = notes == null ? new ArrayList<Note>() : new ArrayList<>(notes);
            if (inTrash) {
                render();
            }
        });
        render();
        return root;
    }

    private FrameLayout content;

    @Override
    public void onDestroyView() {
        root = null;
        content = null;
        title = null;
        layoutToggle = null;
        labelsBtn = null;
        chipAll = null;
        chipPinned = null;
        chipLists = null;
        chipIdeas = null;
        super.onDestroyView();
    }

    // ------------------------------------------------------------------
    //  Chrome
    // ------------------------------------------------------------------

    /** Apply one of the shared Text.Agami.* styles from a resource id. */
    private static void applyStyle(View v, int styleRes) {
        Context ctx = v.getContext();
        TextView tv = (TextView) v;
        if (styleRes == R.style.Text_Agami_PageTitle) { // 22sp/700, on-surface
            tv.setTextSize(22f);
            tv.setTextColor(ContextCompat.getColor(ctx, R.color.text_primary));
            tv.setTypeface(null, Typeface.BOLD);
        } else if (styleRes == R.style.Text_Agami_GroupHeading) { // 13sp/600
            tv.setTextSize(13f);
            tv.setTextColor(ContextCompat.getColor(ctx, R.color.text_secondary));
            tv.setTypeface(null, Typeface.BOLD);
        }
    }

    /** 36dp round glass button (Stitch header icon). */
    private ImageView roundGlassButton(Context ctx, int icon, String desc,
                                       View.OnClickListener click) {
        ImageView iv = new ImageView(ctx);
        iv.setImageResource(icon);
        iv.setColorFilter(ContextCompat.getColor(ctx, R.color.text_primary));
        iv.setBackground(ContextCompat.getDrawable(ctx, R.drawable.stitch_circle_glass));
        int pad = Ui.dp(ctx, 7);
        iv.setPadding(pad, pad, pad, pad);
        iv.setScaleType(ImageView.ScaleType.FIT_CENTER);
        iv.setContentDescription(desc);
        iv.setOnClickListener(click);
        return iv;
    }

    /** The Stitch search pill: search icon + input + checklist + mic. */
    private LinearLayout buildSearchBar(Context ctx) {
        LinearLayout bar = new LinearLayout(ctx);
        bar.setOrientation(LinearLayout.HORIZONTAL);
        bar.setGravity(Gravity.CENTER_VERTICAL);
        bar.setBackground(ContextCompat.getDrawable(ctx, R.drawable.bar_search));
        bar.setMinimumHeight(Ui.dp(ctx, 48));
        bar.setPadding(Ui.dp(ctx, 14), 0, Ui.dp(ctx, 10), 0);

        ImageView searchIcon = new ImageView(ctx);
        searchIcon.setImageResource(R.drawable.ic_search);
        searchIcon.setColorFilter(ContextCompat.getColor(ctx, R.color.text_secondary));
        LinearLayout.LayoutParams silp = new LinearLayout.LayoutParams(
                Ui.dp(ctx, 20), Ui.dp(ctx, 20));
        silp.gravity = Gravity.CENTER_VERTICAL;
        bar.addView(searchIcon, silp);

        final EditText search = new EditText(ctx);
        search.setHint("Search notes, checklists, tags...");
        search.setSingleLine(true);
        search.setBackground(null);
        search.setTextColor(ContextCompat.getColor(ctx, R.color.text_primary));
        search.setHintTextColor(ContextCompat.getColor(ctx, R.color.text_secondary));
        search.setTextSize(14);
        LinearLayout.LayoutParams inp = new LinearLayout.LayoutParams(0,
                ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        inp.leftMargin = Ui.dp(ctx, 8);
        inp.rightMargin = Ui.dp(ctx, 4);
        inp.gravity = Gravity.CENTER_VERTICAL;
        bar.addView(search, inp);

        // Stitch order: checklist quick-capture (glass disc) then mic.
        ImageView listBtn = new ImageView(ctx);
        listBtn.setImageResource(R.drawable.stitch_checklist);
        listBtn.setColorFilter(ContextCompat.getColor(ctx, R.color.action));
        listBtn.setBackground(ContextCompat.getDrawable(ctx, R.drawable.stitch_circle_glass));
        LinearLayout.LayoutParams llp = new LinearLayout.LayoutParams(
                Ui.dp(ctx, 32), Ui.dp(ctx, 32));
        llp.gravity = Gravity.CENTER_VERTICAL;
        llp.leftMargin = Ui.dp(ctx, 4);
        bar.addView(listBtn, llp);
        listBtn.setOnClickListener(c -> NoteEditor.quickChecklist(ctx, noteDao()));

        ImageView mic = new ImageView(ctx);
        mic.setImageResource(R.drawable.stitch_mic);
        mic.setColorFilter(ContextCompat.getColor(ctx, R.color.text_secondary));
        LinearLayout.LayoutParams mlp = new LinearLayout.LayoutParams(
                Ui.dp(ctx, 32), Ui.dp(ctx, 32));
        mlp.gravity = Gravity.CENTER_VERTICAL;
        mlp.leftMargin = Ui.dp(ctx, 4);
        bar.addView(mic, mlp);

        search.setOnEditorActionListener((v, actionId, event) -> {
            searchQuery = search.getText().toString().trim().toLowerCase(Locale.ROOT);
            render();
            return true;
        });
        return bar;
    }

    private static LinearLayout.LayoutParams chipLp(Context ctx) {
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.leftMargin = Ui.dp(ctx, 8);
        return lp;
    }

    /** Filter chip: selected = solid action + white; unselected = chip_glass. */
    private TextView filterChip(Context ctx, String label, View.OnClickListener onClick) {
        TextView chip = new TextView(ctx);
        chip.setText(label);
        chip.setTextSize(android.util.TypedValue.COMPLEX_UNIT_SP, 12);
        chip.setTypeface(null, Typeface.BOLD);
        chip.setSingleLine(true);
        chip.setEllipsize(android.text.TextUtils.TruncateAt.END);
        chip.setGravity(Gravity.CENTER);
        chip.setPadding(Ui.dp(ctx, 12), Ui.dp(ctx, 8), Ui.dp(ctx, 12), Ui.dp(ctx, 8));
        chip.setMinimumWidth(Ui.dp(ctx, 48));
        chip.setOnClickListener(onClick);
        return chip;
    }

    private void setFilter(int filter) {
        activeFilter = filter;
        root.getContext().getSharedPreferences("agami_settings", Context.MODE_PRIVATE)
                .edit().putInt("notes_filter", activeFilter).apply();
        paintFilterChips(ctx());
        render();
    }

    private Context ctx() {
        return root != null ? root.getContext() : requireContext();
    }

    private void paintFilterChips(Context ctx) {
        if (chipAll == null) {
            return;
        }
        paintChip(ctx, chipAll, activeFilter == FILTER_ALL);
        paintChip(ctx, chipPinned, activeFilter == FILTER_PINNED);
        paintChip(ctx, chipLists, activeFilter == FILTER_CHECKLISTS);
        paintChip(ctx, chipIdeas, activeFilter == FILTER_IDEAS);
    }

    private static void paintChip(Context ctx, TextView chip, boolean selected) {
        chip.setBackground(ContextCompat.getDrawable(ctx, selected
                ? R.drawable.stitch_chip_solid : R.drawable.stitch_pill_glass));
        chip.setTextColor(ContextCompat.getColor(ctx, selected
                ? R.color.on_action : R.color.text_primary));
    }

    private void switchLayout() {
        layoutMode = layoutMode == LAYOUT_GRID ? LAYOUT_LIST : LAYOUT_GRID;
        root.getContext().getSharedPreferences("agami_settings", Context.MODE_PRIVATE)
                .edit().putInt("notes_layout", layoutMode).apply();
        refreshHeaderUi();
        render();
    }

    private void refreshHeaderUi() {
        if (title == null || layoutToggle == null) {
            return;
        }
        Context ctx = title.getContext();
        title.setText(inTrash ? "Trash" : "Notes");
        if (countLabel != null) {
            int pinnedCount = 0;
            for (Note n : cachedVisible) {
                if (n.pinned && !n.archived) {
                    pinnedCount++;
                }
            }
            countLabel.setText(cachedVisible.size() + " notes · "
                    + pinnedCount + " pinned");
        }
        layoutToggle.setImageResource(layoutMode == LAYOUT_GRID
                ? R.drawable.stitch_list : R.drawable.stitch_grid);
        layoutToggle.setVisibility(inTrash ? View.GONE : View.VISIBLE);
        paintFilterChips(ctx);
        if (inTrash) {
            // In trash hide the filter row's relevance: keep chips but they
            // filter nothing; simplest is to grey them out visually.
        }
    }

    /** Label manager: Trash entry + bulk label edit. */
    private void labelsManager(Context ctx) {
        new AlertDialog.Builder(ctx)
                .setTitle(inTrash ? "Trash" : "Labels")
                .setItems(inTrash ? new String[]{"Back to Notes"}
                        : new String[]{"Trash", "Edit a note's labels"},
                        (d, which) -> {
                            if (inTrash) {
                                inTrash = false;
                                refreshHeaderUi();
                                render();
                            } else if (which == 0) {
                                inTrash = true;
                                refreshHeaderUi();
                                render();
                            } else {
                                editNoteLabels(ctx);
                            }
                        })
                .setNegativeButton(R.string.action_cancel, null)
                .show();
    }

    private void editNoteLabels(Context ctx) {
        if (cachedVisible.isEmpty()) {
            new AlertDialog.Builder(ctx)
                    .setTitle("Labels")
                    .setMessage("No notes to edit yet.")
                    .setPositiveButton(android.R.string.ok, null)
                    .show();
            return;
        }
        Note n = cachedVisible.get(0);
        editLabels(ctx, n);
    }

    // ------------------------------------------------------------------
    //  Rendering
    // ------------------------------------------------------------------

    private void render() {
        if (content == null || root == null) {
            return;
        }
        refreshHeaderUi(); // keeps the "N notes · M pinned" line current
        content.removeAllViews();
        Context ctx = content.getContext();

        if (inTrash) {
            renderTrash(ctx);
            return;
        }

        List<Note> shown = new ArrayList<>();
        for (Note n : cachedVisible) {
            if (matchesFilter(n) && matchesSearch(n)) {
                shown.add(n);
            }
        }

        if (cachedVisible.isEmpty()) {
            content.addView(Ui.emptyState(ctx, R.string.empty_notes,
                    ctx.getString(R.string.action_add),
                    c -> NoteEditor.show(ctx, noteDao(), null)),
                    new FrameLayout.LayoutParams(FrameLayout.LayoutParams.MATCH_PARENT,
                            FrameLayout.LayoutParams.WRAP_CONTENT));
            return;
        }

        LinearLayout outer = new LinearLayout(ctx);
        outer.setOrientation(LinearLayout.VERTICAL);
        outer.setPadding(0, 0, 0, Ui.dp(ctx, 16));

        List<Note> pinned = new ArrayList<>();
        List<Note> other = new ArrayList<>();
        for (Note n : shown) {
            if (n.pinned) {
                pinned.add(n);
            } else {
                other.add(n);
            }
        }
        int cardIndex = 0;
        if (!pinned.isEmpty()) {
            outer.addView(sectionHeading(ctx, "Pinned"));
            outer.addView(notesSection(ctx, pinned, cardIndex));
            cardIndex += pinned.size();
        }
        if (!other.isEmpty()) {
            outer.addView(sectionHeading(ctx, "Others"));
            outer.addView(notesSection(ctx, other, cardIndex));
        }
        if (pinned.isEmpty() && other.isEmpty()) {
            TextView none = new TextView(ctx);
            none.setText("No notes match “" + searchQuery + "”");
            none.setTextColor(ContextCompat.getColor(ctx, R.color.text_secondary));
            none.setTextSize(14);
            none.setPadding(0, Ui.dp(ctx, 24), 0, 0);
            outer.addView(none);
        }

        ScrollView scroll = new ScrollView(ctx);
        scroll.setFillViewport(true);
        scroll.addView(outer, new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.WRAP_CONTENT));
        content.addView(scroll, new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.MATCH_PARENT));
    }

    private boolean matchesFilter(Note n) {
        switch (activeFilter) {
            case FILTER_PINNED:
                return n.pinned;
            case FILTER_CHECKLISTS:
                return n.type == Note.TYPE_CHECKLIST;
            case FILTER_IDEAS:
                return n.type == Note.TYPE_TEXT;
            default:
                return true;
        }
    }

    private boolean matchesSearch(Note n) {
        if (searchQuery.isEmpty()) {
            return true;
        }
        String hay = (n.title + " " + n.content + " " + n.labels + " " + n.itemsJson)
                .toLowerCase(Locale.ROOT);
        return hay.contains(searchQuery);
    }

    private View sectionHeading(Context ctx, String label) {
        TextView t = new TextView(ctx);
        t.setText(label);
        t.setTextColor(ContextCompat.getColor(ctx, R.color.text_secondary));
        t.setTextSize(android.util.TypedValue.COMPLEX_UNIT_SP, 11);
        t.setTypeface(null, Typeface.BOLD);
        t.setLetterSpacing(0.04f);
        t.setAllCaps(true); // Stitch: "PINNED" / "OTHERS" group captions
        t.setPadding(Ui.dp(ctx, 4), Ui.dp(ctx, 12), Ui.dp(ctx, 4), Ui.dp(ctx, 6));
        return t;
    }

    /** A 2-column grid or a vertical list of tinted note cards. */
    private View notesSection(Context ctx, List<Note> notes, int startIndex) {
        int cardIndex = startIndex;
        if (layoutMode == LAYOUT_LIST) {
            LinearLayout list = new LinearLayout(ctx);
            list.setOrientation(LinearLayout.VERTICAL);
            for (Note n : notes) {
                View card = noteCard(ctx, n, cardIndex++);
                LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT,
                        LinearLayout.LayoutParams.WRAP_CONTENT);
                lp.setMargins(0, 0, 0, Ui.dp(ctx, 8));
                list.addView(card, lp);
            }
            return list;
        }
        HorizontalScrollView h = new HorizontalScrollView(ctx);
        h.setFillViewport(true);
        GridLayout grid = new GridLayout(ctx);
        grid.setColumnCount(2);
        grid.setOrientation(GridLayout.HORIZONTAL);
        grid.setPadding(0, 0, Ui.dp(ctx, 8), 0);
        for (int i = 0; i < notes.size(); i++) {
            Note n = notes.get(i);
            View card = noteCard(ctx, n, cardIndex++);
            GridLayout.LayoutParams lp = new GridLayout.LayoutParams(
                    GridLayout.spec(GridLayout.UNDEFINED), GridLayout.spec(GridLayout.UNDEFINED));
            lp.width = 0;
            lp.columnSpec = GridLayout.spec(GridLayout.UNDEFINED, 1f);
            lp.setMargins(Ui.dp(ctx, 4), Ui.dp(ctx, 4), 0, 0);
            grid.addView(card, lp);
        }
        h.addView(grid, new ViewGroup.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT,
                ViewGroup.LayoutParams.WRAP_CONTENT));
        return h;
    }

    private View noteCard(Context ctx, Note n, int index) {
        com.agami.dailyplanner.AgamiApp app =
                com.agami.dailyplanner.AgamiApp.get();
        boolean is24h = app != null && app.settings().use24h();
        boolean wide = layoutMode == LAYOUT_LIST;
        View card = LayoutInflater.from(ctx)
                .inflate(wide ? R.layout.note_card : R.layout.item_note_grid, null);

        // Round-robin pastel tint by position (Stitch card cycling).
        card.findViewById(R.id.note_card_root).setBackground(
                ContextCompat.getDrawable(ctx, CARD_TINTS[index % CARD_TINTS.length]));

        View accent = card.findViewById(R.id.note_accent);
        if (accent != null) {
            accent.setVisibility(View.GONE);
        }
        ImageView pinBadge = card.findViewById(R.id.note_pin_badge);
        pinBadge.setVisibility(n.pinned ? View.VISIBLE : View.INVISIBLE);
        pinBadge.setColorFilter(ContextCompat.getColor(ctx, R.color.action));

        TextView titleView = card.findViewById(R.id.note_title);
        if (!TextUtils.isEmpty(n.title)) {
            titleView.setVisibility(View.VISIBLE);
            titleView.setText(n.title);
        } else {
            titleView.setVisibility(View.GONE);
        }

        // Stitch: checklist notes render checkbox rows in the card; text
        // notes show a truncated preview instead.
        TextView body = card.findViewById(R.id.note_body);
        LinearLayout itemsBox = card.findViewById(R.id.note_items_box);
        List<NoteEditor.Item> items = n.type == Note.TYPE_CHECKLIST
                ? NoteEditor.parseItems(n.itemsJson) : new ArrayList<>();
        if (n.type == Note.TYPE_CHECKLIST) {
            body.setVisibility(View.GONE);
            itemsBox.removeAllViews();
            int shown = 0;
            for (NoteEditor.Item it : items) {
                if (shown >= 4) {
                    break; // Stitch cards show at most 4 rows
                }
                itemsBox.addView(checklistRow(ctx, it));
                shown++;
            }
            if (items.size() > 4) {
                TextView more = new TextView(ctx);
                more.setText("+" + (items.size() - 4) + " more");
                more.setTextColor(ContextCompat.getColor(ctx, R.color.text_secondary));
                more.setTextSize(android.util.TypedValue.COMPLEX_UNIT_SP, 11);
                more.setPadding(0, Ui.dp(ctx, 2), 0, 0);
                itemsBox.addView(more);
            }
            itemsBox.setVisibility(View.VISIBLE);
        } else {
            body.setVisibility(View.VISIBLE);
            body.setText(displayBody(n));
            itemsBox.setVisibility(View.GONE);
        }

        TextView meta = card.findViewById(R.id.note_meta);
        StringBuilder m = new StringBuilder();
        m.append(new SimpleDateFormat("dd MMM", Locale.getDefault()).format(n.modifiedAt));
        if (n.type == Note.TYPE_CHECKLIST) {
            int done = 0;
            for (NoteEditor.Item i : items) {
                if (i.done) {
                    done++;
                }
            }
            m.append("  ·  ").append(done).append("/").append(items.size());
        }
        meta.setText(m.toString());

        // Tag chips: one chip per label in the labels string.
        View tagsBox = card.findViewById(R.id.note_tags);
        if (tagsBox != null) {
            ViewGroup tagRow = (ViewGroup) ((HorizontalScrollView) tagsBox).getChildAt(0);
            tagRow.removeAllViews();
            if (!TextUtils.isEmpty(n.labels)) {
                for (String label : n.labels.split(",")) {
                    String t = label.trim();
                    if (t.isEmpty()) {
                        continue;
                    }
                    tagRow.addView(tagChip(ctx, t));
                }
                tagsBox.setVisibility(View.VISIBLE);
            } else {
                tagsBox.setVisibility(View.GONE);
            }
        }

        // Alarm chip: reminder timestamp, mono 11sp.
        View alarm = card.findViewById(R.id.note_alarm);
        if (alarm != null) {
            if (n.reminderEpochMs > 0) {
                TextView when = card.findViewById(R.id.note_alarm_time);
                when.setText(new SimpleDateFormat(is24h ? "EEE, HH:mm" : "EEE, h:mm a",
                        Locale.getDefault()).format(n.reminderEpochMs));
                alarm.setVisibility(View.VISIBLE);
            } else {
                alarm.setVisibility(View.GONE);
            }
        }

        TextView actions = card.findViewById(R.id.note_actions);
        if (actions != null) {
            actions.setVisibility(View.VISIBLE);
            if (n.deleted) {
                actions.setText("Restore · Delete forever");
                actions.setOnClickListener(a -> trashActions(ctx, n));
            } else {
                actions.setText(n.pinned ? "Unpin · Archive · More" : "Pin · Archive · More");
                actions.setTextColor(ContextCompat.getColor(ctx, R.color.action));
                actions.setOnClickListener(a -> noteActions(ctx, n));
            }
        }

        card.setOnClickListener(c -> NoteEditor.show(ctx, noteDao(), n));
        if (wide) {
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
            card.setLayoutParams(lp);
        }
        return card;
    }

    private TextView tagChip(Context ctx, String label) {
        TextView chip = new TextView(ctx);
        chip.setText(label);
        chip.setTextSize(android.util.TypedValue.COMPLEX_UNIT_SP, 11);
        chip.setTextColor(ContextCompat.getColor(ctx, R.color.text_primary));
        // Stitch: tag chips are rounded-full 85%-white pills.
        chip.setBackground(ContextCompat.getDrawable(ctx, R.drawable.stitch_pill_glass));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.rightMargin = Ui.dp(ctx, 6);
        chip.setLayoutParams(lp);
        chip.setPadding(Ui.dp(ctx, 8), Ui.dp(ctx, 4), Ui.dp(ctx, 8), Ui.dp(ctx, 4));
        return chip;
    }

    /** One non-interactive checklist row on a card: ring + 13sp item,
     *  struck-through + secondary when done (stitch grid card rows). */
    private LinearLayout checklistRow(Context ctx, NoteEditor.Item it) {
        LinearLayout row = new LinearLayout(ctx);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(0, Ui.dp(ctx, 2), 0, Ui.dp(ctx, 2));

        ImageView ring = new ImageView(ctx);
        LinearLayout.LayoutParams rl = new LinearLayout.LayoutParams(
                Ui.dp(ctx, 16), Ui.dp(ctx, 16));
        if (it.done) {
            // Filled ring + white tick (stitch: checked item).
            android.graphics.drawable.GradientDrawable fill =
                    new android.graphics.drawable.GradientDrawable();
            fill.setShape(android.graphics.drawable.GradientDrawable.OVAL);
            fill.setColor(ContextCompat.getColor(ctx, R.color.action));
            ring.setBackground(fill);
            ring.setImageResource(R.drawable.ic_check);
            ring.setColorFilter(ContextCompat.getColor(ctx, R.color.on_action));
            ring.setPadding(Ui.dp(ctx, 4), Ui.dp(ctx, 4), Ui.dp(ctx, 4), Ui.dp(ctx, 4));
        } else {
            android.graphics.drawable.GradientDrawable ringShape =
                    new android.graphics.drawable.GradientDrawable();
            ringShape.setShape(android.graphics.drawable.GradientDrawable.OVAL);
            ringShape.setStroke(Ui.dp(ctx, 2),
                    ContextCompat.getColor(ctx, R.color.action));
            ring.setBackground(ringShape);
        }
        row.addView(ring, rl);

        TextView label = new TextView(ctx);
        label.setText(it.text);
        label.setTextColor(ContextCompat.getColor(ctx, it.done
                ? R.color.text_secondary : R.color.text_primary));
        label.setTextSize(android.util.TypedValue.COMPLEX_UNIT_SP, 13);
        label.setSingleLine(true);
        label.setEllipsize(android.text.TextUtils.TruncateAt.END);
        if (it.done) {
            label.setPaintFlags(label.getPaintFlags()
                    | android.graphics.Paint.STRIKE_THRU_TEXT_FLAG);
        }
        LinearLayout.LayoutParams llp = new LinearLayout.LayoutParams(0,
                ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        llp.leftMargin = Ui.dp(ctx, 8);
        row.addView(label, llp);
        return row;
    }

    private void renderTrash(Context ctx) {
        if (cachedTrash.isEmpty()) {
            content.addView(Ui.emptyState(ctx, R.string.empty_notes, "Back to Notes", c -> {
                inTrash = false;
                refreshHeaderUi();
                render();
            }), new FrameLayout.LayoutParams(FrameLayout.LayoutParams.MATCH_PARENT,
                    FrameLayout.LayoutParams.WRAP_CONTENT));
            return;
        }
        LinearLayout outer = new LinearLayout(ctx);
        outer.setOrientation(LinearLayout.VERTICAL);
        outer.setPadding(0, 0, 0, Ui.dp(ctx, 16));
        outer.addView(sectionHeading(ctx, "Trash"));
        int cardIndex = 0;
        for (Note n : cachedTrash) {
            View card = noteCard(ctx, n, cardIndex++);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
            lp.setMargins(0, 0, 0, Ui.dp(ctx, 8));
            card.setLayoutParams(lp);
            outer.addView(card);
        }
        ScrollView scroll = new ScrollView(ctx);
        scroll.setFillViewport(true);
        scroll.addView(outer, new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.WRAP_CONTENT));
        content.addView(scroll, new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.MATCH_PARENT));
    }

    // ------------------------------------------------------------------
    //  Per-note actions
    // ------------------------------------------------------------------

    private void noteActions(Context ctx, Note n) {
        new AlertDialog.Builder(ctx)
                .setTitle(TextUtils.isEmpty(n.title) ? "Note" : n.title)
                .setItems(new String[]{
                        n.pinned ? "Unpin" : "Pin",
                        "Archive",
                        "Duplicate",
                        "Share",
                        "Move to Trash",
                        TextUtils.isEmpty(n.labels) ? "Add label" : "Edit labels"},
                        (d, which) -> {
                            switch (which) {
                                case 0:
                                    n.pinned = !n.pinned;
                                    n.modifiedAt = System.currentTimeMillis();
                                    noteDao().updateNote(n);
                                    break;
                                case 1:
                                    n.archived = true;
                                    n.modifiedAt = System.currentTimeMillis();
                                    noteDao().updateNote(n);
                                    break;
                                case 2:
                                    Note dup = new Note();
                                    dup.title = n.title;
                                    dup.content = n.content;
                                    dup.itemsJson = n.itemsJson;
                                    dup.type = n.type;
                                    dup.color = n.color;
                                    dup.labels = n.labels;
                                    dup.reminderEpochMs = n.reminderEpochMs;
                                    dup.createdAt = System.currentTimeMillis();
                                    dup.modifiedAt = dup.createdAt;
                                    noteDao().insertNote(dup);
                                    break;
                                case 3:
                                    shareNote(ctx, n);
                                    break;
                                case 4:
                                    n.deleted = true;
                                    n.modifiedAt = System.currentTimeMillis();
                                    noteDao().updateNote(n);
                                    break;
                                case 5:
                                    editLabels(ctx, n);
                                    break;
                                default:
                                    break;
                            }
                        })
                .setNegativeButton(R.string.action_cancel, null)
                .show();
    }

    private void trashActions(Context ctx, Note n) {
        new AlertDialog.Builder(ctx)
                .setTitle("This note is in Trash")
                .setItems(new String[]{"Restore", "Delete forever"},
                        (d, which) -> {
                            if (which == 0) {
                                noteDao().restoreNote(n.id, System.currentTimeMillis());
                                n.deleted = false;
                                n.modifiedAt = System.currentTimeMillis();
                                noteDao().updateNote(n);
                            } else {
                                new AlertDialog.Builder(ctx)
                                        .setTitle("Delete forever?")
                                        .setMessage(TextUtils.isEmpty(n.title)
                                                ? "This note" : n.title)
                                        .setPositiveButton(R.string.action_delete,
                                                (dd, w) -> noteDao().purgeNote(n.id))
                                        .setNegativeButton(R.string.action_cancel, null)
                                        .show();
                            }
                        })
                .setNegativeButton(R.string.action_cancel, null)
                .show();
    }

    private void shareNote(Context ctx, Note n) {
        String text = (TextUtils.isEmpty(n.title) ? "" : n.title + "\n") + displayBody(n);
        Intent send = new Intent(Intent.ACTION_SEND);
        send.setType("text/plain");
        send.putExtra(Intent.EXTRA_TEXT, text);
        ctx.startActivity(Intent.createChooser(send, "Share note"));
    }

    private void editLabels(Context ctx, Note n) {
        EditText et = new EditText(ctx);
        et.setHint("Labels (comma separated)");
        et.setText(n.labels);
        et.setSingleLine(true);
        et.setPadding(Ui.dp(ctx, 16), Ui.dp(ctx, 8), Ui.dp(ctx, 16), Ui.dp(ctx, 8));
        new AlertDialog.Builder(ctx)
                .setTitle("Labels")
                .setView(et)
                .setPositiveButton("Save", (d, w) -> {
                    n.labels = et.getText().toString().trim();
                    n.modifiedAt = System.currentTimeMillis();
                    noteDao().updateNote(n);
                })
                .setNegativeButton(R.string.action_cancel, null)
                .show();
    }

    /** Plain-text preview: checklists render as "• item" lines. */
    private String displayBody(Note n) {
        if (n.type == Note.TYPE_CHECKLIST) {
            StringBuilder b = new StringBuilder();
            for (NoteEditor.Item i : NoteEditor.parseItems(n.itemsJson)) {
                if (b.length() > 0) {
                    b.append("\n");
                }
                b.append(i.done ? "☑ " : "☐ ").append(i.text);
            }
            return b.length() == 0 ? "Checklist" : b.toString();
        }
        return TextUtils.isEmpty(n.content) ? "Empty note" : n.content;
    }
}
