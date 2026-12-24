package com.agami.dailyplanner.data.dao;

import androidx.lifecycle.LiveData;
import androidx.room.Dao;
import androidx.room.Delete;
import androidx.room.Insert;
import androidx.room.Query;
import androidx.room.Update;

import com.agami.dailyplanner.data.entity.GroceryItem;
import com.agami.dailyplanner.data.entity.GroceryPurchase;

import java.util.List;

@Dao
public interface GroceryDao {

    // Items
    @Query("SELECT * FROM grocery_items ORDER BY name ASC")
    LiveData<List<GroceryItem>> items();

    @Query("SELECT * FROM grocery_items ORDER BY name ASC")
    List<GroceryItem> itemsSync();

    @Query("SELECT * FROM grocery_items WHERE name = :name LIMIT 1")
    GroceryItem itemByNameSync(String name);

    @Insert
    long insertItem(GroceryItem item);

    @Query("UPDATE grocery_items SET name = :name, category = :cat WHERE id = :id")
    int renameItem(long id, String name, String cat);

    // Purchases
    @Query("SELECT * FROM grocery_purchases WHERE itemId = :itemId ORDER BY purchaseDate DESC, timeOfDaySeconds DESC, id DESC")
    LiveData<List<GroceryPurchase>> purchasesForItem(long itemId);

    @Query("SELECT * FROM grocery_purchases WHERE itemId = :itemId ORDER BY purchaseDate DESC, timeOfDaySeconds DESC, id DESC")
    List<GroceryPurchase> purchasesForItemSync(long itemId);

    @Query("SELECT * FROM grocery_purchases ORDER BY purchaseDate DESC, timeOfDaySeconds DESC, id DESC LIMIT :limit")
    List<GroceryPurchase> recentPurchases(int limit);

    @Insert
    long insertPurchase(GroceryPurchase p);

    @Update
    int updatePurchase(GroceryPurchase p);

    @Delete
    int deletePurchase(GroceryPurchase p);

    @Query("DELETE FROM grocery_purchases WHERE itemId = :itemId")
    int deletePurchasesForItem(long itemId);
}
