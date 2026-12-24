package com.agami.dailyplanner.ui.more;

import android.content.Context;
import android.graphics.Typeface;
import android.os.Bundle;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.core.content.ContextCompat;

import com.agami.dailyplanner.R;
import com.agami.dailyplanner.data.AppSettings;
import com.agami.dailyplanner.ui.kit.AgamiFragment;
import com.agami.dailyplanner.ui.kit.Ui;

import com.google.android.material.bottomsheet.BottomSheetDialog;
import com.google.android.material.button.MaterialButton;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * The "More" page: a lower-anchored Stitch hub — Daily Life tiles and
 * Finance cards for every enabled module that is not currently in the
 * bottom dock — plus the remaining module groups and application-level
 * actions (edit dock, settings). The dock editor sheet is shared with the
 * Settings page.
 */
public class MorePage extends AgamiFragment {

    /** The dock default; also the reset target for navigation. */
    public static final List<String> DEFAULT_DOCK =
            Arrays.asList("notes", "planner", "focus", "budget");

    private static final int DOCK_SLOT_COUNT = 4;

    /** Hub section keys. */
    private static final String[] DAILY_LIFE_KEYS = {"occasions", "routines", "calendar"};
    private static final String[] FINANCE_KEYS = {"budget", "grocery"};

    private LinearLayout moduleGroups;
    private TextView dailyLifeHeading;
    private LinearLayout dailyLifeGrid;
    private TextView financeHeading;
    private LinearLayout financeGrid;
    private LinearLayout appRows;

    @Override
    public View onCreateView(LayoutInflater inf, ViewGroup p, Bundle s) {
        return inf.inflate(R.layout.page_more, p, false);
    }

    @Override
    public void onViewCreated(View view, Bundle saved) {
        super.onViewCreated(view, saved);
        moduleGroups = view.findViewById(R.id.more_module_groups);
        dailyLifeHeading = view.findViewById(R.id.more_daily_life_heading);
        dailyLifeGrid = view.findViewById(R.id.more_daily_life_grid);
        financeHeading = view.findViewById(R.id.more_finance_heading);
        financeGrid = view.findViewById(R.id.more_finance_grid);
        appRows = view.findViewById(R.id.more_application_rows);

        view.findViewById(R.id.more_settings_btn).setOnClickListener(v -> goToSettings());

        appRows.addView(appRow(view, "Edit Bottom Dock", R.drawable.ic_edit,
                v -> showEditDockSheet(requireContext(), settings(),
                        () -> {
                            host().refreshDock();
                            rebuildAll(view);
                        })));
        appRows.addView(divider(view.getContext()));
        appRows.addView(appRow(view, "Settings", R.drawable.ic_settings,
                v -> goToSettings()));

        rebuildAll(view);
    }

    // ------------------------------------------------------------------
    // Module groups + hub
    // ------------------------------------------------------------------

    private void rebuildAll(View root) {
        rebuildModuleGroups(root);
        rebuildHub(root);
    }

    private void rebuildModuleGroups(View root) {
        moduleGroups.removeAllViews();
        Context ctx = requireContext();

        List<String> enabled = settings().enabledModules();
        List<String> dock = settings().dockSlots();

        List<List<String>> groups = new ArrayList<>();
        groups.add(Arrays.asList("notes", "planner", "focus")); // Productivity
        String[] titles = {"Productivity"};
        int shown = 0;
        for (int g = 0; g < groups.size(); g++) {
            List<String> visible = new ArrayList<>();
            for (String key : groups.get(g)) {
                if (enabled.contains(key) && !dock.contains(key)) {
                    visible.add(key);
                }
            }
            if (visible.isEmpty()) {
                continue;
            }
            moduleGroups.addView(groupHeading(ctx, titles[g]));
            moduleGroups.addView(groupCard(ctx, visible));
            shown++;
        }

        if (shown == 0) {
            moduleGroups.addView(allInDockCard(ctx));
        }
    }

    /** Daily Life tiles + Finance cards for hub sections. */
    private void rebuildHub(View root) {
        Context ctx = requireContext();
        List<String> enabled = settings().enabledModules();
        List<String> dock = settings().dockSlots();

        // Daily Life: 3-col row of 96dp glass tiles.
        dailyLifeGrid.removeAllViews();
        int dailyShown = 0;
        for (String key : DAILY_LIFE_KEYS) {
            if (!enabled.contains(key) || dock.contains(key)) {
                continue;
            }
            dailyLifeGrid.addView(hubTile(ctx, key));
            dailyShown++;
        }
        dailyLifeHeading.setVisibility(dailyShown > 0 ? View.VISIBLE : View.GONE);
        dailyLifeGrid.setVisibility(dailyShown > 0 ? View.VISIBLE : View.GONE);

        // Finance: 2-col row of 96dp glass cards.
        financeGrid.removeAllViews();
        int finShown = 0;
        for (String key : FINANCE_KEYS) {
            if (!enabled.contains(key) || dock.contains(key)) {
                continue;
            }
            financeGrid.addView(financeCard(ctx, key));
            finShown++;
        }
        financeHeading.setVisibility(finShown > 0 ? View.VISIBLE : View.GONE);
        financeGrid.setVisibility(finShown > 0 ? View.VISIBLE : View.GONE);
    }

    /** One hub tile: 3-col weighted column, min 96dp, pastel icon circle
     *  on top, 13sp label below (Stitch "Daily Life" tiles). */
    private View hubTile(Context ctx, String key) {
        int iconRes;
        int circleRes;
        int iconTint = -1;
        switch (key) {
            case "routines":
                iconRes = R.drawable.stitch_check_circle;
                circleRes = R.drawable.stitch_circle_mint;
                iconTint = R.color.success;
                break;
            case "calendar":
                iconRes = R.drawable.stitch_calendar;
                circleRes = R.drawable.stitch_note_sky_circle;
                iconTint = R.color.action;
                break;
            case "occasions":
            default:
                iconRes = R.drawable.stitch_heart;
                circleRes = R.drawable.stitch_circle_peach;
                break; // heart vector is pre-tinted terracotta
        }

        LinearLayout tile = new LinearLayout(ctx);
        tile.setOrientation(LinearLayout.VERTICAL);
        tile.setGravity(Gravity.START);
        tile.setBackground(ContextCompat.getDrawable(ctx, R.drawable.chip_glass));
        tile.setMinimumHeight(Ui.dp(ctx, 96));
        tile.setPadding(Ui.dp(ctx, 12), Ui.dp(ctx, 12), Ui.dp(ctx, 12), Ui.dp(ctx, 12));
        LinearLayout.LayoutParams tp = new LinearLayout.LayoutParams(0,
                ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        tp.leftMargin = Ui.dp(ctx, 4);
        tp.rightMargin = Ui.dp(ctx, 4);
        tile.setLayoutParams(tp);
        tile.setOnClickListener(v -> go(key));

        FrameLayout disc = new FrameLayout(ctx);
        disc.setBackground(ContextCompat.getDrawable(ctx, circleRes));
        int discSize = Ui.dp(ctx, 36);
        disc.addView(iconView(ctx, iconRes, Ui.dp(ctx, 20), iconTint),
                new FrameLayout.LayoutParams(discSize, discSize, Gravity.CENTER));
        tile.addView(disc, new LinearLayout.LayoutParams(discSize, discSize));

        TextView label = new TextView(ctx);
        label.setText(dockLabel(ctx, key));
        // Stitch label-md: 11sp / medium — fits 3-col tiles without wrapping
        // ("Occasions" no longer breaks at narrow viewports).
        label.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11);
        label.setTypeface(null, Typeface.BOLD);
        label.setSingleLine(true);
        label.setEllipsize(android.text.TextUtils.TruncateAt.END);
        label.setTextColor(ContextCompat.getColor(ctx, R.color.text_primary));
        LinearLayout.LayoutParams llp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT,
                ViewGroup.LayoutParams.WRAP_CONTENT);
        llp.topMargin = Ui.dp(ctx, 12);
        tile.addView(label, llp);
        return tile;
    }

    /** One Finance card: 2-col weighted column, min 96dp, 40dp pastel icon
     *  circle, 14sp title + 11sp subtitle (Stitch "Finance" cards). */
    private View financeCard(Context ctx, String key) {
        int iconRes;
        int circleRes;
        int iconTint;
        String sub;
        if ("budget".equals(key)) {
            iconRes = R.drawable.ic_rupee;
            circleRes = R.drawable.stitch_circle_lavender;
            iconTint = R.color.action;
            sub = "Monthly plan";
        } else {
            iconRes = R.drawable.stitch_basket;
            circleRes = R.drawable.stitch_circle_sand;
            iconTint = R.color.warning;
            sub = "Price tracker";
        }

        LinearLayout card = new LinearLayout(ctx);
        card.setOrientation(LinearLayout.HORIZONTAL);
        card.setGravity(Gravity.CENTER_VERTICAL);
        card.setBackground(ContextCompat.getDrawable(ctx, R.drawable.chip_glass));
        card.setMinimumHeight(Ui.dp(ctx, 96));
        card.setPadding(Ui.dp(ctx, 14), Ui.dp(ctx, 12), Ui.dp(ctx, 14), Ui.dp(ctx, 12));
        LinearLayout.LayoutParams cp = new LinearLayout.LayoutParams(0,
                ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        cp.leftMargin = Ui.dp(ctx, 4);
        cp.rightMargin = Ui.dp(ctx, 4);
        card.setLayoutParams(cp);
        card.setOnClickListener(v -> go(key));

        FrameLayout disc = new FrameLayout(ctx);
        disc.setBackground(ContextCompat.getDrawable(ctx, circleRes));
        int discSize = Ui.dp(ctx, 40);
        disc.addView(iconView(ctx, iconRes, Ui.dp(ctx, 22), iconTint),
                new FrameLayout.LayoutParams(discSize, discSize, Gravity.CENTER));
        card.addView(disc, new LinearLayout.LayoutParams(discSize, discSize));

        LinearLayout text = new LinearLayout(ctx);
        text.setOrientation(LinearLayout.VERTICAL);
        LinearLayout.LayoutParams tlp = new LinearLayout.LayoutParams(0,
                ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        tlp.leftMargin = Ui.dp(ctx, 12);
        card.addView(text, tlp);

        TextView title = new TextView(ctx);
        title.setText(dockLabel(ctx, key));
        title.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14);
        title.setTextColor(ContextCompat.getColor(ctx, R.color.text_primary));
        text.addView(title);

        TextView subtitle = new TextView(ctx);
        subtitle.setText(sub);
        subtitle.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11);
        subtitle.setTextColor(ContextCompat.getColor(ctx, R.color.text_secondary));
        text.addView(subtitle);
        return card;
    }

    private ImageView iconView(Context ctx, int iconRes, int size, int tintRes) {
        ImageView iv = new ImageView(ctx);
        iv.setImageResource(iconRes);
        if (tintRes >= 0) {
            iv.setColorFilter(ContextCompat.getColor(ctx, tintRes));
        }
        iv.setLayoutParams(new FrameLayout.LayoutParams(size, size, Gravity.CENTER));
        return iv;
    }

    private String[] groupTitles() {
        return new String[]{"Productivity"};
    }

    private View groupHeading(Context ctx, String title) {
        TextView tv = new TextView(ctx);
        tv.setText(title);
        // Spec P1: group headings use Text.Agami.GroupHeading (13sp/600).
        tv.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13);
        tv.setTypeface(null, Typeface.BOLD);
        tv.setTextColor(ContextCompat.getColor(ctx, R.color.text_secondary));
        tv.setPadding(0, 0, 0, Ui.dp(ctx, 6));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT,
                ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.topMargin = Ui.dp(ctx, 20);
        lp.leftMargin = Ui.dp(ctx, 4);
        tv.setLayoutParams(lp);
        return tv;
    }

    private View groupCard(Context ctx, List<String> keys) {
        LinearLayout card = new LinearLayout(ctx);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setBackground(
                ContextCompat.getDrawable(ctx, R.drawable.glass_card));
        // glass_card's drawable inset pads the content; add a little vertical
        // breathing room. Rows are separated by a subtle 1dp hairline.
        card.setPadding(0, Ui.dp(ctx, 4), 0, Ui.dp(ctx, 4));

        for (int i = 0; i < keys.size(); i++) {
            final String key = keys.get(i);
            if (i > 0) {
                card.addView(divider(ctx));
            }
            card.addView(moduleRow(ctx, key, dockLabel(ctx, key),
                    dockIcon(key), v -> go(key)));
        }
        return card;
    }

    /** 1dp Stitch divider (d_divider) between rows inside a glass card. */
    private static View divider(Context ctx) {
        View line = new View(ctx);
        line.setBackground(ContextCompat.getDrawable(ctx, R.drawable.d_divider));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, Ui.dp(ctx, 1));
        line.setLayoutParams(lp);
        return line;
    }

    /** 52dp module row — 20dp action-tinted icon, 14sp label, 16dp chevron. */
    private View moduleRow(Context ctx, String key, String label, int iconRes,
                           View.OnClickListener onClick) {
        LinearLayout row = new LinearLayout(ctx);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(Ui.dp(ctx, 14), 0, Ui.dp(ctx, 14), 0);
        LinearLayout.LayoutParams rowLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, Ui.dp(ctx, 52));
        row.setLayoutParams(rowLp);
        row.setOnClickListener(onClick);

        ImageView icon = new ImageView(ctx);
        icon.setImageResource(iconRes);
        icon.setColorFilter(ContextCompat.getColor(ctx, R.color.action));
        LinearLayout.LayoutParams ilp = new LinearLayout.LayoutParams(
                Ui.dp(ctx, 20), Ui.dp(ctx, 20));
        row.addView(icon, ilp);

        TextView labelView = new TextView(ctx);
        labelView.setText(label);
        labelView.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14);
        labelView.setTextColor(ContextCompat.getColor(ctx, R.color.text_primary));
        LinearLayout.LayoutParams tlp = new LinearLayout.LayoutParams(
                0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        tlp.leftMargin = Ui.dp(ctx, 12);
        row.addView(labelView, tlp);

        ImageView chevron = new ImageView(ctx);
        chevron.setImageResource(R.drawable.ic_chevron_right);
        chevron.setColorFilter(ContextCompat.getColor(ctx, R.color.text_secondary));
        chevron.setContentDescription("Open module");
        LinearLayout.LayoutParams clp = new LinearLayout.LayoutParams(
                Ui.dp(ctx, 16), Ui.dp(ctx, 16));
        clp.leftMargin = Ui.dp(ctx, 8);
        row.addView(chevron, clp);
        return row;
    }

    private View allInDockCard(Context ctx) {
        LinearLayout card = new LinearLayout(ctx);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setBackground(
                ContextCompat.getDrawable(ctx, R.drawable.glass_card));
        card.setPadding(Ui.dp(ctx, 16), Ui.dp(ctx, 14),
                Ui.dp(ctx, 16), Ui.dp(ctx, 14));

        TextView msg = new TextView(ctx);
        msg.setText("All enabled modules are in your dock.");
        msg.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14);
        msg.setTextColor(ContextCompat.getColor(ctx, R.color.text_secondary));
        card.addView(msg);

        TextView btn = new TextView(ctx);
        btn.setText("Edit Bottom Dock");
        btn.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14);
        btn.setTypeface(null, Typeface.BOLD);
        btn.setTextColor(ContextCompat.getColor(ctx, R.color.action));
        btn.setPadding(0, Ui.dp(ctx, 10), 0, 0);
        btn.setOnClickListener(v -> showEditDockSheet(ctx, settings(),
                () -> {
                    host().refreshDock();
                    rebuildAll(getView());
                }));
        card.addView(btn);
        return card;
    }

    /** Application row: 52dp, 20dp action-tinted icon, 14sp label,
     *  chevron — used inside the more_application_rows glass card. */
    private View appRow(View root, String label, int icon,
                       View.OnClickListener onClick) {
        Context ctx = root.getContext();
        LinearLayout row = new LinearLayout(ctx);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(Ui.dp(ctx, 16), 0, Ui.dp(ctx, 16), 0);
        row.setMinimumHeight(Ui.dp(ctx, 52));
        row.setOnClickListener(onClick);

        ImageView iconView = new ImageView(ctx);
        iconView.setImageResource(icon);
        iconView.setColorFilter(ContextCompat.getColor(ctx, R.color.action));
        LinearLayout.LayoutParams ilp = new LinearLayout.LayoutParams(
                Ui.dp(ctx, 20), Ui.dp(ctx, 20));
        row.addView(iconView, ilp);

        TextView tv = new TextView(ctx);
        tv.setText(label);
        tv.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14);
        tv.setTextColor(ContextCompat.getColor(ctx, R.color.text_primary));
        tv.setPadding(Ui.dp(ctx, 12), 0, 0, 0);
        LinearLayout.LayoutParams tlp = new LinearLayout.LayoutParams(
                0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        row.addView(tv, tlp);

        ImageView chevron = new ImageView(ctx);
        chevron.setImageResource(R.drawable.ic_chevron_right);
        chevron.setColorFilter(ContextCompat.getColor(ctx, R.color.text_secondary));
        chevron.setContentDescription("Open " + label);
        LinearLayout.LayoutParams clp = new LinearLayout.LayoutParams(
                Ui.dp(ctx, 16), Ui.dp(ctx, 16));
        clp.leftMargin = Ui.dp(ctx, 8);
        row.addView(chevron, clp);
        return row;
    }

    // ------------------------------------------------------------------
    // Dock editor (shared with Settings)
    // ------------------------------------------------------------------

    /**
     * Open the bottom-dock editor (Stitch "Edit Dock"): a live 6-slot dock
     * preview over a two-grid "In your dock / Available to add" chooser.
     * Home and More stay fixed; the 4 middle slots are the selectable
     * modules. On save the selection is persisted and {@code onSaved} runs
     * (typically {@code host().refreshDock()}).
     */
    public static void showEditDockSheet(Context ctx, AppSettings settings,
                                         final Runnable onSaved) {
        View v = LayoutInflater.from(ctx).inflate(R.layout.sheet_edit_dock, null);
        final BottomSheetDialog dialog = new BottomSheetDialog(ctx);
        dialog.setContentView(v);

        final LinearLayout preview = v.findViewById(R.id.dock_preview);
        final TextView slotCounter = v.findViewById(R.id.dock_slot_counter);
        final TextView statusMsg = v.findViewById(R.id.dock_status_msg);
        final TextView inDockCount = v.findViewById(R.id.in_dock_count);
        final LinearLayout inDockGrid = v.findViewById(R.id.in_dock_grid);
        final TextView availableCount = v.findViewById(R.id.available_count);
        final LinearLayout availableGrid = v.findViewById(R.id.available_grid);
        final MaterialButton save = v.findViewById(R.id.dock_save);
        final MaterialButton cancel = v.findViewById(R.id.dock_cancel);
        final MaterialButton reset = v.findViewById(R.id.dock_reset);
        v.findViewById(R.id.dock_close).setOnClickListener(vv -> dialog.dismiss());

        final String[] keys = AppSettings.MODULE_KEYS;
        // Live ordered selection; new picks append (the mock's behaviour).
        final List<String> selection = new ArrayList<>(settings.dockSlots());
        // The re-render runnable is held in a 1-slot array so the add/remove
        // handlers below can invoke it without a forward local reference.
        final Runnable[] rerender = new Runnable[1];
        final java.util.function.Consumer<String> removeKey = k -> {
            selection.remove(k);
            setStatus(statusMsg, "Removed " + dockLabel(ctx, k)
                    + ". Tap a + item below to add it.", R.color.text_secondary);
            rerender[0].run();
        };
        final java.util.function.Consumer<String> addKey = k -> {
            if (selection.size() >= DOCK_SLOT_COUNT) {
                setStatus(statusMsg, "Dock is full (" + DOCK_SLOT_COUNT
                        + " max). Tap − on an item to remove one first.",
                        R.color.secondary);
                return;
            }
            selection.add(k);
            setStatus(statusMsg, "Added " + dockLabel(ctx, k)
                    + " to your dock.", R.color.action);
            rerender[0].run();
        };
        rerender[0] = () -> {
            renderDockPreview(ctx, preview, selection, removeKey);
            renderDockGrids(ctx, inDockGrid, availableGrid, keys, selection,
                    removeKey, addKey);
            slotCounter.setText((2 + selection.size()) + " / 6 slots");
            inDockCount.setText(selection.size() + " active");
            availableCount.setText((keys.length - selection.size()) + " ready");
        };

        cancel.setOnClickListener(vv -> dialog.dismiss());

        reset.setOnClickListener(vv -> {
            selection.clear();
            selection.addAll(DEFAULT_DOCK);
            setStatus(statusMsg, "Reset to default shortcuts.", R.color.action);
            rerender[0].run();
        });

        save.setOnClickListener(vv -> {
            if (selection.size() != DOCK_SLOT_COUNT) {
                Toast.makeText(ctx,
                        "Select exactly 4 modules to save",
                        Toast.LENGTH_SHORT).show();
                return;
            }
            settings.setDockSlots(new ArrayList<>(selection));
            dialog.dismiss();
            if (onSaved != null) {
                onSaved.run();
            }
        });

        rerender[0].run();
        dialog.show();
    }

    /** Set the status line's text + color (the mock tints it contextually). */
    private static void setStatus(TextView status, String text, int colorRes) {
        status.setText(text);
        status.setTextColor(ContextCompat.getColor(status.getContext(), colorRes));
    }

    /** Live 6-slot preview: fixed Home + module slots (− to remove) + fixed More. */
    private static void renderDockPreview(Context ctx, LinearLayout preview,
                                          List<String> selection,
                                          java.util.function.Consumer<String> onRemove) {
        preview.removeAllViews();
        preview.addView(dockPreviewSlot(ctx, "Home", R.drawable.nav_home,
                ContextCompat.getColor(ctx, R.color.action), null, null));
        for (int i = 0; i < DOCK_SLOT_COUNT; i++) {
            if (i < selection.size()) {
                preview.addView(dockPreviewSlot(ctx, dockLabel(ctx, selection.get(i)),
                        dockIconFor(selection.get(i)),
                        ContextCompat.getColor(ctx, R.color.text_primary),
                        selection.get(i), onRemove));
            } else {
                preview.addView(dockPreviewSlot(ctx, "Empty", R.drawable.ic_add,
                        ContextCompat.getColor(ctx, R.color.text_secondary),
                        null, null));
            }
        }
        preview.addView(dockPreviewSlot(ctx, "More", R.drawable.nav_more,
                ContextCompat.getColor(ctx, R.color.text_secondary), null, null));
    }

    /** One 52dp preview slot; a non-null {@code remKey} adds the − badge. */
    private static View dockPreviewSlot(Context ctx, String label, int icon, int tint,
                                        String remKey,
                                        java.util.function.Consumer<String> onRemove) {
        LinearLayout core = new LinearLayout(ctx);
        core.setOrientation(LinearLayout.VERTICAL);
        core.setGravity(Gravity.CENTER);
        core.setPadding(Ui.dp(ctx, 4), Ui.dp(ctx, 6), Ui.dp(ctx, 4), Ui.dp(ctx, 6));

        ImageView iv = new ImageView(ctx);
        iv.setImageResource(icon);
        iv.setColorFilter(tint);
        core.addView(iv, new LinearLayout.LayoutParams(Ui.dp(ctx, 18), Ui.dp(ctx, 18)));

        TextView tv = new TextView(ctx);
        tv.setText(label);
        tv.setTextSize(10);
        tv.setSingleLine();
        tv.setTextColor(tint);
        core.addView(tv, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        if (remKey == null) {
            core.setLayoutParams(new LinearLayout.LayoutParams(
                    Ui.dp(ctx, 52), ViewGroup.LayoutParams.WRAP_CONTENT));
            return core;
        }

        FrameLayout wrap = new FrameLayout(ctx);
        wrap.setLayoutParams(new LinearLayout.LayoutParams(
                Ui.dp(ctx, 52), ViewGroup.LayoutParams.WRAP_CONTENT));
        wrap.addView(core, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        TextView badge = new TextView(ctx);
        badge.setText("−");
        badge.setTextSize(10);
        badge.setTypeface(null, android.graphics.Typeface.BOLD);
        badge.setGravity(Gravity.CENTER);
        badge.setTextColor(ContextCompat.getColor(ctx, R.color.on_action));
        android.graphics.drawable.GradientDrawable bbg =
                new android.graphics.drawable.GradientDrawable();
        bbg.setShape(android.graphics.drawable.GradientDrawable.OVAL);
        bbg.setColor(ContextCompat.getColor(ctx, R.color.secondary));
        badge.setBackground(bbg);
        FrameLayout.LayoutParams blp =
                new FrameLayout.LayoutParams(Ui.dp(ctx, 14), Ui.dp(ctx, 14));
        blp.gravity = Gravity.TOP | Gravity.END;
        wrap.addView(badge, blp);

        wrap.setOnClickListener(x -> onRemove.accept(remKey));
        return wrap;
    }

    /** "In your dock" (tap to remove) + "Available to add" (tap to add). */
    private static void renderDockGrids(Context ctx, LinearLayout inDock,
                                        LinearLayout available, String[] keys,
                                        List<String> selection,
                                        java.util.function.Consumer<String> onRemove,
                                        java.util.function.Consumer<String> onAdd) {
        inDock.removeAllViews();
        available.removeAllViews();
        if (selection.isEmpty()) {
            inDock.addView(dockEmptyNote(ctx, "No shortcuts pinned. Tap + below to add."));
        }
        addDockCards(ctx, inDock, new ArrayList<>(selection), false, onRemove);
        List<String> avail = new ArrayList<>();
        for (String k : keys) {
            if (!selection.contains(k)) {
                avail.add(k);
            }
        }
        addDockCards(ctx, available, avail, true, onAdd);
    }

    /** Pair cards into 2-up rows (the mock's grid-cols-2). */
    private static void addDockCards(Context ctx, LinearLayout container,
                                     List<String> keys, boolean addMode,
                                     java.util.function.Consumer<String> onPick) {
        int i = 0;
        while (i < keys.size()) {
            LinearLayout row = new LinearLayout(ctx);
            row.setOrientation(LinearLayout.HORIZONTAL);
            LinearLayout.LayoutParams rowLp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            if (i > 0) {
                rowLp.topMargin = Ui.dp(ctx, 4);
            }
            container.addView(row, rowLp);
            boolean single = keys.size() - i == 1;
            for (int j = i; j < Math.min(i + 2, keys.size()); j++) {
                View card = dockGridCard(ctx, keys.get(j), addMode, onPick);
                LinearLayout.LayoutParams lp =
                        (LinearLayout.LayoutParams) card.getLayoutParams();
                if (!single) {
                    lp.rightMargin = Ui.dp(ctx, 4);
                }
                row.addView(card, lp);
            }
            i += 2;
        }
    }

    /** One glass grid card: icon + label + a tinted circular +/− control. */
    private static View dockGridCard(Context ctx, String key, boolean addMode,
                                     java.util.function.Consumer<String> onPick) {
        LinearLayout card = new LinearLayout(ctx);
        card.setOrientation(LinearLayout.HORIZONTAL);
        card.setGravity(Gravity.CENTER_VERTICAL);
        card.setBackground(ContextCompat.getDrawable(ctx, R.drawable.chip_glass));
        card.setPadding(Ui.dp(ctx, 12), Ui.dp(ctx, 10), Ui.dp(ctx, 12), Ui.dp(ctx, 10));
        card.setLayoutParams(new LinearLayout.LayoutParams(
                0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        ImageView iv = new ImageView(ctx);
        iv.setImageResource(dockIconFor(key));
        int iconTintRes = addMode ? R.color.text_secondary : R.color.action;
        iv.setColorFilter(ContextCompat.getColor(ctx, iconTintRes));
        card.addView(iv, new LinearLayout.LayoutParams(Ui.dp(ctx, 20), Ui.dp(ctx, 20)));

        TextView tv = new TextView(ctx);
        tv.setText(dockLabel(ctx, key));
        tv.setTextSize(13);
        tv.setSingleLine();
        tv.setEllipsize(android.text.TextUtils.TruncateAt.END);
        tv.setTextColor(ContextCompat.getColor(ctx, R.color.text_primary));
        LinearLayout.LayoutParams tvlp = new LinearLayout.LayoutParams(
                0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        tvlp.leftMargin = Ui.dp(ctx, 8);
        card.addView(tv, tvlp);

        FrameLayout circle = new FrameLayout(ctx);
        android.graphics.drawable.GradientDrawable disc =
                new android.graphics.drawable.GradientDrawable();
        disc.setShape(android.graphics.drawable.GradientDrawable.OVAL);
        int c = ContextCompat.getColor(ctx, iconTintRes);
        disc.setColor(android.graphics.Color.argb(0x26,
                android.graphics.Color.red(c), android.graphics.Color.green(c),
                android.graphics.Color.blue(c)));
        circle.setBackground(disc);
        ImageView ci = new ImageView(ctx);
        ci.setImageResource(addMode ? R.drawable.ic_add : R.drawable.stitch_minus);
        ci.setColorFilter(ContextCompat.getColor(ctx, iconTintRes));
        FrameLayout.LayoutParams cilp =
                new FrameLayout.LayoutParams(Ui.dp(ctx, 12), Ui.dp(ctx, 12));
        cilp.gravity = Gravity.CENTER;
        circle.addView(ci, cilp);
        card.addView(circle, new LinearLayout.LayoutParams(Ui.dp(ctx, 24), Ui.dp(ctx, 24)));

        card.setOnClickListener(x -> onPick.accept(key));
        return card;
    }

    private static View dockEmptyNote(Context ctx, String text) {
        TextView t = new TextView(ctx);
        t.setText(text);
        t.setTextSize(13);
        t.setGravity(Gravity.CENTER);
        t.setTextColor(ContextCompat.getColor(ctx, R.color.text_secondary));
        t.setBackground(ContextCompat.getDrawable(ctx, R.drawable.chip_glass));
        t.setPadding(Ui.dp(ctx, 12), Ui.dp(ctx, 12), Ui.dp(ctx, 12), Ui.dp(ctx, 12));
        t.setLayoutParams(new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        return t;
    }

    /** Static icon resolver for the dock editor (shared module keys). */
    private static int dockIconFor(String key) {
        switch (key) {
            case "notes": return R.drawable.nav_notes;
            case "planner": return R.drawable.nav_planner;
            case "focus": return R.drawable.nav_focus;
            case "budget": return R.drawable.nav_budget;
            case "grocery": return R.drawable.nav_grocery;
            case "routines": return R.drawable.nav_routines;
            case "occasions": return R.drawable.nav_occasions;
            case "calendar": return R.drawable.nav_calendar;
            default: return R.drawable.nav_more;
        }
    }

    // ------------------------------------------------------------------

    /** Display label for a module key; shared with the Settings page. */
    public static String dockLabelPublic(Context ctx, String key) {
        return dockLabel(ctx, key);
    }

    private static String dockLabel(Context ctx, String key) {
        switch (key) {
            case "notes": return ctx.getString(R.string.nav_notes);
            case "planner": return ctx.getString(R.string.nav_planner);
            case "focus": return ctx.getString(R.string.nav_focus);
            case "budget": return ctx.getString(R.string.nav_budget);
            case "grocery": return ctx.getString(R.string.nav_grocery);
            case "routines": return ctx.getString(R.string.nav_routines);
            case "occasions": return ctx.getString(R.string.nav_occasions);
            case "calendar": return ctx.getString(R.string.nav_calendar);
            default: return key;
        }
    }

    private int dockIcon(String key) {
        switch (key) {
            case "notes": return R.drawable.nav_notes;
            case "planner": return R.drawable.nav_planner;
            case "focus": return R.drawable.nav_focus;
            case "budget": return R.drawable.nav_budget;
            case "grocery": return R.drawable.nav_grocery;
            case "routines": return R.drawable.nav_routines;
            case "occasions": return R.drawable.nav_occasions;
            case "calendar": return R.drawable.nav_calendar;
            default: return R.drawable.nav_more;
        }
    }
}
