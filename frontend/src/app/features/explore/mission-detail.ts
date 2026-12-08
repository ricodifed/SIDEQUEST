import { HttpClient } from '@angular/common/http';
import { DatePipe } from '@angular/common';
import { Component, computed, effect, inject, input, signal, untracked } from '@angular/core';
import { Router, RouterLink } from '@angular/router';
import { firstValueFrom } from 'rxjs';
import { toApiError } from '../../core/api-error';
import { AVAILABILITY_LABELS, MapPoint, MissionDetail as Detail } from '../../core/explore-models';
import { CATEGORY_LABELS, MODE_LABELS } from '../../core/mission-models';
import { SessionService } from '../../core/session.service';
import { MissionsMap } from '../../shared/missions-map';

@Component({
  selector: 'app-mission-detail',
  imports: [RouterLink, DatePipe, MissionsMap],
  templateUrl: './mission-detail.html',
  styles: `
    .head { display: flex; flex-direction: column; gap: 0.35rem; margin-bottom: 1rem; }
    .head h1 { margin: 0; overflow-wrap: anywhere; }
    .facts { display: grid; grid-template-columns: repeat(auto-fit, minmax(9rem, 1fr)); gap: 0.75rem; margin: 0; }
    .facts div { background: var(--sq-background); border-radius: 8px; padding: 0.6rem 0.8rem; }
    .facts dt { font-size: 0.8rem; color: var(--sq-muted); }
    .facts dd { margin: 0; font-weight: 700; }
    .objectives { padding-left: 1.25rem; display: grid; gap: 0.6rem; }
    .secret-box { border: 2px dashed var(--sq-primary); background: #f3f0fa; }
    app-missions-map { height: 260px; }
    .stack { display: grid; gap: 1rem; }
    .conditions { margin-top: 1rem; }
    .actions { display: flex; gap: 0.75rem; flex-wrap: wrap; align-items: center; }
    .full { flex-basis: 100%; margin: 0; }
  `,
})
export class MissionDetail {
  private readonly http = inject(HttpClient);
  protected readonly session = inject(SessionService);

  /** Parametro di rotta. */
  readonly id = input.required<string>();

  protected readonly categoryLabels = CATEGORY_LABELS;
  protected readonly modeLabels = MODE_LABELS;
  protected readonly availabilityLabels = AVAILABILITY_LABELS;

  private readonly router = inject(Router);

  protected readonly mission = signal<Detail | null>(null);
  protected readonly accepting = signal(false);
  protected readonly acceptError = signal<string | null>(null);
  protected readonly error = signal<string | null>(null);

  protected readonly mapPoints = computed<MapPoint[]>(() => {
    const m = this.mission();
    return m?.location
      ? [{ id: m.id, title: m.title, category: m.category, mode: m.mode, latitude: m.location.latitude,
           longitude: m.location.longitude, availability: m.availability }]
      : [];
  });

  constructor() {
    effect(() => {
      const id = this.id();
      untracked(() => void this.load(id));
    });
  }

  protected async accept(m: Detail): Promise<void> {
    if (m.mode === 'TIMED_SECRET'
        && !confirm(`Il conto alla rovescia di ${m.durationMinutes} minuti parte subito e non si puo' fermare. Accetti?`)) {
      return;
    }
    this.accepting.set(true);
    this.acceptError.set(null);
    try {
      const created = await firstValueFrom(
        this.http.post<{ id: number }>(`/api/missions/${m.id}/participations`, {}),
      );
      await this.router.navigate(['/participations', created.id]);
    } catch (e) {
      this.acceptError.set(toApiError(e).message);
      void this.load(String(m.id));
    } finally {
      this.accepting.set(false);
    }
  }

  private async load(id: string): Promise<void> {
    this.error.set(null);
    try {
      this.mission.set(await firstValueFrom(this.http.get<Detail>(`/api/missions/${id}`)));
    } catch (e) {
      this.mission.set(null);
      this.error.set(toApiError(e).message);
    }
  }
}
