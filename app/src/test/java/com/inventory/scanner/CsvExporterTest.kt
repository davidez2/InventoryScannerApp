package com.inventory.scanner

import com.inventory.scanner.data.csv.CsvExporter
import com.inventory.scanner.data.csv.CsvParser
import com.inventory.scanner.data.model.InventoryItem
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.nio.charset.StandardCharsets

class CsvExporterTest {

    @Test
    fun testExportWithUtf8BomAndExactSchema() {
        val items = listOf(
            InventoryItem(
                id = 1,
                sessionId = 1,
                rowIndex = 0,
                warehouse = "101",
                warehouseDesc = "מחסן ראשי",
                documentNumber = "DOC-001",
                itemDescription = "מחשב נייד לנובו",
                barcodeValue = "SN-LEN-998822",
                address = "A-12-3"
            ),
            InventoryItem(
                id = 2,
                sessionId = 1,
                rowIndex = 1,
                warehouse = "101",
                warehouseDesc = "מחסן ראשי",
                documentNumber = "DOC-002",
                itemDescription = "מסך דל 27, דגם UltraSharp",
                barcodeValue = "SN-DELL-554411",
                address = "B-04-1"
            )
        )

        val outputStream = ByteArrayOutputStream()
        CsvExporter.exportToStream(items, outputStream, delimiter = ',')
        val outputBytes = outputStream.toByteArray()

        // 1. Verify UTF-8 BOM bytes at offset 0..2
        assertEquals(0xEF.toByte(), outputBytes[0])
        assertEquals(0xBB.toByte(), outputBytes[1])
        assertEquals(0xBF.toByte(), outputBytes[2])

        // 2. Parse exported result back and verify content and schema
        val contentBytes = outputBytes.copyOfRange(3, outputBytes.size)
        val contentString = String(contentBytes, StandardCharsets.UTF_8)
        val lines = contentString.trim().split("\r\n")

        // Check header
        assertEquals("מחסן,תאור מחסן,תעודה,תאור פריט,טבוע,כתובת", lines[0])

        // Check Row 1
        assertEquals("101,מחסן ראשי,DOC-001,מחשב נייד לנובו,SN-LEN-998822,A-12-3", lines[1])

        // Check Row 2 (itemDescription with comma is quoted)
        assertEquals("101,מחסן ראשי,DOC-002,\"מסך דל 27, דגם UltraSharp\",SN-DELL-554411,B-04-1", lines[2])
    }
}
