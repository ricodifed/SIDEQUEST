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
  ParticipationView,
} from '../../core/participation-models';
import { SessionService } from '../../core/session.service';
import { Countdown } from '../../shared/countdown';

/** Ogni quanto la pagina rilegge lo stato dal server mentre la partecipazione e' attiva. */
const RESYNC_MS = 30_000;

@Component({
  selector: 'app-participation-page',
  imports: [RouterLink, DatePipe, Countdown],
  templateUrl: './participation-page.html',
  styleUrl: './participation-page.scss',
})
export class ParticipationPage {
  private readonly http = inject(HttpClient);
  private readonly session = inject(SessionService);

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

  constructor() {
    effect(() => {
      const id = this.id();
      untracked(() => void this.load(id));
    });
    const timer = setInterval(() => {
      if (this.isActive()) void this.load(this.id());
    }, RESYNC_MS);
    inject(DestroyRef).onDestroy(() => clearInterval(timer));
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
