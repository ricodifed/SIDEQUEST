import { HttpClient } from '@angular/common/http';
import { Injectable, computed, inject, signal } from '@angular/core';
import { firstValueFrom } from 'rxjs';
import { Profile, SessionResponse } from './models';

export interface RegisterData {
  email: string;
  nickname: string;
  password: string;
  firstName?: string;
  lastName?: string;
}

/**
 * Stato della sessione nel client. Il token e' in un cookie HttpOnly che JavaScript
 * non puo' leggere: qui si conserva solo il profilo restituito dal server, che resta
 * l'unica fonte di verita' (vedi GET /api/auth/session).
 */
@Injectable({ providedIn: 'root' })
export class SessionService {
  private readonly http = inject(HttpClient);

  private readonly currentUser = signal<Profile | null>(null);
  private readonly ready = signal(false);

  readonly user = this.currentUser.asReadonly();
  readonly loaded = this.ready.asReadonly();
  readonly isAuthenticated = computed(() => this.currentUser() !== null);
  readonly isAdmin = computed(() => this.currentUser()?.role === 'ADMIN');

  /** Chiamato all'avvio: chiede al server chi e' l'utente del cookie, se c'e'. */
  async load(): Promise<void> {
    try {
      const session = await firstValueFrom(this.http.get<SessionResponse>('/api/auth/session'));
      this.currentUser.set(session.authenticated ? session.user : null);
    } catch {
      this.currentUser.set(null);
    } finally {
      this.ready.set(true);
    }
  }

  async login(email: string, password: string): Promise<Profile> {
    const profile = await firstValueFrom(this.http.post<Profile>('/api/auth/login', { email, password }));
    this.currentUser.set(profile);
    return profile;
  }

  async register(data: RegisterData): Promise<Profile> {
    const profile = await firstValueFrom(this.http.post<Profile>('/api/auth/register', data));
    this.currentUser.set(profile);
    return profile;
  }

  async logout(): Promise<void> {
    try {
      await firstValueFrom(this.http.post<void>('/api/auth/logout', {}));
    } finally {
      this.currentUser.set(null);
    }
  }

  /** Aggiorna il profilo locale dopo una modifica confermata dal server. */
  updateProfile(profile: Profile): void {
    this.currentUser.set(profile);
  }

  /** La sessione non e' piu' valida lato server (401): si torna anonimi. */
  clear(): void {
    this.currentUser.set(null);
  }
}
