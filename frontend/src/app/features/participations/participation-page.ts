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
} from '../../core/participation-models';
import { NotificationService } from '../../core/notification.service';
import { SessionService } from '../../core/session.service';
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

  constructor() {
    effect(() => {
      const id = this.id();
      untracked(() => void this.load(id));
    });
    // Una notifica su questa partecipazione (prova revisionata, scadenza...) la ricarica subito.
    effect(() => {
      const latest = this.notifications.latest();
      if (latest?.participationId !== null && String(latest?.participationId) === untracked(() => this.id())) {
        untracked(() => void this.load(this.id()));
      }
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

  protected imageUrl(participationId: number, objectiveId: number, attempts: number): string {
    // "v" cambia a ogni nuovo invio, cosi' il browser non mostra la foto precedente dalla cache.
    return `/api/participations/${participationId}/objectives/${objectiveId}/image?v=${attempts}`;
  }

  protected async complete(): Promise<void> {
    this.busy.set(true);
    try {
      this.view.set(await firstValueFrom(this.http.post<ParticipationView>(`/api/participations/${this.id()}/complete`, {})));
    } catch (e) {
      this.error.set(toApiError(e).message);
    } finally {
      this.busy.set(false);
    }
  }

  /** Il conto alla rovescia e' arrivato a zero: il server decide l'esito. */
  protected onExpired(): void {
    void this.load(this.id());
  }

  protected async abandon(): Promise<void> {
    if (!confirm('Abbandonare la missione? Non riceverai punti.')) return;
    this.busy.set(true);
    try {
      this.view.set(await firstValueFrom(this.http.post<ParticipationView>(`/api/participations/${this.id()}/abandon`, {})));
    } catch (e) {
      this.error.set(toApiError(e).message);
    } finally {
      this.busy.set(false);
    }
  }

  private async load(id: string): Promise<void> {
    try {
      this.view.set(await firstValueFrom(this.http.get<ParticipationView>(`/api/participations/${id}`)));
      this.error.set(null);
    } catch (e) {
      this.error.set(toApiError(e).message);
    }
  }
}
