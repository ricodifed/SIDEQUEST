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
    .toast { display: flex; gap: 0.5rem; align-items: flex-start; background: var(--sq-primary); color: #fff;
      padding: 0.75rem 0.9rem; border-radius: 10px; box-shadow: 0 6px 20px rgba(0, 0, 0, 0.2); }
    .toast a { color: #fff; flex: 1; text-decoration: none; }
    .toast button { background: none; border: 0; color: #fff; font-size: 1.25rem; cursor: pointer; line-height: 1; min-width: 32px; min-height: 32px; }
  `,
})
export class Toasts {
  protected readonly notifications = inject(NotificationService);
  protected readonly link = notificationLink;
}
