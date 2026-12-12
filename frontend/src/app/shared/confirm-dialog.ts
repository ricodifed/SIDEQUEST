import { Component, ElementRef, Injectable, effect, inject, signal, viewChild } from '@angular/core';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { NavigationStart, Router } from '@angular/router';
import { filter } from 'rxjs';

interface ConfirmRequest {
  message: string;
  confirmLabel: string;
  danger: boolean;
  resolve: (ok: boolean) => void;
}

/**
 * Chiede conferma prima di un'azione che non si puo' annullare. Si usa al posto di window.confirm(): la finestra
 * del browser non ha lo stile dell'app, non si legge bene su mobile e alcuni browser (per esempio quelli integrati
 * in altre applicazioni) la chiudono da soli rispondendo "Annulla", cosi' l'azione diventa impossibile.
 */
@Injectable({ providedIn: 'root' })
export class ConfirmService {
  readonly request = signal<ConfirmRequest | null>(null);

  ask(message: string, options: { confirmLabel: string; danger?: boolean }): Promise<boolean> {
    // Una sola domanda alla volta: quella rimasta aperta vale come "Annulla".
    this.request()?.resolve(false);
    return new Promise((resolve) =>
      this.request.set({ message, confirmLabel: options.confirmLabel, danger: options.danger ?? false, resolve }));
  }

  answer(ok: boolean): void {
    const request = this.request();
    this.request.set(null);
    request?.resolve(ok);
  }
}

/** Finestra modale della domanda di conferma, inserita una volta sola nella pagina principale. */
@Component({
  selector: 'app-confirm-dialog',
  template: `
    <dialog #dialog class="confirm" aria-labelledby="confirm-message" (cancel)="$event.preventDefault(); confirm.answer(false)">
      @if (confirm.request(); as r) {
        <p id="confirm-message" class="message">{{ r.message }}</p>
        <div class="buttons">
          <button type="button" class="btn" (click)="confirm.answer(false)" data-testid="confirm-cancel">Annulla</button>
          <button type="button" class="btn" [class.primary]="!r.danger" [class.danger]="r.danger"
                  (click)="confirm.answer(true)" data-testid="confirm-ok">{{ r.confirmLabel }}</button>
        </div>
      }
    </dialog>
  `,
  styles: `
    .confirm { width: min(28rem, calc(100vw - 2rem)); padding: 1.25rem; border: 1px solid var(--sq-line-strong);
      border-radius: 12px; background: var(--sq-surface); color: var(--sq-text); box-shadow: var(--sq-shadow); }
    .confirm::backdrop { background: rgba(27, 42, 65, 0.45); }
    .message { margin: 0 0 1.25rem; font-weight: 600; line-height: 1.45; white-space: pre-line; }
    .buttons { display: flex; gap: 0.6rem; justify-content: flex-end; flex-wrap: wrap; }
  `,
})
export class ConfirmDialog {
  protected readonly confirm = inject(ConfirmService);
  private readonly dialog = viewChild.required<ElementRef<HTMLDialogElement>>('dialog');

  constructor() {
    // Cambiando pagina (per esempio con "indietro") la domanda perde senso: vale come "Annulla", altrimenti
    // confermando dalla pagina nuova si eseguirebbe l'azione di quella precedente.
    inject(Router).events
      .pipe(filter((e) => e instanceof NavigationStart), takeUntilDestroyed())
      .subscribe(() => {
        if (this.confirm.request()) this.confirm.answer(false);
      });
    effect(() => {
      const dialog = this.dialog().nativeElement;
      const open = this.confirm.request() !== null;
      // jsdom (test) non implementa showModal: li' basta il contenuto nel DOM.
      if (open && !dialog.open) dialog.showModal?.();
      if (!open && dialog.open) dialog.close();
    });
  }
}
