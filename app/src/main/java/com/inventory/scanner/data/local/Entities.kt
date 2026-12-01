package com.inventory.scanner.data.local

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import com.inventory.scanner.data.model.InventoryItem
import com.inventory.scanner.data.model.InventorySession

@Entity(tableName = "inventory_sessions")
data class InventorySessionEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val fileName: String,
    val importedAt: Long = System.currentTimeMillis(),
    val lastModifiedAt: Long = System.currentTimeMillis(),
    val totalCount: Int = 0,
    val completedCount: Int = 0,
    val delimiter: String = ",",
    val isActive: Boolean = true
) {
    fun toModel(): InventorySession {
        return InventorySession(
            id = id,
            fileName = fileName,
            importedAt = importedAt,
            lastModifiedAt = lastModifiedAt,
            totalCount = totalCount,
            completedCount = completedCount,
            delimiter = delimiter.firstOrNull() ?: ',',
            isActive = isActive
        )
    }

    companion object {
        fun fromModel(model: InventorySession): InventorySessionEntity {
            return InventorySessionEntity(
                id = model.id,
                fileName = model.fileName,
                importedAt = model.importedAt,
                lastModifiedAt = model.lastModifiedAt,
                totalCount = model.totalCount,
                completedCount = model.completedCount,
                delimiter = model.delimiter.toString(),
                isActive = model.isActive
            )
        }
    }
}

@Entity(
    tableName = "inventory_items",
    foreignKeys = [
        ForeignKey(
            entity = InventorySessionEntity::class,
            parentColumns = ["id"],
            childColumns = ["sessionId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [
        Index("sessionId"),
        Index("rowIndex")
    ]
)
data class InventoryItemEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val sessionId: Long,
    val rowIndex: Int,
    val warehouse: String,
    val warehouseDesc: String,
    val documentNumber: String,
    val itemDescription: String,
    val barcodeValue: String,
    val address: String,
    val isUpdated: Boolean = barcodeValue.isNotBlank(),
    val updatedAt: Long = System.currentTimeMillis()
) {
    fun toModel(): InventoryItem {
        return InventoryItem(
            id = id,
            sessionId = sessionId,
            rowIndex = rowIndex,
            warehouse = warehouse,
            warehouseDesc = warehouseDesc,
            documentNumber = documentNumber,
            itemDescription = itemDescription,
            barcodeValue = barcodeValue,
            address = address,
            isUpdated = isUpdated,
            updatedAt = updatedAt
        )
    }

    companion object {
        fun fromModel(model: InventoryItem): InventoryItemEntity {
            return InventoryItemEntity(
                id = model.id,
                sessionId = model.sessionId,
                rowIndex = model.rowIndex,
                warehouse = model.warehouse,
                warehouseDesc = model.warehouseDesc,
                documentNumber = model.documentNumber,
                itemDescription = model.itemDescription,
                barcodeValue = model.barcodeValue,
                address = model.address,
                isUpdated = model.isUpdated,
                updatedAt = model.updatedAt
            )
        }
    }
}
