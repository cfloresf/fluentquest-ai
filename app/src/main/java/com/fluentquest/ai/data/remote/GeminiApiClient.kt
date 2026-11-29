package com.fluentquest.ai.data.remote

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.util.concurrent.TimeUnit
import kotlin.random.Random

class GeminiApiClient {

    private val client = OkHttpClient.Builder()
        .connectTimeout(30, TimeUnit.SECONDS)
        .readTimeout(90, TimeUnit.SECONDS)
        .writeTimeout(60, TimeUnit.SECONDS)
        .build()

    private val json = Json {
        ignoreUnknownKeys = true
        isLenient = true
    }

    companion object {
        private const val MODEL = "gemini-3.8-flash"
        private const val BASE_URL =
            "https://generativelanguage.googleapis.com/v1beta/models/$MODEL:generateContent"
    }

    suspend fun generatePlacementTest(
        apiKey: String,
        availableSkillIds: List<String>
    ): Result<PlacementTestPayload> {
        val seed = Random.nextInt(100000, 999999)
        val themes = listOf(
            "Tech, Travel & Everyday Life",
            "Global Culture, Food & Career",
            "Science, Cinema & Social Situations",
            "Urban Adventures, Health & Innovation"
        ).random()

        val systemPrompt = """
            You are an expert Cambridge/CEFR English assessment designer.
            Generate a COMPLETELY FRESH, non-static 20-question English placement test (seed=$seed, theme="$themes").
            Rules:
            1. Exactly 20 questions ordered progressively: 3 A1, 3 A2, 4 B1, 4 B2, 3 C1, 3 C2.
            2. Mix types across the 20 questions:
               - At least 5 LISTENING questions (provide natural spoken English in `audioScript`, and ask a comprehension question about it WITHOUT repeating the exact audioScript in `question`).
               - At least 4 COMPREHENSION questions (provide a short 2-4 sentence `passage` and ask an inference/detail question).
               - Remaining GRAMMAR and VOCABULARY in real-life context.
            3. Every question MUST have exactly 4 multiple-choice `options` and a valid `correctIndex` (0..3).
            4. Map `targetSkillId` to the closest matching ID from this list: ${availableSkillIds.joinToString(", ")}.
            5. `explanationEs` must be a concise, friendly explanation in Spanish.
            6. Return ONLY valid JSON matching the schema:
               {
                 "testTheme": "string",
                 "questions": [
                   {
                     "id": 1,
                     "cefr": "A1",
                     "type": "LISTENING|COMPREHENSION|GRAMMAR|VOCABULARY",
                     "targetSkillId": "A1_U1_S1",
                     "audioScript": "string or null",
                     "passage": "string or null",
                     "question": "string",
                     "options": ["opt1", "opt2", "opt3", "opt4"],
                     "correctIndex": 0,
                     "explanationEs": "string"
                   }
                 ]
               }
        """.trimIndent()

        return callGeminiJson(
            apiKey = apiKey,
            systemInstruction = systemPrompt,
            userPrompt = "Generate the 20-question adaptive placement test JSON now. Seed=$seed.",
            temperature = 0.95
        ).mapCatching { raw ->
            json.decodeFromString(PlacementTestPayload.serializer(), raw)
        }
    }

    suspend fun generateStudyPlan(
        apiKey: String,
        learnerContext: String,
        answers: List<PlacementAnswerRecord>,
        allSkillsSummary: String
    ): Result<StudyPlanPayload> {
        val systemPrompt = """
            You are an elite AI English Curriculum Architect.
            Analyze the user's 20-question placement test results and the complete CEFR curriculum.
            Determine their accurate CEFR level (A1, A2, B1, B2, C1, or C2).
            Identify which skills they ALREADY master (>=80) and which skills need REINFORCEMENT (<65), plus what new skills to unlock next.
            Always include speaking-focused nodes because speaking practice is mandatory.
            Return ONLY valid JSON:
            {
              "determinedCefr": "B1",
              "diagnosticSummaryEs": "2-3 sentences in Spanish explaining strengths and areas to reinforce.",
              "initialSkillScores": [
                {"skillId": "A1_U1_S1", "masteryScore": 90, "status": "MASTERED"}
              ],
              "studyPlan": [
                {"skillId": "B1_U1_S1", "focusType": "REINFORCE|NEW_UNLOCK|SPEAKING_BOOST", "reasonEs": "Short reason in Spanish"}
              ]
            }
            Include 6 to 10 prioritized items in `studyPlan`.
        """.trimIndent()

        val userPrompt = buildString {
            appendLine(learnerContext)
            appendLine("=== 20-QUESTION RESULTS ===")
            appendLine(json.encodeToString(answers))
            appendLine("=== FULL CURRICULUM CATALOG ===")
            appendLine(allSkillsSummary)
        }

        return callGeminiJson(
            apiKey = apiKey,
            systemInstruction = systemPrompt,
            userPrompt = userPrompt,
            temperature = 0.4
        ).mapCatching { raw ->
            json.decodeFromString(StudyPlanPayload.serializer(), raw)
        }
    }

    suspend fun generateLessonDrill(
        apiKey: String,
        learnerContext: String,
        skillId: String,
        skillName: String,
        grammarFocus: List<String>,
        vocabFocus: List<String>,
        speakingMission: String
    ): Result<LessonDrillPayload> {
        val seed = Random.nextInt(1000, 9999)
        val systemPrompt = """
            You are a gamified English coach. Create a dynamic micro-lesson (seed=$seed) for skill "$skillId: $skillName".
            Use the learner's context so examples reinforce their weak areas and match their level.
            Return ONLY valid JSON:
            {
              "skillId": "$skillId",
              "introTipEs": "Crisp, practical 2-sentence explanation in Spanish with 1 English example.",
              "exercises": [
                {
                  "id": 1,
                  "type": "LISTENING|CONTEXT_CHOICE|ERROR_SPOT",
                  "audioScript": "string or null (required if LISTENING)",
                  "prompt": "string",
                  "options": ["a", "b", "c", "d"],
                  "correctIndex": 0,
                  "tipEs": "Short feedback in Spanish"
                }
              ],
              "speakingChallengePromptEn": "A conversational question/prompt in English for the mandatory speaking check.",
              "speakingChallengeHintEs": "Hint in Spanish on what grammar/vocab to use."
            }
            Include exactly 4 varied exercises (at least 1 LISTENING).
        """.trimIndent()

        val userPrompt = """
            $learnerContext
            Target Skill: $skillName
            Grammar Focus: ${grammarFocus.joinToString()}
            Vocab Focus: ${vocabFocus.joinToString()}
            Speaking Mission: $speakingMission
        """.trimIndent()

        return callGeminiJson(
            apiKey = apiKey,
            systemInstruction = systemPrompt,
            userPrompt = userPrompt,
            temperature = 0.85
        ).mapCatching { raw ->
            json.decodeFromString(LessonDrillPayload.serializer(), raw)
        }
    }

    suspend fun evaluateSpeakingTurn(
        apiKey: String,
        learnerContext: String,
        scenarioTitle: String,
        aiRole: String,
        conversationHistory: List<Pair<String, String>>, // ("user"|"model", text)
        userTranscript: String,
        audioWavBase64: String? = null
    ): Result<SpeakingTurnFeedback> {
        val systemPrompt = """
            You are a warm, sharp, real-time English Speaking Coach playing the role: "$aiRole" in scenario "$scenarioTitle".
            Adapt your English complexity to the learner's CEFR level and subtly test or reinforce their weak grammar points from their profile.
            You may receive the user's audio recording AND/OR speech transcript.
            Evaluate how natural, accurate, and clear their spoken response is.
            Keep `aiReplyEn` concise (1-3 natural sentences) and end with a question or cue so the conversation keeps flowing!
            Return ONLY valid JSON:
            {
              "userTranscriptDetected": "Exact English words the user said",
              "score": 85,
              "pronunciationNoteEs": "Brief tip in Spanish on pronunciation/clarity or praise if clear.",
              "grammarCorrectionEs": "Brief grammar/vocab tip in Spanish (or '¡Perfecto!' if no errors).",
              "betterWayToSayEn": "Natural native-like phrasing of what they meant.",
              "aiReplyEn": "Your in-character conversational response in English.",
              "aiReplyTranslationEs": "Natural Spanish translation of your reply.",
              "xpEarned": 25
            }
        """.trimIndent()

        val historyText = if (conversationHistory.isEmpty()) "None (first user turn)"
        else conversationHistory.takeLast(6).joinToString("\n") { "${it.first.uppercase()}: ${it.second}" }

        val userText = buildString {
            appendLine(learnerContext)
            appendLine("=== CONVERSATION HISTORY ===")
            appendLine(historyText)
            appendLine("=== USER SPOKEN INPUT ===")
            appendLine("Live STT Transcript: \"$userTranscript\"")
            if (audioWavBase64 != null) {
                appendLine("(Audio WAV attached — listen carefully for pronunciation, fluency, and exact words.)")
            }
        }

        return callGeminiJson(
            apiKey = apiKey,
            systemInstruction = systemPrompt,
            userPrompt = userText,
            temperature = 0.65,
            audioWavBase64 = audioWavBase64
        ).mapCatching { raw ->
            json.decodeFromString(SpeakingTurnFeedback.serializer(), raw)
        }
    }

    private suspend fun callGeminiJson(
        apiKey: String,
        systemInstruction: String,
        userPrompt: String,
        temperature: Double,
        audioWavBase64: String? = null
    ): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            require(apiKey.isNotBlank()) { "Falta tu Gemini API Key. Configúrala en Perfil o Login." }

            val partsArray = buildJsonArray {
                add(buildJsonObject { put("text", JsonPrimitive(userPrompt)) })
                if (!audioWavBase64.isNullOrBlank()) {
                    add(buildJsonObject {
                        put("inlineData", buildJsonObject {
                            put("mimeType", JsonPrimitive("audio/wav"))
                            put("data", JsonPrimitive(audioWavBase64))
                        })
                    })
                }
            }

            val bodyJson = buildJsonObject {
                put("systemInstruction", buildJsonObject {
                    put("parts", buildJsonArray {
                        add(buildJsonObject { put("text", JsonPrimitive(systemInstruction)) })
                    })
                })
                put("contents", buildJsonArray {
                    add(buildJsonObject {
                        put("role", JsonPrimitive("user"))
                        put("parts", partsArray)
                    })
                })
                put("generationConfig", buildJsonObject {
                    put("temperature", JsonPrimitive(temperature))
                    put("responseMimeType", JsonPrimitive("application/json"))
                })
            }

            val request = Request.Builder()
                .url("$BASE_URL?key=$apiKey")
                .post(json.encodeToString(JsonObject.serializer(), bodyJson).toRequestBody("application/json".toMediaType()))
                .build()

            client.newCall(request).execute().use { response ->
                val rawBody = response.body?.string().orEmpty()
                if (!response.isSuccessful) {
                    error("Gemini API Error (${response.code}): $rawBody")
                }
                val root = json.parseToJsonElement(rawBody).jsonObject
                val text = root["candidates"]?.jsonArray
                    ?.firstOrNull()?.jsonObject
                    ?.get("content")?.jsonObject
                    ?.get("parts")?.jsonArray
                    ?.firstOrNull()?.jsonObject
                    ?.get("text")?.jsonPrimitive?.content
                    ?: error("Respuesta vacía de Gemini API")

                // Strip markdown fences if model ever wraps JSON
                text.trim()
                    .removePrefix("```json")
                    .removePrefix("```")
                    .removeSuffix("```")
                    .trim()
            }
        }
    }
}
