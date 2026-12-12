import { HttpClient } from '@angular/common/http';
import { DatePipe } from '@angular/common';
import { Component, OnInit, inject, signal } from '@angular/core';
import { RouterLink } from '@angular/router';
import { firstValueFrom } from 'rxjs';
import { toApiError } from '../../core/api-error';
import { count } from '../../core/count';
import {
  AuthorMission,
  AuthorMissionSummary,
  CATEGORY_LABELS,
  MODE_LABELS,
  STATUS_LABELS,
} from '../../core/mission-models';
import { ConfirmService } from '../../shared/confirm-dialog';

@Component({
  selector: 'app-my-missions',
  imports: [RouterLink, DatePipe],
  template: `
    <div class="page-head">
      <h1>Le mie missioni</h1>
      <a class="btn primary" routerLink="/missions/new" data-testid="new-mission">Nuova missione</a>
    </div>

    @if (error()) {
      <p class="alert error" role="alert">{{ error() }}</p>
    }

    @if (missions(); as list) {
      <ul class="card-list" data-testid="my-missions">
        @for (m of list; track m.id) {
          <li class="card mission-row" [class.secret]="m.mode === 'TIMED_SECRET'" [class.archived]="m.status === 'ARCHIVED'">
            <div class="main">
              <div class="badges">
                <span class="badge" [attr.data-status]="m.status">{{ statusLabels[m.status] }}</span>
                <span class="badge" [class.neutral]="m.mode !== 'TIMED_SECRET'" [class.secret]="m.mode === 'TIMED_SECRET'">{{ modeLabels[m.mode] }}</span>
                <span class="badge neutral">{{ categoryLabels[m.category] }}</span>
              </div>
              <strong class="title">{{ m.title }}</strong>
              <span class="muted small">
                {{ count(m.objectivesCount, 'obiettivo', 'obiettivi') }} &middot; {{ count(m.participantsCount, 'partecipante', 'partecipanti') }} &middot;
                creata il {{ m.createdAt | date: 'dd/MM/yyyy' }}
              </span>
            </div>
            <div class="actions">
              @if (m.status !== 'ARCHIVED') {
                <a class="btn small" [routerLink]="['/missions', m.id, 'edit']">
                  {{ m.participantsCount === 0 ? 'Modifica' : 'Dettagli' }}
                </a>
              }
              @if (m.status === 'DRAFT') {
                <button type="button" class="btn small primary" (click)="publish(m)" [disabled]="busyId() === m.id">
                  Pubblica
                </button>
              }
              @if (m.status !== 'ARCHIVED') {
                <button type="button" class="btn small danger" (click)="archive(m)" [disabled]="busyId() === m.id">
                  Archivia
                </button>
              }
            </div>
          </li>
        } @empty {
          <li class="card empty">
            <p>Non hai ancora creato missioni.</p>
            <a class="btn small primary" routerLink="/missions/new">Crea la prima missione</a>
          </li>
        }
      </ul>
    }
  `,
  styles: `
    .mission-row { display: flex; flex-wrap: wrap; gap: 0.75rem; justify-content: space-between; align-items: center; }
    .main { display: flex; flex-direction: column; gap: 0.25rem; min-width: 0; flex: 1 1 18rem; }
    .title { overflow-wrap: anywhere; font: 650 1.2rem/1.25 var(--sq-font-display); margin-top: 0.3rem; }
    .mission-row.secret { border: 1.5px dashed var(--sq-ink); border-left: 5px solid var(--sq-ink); }
    .archived { background: var(--sq-surface-sunk); box-shadow: none; }
    .actions { display: flex; gap: 0.5rem; flex-wrap: wrap; }
  `,
})
export class MyMissions implements OnInit {
  private readonly http = inject(HttpClient);
  private readonly confirm = inject(ConfirmService);

  protected readonly count = count;
  protected readonly statusLabels = STATUS_LABELS;
  protected readonly modeLabels = MODE_LABELS;
  protected readonly categoryLabels = CATEGORY_LABELS;
  protected readonly missions = signal<AuthorMissionSummary[] | null>(null);
  protected readonly error = signal<string | null>(null);
  protected readonly busyId = signal<number | null>(null);

  ngOnInit(): void {
    void this.load();
  }

  protected publish(m: AuthorMissionSummary): Promise<void> {
    return this.act(m, 'publish');
  }

  protected async archive(m: AuthorMissionSummary): Promise<void> {
    if (await this.confirm.ask(`Archiviare "${m.title}"? Non sara' piu' visibile nel catalogo.`,
      { confirmLabel: 'Archivia', danger: true })) {
      await this.act(m, 'archive');
    }
  }

  private async act(m: AuthorMissionSummary, action: 'publish' | 'archive'): Promise<void> {
    this.busyId.set(m.id);
    this.error.set(null);
    try {
      await firstValueFrom(this.http.post<AuthorMission>(`/api/missions/${m.id}/${action}`, {}));
      await this.load();
    } catch (e) {
      // Forse e' gia' stata pubblicata o archiviata altrove: si mostra lo stato reale.
      await this.load();
      this.error.set(toApiError(e).message);
    } finally {
      this.busyId.set(null);
    }
  }

  private async load(): Promise<void> {
    try {
      this.missions.set(await firstValueFrom(this.http.get<AuthorMissionSummary[]>('/api/me/missions')));
    } catch (e) {
      this.error.set(toApiError(e).message);
    }
  }
}
