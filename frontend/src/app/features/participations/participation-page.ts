import { HttpClient } from '@angular/common/http';
import { DatePipe } from '@angular/common';
import { Component, DestroyRef, computed, effect, inject, input, signal, untracked } from '@angular/core';
import { RouterLink } from '@angular/router';
import { firstValueFrom } from 'rxjs';
import { toApiError } from '../../core/api-error';
import {
  ACTIVE_STATUSES,
  PARTICIPATION_LABELS,
  PROGRESS_LABELS,
  ParticipantObjective,
  ParticipationView,
  proofImageUrl,
} from '../../core/participation-models';
import { NotificationService } from '../../core/notification.service';
import { SessionService } from '../../core/session.service';
import { ConfirmService } from '../../shared/confirm-dialog';
import { Countdown } from '../../shared/countdown';
import { ProofForm } from '../../shared/proof-form';
import { ReviewActions } from '../../shared/review-actions';

/** Ogni quanto la pagina rilegge lo stato dal server mentre la partecipazione e' attiva. */
const RESYNC_MS = 30_000;

@Component({
  selector: 'app-participation-page',
  imports: [RouterLink, DatePipe, Countdown, ProofForm, ReviewActions],
  templateUrl: './participation-page.html',
  styleUrl: './participation-page.scss',
})
export class ParticipationPage {
  private readonly http = inject(HttpClient);
  private readonly session = inject(SessionService);
  private readonly notifications = inject(NotificationService);
  private readonly confirm = inject(ConfirmService);

  readonly id = input.required<string>();

  protected readonly statusLabels = PARTICIPATION_LABELS;
  protected readonly progressLabels = PROGRESS_LABELS;
  protected readonly view = signal<ParticipationView | null>(null);
  protected readonly error = signal<string | null>(null);
  protected readonly busy = signal(false);

  protected readonly isActive = computed(() => {
    const v = this.view();
    return !!v && ACTIVE_STATUSES.includes(v.status);
  });
  protected readonly isParticipant = computed(() => this.view()?.participantId === this.session.user()?.id);

  /** Tutti gli obbligatori verificati, ma la partecipazione e' ancora aperta (restano facoltativi). */
  protected readonly canComplete = computed(() => {
    const v = this.view();
    return !!v && this.isParticipant() && v.status === 'IN_PROGRESS' && v.acceptsProofs
      && v.objectives.filter((o) => o.mandatory).every((o) => o.progress?.status === 'VERIFIED');
  });

  protected readonly verifiedPoints = computed(() =>
    (this.view()?.objectives ?? []).filter((o) => o.progress?.status === 'VERIFIED').reduce((sum, o) => sum + o.points, 0),
  );

  /** Una lettura partita prima di un'altra risposta puo' arrivare dopo: e' superata e si scarta. */
  private lastRequest = 0;

  constructor() {
    effect(() => {
      const id = this.id();
      untracked(() => void this.load(id));
    });
    // Una notifica su questa partecipazione (prova revisionata, scadenza...) la ricarica subito.
    this.notifications.onNew((n) => {
      if (n.participationId !== null && String(n.participationId) === this.id()) void this.load(this.id());
    });
    const timer = setInterval(() => {
      if (this.isActive()) void this.load(this.id());
    }, RESYNC_MS);
    inject(DestroyRef).onDestroy(() => clearInterval(timer));
  }

  protected canSubmit(o: ParticipantObjective): boolean {
    const v = this.view();
    return !!v && this.isParticipant() && v.acceptsProofs && (!o.progress || o.progress.status === 'REJECTED');
  }

  protected readonly imageUrl = proofImageUrl;

  protected complete(): Promise<void> {
    return this.close('complete');
  }

  /** Il conto alla rovescia e' arrivato a zero: il server decide l'esito. */
  protected onExpired(): void {
    void this.load(this.id());
  }

  protected async abandon(): Promise<void> {
    if (await this.confirm.ask('Abbandonare la missione? Non riceverai punti.', { confirmLabel: 'Abbandona', danger: true })) {
      await this.close('abandon');
    }
  }

  private async close(action: 'complete' | 'abandon'): Promise<void> {
    this.busy.set(true);
    this.error.set(null);
    try {
      this.show(await firstValueFrom(this.http.post<ParticipationView>(`/api/participations/${this.id()}/${action}`, {})));
    } catch (e) {
      // Rifiutata: forse lo stato e' cambiato altrove. Si rilegge, poi si spiega l'errore.
      await this.load(this.id());
      this.error.set(toApiError(e).message);
    } finally {
      this.busy.set(false);
    }
  }

  /** Mostra lo stato restituito da un'azione e scarta le letture ancora in corso. */
  protected show(view: ParticipationView): void {
    this.lastRequest++;
    this.view.set(view);
  }

  private async load(id: string): Promise<void> {
    const request = ++this.lastRequest;
    try {
      const view = await firstValueFrom(this.http.get<ParticipationView>(`/api/participations/${id}`));
      if (request !== this.lastRequest) return;
      this.view.set(view);
      this.error.set(null);
    } catch (e) {
      if (request === this.lastRequest) this.error.set(toApiError(e).message);
    }
  }
}
