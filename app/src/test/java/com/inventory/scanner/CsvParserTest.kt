package com.inventory.scanner

import com.inventory.scanner.data.csv.CsvParser
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.ByteArrayInputStream
import java.nio.charset.Charset
import java.nio.charset.StandardCharsets

class CsvParserTest {

    @Test
    fun testCommaSeparatedCsvParsing() {
        val csvData = """
            מחסן,תאור מחסן,תעודה,תאור פריט,טבוע,כתובת
            101,מחסן ראשי,DOC-001,מחשב נייד לנובו,,A-12-3
            101,מחסן ראשי,DOC-002,מסך דל 27 אינץ',,B-04-1
            102,מחסן חלפים,DOC-003,מקלדת אלחוטית,7290012345678,C-01-2
        """.trimIndent()

        val inputStream = ByteArrayInputStream(csvData.toByteArray(StandardCharsets.UTF_8))
        val result = CsvParser.parse(inputStream)

        assertEquals(',', result.delimiter)
        assertEquals(3, result.items.size)

        // Item 1
        assertEquals("101", result.items[0].warehouse)
        assertEquals("מחסן ראשי", result.items[0].warehouseDesc)
        assertEquals("DOC-001", result.items[0].documentNumber)
        assertEquals("מחשב נייד לנובו", result.items[0].itemDescription)
        assertEquals("", result.items[0].barcodeValue)
        assertEquals("A-12-3", result.items[0].address)
        assertFalse(result.items[0].isCompleted)

        // Item 3 (pre-populated barcode)
        assertEquals("7290012345678", result.items[2].barcodeValue)
        assertTrue(result.items[2].isCompleted)
    }

    @Test
    fun testSemicolonSeparatedCsvParsing() {
        val csvData = """
            מחסן;תאור מחסן;תעודה;תאור פריט;טבוע;כתובת
            201;מרלוג צפון;DOC-900;עכבר אופטי;;D-02-1
            201;מרלוג צפון;DOC-901;אוזניות בלוטות';;D-02-2
        """.trimIndent()

        val inputStream = ByteArrayInputStream(csvData.toByteArray(StandardCharsets.UTF_8))
        val result = CsvParser.parse(inputStream)

        assertEquals(';', result.delimiter)
        assertEquals(2, result.items.size)
        assertEquals("מרלוג צפון", result.items[0].warehouseDesc)
        assertEquals("אוזניות בלוטות'", result.items[1].itemDescription)
    }

    @Test
    fun testUtf8WithBomParsing() {
        val bomBytes = byteArrayOf(0xEF.toByte(), 0xBB.toByte(), 0xBF.toByte())
        val csvText = "מחסן,תאור מחסן,תעודה,תאור פריט,טבוע,כתובת\n301,מחסן דרום,DOC-555,כבל רשת Cat6,,E-01"
        val textBytes = csvText.toByteArray(StandardCharsets.UTF_8)
        val fullBytes = bomBytes + textBytes

        val inputStream = ByteArrayInputStream(fullBytes)
        val result = CsvParser.parse(inputStream)

        assertEquals(1, result.items.size)
        assertEquals("301", result.items[0].warehouse)
        assertEquals("כבל רשת Cat6", result.items[0].itemDescription)
    }

    @Test
    fun testWindows1255HebrewParsing() {
        val win1255Charset = Charset.forName("windows-1255")
        val csvData = """
            מחסן,תאור מחסן,תעודה,תאור פריט,טבוע,כתובת
            105,מחסן מרכזי,DOC-888,מקלדת עברית,,F-05
        """.trimIndent()

        val inputStream = ByteArrayInputStream(csvData.toByteArray(win1255Charset))
        val result = CsvParser.parse(inputStream)

        assertEquals(1, result.items.size)
        assertEquals("מחסן מרכזי", result.items[0].warehouseDesc)
        assertEquals("מקלדת עברית", result.items[0].itemDescription)
    }

    @Test
    fun testQuotedFieldsWithCommas() {
        val csvData = """
            מחסן,תאור מחסן,תעודה,תאור פריט,טבוע,כתובת
            101,"מחסן ראשי, מרכז",DOC-123,"מקרן Full HD, כולל שלט",,A-01
        """.trimIndent()

        val inputStream = ByteArrayInputStream(csvData.toByteArray(StandardCharsets.UTF_8))
        val result = CsvParser.parse(inputStream)

        assertEquals(1, result.items.size)
        assertEquals("מחסן ראשי, מרכז", result.items[0].warehouseDesc)
        assertEquals("מקרן Full HD, כולל שלט", result.items[0].itemDescription)
    }
}
