import { CurriculumMaster, CurriculumSkill, UserProfile } from '../types';

const USERS_KEY = 'fq_users_v1';
const ACTIVE_USER_KEY = 'fq_active_user_v1';
const API_KEY_STORAGE = 'fq_gemini_key_v1';

export async function sha256(text: string): Promise<string> {
  const data = new TextEncoder().encode(text);
  const hash = await crypto.subtle.digest('SHA-256', data);
  return Array.from(new Uint8Array(hash))
    .map((b) => b.toString(16).padStart(2, '0'))
    .join('');
}

export function calculateAppLevel(xp: number): { level: number; inLevel: number; needed: number } {
  let level = 1;
  let threshold = 200;
  let remaining = xp;
  while (remaining >= threshold) {
    remaining -= threshold;
    level++;
    threshold = Math.floor(threshold * 1.25);
  }
  return { level, inLevel: remaining, needed: threshold };
}

export function getApiKey(): string {
  return localStorage.getItem(API_KEY_STORAGE) || '';
}

export function saveApiKey(key: string): void {
  localStorage.setItem(API_KEY_STORAGE, key.trim());
}

export function getAllUsers(): UserProfile[] {
  try {
    const raw = localStorage.getItem(USERS_KEY);
    return raw ? JSON.parse(raw) : [];
  } catch {
    return [];
  }
}

export function saveAllUsers(users: UserProfile[]): void {
  localStorage.setItem(USERS_KEY, JSON.stringify(users));
}

export function getActiveUser(): UserProfile | null {
  const id = localStorage.getItem(ACTIVE_USER_KEY);
  if (!id) return null;
  return getAllUsers().find((u) => u.id === id) || null;
}

export function setActiveUserId(id: string | null): void {
  if (!id) localStorage.removeItem(ACTIVE_USER_KEY);
  else localStorage.setItem(ACTIVE_USER_KEY, id);
}

export function upsertUser(updated: UserProfile): UserProfile {
  const users = getAllUsers();
  const idx = users.findIndex((u) => u.id === updated.id);
  if (idx >= 0) users[idx] = updated;
  else users.push(updated);
  saveAllUsers(users);
  return updated;
}

export function flattenSkills(master: CurriculumMaster): { cefr: string; skill: CurriculumSkill }[] {
  const out: { cefr: string; skill: CurriculumSkill }[] = [];
  for (const lvl of master.levels) {
    for (const unit of lvl.units) {
      for (const skill of unit.skills) {
        out.push({ cefr: lvl.cefr, skill });
      }
    }
  }
  return out;
}

export function buildLearnerContext(user: UserProfile, master: CurriculumMaster): string {
  const all = flattenSkills(master);
  const mastered: string[] = [];
  const reinforce: string[] = [];
  const untouched: string[] = [];

  for (const { cefr, skill } of all) {
    const p = user.progress[skill.id];
    if (!p) untouched.push(`[${cefr}] ${skill.id}: ${skill.name}`);
    else if (p.masteryScore >= 80) mastered.push(`[${cefr}] ${skill.id} (${p.masteryScore}%): ${skill.name}`);
    else reinforce.push(`[${cefr}] ${skill.id} (${p.masteryScore}%, errors=${p.mistakesCount}): ${skill.name} | Grammar: ${skill.grammarFocus.join(', ')}`);
  }

  return [
    `=== LEARNER PROFILE ===`,
    `Name: ${user.name} | CEFR: ${user.cefrLevel} | Level: ${user.appLevel} | XP: ${user.xp} | Streak: ${user.streakDays}d`,
    `MASTERED:\n${mastered.slice(0, 12).join('\n') || 'None yet'}`,
    `NEEDS REINFORCEMENT:\n${reinforce.slice(0, 10).join('\n') || 'None yet'}`,
    `UPCOMING:\n${untouched.slice(0, 8).join('\n')}`,
  ].join('\n');
}
