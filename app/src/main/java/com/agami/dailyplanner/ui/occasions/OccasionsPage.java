package com.agami.dailyplanner.ui.occasions;

import android.content.Context;
import android.graphics.Typeface;
import android.os.Bundle;
import android.view.Gravity;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AlertDialog;
import androidx.core.content.ContextCompat;

import com.agami.dailyplanner.R;
import com.agami.dailyplanner.data.OccasionMath;
import com.agami.dailyplanner.data.entity.GiftPlan;
import com.agami.dailyplanner.data.entity.Occasion;
import com.agami.dailyplanner.ui.kit.AgamiFragment;
import com.agami.dailyplanner.ui.kit.Dialogs;
import com.agami.dailyplanner.ui.kit.Ui;

import java.time.LocalDate;
import java.time.ZonedDateTime;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;

/**
 * Occasions module: birthdays/anniversaries/festivals with computed next
 * occurrence and a never-negative countdown, plus optional gift plans.
 */
public class OccasionsPage extends AgamiFragment {

    private LinearLayout list;
    private LinearLayout featured;
    private TextView emptyMsg;
    private TextView countLabel;
    private LinearLayout searchBar;
    private EditText searchInput;
    private final List<TextView> filterChips = new ArrayList<>();
    private int activeFilter = 0; // 0 all, 1 birthday, 2 anniversary, 3 holiday

    private final List<Occasion> occasions = new ArrayList<>();
    private LocalDate today;
    private static final DateTimeFormatter SHORT_DATE =
            DateTimeFormatter.ofPattern("d MMM");

    @Override
    public View onCreateView(@NonNull LayoutInflater inf, ViewGroup parent, Bundle s) {
        View root = inf.inflate(R.layout.occasions_page, parent, false);
        today = ZonedDateTime.now().toLocalDate();

        list = root.findViewById(R.id.occasions_list);
        featured = root.findViewById(R.id.occasions_featured);
        emptyMsg = root.findViewById(R.id.occasions_empty);
        countLabel = root.findViewById(R.id.occasions_count);
        searchBar = root.findViewById(R.id.occasions_search_bar);
        searchInput = root.findViewById(R.id.occasions_search_input);

        root.findViewById(R.id.occasions_add).setOnClickListener(v -> showForm(null));
        root.findViewById(R.id.occasions_add_card).setOnClickListener(v -> showForm(null));
        root.findViewById(R.id.occasions_calendar).setOnClickListener(v -> go("calendar"));

        root.findViewById(R.id.occasions_search_toggle).setOnClickListener(v -> toggleSearch());

        filterChips.add((TextView) root.findViewById(R.id.occ_filter_all));
        filterChips.add((TextView) root.findViewById(R.id.occ_filter_birthday));
        filterChips.add((TextView) root.findViewById(R.id.occ_filter_anniversary));
        filterChips.add((TextView) root.findViewById(R.id.occ_filter_holiday));
        applyFilterStyle();
        for (int i = 0; i < filterChips.size(); i++) {
            final int idx = i;
            filterChips.get(i).setOnClickListener(v -> selectFilter(idx));
        }

        searchInput.addTextChangedListener(new android.text.TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {
            }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
            }

            @Override
            public void afterTextChanged(android.text.Editable s) {
                renderAll();
            }
        });

        db().occasionDao().activeOccasions().observe(getViewLifecycleOwner(), occ -> {
            if (occ != null) {
                occasions.clear();
                occasions.addAll(occ);
            }
            renderAll();
        });
        return root;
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

    private void selectFilter(int idx) {
        activeFilter = idx;
        applyFilterStyle();
        renderAll();
    }

    /** Stitch chips: solid "All (n)" + glass category chips. */
    private void applyFilterStyle() {
        for (int i = 0; i < filterChips.size(); i++) {
            TextView chip = filterChips.get(i);
            boolean on = i == activeFilter;
            chip.setBackground(ContextCompat.getDrawable(
                    chip.getContext(),
                    on ? R.drawable.stitch_chip_solid : R.drawable.chip_glass));
            chip.setTextColor(ContextCompat.getColor(chip.getContext(),
                    on ? R.color.on_action : R.color.text_primary));
            if (i == 0) {
                chip.setText(on ? "All (" + occasions.size() + ")" : "All");
            }
        }
    }

    private boolean matchesSearch(Occasion o) {
        String q = searchInput == null ? "" : searchInput.getText().toString().trim().toLowerCase();
        if (q.isEmpty()) {
            return true;
        }
        StringBuilder hay = new StringBuilder(o.name.toLowerCase());
        if (!o.relationship.isEmpty()) {
            hay.append(' ').append(o.relationship.toLowerCase());
        }
        if (!o.notes.isEmpty()) {
            hay.append(' ').append(o.notes.toLowerCase());
        }
        return hay.toString().contains(q);
    }

    private boolean matchesFilter(Occasion o) {
        switch (activeFilter) {
            case 1:
                return o.type == Occasion.TYPE_BIRTHDAY;
            case 2:
                return o.type == Occasion.TYPE_ANNIVERSARY;
            case 3:
                return o.type == Occasion.TYPE_FESTIVAL;
            default:
                return true;
        }
    }

    private boolean visible(Occasion o) {
        return matchesSearch(o) && matchesFilter(o);
    }

    private void renderAll() {
        if (getView() == null) {
            return;
        }
        list.removeAllViews();
        featured.removeAllViews();
        featured.setVisibility(View.GONE);

        List<Occasion> shown = new ArrayList<>();
        for (Occasion o : occasions) {
            if (visible(o)) {
                shown.add(o);
            }
        }
        countLabel.setText(String.valueOf(shown.size()));
        // The "Add your first occasion" empty state only applies when there are
        // genuinely no occasions; a filter/search that excludes all of them
        // just leaves the lists empty.
        emptyMsg.setVisibility(occasions.isEmpty() ? View.VISIBLE : View.GONE);
        if (shown.isEmpty()) {
            return;
        }

        List<Occasion> upcoming = new ArrayList<>(shown);
        upcoming.sort((a, b) -> {
            if (a.annuallyRecurring != b.annuallyRecurring) {
                return a.annuallyRecurring ? -1 : 1;
            }
            return Long.compare(daysFor(a), daysFor(b));
        });

        // Featured "next up" card = the single most imminent occasion.
        Occasion next = upcoming.get(0);
        featured.addView(featuredCard(next));
        featured.setVisibility(View.VISIBLE);

        // Upcoming list rows: the rest (up to 4 more).
        int start = 1;
        for (int i = start; i < Math.min(upcoming.size(), start + 4); i++) {
            list.addView(occRow(upcoming.get(i)), gap());
        }
    }

    private LinearLayout.LayoutParams gap() {
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.topMargin = Ui.dp(requireContext(), 8);
        return lp;
    }

    /** Days from today to next occurrence; Long.MAX for past one-off dates. */
    private long daysFor(Occasion o) {
        if (!o.annuallyRecurring) {
            long d = ChronoUnit.DAYS.between(today,
                    LocalDate.of(o.originalYear, o.month, o.day));
            return d >= 0 ? d : Long.MAX_VALUE;
        }
        return OccasionMath.daysRemaining(o, today);
    }

    private String shortDate(Occasion o) {
        LocalDate next = OccasionMath.nextOccurrence(o, today);
        return next.format(SHORT_DATE);
    }

    private static int typeIcon(int type) {
        switch (type) {
            case Occasion.TYPE_ANNIVERSARY:
                return R.drawable.stitch_heart;
            case Occasion.TYPE_FESTIVAL:
                return R.drawable.ic_flag;
            default:
                return R.drawable.ic_gift;
        }
    }

    /** Stitch featured card: peach tile, countdown chip, headline + meta +
     *  one-tap prep pills (Gift / Card / Cake). Prep pills are visual only. */
    private View featuredCard(Occasion o) {
        Context ctx = requireContext();
        LinearLayout card = new LinearLayout(ctx);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setBackground(ContextCompat.getDrawable(ctx, R.drawable.stitch_tile_peach));
        int pad = Ui.dp(ctx, 16);
        card.setPadding(pad, Ui.dp(ctx, 16), pad, Ui.dp(ctx, 16));

        // Row 1: countdown chip (left) + date (right).
        LinearLayout top = new LinearLayout(ctx);
        top.setOrientation(LinearLayout.HORIZONTAL);
        top.setGravity(Gravity.CENTER_VERTICAL);
        card.addView(top);

        // Countdown chip: "In 5 days" / "Today" (secondary color, glass pill).
        long d = daysFor(o);
        String chipText = d == Long.MAX_VALUE ? "Past"
                : d == 0 ? "Today" : (d == 1 ? "In 1 day" : "In " + d + " days");
        TextView chip = new TextView(ctx);
        chip.setText(chipText);
        chip.setTextColor(ContextCompat.getColor(ctx, R.color.secondary));
        chip.setTextSize(11);
        chip.setTypeface(null, Typeface.BOLD);
        chip.setBackground(ContextCompat.getDrawable(ctx, R.drawable.stitch_pill_glass));
        chip.setPadding(Ui.dp(ctx, 10), Ui.dp(ctx, 5), Ui.dp(ctx, 10), Ui.dp(ctx, 5));
        top.addView(chip);

        // Spacer pushes the date to the right of the top row.
        top.addView(new View(ctx), new LinearLayout.LayoutParams(
                0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        TextView date = new TextView(ctx);
        date.setText(shortDate(o));
        date.setTextColor(ContextCompat.getColor(ctx, R.color.text_secondary));
        date.setTextSize(11);
        date.setTypeface(null, Typeface.BOLD);
        top.addView(date);

        // Headline + meta ("Type · Yearly · Reminder 1 day before").
        TextView title = new TextView(ctx);
        title.setText(o.name);
        title.setTextColor(ContextCompat.getColor(ctx, R.color.text_primary));
        title.setTextSize(19);
        title.setTypeface(null, Typeface.BOLD);
        LinearLayout.LayoutParams tlp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        tlp.topMargin = Ui.dp(ctx, 8);
        card.addView(title, tlp);

        StringBuilder meta = new StringBuilder(typeLabel(o.type));
        if (!o.relationship.isEmpty()) {
            meta.append(" · ").append(o.relationship);
        }
        meta.append(" · ").append(o.annuallyRecurring ? "Yearly" : "One-time");
        meta.append(" · Reminder 1 day before");
        TextView sub = new TextView(ctx);
        sub.setText(meta.toString());
        sub.setTextColor(ContextCompat.getColor(ctx, R.color.text_secondary));
        sub.setTextSize(13);
        sub.setPadding(0, Ui.dp(ctx, 2), 0, 0);
        card.addView(sub);

        // One-tap prep pills (visual toggles, no persistence yet).
        LinearLayout pillRow = new LinearLayout(ctx);
        pillRow.setOrientation(LinearLayout.HORIZONTAL);
        pillRow.setGravity(Gravity.CENTER_VERTICAL);
        LinearLayout.LayoutParams prl = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        prl.topMargin = Ui.dp(ctx, 10);
        card.addView(pillRow, prl);
        prepPill(pillRow, "Gift", true);
        prepPill(pillRow, "Card", false);
        prepPill(pillRow, "Cake", false);

        card.setOnClickListener(v -> showDetail(o));
        return card;
    }

    /** A round glass prep pill; tap toggles its done state (mint when done). */
    private void prepPill(LinearLayout parent, String label, boolean done) {
        Context ctx = parent.getContext();
        final TextView pill = new TextView(ctx);
        pill.setText(label);
        pill.setTextSize(11);
        pill.setTypeface(null, Typeface.BOLD);
        int hpad = Ui.dp(ctx, 10);
        pill.setPadding(hpad, Ui.dp(ctx, 5), hpad, Ui.dp(ctx, 5));
        pill.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        if (parent.getChildCount() > 0) {
            lp.leftMargin = Ui.dp(ctx, 6);
        }
        final boolean[] isDone = {done};
        paintPrepPill(ctx, pill, label, isDone[0]);
        pill.setOnClickListener(v -> {
            isDone[0] = !isDone[0];
            paintPrepPill(ctx, pill, label, isDone[0]);
        });
        parent.addView(pill, lp);
    }

    private void paintPrepPill(Context ctx, TextView pill, String label, boolean done) {
        pill.setText(done ? "✓ " + label : label);
        pill.setTextColor(ContextCompat.getColor(ctx,
                done ? R.color.success : R.color.text_primary));
        if (done) {
            pill.setBackground(ContextCompat.getDrawable(ctx, R.drawable.chip_glass));
            pill.setBackgroundTintList(android.content.res.ColorStateList.valueOf(
                    ContextCompat.getColor(ctx, R.color.note_mint)));
        } else {
            pill.setBackground(ContextCompat.getDrawable(ctx, R.drawable.stitch_pill_glass));
        }
    }

    /** Stitch upcoming-list row: 36dp white icon disc + title + "28 Dec · 13d"
     *  meta + right-side Gift/Plans pill. */
    private View occRow(Occasion o) {
        Context ctx = requireContext();
        LinearLayout row = new LinearLayout(ctx);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setBackground(ContextCompat.getDrawable(ctx, R.drawable.chip_glass));
        int pad = Ui.dp(ctx, 14);
        row.setPadding(pad, Ui.dp(ctx, 12), pad, Ui.dp(ctx, 12));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.topMargin = Ui.dp(ctx, 8);
        row.setLayoutParams(lp);

        android.widget.ImageView icon = new android.widget.ImageView(ctx);
        icon.setImageResource(typeIcon(o.type));
        int iconTint = o.type == Occasion.TYPE_ANNIVERSARY
                ? ContextCompat.getColor(ctx, R.color.success)
                : ContextCompat.getColor(ctx, R.color.action);
        icon.setColorFilter(iconTint);
        icon.setBackground(ContextCompat.getDrawable(ctx, R.drawable.stitch_circle_white));
        int isz = Ui.dp(ctx, 36);
        icon.setPadding(Ui.dp(ctx, 9), Ui.dp(ctx, 9), Ui.dp(ctx, 9), Ui.dp(ctx, 9));
        row.addView(icon, new LinearLayout.LayoutParams(isz, isz));

        LinearLayout col = new LinearLayout(ctx);
        col.setOrientation(LinearLayout.VERTICAL);
        LinearLayout.LayoutParams clp = new LinearLayout.LayoutParams(0,
                ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        clp.leftMargin = Ui.dp(ctx, 12);
        row.addView(col, clp);

        TextView name = new TextView(ctx);
        name.setText(o.name);
        name.setTextColor(ContextCompat.getColor(ctx, R.color.text_primary));
        name.setTextSize(14);
        name.setTypeface(null, Typeface.BOLD);
        name.setEllipsize(android.text.TextUtils.TruncateAt.END);
        name.setMaxLines(1);
        col.addView(name);

        TextView meta = new TextView(ctx);
        long d = daysFor(o);
        String when = shortDate(o) + "  ·  "
                + (d == Long.MAX_VALUE ? "past" : (d == 0 ? "today" : d + "d"));
        if (!o.relationship.isEmpty()) {
            when = o.relationship + "  ·  " + when;
        }
        meta.setText(when);
        meta.setTextColor(ContextCompat.getColor(ctx, R.color.text_secondary));
        meta.setTextSize(11);
        meta.setPadding(0, Ui.dp(ctx, 2), 0, 0);
        col.addView(meta);

        // Right pill: Gift (mint when a plan exists) vs Plans (lavender/sky).
        boolean hasGift = !db().occasionDao().giftsForSync(o.id).isEmpty();
        boolean birthdayish = o.type == Occasion.TYPE_BIRTHDAY
                || o.type == Occasion.TYPE_ANNIVERSARY;
        String pillLabel = birthdayish ? "Gift" : "Plans";
        TextView pill = new TextView(ctx);
        pill.setText(pillLabel);
        pill.setTextSize(11);
        pill.setTypeface(null, Typeface.BOLD);
        int hpad = Ui.dp(ctx, 10);
        pill.setPadding(hpad, Ui.dp(ctx, 5), hpad, Ui.dp(ctx, 5));
        pill.setGravity(Gravity.CENTER);
        int pillBg = hasGift ? R.color.note_mint : R.color.note_lavender;
        pill.setBackgroundColor(ContextCompat.getColor(ctx, pillBg));
        pill.setTextColor(ContextCompat.getColor(ctx, hasGift
                ? R.color.success : R.color.action));
        LinearLayout.LayoutParams plp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        plp.leftMargin = Ui.dp(ctx, 8);
        row.addView(pill, plp);

        row.setOnClickListener(v -> showDetail(o));
        return row;
    }

    private static String typeLabel(int type) {
        switch (type) {
            case Occasion.TYPE_BIRTHDAY:
                return "Birthday";
            case Occasion.TYPE_ANNIVERSARY:
                return "Anniversary";
            case Occasion.TYPE_FESTIVAL:
                return "Festival";
            case Occasion.TYPE_PERSONAL:
                return "Personal";
            default:
                return "Other";
        }
    }

    private static String febShort(int rule) {
        switch (rule) {
            case Occasion.FEB29_USE_MAR1:
                return "Mar 1";
            case Occasion.FEB29_NONE:
                return "skipped";
            default:
                return "Feb 28";
        }
    }

    private static String giftStatus(int s) {
        switch (s) {
            case GiftPlan.STATUS_PLANNED:
                return "planned";
            case GiftPlan.STATUS_PURCHASED:
                return "purchased";
            case GiftPlan.STATUS_DELIVERED:
                return "delivered";
            default:
                return "not planned";
        }
    }

    // ---- Detail: edit / gifts / delete ----

    private void showDetail(Occasion o) {
        Context ctx = requireContext();
        String[] actions = {"Edit", "Gift plans", "Delete"};
        new AlertDialog.Builder(ctx)
                .setTitle(o.name)
                .setItems(actions, (d, which) -> {
                    switch (which) {
                        case 0:
                            showForm(o);
                            break;
                        case 1:
                            showGifts(o);
                            break;
                        case 2:
                            confirmDelete(o);
                            break;
                        default:
                            break;
                    }
                })
                .show();
    }

    private void showGifts(Occasion o) {
        Context ctx = requireContext();
        LinearLayout box = new LinearLayout(ctx);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(Ui.dp(ctx, 16), Ui.dp(ctx, 8), Ui.dp(ctx, 16), Ui.dp(ctx, 8));

        List<GiftPlan> gifts = db().occasionDao().giftsForSync(o.id);
        if (gifts.isEmpty()) {
            TextView t = new TextView(ctx);
            t.setText("No gift plans yet.");
            t.setTextColor(ContextCompat.getColor(ctx, R.color.text_secondary));
            box.addView(t);
        }
        for (GiftPlan g : gifts) {
            box.addView(giftRow(o, g));
        }

        new AlertDialog.Builder(ctx)
                .setTitle("Gift plans")
                .setView(box)
                .setPositiveButton("Add", (d, w) -> addGift(o))
                .setNegativeButton(android.R.string.cancel, null)
                .show();
    }

    private View giftRow(Occasion o, GiftPlan g) {
        Context ctx = requireContext();
        LinearLayout row = new LinearLayout(ctx);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(0, Ui.dp(ctx, 8), 0, 0);

        TextView label = new TextView(ctx);
        label.setText(g.giftIdea.isEmpty() ? "Gift" : g.giftIdea);
        label.setTextColor(ContextCompat.getColor(ctx, R.color.text_primary));
        label.setTextSize(14);
        label.setTypeface(null, Typeface.BOLD);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0,
                ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        row.addView(label, lp);

        // The DAO has no per-gift delete, so cycle the status instead.
        TextView status = new TextView(ctx);
        status.setText(giftStatus(g.status));
        status.setTextColor(ContextCompat.getColor(ctx, R.color.action));
        status.setTextSize(12);
        status.setTypeface(null, Typeface.BOLD);
        status.setPadding(Ui.dp(ctx, 8), 0, 0, 0);
        status.setClickable(true);
        status.setFocusable(true);
        status.setOnClickListener(v -> {
            int next = g.status + 1;
            if (next > GiftPlan.STATUS_DELIVERED) {
                next = GiftPlan.STATUS_NOT_PLANNED;
            }
            g.status = next;
            db().occasionDao().updateGift(g);
        });
        row.addView(status);
        return row;
    }

    private void addGift(Occasion o) {
        Context ctx = requireContext();
        EditText idea = new EditText(ctx);
        idea.setHint("Gift idea");
        idea.setPadding(Ui.dp(ctx, 16), Ui.dp(ctx, 8), Ui.dp(ctx, 16), 0);
        EditText budget = new EditText(ctx);
        budget.setHint("Estimated budget (rupees, optional)");
        budget.setInputType(android.text.InputType.TYPE_CLASS_NUMBER);
        budget.setPadding(Ui.dp(ctx, 16), Ui.dp(ctx, 4), Ui.dp(ctx, 16), 0);
        LinearLayout col = new LinearLayout(ctx);
        col.setOrientation(LinearLayout.VERTICAL);
        col.addView(idea);
        col.addView(budget);

        new AlertDialog.Builder(ctx)
                .setTitle("Add gift plan")
                .setView(col)
                .setPositiveButton("Add", (d, w) -> {
                    GiftPlan g = new GiftPlan();
                    g.occasionId = o.id;
                    g.giftIdea = idea.getText().toString().trim();
                    String b = budget.getText().toString().trim();
                    try {
                        g.estimatedBudgetPaise = b.isEmpty() ? 0L : Long.parseLong(b) * 100;
                    } catch (Exception ignored) {
                    }
                    g.status = GiftPlan.STATUS_PLANNED;
                    db().occasionDao().insertGift(g);
                })
                .setNegativeButton(android.R.string.cancel, null)
                .show();
    }

    // ---- Add / edit form ----

    /** Open the occasion create form over any screen (used by Home's Quick Add). */
    public static void quickCreate(Context ctx) {
        showForm(ctx, null);
    }

    private void showForm(Occasion existing) {
        showForm(requireContext(), existing);
    }

    /**
     * Stitch add-occasion composer: glass card (title, notes, templates) over a
     * sticky dock (category pills + date + Yearly + Remind + terracotta Save).
     * Preserves the Feb-29 rule chooser option order and the local anchor.
     */
    private static void showForm(Context ctx, Occasion existing) {
        boolean editing = existing != null;
        final Occasion o = editing ? existing : new Occasion();

        LinearLayout root = new LinearLayout(ctx);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(Ui.dp(ctx, 16), Ui.dp(ctx, 12), Ui.dp(ctx, 16), 0);

        // Card: title, notes, templates.
        LinearLayout card = new LinearLayout(ctx);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setBackground(ContextCompat.getDrawable(ctx, R.drawable.glass_card));
        card.setPadding(Ui.dp(ctx, 16), Ui.dp(ctx, 12), Ui.dp(ctx, 16), Ui.dp(ctx, 12));
        root.addView(card);

        EditText etName = new EditText(ctx);
        etName.setHint("e.g. Mom's Birthday");
        etName.setHintTextColor(ContextCompat.getColor(ctx, R.color.text_secondary));
        etName.setTextColor(ContextCompat.getColor(ctx, R.color.text_primary));
        etName.setText(o.name);
        etName.setTextSize(16);
        etName.setPadding(0, 0, 0, Ui.dp(ctx, 8));
        card.addView(etName);

        EditText etNotes = new EditText(ctx);
        etNotes.setHint("Add a note or relationship...");
        etNotes.setHintTextColor(ContextCompat.getColor(ctx, R.color.text_secondary));
        etNotes.setTextColor(ContextCompat.getColor(ctx, R.color.text_primary));
        etNotes.setText(o.notes);
        etNotes.setMinLines(2);
        etNotes.setTextSize(14);
        card.addView(etNotes);

        // Relationship + original year (optional, small caption inputs).
        final EditText etRel = labeled(ctx, card, "Relationship (optional)");
        etRel.setText(o.relationship);
        final EditText etYear = labeledNum(ctx, card, "Original year (blank = unknown)");
        etYear.setText(o.originalYear > 0 ? String.valueOf(o.originalYear) : "");

        LinearLayout templateRow = new LinearLayout(ctx);
        templateRow.setOrientation(LinearLayout.HORIZONTAL);
        LinearLayout.LayoutParams tplLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        tplLp.topMargin = Ui.dp(ctx, 12);
        card.addView(templateRow, tplLp);

        // ---- Sticky dock: category pills, date pills, Yearly + Remind, Save. ----
        LinearLayout dock = new LinearLayout(ctx);
        dock.setOrientation(LinearLayout.VERTICAL);
        dock.setBackground(ContextCompat.getDrawable(ctx, R.drawable.glass_card));
        dock.setPadding(Ui.dp(ctx, 16), Ui.dp(ctx, 12), Ui.dp(ctx, 16), Ui.dp(ctx, 12));
        LinearLayout.LayoutParams dockLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        dockLp.topMargin = Ui.dp(ctx, 12);
        root.addView(dock, dockLp);

        // Category pills: Birthday / Anniversary / Holiday / Other.
        final List<TextView> catPills =
                OccasionsPage.pillRow(ctx, dock,
                        new String[]{"Birthday", "Anniv.", "Holiday", "Other"});
        int catInit = categoryPillIndex(o.type);
        final int[] catSel = {catInit};
        final Runnable refreshCat = () -> OccasionsPage.tintPills(catPills, catSel[0]);
        for (int i = 0; i < catPills.size(); i++) {
            final int pos = i;
            catPills.get(i).setOnClickListener(v -> {
                catSel[0] = pos;
                refreshCat.run();
            });
        }
        refreshCat.run();

        // Month / Day inputs (kept as small labeled fields, the source of truth).
        final EditText etMonth = labeledNum(ctx, dock, "Month (1-12)");
        etMonth.setText(o.month > 0 ? String.valueOf(o.month) : "1");
        final EditText etDay = labeledNum(ctx, dock, "Day (1-31)");
        etDay.setText(o.day > 0 ? String.valueOf(o.day) : "1");

        // Yearly toggle + Feb-29 rule (chooser keeps its fixed option order).
        final CheckBox cbYearly = new CheckBox(ctx);
        cbYearly.setText("Repeats every year");
        cbYearly.setChecked(o.annuallyRecurring);
        dock.addView(cbYearly);

        final Integer[] febOut = {o.februaryRule};
        final EditText etFeb = labeled(ctx, dock, "Feb 29 in non-leap years");
        etFeb.setText(febShort(o.februaryRule));
        etFeb.setKeyListener(null);
        etFeb.setFocusableInTouchMode(false);
        etFeb.setOnClickListener(v -> {
            // Option index == stored februaryRule: 0 = skip, 1 = Feb 28,
            // 2 = Mar 1 (see Occasion.FEB29_* and OccasionMath.resolveDay).
            String[] opts = {"Skip in non-leap years", "Celebrate on Feb 28", "Celebrate on Mar 1"};
            int sel = o.februaryRule == Occasion.FEB29_NONE ? 0
                    : (o.februaryRule == Occasion.FEB29_USE_MAR1 ? 2 : 1);
            Dialogs.choose(ctx, com.agami.dailyplanner.R.string.title_february_rule,
                    opts, sel, febOut, 0);
        });

        // Templates fill name + notes.
        OccasionsPage.addTemplate(ctx, templateRow, "+ Dinner",
                "Family Dinner", etName, etNotes);
        OccasionsPage.addTemplate(ctx, templateRow, "+ Cake & Flowers",
                "Cake & Flowers", etName, etNotes);
        OccasionsPage.addTemplate(ctx, templateRow, "+ Family Call",
                "Family Call", etName, etNotes);

        android.widget.ScrollView sv = new android.widget.ScrollView(ctx);
        sv.addView(root, new ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        final AlertDialog dialog = new AlertDialog.Builder(ctx)
                .setTitle(editing ? "Edit occasion" : "New occasion")
                .setView(sv)
                .setNegativeButton(android.R.string.cancel, null)
                .create();

        // Save CTA row (terracotta full pill + Save).
        LinearLayout ctaRow = new LinearLayout(ctx);
        ctaRow.setOrientation(LinearLayout.HORIZONTAL);
        ctaRow.setGravity(Gravity.CENTER_VERTICAL);
        dock.addView(ctaRow);
        TextView save = new TextView(ctx);
        save.setText("Save");
        save.setTextColor(ContextCompat.getColor(ctx, R.color.on_action));
        save.setTextSize(13);
        save.setTypeface(null, Typeface.BOLD);
        save.setGravity(Gravity.CENTER);
        save.setBackground(ContextCompat.getDrawable(ctx, R.drawable.stitch_action_pill));
        save.setBackgroundTintList(android.content.res.ColorStateList.valueOf(
                ContextCompat.getColor(ctx, R.color.secondary)));
        save.setPadding(Ui.dp(ctx, 18), Ui.dp(ctx, 10), Ui.dp(ctx, 22), Ui.dp(ctx, 10));
        ctaRow.addView(save);

        save.setOnClickListener(v -> {
            String nm = etName.getText().toString().trim();
            if (nm.isEmpty()) {
                etName.setError("Required");
                return;
            }
            o.name = nm;
            o.month = clampNum(etMonth, 1, 12);
            o.day = clampNum(etDay, 1, 31);
            o.originalYear = clampNum(etYear, 0, 3000);
            o.annuallyRecurring = cbYearly.isChecked();
            if (o.originalYear <= 0) {
                o.annuallyRecurring = true; // unknown year => must recur
            }
            o.type = categoryFromPill(catSel[0]);
            o.februaryRule = febOut[0];
            o.relationship = etRel.getText().toString().trim();
            o.notes = etNotes.getText().toString().trim();
            o.updatedAt = System.currentTimeMillis();
            com.agami.dailyplanner.data.dao.OccasionDao dao =
                    com.agami.dailyplanner.AgamiApp.get().db().occasionDao();
            if (editing) {
                dao.updateOccasion(o);
            } else {
                dao.insertOccasion(o);
            }
            dialog.dismiss();
        });

        dialog.show();
    }

    private static int categoryPillIndex(int type) {
        switch (type) {
            case Occasion.TYPE_ANNIVERSARY:
                return 1;
            case Occasion.TYPE_FESTIVAL:
                return 2;
            case Occasion.TYPE_OTHER:
                return 3;
            case Occasion.TYPE_PERSONAL:
                return 3;
            default:
                return 0;
        }
    }

    private static int categoryFromPill(int idx) {
        switch (idx) {
            case 1:
                return Occasion.TYPE_ANNIVERSARY;
            case 2:
                return Occasion.TYPE_FESTIVAL;
            case 3:
                return Occasion.TYPE_OTHER;
            default:
                return Occasion.TYPE_BIRTHDAY;
        }
    }

    // ---- Shared pill helpers (also used by other composer screens). ----

    private static List<TextView> pillRow(Context ctx, LinearLayout parent, String[] labels) {
        List<TextView> pills = new ArrayList<>();
        LinearLayout row = new LinearLayout(ctx);
        row.setOrientation(LinearLayout.HORIZONTAL);
        LinearLayout.LayoutParams rowLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        rowLp.topMargin = Ui.dp(ctx, 8);
        parent.addView(row, rowLp);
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

    private void confirmDelete(Occasion o) {
        Dialogs.confirm(requireContext(), R.string.action_delete, R.string.msg_delete_occasion,
                "Delete", () -> {
                    db().occasionDao().clearGifts(o.id);
                    db().occasionDao().deleteOccasionById(o.id);
                });
    }

    // ---- form widget helpers ----

    private static EditText labeled(Context ctx, LinearLayout parent, String label) {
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

    private static EditText labeledNum(Context ctx, LinearLayout parent, String label) {
        EditText et = labeled(ctx, parent, label);
        et.setInputType(android.text.InputType.TYPE_CLASS_NUMBER);
        return et;
    }

    private static int clampNum(EditText et, int min, int max) {
        String s = et.getText().toString().trim();
        if (s.isEmpty()) {
            return min == 0 ? 0 : min;
        }
        try {
            int v = Integer.parseInt(s);
            return Math.max(min, Math.min(max, v));
        } catch (Exception e) {
            return min == 0 ? 0 : min;
        }
    }
}
