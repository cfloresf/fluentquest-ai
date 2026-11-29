package com.fluentquest.ai.data.remote

import kotlinx.serialization.Serializable

@Serializable
data class PlacementQuestion(
    val id: Int,
    val cefr: String, // A1..C2
    val type: String, // LISTENING, COMPREHENSION, GRAMMAR, VOCABULARY
    val targetSkillId: String,
    val audioScript: String? = null, // Spoken aloud for LISTENING questions
    val passage: String? = null, // Short text for COMPREHENSION questions
    val question: String,
    val options: List<String>, // Always 4 options
    val correctIndex: Int,
    val explanationEs: String
)

@Serializable
data class PlacementTestPayload(
    val testTheme: String,
    val questions: List<PlacementQuestion>
)

@Serializable
data class PlacementAnswerRecord(
    val questionId: Int,
    val cefr: String,
    val type: String,
    val targetSkillId: String,
    val isCorrect: Boolean
)

@Serializable
data class StudyPlanRecommendation(
    val skillId: String,
    val focusType: String, // REINFORCE, NEW_UNLOCK, SPEAKING_BOOST
    val reasonEs: String
)

@Serializable
data class InitialSkillScore(
    val skillId: String,
    val masteryScore: Int,
    val status: String // MASTERED, REINFORCE, IN_PROGRESS
)

@Serializable
data class StudyPlanPayload(
    val determinedCefr: String,
    val diagnosticSummaryEs: String,
    val initialSkillScores: List<InitialSkillScore>,
    val studyPlan: List<StudyPlanRecommendation>
)

@Serializable
data class LessonExercise(
    val id: Int,
    val type: String, // LISTENING, CONTEXT_CHOICE, ERROR_SPOT
    val audioScript: String? = null,
    val prompt: String,
    val options: List<String>,
    val correctIndex: Int,
    val tipEs: String
)

@Serializable
data class LessonDrillPayload(
    val skillId: String,
    val introTipEs: String,
    val exercises: List<LessonExercise>,
    val speakingChallengePromptEn: String,
    val speakingChallengeHintEs: String
)

@Serializable
data class SpeakingTurnFeedback(
    val userTranscriptDetected: String,
    val score: Int, // 0..100
    val pronunciationNoteEs: String,
    val grammarCorrectionEs: String,
    val betterWayToSayEn: String,
    val aiReplyEn: String,
    val aiReplyTranslationEs: String,
    val xpEarned: Int
)

@Serializable
data class SpeakingScenario(
    val id: String,
    val title: String,
    val titleEs: String,
    val cefr: String,
    val roleAi: String,
    val roleUser: String,
    val openingLineEn: String,
    val goalEs: String
)
