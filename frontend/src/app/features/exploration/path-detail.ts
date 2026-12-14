import { HttpClient } from '@angular/common/http';
import { Component, effect, inject, input, signal, untracked } from '@angular/core';
import { RouterLink } from '@angular/router';
import { firstValueFrom } from 'rxjs';
import { toApiError } from '../../core/api-error';
import { PATH_STATUS_LABELS, PathDetail as Detail, STEP_STATE_LABELS } from '../../core/exploration-models';
import { CATEGORY_LABELS } from '../../core/mission-models';
import { SessionService } from '../../core/session.service';
import { ConfirmService } from '../../shared/confirm-dialog';

/** Dettaglio di un percorso (R19): ordine delle tappe, progresso complessivo e tappe sbloccate. */
@Component({
  selector: 'app-path-detail',
  imports: [RouterLink],
  template: `
    <a routerLink="/paths">&larr; Tutti i percorsi</a>
    @if (error()) { <p class="alert error" role="alert">{{ error() }}</p> }

    @if (path(); as p) {
      <header class="head">
        <span class="badge" [attr.data-status]="p.status">{{ statusLabels[p.status] }}</span>
        <h1>{{ p.title }}</h1>
        <p class="multiline">{{ p.summary }}</p>
        <p class="muted small">di {{ p.authorNickname }} &middot; {{ p.steps.length }} tappe</p>
      </header>

      @if (session.isAuthenticated()) {
        <section class="card progress-card" aria-label="Il tuo progresso">
          <div class="progress-head">
            <strong data-testid="path-progress">{{ p.completedSteps }} di {{ p.countableSteps }} tappe completate</strong>
            <span>{{ p.percent }}%</span>
          </div>
          <div class="bar" role="progressbar" [attr.aria-valuenow]="p.percent" aria-valuemin="0" aria-valuemax="100">
            <span [style.width.%]="p.percent"></span>
          </div>
          @if (p.pathCompleted) {
            <p class="alert success" role="status">Percorso completato.</p>
          } @else if (p.blocked) {
            <p class="alert error" role="status">Una tappa non e' piu' completabile: il percorso non si puo' terminare.</p>
          }
        </section>
      } @else {
        <p class="alert info"><span><a routerLink="/login" [queryParams]="{ returnUrl: '/paths/' + p.id }">Accedi</a> per seguire il percorso e vedere il tuo progresso.</span></p>
      }

      <ol class="steps" data-testid="path-steps">
        @for (s of p.steps; track s.position) {
          <li class="card step" [attr.data-state]="s.state" [attr.data-testid]="'path-step-' + s.position">
            <span class="num" aria-hidden="true">{{ s.position + 1 }}</span>
            <div class="info">
              <span class="badge" [attr.data-step]="s.state" data-testid="step-state">{{ stateLabels[s.state] }}</span>
              <strong>{{ s.missionTitle }}</strong>
              <span class="muted small">
                {{ categoryLabels[s.category] }}
                @if (s.mode === 'TIMED_SECRET') { &middot; segreta, {{ s.durationMinutes }} min }
                @if (s.placeName) { &middot; {{ s.placeName }} }
              </span>
            </div>
            <div class="action">
              @switch (s.state) {
                @case ('AVAILABLE') {
                  <a class="btn small primary" [routerLink]="['/missions', s.missionId]">Vai alla missione</a>
                }
                @case ('LOCKED') { <span class="muted small">Completa prima la tappa precedente</span> }
                @case ('WITHDRAWN') { <span class="muted small">Missione ritirata: tappa saltata</span> }
                @case ('OWN') { <span class="muted small">Missione creata da te: tappa saltata</span> }
                @default {
                  @if (s.participationId) {
                    <a class="btn small" [routerLink]="['/participations', s.participationId]">Apri</a>
                  }
                }
              }
            </div>
          </li>
        }
      </ol>

      @if (!p.own && session.isAdmin() && p.status === 'PUBLISHED') {
        <div class="owner-actions">
          <span class="muted small">Amministrazione</span>
          <button type="button" class="btn danger" (click)="act('archive')" [disabled]="busy()" data-testid="admin-archive-path">
            Archivia percorso
          </button>
        </div>
      }
      @if (p.own) {
        <div class="owner-actions">
          @if (p.status === 'DRAFT') {
            <a class="btn" [routerLink]="['/paths', p.id, 'edit']">Modifica</a>
            <button type="button" class="btn primary" (click)="act('publish')" [disabled]="busy()" data-testid="path-publish">Pubblica</button>
          }
          @if (p.status !== 'ARCHIVED') {
            <button type="button" class="btn danger" (click)="act('archive')" [disabled]="busy()">Archivia</button>
          }
        </div>
      }
    }
  `,
  styles: `
    .head { margin: 0.5rem 0 1rem; }
    .head h1 { margin: 0.4rem 0; }
    .head p { margin: 0.25rem 0; }
    .progress-card { margin-bottom: 1rem; }
    .progress-head { display: flex; justify-content: space-between; margin-bottom: 0.5rem; }
    .bar { height: 10px; border-radius: 999px; background: var(--sq-surface-sunk); overflow: hidden; }
    .bar span { display: block; height: 100%; background: var(--sq-terra); transition: width 0.4s; }
    .steps { list-style: none; padding: 0; display: grid; gap: 0.6rem; }
    .step { display: flex; gap: 1rem; align-items: center; flex-wrap: wrap; }
    .step[data-state='LOCKED'], .step[data-state='WITHDRAWN'], .step[data-state='OWN'] { opacity: 0.65; }
    .num { width: 2.2rem; height: 2.2rem; border-radius: 50%; display: grid; place-items: center; flex: none;
      font: 700 1rem var(--sq-font-mono); background: var(--sq-surface-sunk); border: 1px solid var(--sq-line); }
    .step[data-state='COMPLETED'] .num { background: var(--sq-sea); color: #fff; border-color: var(--sq-sea); }
    .info { display: flex; flex-direction: column; gap: 0.2rem; flex: 1 1 14rem; min-width: 0; overflow-wrap: anywhere; }
    .info .badge { align-self: flex-start; }
    .owner-actions { display: flex; gap: 0.6rem; flex-wrap: wrap; justify-content: flex-end; margin-top: 1rem; }
  `,
})
export class PathDetail {
  private readonly http = inject(HttpClient);
  protected readonly session = inject(SessionService);
  private readonly confirm = inject(ConfirmService);

  readonly id = input.required<string>();

  protected readonly statusLabels = PATH_STATUS_LABELS;
  protected readonly stateLabels = STEP_STATE_LABELS;
  protected readonly categoryLabels = CATEGORY_LABELS;
  protected readonly path = signal<Detail | null>(null);
  protected readonly error = signal<string | null>(null);
  protected readonly busy = signal(false);

  constructor() {
    effect(() => {
      const id = this.id();
      untracked(() => void this.load(id));
    });
  }

  protected async act(action: 'publish' | 'archive'): Promise<void> {
    if (action === 'archive' && !(await this.confirm.ask('Archiviare il percorso? Non sara\' piu\' visibile agli altri.',
      { confirmLabel: 'Archivia', danger: true }))) return;
    this.busy.set(true);
    this.error.set(null);
    try {
      this.path.set(await firstValueFrom(this.http.post<Detail>(`/api/paths/${this.id()}/${action}`, {})));
    } catch (e) {
      this.error.set(toApiError(e).message);
    } finally {
      this.busy.set(false);
    }
  }

  private async load(id: string): Promise<void> {
    try {
      this.path.set(await firstValueFrom(this.http.get<Detail>(`/api/paths/${id}`)));
      this.error.set(null);
    } catch (e) {
      this.path.set(null);
      this.error.set(toApiError(e).message);
    }
  }
}
