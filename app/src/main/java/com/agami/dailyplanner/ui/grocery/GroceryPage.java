package com.agami.dailyplanner.ui.grocery;

import android.content.Context;
import android.graphics.Typeface;
import android.os.Bundle;
import android.view.Gravity;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AlertDialog;
import androidx.core.content.ContextCompat;

import com.agami.dailyplanner.R;
import com.agami.dailyplanner.data.PriceMath;
import com.agami.dailyplanner.data.entity.GroceryItem;
import com.agami.dailyplanner.data.entity.GroceryPurchase;
import com.agami.dailyplanner.ui.kit.AgamiFragment;
import com.agami.dailyplanner.ui.kit.Ui;

import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Grocery module: tracked items with a "Tracked essentials" snapshot, price
 * rows with -/+ steppers, and a "price drops" dialog. Add / log-purchase use
 * the stitch composer (category + pack pills, store chips, terracotta Save).
 */
public class GroceryPage extends AgamiFragment {

    private LinearLayout itemsList;
    private TextView itemsEmpty;
    private TextView headline;
    private TextView dropsPill;
    private EditText searchInput;
    private final List<TextView> categoryChips = new ArrayList<>();
    private int activeCategory = 0; // 0 all, 1 dairy, 2 produce, 3 pantry

    private final List<GroceryItem> items = new ArrayList<>();
    private final Map<Long, List<GroceryPurchase>> purchasesByItem = new HashMap<>();

    @Override
    public View onCreateView(@NonNull LayoutInflater inf, ViewGroup parent, Bundle s) {
        View root = inf.inflate(R.layout.grocery_page, parent, false);

        itemsList = root.findViewById(R.id.grocery_items);
        itemsEmpty = root.findViewById(R.id.grocery_items_empty);
        headline = root.findViewById(R.id.grocery_snapshot_headline);
        dropsPill = root.findViewById(R.id.grocery_drops_pill);
        searchInput = root.findViewById(R.id.grocery_search_input);

        root.findViewById(R.id.grocery_add_item).setOnClickListener(v -> addDialog());
        root.findViewById(R.id.grocery_add_purchase).setOnClickListener(v -> purchaseDialog());
        // The "Price drops" pill button opens the drops dialog.
        root.findViewById(R.id.grocery_search_toggle).setOnClickListener(v -> showDropsDialog());

        categoryChips.add((TextView) root.findViewById(R.id.grocery_cat_all));
        categoryChips.add((TextView) root.findViewById(R.id.grocery_cat_dairy));
        categoryChips.add((TextView) root.findViewById(R.id.grocery_cat_produce));
        categoryChips.add((TextView) root.findViewById(R.id.grocery_cat_pantry));
        applyCategoryStyle();
        for (int i = 0; i < categoryChips.size(); i++) {
            final int idx = i;
            categoryChips.get(i).setOnClickListener(v -> selectCategory(idx));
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
                renderItems();
            }
        });

        db().groceryDao().items().observe(getViewLifecycleOwner(), list -> {
            if (list != null) {
                items.clear();
                items.addAll(list);
            }
            reloadRecent();
        });
        reloadRecent();
        return root;
    }

    private void reloadRecent() {
        onRecent(db().groceryDao().recentPurchases(50));
    }

    private void onRecent(List<GroceryPurchase> list) {
        if (list != null) {
            purchasesByItem.clear();
            for (GroceryPurchase p : list) {
                purchasesByItem.computeIfAbsent(p.itemId, k -> new ArrayList<>()).add(p);
            }
        }
        renderItems();
    }

    private void renderItems() {
        if (getView() == null) {
            return;
        }
        itemsList.removeAllViews();
        if (items.isEmpty()) {
            itemsEmpty.setVisibility(View.VISIBLE);
        } else {
            itemsEmpty.setVisibility(View.GONE);
            for (GroceryItem it : items) {
                if (!matchesSearch(it) || !matchesCategory(it)) {
                    continue;
                }
                itemsList.addView(itemCard(it), gap());
            }
        }
        updateSnapshot();
    }

    /** Updates the "Tracked essentials" headline + "N price drops" pill + the
     *  "All (n)" chip count. */
    private void updateSnapshot() {
        if (getView() == null) {
            return;
        }
        long totalPaise = 0;
        int withPrices = 0;
        int drops = 0;
        for (GroceryItem it : items) {
            List<GroceryPurchase> hist = purchasesByItem.get(it.id);
            if (hist != null && !hist.isEmpty()) {
                totalPaise += hist.get(0).pricePaise;
                withPrices++;
            }
            if (changeFor(it) < 0) {
                drops++;
            }
        }
        String hl = items.size() + " item" + (items.size() == 1 ? "" : "s");
        if (withPrices > 0) {
            hl += " · " + fmtPaise(totalPaise);
        }
        headline.setText(hl);
        dropsPill.setText(drops + " price drop" + (drops == 1 ? "" : "s"));

        TextView all = categoryChips.get(0);
        all.setText(activeCategory == 0 ? "All (" + items.size() + ")" : "All");
    }

    private void selectCategory(int idx) {
        activeCategory = idx;
        applyCategoryStyle();
        renderItems();
    }

    private void applyCategoryStyle() {
        for (int i = 0; i < categoryChips.size(); i++) {
            TextView chip = categoryChips.get(i);
            boolean on = i == activeCategory;
            chip.setBackground(ContextCompat.getDrawable(
                    chip.getContext(),
                    on ? R.drawable.stitch_chip_solid : R.drawable.chip_glass));
            chip.setTextColor(ContextCompat.getColor(chip.getContext(),
                    on ? R.color.on_action : R.color.text_primary));
        }
    }

    private boolean matchesSearch(GroceryItem it) {
        String q = searchInput == null ? "" : searchInput.getText().toString().trim().toLowerCase();
        if (q.isEmpty()) {
            return true;
        }
        StringBuilder hay = new StringBuilder(it.name.toLowerCase());
        if (it.category != null && !it.category.isEmpty()) {
            hay.append(' ').append(it.category.toLowerCase());
        }
        return hay.toString().contains(q);
    }

    private boolean matchesCategory(GroceryItem it) {
        if (activeCategory == 0) {
            return true;
        }
        String cat = it.category == null ? "" : it.category.toLowerCase();
        switch (activeCategory) {
            case 1:
                return cat.contains("dairy");
            case 2:
                return cat.contains("produce") || cat.contains("fresh")
                        || cat.contains("fruit") || cat.contains("vegetable");
            case 3:
                return cat.contains("pantry") || cat.contains("staple")
                        || cat.contains("dry") || cat.contains("snack");
            default:
                return true;
        }
    }

    private LinearLayout.LayoutParams gap() {
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.topMargin = Ui.dp(requireContext(), 8);
        return lp;
    }

    /** Stitch item row: 36dp white icon disc + "item · brand · pack" + a
     *  -/+ price stepper with the pack price and a delta sub-label. */
    private View itemCard(GroceryItem it) {
        Context ctx = requireContext();
        List<GroceryPurchase> hist = purchasesByItem.get(it.id);

        LinearLayout card = new LinearLayout(ctx);
        card.setOrientation(LinearLayout.HORIZONTAL);
        card.setGravity(Gravity.CENTER_VERTICAL);
        card.setBackground(ContextCompat.getDrawable(ctx, R.drawable.chip_glass));
        int pad = Ui.dp(ctx, 14);
        card.setPadding(pad, Ui.dp(ctx, 12), pad, Ui.dp(ctx, 12));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.topMargin = Ui.dp(ctx, 8);
        card.setLayoutParams(lp);

        // 36dp white disc with a rupee icon (action blue).
        android.widget.ImageView icon = new android.widget.ImageView(ctx);
        icon.setImageResource(R.drawable.ic_rupee);
        icon.setColorFilter(ContextCompat.getColor(ctx, R.color.action));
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
        name.setText(it.name);
        name.setTextColor(ContextCompat.getColor(ctx, R.color.text_primary));
        name.setTextSize(14);
        name.setTypeface(null, Typeface.BOLD);
        name.setEllipsize(android.text.TextUtils.TruncateAt.END);
        name.setMaxLines(1);
        col.addView(name);

        TextView meta = new TextView(ctx);
        if (hist != null && !hist.isEmpty()) {
            // Stitch row meta: "Brand · 5 kg" (pack size of the latest purchase).
            GroceryPurchase p = hist.get(0);
            List<String> parts = new ArrayList<>();
            if (!p.brand.isEmpty()) {
                parts.add(p.brand);
            }
            parts.add(PriceMath.totalQuantity(p) + " " + unitWord(p.unit));
            meta.setText(String.join(" · ", parts));
        } else {
            meta.setText(it.category.isEmpty() ? "No purchases yet" : it.category);
        }
        meta.setTextColor(ContextCompat.getColor(ctx, R.color.text_secondary));
        meta.setTextSize(11);
        meta.setEllipsize(android.text.TextUtils.TruncateAt.END);
        meta.setMaxLines(1);
        meta.setPadding(0, Ui.dp(ctx, 2), 0, 0);
        col.addView(meta);

        // Stepper: [-] price col [+].
        View minus = stepperBtn(ctx, "−");
        card.addView(minus);

        LinearLayout priceCol = new LinearLayout(ctx);
        priceCol.setOrientation(LinearLayout.VERTICAL);
        priceCol.setGravity(Gravity.END);
        priceCol.setPadding(Ui.dp(ctx, 6), 0, Ui.dp(ctx, 6), 0);
        card.addView(priceCol);

        TextView price = new TextView(ctx);
        if (hist != null && !hist.isEmpty()) {
            price.setText(fmtPaise(hist.get(0).pricePaise));
        } else {
            price.setText("—");
        }
        price.setTextColor(ContextCompat.getColor(ctx, R.color.text_primary));
        price.setTextSize(14);
        price.setTypeface(null, Typeface.BOLD);
        priceCol.addView(price);

        Delta deltaInfo = deltaOf(it);
        TextView delta = new TextView(ctx);
        delta.setText(deltaInfo.text);
        delta.setTextColor(ContextCompat.getColor(ctx, deltaInfo.color));
        delta.setTextSize(11);
        delta.setPadding(0, Ui.dp(ctx, 2), 0, 0);
        priceCol.addView(delta);

        View plus = stepperBtn(ctx, "+");
        card.addView(plus);

        card.setOnClickListener(v -> itemMenu(it));
        minus.setOnClickListener(v -> itemMenu(it));
        plus.setOnClickListener(v -> itemMenu(it));
        return card;
    }

    /** A 28dp round glass stepper button. */
    private View stepperBtn(Context ctx, String label) {
        TextView b = new TextView(ctx);
        b.setText(label);
        b.setTextSize(16);
        b.setTypeface(null, Typeface.BOLD);
        b.setTextColor(ContextCompat.getColor(ctx, R.color.text_secondary));
        b.setBackground(ContextCompat.getDrawable(ctx, R.drawable.stitch_circle_glass));
        int sz = Ui.dp(ctx, 28);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(sz, sz);
        lp.leftMargin = Ui.dp(ctx, 6);
        lp.rightMargin = Ui.dp(ctx, 6);
        b.setLayoutParams(lp);
        return b;
    }

    /** Delta sub-label: "Same" / "+₹25" (red) / "−₹20" (green), paise diff
     *  between the last two purchase totals. */
    private Delta deltaOf(GroceryItem it) {
        List<GroceryPurchase> hist = purchasesByItem.get(it.id);
        if (hist == null || hist.size() < 2) {
            return new Delta("Same", R.color.text_secondary);
        }
        long diff = hist.get(0).pricePaise - hist.get(1).pricePaise;
        if (diff == 0) {
            return new Delta("Same", R.color.text_secondary);
        }
        if (diff > 0) {
            return new Delta("+" + fmtPaise(diff), R.color.error);
        }
        return new Delta("−" + fmtPaise(-diff), R.color.success);
    }

    /** Text + color for a price-delta sub-label. */
    private static final class Delta {
        final String text;
        final int color;

        Delta(String text, int color) {
            this.text = text;
            this.color = color;
        }
    }

    /**
     * Paise-per-base-unit to display. Weight/volume use the normalised value
     * (paise per kg/L). Piece/pack have no 1000× base conversion, so the
     * normalised value is 1000× too large — divide the raw paise by the total
     * quantity to get true paise-per-unit.
     */
    private static long displayPaise(GroceryPurchase p) {
        int baseUnit = baseUnitOf(p.unit);
        if (baseUnit == GroceryPurchase.UNIT_PIECE || baseUnit == GroceryPurchase.UNIT_PACK) {
            int qty = PriceMath.totalQuantity(p);
            return qty > 0 ? p.pricePaise / qty : p.pricePaise;
        }
        long norm = PriceMath.normalisedUnitPricePaise(p);
        return norm < 0 ? p.pricePaise : norm;
    }

    private static int baseUnitOf(int unit) {
        return unit == GroceryPurchase.UNIT_GRAM ? GroceryPurchase.UNIT_KG
                : unit == GroceryPurchase.UNIT_ML ? GroceryPurchase.UNIT_LITRE : unit;
    }

    private static String displayUnitWord(GroceryPurchase p) {
        return unitWord(baseUnitOf(p.unit));
    }

    private int changeFor(GroceryItem it) {
        List<GroceryPurchase> hist = purchasesByItem.get(it.id);
        if (hist == null || hist.size() < 2) {
            return 0; // no comparison
        }
        long latest = PriceMath.normalisedUnitPricePaise(hist.get(0));
        long prev = PriceMath.normalisedUnitPricePaise(hist.get(1));
        if (latest < 0 || prev <= 0) {
            return 0;
        }
        return PriceMath.changePercent(latest, prev); // negative = price drop
    }

    private String chipText(int changePct) {
        if (changePct > 0) {
            return "+" + changePct + "%";
        }
        if (changePct < 0) {
            return changePct + "%";
        }
        return "no change";
    }

    // ---- Price drops dialog (wired to the "Price drops" pill button). ----

    private void showDropsDialog() {
        Context ctx = requireContext();
        List<GroceryItem> drops = new ArrayList<>();
        for (GroceryItem it : items) {
            if (changeFor(it) < 0) {
                drops.add(it);
            }
        }
        if (drops.isEmpty()) {
            new AlertDialog.Builder(ctx)
                    .setTitle("Price drops")
                    .setMessage("No tracked items are cheaper than their last purchase.")
                    .setPositiveButton(android.R.string.ok, null)
                    .show();
            return;
        }
        LinearLayout box = new LinearLayout(ctx);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(Ui.dp(ctx, 16), Ui.dp(ctx, 8), Ui.dp(ctx, 16), Ui.dp(ctx, 8));
        for (GroceryItem it : drops) {
            final GroceryItem f = it;
            TextView row = new TextView(ctx);
            row.setText(it.name + "   " + deltaOf(it).text);
            row.setTextColor(ContextCompat.getColor(ctx, R.color.text_primary));
            row.setTextSize(14);
            row.setPadding(0, Ui.dp(ctx, 6), 0, 0);
            row.setOnClickListener(v -> itemMenu(f));
            box.addView(row);
        }
        new AlertDialog.Builder(ctx)
                .setTitle("Price drops")
                .setView(box)
                .setPositiveButton(android.R.string.ok, null)
                .show();
    }

    // ---- Add item / log purchase (stitch composer) ----

    /** Open the purchase dialog over any screen (used by Home's Quick Add). */
    public static void quickCreate(Context ctx) {
        showPriceComposer(ctx, false);
    }

    private void addDialog() {
        showPriceComposer(requireContext(), false);
    }

    private void purchaseDialog() {
        showPriceComposer(requireContext(), true);
    }

    /**
     * Stitch add_grocery_price composer: glass card (item, brand, store chips)
     * over a dock (category pills + pack pills + ₹ field + terracotta Save).
     * With {@code pickExisting} the item comes from a spinner (Log purchase);
     * otherwise the item name is free-text (Add item, optionally with price).
     */
    private static void showPriceComposer(final Context ctx, final boolean pickExisting) {
        com.agami.dailyplanner.data.dao.GroceryDao dao =
                com.agami.dailyplanner.AgamiApp.get().db().groceryDao();
        final List<GroceryItem> pickItems =
                pickExisting ? dao.itemsSync() : null;
        if (pickExisting && pickItems.isEmpty()) {
            AlertDialog.Builder b = new AlertDialog.Builder(ctx);
            b.setTitle("Add item first");
            b.setMessage("Record a purchase against a tracked item. Add an item to start.");
            b.setPositiveButton("Add item", (d, w) -> showPriceComposer(ctx, false));
            b.setNegativeButton(android.R.string.cancel, null);
            b.show();
            return;
        }

        LinearLayout root = new LinearLayout(ctx);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(Ui.dp(ctx, 16), Ui.dp(ctx, 12), Ui.dp(ctx, 16), 0);

        // Glass card: item, brand, store chips.
        LinearLayout card = new LinearLayout(ctx);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setBackground(ContextCompat.getDrawable(ctx, R.drawable.glass_card));
        card.setPadding(Ui.dp(ctx, 16), Ui.dp(ctx, 12), Ui.dp(ctx, 16), Ui.dp(ctx, 12));
        root.addView(card);

        final EditText etName = new EditText(ctx);
        etName.setHint(pickExisting ? "e.g. Basmati Rice" : "e.g. Basmati Rice");
        etName.setHintTextColor(ContextCompat.getColor(ctx, R.color.text_secondary));
        etName.setTextColor(ContextCompat.getColor(ctx, R.color.text_primary));
        etName.setTextSize(16);
        etName.setPadding(0, 0, 0, Ui.dp(ctx, 8));
        card.addView(etName);

        final android.widget.Spinner spItem = new android.widget.Spinner(ctx);
        if (pickExisting) {
            spItem.setAdapter(new android.widget.ArrayAdapter<>(ctx,
                    android.R.layout.simple_spinner_dropdown_item,
                    names(pickItems)));
            etName.setEnabled(false);
            etName.setFocusable(false);
            etName.setFocusableInTouchMode(false);
            etName.setKeyListener(null);
            card.addView(spItem);
            etName.setText(pickItems.get(0).name);
            spItem.setOnItemSelectedListener(new android.widget.AdapterView.OnItemSelectedListener() {
                @Override
                public void onItemSelected(android.widget.AdapterView<?> p, View v, int pos, long id) {
                    etName.setText(pickItems.get(pos).name);
                }

                @Override
                public void onNothingSelected(android.widget.AdapterView<?> p) {
                }
            });
        }

        final EditText etBrand = new EditText(ctx);
        etBrand.setHint("Brand (optional, e.g. India Gate)");
        etBrand.setHintTextColor(ContextCompat.getColor(ctx, R.color.text_secondary));
        etBrand.setTextColor(ContextCompat.getColor(ctx, R.color.text_primary));
        etBrand.setTextSize(14);
        etBrand.setPadding(0, Ui.dp(ctx, 6), 0, Ui.dp(ctx, 6));
        card.addView(etBrand);

        final EditText etStore = new EditText(ctx);
        etStore.setHint("Store / notes (optional)");
        etStore.setHintTextColor(ContextCompat.getColor(ctx, R.color.text_secondary));
        etStore.setTextColor(ContextCompat.getColor(ctx, R.color.text_primary));
        etStore.setTextSize(14);
        etStore.setMinLines(2);
        card.addView(etStore);

        LinearLayout chipRow = new LinearLayout(ctx);
        chipRow.setOrientation(LinearLayout.HORIZONTAL);
        LinearLayout.LayoutParams crlp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        crlp.topMargin = Ui.dp(ctx, 8);
        card.addView(chipRow, crlp);
        addStoreChip(chipRow, "+ Kirana", "Kirana", etStore);
        addStoreChip(chipRow, "+ DMart", "DMart", etStore);
        addStoreChip(chipRow, "+ Blinkit", "Blinkit", etStore);

        // Dock: category pills + pack pills + price row.
        LinearLayout dock = new LinearLayout(ctx);
        dock.setOrientation(LinearLayout.VERTICAL);
        dock.setBackground(ContextCompat.getDrawable(ctx, R.drawable.glass_card));
        dock.setPadding(Ui.dp(ctx, 16), Ui.dp(ctx, 12), Ui.dp(ctx, 16), Ui.dp(ctx, 12));
        LinearLayout.LayoutParams dockLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        dockLp.topMargin = Ui.dp(ctx, 12);
        root.addView(dock, dockLp);

        final List<TextView> catPills =
                dockPillRow(ctx, dock, new String[]{"Pantry", "Dairy", "Fresh", "Snacks"});
        final int[] catSel = {0};
        final Runnable refreshCat = () -> tintPills(catPills, catSel[0]);
        for (int i = 0; i < catPills.size(); i++) {
            final int pos = i;
            catPills.get(i).setOnClickListener(v -> {
                catSel[0] = pos;
                refreshCat.run();
            });
        }
        refreshCat.run();

        final List<TextView> packPills =
                dockPillRow(ctx, dock, new String[]{"500g", "1kg", "1L", "1 pc"});
        final int[] packSel = {1};
        final Runnable refreshPack = () -> tintPills(packPills, packSel[0]);
        for (int i = 0; i < packPills.size(); i++) {
            final int pos = i;
            packPills.get(i).setOnClickListener(v -> {
                packSel[0] = pos;
                refreshPack.run();
            });
        }
        refreshPack.run();

        // Price row: [₹ field] [Save terracotta CTA].
        LinearLayout priceRow = new LinearLayout(ctx);
        priceRow.setOrientation(LinearLayout.HORIZONTAL);
        priceRow.setGravity(Gravity.CENTER_VERTICAL);
        LinearLayout.LayoutParams prl = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        prl.topMargin = Ui.dp(ctx, 12);
        dock.addView(priceRow, prl);

        LinearLayout priceField = new LinearLayout(ctx);
        priceField.setOrientation(LinearLayout.HORIZONTAL);
        priceField.setGravity(Gravity.CENTER_VERTICAL);
        priceField.setBackground(ContextCompat.getDrawable(ctx, R.drawable.chip_glass));
        priceField.setPadding(Ui.dp(ctx, 12), 0, Ui.dp(ctx, 12), 0);
        LinearLayout.LayoutParams pflp = new LinearLayout.LayoutParams(
                0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        priceRow.addView(priceField, pflp);

        TextView rupee = new TextView(ctx);
        rupee.setText("₹");
        rupee.setTextColor(ContextCompat.getColor(ctx, R.color.text_secondary));
        rupee.setTextSize(15);
        rupee.setTypeface(null, Typeface.BOLD);
        priceField.addView(rupee);

        final EditText etPrice = new EditText(ctx);
        etPrice.setHint("0");
        etPrice.setHintTextColor(ContextCompat.getColor(ctx, R.color.text_secondary));
        etPrice.setTextColor(ContextCompat.getColor(ctx, R.color.text_primary));
        etPrice.setTextSize(15);
        etPrice.setTypeface(null, Typeface.BOLD);
        etPrice.setSingleLine(true);
        etPrice.setInputType(android.text.InputType.TYPE_CLASS_NUMBER
                | android.text.InputType.TYPE_NUMBER_FLAG_DECIMAL);
        etPrice.setPadding(Ui.dp(ctx, 4), Ui.dp(ctx, 6), 0, Ui.dp(ctx, 6));
        priceField.addView(etPrice);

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
        LinearLayout.LayoutParams saveLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        saveLp.leftMargin = Ui.dp(ctx, 8);
        priceRow.addView(save, saveLp);

        android.widget.ScrollView sv = new android.widget.ScrollView(ctx);
        sv.addView(root, new ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        final AlertDialog dialog = new AlertDialog.Builder(ctx)
                .setTitle(pickExisting ? "Log purchase" : "Add price")
                .setView(sv)
                .setNegativeButton(android.R.string.cancel, null)
                .create();

        save.setOnClickListener(v -> {
            final GroceryItem target;
            if (pickExisting) {
                target = pickItems.get(spItem.getSelectedItemPosition());
            } else {
                String nm = etName.getText().toString().trim();
                if (nm.isEmpty()) {
                    etName.setError("Required");
                    return;
                }
                GroceryItem found = dao.itemByNameSync(nm);
                if (found != null) {
                    target = found;
                } else {
                    target = new GroceryItem();
                    target.name = nm;
                }
            }
            // Category pill sets the category (Pantry default, like the mock).
            String[] cats = {"pantry", "dairy", "produce", "snacks"};
            target.category = cats[catSel[0]];

            long paise = parseRupees(etPrice.getText().toString());
            int[] packUnits = {GroceryPurchase.UNIT_GRAM, GroceryPurchase.UNIT_KG,
                    GroceryPurchase.UNIT_LITRE, GroceryPurchase.UNIT_PIECE};
            int[] packSizes = {500, 1, 1, 1};

            if (paise < 0) {
                etPrice.setError("Enter a valid price");
                return;
            }
            if (paise == 0 && pickExisting) {
                etPrice.setError("Enter a price");
                return;
            }

            if (dao.itemByNameSync(target.name) == null) {
                target.id = dao.insertItem(target); // backfill for the purchase below
            }
            if (paise > 0) {
                GroceryPurchase p = new GroceryPurchase();
                p.itemId = target.id;
                p.brand = etBrand.getText().toString().trim();
                p.store = etStore.getText().toString().trim();
                p.packSize = packSizes[packSel[0]];
                p.unit = packUnits[packSel[0]];
                p.packCount = 1;
                p.pricePaise = paise;
                long now = System.currentTimeMillis();
                p.purchaseDate = LocalDate.now().toEpochDay();
                p.timeOfDaySeconds = (int) (Instant.ofEpochMilli(now)
                        .atZone(ZoneId.systemDefault()).toLocalTime().toSecondOfDay());
                p.createdAt = now;
                dao.insertPurchase(p);
            }
            dialog.dismiss();
        });

        dialog.show();
    }

    /** A one-tap store chip that appends its store name to the notes field. */
    private static void addStoreChip(LinearLayout parent, String label, String store,
                                     EditText target) {
        Context ctx = parent.getContext();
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
        c.setOnClickListener(v2 -> {
            String cur = target.getText().toString().trim();
            target.setText(cur.isEmpty() ? store : cur + " · " + store);
            target.requestFocus();
        });
    }

    /** Builds a dock pill row and returns the pills for tinting. */
    private static List<TextView> dockPillRow(Context ctx, LinearLayout parent, String[] labels) {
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

    private static long parseRupees(String s) {
        String t = s.trim().replace("₹", "");
        if (t.isEmpty()) {
            return 0;
        }
        try {
            java.math.BigDecimal v = new java.math.BigDecimal(t);
            if (v.signum() < 0) {
                return -1;
            }
            return v.movePointRight(2).setScale(0, java.math.RoundingMode.HALF_UP).longValue();
        } catch (Exception e) {
            return -1;
        }
    }

    // ---- Item menu + history ----

    private void itemMenu(GroceryItem it) {
        Context ctx = requireContext();
        new AlertDialog.Builder(ctx)
                .setTitle(it.name)
                .setItems(new String[]{"Record purchase", "Edit item", "View history"},
                        (d, which) -> {
                            switch (which) {
                                case 0:
                                    purchaseDialog();
                                    break;
                                case 1:
                                    editItem(it);
                                    break;
                                case 2:
                                    historyDialog(it);
                                    break;
                                default:
                                    break;
                            }
                        })
                .show();
    }

    private static List<String> names(List<GroceryItem> list) {
        List<String> out = new ArrayList<>();
        for (GroceryItem it : list) {
            out.add(it.name);
        }
        return out;
    }

    private void editItem(GroceryItem it) {
        Context ctx = requireContext();
        EditText etName = new EditText(ctx);
        etName.setHint("Item name");
        etName.setText(it.name);
        etName.setPadding(Ui.dp(ctx, 16), Ui.dp(ctx, 8), Ui.dp(ctx, 16), 0);
        EditText etCat = new EditText(ctx);
        etCat.setHint("Category");
        etCat.setText(it.category);
        etCat.setPadding(Ui.dp(ctx, 16), Ui.dp(ctx, 4), Ui.dp(ctx, 16), 0);
        LinearLayout col = new LinearLayout(ctx);
        col.setOrientation(LinearLayout.VERTICAL);
        col.addView(etName);
        col.addView(etCat);

        new AlertDialog.Builder(ctx)
                .setTitle("Edit item")
                .setView(col)
                .setPositiveButton("Save", (d, w) -> {
                    String nm = etName.getText().toString().trim();
                    if (nm.isEmpty()) {
                        etName.setError("Required");
                        return;
                    }
                    db().groceryDao().renameItem(it.id, nm, etCat.getText().toString().trim());
                })
                .setNegativeButton(android.R.string.cancel, null)
                .show();
    }

    private void historyDialog(GroceryItem it) {
        Context ctx = requireContext();
        List<GroceryPurchase> hist = db().groceryDao().purchasesForItemSync(it.id);
        if (hist == null || hist.isEmpty()) {
            new AlertDialog.Builder(ctx)
                    .setTitle(it.name)
                    .setMessage("No purchases yet.")
                    .setNegativeButton(android.R.string.ok, null)
                    .show();
            return;
        }

        LinearLayout box = new LinearLayout(ctx);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(Ui.dp(ctx, 16), Ui.dp(ctx, 8), Ui.dp(ctx, 16), Ui.dp(ctx, 8));
        int n = Math.min(5, hist.size());

        TextView latest = new TextView(ctx);
        latest.setText("Latest: " + fmtPaise(displayPaise(hist.get(0))) + " per "
                + displayUnitWord(hist.get(0))
                + (hist.size() > 1 ? "  (" + chipText(changeFor(it)) + " vs previous)" : ""));
        latest.setTextColor(ContextCompat.getColor(ctx, R.color.action));
        latest.setTextSize(13);
        latest.setTypeface(null, Typeface.BOLD);
        box.addView(latest);

        for (int i = 0; i < n; i++) {
            GroceryPurchase p = hist.get(i);
            TextView row = new TextView(ctx);
            row.setText(dateLabel(p.purchaseDate) + "  •  "
                    + PriceMath.totalQuantity(p) + " " + unitWord(p.unit) + (p.brand.isEmpty() ? "" : "  (" + p.brand + ")")
                    + "  •  " + fmtPaise(p.pricePaise));
            row.setTextColor(ContextCompat.getColor(ctx, R.color.text_primary));
            row.setTextSize(13);
            row.setPadding(0, Ui.dp(ctx, 6), 0, 0);
            box.addView(row);
        }
        new AlertDialog.Builder(ctx)
                .setTitle("History: " + it.name)
                .setView(box)
                .setPositiveButton(android.R.string.ok, null)
                .show();
    }

    private static String dateLabel(long epochDay) {
        return LocalDate.ofEpochDay(epochDay)
                .format(java.time.format.DateTimeFormatter.ofPattern("d MMM yyyy"));
    }

    private static String fmtPaise(long paise) {
        String s = java.math.BigDecimal.valueOf(paise)
                .movePointLeft(2).toPlainString();
        return "₹" + s;
    }

    private static String unitWord(int unit) {
        switch (unit) {
            case GroceryPurchase.UNIT_GRAM:
                return "g";
            case GroceryPurchase.UNIT_KG:
                return "kg";
            case GroceryPurchase.UNIT_ML:
                return "ml";
            case GroceryPurchase.UNIT_LITRE:
                return "L";
            case GroceryPurchase.UNIT_PACK:
                return "pack";
            default:
                return "pc";
        }
    }
}
