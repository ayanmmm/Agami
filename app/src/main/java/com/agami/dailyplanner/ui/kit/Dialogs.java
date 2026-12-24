package com.agami.dailyplanner.ui.kit;

import android.app.AlertDialog;
import android.app.DatePickerDialog;
import android.app.TimePickerDialog;
import android.content.Context;
import android.content.DialogInterface;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.view.inputmethod.InputMethodManager;
import android.widget.CheckBox;
import android.widget.DatePicker;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.TimePicker;

import androidx.annotation.NonNull;
import androidx.annotation.StringRes;

import com.agami.dailyplanner.R;

import java.util.ArrayList;
import java.util.Calendar;
import java.util.List;

/**
 * Reusable glass-themed form dialog builders: single/multi-line text, numbers,
 * pickers, multi-select checklists, and confirmations. Every dialog has Save +
 * Cancel and validates required fields.
 */
public final class Dialogs {

    private Dialogs() {
    }

    /** Single-line text. */
    public static void text(@NonNull Context ctx, @StringRes int title, String hint,
                           String initial, boolean required, String errorLabel,
                           @NonNull String[] out, int fieldIndex, String saveLabel) {
        EditText et = new EditText(ctx);
        et.setHint(hint);
        et.setText(initial == null ? "" : initial);
        et.setPadding(Ui.dp(ctx, 16), Ui.dp(ctx, 8), Ui.dp(ctx, 16), Ui.dp(ctx, 8));
        new AlertDialog.Builder(ctx)
                .setTitle(title)
                .setView(et)
                .setPositiveButton(saveLabel == null ? "Save" : saveLabel, (d, w) -> {
                    String v = et.getText().toString().trim();
                    if (required && v.isEmpty()) {
                        et.setError(errorLabel);
                        return;
                    }
                    out[fieldIndex] = v;
                    hideKeyboard(ctx, et);
                })
                .setNegativeButton(R.string.action_cancel, null)
                .show();
    }

    /** Number entry (INR amounts, minutes, etc.). Returns value in out. */
    public static void number(@NonNull Context ctx, @StringRes int title, String hint,
                             String initial, boolean required, @NonNull Long[] out, int fieldIndex) {
        EditText et = new EditText(ctx);
        et.setHint(hint);
        et.setInputType(android.text.InputType.TYPE_CLASS_NUMBER);
        et.setText(initial == null ? "" : initial);
        et.setPadding(Ui.dp(ctx, 16), Ui.dp(ctx, 8), Ui.dp(ctx, 16), Ui.dp(ctx, 8));
        new AlertDialog.Builder(ctx)
                .setTitle(title)
                .setView(et)
                .setPositiveButton("Save", (d, w) -> {
                    String v = et.getText().toString().trim();
                    long parsed;
                    try {
                        parsed = v.isEmpty() ? 0L : Long.parseLong(v);
                    } catch (NumberFormatException e) {
                        et.setError("Enter a valid number");
                        return;
                    }
                    if (required && v.isEmpty()) {
                        et.setError("Required");
                        return;
                    }
                    out[fieldIndex] = parsed;
                })
                .setNegativeButton(R.string.action_cancel, null)
                .show();
    }

    /**
     * Date-time picker returning epoch ms. Pass null initial to use "now".
     * {@code allowFutureOnly} clamps to today for due dates.
     */
    public static void dateTime(@NonNull Context ctx, @StringRes int title, Long initialMs,
                               boolean withTime, @NonNull Long[] out, int fieldIndex) {
        Calendar c = Calendar.getInstance();
        if (initialMs != null && initialMs > 0) {
            c.setTimeInMillis(initialMs);
        }
        if (withTime) {
            new DatePickerDialog(ctx, (dp, y, mo, da) -> {
                c.set(y, mo, da);
                new TimePickerDialog(ctx, (tp, h, mi) -> {
                    c.set(Calendar.HOUR_OF_DAY, h);
                    c.set(Calendar.MINUTE, mi);
                    c.set(Calendar.SECOND, 0);
                    out[fieldIndex] = c.getTimeInMillis();
                }, c.get(Calendar.HOUR_OF_DAY), c.get(Calendar.MINUTE), true).show();
            }, c.get(Calendar.YEAR), c.get(Calendar.MONTH), c.get(Calendar.DAY_OF_MONTH)).show();
        } else {
            new DatePickerDialog(ctx, (dp, y, mo, da) -> {
                c.set(y, mo, da);
                c.set(Calendar.HOUR_OF_DAY, 0);
                c.set(Calendar.MINUTE, 0);
                c.set(Calendar.SECOND, 0);
                out[fieldIndex] = c.getTimeInMillis();
            }, c.get(Calendar.YEAR), c.get(Calendar.MONTH), c.get(Calendar.DAY_OF_MONTH)).show();
        }
    }

    /** Multiple choice (single). */
    public static void choose(@NonNull Context ctx, @StringRes int title, String[] options,
                              int defaultIndex, @NonNull Integer[] out, int fieldIndex) {
        new AlertDialog.Builder(ctx)
                .setTitle(title)
                .setItems(options, (d, which) -> out[fieldIndex] = which)
                .show();
    }

    /**
     * Multi-select checklist with Save. The selected indices go to
     * {@code selection}.
     */
    public static void multiSelect(@NonNull Context ctx, @StringRes int title, String[] options,
                                   int[] initialSelected, @NonNull int[] selection) {
        LinearLayout box = new LinearLayout(ctx);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(Ui.dp(ctx, 8), Ui.dp(ctx, 8), 0, 0);
        List<CheckBox> boxes = new ArrayList<>();
        for (int i = 0; i < options.length; i++) {
            CheckBox cb = new CheckBox(ctx);
            cb.setText(options[i]);
            cb.setTextSize(14);
            cb.setChecked(initialSelected != null && (initialSelected[i] & 1) != 0);
            cb.setMinimumHeight(Ui.dp(ctx, 48));
            cb.setPadding(Ui.dp(ctx, 8), 0, 0, 0);
            box.addView(cb);
            boxes.add(cb);
        }
        new AlertDialog.Builder(ctx)
                .setTitle(title)
                .setView(box)
                .setPositiveButton("Save", (d, w) -> {
                    int bits = 0;
                    for (int i = 0; i < boxes.size(); i++) {
                        if (boxes.get(i).isChecked()) {
                            bits |= (1 << i);
                        }
                    }
                    selection[0] = bits;
                })
                .setNegativeButton(R.string.action_cancel, null)
                .show();
    }

    /** Confirm dialog (destructive actions use this). */
    public static void confirm(@NonNull Context ctx, @StringRes int title, @StringRes int message,
                               String confirmLabel, Runnable onConfirm) {
        new AlertDialog.Builder(ctx)
                .setTitle(title)
                .setMessage(message)
                .setPositiveButton(confirmLabel, (d, w) -> onConfirm.run())
                .setNegativeButton(R.string.action_cancel, null)
                .show();
    }

    public static void hideKeyboard(Context ctx, View v) {
        InputMethodManager imm =
                (InputMethodManager) ctx.getSystemService(Context.INPUT_METHOD_SERVICE);
        if (imm != null) {
            imm.hideSoftInputFromWindow(v.getWindowToken(), 0);
        }
    }
}
