package com.inventory.scanner.data.repository

import android.content.Context
import com.inventory.scanner.data.csv.CsvExporter
import com.inventory.scanner.data.csv.CsvParser
import com.inventory.scanner.data.local.InventoryDao
import com.inventory.scanner.data.local.InventoryItemEntity
import com.inventory.scanner.data.local.InventorySessionEntity
import com.inventory.scanner.data.model.ExportResult
import com.inventory.scanner.data.model.ImportResult
import com.inventory.scanner.data.model.InventoryItem
import com.inventory.scanner.data.model.InventorySession
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import java.io.File
import java.io.InputStream
import java.io.OutputStream

class InventoryRepository(
    private val dao: InventoryDao
) {
    /**
     * Flow of current active session.
     */
    val activeSession: Flow<InventorySession?> = dao.getActiveSession()
        .map { it?.toModel() }

    /**
     * Flow of items for the currently active session, ordered by original row index.
     */
    val activeItems: Flow<List<InventoryItem>> = dao.getActiveSession()
        .flatMapLatest { sessionEntity ->
            if (sessionEntity != null) {
                dao.getItemsForSession(sessionEntity.id).map { list ->
                    list.map { it.toModel() }
                }
            } else {
                flowOf(emptyList())
            }
        }

    /**
     * Imports CSV from an input stream, saves into Room database as the new active session,
     * deactivating any previous sessions.
     */
    suspend fun importCsv(
        inputStream: InputStream,
        fileName: String
    ): ImportResult = withContext(Dispatchers.IO) {
        try {
            val parseResult = CsvParser.parse(inputStream)

            if (parseResult.items.isEmpty()) {
                return@withContext ImportResult.Error("קובץ ה-CSV אינו מכיל פריטים")
            }

            // Deactivate existing sessions
            dao.deactivateAllSessions()

            val now = System.currentTimeMillis()
            val completedCount = parseResult.items.count { it.isCompleted }

            // Create new session entity
            val sessionEntity = InventorySessionEntity(
                fileName = fileName,
                importedAt = now,
                lastModifiedAt = now,
                totalCount = parseResult.items.size,
                completedCount = completedCount,
                delimiter = parseResult.delimiter.toString(),
                isActive = true
            )
            val sessionId = dao.insertSession(sessionEntity)

            // Map and insert items preserving exact row order
            val itemEntities = parseResult.items.map { item ->
                InventoryItemEntity(
                    sessionId = sessionId,
                    rowIndex = item.rowIndex,
                    warehouse = item.warehouse,
                    warehouseDesc = item.warehouseDesc,
                    documentNumber = item.documentNumber,
                    itemDescription = item.itemDescription,
                    barcodeValue = item.barcodeValue,
                    address = item.address,
                    isUpdated = item.barcodeValue.isNotBlank(),
                    updatedAt = now
                )
            }
            dao.insertItems(itemEntities)

            val session = sessionEntity.copy(id = sessionId).toModel()
            ImportResult.Success(session, parseResult.items)
        } catch (e: Exception) {
            ImportResult.Error(e.message ?: "שגיאה לא ידועה בייבוא הקובץ", e)
        }
    }

    /**
     * Updates the barcode (טבוע) value for a specific item.
     */
    suspend fun updateBarcode(
        sessionId: Long,
        itemId: Long,
        newBarcode: String
    ) = withContext(Dispatchers.IO) {
        dao.updateItemBarcode(sessionId, itemId, newBarcode)
    }

    /**
     * Clears current session or deactivates it.
     */
    suspend fun resetSession() = withContext(Dispatchers.IO) {
        dao.deactivateAllSessions()
    }

    /**
     * Exports active session directly into an OutputStream (e.g., SAF CreateDocument).
     */
    suspend fun exportToStream(
        outputStream: OutputStream,
        delimiter: Char? = null
    ): ExportResult = withContext(Dispatchers.IO) {
        try {
            val activeSessionEntity = dao.getActiveSessionSync()
                ?: return@withContext ExportResult.Error("אין קובץ מלאי פעיל לייצוא")

            val items = dao.getItemsForSessionSync(activeSessionEntity.id).map { it.toModel() }
            val chosenDelimiter = delimiter ?: (activeSessionEntity.delimiter.firstOrNull() ?: ',')

            CsvExporter.exportToStream(items, outputStream, chosenDelimiter)
            ExportResult.Success(
                filePath = "",
                fileName = CsvExporter.generateExportFileName(),
                rowCount = items.size
            )
        } catch (e: Exception) {
            ExportResult.Error(e.message ?: "שגיאה בייצוא הנתונים", e)
        }
    }

    /**
     * Exports active session to an internal cache file for sharing via FileProvider.
     */
    suspend fun exportToCacheFile(
        context: Context,
        delimiter: Char? = null
    ): ExportResult = withContext(Dispatchers.IO) {
        try {
            val activeSessionEntity = dao.getActiveSessionSync()
                ?: return@withContext ExportResult.Error("אין קובץ מלאי פעיל לייצוא")

            val items = dao.getItemsForSessionSync(activeSessionEntity.id).map { it.toModel() }
            val chosenDelimiter = delimiter ?: (activeSessionEntity.delimiter.firstOrNull() ?: ',')

            val exportDir = File(context.cacheDir, "exports")
            exportDir.mkdirs()

            val fileName = CsvExporter.generateExportFileName()
            val targetFile = File(exportDir, fileName)

            CsvExporter.exportToFile(items, targetFile, chosenDelimiter)

            ExportResult.Success(
                filePath = targetFile.absolutePath,
                fileName = fileName,
                rowCount = items.size
            )
        } catch (e: Exception) {
            ExportResult.Error(e.message ?: "שגיאה ביצירת קובץ שיתוף", e)
        }
    }
}
