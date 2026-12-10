import { HttpClient } from '@angular/common/http';
import { Injectable, computed, inject, signal } from '@angular/core';
import { firstValueFrom } from 'rxjs';
import { Profile, SessionResponse } from './models';

interface RegisterData {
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

  readonly user = this.currentUser.asReadonly();
  readonly isAuthenticated = computed(() => this.currentUser() !== null);
  readonly isAdmin = computed(() => this.currentUser()?.role === 'ADMIN');

  /**
   * Chiede al server chi e' l'utente del cookie, se c'e' (all'avvio e quando cade lo stream delle
   * notifiche). Se il server non risponde non si sa nulla di nuovo: l'utente resta quello di prima.
   */
  async load(): Promise<void> {
    try {
      const session = await firstValueFrom(this.http.get<SessionResponse>('/api/auth/session'));
      this.currentUser.set(session.authenticated ? session.user : null);
    } catch {
      // Errore temporaneo: se la sessione e' davvero finita lo dira' la prossima risposta 401.
    }
  }

  /**
   * Le schede dello stesso browser condividono il cookie: se in un'altra e' entrata una persona diversa, questa
   * mostrerebbe ancora la prima ma agirebbe a nome della seconda. Se la sessione e' solo finita non cambia
   * nulla: lo gestisce la prossima risposta 401, senza far perdere cio' che si sta scrivendo.
   */
  async isSomeoneElse(): Promise<boolean> {
    const before = this.currentUser()?.id;
    if (before === undefined) return false;
    try {
      const { user } = await firstValueFrom(this.http.get<SessionResponse>('/api/auth/session'));
      return user !== null && user.id !== before && this.currentUser()?.id === before;
    } catch {
      return false;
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

  /** Solo il server puo' cancellare il cookie HttpOnly: se la richiesta fallisce la sessione e' ancora aperta. */
  async logout(): Promise<void> {
    await firstValueFrom(this.http.post<void>('/api/auth/logout', {}));
    this.currentUser.set(null);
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
