import { Component, inject, input, signal } from '@angular/core';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { Router, RouterLink } from '@angular/router';
import { toApiError } from '../../core/api-error';
import { SessionService } from '../../core/session.service';
import { errorMessage } from '../../core/validation';

@Component({
  selector: 'app-login',
  imports: [ReactiveFormsModule, RouterLink],
  template: `
    <section class="card narrow auth-card">
      <h1>Accedi</h1>

      @if (expired()) {
        <p class="alert info" role="status">La sessione e' scaduta: accedi di nuovo.</p>
      }
      @if (error()) {
        <p class="alert error" role="alert">{{ error() }}</p>
      }

      <form [formGroup]="form" (ngSubmit)="submit()" novalidate>
        <label class="field">
          <span>Email</span>
          <input type="email" formControlName="email" autocomplete="email" data-testid="login-email" />
          @if (msg('email'); as m) { <small class="field-error">{{ m }}</small> }
        </label>

        <label class="field">
          <span>Password</span>
          <input type="password" formControlName="password" autocomplete="current-password"
                 data-testid="login-password" />
          @if (msg('password'); as m) { <small class="field-error">{{ m }}</small> }
        </label>

        <button type="submit" class="btn primary block" [disabled]="busy()" data-testid="login-submit">
          {{ busy() ? 'Accesso in corso...' : 'Accedi' }}
        </button>
      </form>

      <p class="muted">Non hai un account? <a routerLink="/register">Registrati</a></p>
    </section>
  `,
})
export class Login {
  private readonly session = inject(SessionService);
  private readonly router = inject(Router);

  /** Query param letti dal router (withComponentInputBinding). */
  readonly returnUrl = input<string>();
  readonly expired = input<string>();

  protected readonly busy = signal(false);
  protected readonly error = signal<string | null>(null);

  protected readonly form = inject(FormBuilder).nonNullable.group({
    email: ['', [Validators.required, Validators.email]],
    password: ['', Validators.required],
  });

  protected msg(name: 'email' | 'password'): string | null {
    return errorMessage(this.form.get(name));
  }

  protected async submit(): Promise<void> {
    if (this.form.invalid) {
      this.form.markAllAsTouched();
      return;
    }
    this.busy.set(true);
    this.error.set(null);
    try {
      const { email, password } = this.form.getRawValue();
      await this.session.login(email, password);
      await this.router.navigateByUrl(safeReturnUrl(this.returnUrl()));
    } catch (e) {
      this.error.set(toApiError(e).message);
    } finally {
      this.busy.set(false);
    }
  }
}

/** Solo percorsi interni: un returnUrl esterno porterebbe l'utente fuori dall'app (open redirect). */
export function safeReturnUrl(url: string | undefined): string {
  return url && url.startsWith('/') && !url.startsWith('//') ? url : '/';
}
