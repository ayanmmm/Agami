package com.agami.dailyplanner.data;

import android.content.Context;

import androidx.room.Database;
import androidx.room.Room;
import androidx.room.RoomDatabase;

import com.agami.dailyplanner.data.dao.BudgetDao;
import com.agami.dailyplanner.data.dao.FocusDao;
import com.agami.dailyplanner.data.dao.GroceryDao;
import com.agami.dailyplanner.data.dao.NoteDao;
import com.agami.dailyplanner.data.dao.OccasionDao;
import com.agami.dailyplanner.data.dao.ProfileDao;
import com.agami.dailyplanner.data.dao.RoutineDao;
import com.agami.dailyplanner.data.dao.TaskDao;
import com.agami.dailyplanner.data.entity.BudgetCategory;
import com.agami.dailyplanner.data.entity.BudgetMonth;
import com.agami.dailyplanner.data.entity.FocusSession;
import com.agami.dailyplanner.data.entity.GiftPlan;
import com.agami.dailyplanner.data.entity.GroceryItem;
import com.agami.dailyplanner.data.entity.GroceryPurchase;
import com.agami.dailyplanner.data.entity.Note;
import com.agami.dailyplanner.data.entity.Occasion;
import com.agami.dailyplanner.data.entity.Routine;
import com.agami.dailyplanner.data.entity.RoutineOccurrence;
import com.agami.dailyplanner.data.entity.Subtask;
import com.agami.dailyplanner.data.entity.Task;
import com.agami.dailyplanner.data.entity.TaskOccurrence;
import com.agami.dailyplanner.data.entity.Transaction;
import com.agami.dailyplanner.data.entity.UserProfile;

@Database(
        entities = {
                Task.class, TaskOccurrence.class, Subtask.class,
                Note.class,
                FocusSession.class,
                BudgetMonth.class, BudgetCategory.class, Transaction.class,
                GroceryItem.class, GroceryPurchase.class,
                Routine.class, RoutineOccurrence.class,
                Occasion.class, GiftPlan.class,
                UserProfile.class
        },
        version = 1,
        exportSchema = false)
public abstract class AgamiDatabase extends RoomDatabase {

    public abstract TaskDao taskDao();
    public abstract NoteDao noteDao();
    public abstract FocusDao focusDao();
    public abstract BudgetDao budgetDao();
    public abstract GroceryDao groceryDao();
    public abstract RoutineDao routineDao();
    public abstract OccasionDao occasionDao();
    public abstract ProfileDao profileDao();

    public static final String DB_NAME = "agami.db";
    private static volatile AgamiDatabase INSTANCE;

    public static synchronized AgamiDatabase get(Context context) {
        if (INSTANCE == null) {
            INSTANCE = Room.databaseBuilder(context.getApplicationContext(),
                    AgamiDatabase.class, DB_NAME)
                    .fallbackToDestructiveMigration()
                    .allowMainThreadQueries()
                    .build();
        }
        return INSTANCE;
    }
}
