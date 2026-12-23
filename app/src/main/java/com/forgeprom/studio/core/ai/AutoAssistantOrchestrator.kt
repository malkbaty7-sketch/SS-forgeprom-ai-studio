package com.forgeprom.studio.core.ai

import com.forgeprom.studio.core.security.ApiKeyStore
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.collect

/** Outcome of an orchestrated generation call. */
sealed interface OrchestratorResult {
    data class Success(
        val text: String,
        val connectionId: String,
        val connectionName: String,
        val model: String,
        val switchedFromModel: String? = null,
        val failoverNoticeAr: String? = null,
        val receipt: RequestReceipt? = null
    ) : OrchestratorResult

    /**
     * Generation failed AFTER partial text was already emitted.
     * Partial text is preserved so the user can tap "المتابعة بنموذج بديل"
     * without duplicating or garbling the response.
     */
    data class PartialInterrupted(
        val partialText: String,
        val failedConnectionId: String,
        val failedModelLabel: String,
        val errorMessageAr: String,
        val hasAlternative: Boolean,
        val receipt: RequestReceipt? = null
    ) : OrchestratorResult

    data class Failure(
        val kind: ProviderFailureKind,
        val messageAr: String,
        val receipt: RequestReceipt? = null
    ) : OrchestratorResult
}

/**
 * Coordinates manual selection and safe Auto-Assistant failover with:
 * - Strict Free-Only policy enforcement (UNKNOWN and PAID excluded).
 * - Bounded transient retries and loop prevention.
 * - Continuity handoff packet injection when switching models.
 * - Partial-response preservation on mid-stream interruption.
 */
class AutoAssistantOrchestrator(
    private val connectionStore: ProviderConnectionStore,
    private val apiKeyStore: ApiKeyStore,
    private val transport: ProviderExecutionTransport,
    private val metricsStore: ProviderMetricsStore? = null,
    private val usageTracker: DailyUsageTracker? = null,
    private val maxTransientRetries: Int = 1,
    private val maxFailoverHops: Int = 5
) {
    companion object {
        const val FAILOVER_NOTICE_AR =
            "تعذّر الاستمرار مع النموذج الحالي. جارٍ المتابعة باستخدام البديل المسموح مع نقل سياق المحادثة."
    }

    /**
     * Returns eligible connections for Auto-Assistant mode in strict user priority order.
     */
    fun eligibleAutoCandidates(
        policy: ProviderRoutingPolicy = connectionStore.state.value.routingPolicy,
        excludeConnectionIds: Set<String> = emptySet()
    ): List<ProviderConnection> {
        return connectionStore.listConnections()
            .asSequence()
            .filter { it.enabled }
            .filter { it.allowAutoFailover }
            .filter { it.id !in excludeConnectionIds }
            .filter { it.isEligibleForPolicy(policy) }
            .filter { !it.requiresKey || apiKeyStore.hasConnectionKey(it.id) }
            .filter { usageTracker == null || !usageTracker.isOverBudget(it.id) }
            .sortedWith(compareBy<ProviderConnection> { it.priority }.thenBy { it.createdAt })
            .take(maxFailoverHops)
            .toList()
    }

    /**
     * Executes a request according to current chat mode (MANUAL or AUTO).
     */
    suspend fun execute(
        request: GenerationRequest,
        continuity: ContinuitySnapshot? = null,
        modeOverride: ChatSelectionMode? = null,
        manualConnectionIdOverride: String? = null,
        manualModelOverride: String? = null,
        excludeConnectionIds: Set<String> = emptySet(),
        onProgressDelta: ((String) -> Unit)? = null,
        onFailoverNotice: ((String) -> Unit)? = null
    ): OrchestratorResult {
        val hubState = connectionStore.state.value
        val mode = modeOverride ?: hubState.chatSelectionMode

        return when (mode) {
            ChatSelectionMode.MANUAL -> executeManual(
                request = request,
                connectionId = manualConnectionIdOverride ?: hubState.selectedConnectionId,
                modelOverride = manualModelOverride ?: hubState.selectedModelId,
                onProgressDelta = onProgressDelta
            )
            ChatSelectionMode.AUTO -> executeAuto(
                request = request,
                continuity = continuity,
                policy = hubState.routingPolicy,
                excludeConnectionIds = excludeConnectionIds,
                onProgressDelta = onProgressDelta,
                onFailoverNotice = onFailoverNotice
            )
        }
    }

    /**
     * Resumes an interrupted partial response using the next eligible alternative model,
     * attaching the continuity handoff packet with the preserved partial draft.
     */
    suspend fun resumeWithAlternative(
        originalRequest: GenerationRequest,
        continuity: ContinuitySnapshot,
        failedConnectionId: String,
        onProgressDelta: ((String) -> Unit)? = null,
        onFailoverNotice: ((String) -> Unit)? = null
    ): OrchestratorResult {
        val handoffRequest = attachHandoff(originalRequest, continuity)
        return executeAuto(
            request = handoffRequest,
            continuity = continuity,
            policy = connectionStore.state.value.routingPolicy,
            excludeConnectionIds = setOf(failedConnectionId),
            onProgressDelta = onProgressDelta,
            onFailoverNotice = onFailoverNotice,
            alreadySwitchedFrom = continuity.lastModelLabel.ifBlank { failedConnectionId }
        )
    }

    private suspend fun executeManual(
        request: GenerationRequest,
        connectionId: String,
        modelOverride: String,
        onProgressDelta: ((String) -> Unit)?
    ): OrchestratorResult {
        val conn = connectionStore.getConnection(connectionId)
            ?: return OrchestratorResult.Failure(
                ProviderFailureKind.MODEL_UNAVAILABLE,
                "لم يُحدَّد اتصال صالح. اختر اتصالاً من مركز المزوّدين."
            )
        if (!conn.enabled) {
            return OrchestratorResult.Failure(
                ProviderFailureKind.DISABLED_CONNECTION,
                ProviderFailureKind.DISABLED_CONNECTION.defaultMessageAr
            )
        }
        val key = apiKeyStore.connectionKey(conn.id)
        if (conn.requiresKey && key.isBlank()) {
            return OrchestratorResult.Failure(
                ProviderFailureKind.AUTH_INVALID,
                "مفتاح API غير مضبوط للاتصال «${conn.name}»."
            )
        }
        val model = modelOverride.ifBlank { conn.defaultModel }
        val attempt = runSingleConnection(conn, key, model, request, onProgressDelta)
        val receipt = RequestReceipt(listOfNotNull(attempt.receiptAttempt), switched = false)
        return when (attempt) {
            is AttemptOutcome.Succeeded -> {
                connectionStore.updateHealth(conn.id, ConnectionHealth.HEALTHY)
                OrchestratorResult.Success(
                    text = attempt.text,
                    connectionId = conn.id,
                    connectionName = conn.name,
                    model = model,
                    receipt = receipt
                )
            }
            is AttemptOutcome.PartialFailed -> {
                connectionStore.updateHealth(conn.id, attempt.kind.health, attempt.messageAr)
                val hasAlt = eligibleAutoCandidates(excludeConnectionIds = setOf(conn.id)).isNotEmpty()
                OrchestratorResult.PartialInterrupted(
                    partialText = attempt.partialText,
                    failedConnectionId = conn.id,
                    failedModelLabel = "${conn.name} ($model)",
                    errorMessageAr = attempt.messageAr,
                    hasAlternative = hasAlt,
                    receipt = receipt
                )
            }
            is AttemptOutcome.Failed -> {
                connectionStore.updateHealth(conn.id, attempt.kind.health, attempt.messageAr)
                OrchestratorResult.Failure(attempt.kind, attempt.messageAr, receipt)
            }
        }
    }

    private suspend fun executeAuto(
        request: GenerationRequest,
        continuity: ContinuitySnapshot?,
        policy: ProviderRoutingPolicy,
        excludeConnectionIds: Set<String>,
        onProgressDelta: ((String) -> Unit)?,
        onFailoverNotice: ((String) -> Unit)?,
        alreadySwitchedFrom: String? = null
    ): OrchestratorResult {
        val candidates = eligibleAutoCandidates(policy, excludeConnectionIds)
        if (candidates.isEmpty()) {
            val reason = if (policy == ProviderRoutingPolicy.FREE_ONLY) {
                "لا يوجد بديل مجاني مفعّل ومسموح به للتوجيه التلقائي. فعّل اتصالاً مجانياً أو عدّل سياسة التوجيه من مركز المزوّدين."
            } else {
                "لا يوجد اتصال مفعّل ومسموح به للتوجيه التلقائي. أضف اتصالاً وفعّل خيار «السماح كبديل تلقائي»."
            }
            return OrchestratorResult.Failure(ProviderFailureKind.MODEL_UNAVAILABLE, reason)
        }

        val attemptedIds = mutableSetOf<String>()
        var switchedFrom: String? = alreadySwitchedFrom
        var lastFailure: AttemptOutcome.Failed? = null
        val receiptAttempts = mutableListOf<ReceiptAttempt>()
        fun receipt(stoppedForPaidSafety: Boolean = false) = RequestReceipt(
            attempts = receiptAttempts.toList(),
            switched = switchedFrom != null || receiptAttempts.size > 1,
            stoppedForPaidSafety = stoppedForPaidSafety
        )

        for ((index, conn) in candidates.withIndex()) {
            if (!attemptedIds.add(conn.id)) continue
            val key = apiKeyStore.connectionKey(conn.id)
            val model = conn.defaultModel

            val effectiveRequest = if (index > 0 && continuity != null) {
                attachHandoff(request, continuity)
            } else {
                request
            }

            if (index > 0) {
                onFailoverNotice?.invoke(FAILOVER_NOTICE_AR)
            }

            val attempt = runWithBoundedRetries(conn, key, model, effectiveRequest, onProgressDelta, receiptAttempts)
            when (attempt) {
                is AttemptOutcome.Succeeded -> {
                    connectionStore.updateHealth(conn.id, ConnectionHealth.HEALTHY)
                    return OrchestratorResult.Success(
                        text = attempt.text,
                        connectionId = conn.id,
                        connectionName = conn.name,
                        model = model,
                        switchedFromModel = switchedFrom,
                        failoverNoticeAr = if (switchedFrom != null) FAILOVER_NOTICE_AR else null,
                        receipt = receipt()
                    )
                }
                is AttemptOutcome.PartialFailed -> {
                    connectionStore.updateHealth(conn.id, attempt.kind.health, attempt.messageAr)
                    val remainingAlts = candidates.drop(index + 1).isNotEmpty()
                    return OrchestratorResult.PartialInterrupted(
                        partialText = attempt.partialText,
                        failedConnectionId = conn.id,
                        failedModelLabel = "${conn.name} ($model)",
                        errorMessageAr = attempt.messageAr,
                        hasAlternative = remainingAlts,
                        receipt = receipt()
                    )
                }
                is AttemptOutcome.Failed -> {
                    connectionStore.updateHealth(conn.id, attempt.kind.health, attempt.messageAr)
                    lastFailure = attempt
                    // Never hide config/auth/safety/protocol errors by silently failing over.
                    if (!attempt.kind.failoverEligible) {
                        return OrchestratorResult.Failure(attempt.kind, attempt.messageAr, receipt())
                    }
                    // v2.0 — لا إعادة إرسال صامتة لطلب غامض المصير لدى
                    // مزوّد مدفوع/مجهول الكلفة: قد تكون الفوترة بدأت.
                    if (!SafeSwitchPolicy.mayFailoverAfter(conn, attempt.kind)) {
                        return OrchestratorResult.Failure(
                            attempt.kind,
                            attempt.messageAr + " " + SafeSwitchPolicy.AMBIGUOUS_PAID_NOTICE_AR,
                            receipt(stoppedForPaidSafety = true)
                        )
                    }
                    if (switchedFrom == null) {
                        switchedFrom = "${conn.name} ($model)"
                    }
                }
            }
        }

        val finalError = lastFailure
        return OrchestratorResult.Failure(
            kind = finalError?.kind ?: ProviderFailureKind.SERVICE_UNAVAILABLE,
            messageAr = "تعذّر الاستمرار مع جميع البدائل المسموح بها. ${finalError?.messageAr.orEmpty()}".trim(),
            receipt = receipt()
        )
    }

    private suspend fun runWithBoundedRetries(
        conn: ProviderConnection,
        key: String,
        model: String,
        request: GenerationRequest,
        onProgressDelta: ((String) -> Unit)?,
        receiptAttempts: MutableList<ReceiptAttempt>
    ): AttemptOutcome {
        var retries = 0
        while (true) {
            val outcome = runSingleConnection(conn, key, model, request, onProgressDelta)
            outcome.receiptAttempt?.let { receiptAttempts.add(it) }
            if (outcome is AttemptOutcome.Failed &&
                SafeSwitchPolicy.mayRetrySameConnection(conn, outcome.kind) &&
                retries < maxTransientRetries
            ) {
                retries++
                continue
            }
            return outcome
        }
    }

    private suspend fun runSingleConnection(
        conn: ProviderConnection,
        key: String,
        model: String,
        request: GenerationRequest,
        onProgressDelta: ((String) -> Unit)?
    ): AttemptOutcome {
        val partial = StringBuilder()
        var completedText: String? = null
        val startedAt = System.currentTimeMillis()
        return try {
            transport.stream(conn, key, model, request).collect { event ->
                when (event) {
                    is GenerationEvent.TextDelta -> {
                        partial.append(event.text)
                        onProgressDelta?.invoke(event.text)
                    }
                    is GenerationEvent.Completed -> {
                        completedText = event.text
                    }
                }
            }
            val finalText = (completedText ?: partial.toString()).trim()
            if (finalText.isBlank()) {
                metricsStore?.recordFailure(conn.id)
                AttemptOutcome.Failed(
                    ProviderFailureKind.PROTOCOL_INCOMPATIBLE, "لم يُرجع المزوّد نصاً.",
                    receiptAttempt(conn, model, "رد فارغ", startedAt, request, 0)
                )
            } else {
                metricsStore?.recordSuccess(conn.id, System.currentTimeMillis() - startedAt)
                val estTokens = RequestReceipt.estimateTokens(request.instruction.length, finalText.length)
                usageTracker?.recordUsage(conn.id, estTokens)
                AttemptOutcome.Succeeded(
                    finalText,
                    receiptAttempt(conn, model, "نجاح", startedAt, request, finalText.length)
                )
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Throwable) {
            metricsStore?.recordFailure(conn.id)
            val kind = ProviderErrorClassifier.classifyThrowable(e)
            val msg = e.message?.takeIf { it.isNotBlank() } ?: kind.defaultMessageAr
            val receipt = receiptAttempt(
                conn, model, "فشل: " + kind.name, startedAt, request, partial.length
            )
            if (partial.isNotEmpty()) {
                AttemptOutcome.PartialFailed(partial.toString(), kind, msg, receipt)
            } else {
                AttemptOutcome.Failed(kind, msg, receipt)
            }
        }
    }

    private fun receiptAttempt(
        conn: ProviderConnection,
        model: String,
        outcomeAr: String,
        startedAt: Long,
        request: GenerationRequest,
        responseChars: Int
    ): ReceiptAttempt = ReceiptAttempt(
        connectionName = conn.name,
        model = model,
        costTier = conn.costTier,
        outcomeAr = outcomeAr,
        durationMs = (System.currentTimeMillis() - startedAt).coerceAtLeast(0L),
        estimatedTokens = RequestReceipt.estimateTokens(request.instruction.length, responseChars)
    )

    private fun attachHandoff(
        request: GenerationRequest,
        continuity: ContinuitySnapshot
    ): GenerationRequest {
        val handoff = ContinuityPacketBuilder.buildHandoffPrompt(
            snapshot = continuity,
            currentRequest = request.instruction,
            recentTurns = request.conversationHistory
        )
        val mergedSystem = buildString {
            if (!request.assistantSystemInstruction.isNullOrBlank()) {
                appendLine(request.assistantSystemInstruction)
                appendLine()
            }
            append(handoff)
        }
        return request.copy(assistantSystemInstruction = mergedSystem)
    }

    private sealed interface AttemptOutcome {
        val receiptAttempt: ReceiptAttempt?
        data class Succeeded(
            val text: String,
            override val receiptAttempt: ReceiptAttempt? = null
        ) : AttemptOutcome
        data class PartialFailed(
            val partialText: String,
            val kind: ProviderFailureKind,
            val messageAr: String,
            override val receiptAttempt: ReceiptAttempt? = null
        ) : AttemptOutcome
        data class Failed(
            val kind: ProviderFailureKind,
            val messageAr: String,
            override val receiptAttempt: ReceiptAttempt? = null
        ) : AttemptOutcome
    }
}
