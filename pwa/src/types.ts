export interface CurriculumSkill {
  id: string;
  name: string;
  category: string;
  grammarFocus: string[];
  vocabFocus: string[];
  speakingMission: string;
  xpReward: number;
}

export interface CurriculumUnit {
  id: string;
  title: string;
  skills: CurriculumSkill[];
}

export interface CefrLevelNode {
  cefr: string;
  title: string;
  description: string;
  units: CurriculumUnit[];
}

export interface CurriculumMaster {
  version: string;
  levels: CefrLevelNode[];
}

export interface SkillProgress {
  skillId: string;
  cefr: string;
  masteryScore: number;
  status: 'MASTERED' | 'REINFORCE' | 'IN_PROGRESS';
  mistakesCount: number;
  speakingCompleted: boolean;
}

export interface StudyPlanItem {
  skillId: string;
  focusType: 'REINFORCE' | 'NEW_UNLOCK' | 'SPEAKING_BOOST';
  reasonEs: string;
  completed: boolean;
}

export interface UserProfile {
  id: string;
  name: string;
  email: string;
  passwordHash: string;
  cefrLevel: string;
  xp: number;
  appLevel: number;
  streakDays: number;
  lastActiveDay: string;
  placementCompleted: boolean;
  progress: Record<string, SkillProgress>;
  studyPlan: StudyPlanItem[];
}

export interface PlacementQuestion {
  id: number;
  cefr: string;
  type: 'LISTENING' | 'COMPREHENSION' | 'GRAMMAR' | 'VOCABULARY';
  targetSkillId: string;
  audioScript?: string | null;
  passage?: string | null;
  question: string;
  options: string[];
  correctIndex: number;
  explanationEs: string;
}

export interface PlacementTestPayload {
  testTheme: string;
  questions: PlacementQuestion[];
}

export interface StudyPlanPayload {
  determinedCefr: string;
  diagnosticSummaryEs: string;
  initialSkillScores: { skillId: string; masteryScore: number; status: 'MASTERED' | 'REINFORCE' | 'IN_PROGRESS' }[];
  studyPlan: { skillId: string; focusType: 'REINFORCE' | 'NEW_UNLOCK' | 'SPEAKING_BOOST'; reasonEs: string }[];
}

export interface LessonDrillPayload {
  skillId: string;
  introTipEs: string;
  exercises: {
    id: number;
    type: string;
    audioScript?: string | null;
    prompt: string;
    options: string[];
    correctIndex: number;
    tipEs: string;
  }[];
  speakingChallengePromptEn: string;
  speakingChallengeHintEs: string;
}

export interface SpeakingTurnFeedback {
  userTranscriptDetected: string;
  score: number;
  pronunciationNoteEs: string;
  grammarCorrectionEs: string;
  betterWayToSayEn: string;
  aiReplyEn: string;
  aiReplyTranslationEs: string;
  xpEarned: number;
}
