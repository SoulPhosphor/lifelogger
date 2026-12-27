package com.datadragon.app.ui

import com.datadragon.app.ui.components.*
import java.time.LocalDate
import org.junit.Assert.*
import org.junit.Test

class ExportRangeTest {
    @Test fun includesBothDaysAndRejectsMissingOrReversedDates() {
        val day = LocalDate.of(2026, 12, 31)
        val range = ExportRange(RangeChoice.Between, from = day, to = day.plusDays(1))
        assertTrue(range.includes(day))
        assertTrue(range.includes(day.plusDays(1)))
        assertFalse(range.includes(day.plusDays(2)))
        assertFalse(range.includes(null))
        assertFalse(range.copy(to = null).valid)
        assertFalse(range.copy(to = day.minusDays(1)).valid)
    }

    @Test fun clearedParentKeepsItsOwnGroupAndExportsARoot() {
        val rows = listOf("A", "", " child", " sibling")
        fun pick(choice: RangeChoice) = ExportRange(choice, "1").listRows(
            rows, { it }, { if (it.startsWith(" ")) 1 else 0 }, { it.trim() })
        assertEquals(listOf("A"), pick(RangeChoice.First))
        assertEquals(listOf("child", " sibling"), pick(RangeChoice.Last))
    }

    @Test fun childrenStayWithParentsInBothDirections() {
        val rows = listOf("A", " a", "B", "C", " c")
        fun pick(choice: RangeChoice, n: String) =
            ExportRange(choice, n).items(rows) { if (it.startsWith(" ")) 1 else 0 }
        assertEquals(rows.take(2), pick(RangeChoice.First, "1"))
        assertEquals(rows.takeLast(2), pick(RangeChoice.Last, "1"))
        assertEquals(rows, pick(RangeChoice.Last, "9"))
        assertFalse(ExportRange(RangeChoice.Newest, "0").valid)
        assertFalse(ExportRange(RangeChoice.Oldest).valid)
    }
}
