package com.inventory.scanner.data.csv

import com.inventory.scanner.data.model.InventoryItem
import java.io.File
import java.io.FileOutputStream
import java.io.OutputStream
import java.io.OutputStreamWriter
import java.nio.charset.StandardCharsets
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object CsvExporter {

    // Exact required CSV schema:
    // מחסן, תאור מחסן, תעודה, תאור פריט, טבוע, כתובת
    val SCHEMA_COLUMNS = listOf(
        "מחסן",
        "תאור מחסן",
        "תעודה",
        "תאור פריט",
        "טבוע",
        "כתובת"
    )

    /**
     * Generates standard export file name: inventory_updated_YYYYMMDD_HHMM.csv
     */
    fun generateExportFileName(): String {
        val timestamp = SimpleDateFormat("yyyyMMdd_HHmm", Locale.US).format(Date())
        return "inventory_updated_$timestamp.csv"
    }

    /**
     * Exports inventory items to the target output stream using UTF-8 BOM.
     * Preserves exact 6-column order and original row sequence.
     */
    fun exportToStream(
        items: List<InventoryItem>,
        outputStream: OutputStream,
        delimiter: Char = ','
    ) {
        // 1. Write UTF-8 Byte Order Mark (BOM: 0xEF, 0xBB, 0xBF)
        // This ensures Microsoft Excel, Hebrew Windows, and ERPs open Hebrew text correctly.
        outputStream.write(byteArrayOf(0xEF.toByte(), 0xBB.toByte(), 0xBF.toByte()))

        val writer = OutputStreamWriter(outputStream, StandardCharsets.UTF_8).buffered()

        // 2. Write exact header line
        val headerLine = SCHEMA_COLUMNS.joinToString(delimiter.toString()) { escapeField(it, delimiter) }
        writer.write(headerLine)
        writer.write("\r\n")

        // 3. Write rows in original order
        val sortedItems = items.sortedBy { it.rowIndex }
        for (item in sortedItems) {
            val rowValues = listOf(
                item.warehouse,
                item.warehouseDesc,
                item.documentNumber,
                item.itemDescription,
                item.barcodeValue, // The updated טבוע
                item.address
            )
            val line = rowValues.joinToString(delimiter.toString()) { escapeField(it, delimiter) }
            writer.write(line)
            writer.write("\r\n")
        }

        writer.flush()
    }

    /**
     * Exports items to a local file in the app cache/export directory.
     */
    fun exportToFile(
        items: List<InventoryItem>,
        targetFile: File,
        delimiter: Char = ','
    ): File {
        targetFile.parentFile?.mkdirs()
        FileOutputStream(targetFile).use { fos ->
            exportToStream(items, fos, delimiter)
        }
        return targetFile
    }

    /**
     * Escapes a single CSV field value according to RFC 4180 rules:
     * - If field contains delimiter, quotes, or newlines, enclose in quotes
     * - Double any existing quotes ("" instead of ")
     */
    fun escapeField(value: String, delimiter: Char): String {
        val needsQuotes = value.contains(delimiter) ||
                value.contains('"') ||
                value.contains('\n') ||
                value.contains('\r')

        return if (needsQuotes) {
            "\"" + value.replace("\"", "\"\"") + "\""
        } else {
            value
        }
    }
}
