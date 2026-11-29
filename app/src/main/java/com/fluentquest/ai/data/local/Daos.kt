package com.fluentquest.ai.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface UserDao {
    @Query("SELECT * FROM users WHERE email = :email LIMIT 1")
    suspend fun getByEmail(email: String): UserEntity?

    @Query("SELECT * FROM users WHERE id = :id LIMIT 1")
    fun observeUser(id: Long): Flow<UserEntity?>

    @Query("SELECT * FROM users WHERE id = :id LIMIT 1")
    suspend fun getById(id: Long): UserEntity?

    @Query("SELECT * FROM users ORDER BY lastActiveEpochDay DESC")
    fun observeAllUsers(): Flow<List<UserEntity>>

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insert(user: UserEntity): Long

    @Update
    suspend fun update(user: UserEntity)
}

@Dao
interface ProgressDao {
    @Query("SELECT * FROM skill_progress WHERE userId = :userId")
    fun observeProgress(userId: Long): Flow<List<SkillProgressEntity>>

    @Query("SELECT * FROM skill_progress WHERE userId = :userId")
    suspend fun getProgressOnce(userId: Long): List<SkillProgressEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(item: SkillProgressEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(items: List<SkillProgressEntity>)
}

@Dao
interface StudyPlanDao {
    @Query("SELECT * FROM study_plan_items WHERE userId = :userId ORDER BY priorityOrder ASC")
    fun observePlan(userId: Long): Flow<List<StudyPlanItemEntity>>

    @Query("DELETE FROM study_plan_items WHERE userId = :userId")
    suspend fun clearForUser(userId: Long)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(items: List<StudyPlanItemEntity>)

    @Query("UPDATE study_plan_items SET completed = 1 WHERE userId = :userId AND skillId = :skillId")
    suspend fun markSkillCompleted(userId: Long, skillId: String)
}

@Dao
interface SpeakingDao {
    @Query("SELECT * FROM speaking_sessions WHERE userId = :userId ORDER BY timestampMillis DESC LIMIT 20")
    fun observeRecentSessions(userId: Long): Flow<List<SpeakingSessionEntity>>

    @Insert
    suspend fun insert(session: SpeakingSessionEntity): Long
}
