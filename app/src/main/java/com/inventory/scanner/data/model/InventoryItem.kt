package com.inventory.scanner.data.model

/**
 * Represents a single row in the inventory CSV file.
 * Exact schema order:
 * 1. מחסן (warehouse)
 * 2. תאור מחסן (warehouseDesc)
 * 3. תעודה (documentNumber)
 * 4. תאור פריט (itemDescription)
 * 5. טבוע (barcodeValue / serial number) - Target column to populate
 * 6. כתובת (address / bin location)
 */
data class InventoryItem(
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
    val isCompleted: Boolean
        get() = barcodeValue.trim().isNotBlank()

    fun matchesQuery(query: String): Boolean {
        if (query.isBlank()) return true
        val cleanQuery = query.trim().lowercase()
        return itemDescription.lowercase().contains(cleanQuery) ||
                documentNumber.lowercase().contains(cleanQuery) ||
                address.lowercase().contains(cleanQuery) ||
                warehouse.lowercase().contains(cleanQuery) ||
                warehouseDesc.lowercase().contains(cleanQuery) ||
                barcodeValue.lowercase().contains(cleanQuery)
    }
}
