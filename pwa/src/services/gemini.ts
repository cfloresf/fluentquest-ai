import {
  CurriculumMaster,
  LessonDrillPayload,
  PlacementTestPayload,
  SpeakingTurnFeedback,
  StudyPlanPayload,
  UserProfile,
} from '../types';
import { buildLearnerContext, flattenSkills } from './storage';

const MODEL = 'gemini-3.8-flash';
const ENDPOINT = `https://generativelanguage.googleapis.com/v1beta/models/${MODEL}:generateContent`;

export async function verifyGeminiApiKey(apiKey: string): Promise<void> {
  const clean = apiKey.trim();
  if (!clean) throw new Error('Pega tu API Key primero.');
  const res = await fetch(
    `https://generativelanguage.googleapis.com/v1beta/models/${MODEL}?key=${encodeURIComponent(clean)}`
  );
  if (!res.ok) {
    throw new Error('La API Key no es válida o no tiene acceso a Gemini. Revísala e intenta de nuevo.');
  }
}

async function callGeminiJson<T>(
  apiKey: string,
  systemInstruction: string,
  userPrompt: string,
  temperature: number
): Promise<T> {
  if (!apiKey.trim()) {
    throw new Error('Configura tu Google Gemini API Key primero.');
  }
  const res = await fetch(`${ENDPOINT}?key=${encodeURIComponent(apiKey.trim())}`, {
    method: 'POST',
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify({
      systemInstruction: { parts: [{ text: systemInstruction }] },
      contents: [{ role: 'user', parts: [{ text: userPrompt }] }],
      generationConfig: {
        temperature,
        responseMimeType: 'application/json',
      },
    }),
  });

  if (!res.ok) {
    const errText = await res.text();
    throw new Error(`Gemini API Error (${res.status}): ${errText}`);
  }

  const data = await res.json();
  const rawText: string | undefined = data?.candidates?.[0]?.content?.parts?.[0]?.text;
  if (!rawText) throw new Error('Respuesta vacía de Gemini API.');
  const cleaned = rawText
    .trim()
    .replace(/^```json\s*/i, '')
    .replace(/^```\s*/i, '')
    .replace(/```\s*$/i, '')
    .trim();
  return JSON.parse(cleaned) as T;
}

export async function generatePlacementTest(
  apiKey: string,
  master: CurriculumMaster
): Promise<PlacementTestPayload> {
  const seed = Math.floor(100000 + Math.random() * 899999);
  const themes = [
    'Tech, Travel & Everyday Life',
    'Global Culture, Food & Career',
    'Science, Cinema & Social Situations',
    'Urban Adventures, Health & Innovation',
  ];
  const theme = themes[Math.floor(Math.random() * themes.length)];
  const skillIds = flattenSkills(master).map((s) => s.skill.id);

  const systemPrompt = `You are a senior CEFR English assessment specialist with 15+ years of experience designing official Cambridge-style tests.

Generate a COMPLETELY FRESH, never-repeated 20-question English placement test.
Seed: ${seed} | Theme: "${theme}"

═══ DISTRIBUTION (follow exactly) ═══
• Q1–3   → A1   (3 questions)
• Q4–6   → A2   (3 questions)
• Q7–10  → B1   (4 questions)
• Q11–14 → B2   (4 questions)
• Q15–17 → C1   (3 questions)
• Q18–20 → C2   (3 questions)

═══ SKILL TYPE MIX (spread across levels) ═══
You MUST include ALL four types:
1. LISTENING (at least 6 questions):
   - Write a natural, realistic "audioScript" (1-4 sentences of spoken English, e.g. a news snippet, a voicemail, a conversation fragment, an announcement).
   - The "question" tests comprehension of that audio WITHOUT copying its words verbatim.
   - Examples: "What is the main purpose of the message?", "What can be inferred about the speaker?", "Which problem does the caller mention?"

2. COMPREHENSION (at least 5 questions):
   - Provide a "passage" of 3–6 sentences (a news extract, blog post, email, or academic text appropriate for the CEFR level).
   - The "question" tests reading comprehension, inference, or vocabulary in context.
   - Examples: "What does the author imply in the second paragraph?", "According to the text, which statement is true?", "What is the best title for this passage?"

3. GRAMMAR (at least 5 questions):
   - Test a specific grammar point relevant to the CEFR level.
   - Use gap-fill in context ("She __ already left when I arrived."), error correction ("Which sentence is correct?"), or transformation ("Choose the correct form.").
   - Focus on: verb tenses, conditionals, passive voice, modal verbs, relative clauses, reported speech (match to level).

4. VOCABULARY (at least 4 questions):
   - Test word meaning in context, collocations, phrasal verbs, register, or word formation.
   - Examples: "Which word best completes the sentence?", "What does 'leverage' mean in this context?", "Choose the correct collocation."

═══ STRICT RULES ═══
• Every question: exactly 4 options (["a","b","c","d"]), valid correctIndex (0–3).
• LISTENING questions: "audioScript" required, "passage" = null.
• COMPREHENSION questions: "passage" required, "audioScript" = null.
• GRAMMAR/VOCABULARY questions: both "audioScript" and "passage" = null.
• "explanationEs": 1–2 sentences in friendly Spanish explaining WHY the correct answer is right.
• All 4 options must be plausible (no obviously wrong distractors).
• Increase difficulty progressively — A1 options should be simple; C2 options should require nuanced understanding.
• Map "targetSkillId" to the closest ID from: ${skillIds.join(', ')}.

Return ONLY valid JSON (no markdown fences):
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
      "options": ["option A", "option B", "option C", "option D"],
      "correctIndex": 0,
      "explanationEs": "string"
    }
  ]
}`;

  return callGeminiJson<PlacementTestPayload>(
    apiKey,
    systemPrompt,
    `Generate the 20-question adaptive placement test JSON now. Seed=${seed}.`,
    0.95
  );
}

export async function generateStudyPlan(
  apiKey: string,
  user: UserProfile,
  master: CurriculumMaster,
  answers: { questionId: number; cefr: string; type: string; targetSkillId: string; isCorrect: boolean }[]
): Promise<StudyPlanPayload> {
  const context = buildLearnerContext(user, master);
  const catalog = flattenSkills(master)
    .map(({ cefr, skill }) => `${cefr} | ${skill.id} | ${skill.name} | Grammar: ${skill.grammarFocus.join(', ')}`)
    .join('\n');

  const systemPrompt = `You are an elite AI English Curriculum Architect.
Analyze the 20-question placement test results and full CEFR curriculum.
Determine accurate CEFR level (A1..C2), which skills are MASTERED (>=80), which need REINFORCEMENT (<65), and generate a prioritized studyPlan (6-10 items) always including speaking-focused nodes.
Return ONLY JSON:
{
  "determinedCefr": "B1",
  "diagnosticSummaryEs": "2-3 sentences in Spanish.",
  "initialSkillScores": [{"skillId": "A1_U1_S1", "masteryScore": 90, "status": "MASTERED"}],
  "studyPlan": [{"skillId": "B1_U1_S1", "focusType": "REINFORCE|NEW_UNLOCK|SPEAKING_BOOST", "reasonEs": "Short reason in Spanish"}]
}`;

  const userPrompt = `${context}\n=== 20-QUESTION RESULTS ===\n${JSON.stringify(answers)}\n=== CURRICULUM ===\n${catalog}`;
  return callGeminiJson<StudyPlanPayload>(apiKey, systemPrompt, userPrompt, 0.4);
}

export async function generateLessonDrill(
  apiKey: string,
  user: UserProfile,
  master: CurriculumMaster,
  skillId: string
): Promise<LessonDrillPayload> {
  const found = flattenSkills(master).find((s) => s.skill.id === skillId);
  if (!found) throw new Error('Skill no encontrada');
  const { skill } = found;
  const seed = Math.floor(1000 + Math.random() * 8999);

  const systemPrompt = `You are a gamified English coach. Create a dynamic micro-lesson (seed=${seed}) for "${skill.id}: ${skill.name}".
Return ONLY JSON:
{
  "skillId": "${skill.id}",
  "introTipEs": "2-sentence practical explanation in Spanish with 1 English example.",
  "exercises": [
    {"id": 1, "type": "LISTENING|CONTEXT_CHOICE|ERROR_SPOT", "audioScript": "string or null", "prompt": "string", "options": ["a","b","c","d"], "correctIndex": 0, "tipEs": "Short tip in Spanish"}
  ],
  "speakingChallengePromptEn": "Conversational prompt in English for the mandatory speaking check.",
  "speakingChallengeHintEs": "Hint in Spanish."
}
Include exactly 4 exercises (at least 1 LISTENING).`;

  const userPrompt = `${buildLearnerContext(user, master)}\nTarget: ${skill.name}\nGrammar: ${skill.grammarFocus.join(', ')}\nVocab: ${skill.vocabFocus.join(', ')}\nSpeaking Mission: ${skill.speakingMission}`;
  return callGeminiJson<LessonDrillPayload>(apiKey, systemPrompt, userPrompt, 0.85);
}

export async function evaluateSpeakingTurn(
  apiKey: string,
  user: UserProfile,
  master: CurriculumMaster,
  scenarioTitle: string,
  aiRole: string,
  history: { isUser: boolean; textEn: string }[],
  userTranscript: string
): Promise<SpeakingTurnFeedback> {
  const systemPrompt = `You are a warm, sharp English Speaking Coach playing "${aiRole}" in "${scenarioTitle}".
Adapt complexity to the learner's CEFR level and weave in their weak grammar points.
Keep aiReplyEn concise (1-3 sentences) ending with a natural question.
Return ONLY JSON:
{
  "userTranscriptDetected": "Exact English words",
  "score": 85,
  "pronunciationNoteEs": "Brief tip in Spanish on clarity/fluency",
  "grammarCorrectionEs": "Brief grammar tip in Spanish or '¡Perfecto!'",
  "betterWayToSayEn": "Natural native-like phrasing",
  "aiReplyEn": "Your in-character reply in English",
  "aiReplyTranslationEs": "Spanish translation",
  "xpEarned": 25
}`;

  const histText = history
    .slice(-6)
    .map((h) => `${h.isUser ? 'USER' : 'MODEL'}: ${h.textEn}`)
    .join('\n');
  const userPrompt = `${buildLearnerContext(user, master)}\n=== HISTORY ===\n${histText || 'None'}\n=== USER SPOKEN ===\n"${userTranscript}"`;
  return callGeminiJson<SpeakingTurnFeedback>(apiKey, systemPrompt, userPrompt, 0.65);
}
