package com.inventory.scanner.data.model

enum class FilterType {
    ALL,        // הכל
    PENDING,    // ממתינים לסריקה (טבוע ריק)
    COMPLETED   // הושלמו (טבוע מלא)
}

data class InventorySession(
    val id: Long = 0,
    val fileName: String,
    val importedAt: Long = System.currentTimeMillis(),
    val lastModifiedAt: Long = System.currentTimeMillis(),
    val totalCount: Int = 0,
    val completedCount: Int = 0,
    val delimiter: Char = ',',
    val isActive: Boolean = true
)

sealed class ImportResult {
    data class Success(val session: InventorySession, val items: List<InventoryItem>) : ImportResult()
    data class Error(val message: String, val throwable: Throwable? = null) : ImportResult()
}

sealed class ExportResult {
    data class Success(val filePath: String, val fileName: String, val rowCount: Int) : ExportResult()
    data class Error(val message: String, val throwable: Throwable? = null) : ExportResult()
}
