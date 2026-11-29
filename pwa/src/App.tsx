import { useEffect, useState } from 'react';
import {
  ArrowLeft,
  CheckCircle2,
  ChevronRight,
  ExternalLink,
  Flame,
  Key,
  LogOut,
  Mic,
  Play,
  Sparkles,
  Square,
  Volume2,
} from 'lucide-react';
import curriculumData from './data/curriculum.json';
import {
  evaluateSpeakingTurn,
  generateLessonDrill,
  generatePlacementTest,
  generateStudyPlan,
  verifyGeminiApiKey,
} from './services/gemini';
import {
  calculateAppLevel,
  flattenSkills,
  getActiveUser,
  getAllUsers,
  getApiKey,
  saveApiKey,
  setActiveUserId,
  sha256,
  upsertUser,
} from './services/storage';
import { speakEnglish, SpeechSession, startSpeechRecognition } from './services/voice';
import {
  CurriculumMaster,
  LessonDrillPayload,
  PlacementQuestion,
  SpeakingTurnFeedback,
  UserProfile,
} from './types';

const master = curriculumData as CurriculumMaster;
const allSkills = flattenSkills(master);

const SCENARIOS = [
  { id: 'coffee', title: 'Artisan Café Order', titleEs: 'Pedir en Cafetería', cefr: 'A1', roleAi: 'Friendly London Barista', opening: 'Hi there! Welcome to Orbit Coffee. What can I get started for you today?', goalEs: 'Pide una bebida y pregunta por una recomendación.' },
  { id: 'travel', title: 'Hotel Check-in', titleEs: 'Check-in de Viaje', cefr: 'A2', roleAi: 'Hotel Receptionist', opening: 'Good evening! Welcome to Grand Horizon Hotel. Do you have a reservation?', goalEs: 'Confirma tu reserva y pide una habitación tranquila.' },
  { id: 'interview', title: 'Tech Job Interview', titleEs: 'Entrevista Laboral', cefr: 'B1', roleAi: 'Hiring Manager', opening: "Thanks for joining today! Could you tell me about a project you're proud of?", goalEs: 'Describe un logro usando el pasado correctamente.' },
  { id: 'standup', title: 'Daily Standup', titleEs: 'Reunión de Equipo', cefr: 'B2', roleAi: 'Engineering Lead', opening: 'Morning! How did your tasks go yesterday, and do you have any blockers today?', goalEs: 'Explica tu avance y posibles bloqueos.' },
  { id: 'debate', title: 'AI & Future Debate', titleEs: 'Debate Ejecutivo', cefr: 'C1', roleAi: 'Conference Moderator', opening: 'Some argue AI will replace creative roles entirely. Where do you stand on that?', goalEs: 'Argumenta con matices y conectores avanzados.' },
];

type Screen = 'home' | 'placement' | 'lesson' | 'speaking';

export default function App() {
  const [user, setUser] = useState<UserProfile | null>(() => getActiveUser());
  const [users, setUsers] = useState<UserProfile[]>(() => getAllUsers());
  const [apiKey, setApiKeyState] = useState<string>(() => getApiKey());
  const [screen, setScreen] = useState<Screen>('home');
  const [activeSkillId, setActiveSkillId] = useState<string>('');
  const [keyInput, setKeyInput] = useState(apiKey);

  // Auth states
  const [isRegister, setIsRegister] = useState(users.length === 0);
  const [name, setName] = useState('');
  const [email, setEmail] = useState('');
  const [password, setPassword] = useState('');
  const [authError, setAuthError] = useState('');

  const refreshUser = (u: UserProfile | null) => {
    setUser(u);
    setUsers(getAllUsers());
  };

  const handleAuth = async () => {
    setAuthError('');
    const cleanEmail = email.trim().toLowerCase();
    if (isRegister) {
      if (!name.trim() || !cleanEmail || password.length < 4) {
        setAuthError('Completa nombre, email y contraseña (mín. 4 caracteres).');
        return;
      }
      if (users.some((u) => u.email === cleanEmail)) {
        setAuthError('Ese email ya existe. Inicia sesión.');
        return;
      }
      const today = new Date().toISOString().slice(0, 10);
      const newUser: UserProfile = {
        id: crypto.randomUUID(),
        name: name.trim(),
        email: cleanEmail,
        passwordHash: await sha256(password),
        cefrLevel: 'UNASSESSED',
        xp: 0,
        appLevel: 1,
        streakDays: 1,
        lastActiveDay: today,
        placementCompleted: false,
        progress: {},
        studyPlan: [],
      };
      upsertUser(newUser);
      setActiveUserId(newUser.id);
      refreshUser(newUser);
    } else {
      const found = users.find((u) => u.email === cleanEmail);
      const hash = await sha256(password);
      if (!found || found.passwordHash !== hash) {
        setAuthError('Email o contraseña incorrectos.');
        return;
      }
      setActiveUserId(found.id);
      refreshUser(found);
    }
  };

  if (!user) {
    return (
      <div className="app-shell" style={{ justifyContent: 'center' }}>
        <div style={{ textAlign: 'center', marginBottom: 20 }}>
          <div style={{ width: 68, height: 68, borderRadius: '50%', margin: '0 auto 12px', background: 'linear-gradient(135deg,#00E5FF,#7C4DFF)', display: 'flex', alignItems: 'center', justifyContent: 'center' }}>
            <Sparkles size={34} color="#fff" />
          </div>
          <h1 style={{ margin: 0, fontSize: 26, letterSpacing: 1 }}>FLUENTQUEST AI</h1>
          <p style={{ margin: '4px 0 0', color: 'var(--muted)', fontSize: 13 }}>Domina el inglés hablando con IA adaptativa</p>
        </div>

        {users.length > 0 && (
          <div style={{ marginBottom: 16 }}>
            <div style={{ fontSize: 12, color: 'var(--cyan)', fontWeight: 700, marginBottom: 8 }}>Perfiles en este celular</div>
            <div style={{ display: 'flex', gap: 8, overflowX: 'auto', paddingBottom: 4 }}>
              {users.map((u) => (
                <button key={u.id} className="outline-btn" onClick={() => { setActiveUserId(u.id); refreshUser(u); }}>
                  <span>{u.name}</span>
                  <span style={{ color: 'var(--emerald)', fontSize: 11 }}>Nv.{u.appLevel} • {u.cefrLevel}</span>
                </button>
              ))}
            </div>
          </div>
        )}

        <div className="glass-card">
          <div style={{ display: 'flex', justifyContent: 'space-around', marginBottom: 14 }}>
            <button className="outline-btn" style={{ borderColor: !isRegister ? 'var(--cyan)' : 'transparent', color: !isRegister ? 'var(--cyan)' : 'var(--muted)' }} onClick={() => setIsRegister(false)}>Iniciar Sesión</button>
            <button className="outline-btn" style={{ borderColor: isRegister ? 'var(--cyan)' : 'transparent', color: isRegister ? 'var(--cyan)' : 'var(--muted)' }} onClick={() => setIsRegister(true)}>Crear Cuenta</button>
          </div>
          {isRegister && <input className="input" placeholder="Tu nombre" value={name} onChange={(e) => setName(e.target.value)} style={{ marginBottom: 10 }} />}
          <input className="input" placeholder="Email" value={email} onChange={(e) => setEmail(e.target.value)} style={{ marginBottom: 10 }} />
          <input className="input" type="password" placeholder="Contraseña" value={password} onChange={(e) => setPassword(e.target.value)} style={{ marginBottom: 12 }} />
          {authError && <div style={{ color: 'var(--coral)', fontSize: 12, marginBottom: 10 }}>{authError}</div>}
          <button className="neon-btn" onClick={handleAuth}>{isRegister ? 'EMPEZAR AVENTURA' : 'ENTRAR'}</button>
        </div>
      </div>
    );
  }

  if (!apiKey) {
    return (
      <AiStudioSetupScreen
        userName={user.name}
        initialKey={keyInput}
        onVerified={(validKey) => {
          saveApiKey(validKey);
          setApiKeyState(validKey);
          setKeyInput(validKey);
        }}
        onLogout={() => {
          setActiveUserId(null);
          refreshUser(null);
        }}
      />
    );
  }

  if (screen === 'placement') {
    return <PlacementScreen user={user} apiKey={apiKey} onDone={(updated) => { refreshUser(updated); setScreen('home'); }} onBack={() => setScreen('home')} />;
  }

  if (screen === 'lesson' && activeSkillId) {
    return <LessonScreen user={user} apiKey={apiKey} skillId={activeSkillId} onDone={(updated) => { refreshUser(updated); setScreen('home'); }} onBack={() => setScreen('home')} />;
  }

  if (screen === 'speaking') {
    return <SpeakingScreen user={user} apiKey={apiKey} onUpdateUser={refreshUser} onBack={() => setScreen('home')} />;
  }

  const lvlInfo = calculateAppLevel(user.xp);

  return (
    <div className="app-shell" style={{ gap: 14 }}>
      {/* RPG HUD */}
      <div className="glass-card" style={{ borderColor: 'rgba(0,229,255,0.4)' }}>
        <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center' }}>
          <div>
            <div style={{ fontSize: 19, fontWeight: 800 }}>Hola, {user.name}</div>
            <div style={{ fontSize: 12, color: 'var(--cyan)', fontWeight: 600 }}>Nivel {lvlInfo.level} • CEFR {user.cefrLevel}</div>
          </div>
          <div style={{ display: 'flex', alignItems: 'center', gap: 8 }}>
            <span style={{ background: 'rgba(255,179,0,0.18)', color: 'var(--gold)', padding: '6px 10px', borderRadius: 10, fontSize: 12, fontWeight: 700, display: 'inline-flex', alignItems: 'center', gap: 4 }}>
              <Flame size={14} /> {user.streakDays}d
            </span>
            <button className="outline-btn" style={{ padding: 8 }} title="Cambiar API Key" onClick={() => { saveApiKey(''); setApiKeyState(''); }}>
              <Key size={16} color="#00E676" />
            </button>
            <button className="outline-btn" style={{ padding: 8 }} onClick={() => { setActiveUserId(null); refreshUser(null); }}>
              <LogOut size={16} />
            </button>
          </div>
        </div>
        <div style={{ height: 8, background: 'var(--border)', borderRadius: 6, marginTop: 12, overflow: 'hidden' }}>
          <div style={{ width: `${Math.min(100, (lvlInfo.inLevel / lvlInfo.needed) * 100)}%`, height: '100%', background: 'var(--emerald)' }} />
        </div>
        <div style={{ fontSize: 11, color: 'var(--muted)', marginTop: 6 }}>{lvlInfo.inLevel} / {lvlInfo.needed} XP • Total {user.xp} XP</div>
      </div>

      {/* Speaking Arena CTA */}
      <button className="neon-btn" style={{ background: 'linear-gradient(90deg, var(--violet), var(--cyan))', color: '#fff' }} onClick={() => setScreen('speaking')}>
        <Mic size={18} /> ARENA DE CONVERSACIÓN IA (HABLAR)
      </button>

      {/* Placement Test CTA */}
      <div className="glass-card" style={{ cursor: 'pointer', borderColor: !user.placementCompleted ? 'var(--gold)' : 'var(--border)', display: 'flex', alignItems: 'center', justifyContent: 'space-between' }} onClick={() => setScreen('placement')}>
        <div style={{ display: 'flex', alignItems: 'center', gap: 12 }}>
          <Sparkles size={22} color={!user.placementCompleted ? '#FFB300' : '#00E5FF'} />
          <div>
            <div style={{ fontWeight: 700, fontSize: 14 }}>{!user.placementCompleted ? 'Evaluación Inicial Dinámica (20 Preguntas)' : 'Re-evaluar Nivel con Nuevo Test IA'}</div>
            <div style={{ fontSize: 12, color: 'var(--muted)' }}>Siempre diferente • Listening, comprensión y gramática</div>
          </div>
        </div>
        <ChevronRight size={18} color="#94A3B8" />
      </div>

      <div style={{ fontSize: 12, fontWeight: 800, color: 'var(--cyan)', letterSpacing: 1 }}>TU PLAN DE ESTUDIOS PERSONALIZADO</div>

      {user.studyPlan.length === 0 ? (
        <div className="glass-card" style={{ color: 'var(--muted)', fontSize: 13 }}>
          Completa la Evaluación Inicial de 20 preguntas para que Gemini genere tu ruta personalizada.
        </div>
      ) : (
        user.studyPlan.map((item) => {
          const found = allSkills.find((s) => s.skill.id === item.skillId);
          if (!found) return null;
          const prog = user.progress[item.skillId];
          const badgeColor = item.focusType === 'REINFORCE' ? 'var(--gold)' : item.focusType === 'SPEAKING_BOOST' ? 'var(--violet)' : 'var(--emerald)';
          return (
            <div key={item.skillId} className="glass-card" style={{ cursor: 'pointer', display: 'flex', alignItems: 'center', gap: 12 }} onClick={() => { setActiveSkillId(item.skillId); setScreen('lesson'); }}>
              <div style={{ width: 42, height: 42, borderRadius: '50%', background: 'rgba(255,255,255,0.06)', color: badgeColor, display: 'flex', alignItems: 'center', justifyContent: 'center', fontWeight: 800, fontSize: 12 }}>
                {found.cefr}
              </div>
              <div style={{ flex: 1 }}>
                <div style={{ fontWeight: 700, fontSize: 14, display: 'flex', alignItems: 'center', gap: 6 }}>
                  {found.skill.name}
                  {item.completed && <CheckCircle2 size={15} color="#00E676" />}
                </div>
                <div style={{ fontSize: 12, color: 'var(--muted)' }}>{item.reasonEs}</div>
                <div style={{ fontSize: 11, color: badgeColor, fontWeight: 600, marginTop: 4 }}>{item.focusType} • Dominio: {prog?.masteryScore ?? 0}% • +{found.skill.xpReward} XP</div>
              </div>
              <Play size={18} color="#00E5FF" />
            </div>
          );
        })
      )}
    </div>
  );
}

function PlacementScreen({ user, apiKey, onDone, onBack }: { user: UserProfile; apiKey: string; onDone: (u: UserProfile) => void; onBack: () => void }) {
  const [loading, setLoading] = useState(true);
  const [analyzing, setAnalyzing] = useState(false);
  const [error, setError] = useState('');
  const [theme, setTheme] = useState('');
  const [questions, setQuestions] = useState<PlacementQuestion[]>([]);
  const [idx, setIdx] = useState(0);
  const [selected, setSelected] = useState<number | null>(null);
  const [answers, setAnswers] = useState<{ questionId: number; cefr: string; type: string; targetSkillId: string; isCorrect: boolean }[]>([]);
  const [result, setResult] = useState<{
    finalCefr: string;
    summary: string;
    xpEarned: number;
    correct: number;
    byType: Record<string, { correct: number; total: number }>;
    byCefr: Record<string, { correct: number; total: number }>;
    studyPlanPreview: { skillId: string; focusType: string; reasonEs: string }[];
    updatedUser: UserProfile;
  } | null>(null);

  useEffect(() => {
    generatePlacementTest(apiKey, master)
      .then((res) => { setTheme(res.testTheme); setQuestions(res.questions.slice(0, 20)); })
      .catch((e) => setError(e.message))
      .finally(() => setLoading(false));
  }, [apiKey]);

  const finish = async (allAnswers: typeof answers) => {
    setAnalyzing(true);
    try {
      const plan = await generateStudyPlan(apiKey, user, master, allAnswers);
      const correct = allAnswers.filter((a) => a.isCorrect).length;
      const xpEarned = 100 + correct * 10;
      const newXp = user.xp + xpEarned;

      // Score by type and by CEFR level
      const byType: Record<string, { correct: number; total: number }> = {};
      const byCefr: Record<string, { correct: number; total: number }> = {};
      for (const a of allAnswers) {
        if (!byType[a.type]) byType[a.type] = { correct: 0, total: 0 };
        byType[a.type].total++;
        if (a.isCorrect) byType[a.type].correct++;
        if (!byCefr[a.cefr]) byCefr[a.cefr] = { correct: 0, total: 0 };
        byCefr[a.cefr].total++;
        if (a.isCorrect) byCefr[a.cefr].correct++;
      }

      const newProgress = { ...user.progress };
      for (const s of plan.initialSkillScores) {
        const cefr = allSkills.find((x) => x.skill.id === s.skillId)?.cefr || plan.determinedCefr;
        newProgress[s.skillId] = { skillId: s.skillId, cefr, masteryScore: s.masteryScore, status: s.status, mistakesCount: 0, speakingCompleted: false };
      }
      const updatedUser: UserProfile = {
        ...user,
        cefrLevel: plan.determinedCefr,
        xp: newXp,
        appLevel: calculateAppLevel(newXp).level,
        placementCompleted: true,
        progress: newProgress,
        studyPlan: plan.studyPlan.map((p) => ({ ...p, completed: false })),
      };
      upsertUser(updatedUser);
      setResult({
        finalCefr: plan.determinedCefr,
        summary: plan.diagnosticSummaryEs,
        xpEarned,
        correct,
        byType,
        byCefr,
        studyPlanPreview: plan.studyPlan.slice(0, 4),
        updatedUser,
      });
    } catch (e: unknown) {
      setError(e instanceof Error ? e.message : 'Error al analizar resultados.');
    } finally {
      setAnalyzing(false);
    }
  };

  // ── RESULTS SCREEN ──
  if (result) {
    const cefrColors: Record<string, string> = { A1: '#00E676', A2: '#00E5FF', B1: '#7C4DFF', B2: '#FFB300', C1: '#FF5252', C2: '#FF4081' };
    const typeLabels: Record<string, string> = { LISTENING: '🎧 Listening', COMPREHENSION: '📖 Comprensión', GRAMMAR: '✍️ Gramática', VOCABULARY: '💬 Vocabulario' };
    const focusColors: Record<string, string> = { REINFORCE: '#FFB300', NEW_UNLOCK: '#00E676', SPEAKING_BOOST: '#7C4DFF' };
    const totalQ = result.correct + (20 - result.correct);
    const pct = Math.round((result.correct / totalQ) * 100);

    return (
      <div className="app-shell" style={{ gap: 14, overflowY: 'auto' }}>
        {/* Header */}
        <div style={{ textAlign: 'center', paddingTop: 8 }}>
          <div style={{ fontSize: 11, color: 'var(--muted)', letterSpacing: 2, marginBottom: 6 }}>EVALUACIÓN COMPLETADA</div>
          <div style={{
            display: 'inline-block',
            padding: '10px 28px',
            borderRadius: 20,
            background: `${cefrColors[result.finalCefr] || '#00E5FF'}22`,
            border: `2px solid ${cefrColors[result.finalCefr] || '#00E5FF'}`,
            marginBottom: 4
          }}>
            <span style={{ fontSize: 48, fontWeight: 900, color: cefrColors[result.finalCefr] || '#00E5FF' }}>{result.finalCefr}</span>
          </div>
          <div style={{ fontSize: 13, color: 'var(--muted)' }}>Tu nivel CEFR actual</div>
        </div>

        {/* Score summary */}
        <div className="glass-card" style={{ display: 'flex', justifyContent: 'space-around', textAlign: 'center' }}>
          <div>
            <div style={{ fontSize: 28, fontWeight: 900, color: 'var(--emerald)' }}>{result.correct}/20</div>
            <div style={{ fontSize: 11, color: 'var(--muted)' }}>Respuestas correctas</div>
          </div>
          <div style={{ width: 1, background: 'var(--border)' }} />
          <div>
            <div style={{ fontSize: 28, fontWeight: 900, color: 'var(--cyan)' }}>{pct}%</div>
            <div style={{ fontSize: 11, color: 'var(--muted)' }}>Precisión global</div>
          </div>
          <div style={{ width: 1, background: 'var(--border)' }} />
          <div>
            <div style={{ fontSize: 28, fontWeight: 900, color: 'var(--gold)' }}>+{result.xpEarned}</div>
            <div style={{ fontSize: 11, color: 'var(--muted)' }}>XP ganados</div>
          </div>
        </div>

        {/* Diagnostic text */}
        <div className="glass-card" style={{ borderColor: 'rgba(0,229,255,0.3)' }}>
          <div style={{ fontSize: 11, color: 'var(--cyan)', fontWeight: 800, marginBottom: 6 }}>📊 DIAGNÓSTICO IA PERSONALIZADO</div>
          <div style={{ fontSize: 13, lineHeight: 1.6, color: 'var(--text)' }}>{result.summary}</div>
        </div>

        {/* Score by skill type */}
        <div className="glass-card">
          <div style={{ fontSize: 11, color: 'var(--violet)', fontWeight: 800, marginBottom: 10 }}>RENDIMIENTO POR HABILIDAD</div>
          {Object.entries(result.byType).map(([type, { correct: c, total: t }]) => {
            const typePct = Math.round((c / t) * 100);
            const barColor = typePct >= 75 ? '#00E676' : typePct >= 50 ? '#FFB300' : '#FF5252';
            return (
              <div key={type} style={{ marginBottom: 10 }}>
                <div style={{ display: 'flex', justifyContent: 'space-between', fontSize: 12, marginBottom: 4 }}>
                  <span style={{ color: 'var(--text)', fontWeight: 600 }}>{typeLabels[type] || type}</span>
                  <span style={{ color: barColor, fontWeight: 700 }}>{c}/{t} ({typePct}%)</span>
                </div>
                <div style={{ height: 7, background: 'var(--border)', borderRadius: 4, overflow: 'hidden' }}>
                  <div style={{ width: `${typePct}%`, height: '100%', background: barColor, borderRadius: 4, transition: 'width 0.6s ease' }} />
                </div>
              </div>
            );
          })}
        </div>

        {/* Score by CEFR level */}
        <div className="glass-card">
          <div style={{ fontSize: 11, color: 'var(--gold)', fontWeight: 800, marginBottom: 10 }}>RENDIMIENTO POR NIVEL CEFR</div>
          <div style={{ display: 'flex', gap: 8, flexWrap: 'wrap' }}>
            {(['A1','A2','B1','B2','C1','C2']).map((lvl) => {
              const d = result.byCefr[lvl];
              if (!d) return null;
              const lvlPct = Math.round((d.correct / d.total) * 100);
              const isCurrentCefr = lvl === result.finalCefr;
              return (
                <div key={lvl} style={{
                  flex: '1 1 80px',
                  textAlign: 'center',
                  padding: '10px 6px',
                  borderRadius: 12,
                  border: `1.5px solid ${isCurrentCefr ? cefrColors[lvl] : 'var(--border)'}`,
                  background: isCurrentCefr ? `${cefrColors[lvl]}18` : 'transparent'
                }}>
                  <div style={{ fontSize: 13, fontWeight: 800, color: cefrColors[lvl] || '#fff' }}>{lvl}</div>
                  <div style={{ fontSize: 18, fontWeight: 900, color: lvlPct >= 70 ? '#00E676' : '#FF5252' }}>{lvlPct}%</div>
                  <div style={{ fontSize: 10, color: 'var(--muted)' }}>{d.correct}/{d.total}</div>
                  {isCurrentCefr && <div style={{ fontSize: 9, color: cefrColors[lvl], fontWeight: 700, marginTop: 2 }}>TU NIVEL</div>}
                </div>
              );
            })}
          </div>
        </div>

        {/* Study plan preview */}
        {result.studyPlanPreview.length > 0 && (
          <div className="glass-card">
            <div style={{ fontSize: 11, color: 'var(--emerald)', fontWeight: 800, marginBottom: 10 }}>📚 PRIMEROS PASOS DE TU PLAN DE ESTUDIOS</div>
            {result.studyPlanPreview.map((item, i) => {
              const found = allSkills.find((s) => s.skill.id === item.skillId);
              const col = focusColors[item.focusType] || 'var(--cyan)';
              return (
                <div key={i} style={{ display: 'flex', gap: 10, marginBottom: 10, alignItems: 'flex-start' }}>
                  <div style={{ width: 28, height: 28, borderRadius: '50%', background: `${col}22`, border: `1px solid ${col}`, display: 'flex', alignItems: 'center', justifyContent: 'center', fontSize: 11, fontWeight: 800, color: col, flexShrink: 0 }}>
                    {i + 1}
                  </div>
                  <div>
                    <div style={{ fontSize: 13, fontWeight: 700, color: 'var(--text)' }}>{found?.skill.name || item.skillId}</div>
                    <div style={{ fontSize: 11, color: 'var(--muted)' }}>{item.reasonEs}</div>
                    <div style={{ fontSize: 10, color: col, fontWeight: 600, marginTop: 2 }}>{item.focusType}</div>
                  </div>
                </div>
              );
            })}
          </div>
        )}

        <button className="neon-btn" onClick={() => onDone(result.updatedUser)}>
          VER PLAN COMPLETO Y EMPEZAR →
        </button>
      </div>
    );
  }

  if (analyzing) {
    return (
      <div className="app-shell" style={{ justifyContent: 'center', alignItems: 'center', gap: 16, textAlign: 'center' }}>
        <div style={{ width: 60, height: 60, borderRadius: '50%', border: '3px solid var(--cyan)', borderTopColor: 'transparent', animation: 'spin 1s linear infinite' }} />
        <div>
          <div style={{ fontWeight: 700, fontSize: 16 }}>Analizando tus respuestas...</div>
          <div style={{ color: 'var(--muted)', fontSize: 13, marginTop: 4 }}>Gemini está determinando tu nivel y diseñando tu plan personalizado</div>
        </div>
        <style>{`@keyframes spin { to { transform: rotate(360deg); } }`}</style>
      </div>
    );
  }

  if (loading) {
    return <div className="app-shell" style={{ justifyContent: 'center', alignItems: 'center' }}><p>Gemini está generando tu evaluación única de 20 preguntas...</p></div>;
  }

  if (error || questions.length === 0) {
    return (
      <div className="app-shell" style={{ justifyContent: 'center' }}>
        <div className="glass-card">
          <div style={{ color: 'var(--coral)', fontWeight: 700 }}>Error</div>
          <p style={{ fontSize: 13, color: 'var(--muted)' }}>{error}</p>
          <button className="neon-btn" onClick={onBack}>Volver</button>
        </div>
      </div>
    );
  }

  const q = questions[idx];

  return (
    <div className="app-shell" style={{ gap: 12 }}>
      <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center' }}>
        <button className="outline-btn" onClick={onBack}><ArrowLeft size={16} /> Salir</button>
        <span style={{ fontWeight: 700 }}>Pregunta {idx + 1}/{questions.length}</span>
        <span style={{ color: 'var(--cyan)', fontWeight: 800 }}>{q.cefr}</span>
      </div>
      <div style={{ fontSize: 11, color: 'var(--muted)' }}>Tema: {theme} • {q.type}</div>

      {q.audioScript && (
        <div className="glass-card" style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', borderColor: 'var(--cyan)' }}>
          <span style={{ fontSize: 13, fontWeight: 700 }}>Audio de Comprensión</span>
          <div style={{ display: 'flex', gap: 8 }}>
            <button className="outline-btn" onClick={() => speakEnglish(q.audioScript!, false)}><Volume2 size={16} color="#00E5FF" /> Normal</button>
            <button className="outline-btn" onClick={() => speakEnglish(q.audioScript!, true)}>0.8x</button>
          </div>
        </div>
      )}

      {q.passage && <div className="glass-card" style={{ fontSize: 14, lineHeight: 1.5 }}>{q.passage}</div>}

      <div style={{ fontSize: 17, fontWeight: 700, margin: '6px 0' }}>{q.question}</div>

      <div style={{ flex: 1 }}>
        {q.options.map((opt, i) => {
          const cls = selected === null ? 'option-btn' : i === q.correctIndex ? 'option-btn correct' : i === selected ? 'option-btn wrong' : 'option-btn';
          return (
            <button key={i} className={cls} disabled={selected !== null} onClick={() => {
              setSelected(i);
              setAnswers([...answers, { questionId: q.id, cefr: q.cefr, type: q.type, targetSkillId: q.targetSkillId, isCorrect: i === q.correctIndex }]);
            }}>
              {String.fromCharCode(65 + i)}. {opt}
            </button>
          );
        })}
        {selected !== null && <div className="glass-card" style={{ fontSize: 13, marginTop: 8 }}>{q.explanationEs}</div>}
      </div>

      <button className="neon-btn" disabled={selected === null} onClick={() => {
        if (idx < questions.length - 1) { setIdx(idx + 1); setSelected(null); }
        else finish(answers);
      }}>
        {idx < questions.length - 1 ? 'SIGUIENTE' : 'FINALIZAR Y CREAR PLAN'}
      </button>
    </div>
  );
}

function LessonScreen({ user, apiKey, skillId, onDone, onBack }: { user: UserProfile; apiKey: string; skillId: string; onDone: (u: UserProfile) => void; onBack: () => void }) {
  const found = allSkills.find((s) => s.skill.id === skillId)!;
  const [drill, setDrill] = useState<LessonDrillPayload | null>(null);
  const [exIdx, setExIdx] = useState(0);
  const [selected, setSelected] = useState<number | null>(null);
  const [mistakes, setMistakes] = useState(0);
  const [speakingPhase, setSpeakingPhase] = useState(false);
  const [spoken, setSpoken] = useState('');
  const [listening, setListening] = useState(false);
  const [rec, setRec] = useState<SpeechSession | null>(null);

  useEffect(() => {
    generateLessonDrill(apiKey, user, master, skillId).then(setDrill);
  }, [apiKey, user, skillId]);

  if (!drill) return <div className="app-shell" style={{ justifyContent: 'center', alignItems: 'center' }}>Generando práctica personalizada...</div>;

  const complete = () => {
    const mastery = Math.max(30, Math.min(100, Math.round((100 - mistakes * 15) * 0.5 + 45)));
    const newXp = user.xp + found.skill.xpReward;
    const updated: UserProfile = {
      ...user,
      xp: newXp,
      appLevel: calculateAppLevel(newXp).level,
      progress: {
        ...user.progress,
        [skillId]: { skillId, cefr: found.cefr, masteryScore: mastery, status: mastery >= 80 ? 'MASTERED' : 'REINFORCE', mistakesCount: mistakes, speakingCompleted: true },
      },
      studyPlan: user.studyPlan.map((p) => (p.skillId === skillId && mastery >= 75 ? { ...p, completed: true } : p)),
    };
    upsertUser(updated);
    onDone(updated);
  };

  if (speakingPhase) {
    return (
      <div className="app-shell" style={{ justifyContent: 'space-between' }}>
        <button className="outline-btn" onClick={onBack}><ArrowLeft size={16} /> Volver</button>
        <div className="glass-card" style={{ borderColor: 'var(--violet)' }}>
          <div style={{ fontSize: 11, color: 'var(--violet)', fontWeight: 800 }}>PRÁCTICA ORAL OBLIGATORIA</div>
          <h3>{drill.speakingChallengePromptEn}</h3>
          <p style={{ fontSize: 13, color: 'var(--muted)' }}>Tip: {drill.speakingChallengeHintEs}</p>
          <button className="outline-btn" onClick={() => speakEnglish(drill.speakingChallengePromptEn)}><Volume2 size={16} /> Escuchar pregunta</button>
        </div>
        <div style={{ display: 'flex', flexDirection: 'column', alignItems: 'center', gap: 10 }}>
          {spoken && <div className="glass-card" style={{ width: '100%', color: 'var(--emerald)' }}>"{spoken}"</div>}
          <button className={`mic-fab ${listening ? 'listening' : ''}`} onClick={() => {
            if (listening) { rec?.stop(); setListening(false); }
            else {
              setListening(true);
              setRec(startSpeechRecognition((t) => setSpoken(t), () => setListening(false)));
            }
          }}>
            {listening ? <Square size={26} /> : <Mic size={28} />}
          </button>
          <span style={{ fontSize: 12, color: 'var(--muted)' }}>{listening ? 'Escuchando... Toca para detener' : 'Toca el micrófono y responde en inglés'}</span>
        </div>
        <button className="neon-btn" disabled={!spoken} onClick={complete}>COMPLETAR LECCIÓN (+{found.skill.xpReward} XP)</button>
      </div>
    );
  }

  const ex = drill.exercises[exIdx];
  return (
    <div className="app-shell" style={{ gap: 12 }}>
      <button className="outline-btn" onClick={onBack}><ArrowLeft size={16} /> {found.skill.name}</button>
      <div className="glass-card" style={{ fontSize: 13, color: 'var(--cyan)' }}>{drill.introTipEs}</div>
      {ex.audioScript && <button className="outline-btn" onClick={() => speakEnglish(ex.audioScript!)}><Volume2 size={16} /> Escuchar Audio</button>}
      <div style={{ fontWeight: 700, fontSize: 17 }}>{ex.prompt}</div>
      <div style={{ flex: 1 }}>
        {ex.options.map((opt, i) => (
          <button key={i} className={selected === null ? 'option-btn' : i === ex.correctIndex ? 'option-btn correct' : i === selected ? 'option-btn wrong' : 'option-btn'} disabled={selected !== null} onClick={() => { setSelected(i); if (i !== ex.correctIndex) setMistakes(mistakes + 1); }}>
            {opt}
          </button>
        ))}
        {selected !== null && <div style={{ color: 'var(--gold)', fontSize: 13 }}>{ex.tipEs}</div>}
      </div>
      <button className="neon-btn" disabled={selected === null} onClick={() => {
        if (exIdx < drill.exercises.length - 1) { setExIdx(exIdx + 1); setSelected(null); }
        else { setSpeakingPhase(true); speakEnglish(drill.speakingChallengePromptEn); }
      }}>{exIdx < drill.exercises.length - 1 ? 'CONTINUAR' : 'RETO FINAL: HABLAR'}</button>
    </div>
  );
}

function SpeakingScreen({ user, apiKey, onUpdateUser, onBack }: { user: UserProfile; apiKey: string; onUpdateUser: (u: UserProfile) => void; onBack: () => void }) {
  const [scenario, setScenario] = useState(SCENARIOS[0]);
  const [messages, setMessages] = useState<{ isUser: boolean; textEn: string; translationEs?: string; fb?: SpeakingTurnFeedback }[]>([
    { isUser: false, textEn: SCENARIOS[0].opening, translationEs: SCENARIOS[0].goalEs },
  ]);
  const [listening, setListening] = useState(false);
  const [transcript, setTranscript] = useState('');
  const [loading, setLoading] = useState(false);
  const [rec, setRec] = useState<SpeechSession | null>(null);

  const selectScenario = (sc: typeof SCENARIOS[0]) => {
    setScenario(sc);
    setMessages([{ isUser: false, textEn: sc.opening, translationEs: sc.goalEs }]);
    speakEnglish(sc.opening);
  };

  const sendTurn = async (text: string) => {
    if (!text.trim()) return;
    setLoading(true);
    try {
      const fb = await evaluateSpeakingTurn(apiKey, user, master, scenario.title, scenario.roleAi, messages, text);
      setMessages((prev) => [
        ...prev,
        { isUser: true, textEn: fb.userTranscriptDetected || text, fb },
        { isUser: false, textEn: fb.aiReplyEn, translationEs: fb.aiReplyTranslationEs },
      ]);
      speakEnglish(fb.aiReplyEn);
      const newXp = user.xp + fb.xpEarned;
      onUpdateUser(upsertUser({ ...user, xp: newXp, appLevel: calculateAppLevel(newXp).level }));
    } finally {
      setLoading(false);
      setTranscript('');
    }
  };

  return (
    <div className="app-shell" style={{ gap: 10 }}>
      <div style={{ display: 'flex', alignItems: 'center', gap: 10 }}>
        <button className="outline-btn" onClick={onBack}><ArrowLeft size={16} /></button>
        <div>
          <div style={{ fontWeight: 800, fontSize: 17 }}>Speaking Arena IA</div>
          <div style={{ fontSize: 11, color: 'var(--cyan)' }}>Conversación real adaptada a tu nivel</div>
        </div>
      </div>

      <div style={{ display: 'flex', gap: 8, overflowX: 'auto', paddingBottom: 4 }}>
        {SCENARIOS.map((sc) => (
          <button key={sc.id} className="outline-btn" style={{ background: sc.id === scenario.id ? 'var(--violet)' : 'var(--glass)', whiteSpace: 'nowrap' }} onClick={() => selectScenario(sc)}>
            {sc.cefr} • {sc.titleEs}
          </button>
        ))}
      </div>

      <div style={{ flex: 1, overflowY: 'auto', display: 'flex', flexDirection: 'column', gap: 10 }}>
        {messages.map((m, i) => (
          <div key={i} className="glass-card" style={{ alignSelf: m.isUser ? 'flex-end' : 'flex-start', maxWidth: '88%', borderColor: m.isUser ? 'var(--cyan)' : 'var(--violet)' }}>
            <div style={{ display: 'flex', justifyContent: 'space-between', fontSize: 11, color: m.isUser ? 'var(--cyan)' : 'var(--violet)', fontWeight: 700 }}>
              <span>{m.isUser ? 'Tú' : scenario.roleAi}</span>
              {!m.isUser && <Volume2 size={15} style={{ cursor: 'pointer' }} onClick={() => speakEnglish(m.textEn)} />}
            </div>
            <div style={{ fontSize: 14, marginTop: 4 }}>{m.textEn}</div>
            {m.translationEs && <div style={{ fontSize: 12, color: 'var(--muted)', marginTop: 4 }}>{m.translationEs}</div>}
            {m.fb && (
              <div style={{ borderTop: '1px solid var(--border)', marginTop: 8, paddingTop: 6, fontSize: 12 }}>
                <div style={{ color: 'var(--emerald)', fontWeight: 700 }}>Score: {m.fb.score}/100 (+{m.fb.xpEarned} XP)</div>
                <div style={{ color: 'var(--muted)' }}>Pronunciación: {m.fb.pronunciationNoteEs}</div>
                <div style={{ color: 'var(--gold)' }}>Gramática: {m.fb.grammarCorrectionEs}</div>
                <div style={{ color: 'var(--cyan)' }}>Mejor forma: "{m.fb.betterWayToSayEn}"</div>
              </div>
            )}
          </div>
        ))}
      </div>

      {transcript && <div style={{ fontSize: 12, color: 'var(--emerald)' }}>Detectado: "{transcript}"</div>}

      <div style={{ display: 'flex', justifyContent: 'center', alignItems: 'center', gap: 14, paddingTop: 6 }}>
        {loading ? (
          <span>Evaluando tu inglés...</span>
        ) : (
          <>
            <button className={`mic-fab ${listening ? 'listening' : ''}`} onClick={() => {
              if (listening) { rec?.stop(); setListening(false); sendTurn(transcript); }
              else {
                setListening(true);
                setRec(startSpeechRecognition((t) => setTranscript(t), () => setListening(false)));
              }
            }}>
              {listening ? <Square size={26} /> : <Mic size={28} />}
            </button>
            <span style={{ fontSize: 13, color: 'var(--muted)' }}>{listening ? 'Habla ahora... Toca para enviar' : 'Toca para hablar'}</span>
          </>
        )}
      </div>
    </div>
  );
}

function AiStudioSetupScreen({
  userName,
  initialKey,
  onVerified,
  onLogout,
}: {
  userName: string;
  initialKey: string;
  onVerified: (key: string) => void;
  onLogout: () => void;
}) {
  const [key, setKey] = useState(initialKey);
  const [checking, setChecking] = useState(false);
  const [error, setError] = useState('');

  const handleVerify = async () => {
    setError('');
    setChecking(true);
    try {
      await verifyGeminiApiKey(key);
      onVerified(key.trim());
    } catch (e: unknown) {
      setError(e instanceof Error ? e.message : 'Error al validar la clave.');
    } finally {
      setChecking(false);
    }
  };

  return (
    <div className="app-shell" style={{ justifyContent: 'center', gap: 14 }}>
      <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center' }}>
        <span style={{ fontSize: 12, color: 'var(--cyan)', fontWeight: 700 }}>BIENVENIDO, {userName.toUpperCase()}</span>
        <button className="outline-btn" style={{ padding: '6px 10px' }} onClick={onLogout}>
          <LogOut size={14} /> Cambiar cuenta
        </button>
      </div>

      <div style={{ textAlign: 'center', margin: '6px 0' }}>
        <div style={{ width: 60, height: 60, borderRadius: '50%', margin: '0 auto 10px', background: 'rgba(0,229,255,0.14)', border: '1px solid var(--cyan)', display: 'flex', alignItems: 'center', justifyContent: 'center' }}>
          <Key size={28} color="#00E5FF" />
        </div>
        <h2 style={{ margin: 0, fontSize: 22 }}>Configura Google AI Studio</h2>
        <p style={{ margin: '6px 0 0', fontSize: 13, color: 'var(--muted)' }}>
          Para generar evaluaciones únicas, tu plan de estudio y conversar por voz, conecta tu clave gratuita de Google.
        </p>
      </div>

      <div className="glass-card" style={{ display: 'flex', flexDirection: 'column', gap: 12 }}>
        <div>
          <div style={{ fontSize: 12, color: 'var(--cyan)', fontWeight: 800 }}>PASO 1 — Abre Google AI Studio</div>
          <div style={{ fontSize: 13, color: 'var(--muted)', margin: '4px 0 8px' }}>
            Inicia sesión con tu cuenta de Google y acepta los términos si es tu primera vez.
          </div>
          <a
            href="https://aistudio.google.com/apikey"
            target="_blank"
            rel="noopener noreferrer"
            className="outline-btn"
            style={{ width: '100%', justifyContent: 'center', textDecoration: 'none', borderColor: 'var(--cyan)', color: 'var(--cyan)', fontWeight: 700 }}
          >
            <ExternalLink size={16} /> Ir a Google AI Studio (aistudio.google.com)
          </a>
        </div>

        <div style={{ borderTop: '1px solid var(--border)', paddingTop: 10 }}>
          <div style={{ fontSize: 12, color: 'var(--violet)', fontWeight: 800 }}>PASO 2 — Crea y copia tu API Key</div>
          <div style={{ fontSize: 13, color: 'var(--muted)', marginTop: 4 }}>
            Toca <b>"Create API key"</b>, selecciona un proyecto (o crea uno nuevo) y copia la clave que empieza por <code>AIza...</code>.
          </div>
        </div>

        <div style={{ borderTop: '1px solid var(--border)', paddingTop: 10 }}>
          <div style={{ fontSize: 12, color: 'var(--emerald)', fontWeight: 800, marginBottom: 6 }}>PASO 3 — Pégala aquí abajo</div>
          <input
            className="input"
            placeholder="Pega tu clave AIza..."
            value={key}
            onChange={(e) => setKey(e.target.value)}
          />
          <div style={{ fontSize: 11, color: 'var(--muted)', marginTop: 6 }}>
            Tu clave se guarda únicamente en este teléfono.
          </div>
        </div>

        {error && <div style={{ color: 'var(--coral)', fontSize: 12 }}>{error}</div>}

        <button className="neon-btn" disabled={checking || !key.trim()} onClick={handleVerify}>
          {checking ? 'VERIFICANDO CONEXIÓN...' : 'VERIFICAR Y ENTRAR AL MENÚ'}
        </button>
      </div>
    </div>
  );
}
