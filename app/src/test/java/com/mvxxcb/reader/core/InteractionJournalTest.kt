package com.mvxxcb.reader.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

/** 交互轨迹环形日志（2.1.2）：容量/顺序/清空 */
class InteractionJournalTest {

    @Before
    fun setUp() {
        InteractionJournal.clear()
    }

    @Test
    fun `dump 按记录顺序返回`() {
        InteractionJournal.record("CAT", "click chapter=800")
        InteractionJournal.record("NAV", "reader ch=800")
        InteractionJournal.record("VM", "cstart center=800")
        val entries = InteractionJournal.dump()
        assertEquals(3, entries.size)
        assertTrue(entries[0].contains("[CAT] click chapter=800"))
        assertTrue(entries[1].contains("[NAV] reader ch=800"))
        assertTrue(entries[2].contains("[VM] cstart center=800"))
    }

    @Test
    fun `超出容量丢弃最旧_保留最近400条`() {
        repeat(450) { i -> InteractionJournal.record("T", "event=$i") }
        val entries = InteractionJournal.dump()
        assertEquals(400, entries.size)
        assertTrue(entries.first().contains("event=50"))
        assertTrue(entries.last().contains("event=449"))
    }

    @Test
    fun `clear 清空轨迹`() {
        InteractionJournal.record("T", "x")
        InteractionJournal.clear()
        assertTrue(InteractionJournal.dump().isEmpty())
    }
}