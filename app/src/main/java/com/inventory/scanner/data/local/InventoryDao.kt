package com.inventory.scanner.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import kotlinx.coroutines.flow.Flow

@Dao
interface InventoryDao {

    @Query("SELECT * FROM inventory_sessions WHERE isActive = 1 ORDER BY lastModifiedAt DESC LIMIT 1")
    fun getActiveSession(): Flow<InventorySessionEntity?>

    @Query("SELECT * FROM inventory_sessions WHERE isActive = 1 ORDER BY lastModifiedAt DESC LIMIT 1")
    suspend fun getActiveSessionSync(): InventorySessionEntity?

    @Query("SELECT * FROM inventory_items WHERE sessionId = :sessionId ORDER BY rowIndex ASC")
    fun getItemsForSession(sessionId: Long): Flow<List<InventoryItemEntity>>

    @Query("SELECT * FROM inventory_items WHERE sessionId = :sessionId ORDER BY rowIndex ASC")
    suspend fun getItemsForSessionSync(sessionId: Long): List<InventoryItemEntity>

    @Query("SELECT * FROM inventory_items WHERE id = :itemId LIMIT 1")
    suspend fun getItemById(itemId: Long): InventoryItemEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSession(session: InventorySessionEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertItems(items: List<InventoryItemEntity>)

    @Query("UPDATE inventory_sessions SET isActive = 0")
    suspend fun deactivateAllSessions()

    @Query("UPDATE inventory_items SET barcodeValue = :newBarcode, isUpdated = 1, updatedAt = :updatedAt WHERE id = :itemId")
    suspend fun updateItemBarcodeInternal(itemId: Long, newBarcode: String, updatedAt: Long)

    @Query("SELECT COUNT(*) FROM inventory_items WHERE sessionId = :sessionId")
    suspend fun getTotalCount(sessionId: Long): Int

    @Query("SELECT COUNT(*) FROM inventory_items WHERE sessionId = :sessionId AND TRIM(barcodeValue) != ''")
    suspend fun getCompletedCount(sessionId: Long): Int

    @Query("UPDATE inventory_sessions SET totalCount = :total, completedCount = :completed, lastModifiedAt = :modifiedAt WHERE id = :sessionId")
    suspend fun updateSessionMetrics(sessionId: Long, total: Int, completed: Int, modifiedAt: Long)

    @Transaction
    suspend fun updateItemBarcode(sessionId: Long, itemId: Long, newBarcode: String) {
        val now = System.currentTimeMillis()
        updateItemBarcodeInternal(itemId, newBarcode.trim(), now)
        val total = getTotalCount(sessionId)
        val completed = getCompletedCount(sessionId)
        updateSessionMetrics(sessionId, total, completed, now)
    }

    @Query("DELETE FROM inventory_sessions WHERE id = :sessionId")
    suspend fun deleteSession(sessionId: Long)

    @Query("DELETE FROM inventory_sessions")
    suspend fun deleteAllSessions()
}
