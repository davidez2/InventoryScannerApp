package com.inventory.scanner.data.csv

import com.inventory.scanner.data.model.InventoryItem
import java.io.InputStream
import java.nio.charset.Charset
import java.nio.charset.StandardCharsets

object CsvParser {

    private val EXPECTED_HEADERS = listOf(
        "מחסן",
        "תאור מחסן",
        "תעודה",
        "תאור פריט",
        "טבוע",
        "כתובת"
    )

    data class ParseResult(
        val items: List<InventoryItem>,
        val delimiter: Char,
        val headers: List<String>,
        val originalRowCount: Int
    )

    /**
     * Parses an input stream of CSV data.
     * Automatically detects UTF-8 with/without BOM, UTF-16LE/BE, Windows-1255 (Hebrew ANSI),
     * and delimiter (, ; or tab). Preserves exact row order.
     */
    fun parse(inputStream: InputStream, sessionId: Long = 1): ParseResult {
        val bytes = inputStream.readBytes()
        if (bytes.isEmpty()) {
            throw IllegalArgumentException("הקובץ ריק מנתונים")
        }

        val content = readStringWithAutoEncoding(bytes)
        if (content.isBlank()) {
            throw IllegalArgumentException("הקובץ ריק מנתונים")
        }

        // Auto-detect delimiter from the first line
        val firstLine = content.lineSequence().firstOrNull { it.isNotBlank() }
            ?: throw IllegalArgumentException("לא נמצאו שורות תקינות בקובץ")
        val detectedDelimiter = detectDelimiter(firstLine)

        // Parse content into rows handling quotes & newlines
        val parsedRows = parseCsvContent(content, detectedDelimiter)
        if (parsedRows.isEmpty()) {
            throw IllegalArgumentException("לא נמצאו שורות תקינות בקובץ")
        }

        // Check if the first row is a header row
        val firstRow = parsedRows.first()
        val hasHeader = isHeaderRow(firstRow)

        val headers = if (hasHeader) firstRow else EXPECTED_HEADERS
        val dataRows = if (hasHeader) parsedRows.drop(1) else parsedRows

        val items = mutableListOf<InventoryItem>()
        var rowIndex = 0

        for (row in dataRows) {
            if (row.isEmpty() || row.all { it.isBlank() }) continue

            // Pad row if it has fewer than 6 columns
            val paddedRow = ArrayList(row)
            while (paddedRow.size < 6) {
                paddedRow.add("")
            }

            // Schema: מחסן, תאור מחסן, תעודה, תאור פריט, טבוע, כתובת
            val warehouse = paddedRow[0].trim()
            val warehouseDesc = paddedRow[1].trim()
            val documentNumber = paddedRow[2].trim()
            val itemDescription = paddedRow[3].trim()
            val barcodeValue = paddedRow[4].trim()
            val address = paddedRow[5].trim()

            items.add(
                InventoryItem(
                    id = 0,
                    sessionId = sessionId,
                    rowIndex = rowIndex,
                    warehouse = warehouse,
                    warehouseDesc = warehouseDesc,
                    documentNumber = documentNumber,
                    itemDescription = itemDescription,
                    barcodeValue = barcodeValue,
                    address = address,
                    isUpdated = barcodeValue.isNotBlank()
                )
            )
            rowIndex++
        }

        return ParseResult(
            items = items,
            delimiter = detectedDelimiter,
            headers = headers,
            originalRowCount = items.size
        )
    }

    /**
     * Reads byte array with automatic charset detection:
     * - UTF-8 with BOM (0xEF, 0xBB, 0xBF)
     * - UTF-16LE with BOM (0xFF, 0xFE)
     * - UTF-16BE with BOM (0xFE, 0xFF)
     * - UTF-8 (valid multibyte / no replacement chars)
     * - Windows-1255 (Hebrew ANSI - default Excel CSV export on Hebrew Windows)
     * - ISO-8859-8
     */
    fun readStringWithAutoEncoding(bytes: ByteArray): String {
        if (bytes.isEmpty()) return ""

        // 1. Check BOM signatures
        if (bytes.size >= 3 && bytes[0] == 0xEF.toByte() && bytes[1] == 0xBB.toByte() && bytes[2] == 0xBF.toByte()) {
            return String(bytes, 3, bytes.size - 3, StandardCharsets.UTF_8)
        }
        if (bytes.size >= 2 && bytes[0] == 0xFF.toByte() && bytes[1] == 0xFE.toByte()) {
            return String(bytes, 2, bytes.size - 2, StandardCharsets.UTF_16LE)
        }
        if (bytes.size >= 2 && bytes[0] == 0xFE.toByte() && bytes[1] == 0xFF.toByte()) {
            return String(bytes, 2, bytes.size - 2, StandardCharsets.UTF_16BE)
        }

        // 2. Check if valid UTF-8 containing Hebrew letters (0xD7 0x80 .. 0xD7 0xAA) or valid UTF-8
        var containsValidUtf8Hebrew = false
        var hasUtf8InvalidBytes = false
        var i = 0
        while (i < bytes.size) {
            val b1 = bytes[i].toInt() and 0xFF
            if (b1 in 0xD7..0xD8 && i + 1 < bytes.size) {
                val b2 = bytes[i + 1].toInt() and 0xFF
                if (b2 in 0x80..0xBF) {
                    containsValidUtf8Hebrew = true
                    i += 2
                    continue
                }
            }
            if (b1 > 0x7F) {
                val length = when {
                    b1 and 0xE0 == 0xC0 -> 2
                    b1 and 0xF0 == 0xE0 -> 3
                    b1 and 0xF8 == 0xF0 -> 4
                    else -> 1
                }
                if (length == 1 || i + length > bytes.size) {
                    hasUtf8InvalidBytes = true
                    break
                }
                var isValidSeq = true
                for (j in 1 until length) {
                    val subByte = bytes[i + j].toInt() and 0xFF
                    if (subByte and 0xC0 != 0x80) {
                        isValidSeq = false
                        break
                    }
                }
                if (!isValidSeq) {
                    hasUtf8InvalidBytes = true
                    break
                }
                i += length
                continue
            }
            i++
        }

        if (containsValidUtf8Hebrew && !hasUtf8InvalidBytes) {
            return String(bytes, StandardCharsets.UTF_8)
        }

        // 3. Check for Windows-1255 Hebrew bytes (0xE0..0xFA) or UTF-8 invalid bytes
        var hasWin1255Hebrew = false
        for (b in bytes) {
            val u = b.toInt() and 0xFF
            if (u in 0xE0..0xFA) {
                hasWin1255Hebrew = true
                break
            }
        }

        if (hasWin1255Hebrew || hasUtf8InvalidBytes) {
            try {
                val win1255 = Charset.forName("windows-1255")
                val decoded = String(bytes, win1255)
                if (decoded.any { it in '\u05D0'..'\u05EA' }) {
                    return decoded
                }
            } catch (ignored: Exception) {
            }
        }

        // Fallback to UTF-8
        return String(bytes, StandardCharsets.UTF_8)
    }

    /**
     * Auto-detects whether comma (,), semicolon (;), or tab (\t) is used as the delimiter.
     */
    fun detectDelimiter(firstLine: String): Char {
        var commaCount = 0
        var semicolonCount = 0
        var tabCount = 0
        var inQuotes = false

        for (ch in firstLine) {
            when (ch) {
                '"' -> inQuotes = !inQuotes
                ',' -> if (!inQuotes) commaCount++
                ';' -> if (!inQuotes) semicolonCount++
                '\t' -> if (!inQuotes) tabCount++
            }
        }

        return when {
            tabCount > commaCount && tabCount > semicolonCount -> '\t'
            semicolonCount > commaCount -> ';'
            else -> ','
        }
    }

    /**
     * Determines whether the given row looks like the header row.
     */
    private fun isHeaderRow(row: List<String>): Boolean {
        if (row.size < 3) return false
        val cleanRow = row.map { it.trim().replace("\"", "").replace("\uFEFF", "") }

        val hebrewKeywords = listOf(
            "מחסן", "תאור", "תיאור", "תעודה", "מסמך", "פריט", "טבוע", "ברקוד", "סידורי", "סריאלי", "כתובת", "מיקום", "תא", "מקט"
        )

        val matches = cleanRow.count { col ->
            hebrewKeywords.any { kw -> col.contains(kw, ignoreCase = true) }
        }
        return matches >= 2
    }

    /**
     * Parses full CSV content handling quoted strings that may contain newlines or delimiters.
     */
    fun parseCsvContent(content: String, delimiter: Char): List<List<String>> {
        val result = mutableListOf<List<String>>()
        var currentRow = mutableListOf<String>()
        var currentField = StringBuilder()
        var inQuotes = false

        val text = content.replace("\r\n", "\n").replace("\r", "\n")
        var i = 0
        while (i < text.length) {
            val c = text[i]

            if (c == '"') {
                if (inQuotes && i + 1 < text.length && text[i + 1] == '"') {
                    currentField.append('"')
                    i++
                } else {
                    inQuotes = !inQuotes
                }
            } else if (c == delimiter && !inQuotes) {
                currentRow.add(currentField.toString())
                currentField = StringBuilder()
            } else if (c == '\n' && !inQuotes) {
                currentRow.add(currentField.toString())
                if (currentRow.any { it.isNotBlank() }) {
                    result.add(currentRow)
                }
                currentRow = mutableListOf()
                currentField = StringBuilder()
            } else {
                currentField.append(c)
            }
            i++
        }

        if (currentField.isNotEmpty() || currentRow.isNotEmpty()) {
            currentRow.add(currentField.toString())
            if (currentRow.any { it.isNotBlank() }) {
                result.add(currentRow)
            }
        }

        return result
    }
}
