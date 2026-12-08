import { Component, DestroyRef, computed, effect, inject, input, output, signal } from '@angular/core';

/**
 * Conto alla rovescia di una missione segreta.
 *
 * Il valore di partenza sono i secondi residui calcolati dal server. Il tempo che passa
 * si misura con performance.now(), un orologio monotono: cambiare l'ora del dispositivo
 * non lo sposta. E' solo una visualizzazione: il server decide comunque se una prova e'
 * in tempo, e la pagina si risincronizza con il server a intervalli regolari.
 */
@Component({
  selector: 'app-countdown',
  template: `
    <div class="countdown" [class.urgent]="urgent()" [class.over]="left() === 0" role="timer" aria-live="off"
         [attr.aria-label]="'Tempo rimasto ' + label()" data-testid="countdown">
      <span class="label">Tempo rimasto</span>
      <span class="value">{{ label() }}</span>
    </div>
  `,
  styles: `
    .countdown { display: inline-flex; flex-direction: column; align-items: center; padding: 0.6rem 1.2rem;
      border-radius: 10px; background: var(--sq-primary); color: #fff; min-width: 9rem; }
    .label { font-size: 0.75rem; text-transform: uppercase; letter-spacing: 0.05em; opacity: 0.85; }
    .value { font-size: 1.8rem; font-weight: 800; font-variant-numeric: tabular-nums; }
    .urgent { background: #a33a00; }
    .over { background: var(--sq-muted); }
  `,
})
export class Countdown {
  /** Secondi residui secondo il server, letti in questo momento. */
  readonly remainingSeconds = input.required<number>();
  readonly expired = output<void>();

  private readonly now = signal(performance.now());
  private startedAt = performance.now();
  private notified = false;

  protected readonly left = computed(() =>
    Math.max(0, Math.ceil(this.remainingSeconds() - (this.now() - this.startedAt) / 1000)),
  );
  protected readonly urgent = computed(() => this.left() > 0 && this.left() <= 60);
  protected readonly label = computed(() => format(this.left()));

  constructor() {
    // Nuovo valore dal server: si riparte da li'.
    effect(() => {
      this.remainingSeconds();
      this.startedAt = performance.now();
      this.now.set(this.startedAt);
      this.notified = false;
    });
    const timer = setInterval(() => {
      this.now.set(performance.now());
      if (this.left() === 0 && !this.notified) {
        this.notified = true;
        this.expired.emit();
      }
    }, 250);
    inject(DestroyRef).onDestroy(() => clearInterval(timer));
  }
}

export function format(totalSeconds: number): string {
  const h = Math.floor(totalSeconds / 3600);
  const m = Math.floor((totalSeconds % 3600) / 60);
  const s = totalSeconds % 60;
  const mm = String(m).padStart(2, '0');
  const ss = String(s).padStart(2, '0');
  return h > 0 ? `${h}:${mm}:${ss}` : `${mm}:${ss}`;
}
