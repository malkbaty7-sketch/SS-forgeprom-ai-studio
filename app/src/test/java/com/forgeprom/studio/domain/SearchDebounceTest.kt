package com.forgeprom.studio.domain

import com.forgeprom.studio.domain.SearchDebounce.debouncedQuery
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test

/** v1.8 — بحث مؤجل: لا ترشيح لكل حرف، ومسح فوري. */
@OptIn(ExperimentalCoroutinesApi::class)
class SearchDebounceTest {

    @Test
    fun rapidTypingEmitsOnlyFinalQueryAfterPause() = runTest {
        val source = MutableStateFlow("")
        val emitted = mutableListOf<String>()
        val job = launch { source.debouncedQuery().collect { emitted += it } }
        runCurrent()
        source.value = "م"
        advanceTimeBy(50); runCurrent()
        source.value = "مش"
        advanceTimeBy(50); runCurrent()
        source.value = "مشروع"
        advanceTimeBy(SearchDebounce.DEBOUNCE_MS - 1); runCurrent()
        assertEquals(listOf(""), emitted)
        advanceTimeBy(2); runCurrent()
        assertEquals(listOf("", "مشروع"), emitted)
        job.cancel()
    }

    @Test
    fun clearingQueryEmitsImmediately() = runTest {
        val source = MutableStateFlow("مشروع")
        val emitted = mutableListOf<String>()
        val job = launch { source.debouncedQuery().collect { emitted += it } }
        advanceTimeBy(SearchDebounce.DEBOUNCE_MS + 1); runCurrent()
        assertEquals(listOf("مشروع"), emitted)
        source.value = ""
        runCurrent()
        assertEquals(listOf("مشروع", ""), emitted)
        job.cancel()
    }

    @Test
    fun duplicateQueryDoesNotReemit() = runTest {
        val source = MutableStateFlow("بحث")
        val emitted = mutableListOf<String>()
        val job = launch { source.debouncedQuery().collect { emitted += it } }
        advanceTimeBy(SearchDebounce.DEBOUNCE_MS + 1); runCurrent()
        source.value = "بحث"
        advanceTimeBy(SearchDebounce.DEBOUNCE_MS + 1); runCurrent()
        assertEquals(listOf("بحث"), emitted)
        job.cancel()
    }
}
