import { HttpClient, HttpParams } from '@angular/common/http';
import { Component, OnInit, inject, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { firstValueFrom } from 'rxjs';
import { toApiError } from '../../core/api-error';
import { AdminUser, PageResponse, ROLE_LABELS, Role } from '../../core/models';
import { SessionService } from '../../core/session.service';

@Component({
  selector: 'app-admin-users',
  imports: [FormsModule],
  template: `
    <h1>Gestione utenti</h1>

    <form class="toolbar" (ngSubmit)="submitSearch()" role="search">
      <input type="search" name="q" [(ngModel)]="query" placeholder="Cerca per email o nickname"
             aria-label="Cerca utenti" data-testid="admin-search" />
      <button type="submit" class="btn">Cerca</button>
    </form>

    @if (error()) {
      <p class="alert error" role="alert">{{ error() }}</p>
    }

    @if (page(); as p) {
      <ul class="user-list" data-testid="admin-user-list">
        @for (u of p.items; track u.id) {
          <li class="card user-row" [class.disabled]="!u.enabled">
            <div class="who">
              <strong>{{ u.nickname }}</strong>
              <span class="muted">{{ u.email }}</span>
            </div>
            <label class="inline">
              <span class="sr-only">Ruolo di {{ u.nickname }}</span>
              <select [ngModel]="u.role" (ngModelChange)="changeRole(u, $event)" [name]="'role-' + u.id"
                      [disabled]="isSelf(u) || busyId() === u.id">
                @for (r of roles; track r) { <option [value]="r">{{ roleLabels[r] }}</option> }
              </select>
            </label>
            <button type="button" class="btn small" [class.danger]="u.enabled" (click)="toggle(u)"
                    [disabled]="isSelf(u) || busyId() === u.id">
              {{ u.enabled ? 'Disabilita' : 'Riabilita' }}
            </button>
          </li>
        } @empty {
          <li class="card empty">Nessun utente trovato.</li>
        }
      </ul>

      @if (p.totalPages > 1) {
        <nav class="pager" aria-label="Pagine">
          <button class="btn small" (click)="search(p.page - 1)" [disabled]="p.page === 0">Precedente</button>
          <span>Pagina {{ p.page + 1 }} di {{ p.totalPages }}</span>
          <button class="btn small" (click)="search(p.page + 1)" [disabled]="p.page + 1 >= p.totalPages">Successiva</button>
        </nav>
      }
    }
  `,
  styles: `
    .toolbar { display: flex; gap: 0.5rem; margin-bottom: 1rem; }
    .toolbar input { flex: 1; }
    .user-list { list-style: none; padding: 0; display: grid; gap: 0.5rem; }
    .user-row { display: flex; flex-wrap: wrap; align-items: center; gap: 0.75rem; padding: 0.75rem 1rem; }
    .user-row.disabled { background: var(--sq-surface-sunk); box-shadow: none; border-style: dashed; }
    .user-row.disabled strong { text-decoration: line-through; text-decoration-color: var(--sq-danger); }
    .inline select { width: auto; min-width: 7.5rem; }
    .who strong { font: 650 1.1rem/1.3 var(--sq-font-display); }
    .who { display: flex; flex-direction: column; flex: 1 1 14rem; min-width: 0; overflow-wrap: anywhere; }
    .pager { display: flex; align-items: center; gap: 0.75rem; justify-content: center; margin-top: 1rem; }
  `,
})
export class AdminUsers implements OnInit {
  private readonly http = inject(HttpClient);
  private readonly session = inject(SessionService);

  protected readonly roles: Role[] = ['USER', 'ADMIN'];
  protected readonly roleLabels = ROLE_LABELS;
  protected query = '';
  /** Testo dell'ultima ricerca: le pagine seguono questo, non cio' che si sta ancora scrivendo. */
  private searched = '';
  protected readonly page = signal<PageResponse<AdminUser> | null>(null);
  protected readonly error = signal<string | null>(null);
  protected readonly busyId = signal<number | null>(null);

  ngOnInit(): void {
    void this.search(0);
  }

  protected isSelf(u: AdminUser): boolean {
    return u.id === this.session.user()?.id;
  }

  protected submitSearch(): Promise<void> {
    this.searched = this.query.trim();
    return this.search(0);
  }

  protected async search(pageIndex: number): Promise<void> {
    this.error.set(null);
    let params = new HttpParams().set('page', pageIndex).set('size', 20);
    if (this.searched) {
      params = params.set('q', this.searched);
    }
    try {
      this.page.set(await firstValueFrom(this.http.get<PageResponse<AdminUser>>('/api/admin/users', { params })));
    } catch (e) {
      this.error.set(toApiError(e).message);
    }
  }

  protected changeRole(u: AdminUser, role: Role): Promise<void> {
    return this.update(u, `/api/admin/users/${u.id}/role`, { role });
  }

  protected toggle(u: AdminUser): Promise<void> {
    return this.update(u, `/api/admin/users/${u.id}/enabled`, { enabled: !u.enabled });
  }

  private show(user: AdminUser): void {
    this.page.update((p) => p && { ...p, items: p.items.map((x) => (x.id === user.id ? user : x)) });
  }

  private async update(u: AdminUser, url: string, change: Partial<AdminUser>): Promise<void> {
    this.busyId.set(u.id);
    this.show({ ...u, ...change });
    this.error.set(null);
    try {
      this.show(await firstValueFrom(this.http.patch<AdminUser>(url, change)));
    } catch (e) {
      this.error.set(toApiError(e).message);
      // Ripristina il valore mostrato con quello reale del server.
      this.show(u);
    } finally {
      this.busyId.set(null);
    }
  }
}
