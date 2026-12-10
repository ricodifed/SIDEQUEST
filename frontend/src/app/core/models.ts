export type Role = 'USER' | 'ADMIN';

export const ROLE_LABELS: Record<Role, string> = {
  USER: 'Utente',
  ADMIN: 'Amministratore',
};

export interface Profile {
  id: number;
  email: string;
  nickname: string;
  role: Role;
  firstName: string | null;
  lastName: string | null;
  bio: string | null;
  createdAt: string;
}

export interface SessionResponse {
  authenticated: boolean;
  user: Profile | null;
}

export interface AdminUser {
  id: number;
  email: string;
  nickname: string;
  role: Role;
  enabled: boolean;
  createdAt: string;
}

export interface PageResponse<T> {
  items: T[];
  page: number;
  size: number;
  totalItems: number;
  totalPages: number;
}

/**
 * Aggiunge una pagina a un elenco gia' caricato. Se nel frattempo sono arrivati elementi nuovi, gli ultimi
 * della pagina precedente ricompaiono in questa: si tengono una volta sola.
 */
export function appendPage<T extends { id: number }>(list: T[], page: T[]): T[] {
  const known = new Set(list.map((item) => item.id));
  return [...list, ...page.filter((item) => !known.has(item.id))];
}

/** Corpo Problem Details (RFC 7807) restituito dal backend in caso di errore. */
export interface Problem {
  status: number;
  title?: string;
  detail?: string;
  code?: string;
  errors?: Record<string, string>;
}
