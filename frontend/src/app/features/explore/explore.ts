import { HttpClient, HttpParams } from '@angular/common/http';
import { Component, effect, inject, input, signal, untracked } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { Router, RouterLink } from '@angular/router';
import { firstValueFrom } from 'rxjs';
import { toApiError } from '../../core/api-error';
import { count } from '../../core/count';
import { AVAILABILITY_LABELS, MapPoint, MissionCard } from '../../core/explore-models';
import { CATEGORIES, CATEGORY_LABELS, MODE_LABELS } from '../../core/mission-models';
import { PageResponse, appendPage } from '../../core/models';
import { SessionService } from '../../core/session.service';
import { MissionsMap } from '../../shared/missions-map';

const PAGE_SIZE = 12;

/** Catalogo pubblico (R03). */
@Component({
  selector: 'app-explore',
  imports: [FormsModule, RouterLink, MissionsMap],
  templateUrl: './explore.html',
  styleUrl: './explore.scss',
})
export class Explore {
  private readonly http = inject(HttpClient);
  private readonly router = inject(Router);
  protected readonly session = inject(SessionService);

  // Query param (withComponentInputBinding)
  readonly q = input<string>();
  readonly category = input<string>();
  readonly available = input<string>();
  readonly view = input<string>();

  protected readonly count = count;
  protected readonly categories = CATEGORIES;
  protected readonly categoryLabels = CATEGORY_LABELS;
  protected readonly modeLabels = MODE_LABELS;
  protected readonly availabilityLabels = AVAILABILITY_LABELS;

  protected text = '';
  protected selectedCategory = '';
  protected onlyAvailable = false;

  protected readonly cards = signal<MissionCard[]>([]);
  protected readonly points = signal<MapPoint[]>([]);
  protected readonly total = signal(0);
  protected readonly page = signal(0);
  protected readonly totalPages = signal(0);
  protected readonly loading = signal(false);
  protected readonly error = signal<string | null>(null);

  /** Se i filtri cambiano mentre una ricerca e' in corso, la risposta vecchia si scarta. */
  private lastRequest = 0;

  constructor() {
    // Ogni cambio dei query param ricarica elenco e mappa.
    effect(() => {
      this.text = this.q() ?? '';
      this.selectedCategory = this.category() ?? '';
      this.onlyAvailable = this.available() === 'true';
      untracked(() => void this.load(0, false));
    });
  }

  protected get showMap(): boolean {
    return this.view() === 'map';
  }

  protected applyFilters(): void {
    void this.router.navigate([], {
      queryParams: {
        q: this.text.trim() || null,
        category: this.selectedCategory || null,
        available: this.onlyAvailable ? 'true' : null,
      },
      queryParamsHandling: 'merge',
    });
  }

  protected resetFilters(): void {
    // Un testo scritto ma non ancora cercato non e' nell'URL: la navigazione da sola non lo toglierebbe.
    this.text = '';
    this.selectedCategory = '';
    this.onlyAvailable = false;
    void this.router.navigate([], { queryParams: { view: this.view() ?? null } });
  }

  protected setView(view: 'list' | 'map'): void {
    void this.router.navigate([], { queryParams: { view: view === 'map' ? 'map' : null }, queryParamsHandling: 'merge' });
  }

  protected loadMore(): void {
    void this.load(this.page() + 1, true);
  }

  private async load(page: number, append: boolean): Promise<void> {
    const request = ++this.lastRequest;
    this.loading.set(true);
    this.error.set(null);
    let params = new HttpParams();
    if (this.q()) params = params.set('q', this.q()!);
    if (this.category()) params = params.set('category', this.category()!);
    if (this.available() === 'true') params = params.set('available', 'true');
    try {
      const [list, map] = await Promise.all([
        firstValueFrom(
          this.http.get<PageResponse<MissionCard>>('/api/missions', {
            params: params.set('page', page).set('size', PAGE_SIZE),
          }),
        ),
        append ? Promise.resolve(this.points()) : firstValueFrom(this.http.get<MapPoint[]>('/api/missions/map', { params })),
      ]);
      if (request !== this.lastRequest) return;
      this.cards.set(append ? appendPage(this.cards(), list.items) : list.items);
      this.points.set(map);
      this.total.set(list.totalItems);
      this.page.set(list.page);
      this.totalPages.set(list.totalPages);
    } catch (e) {
      if (request === this.lastRequest) this.error.set(toApiError(e).message);
    } finally {
      if (request === this.lastRequest) this.loading.set(false);
    }
  }
}
