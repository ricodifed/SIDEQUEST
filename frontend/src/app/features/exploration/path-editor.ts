import { HttpClient } from '@angular/common/http';
import { Component, OnInit, computed, inject, input, signal } from '@angular/core';
import { FormBuilder, FormsModule, ReactiveFormsModule, Validators } from '@angular/forms';
import { Router, RouterLink } from '@angular/router';
import { firstValueFrom } from 'rxjs';
import { toApiError } from '../../core/api-error';
import { MissionCard } from '../../core/explore-models';
import { PATH_LIMITS, PathDetail, PathInput } from '../../core/exploration-models';
import { applyServerErrors } from '../../core/forms';
import { CATEGORY_LABELS } from '../../core/mission-models';
import { PageResponse } from '../../core/models';
import { errorMessage } from '../../core/validation';

interface Step {
  id: number;
  title: string;
}

/** Composizione di un percorso (R19): si scelgono missioni pubblicate e se ne decide l'ordine. */
@Component({
  selector: 'app-path-editor',
  imports: [ReactiveFormsModule, FormsModule, RouterLink],
  template: `
    <a routerLink="/paths">&larr; Percorsi</a>
    <h1>{{ id() ? 'Modifica percorso' : 'Nuovo percorso' }}</h1>
    @if (error()) { <p class="alert error" role="alert" data-testid="path-error">{{ error() }}</p> }

    @if (ready()) {
    <form [formGroup]="form" (ngSubmit)="save(false)" novalidate class="stack">
      <section class="card">
        <label class="field">
          <span>Titolo</span>
          <input type="text" formControlName="title" maxlength="100" data-testid="path-title" />
          @if (msg('title'); as m) { <small class="field-error">{{ m }}</small> }
        </label>
        <label class="field">
          <span>Presentazione</span>
          <textarea formControlName="summary" rows="3" maxlength="500" data-testid="path-summary"></textarea>
          @if (msg('summary'); as m) { <small class="field-error">{{ m }}</small> }
        </label>
      </section>

      <section class="card">
        <h2>Tappe ({{ steps().length }} di {{ limits.maxSteps }})</h2>
        <p class="muted small">Da {{ limits.minSteps }} a {{ limits.maxSteps }} missioni pubblicate, nell'ordine in cui vanno svolte.</p>
        <ol class="steps" data-testid="path-editor-steps">
          @for (s of steps(); track s.id; let i = $index) {
            <li>
              <span class="title">{{ s.title }}</span>
              <button type="button" class="btn small" (click)="move(i, -1)" [disabled]="i === 0" [attr.aria-label]="'Sposta su ' + s.title">&uarr;</button>
              <button type="button" class="btn small" (click)="move(i, 1)" [disabled]="i === steps().length - 1" [attr.aria-label]="'Sposta giu ' + s.title">&darr;</button>
              <button type="button" class="btn small danger" (click)="remove(i)">Rimuovi</button>
            </li>
          } @empty {
            <li class="muted">Nessuna tappa: cerca le missioni qui sotto e aggiungile.</li>
          }
        </ol>

        <div class="search">
          <input type="search" [(ngModel)]="query" [ngModelOptions]="{ standalone: true }" (keydown.enter)="$event.preventDefault(); search()"
                 placeholder="Cerca missioni pubblicate" aria-label="Cerca missioni da aggiungere" data-testid="path-mission-search" />
          <button type="button" class="btn" (click)="search()">Cerca</button>
        </div>
        <ul class="results" data-testid="path-mission-results">
          @for (m of results(); track m.id) {
            <li>
              <span class="title">{{ m.title }} <span class="muted small">&middot; {{ categoryLabels[m.category] }}</span></span>
              <button type="button" class="btn small" (click)="add(m)" [disabled]="!canAdd(m)">Aggiungi</button>
            </li>
          }
        </ul>
      </section>

      <div class="form-actions">
        <button type="submit" class="btn" [disabled]="busy()" data-testid="path-save">Salva bozza</button>
        <button type="button" class="btn primary" (click)="save(true)" [disabled]="busy()" data-testid="path-save-publish">Salva e pubblica</button>
      </div>
    </form>
    }
  `,
  styles: `
    .stack { display: grid; gap: 1rem; }
    .steps, .results { list-style: none; padding: 0; margin: 0 0 1rem; display: grid; gap: 0.4rem; }
    .steps { counter-reset: step; }
    .steps li, .results li { display: flex; align-items: center; gap: 0.5rem; flex-wrap: wrap; padding: 0.45rem 0.6rem;
      border: 1px solid var(--sq-line); border-radius: 10px; background: var(--sq-surface); }
    .steps li::before { counter-increment: step; content: counter(step); font: 700 0.9rem var(--sq-font-mono); color: var(--sq-terra); }
    .title { flex: 1 1 12rem; min-width: 0; overflow-wrap: anywhere; }
    .search { display: flex; gap: 0.5rem; margin-bottom: 0.6rem; }
    .search input { flex: 1; min-width: 0; }
    .form-actions { display: flex; gap: 0.75rem; justify-content: flex-end; flex-wrap: wrap; }
  `,
})
export class PathEditor implements OnInit {
  private readonly http = inject(HttpClient);
  private readonly router = inject(Router);

  readonly id = input<string>();

  protected readonly limits = PATH_LIMITS;
  protected readonly categoryLabels = CATEGORY_LABELS;
  protected readonly steps = signal<Step[]>([]);
  protected readonly results = signal<MissionCard[]>([]);
  /** Il modulo si mostra solo se il percorso si puo' modificare: proprio e ancora in bozza. */
  protected readonly ready = signal(false);
  protected readonly busy = signal(false);
  protected readonly error = signal<string | null>(null);
  /** Id del percorso appena creato: se la pubblicazione fallisce, il salvataggio successivo lo aggiorna. */
  private readonly createdId = signal<number | null>(null);
  private readonly stepIds = computed(() => new Set(this.steps().map((s) => s.id)));
  protected query = '';

  protected readonly form = inject(FormBuilder).nonNullable.group({
    title: ['', [Validators.required, Validators.minLength(3), Validators.maxLength(100)]],
    summary: ['', [Validators.required, Validators.minLength(10), Validators.maxLength(500)]],
  });

  async ngOnInit(): Promise<void> {
    const id = this.id();
    if (!id) {
      this.ready.set(true);
      await this.search();
      return;
    }
    try {
      const path = await firstValueFrom(this.http.get<PathDetail>(`/api/paths/${id}`));
      if (!path.own || path.status !== 'DRAFT') {
        this.error.set('Si possono modificare solo i propri percorsi in bozza.');
        return;
      }
      this.form.reset({ title: path.title, summary: path.summary });
      this.steps.set(path.steps.map((s) => ({ id: s.missionId, title: s.missionTitle })));
      this.ready.set(true);
      await this.search();
    } catch (e) {
      this.error.set(toApiError(e).message);
    }
  }

  protected msg(name: 'title' | 'summary'): string | null {
    return errorMessage(this.form.get(name));
  }

  protected canAdd(m: MissionCard): boolean {
    return !this.stepIds().has(m.id) && this.steps().length < PATH_LIMITS.maxSteps;
  }

  protected add(m: MissionCard): void {
    if (this.canAdd(m)) this.steps.update((list) => [...list, { id: m.id, title: m.title }]);
  }

  protected remove(index: number): void {
    this.steps.update((list) => list.filter((_, i) => i !== index));
  }

  protected move(index: number, delta: -1 | 1): void {
    this.steps.update((list) => {
      const target = index + delta;
      if (target < 0 || target >= list.length) return list;
      const copy = [...list];
      [copy[index], copy[target]] = [copy[target], copy[index]];
      return copy;
    });
  }

  protected async search(): Promise<void> {
    const params: Record<string, string | number> = { size: 20 };
    if (this.query.trim()) params['q'] = this.query.trim();
    try {
      const page = await firstValueFrom(this.http.get<PageResponse<MissionCard>>('/api/missions', { params }));
      this.results.set(page.items);
    } catch (e) {
      this.error.set(toApiError(e).message);
    }
  }

  protected async save(publish: boolean): Promise<void> {
    if (this.form.invalid) {
      this.form.markAllAsTouched();
      return;
    }
    if (this.steps().length < PATH_LIMITS.minSteps) {
      this.error.set(`Servono almeno ${PATH_LIMITS.minSteps} tappe.`);
      return;
    }
    this.busy.set(true);
    this.error.set(null);
    const body: PathInput = { ...this.form.getRawValue(), missionIds: this.steps().map((s) => s.id) };
    try {
      const existing = this.id() ?? this.createdId();
      const saved = existing === null || existing === undefined
        ? await firstValueFrom(this.http.post<PathDetail>('/api/paths', body))
        : await firstValueFrom(this.http.put<PathDetail>(`/api/paths/${existing}`, body));
      this.createdId.set(saved.id);
      if (publish && saved.status === 'DRAFT') {
        await firstValueFrom(this.http.post<PathDetail>(`/api/paths/${saved.id}/publish`, {}));
      }
      await this.router.navigate(['/paths', saved.id]);
    } catch (e) {
      const apiError = toApiError(e);
      applyServerErrors(this.form, apiError);
      this.error.set(apiError.message);
    } finally {
      this.busy.set(false);
    }
  }
}
