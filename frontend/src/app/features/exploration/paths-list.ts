import { HttpClient } from '@angular/common/http';
import { Component, OnInit, inject, signal } from '@angular/core';
import { RouterLink } from '@angular/router';
import { firstValueFrom } from 'rxjs';
import { toApiError } from '../../core/api-error';
import { PATH_STATUS_LABELS, PathSummary } from '../../core/exploration-models';
import { PageResponse, appendPage } from '../../core/models';
import { SessionService } from '../../core/session.service';

/** Percorsi pubblicati (R19) e, per chi ha fatto l'accesso, quelli che ha creato. */
@Component({
  selector: 'app-paths-list',
  imports: [RouterLink],
  template: `
    <div class="page-head">
      <h1>Percorsi</h1>
      @if (session.isAuthenticated()) {
        <a class="btn primary" routerLink="/paths/new" data-testid="new-path">Nuovo percorso</a>
      }
    </div>
    <p class="muted">Sequenze di missioni da completare in ordine: ogni tappa si sblocca completando la precedente.</p>

    @if (error()) { <p class="alert error" role="alert">{{ error() }}</p> }

    @if (mine().length) {
      <h2>I miei percorsi</h2>
      <ul class="list" data-testid="my-paths">
        @for (p of mine(); track p.id) {
          <li class="card row">
            <span class="badge" [attr.data-status]="p.status">{{ statusLabels[p.status] }}</span>
            <a [routerLink]="['/paths', p.id]"><strong>{{ p.title }}</strong></a>
            <span class="muted small">{{ p.stepsCount }} tappe</span>
          </li>
        }
      </ul>
      <h2>Tutti i percorsi</h2>
    }

    <ul class="list" data-testid="paths-list">
      @for (p of published(); track p.id) {
        <li class="card path">
          <a [routerLink]="['/paths', p.id]"><strong>{{ p.title }}</strong></a>
          <p>{{ p.summary }}</p>
          <span class="muted small">{{ p.stepsCount }} tappe &middot; di {{ p.authorNickname }}</span>
        </li>
      } @empty {
        <li class="card empty">Nessun percorso pubblicato.</li>
      }
    </ul>
    @if (page() + 1 < totalPages()) {
      <button type="button" class="btn block" (click)="more()">Carica altri percorsi</button>
    }
  `,
  styles: `
    .list { list-style: none; padding: 0; display: grid; gap: 0.75rem; margin: 0 0 1.5rem; }
    .row { display: flex; align-items: center; gap: 0.75rem; flex-wrap: wrap; }
    .path p { margin: 0.35rem 0; }
  `,
})
export class PathsList implements OnInit {
  private readonly http = inject(HttpClient);
  protected readonly session = inject(SessionService);

  protected readonly statusLabels = PATH_STATUS_LABELS;
  protected readonly published = signal<PathSummary[]>([]);
  protected readonly mine = signal<PathSummary[]>([]);
  protected readonly page = signal(0);
  protected readonly totalPages = signal(0);
  protected readonly error = signal<string | null>(null);

  ngOnInit(): void {
    void this.run(() => this.loadPage(0));
    if (this.session.isAuthenticated()) {
      void this.run(async () => this.mine.set(await firstValueFrom(this.http.get<PathSummary[]>('/api/me/paths'))));
    }
  }

  protected more(): void {
    this.error.set(null);
    void this.run(() => this.loadPage(this.page() + 1));
  }

  private async loadPage(page: number): Promise<void> {
    const result = await firstValueFrom(this.http.get<PageResponse<PathSummary>>('/api/paths', { params: { page } }));
    this.published.update((list) => appendPage(list, result.items));
    this.page.set(result.page);
    this.totalPages.set(result.totalPages);
  }

  private async run(action: () => Promise<void>): Promise<void> {
    try {
      await action();
    } catch (e) {
      this.error.set(toApiError(e).message);
    }
  }
}
