import { HttpClient } from '@angular/common/http';
import { DatePipe } from '@angular/common';
import { Component, OnInit, computed, effect, inject, signal } from '@angular/core';
import { RouterLink } from '@angular/router';
import { firstValueFrom } from 'rxjs';
import { toApiError } from '../../core/api-error';
import { count } from '../../core/count';
import { AuthorMissionSummary, STATUS_LABELS } from '../../core/mission-models';
import { notificationLink } from '../../core/notification-links';
import { AppNotification, NotificationService } from '../../core/notification.service';
import { ACTIVE_STATUSES, PARTICIPATION_LABELS, ParticipationSummary } from '../../core/participation-models';
import { SessionService } from '../../core/session.service';
import { format } from '../../shared/countdown';

/**
 * Area personale (R06): missioni create e missioni a cui si partecipa con il loro stato,
 * piu' le ultime notifiche, che si aggiornano da sole quando ne arriva una nuova.
 */
@Component({
  selector: 'app-dashboard',
  imports: [RouterLink, DatePipe],
  templateUrl: './dashboard.html',
  styleUrl: './dashboard.scss',
})
export class Dashboard implements OnInit {
  private readonly http = inject(HttpClient);
  protected readonly session = inject(SessionService);
  protected readonly notifications = inject(NotificationService);

  protected readonly count = count;
  protected readonly participationLabels = PARTICIPATION_LABELS;
  protected readonly statusLabels = STATUS_LABELS;
  protected readonly fmt = format;
  protected readonly link = notificationLink;

  protected readonly participations = signal<ParticipationSummary[]>([]);
  protected readonly missions = signal<AuthorMissionSummary[]>([]);
  protected readonly recent = signal<AppNotification[]>([]);
  protected readonly error = signal<string | null>(null);

  protected readonly active = computed(() => this.participations().filter((p) => ACTIVE_STATUSES.includes(p.status)));
  protected readonly closed = computed(() => this.participations().filter((p) => !ACTIVE_STATUSES.includes(p.status)));
  protected readonly totalScore = computed(() => this.participations().reduce((sum, p) => sum + p.score, 0));
  protected readonly completedCount = computed(() => this.participations().filter((p) => p.status === 'COMPLETED').length);

  constructor() {
    // Una notifica nuova puo' cambiare lo stato di partecipazioni e missioni: si ricarica.
    effect(() => {
      if (this.notifications.latest()) {
        void this.load();
      }
    });
  }

  ngOnInit(): void {
    void this.load();
  }

  private async load(): Promise<void> {
    try {
      const [participations, missions, notifications] = await Promise.all([
        firstValueFrom(this.http.get<ParticipationSummary[]>('/api/me/participations')),
        firstValueFrom(this.http.get<AuthorMissionSummary[]>('/api/me/missions')),
        this.notifications.list(0, 5),
      ]);
      this.participations.set(participations);
      this.missions.set(missions);
      this.recent.set(notifications.items);
      this.error.set(null);
    } catch (e) {
      this.error.set(toApiError(e).message);
    }
  }
}
