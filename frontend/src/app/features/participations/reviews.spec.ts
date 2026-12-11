import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';
import { provideRouter } from '@angular/router';
import { NotificationService } from '../../core/notification.service';
import { settle } from '../../testing/settle';
import { Reviews } from './reviews';

describe('Reviews', () => {
  it('shows a proof that arrives while the page is open', async () => {
    TestBed.configureTestingModule({ providers: [provideRouter([]), provideHttpClient(), provideHttpClientTesting()] });
    const http = TestBed.inject(HttpTestingController);
    const fixture = TestBed.createComponent(Reviews);
    fixture.detectChanges();
    http.expectOne('/api/me/reviews').flush([]);
    await settle(fixture);
    const page = fixture.nativeElement as HTMLElement;
    expect(page.textContent).toContain('Nessuna prova in attesa');

    TestBed.inject(NotificationService).latest.set({
      id: 1, type: 'PROOF_SUBMITTED', message: '', missionId: 1, participationId: 7, createdAt: '2026-12-10T10:00:00Z', read: false,
    });
    fixture.detectChanges();
    http.expectOne('/api/me/reviews').flush([{
      participationId: 7, missionId: 1, missionTitle: 'Missione', participantNickname: 'marco.russo', objectiveId: 3,
      objectiveTitle: 'Foto del golfo', points: 10, mandatory: true, proofText: 'Ecco', hasImage: false, attempts: 1,
      submittedAt: '2026-12-10T10:00:00Z',
    }]);
    await settle(fixture);
    expect(page.textContent).toContain('Foto del golfo');
  });

  it('does not reload for a notification received before the page was opened', async () => {
    TestBed.configureTestingModule({ providers: [provideRouter([]), provideHttpClient(), provideHttpClientTesting()] });
    const http = TestBed.inject(HttpTestingController);
    TestBed.inject(NotificationService).latest.set({
      id: 1, type: 'PROOF_SUBMITTED', message: '', missionId: 1, participationId: 7, createdAt: '2026-12-10T10:00:00Z', read: false,
    });
    const fixture = TestBed.createComponent(Reviews);
    fixture.detectChanges();
    http.expectOne('/api/me/reviews').flush([]);
    await settle(fixture);
    http.verify();
  });
});
