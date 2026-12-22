package com.forgeprom.studio.ui.state

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.forgeprom.studio.core.AppContainer
import com.forgeprom.studio.core.ai.GenerationRequest
import com.forgeprom.studio.core.ai.generationContext
import com.forgeprom.studio.core.common.UiState
import com.forgeprom.studio.domain.AnalysisDraft
import com.forgeprom.studio.domain.ClarifyingQuestion
import com.forgeprom.studio.domain.ClarifyingQuestions
import com.forgeprom.studio.domain.Critique
import com.forgeprom.studio.domain.PlatformPack
import com.forgeprom.studio.domain.QuestionOption
import com.forgeprom.studio.domain.IdeaAnalyzer
import com.forgeprom.studio.domain.PromptBuilder
import com.forgeprom.studio.domain.QualityChecker
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/** Owns the analysis → generation → quality pipeline and streaming output. */
class GenerationViewModel(private val container: AppContainer) : ViewModel() {

    data class State(
        val draft: AnalysisDraft? = null,
        val prompt: String = "",
        val generation: UiState<String> = UiState.Empty,
        val error: String? = null,
        /** True exactly once when a completed result is ready to open. */
        val resultPending: Boolean = false,
        /** v1.8 — أسئلة مؤثرة لم تُجب بعد، وتنبيهات تناقض، وحزمة منصة اختيارية. */
        val questions: List<ClarifyingQuestion> = emptyList(),
        val contradictions: List<String> = emptyList(),
        val platformPack: PlatformPack = PlatformPack.NONE
    )

    private val _state = MutableStateFlow(State())
    val state: StateFlow<State> = _state.asStateFlow()
    private var generationJob: Job? = null
    private var lastLanguage = com.forgeprom.studio.core.settings.PromptLanguage.AR

    fun analyze(idea: String, goal: String, tech: String) {
        val draft = IdeaAnalyzer.analyze(idea, goal, tech)
        container.session.clear()
        container.session.draft = draft
        container.session.sourceInstruction = idea
        container.session.goal = goal
        container.session.tech = tech
        _state.value = State(
            draft = draft,
            questions = ClarifyingQuestions.forIdea(idea, draft),
            contradictions = ClarifyingQuestions.contradictions(idea)
        )
        container.logActivity("analyze", draft.summary)
    }

    /** إجابة سؤال مؤثر: تغيّر قسمها المستهدف في المسودة فورًا. */
    fun answerQuestion(question: ClarifyingQuestion, option: QuestionOption) {
        val current = _state.value
        val draft = current.draft ?: return
        _state.value = current.copy(
            draft = ClarifyingQuestions.apply(draft, question, option),
            questions = current.questions.filterNot { it.id == question.id }
        )
    }

    /** تخطي سؤال بافتراض معلن يظهر في افتراضات المسودة. */
    fun skipQuestion(question: ClarifyingQuestion) {
        val current = _state.value
        val draft = current.draft ?: return
        _state.value = current.copy(
            draft = ClarifyingQuestions.skip(draft, question),
            questions = current.questions.filterNot { it.id == question.id }
        )
    }

    fun setPlatformPack(pack: PlatformPack) {
        _state.value = _state.value.copy(platformPack = pack)
    }

    fun updateSummary(summary: String) {
        val current = _state.value.draft ?: return
        _state.value = _state.value.copy(draft = current.copy(summary = summary))
    }

    /** Rehydrate state when another feature (image analysis) populated the session. */
    fun loadFromSession() {
        val draft = container.session.draft ?: return
        _state.value = State(draft = draft, prompt = container.session.promptText)
    }

    /** Fresh create flow: clear the previous local/cloud result for this VM. */
    fun reset() {
        generationJob?.cancel()
        container.session.clear()
        _state.value = State()
    }

    fun generate(language: com.forgeprom.studio.core.settings.PromptLanguage) {
        val draft = _state.value.draft ?: return
        lastLanguage = language
        generationJob?.cancel()
        generationJob = viewModelScope.launch {
            _state.value = _state.value.copy(generation = UiState.Loading, error = null)
            try {
                val engine = container.engines.defaultForTask("general")
                if (!engine.isLocal && container.engines.cloudGate().isFailure) {
                    error("موافقة السحابة غير ممنوحة")
                }
                val request = GenerationRequest(
                    instruction = container.session.sourceInstruction,
                    goal = container.session.goal,
                    tech = container.session.tech,
                    projectContext = container.session.imageAnalysis?.generationContext().orEmpty(),
                    promptLanguage = language,
                    isImageInspired = container.session.isImageInspired,
                    uiSpec = container.session.imageAnalysis?.ui
                )
                val text = StringBuilder()
                engine.stream(request).collect { event ->
                    when (event) {
                        is com.forgeprom.studio.core.ai.GenerationEvent.TextDelta -> {
                            text.append(event.text)
                            _state.value = _state.value.copy(generation = UiState.Content(text.toString(), refreshing = true))
                        }
                        is com.forgeprom.studio.core.ai.GenerationEvent.Completed -> {
                            text.clear()
                            text.append(event.text)
                        }
                    }
                }
                finalize(draft, text.toString())
            } catch (e: kotlinx.coroutines.CancellationException) {
                throw e
            } catch (e: Exception) {
                // Honest fallback: preserve the local-first path when a cloud
                // provider cannot serve the request.
                val local = PromptBuilder.build(
                    draft, container.session.tech, language, container.session.isImageInspired,
                    container.session.imageAnalysis?.ui
                )
                _state.value = _state.value.copy(
                    error = "تعذر المحرك الافتراضي (" + (e.message ?: "") + ") — تم التوليد بالمحرك المحلي القاعدي."
                )
                finalize(draft, local)
            }
        }
    }

    private fun finalize(draft: AnalysisDraft, rawPromptText: String) {
        // حزمة المنصة ملحق اختياري يُضاف مرة واحدة قبل فحص الجودة والحفظ.
        val promptText = _state.value.platformPack.appendTo(rawPromptText, lastLanguage)
        val report = QualityChecker.check(promptText, draft, container.session.isImageInspired)
        val fixed = if (report.score < 70) PromptBuilder.autoFix(promptText, report.missing) else promptText
        val fixedReport = QualityChecker.check(fixed, draft, container.session.isImageInspired)
        container.session.draft = draft
        container.session.promptText = fixed
        container.session.report = fixedReport
        container.session.critique = Critique.critique(draft, fixedReport)
        container.logActivity("generate", "توليد موجه — جودة " + fixedReport.score + "/100")
        _state.value = _state.value.copy(
            draft = draft,
            prompt = fixed,
            generation = UiState.Content(fixed),
            error = _state.value.error,
            resultPending = true
        )
    }

    fun consumeResultNavigation() {
        _state.value = _state.value.copy(resultPending = false)
    }

    fun dismissError() {
        _state.value = _state.value.copy(error = null)
    }
}
