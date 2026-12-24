package com.agami.dailyplanner.ui.notes;

import android.app.DatePickerDialog;
import android.app.TimePickerDialog;
import android.content.Context;
import android.content.Intent;
import android.text.TextUtils;
import android.view.Gravity;
import android.view.View;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.core.content.ContextCompat;

import com.agami.dailyplanner.R;
import com.agami.dailyplanner.data.dao.NoteDao;
import com.agami.dailyplanner.data.entity.Note;
import com.agami.dailyplanner.ui.kit.AgamiFragment;
import com.agami.dailyplanner.ui.kit.Ui;

import com.google.android.material.bottomsheet.BottomSheetDialog;

import org.json.JSONArray;
import org.json.JSONObject;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.List;
import java.util.Locale;

/**
 * Note editor bottom sheet (Google-Keep style). Text and checklist notes with
 * a lossless type switch, checklist items with reorder/complete, color
 * swatches, labels and an optional reminder. Edits are autosaved when the
 * sheet is dismissed ("save on pause"), mirroring draft autosave semantics.
 */
public final class NoteEditor {

    /** A single checklist item. */
    public static class Item {
        public String text = "";
        public boolean done;
        public int order;

        public Item() {
        }

        public Item(String text, boolean done, int order) {
            this.text = text;
            this.done = done;
            this.order = order;
        }
    }

    /** Available note color keys (persisted on {@link Note#color}). */
    public static final String[] COLOR_KEYS = {"", "red", "amber", "green", "blue",
            "purple", "pink", "teal"};

    private NoteEditor() {
    }

    // ------------------------------------------------------------------
    //  itemsJson helpers (used by the page for card previews too)
    // ------------------------------------------------------------------

    /** Parse a note's {@code itemsJson} (empty/invalid -> empty list). */
    public static List<Item> parseItems(String json) {
        List<Item> out = new ArrayList<>();
        if (TextUtils.isEmpty(json)) {
            return out;
        }
        try {
            JSONArray arr = new JSONArray(json);
            for (int i = 0; i < arr.length(); i++) {
                JSONObject o = arr.getJSONObject(i);
                Item it = new Item(
                        o.optString("text", ""),
                        o.optBoolean("done", false),
                        o.optInt("order", i));
                out.add(it);
            }
        } catch (Exception ignored) {
            // Corrupt JSON: treat as no items rather than crash.
        }
        out.sort((a, b) -> Integer.compare(a.order, b.order));
        return out;
    }

    /** Serialize items back to compact JSON (stable order). */
    public static String itemsJson(List<Item> items) {
        try {
            JSONArray arr = new JSONArray();
            for (int i = 0; i < items.size(); i++) {
                Item it = items.get(i);
                JSONObject o = new JSONObject();
                o.put("text", it.text == null ? "" : it.text);
                o.put("done", it.done);
                o.put("order", i);
                arr.put(o);
            }
            return arr.toString();
        } catch (Exception e) {
            return "[]";
        }
    }

    /** Color resource for a persisted color key. */
    public static int colorRes(Context ctx, String key) {
        switch (key == null ? "" : key) {
            case "red":
                return ContextCompat.getColor(ctx, R.color.q1_red);
            case "amber":
                return ContextCompat.getColor(ctx, R.color.q2_amber);
            case "green":
                return ContextCompat.getColor(ctx, R.color.q3_green);
            case "blue":
                return ContextCompat.getColor(ctx, R.color.q4_blue);
            case "purple":
                return ContextCompat.getColor(ctx, R.color.accent_purple);
            case "pink":
                return ContextCompat.getColor(ctx, R.color.accent_pink);
            case "teal":
                return ContextCompat.getColor(ctx, R.color.accent_teal);
            default:
                return ContextCompat.getColor(ctx, R.color.text_secondary);
        }
    }

    /** Date-time pattern honoring the app's 24-hour setting. */
    private static String timePattern(Context ctx) {
        com.agami.dailyplanner.AgamiApp app =
                com.agami.dailyplanner.AgamiApp.get();
        boolean is24 = app != null && app.settings().use24h();
        return is24 ? "dd MMM, HH:mm" : "dd MMM, hh:mm a";
    }

    // ------------------------------------------------------------------
    //  Sheet
    // ------------------------------------------------------------------

    /**
     * Show the note editor. {@code ctx} is any activity/application context
     * (e.g. the home page, so Quick Add can open this sheet without
     * navigating); {@code existing} is the note to edit or null for a new note.
     */
    public static void show(final Context ctx, final NoteDao dao, final Note existing) {
        final Note note = existing != null ? existing : new Note();
        showImpl(ctx, dao, note, existing == null);
    }

    /** Stitch quick-capture: open the sheet already in Checklist mode. */
    public static void quickChecklist(final Context ctx, final NoteDao dao) {
        final Note note = new Note();
        note.type = Note.TYPE_CHECKLIST;
        showImpl(ctx, dao, note, true);
    }

    private static void showImpl(final Context ctx, final NoteDao dao,
                                 final Note note, final boolean isNew) {
        if (isNew) {
            note.createdAt = System.currentTimeMillis();
            note.modifiedAt = note.createdAt;
        }

        final BottomSheetDialog sheet = new BottomSheetDialog(ctx);
        View view = View.inflate(ctx, R.layout.note_editor, null);
        sheet.setContentView(view);
        // Stitch: cap the sheet at ~65% of the screen instead of wrap-content.
        try {
            View sheetView = sheet.findViewById(com.google.android.material.R.id.design_bottom_sheet);
            int h = (int) (ctx.getResources().getDisplayMetrics().heightPixels * 0.65f);
            sheetView.getLayoutParams().height = Math.max(h, Ui.dp(ctx, 480));
            sheetView.requestLayout();
        } catch (Exception ignored) {
        }

        final EditText title = view.findViewById(R.id.note_ed_title);
        final EditText content = view.findViewById(R.id.note_ed_content);
        final TextView typeToggle = view.findViewById(R.id.note_ed_type);
        final TextView modeNote = view.findViewById(R.id.note_ed_mode_note);
        final TextView modeChecklist = view.findViewById(R.id.note_ed_mode_checklist);
        final TextView modeIdea = view.findViewById(R.id.note_ed_mode_idea);
        final LinearLayout checklistBox = view.findViewById(R.id.note_ed_checklist);
        final LinearLayout itemsBox = view.findViewById(R.id.note_ed_items);
        final TextView addItem = view.findViewById(R.id.note_ed_add_item);
        final TextView reminderValue = view.findViewById(R.id.note_ed_reminder_value);
        final ImageView reminderClear = view.findViewById(R.id.note_ed_reminder_clear);
        final TextView status = view.findViewById(R.id.note_ed_status);

        final List<Item> items = parseItems(note.itemsJson);

        title.setText(note.title);
        content.setText(note.content);
        // Pre-fill the labels field from the stored value: leaving it blank
        // let the dismiss-autosave silently wipe existing labels.
        EditText labelsField = view.findViewById(R.id.note_ed_labels);
        labelsField.setText(note.labels == null ? "" : note.labels);
        reminderValue.setText(note.reminderEpochMs > 0
                ? new SimpleDateFormat(timePattern(ctx), Locale.getDefault())
                        .format(note.reminderEpochMs)
                : "None");
        reminderClear.setVisibility(note.reminderEpochMs > 0 ? View.VISIBLE : View.GONE);

        final Runnable refresh = new Runnable() {
            @Override
            public void run() {
                paintModePills(ctx, modeNote, modeChecklist, modeIdea, note.type);
                refreshTypeUi(typeToggle, content, checklistBox, note.type);
                refreshItems(itemsBox, items, addItem);
            }
        };

        // Mode pills (Stitch): Note/Idea are text notes, Checklist is lossless.
        modeNote.setOnClickListener(v -> {
            switchToText(note, items, content);
            refresh.run();
        });
        modeIdea.setOnClickListener(v -> {
            switchToText(note, items, content);
            refresh.run();
        });
        modeChecklist.setOnClickListener(v -> {
            switchToChecklist(note, items, content);
            refresh.run();
        });
        // Legacy hidden toggle keeps working: text <-> checklist.
        typeToggle.setOnClickListener(v -> {
            if (note.type == Note.TYPE_TEXT) {
                switchToChecklist(note, items, content);
            } else {
                switchToText(note, items, content);
            }
            refresh.run();
        });

        // Checklist items: add / toggle / edit / reorder / remove.
        addItem.setOnClickListener(v -> {
            int next = items.size();
            for (Item it : items) {
                next = Math.max(next, it.order + 1);
            }
            Item it = new Item("", false, items.isEmpty() ? 0 : next);
            items.add(it);
            refresh.run();
        });

        // Colors: the mock shows 5 pastel tint dots. Each dot is a legacy
        // COLOR_KEY (so the stored field stays valid) rendered with a soft
        // 5 pastel dots in the footer; each repaints the canvas card tint.
        LinearLayout colors = view.findViewById(R.id.note_ed_colors);
        buildTintDots(ctx, colors, note, view);

        // Stitch: full-width terracotta "Save note" CTA (Done still works).
        View save = view.findViewById(R.id.note_ed_save);
        save.setOnClickListener(v -> {
            readLabels(view, note);
            saveNote(dao, note, items, isNew, status, true);
            sheet.dismiss();
        });

        // Reminder.
        view.findViewById(R.id.note_ed_reminder_row).setOnClickListener(v ->
                pickReminder(ctx, note, () -> {
                    reminderValue.setText(note.reminderEpochMs > 0
                            ? new SimpleDateFormat(timePattern(ctx), Locale.getDefault())
                                    .format(note.reminderEpochMs)
                            : "None");
                    reminderClear.setVisibility(note.reminderEpochMs > 0 ? View.VISIBLE : View.GONE);
                }));
        reminderClear.setOnClickListener(v -> {
            note.reminderEpochMs = 0;
            reminderValue.setText("None");
            reminderClear.setVisibility(View.GONE);
        });

        // Done: save + close.
        view.findViewById(R.id.note_ed_done).setOnClickListener(v -> {
            readLabels(view, note);
            saveNote(dao, note, items, isNew, status, true);
            sheet.dismiss();
        });

        // Pin / archive / trash.
        final ImageView pin = view.findViewById(R.id.note_ed_pin);
        pin.setOnClickListener(v -> {
            note.pinned = !note.pinned;
            paintPin(ctx, pin, note.pinned);
            status.setText(note.pinned ? "Pinned" : "Unpinned");
        });
        paintPin(ctx, pin, note.pinned);
        view.findViewById(R.id.note_ed_archive).setOnClickListener(v -> {
            note.archived = true;
            note.modifiedAt = System.currentTimeMillis();
            dao.updateNote(note);
            status.setText("Archived");
            sheet.dismiss();
        });
        view.findViewById(R.id.note_ed_trash).setOnClickListener(v -> {
            note.deleted = true;
            note.modifiedAt = System.currentTimeMillis();
            dao.updateNote(note);
            status.setText("Moved to trash");
            sheet.dismiss();
        });
        view.findViewById(R.id.note_ed_more).setOnClickListener(v -> {
            new android.app.AlertDialog.Builder(ctx)
                    .setTitle("Note actions")
                    .setItems(new String[]{"Duplicate", "Share",
                            "Edit labels"}, (d, which) -> {
                        switch (which) {
                            case 0: {
                                Note dup = new Note();
                                dup.title = note.title;
                                dup.content = note.content;
                                dup.itemsJson = itemsJson(items);
                                dup.type = note.type;
                                dup.color = note.color;
                                dup.labels = note.labels == null ? "" : note.labels;
                                dup.reminderEpochMs = note.reminderEpochMs;
                                dup.createdAt = System.currentTimeMillis();
                                dup.modifiedAt = dup.createdAt;
                                dao.insertNote(dup);
                                status.setText("Duplicated");
                                break;
                            }
                            case 1:
                                share(ctx, note, items);
                                break;
                            case 2:
                                editLabels(ctx, note, changed -> {
                                    if (changed) {
                                        note.modifiedAt = System.currentTimeMillis();
                                        dao.updateNote(note);
                                        status.setText("Labels updated");
                                    }
                                });
                                break;
                            default:
                                break;
                        }
                    })
                    .setNegativeButton(R.string.action_cancel, null)
                    .show();
        });

        // Autosave the draft when the sheet is dismissed ("save on pause").
        // Skipped when the note was already explicitly saved, archived or trashed.
        sheet.setOnDismissListener(d -> {
            if (note.archived || note.deleted) {
                return;
            }
            readLabels(view, note);
            if (isNew && note.id != 0) {
                // Already created via the Done button; just re-persist edits.
                note.modifiedAt = System.currentTimeMillis();
                dao.updateNote(note);
                return;
            }
            // New, never saved: keep the draft only if the user typed something.
            boolean hasContent = !note.title.trim().isEmpty()
                    || !note.content.trim().isEmpty()
                    || (note.type == Note.TYPE_CHECKLIST && !items.isEmpty());
            if (hasContent) {
                saveNote(dao, note, items, isNew, null, true);
            }
        });
        refresh.run();
        sheet.show();
    }

    /** True when the sheet's labels field differs from the note (caller saves). */
    private static boolean readLabels(View view, Note note) {
        EditText labels = view.findViewById(R.id.note_ed_labels);
        String v = labels.getText().toString().trim();
        boolean changed = !v.equals(note.labels == null ? "" : note.labels);
        note.labels = v;
        return changed;
    }

    private interface ChangedListener {
        void onChanged(boolean changed);
    }

    /**
     * Save the note. New notes are created only when {@code forceSave} is set or
     * the note has content; existing notes are always updated.
     */
    private static void saveNote(NoteDao dao, Note note, List<Item> items, boolean isNew,
                                 TextView status, boolean forceSave) {
        String title = note.title == null ? "" : note.title.trim();
        String content = note.content == null ? "" : note.content.trim();
        String json = itemsJson(items);
        note.itemsJson = json;
        if (isNew && note.id == 0) {
            boolean hasContent = !title.isEmpty() || !content.isEmpty()
                    || (note.type == Note.TYPE_CHECKLIST && !items.isEmpty());
            if (!hasContent && !forceSave) {
                return;
            }
            note.title = title;
            note.content = content;
            note.modifiedAt = System.currentTimeMillis();
            note.id = dao.insertNote(note);
            if (status != null) {
                status.setText("Note created");
            }
        } else {
            note.title = title;
            note.content = content;
            note.modifiedAt = System.currentTimeMillis();
            dao.updateNote(note);
            if (status != null) {
                status.setText("Saved");
            }
        }
    }

    /** Convert a text note to a checklist without losing content. */
    private static void toChecklist(Note note, List<Item> items) {
        if (items.isEmpty() && !TextUtils.isEmpty(note.content)) {
            int order = 0;
            for (String line : note.content.split("\n")) {
                String t = line.trim();
                if (!t.isEmpty()) {
                    items.add(new Item(t, false, order++));
                }
            }
        }
        note.itemsJson = itemsJson(items);
        note.content = "";
    }

    /** Convert a checklist back to a text note without losing content. */
    private static void toText(Note note, List<Item> items) {
        StringBuilder sb = new StringBuilder();
        for (Item it : items) {
            if (sb.length() > 0) {
                sb.append('\n');
            }
            sb.append(it.text);
        }
        note.content = sb.toString();
        // itemsJson keeps the done state for round-trips.
        note.itemsJson = itemsJson(items);
    }

    private static void pickReminder(Context ctx, Note note, Runnable onPicked) {
        final Calendar c = Calendar.getInstance();
        if (note.reminderEpochMs > 0) {
            c.setTimeInMillis(note.reminderEpochMs);
        }
        new DatePickerDialog(ctx, (dp, y, mo, da) -> {
            c.set(y, mo, da);
            c.set(Calendar.HOUR_OF_DAY, Math.max(0, c.get(Calendar.HOUR_OF_DAY)));
            new TimePickerDialog(ctx, (tp, h, mi) -> {
                c.set(Calendar.HOUR_OF_DAY, h);
                c.set(Calendar.MINUTE, mi);
                c.set(Calendar.SECOND, 0);
                note.reminderEpochMs = c.getTimeInMillis();
                onPicked.run();
            }, c.get(Calendar.HOUR_OF_DAY), c.get(Calendar.MINUTE), true).show();
        }, c.get(Calendar.YEAR), c.get(Calendar.MONTH), c.get(Calendar.DAY_OF_MONTH)).show();
    }

    private static void share(Context ctx, Note note, List<Item> items) {
        StringBuilder sb = new StringBuilder();
        if (!TextUtils.isEmpty(note.title)) {
            sb.append(note.title).append('\n');
        }
        if (note.type == Note.TYPE_CHECKLIST) {
            for (Item it : items) {
                sb.append(it.done ? "☑ " : "☐ ").append(it.text).append('\n');
            }
        } else {
            sb.append(note.content);
        }
        Intent send = new Intent(Intent.ACTION_SEND);
        send.setType("text/plain");
        send.putExtra(Intent.EXTRA_TEXT, sb.toString().trim());
        ctx.startActivity(Intent.createChooser(send, "Share note"));
    }

    private static void editLabels(Context ctx, Note note, ChangedListener listener) {
        EditText et = new EditText(ctx);
        et.setHint("Labels (comma separated)");
        et.setText(note.labels);
        et.setSingleLine(true);
        et.setPadding(Ui.dp(ctx, 16), Ui.dp(ctx, 8), Ui.dp(ctx, 16), Ui.dp(ctx, 8));
        new android.app.AlertDialog.Builder(ctx)
                .setTitle("Labels")
                .setView(et)
                .setPositiveButton("Save", (d, w) -> {
                    String v = et.getText().toString().trim();
                    boolean changed = !v.equals(note.labels == null ? "" : note.labels);
                    note.labels = v;
                    listener.onChanged(changed);
                })
                .setNegativeButton(R.string.action_cancel, null)
                .show();
    }

    // ------------------------------------------------------------------
    //  UI refresh helpers
    // ------------------------------------------------------------------

    private static void refreshTypeUi(TextView toggle, EditText content,
                                      LinearLayout checklistBox, int type) {
        boolean checklist = type == Note.TYPE_CHECKLIST;
        toggle.setText(checklist ? "Checklist" : "Text");
        content.setVisibility(checklist ? View.GONE : View.VISIBLE);
        checklistBox.setVisibility(checklist ? View.VISIBLE : View.GONE);
    }

    private static void refreshItems(LinearLayout box, List<Item> items, TextView add) {
        box.removeAllViews();
        for (int i = 0; i < items.size(); i++) {
            final int idx = i;
            final Item it = items.get(i);
            LinearLayout row = new LinearLayout(box.getContext());
            row.setOrientation(LinearLayout.HORIZONTAL);
            row.setGravity(Gravity.CENTER_VERTICAL);
            row.setPadding(0, Ui.dp(box.getContext(), 2), 0, Ui.dp(box.getContext(), 2));

            CheckBox cb = new CheckBox(row.getContext());
            cb.setChecked(it.done);
            cb.setOnCheckedChangeListener((b2, checked) -> it.done = checked);
            row.addView(cb);

            EditText et = new EditText(row.getContext());
            et.setHint("Item " + (idx + 1));
            et.setText(it.text);
            et.setSingleLine(true);
            et.setTextSize(14);
            et.setTextColor(ContextCompat.getColor(row.getContext(), R.color.text_primary));
            et.setOnFocusChangeListener((v, hasFocus) -> {
                if (!hasFocus) {
                    it.text = et.getText().toString().trim();
                }
            });
            LinearLayout.LayoutParams tlp = new LinearLayout.LayoutParams(0,
                    LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
            row.addView(et, tlp);

            TextView up = arrow(row, "↑", idx == 0);
            up.setOnClickListener(v -> {
                if (idx > 0) {
                    int tmp = items.get(idx - 1).order;
                    items.get(idx - 1).order = items.get(idx).order;
                    items.get(idx).order = tmp;
                    Item it2 = items.remove(idx);
                    items.add(idx - 1, it2);
                    refreshItems(box, items, add);
                }
            });
            TextView down = arrow(row, "↓", idx == items.size() - 1);
            down.setOnClickListener(v -> {
                if (idx < items.size() - 1) {
                    int tmp = items.get(idx + 1).order;
                    items.get(idx + 1).order = items.get(idx).order;
                    items.get(idx).order = tmp;
                    Item it2 = items.remove(idx);
                    items.add(idx + 1, it2);
                    refreshItems(box, items, add);
                }
            });
            TextView del = new TextView(row.getContext());
            del.setText("✕");
            del.setTextColor(ContextCompat.getColor(row.getContext(), R.color.action));
            del.setPadding(Ui.dp(row.getContext(), 6), 0, 0, 0);
            del.setOnClickListener(v -> {
                items.remove(idx);
                refreshItems(box, items, add);
            });
            row.addView(up);
            row.addView(down);
            row.addView(del);
            box.addView(row);
        }
        add.setVisibility(items.isEmpty() ? View.VISIBLE : View.INVISIBLE);
    }

    private static TextView arrow(View parent, String glyph, boolean disabled) {
        TextView t = new TextView(parent.getContext());
        t.setText(glyph);
        t.setTextColor(ContextCompat.getColor(parent.getContext(),
                disabled ? R.color.text_secondary : R.color.action));
        t.setAlpha(disabled ? 0.4f : 1f);
        t.setPadding(Ui.dp(parent.getContext(), 6), 0, 0, 0);
        return t;
    }

    private static void buildTintDots(Context ctx, LinearLayout colors, Note note,
                                      View view) {
        // The mock ships exactly 5 pastel tint dots (sky/peach/lavender/mint/
        // sand); dot i maps onto COLOR_KEYS[i] so the persisted value stays
        // valid ("" key = default sky canvas).
        for (int i = 0; i < 5; i++) {
            final String key = COLOR_KEYS[i];
            View dot = new View(ctx);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                    Ui.dp(ctx, 24), Ui.dp(ctx, 24));
            lp.setMargins(0, 0, Ui.dp(ctx, 8), 0);
            colors.addView(dot, lp);
            dot.setOnClickListener(s -> {
                note.color = key;
                repaintTintDots(ctx, colors, key);
                repaintCanvas(ctx, view, key);
            });
        }
        repaintTintDots(ctx, colors, note.color);
        repaintCanvas(ctx, view, note.color);
    }

    /** Stitch: the 5 pastel note tints, shown as footer dots (sky, peach,
     *  lavender, mint, sand). Dot position i maps to COLOR_KEYS[i] so the
     *  persisted {@link Note#color} key stays valid; index 0 ("" key) is the
     *  default and renders the sky-tinted canvas. */
    private static final int[] TINT_RES = {
            R.color.note_sky, R.color.note_peach, R.color.note_lavender,
            R.color.note_mint, R.color.note_sand};

    /** Rounded-rect card tints matching the dots, used to repaint the canvas. */
    private static final int[] TINT_CARD = {
            R.drawable.stitch_note_tint_0, R.drawable.stitch_note_tint_1,
            R.drawable.stitch_note_tint_2, R.drawable.stitch_note_tint_3,
            R.drawable.stitch_note_tint_4};

    private static int dotIndexOf(String key) {
        if (key == null || key.isEmpty()) {
            return 0;
        }
        int idx = 0;
        for (int i = 0; i < COLOR_KEYS.length; i++) {
            if (COLOR_KEYS[i].equals(key)) {
                idx = i;
                break;
            }
        }
        return Math.min(idx, TINT_CARD.length - 1);
    }

    private static void repaintTintDots(Context ctx, LinearLayout colors, String selected) {
        int sel = dotIndexOf(selected);
        for (int i = 0; i < colors.getChildCount(); i++) {
            View d = colors.getChildAt(i);
            boolean on = i == sel;
            android.graphics.drawable.GradientDrawable gd =
                    new android.graphics.drawable.GradientDrawable();
            gd.setShape(android.graphics.drawable.GradientDrawable.OVAL);
            gd.setColor(ContextCompat.getColor(ctx, TINT_RES[i % TINT_RES.length]));
            gd.setStroke(Ui.dp(ctx, on ? 2 : 1), ContextCompat.getColor(ctx,
                    on ? R.color.action : R.color.glass_border));
            d.setBackground(gd);
        }
    }

    /** Repaint the note canvas card with the selected pastel tint (Stitch). */
    private static void repaintCanvas(Context ctx, View view, String key) {
        View canvas = view.findViewById(R.id.note_ed_canvas);
        if (canvas != null) {
            int i = dotIndexOf(key) % TINT_CARD.length;
            canvas.setBackground(ContextCompat.getDrawable(ctx, TINT_CARD[i]));
        }
    }

    private static void switchToText(Note note, List<Item> items, EditText content) {
        if (note.type != Note.TYPE_TEXT) {
            toText(note, items);
        }
        note.type = Note.TYPE_TEXT;
        content.setText(note.content);
    }

    private static void switchToChecklist(Note note, List<Item> items, EditText content) {
        if (note.type != Note.TYPE_CHECKLIST) {
            toChecklist(note, items);
        }
        note.type = Note.TYPE_CHECKLIST;
        content.setText("");
    }

    private static void paintModePills(Context ctx, TextView note, TextView checklist,
                                       TextView idea, int type) {
        boolean isChecklist = type == Note.TYPE_CHECKLIST;
        paintModePill(ctx, note, !isChecklist);
        paintModePill(ctx, checklist, isChecklist);
        paintModePill(ctx, idea, !isChecklist);
    }

    private static void paintModePill(Context ctx, TextView pill, boolean selected) {
        pill.setBackground(ContextCompat.getDrawable(ctx, selected
                ? R.drawable.stitch_chip_solid : R.drawable.chip_glass));
        pill.setTextColor(ContextCompat.getColor(ctx, selected
                ? R.color.on_action : R.color.text_primary));
    }

    private static void paintPin(Context ctx, ImageView pin, boolean pinned) {
        pin.setColorFilter(ContextCompat.getColor(ctx, pinned
                ? R.color.action : R.color.text_secondary));
    }
}
