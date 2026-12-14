import { HttpClient } from '@angular/common/http';
import { DatePipe } from '@angular/common';
import { Component, computed, effect, inject, input, signal, untracked } from '@angular/core';
import { Router, RouterLink } from '@angular/router';
import { firstValueFrom } from 'rxjs';
import { toApiError } from '../../core/api-error';
import { count } from '../../core/count';
import { AVAILABILITY_LABELS, MapPoint, MissionDetail as Detail, toMapPoints } from '../../core/explore-models';
import { CATEGORY_LABELS, MODE_LABELS } from '../../core/mission-models';
import { SessionService } from '../../core/session.service';
import { ConfirmService } from '../../shared/confirm-dialog';
import { MissionsMap } from '../../shared/missions-map';

@Component({
  selector: 'app-mission-detail',
  imports: [RouterLink, DatePipe, MissionsMap],
  templateUrl: './mission-detail.html',
  styles: `
    .stack { display: grid; gap: 1rem; max-width: 50rem; }
    .head { display: flex; flex-direction: column; gap: 0.5rem; padding: 1.5rem 1.25rem; border-radius: 14px;
      border: 1px solid var(--sq-line); background: var(--sq-topo) 20% 30% / 1100px auto, var(--sq-paper-deep); }
    .is-secret .head { border: 1.5px dashed var(--sq-ink); }
    .head h1 { margin: 0; overflow-wrap: anywhere; font-size: clamp(1.9rem, 1.4rem + 2.2vw, 2.8rem); }
    .byline { margin: 0; color: var(--sq-ink-2); font-weight: 600; }
    .summary { font-size: 1.08rem; margin-top: 0; }
    .facts { display: grid; grid-template-columns: repeat(auto-fit, minmax(9rem, 1fr)); gap: 0; margin: 0;
      border-top: 1px solid var(--sq-line); border-bottom: 1px solid var(--sq-line); }
    .facts div { padding: 0.75rem 0.9rem 0.75rem 0; }
    .facts dt { font-size: 0.7rem; font-weight: 800; letter-spacing: 0.12em; text-transform: uppercase; color: var(--sq-muted); }
    .facts dd { margin: 0; font: 650 1.35rem/1.2 var(--sq-font-display); overflow-wrap: anywhere; }
    .objectives { list-style: none; padding: 0; margin: 0; display: grid; gap: 0.9rem; counter-reset: obj; }
    .objectives li { counter-increment: obj; position: relative; padding-left: 2.6rem; }
    .objectives li::before { content: counter(obj); position: absolute; left: 0; top: -0.1rem; width: 1.9rem; height: 1.9rem;
      display: grid; place-items: center; border: 1.5px solid var(--sq-ink); border-radius: 50%;
      font: 700 0.85rem var(--sq-font-mono); }
    .secret-box { color: var(--sq-paper); background: var(--sq-topo-light) 60% 40% / 900px auto, var(--sq-ink);
      border: 1.5px dashed rgba(243, 234, 216, 0.55); outline: 1px solid var(--sq-ink); padding-right: 5.5rem; }
    .secret-box h2 { color: var(--sq-paper); }
    .seal { position: absolute; top: 1rem; right: 1rem; width: 3.4rem; height: 3.4rem; display: grid; place-items: center;
      border-radius: 50%; color: #fbe3d6; font: 800 1.4rem var(--sq-font-display);
      background: radial-gradient(circle at 35% 30%, #d0603a, var(--sq-terra-dark) 70%);
      box-shadow: 0 0 0 4px rgba(177, 63, 26, 0.35), 0 4px 10px rgba(0, 0, 0, 0.4); }
    .where { height: 300px; }
    .conditions { margin-top: 1.25rem; }
    .actions { display: flex; gap: 0.75rem; flex-wrap: wrap; align-items: center; background: var(--sq-surface-sunk); }
    .full { flex-basis: 100%; margin: 0; }
    .admin-box { display: flex; gap: 0.75rem; flex-wrap: wrap; align-items: center; justify-content: space-between;
      border-style: dashed; }
    @media (max-width: 480px) { .secret-box { padding-right: 1.25rem; } .seal { position: static; margin-bottom: 0.5rem; } }
  `,
})
export class MissionDetail {
  private readonly http = inject(HttpClient);
  protected readonly session = inject(SessionService);

  /** Parametro di rotta. */
  readonly id = input.required<string>();

  protected readonly count = count;
  protected readonly categoryLabels = CATEGORY_LABELS;
  protected readonly modeLabels = MODE_LABELS;
  protected readonly availabilityLabels = AVAILABILITY_LABELS;

  private readonly router = inject(Router);
  private readonly confirm = inject(ConfirmService);

  protected readonly mission = signal<Detail | null>(null);
  protected readonly accepting = signal(false);
  protected readonly archiving = signal(false);
  protected readonly acceptError = signal<string | null>(null);
  protected readonly error = signal<string | null>(null);

  protected readonly mapPoints = computed<MapPoint[]>(() => {
    const m = this.mission();
    return m ? toMapPoints(m) : [];
  });

  constructor() {
    effect(() => {
      const id = this.id();
      untracked(() => void this.load(id));
    });
  }

  protected async accept(m: Detail): Promise<void> {
    if (m.mode === 'TIMED_SECRET' && !(await this.confirm.ask(
      `Il conto alla rovescia di ${count(m.durationMinutes ?? 0, 'minuto', 'minuti')} parte subito e non si puo' fermare. Accetti?`,
      { confirmLabel: 'Accetta e avvia il timer' }))) {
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

  /** L'amministratore archivia la missione di un altro utente (il server ricontrolla il ruolo). */
  protected async archive(m: Detail): Promise<void> {
    if (!(await this.confirm.ask(`Archiviare "${m.title}" come amministratore? Non sara' piu' visibile nel catalogo.`,
      { confirmLabel: 'Archivia', danger: true }))) {
      return;
    }
    this.archiving.set(true);
    this.acceptError.set(null);
    try {
      await firstValueFrom(this.http.post(`/api/missions/${m.id}/archive`, {}));
      await this.router.navigateByUrl('/');
    } catch (e) {
      this.acceptError.set(toApiError(e).message);
    } finally {
      this.archiving.set(false);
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
