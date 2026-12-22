package com.forgeprom.studio.ui.state

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.room.withTransaction
import com.forgeprom.studio.core.AppContainer
import com.forgeprom.studio.core.data.CinematicEpisodeEntity
import com.forgeprom.studio.core.data.ProjectEntity
import com.forgeprom.studio.core.data.PromptEntity
import com.forgeprom.studio.domain.AspectRatio
import com.forgeprom.studio.domain.CharacterCard
import com.forgeprom.studio.domain.EpisodeBoard
import com.forgeprom.studio.domain.EpisodePackCodec
import com.forgeprom.studio.domain.StoryboardShot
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
        // v1.8 — بطاقات محفوظة ولوحة لقطات الحلقة
        val wardrobeEn: String = "",
        val visualReference: String = "",
        val characters: List<CharacterCard> = emptyList(),
        val selectedCharacterId: Long = 0,
        val episodeTitle: String = "",
        val targetSeconds: Int = EpisodeBoard.DEFAULT_TARGET_SECONDS,
        val boardShots: List<StoryboardShot> = emptyList(),
        val savedEpisodes: List<CinematicEpisodeEntity> = emptyList(),
        val boardMessage: String? = null,
        val saving: Boolean = false,
        val savedProjectId: Long? = null,
        val error: String? = null
    )

    private val _state = MutableStateFlow(State())
    val state: StateFlow<State> = _state.asStateFlow()

    init {
        viewModelScope.launch {
            container.cinematicBoards.characters().collect { cards ->
                _state.value = _state.value.copy(characters = cards)
            }
        }
        viewModelScope.launch {
            container.cinematicBoards.episodes().collect { episodes ->
                _state.value = _state.value.copy(savedEpisodes = episodes)
            }
        }
        // تعبئة من مشهد مكتوب في المحرر إن وُجدت، مرة واحدة.
        container.session.cinematicPrefill?.let { prefill ->
            container.session.cinematicPrefill = null
            _state.value = _state.value.copy(
                ideaAr = prefill.ideaAr,
                subjectEn = prefill.subjectEn,
                subjectEdited = prefill.subjectEn.isNotBlank(),
                characterNameAr = prefill.characterNameAr,
                voiceoverAr = prefill.voiceoverAr
            )
        }
    }

    val board: EpisodeBoard
        get() = EpisodeBoard(
            title = _state.value.episodeTitle.ifBlank { "حلقة سينمائية" },
            aspect = _state.value.aspect,
            targetSeconds = _state.value.targetSeconds,
            shots = _state.value.boardShots,
            characters = _state.value.characters.filter { card ->
                _state.value.boardShots.any { it.characterCardId == card.id }
            }
        )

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
        val keep = _state.value
        _state.value = State(
            characters = keep.characters,
            selectedCharacterId = keep.selectedCharacterId,
            episodeTitle = keep.episodeTitle,
            targetSeconds = keep.targetSeconds,
            boardShots = keep.boardShots,
            savedEpisodes = keep.savedEpisodes,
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

    fun onWardrobeChange(value: String) = update {
        it.copy(wardrobeEn = value.take(CharacterCard.WARDROBE_LIMIT))
    }

    fun onVisualReferenceChange(value: String) = update {
        it.copy(visualReference = value.take(CharacterCard.REFERENCE_LIMIT))
    }

    fun onEpisodeTitleChange(value: String) {
        _state.value = _state.value.copy(
            episodeTitle = value.take(EpisodeBoard.TITLE_LIMIT), boardMessage = null
        )
    }

    fun onTargetSecondsChange(value: Int) {
        _state.value = _state.value.copy(
            targetSeconds = value.coerceIn(10, 3600), boardMessage = null
        )
    }

    /** اختيار بطاقة محفوظة يملأ حقول الشخصية بوصفها الحرفي. */
    fun selectCharacter(card: CharacterCard) = update {
        it.copy(
            selectedCharacterId = card.id,
            characterNameAr = card.nameAr,
            characterEn = card.promptClause.take(CinematicRequest.CHARACTER_LIMIT),
            wardrobeEn = card.wardrobeEn,
            visualReference = card.visualReference,
            modestDress = card.modestDress
        )
    }

    fun saveCharacterCard() {
        val current = _state.value
        if (current.characterNameAr.isBlank()) {
            _state.value = current.copy(boardMessage = "اكتب اسم الشخصية قبل حفظ بطاقتها")
            return
        }
        viewModelScope.launch {
            try {
                val id = container.cinematicBoards.saveCharacter(
                    CharacterCard(
                        id = current.selectedCharacterId,
                        nameAr = current.characterNameAr.trim(),
                        descriptionEn = current.characterEn.trim(),
                        wardrobeEn = current.wardrobeEn.trim(),
                        modestDress = current.modestDress,
                        visualReference = current.visualReference.trim()
                    )
                )
                _state.value = _state.value.copy(
                    selectedCharacterId = id,
                    boardMessage = "حُفظت بطاقة الشخصية محليًا"
                )
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                _state.value = _state.value.copy(boardMessage = "تعذّر حفظ بطاقة الشخصية")
            }
        }
    }

    fun deleteCharacterCard(card: CharacterCard) {
        viewModelScope.launch {
            container.cinematicBoards.deleteCharacter(card.id)
            if (_state.value.selectedCharacterId == card.id) {
                _state.value = _state.value.copy(selectedCharacterId = 0)
            }
        }
    }

    /** إضافة إعدادات اللقطة الحالية إلى اللوحة بحد أقصى 20 لقطة. */
    fun addCurrentShot() {
        val current = _state.value
        if (current.ideaAr.isBlank()) {
            _state.value = current.copy(boardMessage = "اكتب فكرة اللقطة قبل إضافتها إلى اللوحة")
            return
        }
        if (current.boardShots.size >= EpisodeBoard.MAX_SHOTS) {
            _state.value = current.copy(boardMessage = "اللوحة ممتلئة: 20 لقطة بحد أقصى")
            return
        }
        val shot = StoryboardShot(
            ideaAr = current.ideaAr.trim(),
            subjectEn = current.subjectEn.trim(),
            characterCardId = current.selectedCharacterId,
            duration = current.duration,
            shot = current.shot,
            camera = current.camera,
            light = current.light,
            era = current.era,
            mood = current.mood,
            liveMotion = current.liveMotion,
            modestDress = current.modestDress,
            noOnScreenText = current.noOnScreenText,
            voiceoverAr = current.voiceoverAr.trim()
        )
        _state.value = current.copy(
            boardShots = current.boardShots + shot,
            boardMessage = null
        )
    }

    fun removeShot(index: Int) {
        val shots = _state.value.boardShots.toMutableList()
        if (index in shots.indices) shots.removeAt(index)
        _state.value = _state.value.copy(boardShots = shots, boardMessage = null)
    }

    fun moveShot(index: Int, delta: Int) {
        val shots = _state.value.boardShots.toMutableList()
        val target = index + delta
        if (index in shots.indices && target in shots.indices) {
            val item = shots.removeAt(index)
            shots.add(target, item)
            _state.value = _state.value.copy(boardShots = shots, boardMessage = null)
        }
    }

    fun clearBoard() {
        _state.value = _state.value.copy(boardShots = emptyList(), boardMessage = null)
    }

    fun saveEpisode() {
        val current = _state.value
        if (current.boardShots.isEmpty()) {
            _state.value = current.copy(boardMessage = "أضف لقطة واحدة على الأقل قبل حفظ الحلقة")
            return
        }
        viewModelScope.launch {
            try {
                container.cinematicBoards.saveBoard(board)
                container.logActivity("cinematic", "حفظ لوحة حلقة: " + board.title)
                _state.value = _state.value.copy(boardMessage = "حُفظت الحلقة محليًا ودخلت النسخ الاحتياطي")
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                _state.value = _state.value.copy(boardMessage = "تعذّر حفظ الحلقة")
            }
        }
    }

    fun loadEpisode(episodeId: Long) {
        viewModelScope.launch {
            val loaded = container.cinematicBoards.loadBoard(episodeId) ?: return@launch
            _state.value = _state.value.copy(
                episodeTitle = loaded.title,
                aspect = loaded.aspect,
                targetSeconds = loaded.targetSeconds,
                boardShots = loaded.shots,
                boardMessage = "حُمّلت الحلقة المحفوظة إلى اللوحة"
            )
        }
    }

    fun deleteEpisode(episodeId: Long) {
        viewModelScope.launch { container.cinematicBoards.deleteEpisode(episodeId) }
    }

    fun boardMarkdown(): String = EpisodePackCodec.toMarkdown(board)

    fun boardJson(): String = EpisodePackCodec.toJson(board)

    /** استيراد حزمة حلقة JSON؛ يعيد رسالة نجاح أو فشل للعرض. */
    fun importBoardJson(text: String) {
        viewModelScope.launch {
            try {
                val imported = EpisodePackCodec.fromJson(text)
                container.cinematicBoards.importBoard(imported)
                _state.value = _state.value.copy(
                    episodeTitle = imported.title,
                    aspect = imported.aspect,
                    targetSeconds = imported.targetSeconds,
                    boardShots = imported.shots,
                    boardMessage = "استُوردت حزمة الحلقة وحُفظت محليًا"
                )
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                _state.value = _state.value.copy(
                    boardMessage = "الملف ليس حزمة حلقة صالحة من Forgeprom"
                )
            }
        }
    }

    /** بعد أن تنتقل الشاشة إلى المشروع المحفوظ، حتى لا يتكرر الانتقال. */
    fun consumeSavedProject() {
        _state.value = _state.value.copy(savedProjectId = null)
    }
}
