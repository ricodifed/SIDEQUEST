import { GeoLocation, MissionCategory, MissionMode, VerificationType } from './mission-models';

export type Availability = 'AVAILABLE' | 'OWN' | 'IN_PROGRESS' | 'COMPLETED' | 'ALREADY_ATTEMPTED';

export const AVAILABILITY_LABELS: Record<Availability, string> = {
  AVAILABLE: 'Disponibile',
  OWN: 'Creata da te',
  IN_PROGRESS: 'In corso',
  COMPLETED: 'Completata',
  ALREADY_ATTEMPTED: 'Gia\' tentata',
};

export interface MissionCard {
  id: number;
  title: string;
  summary: string;
  category: MissionCategory;
  mode: MissionMode;
  durationMinutes: number | null;
  location: GeoLocation | null;
  placeName: string | null;
  authorNickname: string;
  publishedAt: string;
  availability: Availability;
}

export interface MapPoint {
  id: number;
  title: string;
  category: MissionCategory;
  mode: MissionMode;
  latitude: number;
  longitude: number;
  availability: Availability;
}

/** Punto sulla mappa di una missione: elenco vuoto se non ha un luogo. */
export function toMapPoints(m: Omit<MapPoint, 'latitude' | 'longitude'> & Pick<MissionCard, 'location'>): MapPoint[] {
  const { id, title, category, mode, availability, location } = m;
  return location ? [{ id, title, category, mode, availability, ...location }] : [];
}

export interface PublicObjective {
  position: number;
  title: string;
  description: string | null;
  points: number;
  mandatory: boolean;
  verificationType: VerificationType;
}

/** Dettaglio pubblico: per le missioni segrete "objectives" e' sempre assente. */
export interface MissionDetail extends Omit<MissionCard, 'availability'> {
  conditions: string | null;
  objectivesCount: number;
  maxScore: number;
  objectives?: PublicObjective[];
  availability: Availability;
  participationId?: number;
}
