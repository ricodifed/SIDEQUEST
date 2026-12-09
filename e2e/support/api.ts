import { APIRequestContext, Browser, Page, expect, request } from '@playwright/test';
import { nextMissionTitle, nextPerson } from './names';

export const DEMO_PASSWORD = 'SideQuest!2026';
export const PASSWORD = 'Password123';

/** PNG minimo (intestazione valida): basta perche' il server lo riconosca come immagine. */
export const PNG = Buffer.from([0x89, 0x50, 0x4e, 0x47, 0x0d, 0x0a, 0x1a, 0x0a, 0, 0, 0, 13, 0x49, 0x48, 0x44, 0x52]);

export interface TestUser {
  id: number;
  email: string;
  nickname: string;
  password: string;
  /** Contesto API con il cookie di sessione dell'utente. */
  api: APIRequestContext;
}

export { nextMissionTitle, nextPerson } from './names';

function baseURL(): string {
  return process.env.E2E_BASE_URL ?? 'http://localhost:8081';
}

/**
 * Registra un utente nuovo con nome e cognome realistici (gia' loggato nel suo contesto).
 * Se il nickname esiste gia' (database non vuoto) passa alla persona successiva.
 */
export async function registerUser(): Promise<TestUser> {
  const api = await request.newContext({ baseURL: baseURL() });
  for (let attempt = 0; attempt < 50; attempt++) {
    const person = nextPerson();
    const response = await api.post('/api/auth/register', {
      data: { ...person, password: PASSWORD },
    });
    if (response.status() === 409) continue;
    expect(response.status()).toBe(201);
    const body = await response.json();
    return { id: body.id, email: person.email, nickname: person.nickname, password: PASSWORD, api };
  }
  throw new Error('Nessun nickname libero per un utente di test');
}

export async function loginUser(email: string, password: string): Promise<TestUser> {
  const api = await request.newContext({ baseURL: baseURL() });
  const response = await api.post('/api/auth/login', { data: { email, password } });
  expect(response.status()).toBe(200);
  const body = await response.json();
  return { id: body.id, email, nickname: body.nickname, password, api };
}

export function demoAdmin(): Promise<TestUser> {
  return loginUser('luca.ferrari@sidequest.test', DEMO_PASSWORD);
}

export interface ObjectiveInput {
  title: string;
  points: number;
  mandatory: boolean;
  verificationType: 'AUTO' | 'REVIEW';
  expectedAnswer?: string;
}

export interface MissionOptions {
  title?: string;
  mode?: 'ORDINARY' | 'TIMED_SECRET';
  durationMinutes?: number;
  objectives?: ObjectiveInput[];
  publish?: boolean;
  location?: { latitude: number; longitude: number };
}

/** Crea (e di default pubblica) una missione; restituisce id e titolo. */
export async function createMission(author: TestUser, options: MissionOptions = {}): Promise<{ id: number; title: string }> {
  const title = options.title ?? nextMissionTitle();
  const mode = options.mode ?? 'ORDINARY';
  const response = await author.api.post('/api/missions', {
    data: {
      title,
      summary: "Un breve itinerario tra le strade della citta', da completare in giornata.",
      category: 'PUZZLE',
      mode,
      durationMinutes: mode === 'TIMED_SECRET' ? (options.durationMinutes ?? 30) : null,
      location: options.location ?? { latitude: 40.8518, longitude: 14.2681 },
      placeName: 'Napoli',
      objectives: options.objectives ?? [
        { title: 'Il vulcano', points: 10, mandatory: true, verificationType: 'AUTO', expectedAnswer: 'Vesuvio' },
      ],
    },
  });
  expect(response.status()).toBe(201);
  const { id } = await response.json();
  if (options.publish ?? true) {
    expect((await author.api.post(`/api/missions/${id}/publish`)).status()).toBe(200);
  }
  return { id, title };
}

export async function acceptMission(player: TestUser, missionId: number): Promise<{ id: number; objectives: { id: number }[] }> {
  const response = await player.api.post(`/api/missions/${missionId}/participations`);
  expect(response.status()).toBe(201);
  return response.json();
}

/** Pagina del browser con la stessa sessione (cookie HttpOnly) del contesto API dell'utente. */
export async function pageAs(browser: Browser, user: TestUser, options: { viewport?: { width: number; height: number } } = {}): Promise<Page> {
  const context = await browser.newContext({ storageState: await user.api.storageState(), ...options });
  return context.newPage();
}

/** Login dall'interfaccia, come farebbe una persona. */
export async function loginThroughUi(page: Page, email: string, password: string): Promise<void> {
  await page.getByTestId('login-email').fill(email);
  await page.getByTestId('login-password').fill(password);
  await page.getByTestId('login-submit').click();
}
