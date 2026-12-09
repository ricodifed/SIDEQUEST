import { HttpClient } from '@angular/common/http';
import { Component, inject, signal } from '@angular/core';
import { AbstractControl, FormBuilder, ReactiveFormsModule, ValidationErrors, Validators } from '@angular/forms';
import { Router, RouterLink } from '@angular/router';
import { toApiError } from '../../core/api-error';
import { applyServerErrors } from '../../core/forms';
import { nicknameAvailableValidator } from '../../core/nickname-validator';
import { SessionService } from '../../core/session.service';
import { NICKNAME_HINT, NICKNAME_PATTERN, PASSWORD_HINT, PASSWORD_PATTERN, errorMessage } from '../../core/validation';

function passwordsMatch(group: AbstractControl): ValidationErrors | null {
  return group.get('password')?.value === group.get('confirm')?.value ? null : { mismatch: true };
}

@Component({
  selector: 'app-register',
  imports: [ReactiveFormsModule, RouterLink],
  template: `
    <section class="card narrow auth-card">
      <h1>Crea un account</h1>

      @if (error()) {
        <p class="alert error" role="alert">{{ error() }}</p>
      }

      <form [formGroup]="form" (ngSubmit)="submit()" novalidate>
        <label class="field">
          <span>Email</span>
          <input type="email" formControlName="email" autocomplete="email" data-testid="register-email" />
          @if (msg('email'); as m) { <small class="field-error">{{ m }}</small> }
        </label>

        <label class="field">
          <span>Nickname</span>
          <input type="text" formControlName="nickname" autocomplete="username" data-testid="register-nickname" />
          <small class="hint">{{ nicknameHint }}</small>
          @if (msg('nickname', nicknameHint); as m) { <small class="field-error">{{ m }}</small> }
        </label>

        <div class="row">
          <label class="field">
            <span>Nome <em>(facoltativo)</em></span>
            <input type="text" formControlName="firstName" autocomplete="given-name" />
            @if (msg('firstName'); as m) { <small class="field-error">{{ m }}</small> }
          </label>
          <label class="field">
            <span>Cognome <em>(facoltativo)</em></span>
            <input type="text" formControlName="lastName" autocomplete="family-name" />
            @if (msg('lastName'); as m) { <small class="field-error">{{ m }}</small> }
          </label>
        </div>

        <label class="field">
          <span>Password</span>
          <input type="password" formControlName="password" autocomplete="new-password"
                 data-testid="register-password" />
          <small class="hint">{{ passwordHint }}</small>
          @if (msg('password', passwordHint); as m) { <small class="field-error">{{ m }}</small> }
        </label>

        <label class="field">
          <span>Ripeti la password</span>
          <input type="password" formControlName="confirm" autocomplete="new-password"
                 data-testid="register-confirm" />
          @if (form.hasError('mismatch') && form.get('confirm')?.touched) {
            <small class="field-error">Le password non coincidono</small>
          }
        </label>

        <button type="submit" class="btn primary block" [disabled]="busy()" data-testid="register-submit">
          {{ busy() ? 'Creazione in corso...' : 'Registrati' }}
        </button>
      </form>

      <p class="muted">Hai gia' un account? <a routerLink="/login">Accedi</a></p>
    </section>
  `,
})
export class Register {
  private readonly session = inject(SessionService);
  private readonly router = inject(Router);

  protected readonly nicknameHint = NICKNAME_HINT;
  protected readonly passwordHint = PASSWORD_HINT;
  protected readonly busy = signal(false);
  protected readonly error = signal<string | null>(null);

  protected readonly form = inject(FormBuilder).nonNullable.group(
    {
      email: ['', [Validators.required, Validators.email, Validators.maxLength(254)]],
      nickname: ['', {
        validators: [Validators.required, Validators.pattern(NICKNAME_PATTERN)],
        asyncValidators: nicknameAvailableValidator(inject(HttpClient)),
      }],
      firstName: ['', Validators.maxLength(60)],
      lastName: ['', Validators.maxLength(60)],
      password: ['', [Validators.required, Validators.pattern(PASSWORD_PATTERN)]],
      confirm: ['', Validators.required],
    },
    { validators: passwordsMatch },
  );

  protected msg(name: string, hint?: string): string | null {
    return errorMessage(this.form.get(name), hint);
  }

  protected async submit(): Promise<void> {
    if (this.form.invalid) {
      this.form.markAllAsTouched();
      return;
    }
    this.busy.set(true);
    this.error.set(null);
    try {
      const { confirm: _confirm, ...data } = this.form.getRawValue();
      await this.session.register(data);
      await this.router.navigateByUrl('/');
    } catch (e) {
      const apiError = toApiError(e);
      if (apiError.code === 'EMAIL_TAKEN') {
        this.form.controls.email.setErrors({ server: apiError.message });
      } else if (apiError.code === 'NICKNAME_TAKEN') {
        this.form.controls.nickname.setErrors({ server: apiError.message });
      } else if (!applyServerErrors(this.form, apiError)) {
        this.error.set(apiError.message);
      }
    } finally {
      this.busy.set(false);
    }
  }
}
