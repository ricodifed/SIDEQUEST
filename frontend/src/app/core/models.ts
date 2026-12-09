export type Role = 'USER' | 'MODERATOR' | 'ADMIN';

export const ROLE_LABELS: Record<Role, string> = {
  USER: 'Utente',
  MODERATOR: 'Moderatore',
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

/** Corpo Problem Details (RFC 7807) restituito dal backend in caso di errore. */
export interface Problem {
  status: number;
  title?: string;
  detail?: string;
  code?: string;
  errors?: Record<string, string>;
}
