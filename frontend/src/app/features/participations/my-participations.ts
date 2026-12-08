import { HttpClient } from '@angular/common/http';
import { DatePipe } from '@angular/common';
import { Component, OnInit, inject, signal } from '@angular/core';
import { RouterLink } from '@angular/router';
import { firstValueFrom } from 'rxjs';
import { toApiError } from '../../core/api-error';
import { MODE_LABELS } from '../../core/mission-models';
import { PARTICIPATION_LABELS, ParticipationSummary } from '../../core/participation-models';
import { format } from '../../shared/countdown';

@Component({
  selector: 'app-my-participations',
  imports: [RouterLink, DatePipe],
  template: `
    <span class="eyebrow">Diario di viaggio</span>
    <h1>Le mie partecipazioni</h1>
    @if (error()) {
      <p class="alert error" role="alert">{{ error() }}</p>
    }
    @if (items(); as list) {
      <ul class="list" data-testid="my-participations">
        @for (p of list; track p.id) {
          <li class="card row" [class.secret]="p.mode === 'TIMED_SECRET'">
            <div class="main">
              <div class="badges">
                <span class="badge" [attr.data-pstatus]="p.status">{{ statusLabels[p.status] }}</span>
                <span class="badge neutral">{{ modeLabels[p.mode] }}</span>
              </div>
              <a class="title" [routerLink]="['/participations', p.id]">{{ p.missionTitle }}</a>
              <span class="muted small">
                Accettata il {{ p.acceptedAt | date: 'dd/MM/yyyy HH:mm' }}
                @if (p.remainingSeconds !== null && p.remainingSeconds > 0) { &middot; restano {{ fmt(p.remainingSeconds) }} }
                @if (p.status === 'COMPLETED') { &middot; {{ p.score }} punti }
              </span>
            </div>
            <a class="btn small" [routerLink]="['/participations', p.id]">Apri</a>
          </li>
        } @empty {
          <li class="card empty">Non hai ancora accettato missioni. <a routerLink="/">Esplora il catalogo</a>.</li>
        }
      </ul>
    }
  `,
  styles: `
    .list { list-style: none; padding: 0; display: grid; gap: 0.75rem; }
    .row.secret { border-left: 4px dashed var(--sq-ink); }
    .title { font: 650 1.2rem/1.25 var(--sq-font-display); text-decoration: none; }
    .title:hover { text-decoration: underline; }
    .row { display: flex; gap: 0.75rem; justify-content: space-between; align-items: center; flex-wrap: wrap; }
    .main { display: flex; flex-direction: column; gap: 0.25rem; min-width: 0; flex: 1 1 16rem; overflow-wrap: anywhere; }
    .small { font-size: 0.875rem; }
  `,
})
export class MyParticipations implements OnInit {
  private readonly http = inject(HttpClient);

  protected readonly statusLabels = PARTICIPATION_LABELS;
  protected readonly modeLabels = MODE_LABELS;
  protected readonly items = signal<ParticipationSummary[] | null>(null);
  protected readonly error = signal<string | null>(null);
  protected readonly fmt = format;

  async ngOnInit(): Promise<void> {
    try {
      this.items.set(await firstValueFrom(this.http.get<ParticipationSummary[]>('/api/me/participations')));
    } catch (e) {
      this.error.set(toApiError(e).message);
    }
  }
}
