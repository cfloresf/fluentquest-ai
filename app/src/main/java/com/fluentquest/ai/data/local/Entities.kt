package com.fluentquest.ai.data.local

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "users",
    indices = [Index(value = ["email"], unique = true)]
)
data class UserEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val email: String,
    val passwordHash: String,
    val salt: String,
    val cefrLevel: String = "UNASSESSED", // UNASSESSED, A1..C2
    val xp: Int = 0,
    val appLevel: Int = 1,
    val streakDays: Int = 1,
    val lastActiveEpochDay: Long = 0,
    val placementCompleted: Boolean = false,
    val createdAtMillis: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "skill_progress",
    primaryKeys = ["userId", "skillId"]
)
data class SkillProgressEntity(
    val userId: Long,
    val skillId: String,
    val cefr: String,
    val masteryScore: Int, // 0..100
    val status: String, // "MASTERED", "REINFORCE", "IN_PROGRESS"
    val mistakesCount: Int = 0,
    val speakingCompleted: Boolean = false,
    val lastPracticedMillis: Long = System.currentTimeMillis()
)

@Entity(tableName = "study_plan_items")
data class StudyPlanItemEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val userId: Long,
    val skillId: String,
    val priorityOrder: Int,
    val reason: String,
    val focusType: String, // "REINFORCE", "NEW_UNLOCK", "SPEAKING_BOOST"
    val completed: Boolean = false
)

@Entity(tableName = "speaking_sessions")
data class SpeakingSessionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val userId: Long,
    val scenarioTitle: String,
    val cefrTarget: String,
    val turnsCount: Int,
    val averageScore: Int,
    val feedbackSummary: String,
    val xpEarned: Int,
    val timestampMillis: Long = System.currentTimeMillis()
)
