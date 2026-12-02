package com.forgeprom.studio.core.common

import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs

class UiStateTest {
    @Test
    fun exposesLoadingThenContent() = runTest {
        val states = mutableListOf<UiState<List<Int>>>()
        flowOf(listOf(1)).asUiState<List<Int>>().collect { states += it }
        assertEquals(UiState.Loading, states.first())
        assertEquals(UiState.Content(listOf(1)), states.last())
    }

    @Test
    fun mapsEmptyAndErrorsExplicitly() = runTest {
        assertIs<UiState.Empty>(flowOf(emptyList<Int>()).asUiState<List<Int>> { it.isEmpty() }.first { it !is UiState.Loading })
        val failed = flowOf(1).asUiState<Int>().first { it is UiState.Content }
        assertEquals(1, failed.valueOrNull())
    }
}
