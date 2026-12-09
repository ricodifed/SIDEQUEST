import { MissionCard } from './explore-models';
import { MissionCategory, MissionMode } from './mission-models';

// ---- R19 percorsi ----------------------------------------------------------------------------

export type PathStatus = 'DRAFT' | 'PUBLISHED' | 'ARCHIVED';
export type StepState = 'COMPLETED' | 'IN_PROGRESS' | 'AVAILABLE' | 'LOCKED' | 'FAILED' | 'WITHDRAWN' | 'OWN';

export const PATH_STATUS_LABELS: Record<PathStatus, string> = {
  DRAFT: 'Bozza',
  PUBLISHED: 'Pubblicato',
  ARCHIVED: 'Archiviato',
};

export const STEP_STATE_LABELS: Record<StepState, string> = {
  COMPLETED: 'Completata',
  IN_PROGRESS: 'In corso',
  AVAILABLE: 'Sbloccata',
  LOCKED: 'Bloccata',
  FAILED: 'Non completabile',
  WITHDRAWN: 'Ritirata',
  OWN: 'Creata da te',
};

export interface PathSummary {
  id: number;
  title: string;
  summary: string;
  authorNickname: string;
  status: PathStatus;
  stepsCount: number;
  publishedAt: string | null;
}

export interface PathStepView {
  position: number;
  missionId: number;
  missionTitle: string;
  category: MissionCategory;
  mode: MissionMode;
  durationMinutes: number | null;
  placeName: string | null;
  missionAvailable: boolean;
  state: StepState;
  participationId: number | null;
}

export interface PathDetail {
  id: number;
  title: string;
  summary: string;
  authorNickname: string;
  status: PathStatus;
  own: boolean;
  publishedAt: string | null;
  steps: PathStepView[];
  completedSteps: number;
  countableSteps: number;
  percent: number;
  nextStep: number | null;
  pathCompleted: boolean;
  blocked: boolean;
}

export interface PathInput {
  title: string;
  summary: string;
  missionIds: number[];
}

/** Limiti condivisi con il backend (Path.MIN_STEPS / MAX_STEPS). */
export const PATH_LIMITS = { minSteps: 2, maxSteps: 10 };

// ---- R20 missioni vicine ---------------------------------------------------------------------

export interface NearbyMission {
  mission: MissionCard;
  distanceKm: number;
}

export interface NearbyResult {
  latitude: number;
  longitude: number;
  radiusKm: number;
  items: NearbyMission[];
}

export const RADIUS_OPTIONS = [1, 2, 5, 10, 25, 50];
export const DEFAULT_RADIUS_KM = 5;
