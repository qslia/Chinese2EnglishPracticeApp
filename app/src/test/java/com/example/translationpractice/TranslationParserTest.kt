package com.example.translationpractice

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class TranslationParserTest {

    @Test
    fun parsesValidLinesAndIgnoresBlankLines() {
        val text = "你好|Hello\n\n 谢谢 | Thank you \r\n早上好|Good morning\n"

        val result = TranslationParser.parse(text)

        assertTrue(result.errors.isEmpty())
        assertEquals(
            listOf(
                Translation("你好", "Hello"),
                Translation("谢谢", "Thank you"),
                Translation("早上好", "Good morning"),
            ),
            result.entries,
        )
    }

    @Test
    fun reportsMissingSeparator() {
        val result = TranslationParser.parse("你好\n谢谢|Thank you")

        assertEquals(1, result.errors.size)
        assertEquals("第1行：缺少分隔符 |", result.errors[0])
        assertEquals(listOf(Translation("谢谢", "Thank you")), result.entries)
    }

    @Test
    fun reportsMultipleSeparators() {
        val result = TranslationParser.parse("你好|Hello|Hi")

        assertTrue(result.entries.isEmpty())
        assertEquals(listOf("第1行：只能包含一个分隔符 |"), result.errors)
    }

    @Test
    fun reportsEmptyChineseOrEnglish() {
        val result = TranslationParser.parse("|Hello\n你好|")

        assertTrue(result.entries.isEmpty())
        assertEquals(
            listOf("第1行：中文不能为空", "第2行：英文不能为空"),
            result.errors,
        )
    }

    @Test
    fun reportsCorrectLineNumbersWhenBlankLinesExist() {
        val result = TranslationParser.parse("\n\n错误行")

        assertEquals(listOf("第3行：缺少分隔符 |"), result.errors)
    }

    @Test
    fun emptyTextProducesNoEntriesAndNoErrors() {
        val result = TranslationParser.parse("  \n\n ")

        assertTrue(result.entries.isEmpty())
        assertTrue(result.errors.isEmpty())
    }

    @Test
    fun exportedTextRoundTripsThroughParser() {
        val entries = listOf(
            Translation("你好", "Hello"),
            Translation("谢谢", "Thank you"),
        )

        val text = TranslationParser.formatForExport(entries)

        assertEquals("你好|Hello\n谢谢|Thank you\n", text)
        val parsed = TranslationParser.parse(text)
        assertTrue(parsed.errors.isEmpty())
        assertEquals(entries, parsed.entries)
    }

    @Test
    fun exportOfEmptyListIsEmptyText() {
        assertEquals("", TranslationParser.formatForExport(emptyList()))
    }
}
