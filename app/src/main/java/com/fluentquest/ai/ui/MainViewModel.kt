package com.fluentquest.ai.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.fluentquest.ai.AppContainer
import com.fluentquest.ai.data.curriculum.CurriculumSkill
import com.fluentquest.ai.data.local.SecurityUtils
import com.fluentquest.ai.data.local.SkillProgressEntity
import com.fluentquest.ai.data.local.SpeakingSessionEntity
import com.fluentquest.ai.data.local.StudyPlanItemEntity
import com.fluentquest.ai.data.local.UserEntity
import com.fluentquest.ai.data.remote.LessonDrillPayload
import com.fluentquest.ai.data.remote.PlacementAnswerRecord
import com.fluentquest.ai.data.remote.PlacementQuestion
import com.fluentquest.ai.data.remote.SpeakingScenario
import com.fluentquest.ai.data.remote.SpeakingTurnFeedback
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.LocalDate

data class ChatBubble(
    val isUser: Boolean,
    val textEn: String,
    val translationEs: String? = null,
    val feedback: SpeakingTurnFeedback? = null
)

class MainViewModel(private val container: AppContainer) : ViewModel() {

    private val userDao = container.database.userDao()
    private val progressDao = container.database.progressDao()
    private val studyPlanDao = container.database.studyPlanDao()
    private val speakingDao = container.database.speakingDao()
    val curriculum = container.curriculumRepository
    val voice = container.voiceEngine

    val activeUserId = container.sessionManager.activeUserId
        .stateIn(viewModelScope, SharingStarted.Eagerly, null)

    val geminiApiKey = container.sessionManager.geminiApiKey
        .stateIn(viewModelScope, SharingStarted.Eagerly, "")

    val allUsers = userDao.observeAllUsers()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    @OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
    val activeUser: StateFlow<UserEntity?> = activeUserId.flatMapLatest { id ->
        if (id == null) flowOf(null) else userDao.observeUser(id)
    }.stateIn(viewModelScope, SharingStarted.Eagerly, null)

    @OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
    val skillProgress: StateFlow<List<SkillProgressEntity>> = activeUserId.flatMapLatest { id ->
        if (id == null) flowOf(emptyList()) else progressDao.observeProgress(id)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    @OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
    val studyPlan: StateFlow<List<StudyPlanItemEntity>> = activeUserId.flatMapLatest { id ->
        if (id == null) flowOf(emptyList()) else studyPlanDao.observePlan(id)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    @OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
    val recentSpeaking: StateFlow<List<SpeakingSessionEntity>> = activeUserId.flatMapLatest { id ->
        if (id == null) flowOf(emptyList()) else speakingDao.observeRecentSessions(id)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _authError = MutableStateFlow<String?>(null)
    val authError = _authError.asStateFlow()

    // Placement Test State
    private val _placementQuestions = MutableStateFlow<List<PlacementQuestion>>(emptyList())
    val placementQuestions = _placementQuestions.asStateFlow()

    private val _placementTheme = MutableStateFlow("")
    val placementTheme = _placementTheme.asStateFlow()

    private val _placementLoading = MutableStateFlow(false)
    val placementLoading = _placementLoading.asStateFlow()

    private val _placementError = MutableStateFlow<String?>(null)
    val placementError = _placementError.asStateFlow()

    private val _placementSummaryEs = MutableStateFlow<String?>(null)
    val placementSummaryEs = _placementSummaryEs.asStateFlow()

    // Lesson State
    private val _currentDrill = MutableStateFlow<LessonDrillPayload?>(null)
    val currentDrill = _currentDrill.asStateFlow()

    private val _lessonLoading = MutableStateFlow(false)
    val lessonLoading = _lessonLoading.asStateFlow()

    // Speaking Arena State
    private val _chatMessages = MutableStateFlow<List<ChatBubble>>(emptyList())
    val chatMessages = _chatMessages.asStateFlow()

    private val _speakingLoading = MutableStateFlow(false)
    val speakingLoading = _speakingLoading.asStateFlow()

    private val _speakingError = MutableStateFlow<String?>(null)
    val speakingError = _speakingError.asStateFlow()

    val availableScenarios: List<SpeakingScenario> = listOf(
        SpeakingScenario("coffee", "Artisan Café Order", "Pedir en Cafetería", "A1", "Friendly London Barista", "Customer", "Hi there! Welcome to Orbit Coffee. What can I get started for you today?", "Pide una bebida y pregunta por una recomendación."),
        SpeakingScenario("travel", "Airport & Hotel Check-in", "Check-in de Viaje", "A2", "Hotel Receptionist", "Guest", "Good evening! Welcome to the Grand Horizon Hotel. Do you have a reservation with us?", "Confirma tu reserva y pide una habitación tranquila."),
        SpeakingScenario("interview", "Tech & Career Interview", "Entrevista Laboral", "B1", "Hiring Manager", "Candidate", "Thanks for joining today! To kick things off, could you tell me about a project you're proud of?", "Describe un logro usando el tiempo pasado correcto."),
        SpeakingScenario("standup", "Daily Agile Standup", "Reunión de Equipo", "B2", "Engineering Lead", "Team Member", "Morning! How did things go with your tasks yesterday, and do you have any blockers today?", "Explica tu avance, próximos pasos y posibles bloqueos."),
        SpeakingScenario("debate", "AI & Future Debate", "Debate Ejecutivo", "C1", "Conference Moderator", "Panelist", "Some argue AI will replace creative roles entirely. Where do you stand on that?", "Argumenta con matices y conectores avanzados.")
    )

    fun saveApiKey(key: String) {
        viewModelScope.launch {
            container.sessionManager.setGeminiApiKey(key)
        }
    }

    fun register(name: String, email: String, password: String) {
        viewModelScope.launch {
            _authError.value = null
            val cleanEmail = email.trim().lowercase()
            if (name.isBlank() || cleanEmail.isBlank() || password.length < 4) {
                _authError.value = "Completa nombre, email y contraseña (mín. 4 caracteres)."
                return@launch
            }
            if (userDao.getByEmail(cleanEmail) != null) {
                _authError.value = "Ese email ya está registrado. Inicia sesión."
                return@launch
            }
            val salt = SecurityUtils.generateSalt()
            val hash = SecurityUtils.hashPassword(password, salt)
            val today = LocalDate.now().toEpochDay()
            val id = userDao.insert(
                UserEntity(
                    name = name.trim(),
                    email = cleanEmail,
                    passwordHash = hash,
                    salt = salt,
                    lastActiveEpochDay = today
                )
            )
            container.sessionManager.setActiveUserId(id)
        }
    }

    fun login(email: String, password: String) {
        viewModelScope.launch {
            _authError.value = null
            val user = userDao.getByEmail(email.trim().lowercase())
            if (user == null || !SecurityUtils.verifyPassword(password, user.salt, user.passwordHash)) {
                _authError.value = "Email o contraseña incorrectos."
                return@launch
            }
            updateStreakOnLogin(user)
            container.sessionManager.setActiveUserId(user.id)
        }
    }

    fun quickSwitchUser(user: UserEntity) {
        viewModelScope.launch {
            updateStreakOnLogin(user)
            container.sessionManager.setActiveUserId(user.id)
        }
    }

    fun logout() {
        viewModelScope.launch {
            container.sessionManager.setActiveUserId(null)
        }
    }

    private suspend fun updateStreakOnLogin(user: UserEntity) {
        val today = LocalDate.now().toEpochDay()
        val newStreak = when (today - user.lastActiveEpochDay) {
            0L -> user.streakDays
            1L -> user.streakDays + 1
            else -> 1
        }
        userDao.update(user.copy(streakDays = newStreak, lastActiveEpochDay = today))
    }

    fun startFreshPlacementTest() {
        viewModelScope.launch {
            _placementLoading.value = true
            _placementError.value = null
            _placementSummaryEs.value = null
            val key = geminiApiKey.value
            val skillIds = curriculum.allSkills().map { it.second.id }
            val result = container.geminiClient.generatePlacementTest(key, skillIds)
            result.onSuccess { payload ->
                _placementTheme.value = payload.testTheme
                _placementQuestions.value = payload.questions.take(20)
            }.onFailure { e ->
                _placementError.value = e.message ?: "Error al generar evaluación."
            }
            _placementLoading.value = false
        }
    }

    fun submitPlacementTest(answers: List<PlacementAnswerRecord>) {
        viewModelScope.launch {
            val user = activeUser.value ?: return@launch
            _placementLoading.value = true
            _placementError.value = null
            val key = geminiApiKey.value
            val progress = progressDao.getProgressOnce(user.id)
            val context = curriculum.buildLearnerContextPrompt(
                user.name, user.cefrLevel, user.appLevel, user.xp, user.streakDays, progress
            )
            val allSkillsSummary = curriculum.allSkills().joinToString("\n") { (cefr, s) ->
                "$cefr | ${s.id} | ${s.name} | Grammar: ${s.grammarFocus.joinToString()}"
            }

            val result = container.geminiClient.generateStudyPlan(key, context, answers, allSkillsSummary)
            result.onSuccess { plan ->
                val correctCount = answers.count { it.isCorrect }
                val earnedXp = 100 + correctCount * 10
                val newXp = user.xp + earnedXp
                userDao.update(
                    user.copy(
                        cefrLevel = plan.determinedCefr,
                        xp = newXp,
                        appLevel = SecurityUtils.calculateAppLevel(newXp),
                        placementCompleted = true
                    )
                )

                val skillEntities = plan.initialSkillScores.map { score ->
                    val cefr = curriculum.findSkill(score.skillId)?.first ?: plan.determinedCefr
                    SkillProgressEntity(
                        userId = user.id,
                        skillId = score.skillId,
                        cefr = cefr,
                        masteryScore = score.masteryScore.coerceIn(0, 100),
                        status = score.status
                    )
                }
                progressDao.upsertAll(skillEntities)

                studyPlanDao.clearForUser(user.id)
                val planEntities = plan.studyPlan.mapIndexed { index, rec ->
                    StudyPlanItemEntity(
                        userId = user.id,
                        skillId = rec.skillId,
                        priorityOrder = index + 1,
                        reason = rec.reasonEs,
                        focusType = rec.focusType
                    )
                }
                studyPlanDao.insertAll(planEntities)
                _placementSummaryEs.value = plan.diagnosticSummaryEs
            }.onFailure { e ->
                _placementError.value = e.message ?: "Error al analizar resultados."
            }
            _placementLoading.value = false
        }
    }

    fun loadLessonDrill(skill: CurriculumSkill) {
        viewModelScope.launch {
            val user = activeUser.value ?: return@launch
            _lessonLoading.value = true
            _currentDrill.value = null
            val progress = progressDao.getProgressOnce(user.id)
            val context = curriculum.buildLearnerContextPrompt(
                user.name, user.cefrLevel, user.appLevel, user.xp, user.streakDays, progress
            )
            container.geminiClient.generateLessonDrill(
                apiKey = geminiApiKey.value,
                learnerContext = context,
                skillId = skill.id,
                skillName = skill.name,
                grammarFocus = skill.grammarFocus,
                vocabFocus = skill.vocabFocus,
                speakingMission = skill.speakingMission
            ).onSuccess { drill ->
                _currentDrill.value = drill
            }
            _lessonLoading.value = false
        }
    }

    fun completeLessonWithSpeaking(skill: CurriculumSkill, cefr: String, mistakes: Int, speakingScore: Int) {
        viewModelScope.launch {
            val user = activeUser.value ?: return@launch
            val mastery = ((100 - mistakes * 15) * 0.5 + speakingScore * 0.5).toInt().coerceIn(25, 100)
            val status = if (mastery >= 80) "MASTERED" else "REINFORCE"
            progressDao.upsert(
                SkillProgressEntity(
                    userId = user.id,
                    skillId = skill.id,
                    cefr = cefr,
                    masteryScore = mastery,
                    status = status,
                    mistakesCount = mistakes,
                    speakingCompleted = true
                )
            )
            if (mastery >= 75) {
                studyPlanDao.markSkillCompleted(user.id, skill.id)
            }
            val newXp = user.xp + skill.xpReward
            userDao.update(user.copy(xp = newXp, appLevel = SecurityUtils.calculateAppLevel(newXp)))
        }
    }

    fun startSpeakingScenario(scenario: SpeakingScenario) {
        _speakingError.value = null
        _chatMessages.value = listOf(
            ChatBubble(isUser = false, textEn = scenario.openingLineEn, translationEs = scenario.goalEs)
        )
        voice.speakEnglish(scenario.openingLineEn)
    }

    fun sendSpeakingTurn(scenario: SpeakingScenario, transcript: String, wavBase64: String? = null) {
        if (transcript.isBlank() && wavBase64.isNullOrBlank()) return
        viewModelScope.launch {
            val user = activeUser.value ?: return@launch
            _speakingLoading.value = true
            _speakingError.value = null

            val history = _chatMessages.value.map { (if (it.isUser) "user" else "model") to it.textEn }
            val progress = progressDao.getProgressOnce(user.id)
            val context = curriculum.buildLearnerContextPrompt(
                user.name, user.cefrLevel, user.appLevel, user.xp, user.streakDays, progress
            )

            val result = container.geminiClient.evaluateSpeakingTurn(
                apiKey = geminiApiKey.value,
                learnerContext = context,
                scenarioTitle = scenario.title,
                aiRole = scenario.roleAi,
                conversationHistory = history,
                userTranscript = transcript.ifBlank { "(evaluate audio)" },
                audioWavBase64 = wavBase64
            )

            result.onSuccess { fb ->
                val updated = _chatMessages.value.toMutableList()
                updated.add(
                    ChatBubble(
                        isUser = true,
                        textEn = fb.userTranscriptDetected.ifBlank { transcript },
                        feedback = fb
                    )
                )
                updated.add(
                    ChatBubble(
                        isUser = false,
                        textEn = fb.aiReplyEn,
                        translationEs = fb.aiReplyTranslationEs
                    )
                )
                _chatMessages.value = updated
                voice.speakEnglish(fb.aiReplyEn)

                val newXp = user.xp + fb.xpEarned
                userDao.update(user.copy(xp = newXp, appLevel = SecurityUtils.calculateAppLevel(newXp)))

                speakingDao.insert(
                    SpeakingSessionEntity(
                        userId = user.id,
                        scenarioTitle = scenario.title,
                        cefrTarget = scenario.cefr,
                        turnsCount = updated.count { it.isUser },
                        averageScore = fb.score,
                        feedbackSummary = fb.grammarCorrectionEs,
                        xpEarned = fb.xpEarned
                    )
                )
            }.onFailure { e ->
                _speakingError.value = e.message ?: "Error al evaluar tu voz."
            }
            _speakingLoading.value = false
        }
    }

    class Factory(private val container: AppContainer) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T = MainViewModel(container) as T
    }
}
