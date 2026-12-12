import { Component, ElementRef, inject, input, signal, viewChild } from '@angular/core';
import { NavigationEnd, Router, RouterLink } from '@angular/router';
import { filter } from 'rxjs';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { SessionService } from '../core/session.service';

/**
 * Menu dell'account nella barra in alto: il nickname apre "Il mio profilo" ed "Esci". Si apre al clic e non al
 * passaggio del mouse, cosi' funziona anche al tatto e da tastiera; Esc o un clic fuori lo chiudono.
 */
@Component({
  selector: 'app-account-menu',
  imports: [RouterLink],
  host: { '(document:click)': 'onDocumentClick($event)', '(keydown.escape)': 'close(true)' },
  template: `
    <button #toggle type="button" class="toggle" (click)="open.set(!open())" [attr.aria-expanded]="open()"
            aria-controls="account-menu" data-testid="nav-account"
            [attr.aria-label]="'Account di ' + nickname() + ': profilo ed esci'">
      <svg viewBox="0 0 24 24" width="20" height="20" aria-hidden="true"><circle cx="12" cy="8.5" r="3.8" fill="none" stroke="currentColor" stroke-width="1.8"/><path d="M4.5 20c1.2-3.6 4.1-5.5 7.5-5.5s6.3 1.9 7.5 5.5" fill="none" stroke="currentColor" stroke-width="1.8" stroke-linecap="round"/></svg>
      <span class="name">{{ nickname() }}</span>
      <svg class="caret" viewBox="0 0 24 24" width="16" height="16" aria-hidden="true"><path d="M7 10l5 5 5-5" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"/></svg>
    </button>
    @if (open()) {
      <div id="account-menu" class="menu">
        <a routerLink="/profile" data-testid="nav-profile">Il mio profilo</a>
        <button type="button" (click)="logout()" data-testid="nav-logout">Esci</button>
      </div>
    }
  `,
  styles: `
    :host { position: relative; display: block; }
    .toggle, .menu a, .menu button { display: inline-flex; align-items: center; gap: 0.4rem; min-height: 44px;
      padding: 0.4rem 0.75rem; border: 0; border-radius: 6px; background: none; color: var(--sq-paper);
      font: inherit; font-weight: 650; font-size: 0.95rem; text-decoration: none; cursor: pointer; }
    .toggle { max-width: 14rem; }
    .toggle:hover, .toggle[aria-expanded='true'] { background: rgba(243, 234, 216, 0.12); color: #fff; }
    .name { overflow: hidden; text-overflow: ellipsis; white-space: nowrap; }
    .caret { flex: none; transition: transform 0.2s; }
    [aria-expanded='true'] > .caret { transform: rotate(180deg); }
    .menu { position: absolute; top: calc(100% + 0.45rem); right: 0; z-index: 1100; display: flex; flex-direction: column;
      min-width: 12rem; padding: 0.35rem; background: var(--sq-surface); border: 1px solid var(--sq-line-strong);
      border-radius: 10px; box-shadow: 0 14px 30px -12px rgba(27, 42, 65, 0.55); }
    .menu a, .menu button { width: 100%; color: var(--sq-ink); }
    .menu a:hover, .menu button:hover { background: var(--sq-surface-sunk); }
    /* Nel menu a tendina degli schermi stretti le voci stanno in colonna, rientrate sotto il nickname. */
    @media (max-width: 640px) {
      .toggle { width: 100%; max-width: none; }
      .menu { position: static; min-width: 0; padding: 0 0 0 1.5rem; background: none; border: 0; box-shadow: none; }
      .menu a, .menu button { color: var(--sq-paper); }
      .menu a:hover, .menu button:hover { background: rgba(243, 234, 216, 0.12); }
    }
  `,
})
export class AccountMenu {
  private readonly session = inject(SessionService);
  private readonly router = inject(Router);
  private readonly host = inject<ElementRef<HTMLElement>>(ElementRef);
  private readonly toggle = viewChild.required<ElementRef<HTMLButtonElement>>('toggle');

  readonly nickname = input.required<string>();
  protected readonly open = signal(false);

  constructor() {
    this.router.events
      .pipe(filter((e) => e instanceof NavigationEnd), takeUntilDestroyed())
      .subscribe(() => this.open.set(false));
  }

  /** Esc chiude il menu e riporta il fuoco sul nickname. */
  protected close(returnFocus: boolean): void {
    if (!this.open()) return;
    this.open.set(false);
    if (returnFocus) this.toggle().nativeElement.focus();
  }

  protected onDocumentClick(event: Event): void {
    if (!this.host.nativeElement.contains(event.target as Node)) this.close(false);
  }

  protected async logout(): Promise<void> {
    this.open.set(false);
    await this.session.logout();
    await this.router.navigateByUrl('/');
  }
}
