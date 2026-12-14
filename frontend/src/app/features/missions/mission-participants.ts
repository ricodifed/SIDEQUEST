import { HttpClient } from '@angular/common/http';
import { DatePipe } from '@angular/common';
import { Component, computed, effect, inject, input, signal, untracked } from '@angular/core';
import { RouterLink } from '@angular/router';
import { firstValueFrom } from 'rxjs';
import { toApiError } from '../../core/api-error';
import { count } from '../../core/count';
import { ACTIVE_STATUSES, MissionParticipant, PARTICIPATION_LABELS } from '../../core/participation-models';

/** Chi ha accettato la missione, con esito e punteggio: lo vede solo l'autore. */
@Component({
  selector: 'app-mission-participants',
  imports: [RouterLink, DatePipe],
  template: `
    <section class="card" aria-labelledby="participants-title">
      <h2 id="participants-title">Partecipanti</h2>
      @if (error()) { <p class="alert error" role="alert">{{ error() }}</p> }
      @if (items(); as list) {
        <p class="muted small">{{ summary() }}</p>
        <ul class="rows" data-testid="mission-participants">
          @for (p of list; track p.id) {
            <li>
              <a class="who" [routerLink]="['/participations', p.id]">{{ p.participantNickname }}</a>
              <span class="badge" [attr.data-pstatus]="p.status">{{ labels[p.status] }}</span>
              <span class="muted small">
                {{ scoreText(p) }} &middot; accettata il {{ p.acceptedAt | date: 'dd/MM/yyyy HH:mm' }}
              </span>
            </li>
          } @empty {
            <li class="muted">Nessuno ha ancora accettato questa missione.</li>
          }
        </ul>
      }
    </section>
  `,
  styles: `
    :host { display: block; margin-bottom: 1rem; }
    h2 { margin-top: 0; }
    .rows { list-style: none; padding: 0; margin: 0; display: grid; gap: 0.5rem; }
    .rows li { display: flex; align-items: center; gap: 0.4rem 0.75rem; flex-wrap: wrap; padding: 0.5rem 0;
      border-bottom: 1px dashed var(--sq-line); }
    .rows li:last-child { border-bottom: 0; }
    .who { font-weight: 700; min-width: 0; overflow-wrap: anywhere; }
  `,
})
export class MissionParticipants {
  private readonly http = inject(HttpClient);

  readonly missionId = input.required<number>();

  protected readonly labels = PARTICIPATION_LABELS;
  protected readonly items = signal<MissionParticipant[] | null>(null);
  protected readonly error = signal<string | null>(null);

  protected readonly summary = computed(() => {
    const list = this.items() ?? [];
    const completed = list.filter((p) => p.status === 'COMPLETED').length;
    const active = list.filter((p) => ACTIVE_STATUSES.includes(p.status)).length;
    return `${count(list.length, 'partecipante', 'partecipanti')} · ${count(completed, 'completata', 'completate')} · `
      + `${active} in corso`;
  });

  constructor() {
    effect(() => {
      const id = this.missionId();
      untracked(() => void this.load(id));
    });
  }

  protected scoreText(p: MissionParticipant): string {
    if (p.status === 'COMPLETED') return `${p.score} su ${p.maxScore} punti`;
    if (ACTIVE_STATUSES.includes(p.status)) return 'ancora in corso';
    return '0 punti';
  }

  private async load(id: number): Promise<void> {
    try {
      this.items.set(await firstValueFrom(this.http.get<MissionParticipant[]>(`/api/missions/${id}/participations`)));
      this.error.set(null);
    } catch (e) {
      this.error.set(toApiError(e).message);
    }
  }
}
