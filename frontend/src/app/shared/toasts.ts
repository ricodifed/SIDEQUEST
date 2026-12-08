import { Component, inject } from '@angular/core';
import { RouterLink } from '@angular/router';
import { notificationLink } from '../core/notification-links';
import { NotificationService } from '../core/notification.service';

/** Notifiche appena arrivate, mostrate per qualche secondo in basso. */
@Component({
  selector: 'app-toasts',
  imports: [RouterLink],
  template: `
    <div class="toasts" aria-live="polite" aria-atomic="false">
      @for (t of notifications.toasts(); track t.id) {
        <div class="toast" role="status" data-testid="toast">
          <a [routerLink]="link(t)" (click)="notifications.dismissToast(t.id)">{{ t.message }}</a>
          <button type="button" (click)="notifications.dismissToast(t.id)" aria-label="Chiudi notifica">&times;</button>
        </div>
      }
    </div>
  `,
  styles: `
    .toasts { position: fixed; right: 1rem; bottom: 1rem; z-index: 3000; display: grid; gap: 0.5rem;
      width: min(24rem, calc(100vw - 2rem)); }
    .toast { display: flex; gap: 0.5rem; align-items: center; background: var(--sq-ink); color: var(--sq-paper);
      padding: 0.6rem 0.5rem 0.6rem 1rem; border-radius: 8px; border-left: 5px solid var(--sq-terra);
      box-shadow: 0 14px 30px -12px rgba(27, 42, 65, 0.6); animation: in 0.3s var(--sq-ease); }
    .toast a { color: inherit; flex: 1; text-decoration: none; font-weight: 600; }
    .toast a:hover { color: #fff; text-decoration: underline; text-decoration-color: var(--sq-peach); }
    .toast button { background: none; border: 0; color: inherit; font-size: 1.4rem; cursor: pointer; line-height: 1;
      min-width: 44px; min-height: 44px; border-radius: 6px; }
    .toast button:hover { background: rgba(243, 234, 216, 0.12); }
    .toast :focus-visible { outline-color: var(--sq-peach); }
    @keyframes in { from { opacity: 0; transform: translateY(12px) rotate(-1deg); } }
  `,
})
export class Toasts {
  protected readonly notifications = inject(NotificationService);
  protected readonly link = notificationLink;
}
