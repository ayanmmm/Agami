package com.agami.dailyplanner.ui.budget;

import android.app.AlertDialog;
import android.content.Context;
import android.os.Bundle;
import android.text.InputType;
import android.util.TypedValue;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.ImageButton;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.ItemTouchHelper;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.agami.dailyplanner.R;
import com.agami.dailyplanner.data.AppSettings;
import com.agami.dailyplanner.data.MoneyMath;
import com.agami.dailyplanner.data.dao.BudgetDao;
import com.agami.dailyplanner.data.entity.BudgetCategory;
import com.agami.dailyplanner.data.entity.BudgetMonth;
import com.agami.dailyplanner.data.entity.Transaction;
import com.agami.dailyplanner.ui.kit.AgamiFragment;
import com.agami.dailyplanner.ui.kit.Ui;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Budget screen: month navigation, planned income/savings, actual summary
 * (via {@link MoneyMath}), quick-add transactions, and per-category totals.
 * All money is stored as integer paise and rendered with Indian grouping.
 *
 * <p>The {@link BudgetMonth} entity carries only planned income and savings;
 * planned spending is derived as income − savings (floored at zero), which is
 * what the utilisation bar measures against actual net expenses.
 */
public class BudgetPage extends AgamiFragment {

    private static final String[] TYPE_LABELS = {"Income", "Expense", "Savings in", "Savings out", "Refund"};
    /** Which category kind seeds each transaction type. */
    private static final int[] TYPE_KINDS = {
            BudgetCategory.KIND_INCOME, BudgetCategory.KIND_SPEND,
            BudgetCategory.KIND_SAVINGS, BudgetCategory.KIND_SAVINGS, BudgetCategory.KIND_SPEND};

    private MonthRange range = MonthRange.current();
    private BudgetMonth planned;
    private List<Transaction> currentTxns = List.of();
    private List<BudgetCategory> categories = List.of();

    // Views
    private TextView monthTitle;
    private ImageButton prevBtn;
    private ImageButton nextBtn;
    private TextView sumIncome;
    private TextView sumExp;
    private TextView sumSave;
    private TextView sumRem;
    private TextView planRemLine;
    private TextView planIncome;
    private TextView planSavings;
    private TextView planSpend;
    private View utilBar;
    private TextView utilValue;
    private RecyclerView list;
    private TextView txnEmpty;
    private View catCard;
    private LinearLayout catContainer;
    private TxnAdapter adapter;

    @Override
    public View onCreateView(@NonNull LayoutInflater inf, ViewGroup parent, Bundle s) {
        View v = inf.inflate(R.layout.budget_page, parent, false);
        monthTitle = v.findViewById(R.id.budget_month_title);
        prevBtn = v.findViewById(R.id.budget_prev);
        nextBtn = v.findViewById(R.id.budget_next);
        sumIncome = v.findViewById(R.id.budget_sum_income);
        sumExp = v.findViewById(R.id.budget_sum_exp);
        sumSave = v.findViewById(R.id.budget_sum_save);
        sumRem = v.findViewById(R.id.budget_sum_rem);
        planRemLine = v.findViewById(R.id.budget_sum_plan_rem);

        // Stitch header: the round appearance button toggles light/dark
        // (theme pref + app re-apply, same path as the Settings toggle).
        ImageButton appearance = v.findViewById(R.id.budget_appearance);
        appearance.setImageResource(settings().darkMode()
                ? R.drawable.stitch_moon : R.drawable.stitch_sun);
        appearance.setOnClickListener(x -> {
            AppSettings prefs = settings();
            prefs.setTheme(prefs.darkMode() ? AppSettings.THEME_LIGHT : AppSettings.THEME_DARK);
            com.agami.dailyplanner.AgamiApp.get().applyTheme();
            appearance.setImageResource(prefs.darkMode()
                    ? R.drawable.stitch_moon : R.drawable.stitch_sun);
        });

        // The glass "Preview" pill runs the same quick-add as the card button.
        v.findViewById(R.id.budget_preview).setOnClickListener(x -> quickAdd());
        // Tappable Take-home row edits the plan (same dialog as the
        // month-bar edit button).
        v.findViewById(R.id.budget_takehome_row).setOnClickListener(x -> editPlanDialog());
        v.findViewById(R.id.budget_cat_options).setOnClickListener(x -> categoryOptions());
        planIncome = v.findViewById(R.id.budget_plan_income);
        planSavings = v.findViewById(R.id.budget_plan_savings);
        planSpend = v.findViewById(R.id.budget_plan_spend);
        utilBar = v.findViewById(R.id.budget_util_bar);
        utilValue = v.findViewById(R.id.budget_util_value);
        txnEmpty = v.findViewById(R.id.budget_txn_empty);
        catCard = v.findViewById(R.id.budget_cat_card);
        catContainer = v.findViewById(R.id.budget_cat_container);
        list = v.findViewById(R.id.budget_txn_list);
        list.setLayoutManager(new LinearLayoutManager(v.getContext()));
        // Spec: the transaction list's scrollbar auto-fades — RecyclerView's
        // default vertical scrollbar is an overlay that fades out shortly
        // after scrolling stops, so no extra work is needed here.
        adapter = new TxnAdapter();
        list.setAdapter(adapter);

        prevBtn.setOnClickListener(x -> shiftMonth(-1));
        nextBtn.setOnClickListener(x -> shiftMonth(1));
        v.findViewById(R.id.budget_edit_plan).setOnClickListener(x -> editPlanDialog());
        v.findViewById(R.id.budget_add).setOnClickListener(x -> quickAdd());

        // Stitch "1-tap quick expense bar": the three round chips log an
        // expense of that amount instantly (no dialog). The row list +
        // summary update via the live transaction observer.
        wireQuickLog(v, R.id.budget_quick_100, 100L);
        wireQuickLog(v, R.id.budget_quick_250, 250L);
        wireQuickLog(v, R.id.budget_quick_500, 500L);

        attachSwipe();
        // Restore the navigated month across view recreation.
        if (s != null && s.containsKey("range_y")) {
            range = new MonthRange(java.time.YearMonth.of(
                    s.getInt("range_y"), s.getInt("range_m")));
        } else {
            range = MonthRange.current();
        }
        planned = loadPlanned();
        renderMonthHeader();
        renderPlan();
        return v;
    }

    @Override
    public void onViewCreated(@NonNull View view, Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        db().budgetDao().activeCategories().observe(getViewLifecycleOwner(), c -> {
            categories = c == null ? List.of() : c;
        });
        observeTxns();
    }

    @Override
    public void onSaveInstanceState(@NonNull Bundle out) {
        super.onSaveInstanceState(out);
        out.putInt("range_y", range.ym.getYear());
        out.putInt("range_m", range.ym.getMonthValue());
    }

    // ------------------------------------------------------------------
    // Month navigation
    // ------------------------------------------------------------------

    private void shiftMonth(int dir) {
        if (dir > 0 && range.isCurrent()) {
            return; // no navigating into the future
        }
        range = dir > 0 ? range.next() : range.previous();
        planned = loadPlanned();
        renderMonthHeader();
        renderPlan();
        observeTxns();
    }

    private void renderMonthHeader() {
        monthTitle.setText(range.label());
        nextBtn.setEnabled(!range.isCurrent());
    }

    private BudgetMonth loadPlanned() {
        return db().budgetDao().monthSync(range.ym.getYear(), range.ym.getMonthValue());
    }

    private void observeTxns() {
        BudgetDao dao = db().budgetDao();
        dao.transactionsIn(range.fromDay, range.toDay)
                .observe(getViewLifecycleOwner(), txns -> onTxns(txns));
    }

    private void onTxns(List<Transaction> txns) {
        currentTxns = txns == null ? List.of() : txns;
        if (list != null) {
            adapter.submit(currentTxns);
        }
        renderSummary();
        renderCategoryTotals();
    }

    // ------------------------------------------------------------------
    // Summary + plan
    // ------------------------------------------------------------------

    private void renderSummary() {
        long from = range.fromDay, to = range.toDay;
        long income = MoneyMath.incomePaise(currentTxns, from, to);
        long exp = MoneyMath.netExpensePaise(currentTxns, from, to);
        long save = MoneyMath.netSavingsPaise(currentTxns, from, to);
        long rem = MoneyMath.remainingAvailablePaise(currentTxns, from, to);
        sumIncome.setText(MoneyMath.formatInr(income));
        sumExp.setText(MoneyMath.formatInr(exp));
        sumSave.setText(MoneyMath.formatInr(save));
        sumRem.setText(MoneyMath.formatInr(rem));
        if (planRemLine != null) {
            planRemLine.setText(MoneyMath.formatInr(rem) + " left in your plan");
        }

        long plannedSpend = plannedSpendPaise();
        int util = MoneyMath.utilizationPercent(exp, plannedSpend);
        if (util < 0) {
            utilValue.setText("Not set");
            setUtilBarWidth(utilBar, 0);
        } else {
            utilValue.setText(util + "%");
            setUtilBarWidth(utilBar, Math.min(100, util));
        }
    }

    /** Set the rounded utilisation fill to a 0..100 percent of its track. */
    private static void setUtilBarWidth(View bar, int percent) {
        FrameLayout track = (FrameLayout) bar.getParent();
        int available = track.getWidth();
        int fill = available * Math.max(0, Math.min(100, percent)) / 100;
        android.view.ViewGroup.LayoutParams lp = bar.getLayoutParams();
        lp.width = fill;
        bar.setLayoutParams(lp);
    }

    private void renderPlan() {
        long inc = planned == null ? 0L : planned.plannedIncomePaise;
        long sav = planned == null ? 0L : planned.plannedSavingsPaise;
        planIncome.setText(inc > 0 ? MoneyMath.formatInr(inc) : "Not set");
        planSavings.setText(sav > 0 ? MoneyMath.formatInr(sav) : "Not set");
        long spend = Math.max(0L, inc - sav);
        planSpend.setText(spend > 0 ? MoneyMath.formatInr(spend) : "Not set");
    }

    private long plannedSpendPaise() {
        if (planned == null) {
            return 0L;
        }
        return Math.max(0L, planned.plannedIncomePaise - planned.plannedSavingsPaise);
    }

    // ------------------------------------------------------------------
    // Plan editing (rupees in, paise stored)
    // ------------------------------------------------------------------

    private void editPlanDialog() {
        Context ctx = getContext();
        if (ctx == null) {
            return;
        }
        LinearLayout col = new LinearLayout(ctx);
        col.setOrientation(LinearLayout.VERTICAL);
        col.setPadding(Ui.dp(ctx, 16), Ui.dp(ctx, 16), Ui.dp(ctx, 16), 0);

        EditText incEt = numberField(ctx, "Planned income (₹)",
                planned == null ? "" : String.valueOf(planned.plannedIncomePaise / MoneyMath.P_PER_RUPEE));
        col.addView(incEt);
        EditText savEt = numberField(ctx, "Planned savings (₹)",
                planned == null ? "" : String.valueOf(planned.plannedSavingsPaise / MoneyMath.P_PER_RUPEE));
        LinearLayout.LayoutParams slp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        slp.topMargin = Ui.dp(ctx, 10);
        col.addView(savEt, slp);

        new AlertDialog.Builder(ctx)
                .setTitle(R.string.action_edit)
                .setMessage("Blank = not planned")
                .setView(col)
                .setPositiveButton(R.string.action_save, (d, w) -> {
                    long incP = rupeesToPaise(incEt.getText().toString());
                    if (incP < 0) {
                        incEt.setError("Enter a whole number of rupees");
                        return;
                    }
                    long savP = rupeesToPaise(savEt.getText().toString());
                    if (savP < 0) {
                        savEt.setError("Enter a whole number of rupees");
                        return;
                    }
                    persistPlan(incP, savP);
                })
                .setNegativeButton(R.string.action_cancel, null)
                .show();
    }

    /** "25000" -> 2500000 paise; "" / "0" -> 0 (not planned); -1 invalid. */
    private static long rupeesToPaise(String s) {
        String v = s == null ? "" : s.replace(",", "").trim();
        if (v.isEmpty()) {
            return 0L;
        }
        try {
            long rupees = Long.parseLong(v);
            if (rupees < 0) {
                return -1L;
            }
            return rupees * MoneyMath.P_PER_RUPEE;
        } catch (NumberFormatException e) {
            return -1L;
        }
    }

    private void persistPlan(long incPaise, long savPaise) {
        long now = System.currentTimeMillis();
        int y = range.ym.getYear();
        int m = range.ym.getMonthValue();
        BudgetDao dao = db().budgetDao();
        if (planned == null) {
            BudgetMonth row = new BudgetMonth();
            row.year = y;
            row.month = m;
            row.plannedIncomePaise = incPaise;
            row.plannedSavingsPaise = savPaise;
            row.createdAt = now;
            row.updatedAt = now;
            dao.insertMonth(row);
        } else {
            // updateMonthPlan writes income + savings; re-sync the row.
            dao.updateMonthPlan(y, m, incPaise, savPaise, now);
        }
        planned = dao.monthSync(y, m);
        renderPlan();
    }

    private static EditText numberField(Context ctx, String hint, String initial) {
        EditText et = new EditText(ctx);
        et.setHint(hint);
        et.setInputType(InputType.TYPE_CLASS_NUMBER);
        et.setText(initial);
        et.setPadding(0, 0, 0, 0);
        et.setMinWidth(0);
        return et;
    }

    // ------------------------------------------------------------------
    // Quick-add transaction
    // ------------------------------------------------------------------

    /**
     * Open the quick-add transaction sheet over any screen (used by Home's
     * Quick Add, so no navigation is needed). Loads categories fresh from the
     * DB so it works without a BudgetPage instance.
     */
    public static void quickCreate(Context ctx) {
        openQuickAdd(ctx,
                com.agami.dailyplanner.AgamiApp.get().db().budgetDao().activeCategoriesSync(),
                java.time.LocalDate.now().toEpochDay());
    }

    private void quickAdd() {
        Context ctx = getContext();
        if (ctx == null) {
            return;
        }
        // The page's own quick-add defaults to the viewed month's start unless
        // it is the current month.
        openQuickAdd(ctx, categories,
                range.isCurrent() ? LocalDate.now().toEpochDay() : range.fromDay);
    }

    /**
     * Stitch quick-log chip: one tap logs an expense of {@code rupees} into
     * the viewed month (today for the current month). The transaction
     * observer refreshes the list + summary in place.
     */
    private void wireQuickLog(View root, int chipId, long rupees) {
        root.findViewById(chipId).setOnClickListener(x -> {
            long day = range.isCurrent() ? LocalDate.now().toEpochDay() : range.fromDay;
            insertQuickExpense(rupees * MoneyMath.P_PER_RUPEE, day);
        });
    }

    private void insertQuickExpense(long paise, long day) {
        if (paise <= 0L) {
            return;
        }
        Transaction t = new Transaction();
        t.type = Transaction.TYPE_EXPENSE;
        t.amountPaise = paise;
        t.categoryName = "";
        t.dayEpochDay = day;
        t.description = "Quick log";
        long now = System.currentTimeMillis();
        t.createdAt = now;
        t.updatedAt = now;
        db().budgetDao().insertTransaction(t);
    }

    /**
     * Type picker -> transaction form. Static so Home's Quick Add can run it
     * without a BudgetPage instance.
     */
    private static void openQuickAdd(Context ctx, List<BudgetCategory> cats, long defaultDay) {
        new AlertDialog.Builder(ctx)
                .setTitle(R.string.action_add)
                .setItems(TYPE_LABELS, (d, which) ->
                        openDetail(ctx, which, cats, defaultDay))
                .show();
    }

    private static void openDetail(Context ctx, int type, List<BudgetCategory> categories,
                                  long defaultDay) {
        int kind = TYPE_KINDS[type];
        List<String> names = new ArrayList<>();
        for (BudgetCategory c : categories) {
            if (c.kind == kind) {
                names.add(c.name);
            }
        }
        final int[] catIdx = {names.isEmpty() ? -1 : 0};

        LinearLayout col = new LinearLayout(ctx);
        col.setOrientation(LinearLayout.VERTICAL);
        col.setPadding(Ui.dp(ctx, 16), Ui.dp(ctx, 16), Ui.dp(ctx, 16), 0);

        EditText amountEt = new EditText(ctx);
        amountEt.setHint("Amount (₹)");
        amountEt.setInputType(InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_FLAG_DECIMAL);
        col.addView(amountEt);

        final TextView catLabel = new TextView(ctx);
        final TextView dateLabel = new TextView(ctx);
        LinearLayout catRow = row(ctx, catLabel, "Change", x -> {
            if (names.isEmpty()) {
                catLabel.setText("Category: —");
                return;
            }
            new AlertDialog.Builder(ctx)
                    .setTitle("Category")
                    .setItems(names.toArray(new String[0]), (dd, which) -> {
                        catIdx[0] = which;
                        catLabel.setText("Category: " + names.get(which));
                    })
                    .show();
        });
        col.addView(catRow);

        final long[] day = {defaultDay};
        LinearLayout dateRow = row(ctx, dateLabel, "Change", x -> {
            LocalDate d = LocalDate.ofEpochDay(day[0]);
            new android.app.DatePickerDialog(ctx,
                    (dp2, y2, m2, d2) -> {
                        day[0] = LocalDate.of(y2, m2 + 1, d2).toEpochDay();
                        dateLabel.setText("Date: " + MonthRange.dayLabel(day[0]));
                    },
                    d.getYear(), d.getMonthValue() - 1, d.getDayOfMonth()).show();
        });
        col.addView(dateRow, spaced(ctx));
        catLabel.setText("Category: " + (names.isEmpty() ? "—" : names.get(0)));
        dateLabel.setText("Date: " + MonthRange.dayLabel(defaultDay));

        EditText noteEt = new EditText(ctx);
        noteEt.setHint("Note (optional)");
        noteEt.setSingleLine(true);
        col.addView(noteEt, spaced(ctx));

        new AlertDialog.Builder(ctx)
                .setTitle("Add " + TYPE_LABELS[type].toLowerCase())
                .setView(col)
                .setPositiveButton(R.string.action_add, (d2, w) -> {
                    long paise = MoneyMath.parseToPaise(amountEt.getText().toString());
                    if (paise <= 0) {
                        amountEt.setError("Enter an amount greater than 0");
                        return;
                    }
                    Transaction t = new Transaction();
                    t.type = type;
                    t.amountPaise = paise;
                    t.categoryName = catIdx[0] >= 0 ? names.get(catIdx[0]) : "";
                    t.dayEpochDay = day[0];
                    t.description = noteEt.getText().toString().trim();
                    long now = System.currentTimeMillis();
                    t.createdAt = now;
                    t.updatedAt = now;
                    com.agami.dailyplanner.AgamiApp.get().db().budgetDao().insertTransaction(t);
                })
                .setNegativeButton(R.string.action_cancel, null)
                .show();
    }

    /** Spec P2.10: tappable text actions render as Text.Agami.Action. */
    private static void asAction(TextView t) {
        t.setTextSize(14f); // sp
        t.setTypeface(android.graphics.Typeface.create("sans-serif-medium",
                android.graphics.Typeface.NORMAL));
    }

    /** Label + "Change" action row. */
    private static LinearLayout row(Context ctx, TextView label, String action,
                                   View.OnClickListener onClick) {
        LinearLayout row = new LinearLayout(ctx);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(android.view.Gravity.CENTER_VERTICAL);
        label.setTextSize(TypedValue.COMPLEX_UNIT_SP, 15);
        label.setTextColor(ContextCompat.getColor(ctx, R.color.text_primary));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        row.addView(label, lp);
        TextView btn = new TextView(ctx);
        btn.setText(action);
        btn.setTextColor(ContextCompat.getColor(ctx, R.color.action));
        asAction(btn);
        btn.setPadding(Ui.dp(ctx, 8), Ui.dp(ctx, 4), 0, 0);
        row.setOnClickListener(onClick);
        row.addView(btn);
        return row;
    }

    private static LinearLayout.LayoutParams spaced(Context ctx) {
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.topMargin = Ui.dp(ctx, 10);
        return lp;
    }

    // ------------------------------------------------------------------
    // Transactions list + deletion
    // ------------------------------------------------------------------

    private void attachSwipe() {
        ItemTouchHelper.SimpleCallback swipe = new ItemTouchHelper.SimpleCallback(
                0, ItemTouchHelper.LEFT | ItemTouchHelper.RIGHT) {
            @Override
            public boolean onMove(@NonNull RecyclerView r, @NonNull RecyclerView.ViewHolder vh,
                                  @NonNull RecyclerView.ViewHolder target) {
                return false;
            }

            @Override
            public void onSwiped(@NonNull RecyclerView.ViewHolder vh, int dir) {
                int pos = vh.getAdapterPosition();
                if (pos >= 0 && pos < currentTxns.size()) {
                    askDelete(currentTxns.get(pos));
                }
            }
        };
        new ItemTouchHelper(swipe).attachToRecyclerView(list);
    }

    private void askDelete(Transaction t) {
        Context ctx = getContext();
        if (ctx == null || t == null) {
            return;
        }
        String type = t.type >= 0 && t.type < TYPE_LABELS.length ? TYPE_LABELS[t.type] : "transaction";
        new AlertDialog.Builder(ctx)
                .setTitle(R.string.action_delete)
                .setMessage("Delete this " + type.toLowerCase()
                        + " (" + MoneyMath.formatInr(t.amountPaise) + ")?")
                .setPositiveButton(R.string.action_delete, (d, w) ->
                        db().budgetDao().deleteTransactionById(t.id))
                .setNegativeButton(R.string.action_cancel, null)
                .show();
    }

    // ------------------------------------------------------------------
    // Category totals
    // ------------------------------------------------------------------

    private void renderCategoryTotals() {
        catContainer.removeAllViews();
        Map<String, long[]> perCat = new HashMap<>();
        for (Transaction t : currentTxns) {
            if (t.categoryName == null || t.categoryName.isEmpty()) {
                continue;
            }
            long[] sums = perCat.computeIfAbsent(t.categoryName,
                    k -> new long[Transaction.TYPE_REFUND + 1]);
            sums[t.type] += t.amountPaise;
        }
        catCard.setVisibility(perCat.isEmpty() ? View.GONE : View.VISIBLE);
        Context ctx = catContainer.getContext();
        int i = 0;
        for (Map.Entry<String, long[]> e : perCat.entrySet()) {
            long[] s = e.getValue();
            StringBuilder parts = new StringBuilder();
            appendPart(parts, s[Transaction.TYPE_EXPENSE], "Exp");
            appendPart(parts, s[Transaction.TYPE_REFUND], "Refund");
            appendPart(parts, s[Transaction.TYPE_INCOME], "Inc");
            appendPart(parts, s[Transaction.TYPE_SAVINGS_IN], "Saved");
            appendPart(parts, s[Transaction.TYPE_SAVINGS_OUT], "Withdrawn");
            catContainer.addView(catRow(ctx, e.getKey(), parts.length() == 0 ? "—" : parts.toString()));
            if (i < perCat.size() - 1) {
                catContainer.addView(catDivider(ctx));
            }
            i++;
        }
    }

    private static void appendPart(StringBuilder sb, long paise, String label) {
        if (paise <= 0) {
            return;
        }
        if (sb.length() > 0) {
            sb.append("  ");
        }
        sb.append(label).append(" ").append(MoneyMath.formatInr(paise));
    }

    /** Stitch category row: 48dp tall; 14sp name left; right column with a
     *  14sp mono value + 16dp chevron and an 11sp mono "Plan" subline
     *  (no per-category plans are stored yet, so it reads ₹0). */
    private static View catRow(Context ctx, String name, String values) {
        LinearLayout row = new LinearLayout(ctx);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(android.view.Gravity.CENTER_VERTICAL);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, Ui.dp(ctx, 48));
        row.setLayoutParams(lp);

        TextView nameTv = new TextView(ctx);
        nameTv.setText(name);
        nameTv.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14);
        nameTv.setTypeface(null, android.graphics.Typeface.BOLD);
        nameTv.setTextColor(ContextCompat.getColor(ctx, R.color.text_primary));
        LinearLayout.LayoutParams nlp = new LinearLayout.LayoutParams(
                0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        nlp.rightMargin = Ui.dp(ctx, 8);
        row.addView(nameTv, nlp);

        LinearLayout right = new LinearLayout(ctx);
        right.setOrientation(LinearLayout.VERTICAL);
        right.setGravity(android.view.Gravity.END);
        row.addView(right);

        LinearLayout valRow = new LinearLayout(ctx);
        valRow.setOrientation(LinearLayout.HORIZONTAL);
        valRow.setGravity(android.view.Gravity.CENTER_VERTICAL);
        TextView valTv = new TextView(ctx);
        valTv.setText(values);
        valTv.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14);
        valTv.setGravity(android.view.Gravity.END);
        valTv.setTypeface(android.graphics.Typeface.MONOSPACE);
        valTv.setTextColor(ContextCompat.getColor(ctx, R.color.text_primary));
        valRow.addView(valTv);
        android.widget.ImageView chevron = new android.widget.ImageView(ctx);
        chevron.setImageResource(R.drawable.ic_chevron_right);
        chevron.setColorFilter(ContextCompat.getColor(ctx, R.color.text_secondary));
        LinearLayout.LayoutParams clp = new LinearLayout.LayoutParams(
                Ui.dp(ctx, 16), Ui.dp(ctx, 16));
        clp.leftMargin = Ui.dp(ctx, 2);
        valRow.addView(chevron, clp);
        right.addView(valRow);

        TextView planTv = new TextView(ctx);
        planTv.setText("Plan " + MoneyMath.formatInr(0));
        planTv.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11);
        planTv.setTypeface(android.graphics.Typeface.MONOSPACE);
        planTv.setTextColor(ContextCompat.getColor(ctx, R.color.text_secondary));
        planTv.setGravity(android.view.Gravity.END);
        right.addView(planTv);
        return row;
    }

    /** 1dp hairline between category rows inside the Spending card. */
    private static View catDivider(Context ctx) {
        View line = new View(ctx);
        line.setBackgroundColor(ContextCompat.getColor(ctx, R.color.border));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, Ui.dp(ctx, 1));
        line.setLayoutParams(lp);
        return line;
    }

    /** "⋮" category-options: add one of the app's default spending
     *  categories so the Spending card has rows to plan against. */
    private void categoryOptions() {
        Context ctx = getContext();
        if (ctx == null) {
            return;
        }
        String[] defs = AppSettings.spendDefaults();
        String[] addable = new String[defs.length];
        int n = 0;
        for (String d : defs) {
            boolean present = categories != null
                    && categories.stream().anyMatch(c -> c.name.equals(d));
            if (!present) {
                addable[n++] = d;
            }
        }
        if (n == 0) {
            return;
        }
        new AlertDialog.Builder(ctx)
                .setTitle("Add category")
                .setItems(Arrays.copyOf(addable, n), (d, which) -> {
                    BudgetCategory c = new BudgetCategory();
                    c.name = addable[which];
                    c.kind = BudgetCategory.KIND_SPEND;
                    c.createdAt = System.currentTimeMillis();
                    db().budgetDao().insertCategory(c);
                })
                .setNegativeButton(R.string.action_cancel, null)
                .show();
    }

    // ------------------------------------------------------------------
    // Transaction adapter
    // ------------------------------------------------------------------

    private class TxnAdapter extends RecyclerView.Adapter<TxnAdapter.Row> {
        private List<Transaction> items = List.of();

        void submit(List<Transaction> txns) {
            items = txns;
            notifyDataSetChanged();
            txnEmpty.setVisibility(items.isEmpty() ? View.VISIBLE : View.GONE);
        }

        @NonNull
        @Override
        public Row onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            View view = LayoutInflater.from(parent.getContext())
                    .inflate(R.layout.budget_txn_item, parent, false);
            return new Row(view);
        }

        @Override
        public void onBindViewHolder(@NonNull Row h, int pos) {
            Transaction t = items.get(pos);
            Context ctx = h.itemView.getContext();
            h.title.setText(t.categoryName == null || t.categoryName.isEmpty()
                    ? "Uncategorized" : t.categoryName);
            String sub = MonthRange.dayLabel(t.dayEpochDay)
                    + "  •  " + (t.type >= 0 && t.type < TYPE_LABELS.length
                            ? TYPE_LABELS[t.type] : "?");
            if (t.description != null && !t.description.isEmpty()) {
                sub += "  •  " + t.description;
            }
            h.sub.setText(sub);
            boolean positive = t.type == Transaction.TYPE_INCOME
                    || t.type == Transaction.TYPE_REFUND
                    || t.type == Transaction.TYPE_SAVINGS_IN;
            h.amount.setText((positive ? "+" : "−") + MoneyMath.formatInr(t.amountPaise));
            h.amount.setTextColor(ContextCompat.getColor(ctx,
                    positive ? R.color.success : R.color.error));
            h.itemView.setOnLongClickListener(x -> {
                askDelete(t);
                return true;
            });
        }

        @Override
        public int getItemCount() {
            return items.size();
        }

        class Row extends RecyclerView.ViewHolder {
            final TextView title, sub, amount;

            Row(View v) {
                super(v);
                title = v.findViewById(R.id.budget_txn_title);
                sub = v.findViewById(R.id.budget_txn_sub);
                amount = v.findViewById(R.id.budget_txn_amount);
            }
        }
    }
}
