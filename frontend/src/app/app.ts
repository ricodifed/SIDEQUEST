import { Component, DestroyRef, inject, signal } from '@angular/core';
import { NavigationEnd, Router, RouterLink, RouterLinkActive, RouterOutlet } from '@angular/router';
import { filter } from 'rxjs';
import { AppStatus } from './core/app-status.service';
import { NotificationService } from './core/notification.service';
import { SessionService } from './core/session.service';
import { ConfirmDialog } from './shared/confirm-dialog';
import { Toasts } from './shared/toasts';

@Component({
  selector: 'app-root',
  imports: [RouterOutlet, RouterLink, RouterLinkActive, Toasts, ConfirmDialog],
  templateUrl: './app.html',
  styleUrl: './app.scss',
})
export class App {
  protected readonly session = inject(SessionService);
  /** Iniettato qui perche' apra lo stream SSE appena c'e' una sessione. */
  protected readonly notifications = inject(NotificationService);
  protected readonly status = inject(AppStatus);
  private readonly router = inject(Router);

  /** Menu a tendina su schermi stretti. */
  protected readonly menuOpen = signal(false);

  constructor() {
    this.router.events
      .pipe(filter((e) => e instanceof NavigationEnd))
      .subscribe(() => this.menuOpen.set(false));

    // Tornando su questa scheda o finestra: se nel frattempo e' entrato un altro utente si riparte da capo.
    const check = async () => {
      if (document.visibilityState === 'visible' && (await this.session.isSomeoneElse())) location.reload();
    };
    window.addEventListener('focus', check);
    document.addEventListener('visibilitychange', check);
    inject(DestroyRef).onDestroy(() => {
      window.removeEventListener('focus', check);
      document.removeEventListener('visibilitychange', check);
    });
  }

  protected toggleMenu(): void {
    this.menuOpen.update((open) => !open);
  }

  protected async logout(): Promise<void> {
    await this.session.logout();
    await this.router.navigateByUrl('/');
  }
}
