package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.example.data.model.CartItemEntity
import com.example.data.model.MenuItemEntity
import com.example.data.model.OrderTicketEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface BiteQrDao {

    @Query("SELECT * FROM menu_items ORDER BY isFeatured DESC, id ASC")
    fun observeMenuItems(): Flow<List<MenuItemEntity>>

    @Query("SELECT COUNT(*) FROM menu_items")
    suspend fun getMenuItemCount(): Int

    @Query("SELECT * FROM menu_items WHERE UPPER(sku) = UPPER(:sku) LIMIT 1")
    suspend fun getMenuItemBySku(sku: String): MenuItemEntity?

    @Query("SELECT * FROM menu_items WHERE id = :id LIMIT 1")
    suspend fun getMenuItemById(id: Long): MenuItemEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMenuItems(items: List<MenuItemEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMenuItem(item: MenuItemEntity): Long

    @Update
    suspend fun updateMenuItem(item: MenuItemEntity)

    @Query("UPDATE menu_items SET isAvailable = :isAvailable WHERE id = :id")
    suspend fun setMenuItemAvailability(id: Long, isAvailable: Boolean)

    @Query("DELETE FROM menu_items WHERE id = :id")
    suspend fun deleteMenuItem(id: Long)

    @Query("SELECT * FROM cart_items ORDER BY id DESC")
    fun observeCartItems(): Flow<List<CartItemEntity>>

    @Query("SELECT * FROM cart_items")
    suspend fun getCartItemsSnapshot(): List<CartItemEntity>

    @Query(
        "SELECT * FROM cart_items WHERE UPPER(sku) = UPPER(:sku) AND modifier = :modifier AND tableTag = :tableTag LIMIT 1"
    )
    suspend fun findMatchingCartItem(sku: String, modifier: String, tableTag: String): CartItemEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCartItem(item: CartItemEntity): Long

    @Update
    suspend fun updateCartItem(item: CartItemEntity)

    @Query("DELETE FROM cart_items WHERE id = :id")
    suspend fun deleteCartItem(id: Long)

    @Query("DELETE FROM cart_items")
    suspend fun clearCart()

    @Query("SELECT * FROM order_tickets ORDER BY createdAtMillis DESC")
    fun observeOrderTickets(): Flow<List<OrderTicketEntity>>

    @Query("SELECT COUNT(*) FROM order_tickets")
    suspend fun getOrderCount(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertOrderTicket(ticket: OrderTicketEntity): Long

    @Query("UPDATE order_tickets SET status = :status WHERE id = :id")
    suspend fun updateOrderStatus(id: Long, status: String)

    @Query("DELETE FROM order_tickets WHERE id = :id")
    suspend fun deleteOrderTicket(id: Long)

    @Query("DELETE FROM order_tickets WHERE status = 'Completed'")
    suspend fun clearCompletedOrders()

    @Query("SELECT * FROM shopkeeper_account WHERE id = 1 LIMIT 1")
    fun observeShopkeeperAccount(): Flow<com.example.data.model.ShopkeeperAccountEntity?>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertShopkeeperAccount(account: com.example.data.model.ShopkeeperAccountEntity)
}
