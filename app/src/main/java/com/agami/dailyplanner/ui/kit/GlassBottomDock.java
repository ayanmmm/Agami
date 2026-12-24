package com.agami.dailyplanner.ui.kit;

import android.animation.Animator;
import android.animation.AnimatorListenerAdapter;
import android.animation.ValueAnimator;
import android.content.Context;
import android.graphics.Color;
import android.graphics.Typeface;
import android.content.res.ColorStateList;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.RippleDrawable;
import android.os.Build;
import android.provider.Settings;
import android.util.AttributeSet;
import android.view.Gravity;
import android.view.LayoutInflater;
import android.view.View;
import android.view.animation.AccelerateDecelerateInterpolator;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.DrawableRes;
import androidx.core.content.ContextCompat;

import com.agami.dailyplanner.AgamiApp;
import com.agami.dailyplanner.R;

/**
 * Floating frosted-glass pill dock. The bar is a translucent {@code dock_pill}
 * capsule; the selected destination is a single inset {@code dock_tab} capsule
 * that glides over the row of slots (an overlay in the FrameLayout track, never
 * part of the weighted row, so selection never shifts the layout).
 *
 * Supports 5-6 items. Honors reduced-motion (app setting or the system
 * "no animations" switch) by snapping to final values instead of animating.
 */
public class GlassBottomDock extends LinearLayout {

    public interface Listener {
        void onItemTapped(String key);
    }

    /** One dock destination. */
    public static class DockItem {
        public final String key;
        public final String label;
        @DrawableRes public final int icon;

        public DockItem(String key, String label, @DrawableRes int icon) {
            this.key = key;
            this.label = label;
            this.icon = icon;
        }
    }

    private final FrameLayout track;
    private final LinearLayout row;
    private final View capsule;
    private final int tabInset;
    private final int tabInsetHalf;

    private Listener listener;
    private DockItem[] items;
    private String selectedKey = "home";

    /** Whether a select() has ever completed its first application. */
    private boolean initialized = false;

    /** Currently-applied capsule geometry (left margin + width, in px). */
    private int capLeft = 0;
    private int capWidth = 0;

    private ValueAnimator activeAnimator;

    public GlassBottomDock(Context context, AttributeSet attrs) {
        super(context, attrs);
        setOrientation(HORIZONTAL);
        // The translucent gradient stays as the universal fallback (never removed).
        setBackground(ContextCompat.getDrawable(context, R.drawable.dock_pill));
        final int padH = dimen(R.dimen.dock_pad_h);
        final int padV = dimen(R.dimen.dock_pad_v);
        setPadding(padH, padV, padH, padV);
        setElevation(dp(6));
        tabInset = dimen(R.dimen.dock_tab_inset);
        tabInsetHalf = tabInset / 2;

        // Real per-view background blur has no public API before API 36, so the
        // translucent dock_pill gradient above is the universal glass fallback.

        // Track overlays the weighted row with the single active capsule so a
        // selection never changes the row layout.
        track = new FrameLayout(context);
        addView(track, new FrameLayout.LayoutParams(
                LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT));

        capsule = new View(context);
        FrameLayout.LayoutParams capLp = new FrameLayout.LayoutParams(
                LayoutParams.WRAP_CONTENT, dimen(R.dimen.dock_tab_height));
        capLp.gravity = Gravity.CENTER_VERTICAL;
        capLp.leftMargin = 0;
        capLp.rightMargin = 0;
        capLp.topMargin = 0;
        capLp.bottomMargin = 0;
        capsule.setLayoutParams(capLp);
        capsule.setBackground(ContextCompat.getDrawable(context, R.drawable.dock_tab));
        capsule.setVisibility(View.GONE);
        track.addView(capsule);

        row = new LinearLayout(context);
        row.setOrientation(LinearLayout.HORIZONTAL);
        // weightSum is set in build() to the actual item count.
        track.addView(row, new FrameLayout.LayoutParams(
                LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT));

        // Force the height to the spec's bar height while keeping MATCH_PARENT
        // width. (Enforced in onMeasure too, in case the parent layout params
        // come from XML.)
        if (getLayoutParams() == null) {
            setLayoutParams(new LayoutParams(LayoutParams.MATCH_PARENT, dimen(R.dimen.dock_bar_height)));
        }
    }

    @Override
    protected void onMeasure(int widthMeasureSpec, int heightMeasureSpec) {
        super.onMeasure(widthMeasureSpec, heightMeasureSpec);
        setMeasuredDimension(getMeasuredWidth(), dimen(R.dimen.dock_bar_height));
    }

    /** Build the dock slots (supports 5-6 items; weightSum is dynamic). */
    public void build(DockItem... dockItems) {
        this.items = dockItems;
        row.removeAllViews();
        row.setWeightSum(dockItems.length);
        capLeft = 0;
        capWidth = 0;
        if (activeAnimator != null) {
            activeAnimator.cancel();
            activeAnimator = null;
        }
        for (DockItem item : dockItems) {
            row.addView(createItemView(item));
        }
        initialized = false;
        if (dockItems.length > 0) {
            select(dockItems[0].key);
        }
    }

    private View createItemView(DockItem item) {
        View v = LayoutInflater.from(getContext()).inflate(R.layout.nav_dock_item, row, false);
        v.setTag(R.id.dock_item_tag, item);
        v.setOnClickListener(x -> {
            if (listener != null && !item.key.equals(selectedKey)) {
                listener.onItemTapped(item.key);
            }
        });

        ImageView icon = v.findViewById(R.id.dock_icon);
        TextView label = v.findViewById(R.id.dock_label);
        icon.setImageResource(item.icon);
        icon.setColorFilter(ContextCompat.getColor(getContext(), R.color.dock_icon_inactive));
        label.setText(item.label);
        label.setTextColor(ContextCompat.getColor(getContext(), R.color.dock_icon_inactive));

        // Ripple touch feedback: transparent rounded-rect content, theme-aware
        // ripple color.
        GradientDrawable content = new GradientDrawable();
        content.setCornerRadius(dp(16));
        content.setColor(Color.TRANSPARENT);
        RippleDrawable ripple = new RippleDrawable(
                ColorStateList.valueOf(ContextCompat.getColor(getContext(), R.color.dock_ripple)),
                content, content);
        v.setBackground(ripple);

        // 0dp wide, weight 1, full slot height — the row's weightSum splits the
        // width equally regardless of item count.
        v.setLayoutParams(new LinearLayout.LayoutParams(
                0, LayoutParams.MATCH_PARENT, 1f));
        return v;
    }

    /**
     * Highlight the active destination. The capsule glides to the target slot
     * while the affected icon + label colors blend, all over 220ms with an
     * ease-in-out curve. Snaps instantly on the first show or under reduced
     * motion. Unknown keys (e.g. "settings") hide the capsule and de-tint all.
     */
    public void select(String key) {
        if (initialized && key.equals(selectedKey)) {
            return;
        }
        final boolean firstShow = !initialized;
        final String prevKey = selectedKey;
        this.selectedKey = key;
        initialized = true;

        int activeColor = ContextCompat.getColor(getContext(), R.color.dock_icon_active);
        int inactiveColor = ContextCompat.getColor(getContext(), R.color.dock_icon_inactive);
        final int target = indexOfKey(key);

        applyWeights(key);

        final boolean animate = !firstShow && !reducedMotion();
        // Geometry must be computed after layout (slot widths are unknown until
        // the first frame), so defer to the next choreographer pass.
        track.post(() -> applySelectionNow(target, prevKey, key,
                activeColor, inactiveColor, animate));
    }

    private void applySelectionNow(final int target, final String prevKey, final String key,
                                   final int activeColor, final int inactiveColor,
                                   final boolean animate) {
        // A later select() (or rebuild) superseded this posted pass.
        if (!key.equals(selectedKey) || target >= row.getChildCount()) {
            return;
        }
        if (target >= 0 && row.getChildAt(target).getWidth() == 0) {
            // Not laid out yet (first select fires during build, before the
            // first frame). Re-run after layout so slot metrics are valid.
            track.post(() -> applySelectionNow(target, prevKey, key,
                    activeColor, inactiveColor, animate));
            return;
        }

        final int newIdx = target;
        final int prevIdx = indexOfKey(prevKey);
        final boolean wasShown = capsule.getVisibility() == View.VISIBLE;

        if (target < 0) {
            // No dock slot matches this key (e.g. "settings" opened from a
            // fragment): de-tint every slot and hide the capsule.
            if (animate && wasShown) {
                animateSelection(capLeft, capWidth, capLeft, capWidth,
                        newIdx, prevIdx, activeColor, inactiveColor, false);
            } else {
                applyColorsAt(newIdx, prevIdx, 1f, activeColor, inactiveColor);
            }
            setCapsule(capLeft, capWidth, false);
            return;
        }

        View slot = row.getChildAt(target);
        final int toLeft = row.getLeft() + slot.getLeft() + tabInsetHalf;
        final int toWidth = Math.max(slot.getWidth() - tabInset, 1); // never to 0
        final int fromLeft = wasShown ? capLeft : toLeft;
        final int fromWidth = wasShown ? capWidth : toWidth;

        if (animate && wasShown) {
            // Gliding capsule: start from current geometry, slide + blend.
            applyCapsuleParams(fromLeft, fromWidth);
            capsule.setVisibility(View.VISIBLE);
            animateSelection(fromLeft, fromWidth, toLeft, toWidth,
                    newIdx, prevIdx, activeColor, inactiveColor, true);
        } else if (animate) {
            // First time this slot is visible (came from an unknown key): jump
            // to it, then just color-blend.
            setCapsule(toLeft, toWidth, true);
            animateSelection(toLeft, toWidth, toLeft, toWidth,
                    newIdx, prevIdx, activeColor, inactiveColor, false);
        } else {
            // Instant (first show or reduced motion).
            setCapsule(toLeft, toWidth, true);
            applyColorsAt(newIdx, prevIdx, 1f, activeColor, inactiveColor);
        }
    }

    /** Drive capsule geometry and slot colors off a single 220ms ease-in-out. */
    private void animateSelection(final int fromLeft, final int fromWidth,
                                  final int toLeft, final int toWidth,
                                  final int newIdx, final int prevIdx,
                                  final int activeColor, final int inactiveColor,
                                  final boolean slide) {
        if (activeAnimator != null) {
            activeAnimator.cancel();
        }
        final AccelerateDecelerateInterpolator interp = new AccelerateDecelerateInterpolator();
        activeAnimator = ValueAnimator.ofFloat(0f, 1f);
        activeAnimator.setDuration(220L);
        activeAnimator.setInterpolator(interp);
        activeAnimator.addUpdateListener(a -> {
            float e = interp.getInterpolation(a.getAnimatedFraction());
            applyColorsAt(newIdx, prevIdx, e, activeColor, inactiveColor);
            if (slide) {
                int left = Math.round(fromLeft + (toLeft - fromLeft) * e);
                int width = Math.round(fromWidth + (toWidth - fromWidth) * e);
                applyCapsuleParams(left, width);
            }
        });
        activeAnimator.addListener(new AnimatorListenerAdapter() {
            @Override
            public void onAnimationEnd(Animator a) {
                applyColorsAt(newIdx, prevIdx, 1f, activeColor, inactiveColor);
                if (slide) {
                    applyCapsuleParams(toLeft, toWidth);
                }
                activeAnimator = null;
            }
        });
        activeAnimator.start();
    }

    private void applyCapsuleParams(int left, int width) {
        FrameLayout.LayoutParams lp = (FrameLayout.LayoutParams) capsule.getLayoutParams();
        lp.leftMargin = left;
        lp.width = width;
        capLeft = left;
        capWidth = width;
        capsule.requestLayout();
    }

    private void setCapsule(int left, int width, boolean visible) {
        applyCapsuleParams(left, width);
        capsule.setVisibility(visible ? View.VISIBLE : View.GONE);
    }

    /**
     * Tint every slot toward its target color at eased progress {@code e}. Each
     * slot's "from" is the opposite of its "to": the newly selected slot blends
     * inactive->active, the previously selected one active->inactive, all other
     * slots stay inactive. So a tab only ever shows one of two colors.
     */
    private void applyColorsAt(int newIdx, int prevIdx, float e,
                               int activeColor, int inactiveColor) {
        for (int i = 0; i < row.getChildCount(); i++) {
            View slot = row.getChildAt(i);
            int to = (i == newIdx) ? activeColor : inactiveColor;
            int from = (i == prevIdx) ? activeColor : inactiveColor;
            int c = blend(from, to, e);
            ImageView icon = slot.findViewById(R.id.dock_icon);
            TextView label = slot.findViewById(R.id.dock_label);
            icon.setColorFilter(c);
            label.setTextColor(c);
        }
    }

    private static int blend(int a, int b, float t) {
        int ar = (a >> 16) & 0xff, ag = (a >> 8) & 0xff, ab = a & 0xff;
        int br = (b >> 16) & 0xff, bg = (b >> 8) & 0xff, bb = b & 0xff;
        int r = (int) (ar + (br - ar) * t);
        int g = (int) (ag + (bg - ag) * t);
        int bl = (int) (ab + (bb - ab) * t);
        return 0xFF000000 | (r << 16) | (g << 8) | bl;
    }

    /** Apply the active/inactive font weight to each slot's label. */
    private void applyWeights(String key) {
        for (int i = 0; i < row.getChildCount(); i++) {
            View slot = row.getChildAt(i);
            DockItem item = (DockItem) slot.getTag(R.id.dock_item_tag);
            if (item == null) {
                continue;
            }
            TextView label = slot.findViewById(R.id.dock_label);
            setFontWeight(label, item.key.equals(key));
        }
    }

    private void setFontWeight(TextView label, boolean active) {
        // Spec wants active 600 / inactive 500. There is no per-TextView weight
        // setter, so map 500 -> "sans-serif-medium" (regular) and 600 -> the same
        // medium face in BOLD. Typeface.create(family, style) is API 28+; below
        // that fall back to the default face with a style flag.
        if (Build.VERSION.SDK_INT >= 28) {
            label.setTypeface(Typeface.create("sans-serif-medium",
                    active ? Typeface.BOLD : Typeface.NORMAL));
        } else {
            label.setTypeface(null, active ? Typeface.BOLD : Typeface.NORMAL);
        }
    }

    private int indexOfKey(String key) {
        for (int i = 0; i < row.getChildCount(); i++) {
            DockItem item = (DockItem) row.getChildAt(i).getTag(R.id.dock_item_tag);
            if (item != null && item.key.equals(key)) {
                return i;
            }
        }
        return -1;
    }

    /**
     * Skip all dock animation when the app's reduce-animations setting is on or
     * the system "no animations" switch is off.
     */
    private boolean reducedMotion() {
        try {
            AgamiApp app = (AgamiApp) getContext().getApplicationContext();
            if (app.settings().reducedAnimations()) {
                return true;
            }
            // Settings.Global#getFloat(resolver, name, def) is an API 29 method;
            // ANIMATOR_DURATION_SCALE is the "no animations" accessibility switch.
            if (Build.VERSION.SDK_INT >= 29) {
                float scale = Settings.Global.getFloat(
                        getContext().getContentResolver(),
                        Settings.Global.ANIMATOR_DURATION_SCALE, 1f);
                if (scale == 0f) {
                    return true;
                }
            }
            return false;
        } catch (Throwable t) {
            return true; // safe default: no animation on any error
        }
    }

    public void setListener(Listener l) {
        this.listener = l;
    }

    public String selected() {
        return selectedKey;
    }

    private int dp(int v) {
        return (int) (v * getResources().getDisplayMetrics().density);
    }

    /** Pixel size of a {@code R.dimen} resource (respects sp scaling for sp). */
    private int dimen(int resId) {
        return getResources().getDimensionPixelSize(resId);
    }
}
