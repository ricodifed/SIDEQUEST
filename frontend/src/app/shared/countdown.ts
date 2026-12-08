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
      <span class="label"><span class="dot" aria-hidden="true"></span>Tempo rimasto</span>
      <span class="value">{{ label() }}</span>
      <span class="flag" aria-hidden="true">{{ left() === 0 ? 'Tempo scaduto' : urgent() ? 'Ultimo minuto' : 'Cronometro del server' }}</span>
    </div>
  `,
  styles: `
    :host { display: block; }
    .countdown { position: relative; display: flex; flex-direction: column; align-items: center; gap: 0.15rem;
      min-width: 15rem; padding: 1.1rem 1.5rem 0.8rem; border-radius: 14px; color: var(--sq-paper);
      background: radial-gradient(120% 90% at 50% 0%, rgba(243, 234, 216, 0.1), transparent 60%), var(--sq-ink);
      box-shadow: inset 0 0 0 1px rgba(243, 234, 216, 0.18), inset 0 0 0 6px var(--sq-ink),
        inset 0 0 0 7px rgba(243, 234, 216, 0.28), 0 18px 34px -18px rgba(27, 42, 65, 0.8);
      transition: background-color 0.4s; }
    .countdown::before { content: ''; position: absolute; inset: 0.65rem 1.4rem auto; height: 6px; opacity: 0.45;
      background: repeating-linear-gradient(90deg, currentColor 0 1px, transparent 1px 8px); }
    .label { display: inline-flex; align-items: center; gap: 0.45rem; margin-top: 0.3rem; font-size: 0.7rem;
      font-weight: 800; text-transform: uppercase; letter-spacing: 0.18em; }
    .dot { width: 0.5rem; height: 0.5rem; border-radius: 50%; background: #7fc8a9; animation: blink 1s steps(2) infinite; }
    .value { font-family: var(--sq-font-mono); font-size: clamp(2.6rem, 2rem + 3vw, 3.6rem); font-weight: 700;
      line-height: 1.05; letter-spacing: -0.03em; font-variant-numeric: tabular-nums slashed-zero; }
    .flag { font-size: 0.72rem; font-weight: 600; opacity: 0.75; }
    .urgent { background: radial-gradient(120% 90% at 50% 0%, rgba(255, 220, 200, 0.18), transparent 60%), #9c2c12;
      animation: pulse 1s ease-in-out infinite; }
    .urgent .dot { background: #ffd3bf; animation-duration: 0.5s; }
    .urgent .flag { opacity: 1; font-weight: 800; }
    .over { background: #5d6472; }
    .over .dot { background: var(--sq-paper); animation: none; opacity: 0.5; }
    .over .value { opacity: 0.7; }
    @keyframes blink { 50% { opacity: 0.25; } }
    @keyframes pulse { 50% { box-shadow: inset 0 0 0 1px rgba(243, 234, 216, 0.18), inset 0 0 0 6px #9c2c12,
      inset 0 0 0 7px rgba(255, 211, 191, 0.8), 0 0 0 6px rgba(177, 63, 26, 0.25); } }
    @media (max-width: 640px) { .countdown { min-width: 0; } }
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
