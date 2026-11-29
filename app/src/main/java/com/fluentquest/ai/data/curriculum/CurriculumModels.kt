package com.fluentquest.ai.data.curriculum

import kotlinx.serialization.Serializable

@Serializable
data class CurriculumMaster(
    val version: String,
    val levels: List<CefrLevelNode>
)

@Serializable
data class CefrLevelNode(
    val cefr: String,
    val title: String,
    val description: String,
    val units: List<CurriculumUnit>
)

@Serializable
data class CurriculumUnit(
    val id: String,
    val title: String,
    val skills: List<CurriculumSkill>
)

@Serializable
data class CurriculumSkill(
    val id: String,
    val name: String,
    val category: String,
    val grammarFocus: List<String>,
    val vocabFocus: List<String>,
    val speakingMission: String,
    val xpReward: Int
)
