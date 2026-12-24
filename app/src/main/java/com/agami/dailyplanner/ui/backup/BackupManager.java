package com.agami.dailyplanner.ui.backup;

import android.content.Context;
import android.content.SharedPreferences;
import android.net.Uri;
import android.os.Handler;
import android.os.Looper;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.Observer;

import com.agami.dailyplanner.AgamiApp;
import com.agami.dailyplanner.data.AgamiDatabase;
import com.agami.dailyplanner.data.AppSettings;
import com.agami.dailyplanner.data.entity.BudgetCategory;
import com.agami.dailyplanner.data.entity.FocusSession;
import com.agami.dailyplanner.data.entity.GiftPlan;
import com.agami.dailyplanner.data.entity.GroceryItem;
import com.agami.dailyplanner.data.entity.GroceryPurchase;
import com.agami.dailyplanner.data.entity.Note;
import com.agami.dailyplanner.data.entity.Occasion;
import com.agami.dailyplanner.data.entity.Routine;
import com.agami.dailyplanner.data.entity.Subtask;
import com.agami.dailyplanner.data.entity.Task;
import com.agami.dailyplanner.data.entity.TaskOccurrence;
import com.agami.dailyplanner.data.entity.Transaction;
import com.agami.dailyplanner.data.entity.UserProfile;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;

/**
 * Whole-app backup and restore as a single JSON file, written to / read from a
 * user-picked file via the Storage Access Framework (no storage permissions).
 *
 * <p>Exported tables: tasks, subtasks, task_occurrences, notes, focus_sessions,
 * budget_categories, transactions, grocery_items, grocery_purchases, routines,
 * occasions, gift_plans, user_profile, plus settings extras (dock slots,
 * enabled modules, profile name).
 *
 * <p>Limitations (documented, no DAO changes allowed):
 * <ul>
 *   <li>Archived notes are neither exported nor cleared (the note DAOs only
 *       expose visible + trashed lists); they survive a restore.</li>
 *   <li>Archived occasions (and their gift plans) survive a restore; only
 *       active occasions are read/cleared.</li>
 *   <li>{@code grocery_items} has no delete path, so items are re-inserted
 *       with fresh ids on restore and purchases are remapped to them;
 *       duplicates of items that already exist will appear.</li>
 *   <li>{@code budget_months} and {@code routine_occurrences} have no
 *       list-all or clear-all DAO methods, so they are neither exported nor
 *       cleared (their history simply stays as-is).</li>
 * </ul>
 */
public final class BackupManager {

    private static final String PREFS = "agami_backup";
    private static final String KEY_LAST_EXPORT = "last_export_at";
    private static final int APP_VERSION = 1;

    private BackupManager() {
    }

    // ------------------------------------------------------------------
    // Public API
    // ------------------------------------------------------------------

    /**
     * Export every table to {@code uri}. Reads happen on the calling
     * (main) thread; the JSON is written on a background thread.
     * {@code onDone} / {@code onError} run on the main thread.
     */
    public static void export(Context context, Uri uri,
                              Runnable onDone, Runnable onError) {
        Context app = context.getApplicationContext();
        AgamiDatabase db = AgamiApp.get().db();
        try {
            JSONObject root = buildExportJson(db);
            String json = root.toString(2);
            final byte[] bytes = json.getBytes(StandardCharsets.UTF_8);
            new Thread(() -> {
                boolean ok;
                try (OutputStream out = app.getContentResolver().openOutputStream(uri)) {
                    out.write(bytes);
                    ok = true;
                } catch (Exception e) {
                    ok = false;
                }
                final boolean success = ok;
                postMain(() -> {
                    if (success) {
                        markLastExport(app);
                        if (onDone != null) {
                            onDone.run();
                        }
                    } else if (onError != null) {
                        onError.run();
                    }
                });
            }, "agami-backup-export").start();
        } catch (Exception e) {
            if (onError != null) {
                postMain(onError::run);
            }
        }
    }

    /**
     * Replace all current data with the contents of {@code uri}. Runs on a
     * background thread; {@code onDone} / {@code onError} run on main.
     */
    public static void restore(Context context, Uri uri,
                               Runnable onDone, Runnable onError) {
        Context app = context.getApplicationContext();
        new Thread(() -> {
            try {
                byte[] data = readAll(app, uri);
                JSONObject root = new JSONObject(new String(data, StandardCharsets.UTF_8));
                String tag = root.optString("app", "");
                int version = root.optInt("version", -1);
                if (!"agami".equals(tag) || version != APP_VERSION) {
                    throw new IllegalStateException("Not an AGAMI backup file");
                }
                restoreAll(app, root);
                postMain(() -> {
                    if (onDone != null) {
                        onDone.run();
                    }
                });
            } catch (Exception e) {
                postMain(() -> {
                    if (onError != null) {
                        onError.run();
                    }
                });
            }
        }, "agami-backup-restore").start();
    }

    /** Epoch ms of the last successful export, 0 = never. */
    public static long lastExportAt(Context context) {
        return context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
                .getLong(KEY_LAST_EXPORT, 0L);
    }

    /** "Last backup: 3 May, 4:32 PM" or "Last backup: never". */
    public static String lastBackupLabel(Context context) {
        long at = lastExportAt(context);
        if (at == 0L) {
            return "Last backup: never";
        }
        SimpleDateFormat f = new SimpleDateFormat("d MMM, h:mm a", Locale.getDefault());
        return "Last backup: " + f.format(new Date(at));
    }

    // ------------------------------------------------------------------
    // Export
    // ------------------------------------------------------------------

    private static JSONObject buildExportJson(AgamiDatabase db) throws Exception {
        AppSettings s = AgamiApp.get().settings();

        // --- Planner ---
        List<Task> tasks = liveNow(db.taskDao().allTasks());
        JSONArray tasksJson = new JSONArray();
        JSONArray subtasksJson = new JSONArray();
        JSONArray taskOccJson = new JSONArray();
        for (Task t : tasks) {
            tasksJson.put(taskToJson(t));
            for (Subtask st : db.taskDao().subtasksSync(t.id)) {
                subtasksJson.put(subtaskToJson(st));
            }
            for (TaskOccurrence oc : db.taskDao().occurrences(t.id)) {
                taskOccJson.put(taskOccurrenceToJson(oc));
            }
        }

        // --- Notes: visible + trashed (archived notes have no DAO list) ---
        List<Note> notes = new ArrayList<>();
        notes.addAll(liveNow(db.noteDao().visibleNotes()));
        notes.addAll(liveNow(db.noteDao().trashedNotes()));
        JSONArray notesJson = new JSONArray();
        for (Note n : notes) {
            notesJson.put(noteToJson(n));
        }

        // --- Focus ---
        List<FocusSession> sessions = liveNow(db.focusDao().allSessions());
        JSONArray focusJson = new JSONArray();
        for (FocusSession fs : sessions) {
            focusJson.put(focusToJson(fs));
        }

        // --- Budget: categories + transactions (budget_months: no list-all) ---
        List<BudgetCategory> cats = liveNow(db.budgetDao().allCategories());
        JSONArray catJson = new JSONArray();
        for (BudgetCategory c : cats) {
            catJson.put(categoryToJson(c));
        }
        List<Transaction> txs = liveNow(
                db.budgetDao().transactionsIn(0L, Long.MAX_VALUE / 2));
        JSONArray txJson = new JSONArray();
        for (Transaction tx : txs) {
            txJson.put(transactionToJson(tx));
        }

        // --- Grocery: items + purchases (purchases enumerated per item) ---
        List<GroceryItem> items = liveNow(db.groceryDao().items());
        JSONArray itemsJson = new JSONArray();
        JSONArray purchasesJson = new JSONArray();
        for (GroceryItem item : items) {
            itemsJson.put(itemToJson(item));
            for (GroceryPurchase p : db.groceryDao().purchasesForItemSync(item.id)) {
                purchasesJson.put(purchaseToJson(p));
            }
        }

        // --- Routines (history in routine_occurrences: no list-all) ---
        List<Routine> routines = liveNow(db.routineDao().allRoutines());
        JSONArray routineJson = new JSONArray();
        for (Routine r : routines) {
            routineJson.put(routineToJson(r));
        }

        // --- Occasions (active only; archived have no list) + their gifts ---
        List<Occasion> occasions = db.occasionDao().activeOccasionsSync();
        JSONArray occJson = new JSONArray();
        JSONArray giftJson = new JSONArray();
        for (Occasion o : occasions) {
            occJson.put(occasionToJson(o));
            for (GiftPlan g : db.occasionDao().giftsForSync(o.id)) {
                giftJson.put(giftToJson(g));
            }
        }

        // --- Profile + settings extras ---
        UserProfile profile = db.profileDao().profileSync();

        JSONObject settings = new JSONObject();
        settings.put("dockSlots", String.join(",", s.dockSlots()));
        settings.put("enabledModules", String.join(",", s.enabledModules()));
        settings.put("profileName", s.profileName() == null ? "" : s.profileName());

        JSONObject root = new JSONObject();
        root.put("app", "agami");
        root.put("version", APP_VERSION);
        root.put("exportedAtMs", System.currentTimeMillis());
        root.put("tasks", tasksJson);
        root.put("subtasks", subtasksJson);
        root.put("taskOccurrences", taskOccJson);
        root.put("notes", notesJson);
        root.put("focusSessions", focusJson);
        root.put("budgetCategories", catJson);
        root.put("transactions", txJson);
        root.put("groceryItems", itemsJson);
        root.put("groceryPurchases", purchasesJson);
        root.put("routines", routineJson);
        root.put("occasions", occJson);
        root.put("giftPlans", giftJson);
        root.put("userProfile", profile == null ? new JSONObject() : profileToJson(profile));
        root.put("settings", settings);
        return root;
    }

    // ------------------------------------------------------------------
    // Restore: clear then insert, on the calling (background) thread
    // ------------------------------------------------------------------

    private static void restoreAll(Context app, JSONObject root) {
        AgamiDatabase db = AgamiApp.get().db();

        // ---- Read the incoming rows first (so clears don't race inserts) ----
        List<Task> tasks = tasksFromJson(root.optJSONArray("tasks"));
        List<Subtask> subtasks = subtasksFromJson(root.optJSONArray("subtasks"));
        List<TaskOccurrence> occs = occsFromJson(root.optJSONArray("taskOccurrences"));
        List<Note> notes = notesFromJson(root.optJSONArray("notes"));
        List<FocusSession> sessions = sessionsFromJson(root.optJSONArray("focusSessions"));
        List<BudgetCategory> cats = catsFromJson(root.optJSONArray("budgetCategories"));
        List<Transaction> txs = txsFromJson(root.optJSONArray("transactions"));
        List<GroceryItem> items = itemsFromJson(root.optJSONArray("groceryItems"));
        List<GroceryPurchase> purchases = purchasesFromJson(root.optJSONArray("groceryPurchases"));
        List<Routine> routines = routinesFromJson(root.optJSONArray("routines"));
        List<Occasion> occasions = occasionsFromJson(root.optJSONArray("occasions"));
        List<GiftPlan> gifts = giftsFromJson(root.optJSONArray("giftPlans"));
        JSONObject profileJson = root.optJSONObject("userProfile");
        JSONObject settingsJson = root.optJSONObject("settings");

        // ---- Clear current data (tables without a clear path are skipped,
        //      and documented in the class javadoc) ----
        for (Task t : liveNow(db.taskDao().allTasks())) {
            db.taskDao().clearOccurrences(t.id);
            db.taskDao().clearSubtasks(t.id);
            db.taskDao().deleteTask(t);
        }
        for (Note n : liveNow(db.noteDao().visibleNotes())) {
            db.noteDao().purgeNote(n.id);
        }
        for (Note n : liveNow(db.noteDao().trashedNotes())) {
            db.noteDao().purgeNote(n.id);
        }
        for (FocusSession fs : liveNow(db.focusDao().allSessions())) {
            db.focusDao().deleteSession(fs.id);
        }
        for (BudgetCategory c : liveNow(db.budgetDao().allCategories())) {
            db.budgetDao().deleteCategory(c);
        }
        for (Transaction tx : liveNow(
                db.budgetDao().transactionsIn(0L, Long.MAX_VALUE / 2))) {
            db.budgetDao().deleteTransaction(tx);
        }
        for (GroceryItem item : liveNow(db.groceryDao().items())) {
            db.groceryDao().deletePurchasesForItem(item.id);
            // grocery_items itself has no delete path — documented above.
        }
        for (Routine r : liveNow(db.routineDao().allRoutines())) {
            db.routineDao().clearOccurrences(r.id);
            db.routineDao().deleteRoutineById(r.id);
        }
        for (Occasion o : db.occasionDao().activeOccasionsSync()) {
            db.occasionDao().clearGifts(o.id);
            db.occasionDao().deleteOccasionById(o.id);
        }

        // ---- Insert the backup rows ----
        if (!tasks.isEmpty()) {
            db.taskDao().insertTasks(tasks.toArray(new Task[0]));
        }
        for (Subtask st : subtasks) {
            db.taskDao().insertSubtask(st);
        }
        if (!occs.isEmpty()) {
            db.taskDao().insertOccurrences(occs);
        }
        for (Note n : notes) {
            db.noteDao().insertNote(n);
        }
        for (FocusSession fs : sessions) {
            db.focusDao().insertSession(fs);
        }
        if (!cats.isEmpty()) {
            db.budgetDao().insertCategories(cats);
        }
        for (Transaction tx : txs) {
            db.budgetDao().insertTransaction(tx);
        }

        // Grocery items: no delete path, so give them fresh ids and remap
        // purchases to the new ids.
        HashMap<Long, Long> itemIds = new HashMap<>();
        for (GroceryItem item : items) {
            long oldId = item.id;
            item.id = 0L; // auto-generate
            long newId = db.groceryDao().insertItem(item);
            itemIds.put(oldId, newId);
        }
        for (GroceryPurchase p : purchases) {
            Long newId = itemIds.get(p.itemId);
            p.itemId = newId != null ? newId : p.itemId;
            p.id = 0L; // auto-generate
            db.groceryDao().insertPurchase(p);
        }

        for (Routine r : routines) {
            db.routineDao().insertRoutine(r);
        }
        for (Occasion o : occasions) {
            db.occasionDao().insertOccasion(o);
        }
        for (GiftPlan g : gifts) {
            db.occasionDao().insertGift(g);
        }
        if (profileJson != null && profileJson.length() > 0) {
            UserProfile profile = profileFromJson(profileJson);
            profile.id = 1;
            db.profileDao().upsert(profile);
        }

        // ---- Settings extras (dock slots, enabled modules, profile name) ----
        if (settingsJson != null) {
            AppSettings s = AgamiApp.get().settings();
            String dock = settingsJson.optString("dockSlots", "");
            if (!dock.isEmpty()) {
                s.setDockSlots(new ArrayList<>(List.of(dock.split(","))));
            }
            String enabled = settingsJson.optString("enabledModules", "");
            if (!enabled.isEmpty()) {
                for (String key : s.enabledModules()) {
                    s.setModuleEnabled(key, false);
                }
                for (String key : enabled.split(",")) {
                    s.setModuleEnabled(key.trim(), true);
                }
            }
            s.setProfileName(settingsJson.optString("profileName", ""));
        }
    }

    private static void markLastExport(Context app) {
        app.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
                .edit()
                .putLong(KEY_LAST_EXPORT, System.currentTimeMillis())
                .apply();
    }

    private static void postMain(Runnable r) {
        new Handler(Looper.getMainLooper()).post(r);
    }

    /**
     * Force an immediate value out of a {@link LiveData} Room stream, from
     * any thread. Room's live-query invalidation fires the value on its own
     * executor; the latch makes this portable to background threads.
     */
    @SuppressWarnings("unchecked")
    private static <T> List<T> liveNow(LiveData<List<T>> live) {
        final Object[] holder = new Object[1];
        final CountDownLatch latch = new CountDownLatch(1);
        Observer<List<T>> obs = v -> {
            if (v != null) {
                holder[0] = v;
                latch.countDown();
            }
        };
        live.observeForever(obs);
        try {
            latch.await(5, TimeUnit.SECONDS);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        } finally {
            live.removeObserver(obs);
        }
        List<T> value = (List<T>) holder[0];
        return value != null ? value : Collections.emptyList();
    }

    private static byte[] readAll(Context ctx, Uri uri) throws Exception {
        ByteArrayOutputStream buf = new ByteArrayOutputStream();
        try (InputStream in = ctx.getContentResolver().openInputStream(uri)) {
            if (in == null) {
                throw new IllegalStateException("Could not open backup file");
            }
            byte[] chunk = new byte[8192];
            int n;
            while ((n = in.read(chunk)) > 0) {
                buf.write(chunk, 0, n);
            }
        }
        return buf.toByteArray();
    }

    // ------------------------------------------------------------------
    // Per-entity JSON (fields serialized explicitly; entities are public)
    // ------------------------------------------------------------------

    private static JSONObject taskToJson(Task t) throws Exception {
        JSONObject o = new JSONObject();
        o.put("id", t.id);
        o.put("title", t.title);
        o.put("description", t.description);
        o.put("priorityQuadrant", t.priorityQuadrant);
        o.put("startEpochMs", t.startEpochMs);
        o.put("dueEpochMs", t.dueEpochMs);
        o.put("category", t.category);
        o.put("labels", t.labels);
        o.put("estimatedMinutes", t.estimatedMinutes);
        o.put("status", t.status);
        o.put("repeats", t.repeats);
        o.put("repeatWeekdays", t.repeatWeekdays);
        o.put("repeatUntilEpochDay", t.repeatUntilEpochDay);
        o.put("reminderEpochMs", t.reminderEpochMs);
        o.put("archived", t.archived);
        o.put("createdAt", t.createdAt);
        o.put("updatedAt", t.updatedAt);
        return o;
    }

    private static Task taskFromJson(JSONObject o) throws Exception {
        Task t = new Task();
        t.id = o.optLong("id");
        t.title = o.optString("title", "");
        t.description = o.optString("description", "");
        t.priorityQuadrant = o.optInt("priorityQuadrant", Task.Q_SCHEDULE);
        t.startEpochMs = o.optLong("startEpochMs");
        t.dueEpochMs = o.optLong("dueEpochMs");
        t.category = o.optString("category", "");
        t.labels = o.optString("labels", "");
        t.estimatedMinutes = o.optInt("estimatedMinutes");
        t.status = o.optInt("status", Task.STATUS_NOT_STARTED);
        t.repeats = o.optInt("repeats");
        t.repeatWeekdays = o.optInt("repeatWeekdays");
        t.repeatUntilEpochDay = o.optLong("repeatUntilEpochDay");
        t.reminderEpochMs = o.optLong("reminderEpochMs");
        t.archived = o.optBoolean("archived");
        t.createdAt = o.optLong("createdAt");
        t.updatedAt = o.optLong("updatedAt");
        return t;
    }

    private static JSONObject subtaskToJson(Subtask s) throws Exception {
        JSONObject o = new JSONObject();
        o.put("id", s.id);
        o.put("taskId", s.taskId);
        o.put("text", s.text);
        o.put("done", s.done);
        o.put("order", s.order);
        return o;
    }

    private static Subtask subtaskFromJson(JSONObject o) {
        Subtask s = new Subtask();
        s.id = o.optLong("id");
        s.taskId = o.optLong("taskId");
        s.text = o.optString("text", "");
        s.done = o.optBoolean("done");
        s.order = o.optInt("order");
        return s;
    }

    private static JSONObject taskOccurrenceToJson(TaskOccurrence oc) throws Exception {
        JSONObject o = new JSONObject();
        o.put("taskId", oc.taskId);
        o.put("occurrenceEpochDay", oc.occurrenceEpochDay);
        o.put("completed", oc.completed);
        o.put("completedAt", oc.completedAt);
        return o;
    }

    private static TaskOccurrence occurrenceFromJson(JSONObject o) {
        TaskOccurrence oc = new TaskOccurrence();
        oc.taskId = o.optLong("taskId");
        oc.occurrenceEpochDay = o.optLong("occurrenceEpochDay");
        oc.completed = o.optBoolean("completed");
        oc.completedAt = o.optLong("completedAt");
        return oc;
    }

    private static JSONObject noteToJson(Note n) throws Exception {
        JSONObject o = new JSONObject();
        o.put("id", n.id);
        o.put("title", n.title);
        o.put("content", n.content);
        o.put("itemsJson", n.itemsJson);
        o.put("type", n.type);
        o.put("color", n.color);
        o.put("labels", n.labels);
        o.put("pinned", n.pinned);
        o.put("archived", n.archived);
        o.put("deleted", n.deleted);
        o.put("reminderEpochMs", n.reminderEpochMs);
        o.put("createdAt", n.createdAt);
        o.put("modifiedAt", n.modifiedAt);
        return o;
    }

    private static Note noteFromJson(JSONObject o) {
        Note n = new Note();
        n.id = o.optLong("id");
        n.title = o.optString("title", "");
        n.content = o.optString("content", "");
        n.itemsJson = o.optString("itemsJson", "");
        n.type = o.optInt("type", Note.TYPE_TEXT);
        n.color = o.optString("color", "");
        n.labels = o.optString("labels", "");
        n.pinned = o.optBoolean("pinned");
        n.archived = o.optBoolean("archived");
        n.deleted = o.optBoolean("deleted");
        n.reminderEpochMs = o.optLong("reminderEpochMs");
        n.createdAt = o.optLong("createdAt");
        n.modifiedAt = o.optLong("modifiedAt");
        return n;
    }

    private static JSONObject focusToJson(FocusSession f) throws Exception {
        JSONObject o = new JSONObject();
        o.put("id", f.id);
        o.put("type", f.type);
        o.put("plannedMinutes", f.plannedMinutes);
        o.put("activeDurationMs", f.activeDurationMs);
        o.put("startedAt", f.startedAt);
        o.put("endedAt", f.endedAt);
        o.put("dayEpochDay", f.dayEpochDay);
        o.put("label", f.label);
        o.put("linkedTaskId", f.linkedTaskId);
        o.put("status", f.status);
        o.put("createdAt", f.createdAt);
        return o;
    }

    private static FocusSession focusFromJson(JSONObject o) {
        FocusSession f = new FocusSession();
        f.id = o.optLong("id");
        f.type = o.optInt("type", FocusSession.TYPE_FOCUS);
        f.plannedMinutes = o.optInt("plannedMinutes");
        f.activeDurationMs = o.optLong("activeDurationMs");
        f.startedAt = o.optLong("startedAt");
        f.endedAt = o.optLong("endedAt");
        f.dayEpochDay = o.optLong("dayEpochDay");
        f.label = o.optString("label", "");
        f.linkedTaskId = o.optLong("linkedTaskId");
        f.status = o.optInt("status", FocusSession.STATUS_COMPLETED);
        f.createdAt = o.optLong("createdAt");
        return f;
    }

    private static JSONObject categoryToJson(BudgetCategory c) throws Exception {
        JSONObject o = new JSONObject();
        o.put("id", c.id);
        o.put("name", c.name);
        o.put("kind", c.kind);
        o.put("iconKey", c.iconKey);
        o.put("order", c.order);
        o.put("archived", c.archived);
        o.put("createdAt", c.createdAt);
        return o;
    }

    private static BudgetCategory categoryFromJson(JSONObject o) {
        BudgetCategory c = new BudgetCategory();
        c.id = o.optLong("id");
        c.name = o.optString("name", "");
        c.kind = o.optInt("kind", BudgetCategory.KIND_SPEND);
        c.iconKey = o.optString("iconKey", "");
        c.order = o.optInt("order");
        c.archived = o.optBoolean("archived");
        c.createdAt = o.optLong("createdAt");
        return c;
    }

    private static JSONObject transactionToJson(Transaction t) throws Exception {
        JSONObject o = new JSONObject();
        o.put("id", t.id);
        o.put("type", t.type);
        o.put("amountPaise", t.amountPaise);
        o.put("categoryName", t.categoryName);
        o.put("dayEpochDay", t.dayEpochDay);
        o.put("description", t.description);
        o.put("paymentMethod", t.paymentMethod);
        o.put("notes", t.notes);
        o.put("linkedRecordId", t.linkedRecordId);
        o.put("linkKind", t.linkKind);
        o.put("createdAt", t.createdAt);
        o.put("updatedAt", t.updatedAt);
        return o;
    }

    private static Transaction transactionFromJson(JSONObject o) {
        Transaction t = new Transaction();
        t.id = o.optLong("id");
        t.type = o.optInt("type", Transaction.TYPE_EXPENSE);
        t.amountPaise = o.optLong("amountPaise");
        t.categoryName = o.optString("categoryName", "");
        t.dayEpochDay = o.optLong("dayEpochDay");
        t.description = o.optString("description", "");
        t.paymentMethod = o.optInt("paymentMethod", Transaction.PAY_UPI);
        t.notes = o.optString("notes", "");
        t.linkedRecordId = o.optLong("linkedRecordId");
        t.linkKind = o.optInt("linkKind");
        t.createdAt = o.optLong("createdAt");
        t.updatedAt = o.optLong("updatedAt");
        return t;
    }

    private static JSONObject itemToJson(GroceryItem i) throws Exception {
        JSONObject o = new JSONObject();
        o.put("id", i.id);
        o.put("name", i.name);
        o.put("category", i.category);
        o.put("createdAt", i.createdAt);
        return o;
    }

    private static GroceryItem itemFromJson(JSONObject o) {
        GroceryItem i = new GroceryItem();
        i.id = o.optLong("id");
        i.name = o.optString("name", "");
        i.category = o.optString("category", "");
        i.createdAt = o.optLong("createdAt");
        return i;
    }

    private static JSONObject purchaseToJson(GroceryPurchase p) throws Exception {
        JSONObject o = new JSONObject();
        o.put("id", p.id);
        o.put("itemId", p.itemId);
        o.put("brand", p.brand);
        o.put("packSize", p.packSize);
        o.put("unit", p.unit);
        o.put("packCount", p.packCount);
        o.put("pricePaise", p.pricePaise);
        o.put("purchaseDate", p.purchaseDate);
        o.put("timeOfDaySeconds", p.timeOfDaySeconds);
        o.put("store", p.store);
        o.put("paymentMethod", p.paymentMethod);
        o.put("notes", p.notes);
        o.put("createdAt", p.createdAt);
        return o;
    }

    private static GroceryPurchase purchaseFromJson(JSONObject o) {
        GroceryPurchase p = new GroceryPurchase();
        p.id = o.optLong("id");
        p.itemId = o.optLong("itemId");
        p.brand = o.optString("brand", "");
        p.packSize = o.optInt("packSize");
        p.unit = o.optInt("unit", GroceryPurchase.UNIT_PIECE);
        p.packCount = o.optInt("packCount", 1);
        p.pricePaise = o.optLong("pricePaise");
        p.purchaseDate = o.optLong("purchaseDate");
        p.timeOfDaySeconds = o.optInt("timeOfDaySeconds");
        p.store = o.optString("store", "");
        p.paymentMethod = o.optString("paymentMethod", "");
        p.notes = o.optString("notes", "");
        p.createdAt = o.optLong("createdAt");
        return p;
    }

    private static JSONObject routineToJson(Routine r) throws Exception {
        JSONObject o = new JSONObject();
        o.put("id", r.id);
        o.put("type", r.type);
        o.put("name", r.name);
        o.put("description", r.description);
        o.put("repeatMode", r.repeatMode);
        o.put("weekdays", r.weekdays);
        o.put("intervalDays", r.intervalDays);
        o.put("monthlyDay", r.monthlyDay);
        o.put("startDateEpochDay", r.startDateEpochDay);
        o.put("endDateEpochDay", r.endDateEpochDay);
        o.put("reminderTimesJson", r.reminderTimesJson);
        o.put("color", r.color);
        o.put("iconKey", r.iconKey);
        o.put("notes", r.notes);
        o.put("medicineName", r.medicineName);
        o.put("dosage", r.dosage);
        o.put("dosageUnit", r.dosageUnit);
        o.put("instructions", r.instructions);
        o.put("paused", r.paused);
        o.put("archived", r.archived);
        o.put("createdAt", r.createdAt);
        o.put("updatedAt", r.updatedAt);
        return o;
    }

    private static Routine routineFromJson(JSONObject o) {
        Routine r = new Routine();
        r.id = o.optLong("id");
        r.type = o.optInt("type", Routine.TYPE_HABIT);
        r.name = o.optString("name", "");
        r.description = o.optString("description", "");
        r.repeatMode = o.optInt("repeatMode", Routine.REP_DAILY);
        r.weekdays = o.optInt("weekdays");
        r.intervalDays = o.optInt("intervalDays", 1);
        r.monthlyDay = o.optInt("monthlyDay", 1);
        r.startDateEpochDay = o.optLong("startDateEpochDay");
        r.endDateEpochDay = o.optLong("endDateEpochDay");
        r.reminderTimesJson = o.optString("reminderTimesJson", "[]");
        r.color = o.optString("color", "");
        r.iconKey = o.optString("iconKey", "");
        r.notes = o.optString("notes", "");
        r.medicineName = o.optString("medicineName", "");
        r.dosage = o.optString("dosage", "");
        r.dosageUnit = o.optString("dosageUnit", "");
        r.instructions = o.optString("instructions", "");
        r.paused = o.optBoolean("paused");
        r.archived = o.optBoolean("archived");
        r.createdAt = o.optLong("createdAt");
        r.updatedAt = o.optLong("updatedAt");
        return r;
    }

    private static JSONObject occasionToJson(Occasion o) throws Exception {
        JSONObject j = new JSONObject();
        j.put("id", o.id);
        j.put("name", o.name);
        j.put("type", o.type);
        j.put("month", o.month);
        j.put("day", o.day);
        j.put("originalYear", o.originalYear);
        j.put("annuallyRecurring", o.annuallyRecurring);
        j.put("relationship", o.relationship);
        j.put("notes", o.notes);
        j.put("color", o.color);
        j.put("februaryRule", o.februaryRule);
        j.put("archived", o.archived);
        j.put("createdAt", o.createdAt);
        j.put("updatedAt", o.updatedAt);
        return j;
    }

    private static Occasion occasionFromJson(JSONObject o) {
        Occasion x = new Occasion();
        x.id = o.optLong("id");
        x.name = o.optString("name", "");
        x.type = o.optInt("type", Occasion.TYPE_BIRTHDAY);
        x.month = o.optInt("month");
        x.day = o.optInt("day");
        x.originalYear = o.optInt("originalYear");
        x.annuallyRecurring = o.optBoolean("annuallyRecurring", true);
        x.relationship = o.optString("relationship", "");
        x.notes = o.optString("notes", "");
        x.color = o.optString("color", "");
        x.februaryRule = o.optInt("februaryRule", Occasion.FEB29_USE_FEB28);
        x.archived = o.optBoolean("archived");
        x.createdAt = o.optLong("createdAt");
        x.updatedAt = o.optLong("updatedAt");
        return x;
    }

    private static JSONObject giftToJson(GiftPlan g) throws Exception {
        JSONObject o = new JSONObject();
        o.put("id", g.id);
        o.put("occasionId", g.occasionId);
        o.put("giftRequired", g.giftRequired);
        o.put("giftIdea", g.giftIdea);
        o.put("estimatedBudgetPaise", g.estimatedBudgetPaise);
        o.put("actualCostPaise", g.actualCostPaise);
        o.put("status", g.status);
        o.put("linkedTransactionId", g.linkedTransactionId);
        o.put("createdAt", g.createdAt);
        return o;
    }

    private static GiftPlan giftFromJson(JSONObject o) {
        GiftPlan g = new GiftPlan();
        g.id = o.optLong("id");
        g.occasionId = o.optLong("occasionId");
        g.giftRequired = o.optBoolean("giftRequired", true);
        g.giftIdea = o.optString("giftIdea", "");
        g.estimatedBudgetPaise = o.optLong("estimatedBudgetPaise");
        g.actualCostPaise = o.optLong("actualCostPaise");
        g.status = o.optInt("status", GiftPlan.STATUS_NOT_PLANNED);
        g.linkedTransactionId = o.optLong("linkedTransactionId");
        g.createdAt = o.optLong("createdAt");
        return g;
    }

    private static JSONObject profileToJson(UserProfile p) throws Exception {
        JSONObject o = new JSONObject();
        o.put("id", p.id);
        o.put("preferredName", p.preferredName);
        o.put("photo", p.photo);
        o.put("updatedAt", p.updatedAt);
        return o;
    }

    private static UserProfile profileFromJson(JSONObject o) {
        UserProfile p = new UserProfile();
        p.id = 1;
        p.preferredName = o.optString("preferredName", "");
        p.photo = o.optString("photo", "");
        p.updatedAt = o.optLong("updatedAt");
        return p;
    }

    // ------------------------------------------------------------------
    // JSON array -> entity list helpers
    // ------------------------------------------------------------------

    private static List<Task> tasksFromJson(JSONArray a) {
        List<Task> out = new ArrayList<>();
        if (a == null) {
            return out;
        }
        for (int i = 0; i < a.length(); i++) {
            try {
                out.add(taskFromJson(a.getJSONObject(i)));
            } catch (Exception ignored) {
            }
        }
        return out;
    }

    private static List<Subtask> subtasksFromJson(JSONArray a) {
        List<Subtask> out = new ArrayList<>();
        if (a == null) {
            return out;
        }
        for (int i = 0; i < a.length(); i++) {
            try {
                out.add(subtaskFromJson(a.getJSONObject(i)));
            } catch (Exception ignored) {
            }
        }
        return out;
    }

    private static List<TaskOccurrence> occsFromJson(JSONArray a) {
        List<TaskOccurrence> out = new ArrayList<>();
        if (a == null) {
            return out;
        }
        for (int i = 0; i < a.length(); i++) {
            try {
                out.add(occurrenceFromJson(a.getJSONObject(i)));
            } catch (Exception ignored) {
            }
        }
        return out;
    }

    private static List<Note> notesFromJson(JSONArray a) {
        List<Note> out = new ArrayList<>();
        if (a == null) {
            return out;
        }
        for (int i = 0; i < a.length(); i++) {
            try {
                out.add(noteFromJson(a.getJSONObject(i)));
            } catch (Exception ignored) {
            }
        }
        return out;
    }

    private static List<FocusSession> sessionsFromJson(JSONArray a) {
        List<FocusSession> out = new ArrayList<>();
        if (a == null) {
            return out;
        }
        for (int i = 0; i < a.length(); i++) {
            try {
                out.add(focusFromJson(a.getJSONObject(i)));
            } catch (Exception ignored) {
            }
        }
        return out;
    }

    private static List<BudgetCategory> catsFromJson(JSONArray a) {
        List<BudgetCategory> out = new ArrayList<>();
        if (a == null) {
            return out;
        }
        for (int i = 0; i < a.length(); i++) {
            try {
                out.add(categoryFromJson(a.getJSONObject(i)));
            } catch (Exception ignored) {
            }
        }
        return out;
    }

    private static List<Transaction> txsFromJson(JSONArray a) {
        List<Transaction> out = new ArrayList<>();
        if (a == null) {
            return out;
        }
        for (int i = 0; i < a.length(); i++) {
            try {
                out.add(transactionFromJson(a.getJSONObject(i)));
            } catch (Exception ignored) {
            }
        }
        return out;
    }

    private static List<GroceryItem> itemsFromJson(JSONArray a) {
        List<GroceryItem> out = new ArrayList<>();
        if (a == null) {
            return out;
        }
        for (int i = 0; i < a.length(); i++) {
            try {
                out.add(itemFromJson(a.getJSONObject(i)));
            } catch (Exception ignored) {
            }
        }
        return out;
    }

    private static List<GroceryPurchase> purchasesFromJson(JSONArray a) {
        List<GroceryPurchase> out = new ArrayList<>();
        if (a == null) {
            return out;
        }
        for (int i = 0; i < a.length(); i++) {
            try {
                out.add(purchaseFromJson(a.getJSONObject(i)));
            } catch (Exception ignored) {
            }
        }
        return out;
    }

    private static List<Routine> routinesFromJson(JSONArray a) {
        List<Routine> out = new ArrayList<>();
        if (a == null) {
            return out;
        }
        for (int i = 0; i < a.length(); i++) {
            try {
                out.add(routineFromJson(a.getJSONObject(i)));
            } catch (Exception ignored) {
            }
        }
        return out;
    }

    private static List<Occasion> occasionsFromJson(JSONArray a) {
        List<Occasion> out = new ArrayList<>();
        if (a == null) {
            return out;
        }
        for (int i = 0; i < a.length(); i++) {
            try {
                out.add(occasionFromJson(a.getJSONObject(i)));
            } catch (Exception ignored) {
            }
        }
        return out;
    }

    private static List<GiftPlan> giftsFromJson(JSONArray a) {
        List<GiftPlan> out = new ArrayList<>();
        if (a == null) {
            return out;
        }
        for (int i = 0; i < a.length(); i++) {
            try {
                out.add(giftFromJson(a.getJSONObject(i)));
            } catch (Exception ignored) {
            }
        }
        return out;
    }
}
