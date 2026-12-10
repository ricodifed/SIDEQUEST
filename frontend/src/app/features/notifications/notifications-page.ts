import { DatePipe } from '@angular/common';
import { Component, OnInit, effect, inject, signal } from '@angular/core';
import { Router, RouterLink } from '@angular/router';
import { toApiError } from '../../core/api-error';
import { appendPage } from '../../core/models';
import { notificationLink } from '../../core/notification-links';
import { AppNotification, NotificationService } from '../../core/notification.service';

@Component({
  selector: 'app-notifications-page',
  imports: [DatePipe, RouterLink],
  template: `
    <div class="page-head">
      <h1>Notifiche</h1>
      @if (notifications.unread() > 0) {
        <button type="button" class="btn small" (click)="markAll()">Segna tutte come lette</button>
      }
    </div>
    @if (error()) { <p class="alert error" role="alert">{{ error() }}</p> }
    <ul class="list" data-testid="notification-list">
      @for (n of items(); track n.id) {
        <li class="card item" [class.unread]="!n.read">
          <button type="button" class="open" (click)="open(n)">
            <span>{{ n.message }}</span>
            <span class="muted small">{{ n.createdAt | date: 'dd/MM/yyyy HH:mm' }}</span>
          </button>
          @if (!n.read) { <span class="dot" aria-label="Non letta"></span> }
        </li>
      } @empty {
        <li class="card empty">
          <p>Nessuna notifica.</p>
          <a class="btn small" routerLink="/">Esplora le missioni</a>
        </li>
      }
    </ul>
    @if (page() + 1 < totalPages()) {
      <button type="button" class="btn block" (click)="more()">Carica altre</button>
    }
  `,
  styles: `
        .list { list-style: none; padding: 0; display: grid; gap: 0.5rem; }
    .item { display: flex; align-items: center; gap: 0.75rem; padding: 0.75rem 1rem; }
    .item.unread { border-left: 4px solid var(--sq-terra); background: #fffaf1; }
    .item.unread .open > span:first-child { font-weight: 700; }
    .item:hover { border-color: var(--sq-line-strong); }
    .open { flex: 1; display: flex; flex-direction: column; gap: 0.2rem; text-align: left; background: none; border: 0;
      font: inherit; color: inherit; cursor: pointer; padding: 0; min-height: 44px; }
    .dot { width: 0.65rem; height: 0.65rem; border-radius: 50%; background: var(--sq-terra); flex: none;
      box-shadow: 0 0 0 3px var(--sq-terra-soft); }
  `,
})
export class NotificationsPage implements OnInit {
  protected readonly notifications = inject(NotificationService);
  private readonly router = inject(Router);

  protected readonly items = signal<AppNotification[]>([]);
  protected readonly page = signal(0);
  protected readonly totalPages = signal(0);
  protected readonly error = signal<string | null>(null);

  constructor() {
    // Una notifica arrivata mentre la pagina e' aperta compare subito in cima.
    effect(() => {
      const latest = this.notifications.latest();
      if (latest) {
        this.items.update((list) => (list.some((n) => n.id === latest.id) ? list : [latest, ...list]));
      }
    });
  }

  ngOnInit(): void {
    void this.load(0);
  }

  protected more(): void {
    void this.load(this.page() + 1);
  }

  protected async markAll(): Promise<void> {
    try {
      await this.notifications.markAllRead();
      this.items.update((list) => list.map((n) => ({ ...n, read: true })));
    } catch (e) {
      this.error.set(toApiError(e).message);
    }
  }

  protected async open(n: AppNotification): Promise<void> {
    if (!n.read) {
      try {
        await this.notifications.markRead(n.id);
      } catch {
        // Se fallisce, la notifica resta da leggere: non blocca la navigazione.
      }
    }
    await this.router.navigate(notificationLink(n));
  }

  private async load(page: number): Promise<void> {
    try {
      const result = await this.notifications.list(page);
      this.items.update((list) => (page === 0 ? result.items : appendPage(list, result.items)));
      this.page.set(result.page);
      this.totalPages.set(result.totalPages);
    } catch (e) {
      this.error.set(toApiError(e).message);
    }
  }
}
