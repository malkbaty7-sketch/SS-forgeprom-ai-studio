package com.forgeprom.studio.domain

import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged

/**
 * v1.8 — بحث لا يعيد الترشيح مع كل حرف: مهلة قصيرة بعد توقف الكتابة،
 * وإلغاء فوري عند مسح الاستعلام حتى لا يتأخر إظهار القائمة الكاملة.
 */
object SearchDebounce {
    const val DEBOUNCE_MS = 200L

    @OptIn(FlowPreview::class, ExperimentalCoroutinesApi::class)
    fun Flow<String>.debouncedQuery(): Flow<String> =
        debounce { query -> if (query.isBlank()) 0L else DEBOUNCE_MS }
            .distinctUntilChanged()
}
