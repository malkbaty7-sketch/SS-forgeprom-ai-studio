package com.forgeprom.studio.ui.state

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.room.withTransaction
import com.forgeprom.studio.core.AppContainer
import com.forgeprom.studio.core.data.ProjectEntity
import com.forgeprom.studio.core.data.PromptEntity
import com.forgeprom.studio.domain.AspectRatio
import com.forgeprom.studio.domain.CameraMove
import com.forgeprom.studio.domain.CinematicPack
import com.forgeprom.studio.domain.CinematicPromptBuilder
import com.forgeprom.studio.domain.CinematicRequest
import com.forgeprom.studio.domain.CinematicTemplate
import com.forgeprom.studio.domain.ClipDuration
import com.forgeprom.studio.domain.EraSetting
import com.forgeprom.studio.domain.SceneLight
import com.forgeprom.studio.domain.SceneMood
import com.forgeprom.studio.domain.ShotType
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/**
 * R29 — حالة صانع برومبتات الفيديو السينمائي.
 * التوليد تجميع نصوص محلي فوري؛ الحفظ يعيد استخدام كيانات المشاريع
 * والموجهات القائمة بمعاملة واحدة، دون أي ترحيل قاعدة بيانات.
 */
class CinematicPromptViewModel(private val container: AppContainer) : ViewModel() {

    data class State(
        val ideaAr: String = "",
        val subjectEn: String = "",
        /** صار الوصف الإنجليزي بيد المستخدم فلا يطغى عليه اقتراح القاموس. */
        val subjectEdited: Boolean = false,
        val characterNameAr: String = "",
        val characterEn: String = "",
        val aspect: AspectRatio = AspectRatio.VERTICAL_9_16,
        val duration: ClipDuration = ClipDuration.S10,
        val shot: ShotType = ShotType.WIDE,
        val camera: CameraMove = CameraMove.PUSH_IN,
        val light: SceneLight = SceneLight.GOLDEN_HOUR,
        val era: EraSetting = EraSetting.ANCIENT_YEMEN,
        val mood: SceneMood = SceneMood.EPIC,
        val liveMotion: Boolean = true,
        val modestDress: Boolean = true,
        val noOnScreenText: Boolean = true,
        val voiceoverAr: String = "",
        val pack: CinematicPack? = null,
        val saving: Boolean = false,
        val savedProjectId: Long? = null,
        val error: String? = null
    )

    private val _state = MutableStateFlow(State())
    val state: StateFlow<State> = _state.asStateFlow()

    /** أي تعديل بعد التوليد يبطل الحزمة حتى لا تُحفظ نسخة قديمة بصمت. */
    private fun update(transform: (State) -> State) {
        _state.value = transform(_state.value).copy(pack = null, error = null)
    }

    fun onIdeaChange(value: String) = update { current ->
        val idea = value.take(CinematicRequest.IDEA_LIMIT)
        current.copy(
            ideaAr = idea,
            subjectEn = if (current.subjectEdited) {
                current.subjectEn
            } else {
                CinematicPromptBuilder.suggestSubjectEn(idea)
            }
        )
    }

    fun onSubjectChange(value: String) = update {
        it.copy(
            subjectEn = value.take(CinematicRequest.SUBJECT_LIMIT),
            subjectEdited = true
        )
    }

    /** إعادة اقتراح الوصف من القاموس بطلب صريح، حتى بعد تحريره يدويًا. */
    fun suggestSubject() = update {
        it.copy(
            subjectEn = CinematicPromptBuilder.suggestSubjectEn(it.ideaAr),
            subjectEdited = false
        )
    }

    fun onCharacterNameChange(value: String) = update {
        it.copy(characterNameAr = value.take(CinematicRequest.CHARACTER_NAME_LIMIT))
    }

    fun onCharacterChange(value: String) = update {
        it.copy(characterEn = value.take(CinematicRequest.CHARACTER_LIMIT))
    }

    fun onAspectChange(value: AspectRatio) = update { it.copy(aspect = value) }
    fun onDurationChange(value: ClipDuration) = update { it.copy(duration = value) }
    fun onShotChange(value: ShotType) = update { it.copy(shot = value) }
    fun onCameraChange(value: CameraMove) = update { it.copy(camera = value) }
    fun onLightChange(value: SceneLight) = update { it.copy(light = value) }
    fun onEraChange(value: EraSetting) = update { it.copy(era = value) }
    fun onMoodChange(value: SceneMood) = update { it.copy(mood = value) }
    fun onLiveMotionChange(value: Boolean) = update { it.copy(liveMotion = value) }
    fun onModestDressChange(value: Boolean) = update { it.copy(modestDress = value) }
    fun onNoOnScreenTextChange(value: Boolean) = update { it.copy(noOnScreenText = value) }

    fun onVoiceoverChange(value: String) = update {
        it.copy(voiceoverAr = value.take(CinematicRequest.VOICEOVER_LIMIT))
    }

    fun applyTemplate(template: CinematicTemplate) {
        val request = template.request
        _state.value = State(
            ideaAr = request.ideaAr,
            subjectEn = request.subjectEn,
            subjectEdited = true,
            characterNameAr = request.characterNameAr,
            characterEn = request.characterEn,
            aspect = request.aspect,
            duration = request.duration,
            shot = request.shot,
            camera = request.camera,
            light = request.light,
            era = request.era,
            mood = request.mood,
            liveMotion = request.liveMotion,
            modestDress = request.modestDress,
            noOnScreenText = request.noOnScreenText,
            voiceoverAr = request.voiceoverAr
        )
    }

    fun generate() {
        val current = _state.value
        if (current.ideaAr.isBlank()) {
            _state.value = current.copy(error = "اكتب فكرة المشهد أولًا أو اختر قالبًا جاهزًا")
            return
        }
        val request = CinematicRequest(
            ideaAr = current.ideaAr,
            subjectEn = current.subjectEn,
            characterNameAr = current.characterNameAr,
            characterEn = current.characterEn,
            aspect = current.aspect,
            duration = current.duration,
            shot = current.shot,
            camera = current.camera,
            light = current.light,
            era = current.era,
            mood = current.mood,
            liveMotion = current.liveMotion,
            modestDress = current.modestDress,
            noOnScreenText = current.noOnScreenText,
            voiceoverAr = current.voiceoverAr
        )
        _state.value = current.copy(
            pack = CinematicPromptBuilder.build(request),
            error = null
        )
    }

    /** حفظ الحزمة كمشروع سينمائي؛ يدخل المكتبة والبحث والنسخ الاحتياطي تلقائيًا. */
    fun saveToProject() {
        val current = _state.value
        val pack = current.pack ?: return
        if (current.saving) return
        _state.value = current.copy(saving = true, error = null)
        val name = "سينمائي — " + current.ideaAr.trim().replace("\n", " ").take(30)
        viewModelScope.launch {
            try {
                val projectId = container.db.withTransaction {
                    val id = container.db.projectDao().insert(
                        ProjectEntity(
                            name = name,
                            description = current.ideaAr.trim(),
                            kind = "cinematic",
                            tags = "سينمائي," + current.aspect.ratio
                        )
                    )
                    container.db.promptDao().insert(
                        PromptEntity(
                            projectId = id,
                            title = current.ideaAr.trim().replace("\n", " ").take(50),
                            content = pack.markdown,
                            language = "en",
                            goal = "cinematic-video",
                            tech = current.aspect.ratio + " · " + current.duration.seconds + "s"
                        )
                    )
                    id
                }
                container.logActivity("cinematic", "حفظ حزمة برومبت سينمائي في مشروع: " + name)
                _state.value = _state.value.copy(saving = false, savedProjectId = projectId)
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                _state.value = _state.value.copy(
                    saving = false,
                    error = "تعذّر حفظ المشروع؛ أعد المحاولة"
                )
            }
        }
    }

    /** بعد أن تنتقل الشاشة إلى المشروع المحفوظ، حتى لا يتكرر الانتقال. */
    fun consumeSavedProject() {
        _state.value = _state.value.copy(savedProjectId = null)
    }
}
