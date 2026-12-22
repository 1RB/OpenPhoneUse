package com.phoneuse.service

import kotlinx.coroutines.test.runTest
import org.junit.Assert.*
import org.junit.Test

class HintedTextTest {
    @Test fun discardedWriteOpensFieldAndRetriesOnceAfterFocus() = runTest {
        val events = mutableListOf<String>()
        var polls = 0
        assertTrue(setHintedText(
            "compact",
            write = { events.add("write $it") },
            retained = { events.add("read $it"); it == "editor" },
            open = { events.add("tap") },
            focused = { if (++polls == 1) null else "editor" },
            empty = { true },
        ))
        assertEquals(listOf("write compact", "read compact", "tap", "write editor", "read editor"), events)
        assertEquals(2, polls)
    }

    @Test fun retainedWriteDoesNotTap() = runTest {
        assertTrue(setHintedText(1, { true }, { true }, { error("tap") }, { null }, { true }))
    }

    @Test fun missingFocusOrAnExistingDraftPreventsASecondWrite() = runTest {
        for (focus in listOf(null, 2)) {
            val writes = mutableListOf<Int>()
            assertFalse(setHintedText(1, writes::add, { false }, { true }, { focus }, { false }))
            assertEquals(listOf(1), writes)
        }
    }

    @Test fun failedVerificationDoesNotRepeatTheWrite() = runTest {
        val writes = mutableListOf<Int>()
        assertFalse(setHintedText(1, writes::add, { false }, { true }, { 2 }, { true }))
        assertEquals(listOf(1, 2), writes)
    }
}
