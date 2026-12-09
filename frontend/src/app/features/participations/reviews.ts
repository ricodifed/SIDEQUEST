import { HttpClient } from '@angular/common/http';
import { DatePipe } from '@angular/common';
import { Component, OnInit, inject, signal } from '@angular/core';
import { RouterLink } from '@angular/router';
import { firstValueFrom } from 'rxjs';
import { toApiError } from '../../core/api-error';
import { proofImageUrl } from '../../core/participation-models';
import { ReviewActions } from '../../shared/review-actions';

interface PendingReview {
  participationId: number;
  missionId: number;
  missionTitle: string;
  participantNickname: string;
  objectiveId: number;
  objectiveTitle: string;
  points: number;
  mandatory: boolean;
  proofText: string | null;
  hasImage: boolean;
  attempts: number;
  submittedAt: string;
}

@Component({
  selector: 'app-reviews',
  imports: [RouterLink, DatePipe, ReviewActions],
  template: `
    <span class="eyebrow">Sportello del timbro</span>
    <h1>Prove da revisionare</h1>
    <p class="muted">Le prove inviate per gli obiettivi "approvati dall'autore" delle tue missioni.</p>
    @if (error()) { <p class="alert error" role="alert">{{ error() }}</p> }
    @if (items(); as list) {
      <ul class="list" data-testid="review-list">
        @for (r of list; track r.participationId + '-' + r.objectiveId) {
          <li class="card">
            <div class="muted small">
              <a [routerLink]="['/participations', r.participationId]">{{ r.missionTitle }}</a>
              &middot; {{ r.participantNickname }} &middot; {{ r.submittedAt | date: 'dd/MM HH:mm' }}
              @if (r.attempts > 1) { &middot; tentativo {{ r.attempts }} }
            </div>
            <h2>{{ r.objectiveTitle }} <span class="muted small">({{ r.points }} punti{{ r.mandatory ? ', obbligatorio' : '' }})</span></h2>
            @if (r.proofText) { <p class="proof-text">{{ r.proofText }}</p> }
            @if (r.hasImage) {
              <img class="proof-image" [src]="imageUrl(r.participationId, r.objectiveId, r.attempts)"
                   [alt]="'Prova di ' + r.participantNickname" loading="lazy" />
            }
            <app-review-actions [participationId]="r.participationId" [objectiveId]="r.objectiveId" (decided)="load()" />
          </li>
        } @empty {
          <li class="card empty">
            <p>Nessuna prova in attesa.</p>
            <a class="btn small" routerLink="/my/missions">Vai alle tue missioni</a>
          </li>
        }
      </ul>
    }
  `,
  styles: `
    .list { list-style: none; padding: 0; display: grid; gap: 0.75rem; }
    h2 { font-size: 1.25rem; margin: 0.4rem 0 0.6rem; }
    .small { font-size: 0.875rem; }
    .proof-text { white-space: pre-wrap; background: var(--sq-surface-sunk); padding: 0.5rem 0.75rem; border-radius: 6px;
      border: 1px solid var(--sq-line); }
    .proof-image { max-width: 100%; max-height: 320px; display: block; padding: 6px 6px 18px; background: #fff;
      box-shadow: var(--sq-shadow); border-radius: 10px; }
  `,
})
export class Reviews implements OnInit {
  private readonly http = inject(HttpClient);
  protected readonly imageUrl = proofImageUrl;
  protected readonly items = signal<PendingReview[] | null>(null);
  protected readonly error = signal<string | null>(null);

  ngOnInit(): void {
    void this.load();
  }

  protected async load(): Promise<void> {
    try {
      this.items.set(await firstValueFrom(this.http.get<PendingReview[]>('/api/me/reviews')));
    } catch (e) {
      this.error.set(toApiError(e).message);
    }
  }
}
