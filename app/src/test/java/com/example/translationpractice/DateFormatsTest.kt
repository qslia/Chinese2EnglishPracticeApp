package com.example.translationpractice

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class DateFormatsTest {

    @Test
    fun acceptsValidDate() {
        assertTrue(DateFormats.isValidDate("2026-12-29"))
        assertTrue(DateFormats.isValidDate("2024-02-29"))
    }

    @Test
    fun rejectsBadFormat() {
        assertFalse(DateFormats.isValidDate(""))
        assertFalse(DateFormats.isValidDate("2026-1-1"))
        assertFalse(DateFormats.isValidDate("2026/12/29"))
        assertFalse(DateFormats.isValidDate("2026-12-29T00:00:00"))
    }

    @Test
    fun rejectsImpossibleDate() {
        assertFalse(DateFormats.isValidDate("2026-02-30"))
        assertFalse(DateFormats.isValidDate("2025-02-29"))
        assertFalse(DateFormats.isValidDate("2026-13-01"))
        assertFalse(DateFormats.isValidDate("2026-00-10"))
    }
}
