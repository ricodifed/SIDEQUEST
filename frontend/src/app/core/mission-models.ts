export type MissionCategory = 'EXPLORATION' | 'PUZZLE' | 'CULTURE' | 'PHOTOGRAPHY' | 'CREATIVE' | 'SPORT' | 'OTHER';
export type MissionMode = 'ORDINARY' | 'TIMED_SECRET';
export type MissionStatus = 'DRAFT' | 'PUBLISHED' | 'ARCHIVED';
export type VerificationType = 'AUTO' | 'REVIEW';

export const CATEGORY_LABELS: Record<MissionCategory, string> = {
  EXPLORATION: 'Esplorazione',
  PUZZLE: 'Enigma',
  CULTURE: 'Cultura',
  PHOTOGRAPHY: 'Fotografia',
  CREATIVE: 'Creativa',
  SPORT: 'Sport',
  OTHER: 'Altro',
};

export const CATEGORIES = Object.keys(CATEGORY_LABELS) as MissionCategory[];

export const STATUS_LABELS: Record<MissionStatus, string> = {
  DRAFT: 'Bozza',
  PUBLISHED: 'Pubblicata',
  ARCHIVED: 'Archiviata',
};

export const MODE_LABELS: Record<MissionMode, string> = {
  ORDINARY: 'Ordinaria',
  TIMED_SECRET: 'Segreta a tempo',
};

export interface GeoLocation {
  latitude: number;
  longitude: number;
}

export interface ObjectiveInput {
  title: string;
  description: string | null;
  points: number;
  mandatory: boolean;
  verificationType: VerificationType;
  expectedAnswer: string | null;
}

export interface MissionInput {
  title: string;
  summary: string;
  category: MissionCategory;
  mode: MissionMode;
  durationMinutes: number | null;
  location: GeoLocation | null;
  placeName: string | null;
  conditions: string | null;
  objectives: ObjectiveInput[];
}

export interface AuthorObjective extends ObjectiveInput {
  id: number;
  position: number;
}

/** Vista dell'autore: contiene le risposte attese, quindi solo per chi ha creato la missione. */
export interface AuthorMission extends Omit<MissionInput, 'objectives'> {
  id: number;
  status: MissionStatus;
  objectives: AuthorObjective[];
  editable: boolean;
  participantsCount: number;
  createdAt: string;
  updatedAt: string;
  publishedAt: string | null;
}

export interface AuthorMissionSummary {
  id: number;
  title: string;
  category: MissionCategory;
  mode: MissionMode;
  status: MissionStatus;
  objectivesCount: number;
  participantsCount: number;
  createdAt: string;
  publishedAt: string | null;
}

/** Limiti condivisi con il backend (MissionContent / ObjectiveSpec). */
export const MISSION_LIMITS = {
  maxDurationMinutes: 1440,
  maxObjectives: 20,
  maxPoints: 1000,
};
