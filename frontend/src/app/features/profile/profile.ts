import { HttpClient } from '@angular/common/http';
import { Component, OnInit, inject, signal } from '@angular/core';
import { FormBuilder, FormGroup, ReactiveFormsModule, Validators } from '@angular/forms';
import { firstValueFrom } from 'rxjs';
import { toApiError } from '../../core/api-error';
import { applyServerErrors } from '../../core/forms';
import { Profile as ProfileModel } from '../../core/models';
import { SessionService } from '../../core/session.service';
import { NICKNAME_HINT, NICKNAME_PATTERN, PASSWORD_HINT, PASSWORD_PATTERN, errorMessage } from '../../core/validation';

@Component({
  selector: 'app-profile',
  imports: [ReactiveFormsModule],
  template: `
    <span class="eyebrow">Passaporto</span>
    <h1>Il mio profilo</h1>

    @if (profile(); as p) {
      <p class="muted">{{ p.email }} &middot; ruolo <strong>{{ p.role }}</strong></p>
    }

    <div class="grid-2">
      <section class="card">
        <h2>Dati personali</h2>
        @if (profileMessage(); as m) {
          <p class="alert" [class.success]="m.ok" [class.error]="!m.ok" role="status">{{ m.text }}</p>
        }
        <form [formGroup]="profileForm" (ngSubmit)="saveProfile()" novalidate>
          <label class="field">
            <span>Nickname</span>
            <input type="text" formControlName="nickname" data-testid="profile-nickname" />
            @if (msg(profileForm, 'nickname', nicknameHint); as m) { <small class="field-error">{{ m }}</small> }
          </label>
          <div class="row">
            <label class="field">
              <span>Nome</span>
              <input type="text" formControlName="firstName" autocomplete="given-name" />
            </label>
            <label class="field">
              <span>Cognome</span>
              <input type="text" formControlName="lastName" autocomplete="family-name" />
            </label>
          </div>
          <label class="field">
            <span>Presentazione</span>
            <textarea formControlName="bio" rows="4" maxlength="500" data-testid="profile-bio"></textarea>
            @if (msg(profileForm, 'bio'); as m) { <small class="field-error">{{ m }}</small> }
          </label>
          <button type="submit" class="btn primary" [disabled]="busy()" data-testid="profile-save">Salva</button>
        </form>
      </section>

      <section class="card">
        <h2>Cambia password</h2>
        @if (passwordMessage(); as m) {
          <p class="alert" [class.success]="m.ok" [class.error]="!m.ok" role="status">{{ m.text }}</p>
        }
        <form [formGroup]="passwordForm" (ngSubmit)="changePassword()" novalidate>
          <label class="field">
            <span>Password attuale</span>
            <input type="password" formControlName="currentPassword" autocomplete="current-password" />
            @if (msg(passwordForm, 'currentPassword'); as m) { <small class="field-error">{{ m }}</small> }
          </label>
          <label class="field">
            <span>Nuova password</span>
            <input type="password" formControlName="newPassword" autocomplete="new-password" />
            <small class="hint">{{ passwordHint }}</small>
            @if (msg(passwordForm, 'newPassword', passwordHint); as m) { <small class="field-error">{{ m }}</small> }
          </label>
          <button type="submit" class="btn" [disabled]="busy()">Aggiorna password</button>
        </form>
      </section>
    </div>
  `,
})
export class Profile implements OnInit {
  private readonly http = inject(HttpClient);
  private readonly session = inject(SessionService);
  private readonly fb = inject(FormBuilder).nonNullable;

  protected readonly nicknameHint = NICKNAME_HINT;
  protected readonly passwordHint = PASSWORD_HINT;
  protected readonly profile = signal<ProfileModel | null>(null);
  protected readonly busy = signal(false);
  protected readonly profileMessage = signal<{ ok: boolean; text: string } | null>(null);
  protected readonly passwordMessage = signal<{ ok: boolean; text: string } | null>(null);

  protected readonly profileForm = this.fb.group({
    nickname: ['', [Validators.required, Validators.pattern(NICKNAME_PATTERN)]],
    firstName: ['', Validators.maxLength(60)],
    lastName: ['', Validators.maxLength(60)],
    bio: ['', Validators.maxLength(500)],
  });

  protected readonly passwordForm = this.fb.group({
    currentPassword: ['', Validators.required],
    newPassword: ['', [Validators.required, Validators.pattern(PASSWORD_PATTERN)]],
  });

  async ngOnInit(): Promise<void> {
    try {
      this.fill(await firstValueFrom(this.http.get<ProfileModel>('/api/users/me')));
    } catch (e) {
      this.profileMessage.set({ ok: false, text: toApiError(e).message });
    }
  }

  protected msg(form: FormGroup, name: string, hint?: string): string | null {
    return errorMessage(form.get(name), hint);
  }

  protected async saveProfile(): Promise<void> {
    if (this.profileForm.invalid) {
      this.profileForm.markAllAsTouched();
      return;
    }
    await this.run(this.profileMessage, async () => {
      const updated = await firstValueFrom(this.http.put<ProfileModel>('/api/users/me', this.profileForm.getRawValue()));
      this.fill(updated);
      this.session.updateProfile(updated);
      return 'Profilo aggiornato';
    }, this.profileForm);
  }

  protected async changePassword(): Promise<void> {
    if (this.passwordForm.invalid) {
      this.passwordForm.markAllAsTouched();
      return;
    }
    await this.run(this.passwordMessage, async () => {
      await firstValueFrom(this.http.put<void>('/api/users/me/password', this.passwordForm.getRawValue()));
      this.passwordForm.reset();
      return 'Password aggiornata';
    }, this.passwordForm);
  }

  private async run(
    target: typeof this.profileMessage,
    action: () => Promise<string>,
    form: FormGroup,
  ): Promise<void> {
    this.busy.set(true);
    target.set(null);
    try {
      target.set({ ok: true, text: await action() });
    } catch (e) {
      const apiError = toApiError(e);
      if (apiError.code === 'NICKNAME_TAKEN') {
        this.profileForm.controls.nickname.setErrors({ server: apiError.message });
      } else if (apiError.code === 'WRONG_PASSWORD') {
        this.passwordForm.controls.currentPassword.setErrors({ server: apiError.message });
      } else if (!applyServerErrors(form, apiError)) {
        target.set({ ok: false, text: apiError.message });
      }
    } finally {
      this.busy.set(false);
    }
  }

  private fill(profile: ProfileModel): void {
    this.profile.set(profile);
    this.profileForm.reset({
      nickname: profile.nickname,
      firstName: profile.firstName ?? '',
      lastName: profile.lastName ?? '',
      bio: profile.bio ?? '',
    });
  }
}
