package com.agami.dailyplanner.ui.kit;

import android.content.Context;
import android.graphics.Typeface;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import androidx.annotation.LayoutRes;
import androidx.annotation.StringRes;
import androidx.core.content.ContextCompat;

import com.agami.dailyplanner.AgamiApp;
import com.agami.dailyplanner.R;

/**
 * Reusable glass UI builders: a consistent page header, compact empty state,
 * and a scrollable page scaffold with correct bottom inset so content never
 * hides behind the dock.
 */
public final class Ui {

    private Ui() {
    }

    /**
     * Wrap {@code content} in a scroll view with 16dp horizontal padding and a
     * bottom inset that tracks the floating dock (sp_bottom_clearance), so
     * content clears it with no large dead gap.
     */
    public static View pageScaffold(Context context, View content) {
        ScrollView scroll = new ScrollView(context);
        scroll.setFillViewport(true);
        scroll.setClipToPadding(false);
        int h = dp(context, 16);
        int clearance = context.getResources().getDimensionPixelSize(R.dimen.sp_bottom_clearance);
        scroll.setPadding(h, dp(context, 12), h, clearance);
        scroll.addView(content, new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.WRAP_CONTENT));
        return scroll;
    }

    /** A consistent page header: large bold title plus optional action icons. */
    public static View header(Context context, @StringRes int title, View... actions) {
        LinearLayout h = new LinearLayout(context);
        h.setOrientation(LinearLayout.HORIZONTAL);
        h.setGravity(Gravity.CENTER_VERTICAL);
        h.setPadding(0, dp(context, 4), 0, dp(context, 12));

        TextView tv = new TextView(context);
        tv.setText(context.getString(title));
        // Stitch headline-lg-mobile: 22sp semibold page title.
        tv.setTextSize(TypedValue.COMPLEX_UNIT_SP, 22);
        tv.setTextColor(ContextCompat.getColor(context, R.color.text_primary));
        tv.setTypeface(null, Typeface.BOLD);
        LinearLayout.LayoutParams tlp = new LinearLayout.LayoutParams(
                0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        h.addView(tv, tlp);

        for (View a : actions) {
            if (a == null) {
                continue;
            }
            h.addView(a, new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        }
        return h;
    }

    /** Compact, non-oversized empty-state card. */
    public static View emptyState(Context context, @StringRes int messageRes, String actionLabel,
                                 View.OnClickListener onAction) {
        AppCompat app = appCompat(context);
        FrameLayout card = app.root();
        LinearLayout col = new LinearLayout(context);
        col.setOrientation(LinearLayout.VERTICAL);
        col.setPadding(dp(context, 16), dp(context, 16), dp(context, 16), dp(context, 16));

        TextView msg = new TextView(context);
        msg.setText(context.getString(messageRes));
        msg.setTextColor(ContextCompat.getColor(context, R.color.text_secondary));
        msg.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13);
        col.addView(msg);

        if (actionLabel != null && onAction != null) {
            TextView btn = new TextView(context);
            btn.setText(actionLabel);
            btn.setTextColor(ContextCompat.getColor(context, R.color.action));
            btn.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13);
            btn.setTypeface(null, Typeface.BOLD);
            btn.setPadding(dp(context, 8), dp(context, 8), dp(context, 8), dp(context, 8));
            LinearLayout.LayoutParams blp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            blp.topMargin = dp(context, 12);
            btn.setOnClickListener(onAction);
            col.addView(btn, blp);
        }

        card.addView(col);
        return card;
    }

    /** Inflate a layout with the shared glass background. */
    public static View inflate(Context context, @LayoutRes int layout) {
        return LayoutInflater.from(context).inflate(layout, null);
    }

    public static int dp(Context context, int value) {
        return (int) (value * context.getResources().getDisplayMetrics().density);
    }

    /** Root glass card for the current theme. */
    public static View glassCard(Context context) {
        View v = new FrameLayout(context);
        v.setBackground(ContextCompat.getDrawable(context, R.drawable.glass_card));
        return v;
    }

    private static AppCompat appCompat(Context context) {
        return new AppCompat(context);
    }

    /** Small helper to build a themed glass FrameLayout. */
    private static final class AppCompat {
        private final FrameLayout root;

        AppCompat(Context context) {
            root = new FrameLayout(context);
            root.setBackground(ContextCompat.getDrawable(context, R.drawable.glass_card));
            root.setPadding(dp(context, 12), dp(context, 12), dp(context, 12), dp(context, 12));
        }

        FrameLayout root() {
            return root;
        }

        private int dp(Context c, int v) {
            return (int) (v * c.getResources().getDisplayMetrics().density);
        }
    }
}
