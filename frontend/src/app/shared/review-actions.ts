import { HttpClient } from '@angular/common/http';
import { Component, inject, input, output, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { firstValueFrom } from 'rxjs';
import { toApiError } from '../core/api-error';
import { ParticipationView } from '../core/participation-models';

/** Approva / rifiuta una prova in revisione (solo per l'autore della missione). */
@Component({
  selector: 'app-review-actions',
  imports: [FormsModule],
  template: `
    <div class="review">
      <label class="field">
        <span>Nota per il partecipante <em>(facoltativa)</em></span>
        <input type="text" [(ngModel)]="note" name="note" maxlength="500" />
      </label>
      <div class="buttons">
        <button type="button" class="btn small primary" (click)="decide(true)" [disabled]="busy()" data-testid="approve">Approva</button>
        <button type="button" class="btn small danger" (click)="decide(false)" [disabled]="busy()" data-testid="reject">Rifiuta</button>
      </div>
      @if (error()) { <p class="field-error" role="alert">{{ error() }}</p> }
    </div>
  `,
  styles: `
    .review { margin-top: 0.5rem; }
    .buttons { display: flex; gap: 0.5rem; }
  `,
})
export class ReviewActions {
  private readonly http = inject(HttpClient);

  readonly participationId = input.required<number>();
  readonly objectiveId = input.required<number>();
  readonly decided = output<ParticipationView>();

  protected note = '';
  protected readonly busy = signal(false);
  protected readonly error = signal<string | null>(null);

  protected async decide(approved: boolean): Promise<void> {
    this.busy.set(true);
    this.error.set(null);
    try {
      const view = await firstValueFrom(this.http.post<ParticipationView>(
        `/api/participations/${this.participationId()}/objectives/${this.objectiveId()}/review`,
        { approved, note: this.note.trim() || null }));
      this.decided.emit(view);
    } catch (e) {
      this.error.set(toApiError(e).message);
    } finally {
      this.busy.set(false);
    }
  }
}
