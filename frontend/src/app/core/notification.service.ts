import { HttpClient, HttpParams } from '@angular/common/http';
import { EffectRef, Injectable, computed, effect, inject, signal, untracked } from '@angular/core';
import { firstValueFrom } from 'rxjs';
import { PageResponse } from './models';
import { SessionService } from './session.service';

export type NotificationType =
  | 'MISSION_ACCEPTED'
  | 'PROOF_SUBMITTED'
  | 'PROOF_VERIFIED'
  | 'PROOF_REJECTED'
  | 'PARTICIPATION_STATUS_CHANGED'
  | 'MISSION_STATUS_CHANGED';

export interface AppNotification {
  id: number;
  type: NotificationType;
  message: string;
  missionId: number | null;
  participationId: number | null;
  createdAt: string;
  read: boolean;
}

const RECONNECT_MS = 10_000;
const TOAST_MS = 6_000;

/**
 * Notifiche in tempo reale (R06).
 *
 * Si usa l'EventSource nativo del browser: front-end e API hanno la stessa origine, quindi
 * il cookie HttpOnly di sessione viene inviato in automatico e non serve l'header
 * Authorization. EventSource si riconnette da solo dopo un'interruzione; a ogni
 * (ri)connessione il server manda "ready" e il client ricarica il conteggio, cosi' non si
 * perde nulla di cio' che e' arrivato mentre era offline (le notifiche sono salvate).
 */
@Injectable({ providedIn: 'root' })
export class NotificationService {
  private readonly http = inject(HttpClient);
  private readonly session = inject(SessionService);

  private source: EventSource | null = null;
  private reconnectTimer: ReturnType<typeof setTimeout> | null = null;

  readonly unread = signal(0);
  /** Ultima notifica ricevuta dallo stream: le pagine aperte possono reagire (per esempio ricaricarsi). */
  readonly latest = signal<AppNotification | null>(null);
  readonly toasts = signal<AppNotification[]>([]);

  constructor() {
    // Conta solo chi e' l'utente: rileggere la sessione dopo un errore crea un profilo nuovo ma identico, che
    // non deve far ripartire subito lo stream (ci pensa scheduleReconnect dopo una pausa).
    const userId = computed(() => this.session.user()?.id);
    effect(() => {
      const id = userId();
      this.disconnect();
      if (id !== undefined) this.connect();
    });
  }

  /**
   * Esegue action a ogni notifica che arriva da ora in poi; quella gia' ricevuta prima di aprire la pagina non
   * conta, altrimenti la pagina si ricaricherebbe due volte appena aperta. Va chiamato in un costruttore: l'effetto
   * termina con il componente.
   */
  onNew(action: (notification: AppNotification) => void): EffectRef {
    const before = untracked(this.latest);
    return effect(() => {
      const notification = this.latest();
      if (notification && notification !== before) untracked(() => action(notification));
    });
  }

  async list(page = 0, size = 20): Promise<PageResponse<AppNotification>> {
    const params = new HttpParams().set('page', page).set('size', size);
    return firstValueFrom(this.http.get<PageResponse<AppNotification>>('/api/notifications', { params }));
  }

  async markRead(id: number): Promise<void> {
    await firstValueFrom(this.http.post(`/api/notifications/${id}/read`, {}));
    await this.refreshUnread();
  }

  /** L'utente ha aperto la notifica: se segnarla come letta fallisce, resta da leggere senza bloccare la navigazione. */
  async opened(n: AppNotification): Promise<void> {
    this.dismissToast(n.id);
    if (n.read) return;
    try {
      await this.markRead(n.id);
    } catch {
      // Si potra' segnare in seguito dalla pagina Notifiche.
    }
  }

  async markAllRead(): Promise<void> {
    await firstValueFrom(this.http.post('/api/notifications/read-all', {}));
    this.unread.set(0);
  }

  dismissToast(id: number): void {
    this.toasts.update((list) => list.filter((t) => t.id !== id));
  }

  private connect(): void {
    if (this.source || typeof EventSource === 'undefined') {
      return;
    }
    const source = new EventSource('/api/notifications/stream');
    this.source = source;

    source.addEventListener('ready', () => {
      void this.refreshUnread();
    });
    source.addEventListener('notification', (event) => {
      const notification = JSON.parse((event as MessageEvent<string>).data) as AppNotification;
      this.unread.update((n) => n + 1);
      this.latest.set(notification);
      this.showToast(notification);
    });
    source.onerror = () => {
      // CLOSED = il browser ha rinunciato (per esempio risposta 401 a sessione scaduta). Si chiede al
      // server se la sessione e' ancora valida: se no l'utente torna anonimo e lo stream resta chiuso,
      // altrimenti (errore temporaneo) si riprova tra poco.
      if (source.readyState === EventSource.CLOSED) {
        this.source = null;
        void this.session.load().then(() => {
          if (this.session.user()) this.scheduleReconnect();
        });
      }
    };
  }

  private disconnect(): void {
    if (this.reconnectTimer) {
      clearTimeout(this.reconnectTimer);
      this.reconnectTimer = null;
    }
    this.source?.close();
    this.source = null;
    this.unread.set(0);
    this.toasts.set([]);
    this.latest.set(null);
  }

  private scheduleReconnect(): void {
    if (this.reconnectTimer) return;
    this.reconnectTimer = setTimeout(() => {
      this.reconnectTimer = null;
      if (this.session.user()) this.connect();
    }, RECONNECT_MS);
  }

  private async refreshUnread(): Promise<void> {
    try {
      const result = await firstValueFrom(this.http.get<{ unread: number }>('/api/notifications/unread-count'));
      this.unread.set(result.unread);
    } catch {
      // Errore di rete temporaneo: il conteggio si aggiornera' alla prossima notifica.
    }
  }

  private showToast(notification: AppNotification): void {
    this.toasts.update((list) => [notification, ...list].slice(0, 3));
    setTimeout(() => this.dismissToast(notification.id), TOAST_MS);
  }
}
