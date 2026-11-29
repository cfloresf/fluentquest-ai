package com.fluentquest.ai.data.curriculum

import android.content.Context
import com.fluentquest.ai.data.local.SkillProgressEntity
import kotlinx.serialization.json.Json

class CurriculumRepository(private val context: Context) {

    private val json = Json { ignoreUnknownKeys = true }

    val master: CurriculumMaster by lazy {
        val raw = context.assets.open("curriculum_master.json")
            .bufferedReader()
            .use { it.readText() }
        json.decodeFromString(CurriculumMaster.serializer(), raw)
    }

    fun allSkills(): List<Pair<String, CurriculumSkill>> =
        master.levels.flatMap { level ->
            level.units.flatMap { unit ->
                unit.skills.map { skill -> level.cefr to skill }
            }
        }

    fun findSkill(skillId: String): Pair<String, CurriculumSkill>? =
        allSkills().firstOrNull { it.second.id == skillId }

    /**
     * Builds a rich, compact context snapshot for Gemini so the LLM knows:
     * - Current CEFR level & XP
     * - Mastered skills (>= 80%)
     * - Weak / Reinforce skills (< 60% or flagged)
     * - Next recommended curriculum targets
     */
    fun buildLearnerContextPrompt(
        userName: String,
        cefrLevel: String,
        appLevel: Int,
        xp: Int,
        streakDays: Int,
        progressList: List<SkillProgressEntity>
    ): String {
        val progressMap = progressList.associateBy { it.skillId }
        val mastered = mutableListOf<String>()
        val toReinforce = mutableListOf<String>()
        val untouched = mutableListOf<String>()

        for ((cefr, skill) in allSkills()) {
            val p = progressMap[skill.id]
            when {
                p == null -> untouched.add("[$cefr] ${skill.id}: ${skill.name}")
                p.masteryScore >= 80 -> mastered.add("[$cefr] ${skill.id} (${p.masteryScore}%): ${skill.name}")
                else -> toReinforce.add("[$cefr] ${skill.id} (${p.masteryScore}%, errors=${p.mistakesCount}): ${skill.name} | Grammar: ${skill.grammarFocus.joinToString()}")
            }
        }

        return buildString {
            appendLine("=== LEARNER PROFILE ===")
            appendLine("Name: $userName | Current CEFR: $cefrLevel | Game Level: $appLevel | XP: $xp | Streak: $streakDays days")
            appendLine("MASTERED SKILLS (do not bore user with basics here):")
            appendLine(if (mastered.isEmpty()) "None yet" else mastered.take(12).joinToString("\n"))
            appendLine("NEEDS REINFORCEMENT (prioritize weaving these into explanations & speaking):")
            appendLine(if (toReinforce.isEmpty()) "None flagged yet" else toReinforce.take(10).joinToString("\n"))
            appendLine("UPCOMING CURRICULUM NODES:")
            appendLine(untouched.take(8).joinToString("\n"))
        }
    }
}
