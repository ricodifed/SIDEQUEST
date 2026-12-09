import { HttpClient } from '@angular/common/http';
import { Component, DestroyRef, inject, input, output, signal, ElementRef, viewChild } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { firstValueFrom } from 'rxjs';
import { toApiError } from '../core/api-error';
import { ParticipantObjective, ParticipationView } from '../core/participation-models';

/** Stessi limiti del backend (ImageStorage / ImageType). */
export const MAX_IMAGE_BYTES = 5 * 1024 * 1024;
export const ACCEPTED_IMAGE_TYPES = ['image/png', 'image/jpeg', 'image/webp'];

/** Controllo lato client del file scelto; il server lo ricontrolla leggendone il contenuto. */
export function validateImage(file: File | null): string | null {
  if (!file) return null;
  if (!ACCEPTED_IMAGE_TYPES.includes(file.type)) return 'Sono accettate solo immagini PNG, JPEG o WebP.';
  if (file.size > MAX_IMAGE_BYTES) return 'L\'immagine supera 5 MB.';
  return null;
}

@Component({
  selector: 'app-proof-form',
  imports: [FormsModule],
  template: `
    <form class="proof" (ngSubmit)="submit()" novalidate>
      <label class="field">
        <span>{{ objective().verificationType === 'AUTO' ? 'La tua risposta' : 'Descrivi la prova' }}
          @if (objective().verificationType === 'REVIEW') { <em>(facoltativo se alleghi una foto)</em> }</span>
        <textarea name="text" [(ngModel)]="text" rows="2" maxlength="1000"
                  [attr.data-testid]="'proof-text-' + objective().position"></textarea>
      </label>

      @if (objective().verificationType === 'REVIEW') {
        <label class="field">
          <span>Foto <em>(PNG, JPEG o WebP, max 5 MB)</em></span>
          <input #fileInput type="file" accept="image/png,image/jpeg,image/webp" (change)="pick($event)"
                 [attr.data-testid]="'proof-image-' + objective().position" />
        </label>
        @if (preview()) {
          <img class="preview" [src]="preview()" alt="Anteprima della foto scelta" />
        }
      }

      @if (error()) { <p class="field-error" role="alert">{{ error() }}</p> }

      <button type="submit" class="btn primary small" [disabled]="busy()"
              [attr.data-testid]="'proof-submit-' + objective().position">
        {{ busy() ? 'Invio...' : 'Invia prova' }}
      </button>
    </form>
  `,
  styles: `
    .proof { margin-top: 0.6rem; padding: 0.9rem 1rem; border: 1.5px dashed var(--sq-line-strong); border-radius: 8px;
      background: var(--sq-surface-sunk); }
    .proof .field { margin-bottom: 0.75rem; }
    .preview { max-width: 100%; max-height: 220px; display: block; margin-bottom: 0.75rem; padding: 5px 5px 14px;
      background: #fff; box-shadow: var(--sq-shadow); border-radius: 10px; }
  `,
})
export class ProofForm {
  private readonly http = inject(HttpClient);

  readonly participationId = input.required<number>();
  readonly objective = input.required<ParticipantObjective>();
  readonly submitted = output<ParticipationView>();

  private readonly fileInput = viewChild<ElementRef<HTMLInputElement>>('fileInput');

  protected text = '';
  private file: File | null = null;
  protected readonly preview = signal<string | null>(null);
  protected readonly error = signal<string | null>(null);
  protected readonly busy = signal(false);

  constructor() {
    inject(DestroyRef).onDestroy(() => this.revokePreview());
  }

  protected pick(event: Event): void {
    const file = (event.target as HTMLInputElement).files?.[0] ?? null;
    this.revokePreview();
    this.error.set(validateImage(file));
    this.file = this.error() ? null : file;
    if (this.file) {
      this.preview.set(URL.createObjectURL(this.file));
    }
  }

  protected async submit(): Promise<void> {
    const text = this.text.trim();
    if (this.objective().verificationType === 'AUTO' && !text) {
      this.error.set('Scrivi la risposta.');
      return;
    }
    if (!text && !this.file) {
      this.error.set('Scrivi una descrizione o allega una foto.');
      return;
    }
    const body = new FormData();
    if (text) body.append('text', text);
    if (this.file) body.append('image', this.file);

    this.busy.set(true);
    this.error.set(null);
    try {
      const view = await firstValueFrom(this.http.post<ParticipationView>(
        `/api/participations/${this.participationId()}/objectives/${this.objective().id}/proof`, body));
      this.text = '';
      this.file = null;
      this.revokePreview();
      const input = this.fileInput();
      if (input) input.nativeElement.value = '';
      this.submitted.emit(view);
    } catch (e) {
      this.error.set(toApiError(e).message);
    } finally {
      this.busy.set(false);
    }
  }

  private revokePreview(): void {
    const url = this.preview();
    if (url) URL.revokeObjectURL(url);
    this.preview.set(null);
  }
}
