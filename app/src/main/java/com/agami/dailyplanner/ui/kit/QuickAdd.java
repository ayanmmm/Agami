package com.agami.dailyplanner.ui.kit;

import android.content.Context;
import android.graphics.Typeface;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.core.content.ContextCompat;

import com.agami.dailyplanner.AgamiApp;
import com.agami.dailyplanner.R;
import com.agami.dailyplanner.data.AppSettings;
import com.agami.dailyplanner.ui.MainActivity;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Shared Quick-Add bottom-sheet content builder (stitch "Create something new"):
 * a full-width glass card with a 2-column grid of pastel-tinted module tiles,
 * a "Start 15 min focus session" pill, and a circular close button. Each module
 * page owns its own FAB and calls {@link #sheet} to build the sheet.
 */
public final class QuickAdd {

    private QuickAdd() {
    }

    /** One Quick-Add destination. */
    public static class Item {
        public final String label;
        public final int icon;
        public final String moduleKey;
        public final Runnable action;

        public Item(String label, int icon, String moduleKey, Runnable action) {
            this.label = label;
            this.icon = icon;
            this.moduleKey = moduleKey;
            this.action = action;
        }
    }

    /**
     * Build the Quick-Add sheet view with the provided items laid out in a
     * 2-column pastel-tile grid, plus the focus-session pill and close button.
     *
     * <p>The circular close button dismisses the host bottom-sheet dialog
     * (if any) and the "Start 15 min focus session" pill navigates the host
     * activity to the Focus module.</p>
     */
    public static View sheet(Context ctx, Item... items) {
        return sheet(ctx, null, null, items);
    }

    /**
     * Variant with an explicit close action (e.g. dismiss a host dialog).
     * Pass {@code null} to auto-dismiss the host dialog when available.
     */
    public static View sheet(Context ctx, Runnable onClose, Item... items) {
        return sheet(ctx, onClose, null, items);
    }

    /** Full variant: close + focus-session actions. */
    private static View sheet(Context ctx, Runnable onClose, Runnable onFocus, Item... items) {
        LinearLayout root = new LinearLayout(ctx);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(Ui.dp(ctx, 16), Ui.dp(ctx, 12), Ui.dp(ctx, 16), Ui.dp(ctx, 16));

        // Full-width glass card: 24dp, 16dp pad.
        LinearLayout card = new LinearLayout(ctx);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setBackground(ContextCompat.getDrawable(ctx, R.drawable.glass_card));
        card.setPadding(Ui.dp(ctx, 16), Ui.dp(ctx, 16), Ui.dp(ctx, 16), Ui.dp(ctx, 16));
        root.addView(card);

        // Header row: "Create something new" 16sp + "1-tap" 11sp secondary.
        LinearLayout header = new LinearLayout(ctx);
        header.setOrientation(LinearLayout.HORIZONTAL);
        header.setGravity(Gravity.CENTER_VERTICAL);
        card.addView(header);

        TextView title = new TextView(ctx);
        title.setText("Create something new");
        title.setTextSize(16);
        title.setTypeface(null, Typeface.BOLD);
        title.setTextColor(ContextCompat.getColor(ctx, R.color.text_primary));
        LinearLayout.LayoutParams tlp = new LinearLayout.LayoutParams(0,
                ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        header.addView(title, tlp);

        TextView onetap = new TextView(ctx);
        onetap.setText("1-tap");
        onetap.setTextSize(11);
        onetap.setTextColor(ContextCompat.getColor(ctx, R.color.text_secondary));
        header.addView(onetap);

        // 2-column pastel-tile grid (8dp gaps).
        LinearLayout grid = new LinearLayout(ctx);
        grid.setOrientation(LinearLayout.VERTICAL);
        grid.setPadding(0, Ui.dp(ctx, 12), 0, 0);
        card.addView(grid);

        int gap = Ui.dp(ctx, 8);
        for (int r = 0; r < items.length; r += 2) {
            LinearLayout row = new LinearLayout(ctx);
            row.setOrientation(LinearLayout.HORIZONTAL);
            row.setWeightSum(2);
            if (r > 0) {
                row.setPadding(0, gap, 0, 0);
            }
            for (int c = 0; c < 2 && (r + c) < items.length; c++) {
                Item it = items[r + c];
                View tile = tile(ctx, it);
                LinearLayout.LayoutParams lp =
                        new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
                if (c == 1) {
                    lp.leftMargin = gap;
                }
                row.addView(tile, lp);
            }
            grid.addView(row);
        }

        // "Start 15 min focus session" full-width pill.
        View focusPill = focusPill(ctx, onFocus);
        focusPill.setPadding(0, Ui.dp(ctx, 12), 0, 0);
        card.addView(focusPill);

        // Circular 56dp close button, bottom-right.
        LinearLayout closeRow = new LinearLayout(ctx);
        closeRow.setOrientation(LinearLayout.HORIZONTAL);
        closeRow.setGravity(Gravity.END);
        closeRow.setPadding(0, Ui.dp(ctx, 12), 0, 0);
        root.addView(closeRow);

        FrameLayout close = new FrameLayout(ctx);
        close.setBackground(ContextCompat.getDrawable(ctx, R.drawable.stitch_round_glass));
        int closeSize = Ui.dp(ctx, 56);
        LinearLayout.LayoutParams clp = new LinearLayout.LayoutParams(closeSize, closeSize);
        close.setLayoutParams(clp);
        close.setContentDescription("Close quick add");
        ImageView closeIcon = new ImageView(ctx);
        closeIcon.setImageResource(R.drawable.ic_close);
        closeIcon.setColorFilter(ContextCompat.getColor(ctx, R.color.text_primary));
        close.addView(closeIcon, new FrameLayout.LayoutParams(
                Ui.dp(ctx, 20), Ui.dp(ctx, 20), Gravity.CENTER));
        close.setOnClickListener(v -> {
            if (onClose != null) {
                onClose.run();
            } else {
                autoDismiss(ctx);
            }
        });
        closeRow.addView(close);

        return root;
    }

    /** "Start 15 min focus session" pill (chip_glass, 13sp, forward chevron). */
    private static View focusPill(Context ctx, Runnable onFocus) {
        LinearLayout pill = new LinearLayout(ctx);
        pill.setOrientation(LinearLayout.HORIZONTAL);
        pill.setGravity(Gravity.CENTER_VERTICAL);
        pill.setBackground(ContextCompat.getDrawable(ctx, R.drawable.chip_glass));
        int pad = Ui.dp(ctx, 14);
        pill.setPadding(pad, Ui.dp(ctx, 8), pad, Ui.dp(ctx, 8));
        pill.setMinimumHeight(Ui.dp(ctx, 48));

        ImageView timer = new ImageView(ctx);
        timer.setImageResource(R.drawable.ic_timer);
        timer.setColorFilter(ContextCompat.getColor(ctx, R.color.action));
        pill.addView(timer, new LinearLayout.LayoutParams(Ui.dp(ctx, 20), Ui.dp(ctx, 20)));

        TextView label = new TextView(ctx);
        label.setText("Start 15 min focus session");
        label.setTextSize(13);
        label.setTextColor(ContextCompat.getColor(ctx, R.color.text_primary));
        LinearLayout.LayoutParams llp = new LinearLayout.LayoutParams(0,
                ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        llp.leftMargin = Ui.dp(ctx, 10);
        pill.addView(label, llp);

        ImageView chevron = new ImageView(ctx);
        chevron.setImageResource(R.drawable.ic_chevron_right);
        chevron.setColorFilter(ContextCompat.getColor(ctx, R.color.text_secondary));
        pill.addView(chevron, new LinearLayout.LayoutParams(Ui.dp(ctx, 16), Ui.dp(ctx, 16)));

        pill.setOnClickListener(v -> {
            if (onFocus != null) {
                onFocus.run();
            } else {
                autoDismiss(ctx);
                navigateFocus(ctx);
            }
        });
        return pill;
    }

    /** Dismiss the host bottom-sheet dialog, if the context is one. */
    private static void autoDismiss(Context ctx) {
        try {
            Object owner = ctx;
            if (owner instanceof com.google.android.material.bottomsheet.BottomSheetDialog) {
                ((com.google.android.material.bottomsheet.BottomSheetDialog) owner).dismiss();
            }
        } catch (Exception ignored) {
        }
    }

    /** Navigate the host activity to the Focus module. */
    private static void navigateFocus(Context ctx) {
        AgamiApp app = (AgamiApp) ctx.getApplicationContext();
        for (android.app.Activity a : app.getActivities()) {
            if (a instanceof MainActivity && !a.isFinishing()) {
                ((MainActivity) a).navigateTo("focus");
                return;
            }
        }
    }

    /** One pastel-tinted module tile: 40dp white circle + 20dp icon + title + subtitle. */
    private static View tile(Context ctx, Item it) {
        LinearLayout tile = new LinearLayout(ctx);
        tile.setOrientation(LinearLayout.HORIZONTAL);
        tile.setGravity(Gravity.CENTER_VERTICAL);
        tile.setBackground(ContextCompat.getDrawable(ctx, tintFor(ctx, it.moduleKey)));
        tile.setPadding(Ui.dp(ctx, 12), Ui.dp(ctx, 12), Ui.dp(ctx, 12), Ui.dp(ctx, 12));
        tile.setMinimumHeight(Ui.dp(ctx, 72));
        tile.setOnClickListener(v -> it.action.run());
        tile.setContentDescription(it.label);

        // 40dp white circle with a 20dp module icon.
        LinearLayout circle = new LinearLayout(ctx);
        circle.setOrientation(LinearLayout.VERTICAL);
        circle.setGravity(Gravity.CENTER);
        circle.setBackground(ContextCompat.getDrawable(ctx, R.drawable.stitch_circle_white));
        int cs = Ui.dp(ctx, 40);
        LinearLayout.LayoutParams clp = new LinearLayout.LayoutParams(cs, cs);
        circle.setLayoutParams(clp);
        tile.addView(circle);

        ImageView icon = new ImageView(ctx);
        icon.setImageResource(it.icon);
        icon.setColorFilter(ContextCompat.getColor(ctx, R.color.action));
        circle.addView(icon, new LinearLayout.LayoutParams(Ui.dp(ctx, 20), Ui.dp(ctx, 20)));

        // Title + subtitle stack in a single left column.
        LinearLayout textCol = new LinearLayout(ctx);
        textCol.setOrientation(LinearLayout.VERTICAL);

        TextView tv = new TextView(ctx);
        tv.setText(it.label);
        tv.setTextColor(ContextCompat.getColor(ctx, R.color.text_primary));
        tv.setTextSize(14);
        tv.setTypeface(null, Typeface.BOLD);
        textCol.addView(tv);

        TextView sub = new TextView(ctx);
        sub.setText(subtitleFor(ctx, it.moduleKey));
        sub.setTextColor(ContextCompat.getColor(ctx, R.color.text_secondary));
        sub.setTextSize(11);
        sub.setPadding(0, Ui.dp(ctx, 2), 0, 0);
        textCol.addView(sub);

        LinearLayout.LayoutParams tcolLp = new LinearLayout.LayoutParams(0,
                ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        tcolLp.leftMargin = Ui.dp(ctx, 10);
        tile.addView(textCol, tcolLp);

        return tile;
    }

    // ---- module presentation (stitch tiles) ----

    private static int tintFor(Context ctx, String moduleKey) {
        switch (moduleKey) {
            case "planner":
                return R.drawable.stitch_tile_sky;
            case "notes":
                return R.drawable.stitch_tile_lavender;
            case "routines":
                return R.drawable.stitch_tile_mint;
            case "occasions":
                return R.drawable.stitch_tile_peach;
            case "grocery":
                return R.drawable.stitch_tile_sand;
            case "budget":
            default:
                return R.drawable.stitch_tile_budget;
        }
    }

    private static String subtitleFor(Context ctx, String moduleKey) {
        switch (moduleKey) {
            case "planner":
                return "Matrix planner";
            case "notes":
                return "List or idea";
            case "routines":
                return "Habit or med";
            case "occasions":
                return "Special day";
            case "grocery":
                return "Log price";
            case "budget":
            default:
                return "Plan month";
        }
    }

    private static String moduleTitle(String moduleKey) {
        switch (moduleKey) {
            case "planner":
                return "Task";
            case "notes":
                return "Note";
            case "routines":
                return "Routine";
            case "occasions":
                return "Occasion";
            case "grocery":
                return "Grocery";
            case "budget":
                return "Budget";
            default:
                return "Item";
        }
    }

    /**
     * Quick-Add destinations for the currently enabled modules. One tile per
     * enabled module (up to six), matching the stitch home_quick_add grid.
     */
    public static Item[] enabledItems(Context ctx) {
        AppSettings s = ((AgamiApp) ctx.getApplicationContext()).settings();
        Map<String, Item> byKey = new LinkedHashMap<>();
        if (s.isModuleEnabled("planner")) {
            byKey.put("planner", new Item(moduleTitle("planner"), R.drawable.ic_flag, "planner", null));
        }
        if (s.isModuleEnabled("notes")) {
            byKey.put("notes", new Item(moduleTitle("notes"), R.drawable.nav_notes, "notes", null));
        }
        if (s.isModuleEnabled("routines")) {
            byKey.put("routines", new Item(moduleTitle("routines"), R.drawable.ic_habit, "routines", null));
        }
        if (s.isModuleEnabled("occasions")) {
            byKey.put("occasions", new Item(moduleTitle("occasions"), R.drawable.ic_gift, "occasions", null));
        }
        if (s.isModuleEnabled("grocery")) {
            byKey.put("grocery", new Item(moduleTitle("grocery"), R.drawable.nav_grocery, "grocery", null));
        }
        if (s.isModuleEnabled("budget")) {
            byKey.put("budget", new Item(moduleTitle("budget"), R.drawable.ic_rupee, "budget", null));
        }
        List<Item> list = new ArrayList<>(byKey.values());
        return list.toArray(new Item[0]);
    }
}
