import { HttpClient } from '@angular/common/http';
import { Component, OnInit, inject, signal } from '@angular/core';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { firstValueFrom } from 'rxjs';
import { toApiError } from '../../core/api-error';
import { applyServerErrors } from '../../core/forms';
import { Profile as ProfileModel, ROLE_LABELS } from '../../core/models';
import { nicknameAvailableValidator } from '../../core/nickname-validator';
import { SessionService } from '../../core/session.service';
import { NICKNAME_HINT, NICKNAME_PATTERN, errorMessage } from '../../core/validation';

/**
 * Profilo (R01): nickname e dati personali modificabili. Il nickname e' unico: lo si verifica
 * mentre si scrive e il server lo ricontrolla al salvataggio. L'email identifica l'account e non
 * si modifica.
 */
@Component({
  selector: 'app-profile',
  imports: [ReactiveFormsModule],
  template: `
    <h1>Il mio profilo</h1>

    @if (profile(); as p) {
      <p class="muted" data-testid="profile-account">{{ p.email }} &middot; {{ roleLabels[p.role] }}</p>
    }

    <section class="card narrow-card">
      <h2>Dati personali</h2>
      @if (message(); as m) {
        <p class="alert" [class.success]="m.ok" [class.error]="!m.ok" role="status">{{ m.text }}</p>
      }
      <form [formGroup]="form" (ngSubmit)="save()" novalidate>
        <label class="field">
          <span>Nickname</span>
          <input type="text" formControlName="nickname" autocomplete="username" data-testid="profile-nickname" />
          <small class="hint">{{ nicknameHint }}</small>
          @if (form.controls.nickname.pending) {
            <small class="hint" aria-live="polite">Verifica del nickname...</small>
          }
          @if (msg('nickname', nicknameHint); as m) { <small class="field-error">{{ m }}</small> }
        </label>
        <div class="row">
          <label class="field">
            <span>Nome</span>
            <input type="text" formControlName="firstName" autocomplete="given-name" maxlength="60" />
            @if (msg('firstName'); as m) { <small class="field-error">{{ m }}</small> }
          </label>
          <label class="field">
            <span>Cognome</span>
            <input type="text" formControlName="lastName" autocomplete="family-name" maxlength="60" />
            @if (msg('lastName'); as m) { <small class="field-error">{{ m }}</small> }
          </label>
        </div>
        <label class="field">
          <span>Presentazione</span>
          <textarea formControlName="bio" rows="4" maxlength="500" data-testid="profile-bio"></textarea>
          @if (msg('bio'); as m) { <small class="field-error">{{ m }}</small> }
        </label>
        <button type="submit" class="btn primary" [disabled]="busy() || form.pending" data-testid="profile-save">Salva</button>
      </form>
    </section>
  `,
  styles: `.narrow-card { max-width: 44rem; }`,
})
export class Profile implements OnInit {
  private readonly http = inject(HttpClient);
  private readonly session = inject(SessionService);

  protected readonly nicknameHint = NICKNAME_HINT;
  protected readonly roleLabels = ROLE_LABELS;
  protected readonly profile = signal<ProfileModel | null>(null);
  protected readonly busy = signal(false);
  protected readonly message = signal<{ ok: boolean; text: string } | null>(null);

  protected readonly form = inject(FormBuilder).nonNullable.group({
    nickname: ['', {
      validators: [Validators.required, Validators.pattern(NICKNAME_PATTERN)],
      asyncValidators: nicknameAvailableValidator(this.http),
    }],
    firstName: ['', Validators.maxLength(60)],
    lastName: ['', Validators.maxLength(60)],
    bio: ['', Validators.maxLength(500)],
  });

  async ngOnInit(): Promise<void> {
    try {
      this.fill(await firstValueFrom(this.http.get<ProfileModel>('/api/users/me')));
    } catch (e) {
      this.message.set({ ok: false, text: toApiError(e).message });
    }
  }

  protected msg(name: string, hint?: string): string | null {
    return errorMessage(this.form.get(name), hint);
  }

  protected async save(): Promise<void> {
    if (this.form.invalid) {
      this.form.markAllAsTouched();
      return;
    }
    this.busy.set(true);
    this.message.set(null);
    try {
      const updated = await firstValueFrom(this.http.put<ProfileModel>('/api/users/me', this.form.getRawValue()));
      this.fill(updated);
      this.session.updateProfile(updated);
      this.message.set({ ok: true, text: 'Profilo aggiornato' });
    } catch (e) {
      const apiError = toApiError(e);
      if (apiError.code === 'NICKNAME_TAKEN') {
        this.form.controls.nickname.setErrors({ server: apiError.message });
      } else if (!applyServerErrors(this.form, apiError)) {
        this.message.set({ ok: false, text: apiError.message });
      }
    } finally {
      this.busy.set(false);
    }
  }

  private fill(profile: ProfileModel): void {
    this.profile.set(profile);
    this.form.reset({
      nickname: profile.nickname,
      firstName: profile.firstName ?? '',
      lastName: profile.lastName ?? '',
      bio: profile.bio ?? '',
    });
  }
}
