import { MissionMode, VerificationType } from './mission-models';

export type ParticipationStatus = 'ACCEPTED' | 'IN_PROGRESS' | 'AWAITING_REVIEW' | 'COMPLETED' | 'ABANDONED' | 'EXPIRED';
type ProgressStatus = 'PENDING_REVIEW' | 'VERIFIED' | 'REJECTED';

export const PARTICIPATION_LABELS: Record<ParticipationStatus, string> = {
  ACCEPTED: 'Accettata',
  IN_PROGRESS: 'In corso',
  AWAITING_REVIEW: 'In attesa di revisione',
  COMPLETED: 'Completata',
  ABANDONED: 'Abbandonata',
  EXPIRED: 'Scaduta',
};

export const PROGRESS_LABELS: Record<ProgressStatus, string> = {
  PENDING_REVIEW: 'In revisione',
  VERIFIED: 'Verificato',
  REJECTED: 'Rifiutato',
};

export const ACTIVE_STATUSES: ParticipationStatus[] = ['ACCEPTED', 'IN_PROGRESS', 'AWAITING_REVIEW'];

export interface ProgressView {
  status: ProgressStatus;
  proofText: string | null;
  hasImage: boolean;
  attempts: number;
  submittedAt: string;
  reviewedAt: string | null;
  reviewNote: string | null;
}

export interface ParticipantObjective {
  id: number;
  position: number;
  title: string;
  description: string | null;
  points: number;
  mandatory: boolean;
  verificationType: VerificationType;
  progress: ProgressView | null;
}

export interface ParticipationView {
  id: number;
  status: ParticipationStatus;
  missionId: number;
  missionTitle: string;
  /** Falso se la missione e' stata archiviata: non ha piu' una pagina nel catalogo. */
  missionAvailable: boolean;
  missionSummary: string;
  mode: MissionMode;
  durationMinutes: number | null;
  participantId: number;
  participantNickname: string;
  acceptedAt: string;
  deadline: string | null;
  closedAt: string | null;
  serverNow: string;
  /** Calcolato dal server; null per le missioni senza timer. */
  remainingSeconds: number | null;
  score: number;
  maxScore: number;
  acceptsProofs: boolean;
  objectives: ParticipantObjective[];
}

export interface ParticipationSummary {
  id: number;
  missionId: number;
  missionTitle: string;
  mode: MissionMode;
  status: ParticipationStatus;
  acceptedAt: string;
  deadline: string | null;
  closedAt: string | null;
  remainingSeconds: number | null;
  score: number;
}

/** Partecipante di una missione, come lo vede l'autore (GET /api/missions/{id}/participations). */
export interface MissionParticipant {
  id: number;
  participantNickname: string;
  status: ParticipationStatus;
  acceptedAt: string;
  closedAt: string | null;
  score: number;
  maxScore: number;
}

/** URL dell'immagine di una prova; "v" cambia a ogni invio, cosi' il browser non mostra la foto precedente. */
export function proofImageUrl(participationId: number, objectiveId: number, attempts: number): string {
  return `/api/participations/${participationId}/objectives/${objectiveId}/image?v=${attempts}`;
}
