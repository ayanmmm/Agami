package com.agami.dailyplanner.data.dao;

import androidx.lifecycle.LiveData;
import androidx.room.Dao;
import androidx.room.Delete;
import androidx.room.Insert;
import androidx.room.Query;
import androidx.room.Update;

import com.agami.dailyplanner.data.entity.BudgetCategory;
import com.agami.dailyplanner.data.entity.BudgetMonth;
import com.agami.dailyplanner.data.entity.Transaction;

import java.util.List;

@Dao
public interface BudgetDao {

    // Categories
    @Query("SELECT * FROM budget_categories WHERE archived = 0 ORDER BY kind ASC, `order` ASC, name ASC")
    LiveData<List<BudgetCategory>> activeCategories();

    @Query("SELECT * FROM budget_categories WHERE archived = 0 ORDER BY kind ASC, `order` ASC, name ASC")
    List<BudgetCategory> activeCategoriesSync();

    @Query("SELECT * FROM budget_categories ORDER BY kind ASC, `order` ASC, name ASC")
    LiveData<List<BudgetCategory>> allCategories();

    @Query("SELECT * FROM budget_categories WHERE id = :id LIMIT 1")
    BudgetCategory categorySync(long id);

    @Insert
    long insertCategory(BudgetCategory c);

    @Insert
    void insertCategories(List<BudgetCategory> c);

    @Update
    int updateCategory(BudgetCategory c);

    @Delete
    int deleteCategory(BudgetCategory c);

    @Query("SELECT COUNT(*) FROM transactions WHERE categoryName = :name AND type = :kind")
    int categoryUsage(String name, int kind);

    // Months
    @Query("SELECT * FROM budget_months WHERE year = :year AND month = :month LIMIT 1")
    BudgetMonth monthSync(int year, int month);

    @Insert
    long insertMonth(BudgetMonth m);

    @Update
    int updateMonth(BudgetMonth m);

    @Query("UPDATE budget_months SET plannedIncomePaise = :paise, plannedSavingsPaise = :savings, updatedAt = :now WHERE year = :year AND month = :month")
    int updateMonthPlan(int year, int month, long paise, long savings, long now);

    // Transactions
    @Query("SELECT * FROM transactions WHERE dayEpochDay >= :from AND dayEpochDay < :to ORDER BY dayEpochDay DESC, id DESC")
    LiveData<List<Transaction>> transactionsIn(long from, long to);

    @Query("SELECT * FROM transactions WHERE dayEpochDay >= :from AND dayEpochDay < :to ORDER BY dayEpochDay DESC, id DESC")
    List<Transaction> transactionsInRange(long from, long to);

    @Query("SELECT * FROM transactions WHERE linkedRecordId = :id LIMIT 1")
    Transaction transactionByLink(long id);

    @Query("SELECT * FROM transactions WHERE id = :id LIMIT 1")
    Transaction transactionSync(long id);

    @Query("SELECT SUM(amountPaise) FROM transactions WHERE dayEpochDay >= :from AND dayEpochDay < :to AND type = :type")
    LiveData<Long> sumTypeIn(long from, long to, int type);

    @Query("SELECT SUM(amountPaise) FROM transactions WHERE dayEpochDay >= :from AND dayEpochDay < :to AND type = :type AND categoryName = :cat")
    LiveData<Long> sumCategoryIn(long from, long to, int type, String cat);

    @Insert
    long insertTransaction(Transaction t);

    @Update
    int updateTransaction(Transaction t);

    @Delete
    int deleteTransaction(Transaction t);

    @Query("DELETE FROM transactions WHERE id = :id")
    int deleteTransactionById(long id);
}
