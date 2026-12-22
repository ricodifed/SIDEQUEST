import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';
import { provideRouter } from '@angular/router';
import { Profile } from '../../core/models';
import { NotificationService } from '../../core/notification.service';
import { ParticipationStatus, ParticipationView } from '../../core/participation-models';
import { SessionService } from '../../core/session.service';
import { ConfirmService } from '../../shared/confirm-dialog';
import { settle } from '../../testing/settle';
import { ParticipationPage } from './participation-page';

const PLAYER_ID = 2;

function view(status: ParticipationStatus): ParticipationView {
  return {
    id: 7, status, missionId: 1, missionTitle: 'Missione', missionAvailable: true, missionSummary: '', mode: 'ORDINARY', durationMinutes: null,
    participantId: PLAYER_ID, participantNickname: 'marco.russo', acceptedAt: '2026-12-10T10:00:00Z', deadline: null,
    closedAt: null, serverNow: '2026-12-10T10:00:00Z', remainingSeconds: null, score: 0, maxScore: 10,
    acceptsProofs: status === 'IN_PROGRESS',
    objectives: [{
      id: 3, position: 0, title: 'Foto', description: null, points: 10, mandatory: true, verificationType: 'REVIEW',
      progress: { status: 'PENDING_REVIEW', proofText: 'Ecco', hasImage: false, attempts: 1,
        submittedAt: '2026-12-10T10:00:00Z', reviewedAt: null, reviewNote: null },
    }],
  };
}

async function render(userId: number, status: ParticipationStatus, change: object = {}): Promise<HTMLElement> {
  TestBed.configureTestingModule({
    providers: [provideRouter([]), provideHttpClient(), provideHttpClientTesting()],
  });
  TestBed.inject(SessionService).updateProfile({ id: userId } as Profile);
  const fixture = TestBed.createComponent(ParticipationPage);
  fixture.componentRef.setInput('id', '7');
  fixture.detectChanges();
  TestBed.inject(HttpTestingController).expectOne('/api/participations/7').flush({ ...view(status), ...change });
  await settle(fixture);
  return fixture.nativeElement as HTMLElement;
}

describe('ParticipationPage', () => {
  it('tells the participant that they abandoned the mission', async () => {
    expect((await render(PLAYER_ID, 'ABANDONED')).textContent).toContain('Hai abbandonato questa missione');
  });

  it('tells the author who abandoned the mission, without review buttons', async () => {
    const page = await render(1, 'ABANDONED');
    expect(page.textContent).toContain('marco.russo ha abbandonato questa missione');
    expect(page.querySelector('[data-testid="approve"]')).toBeNull();
  });

  it('links the mission only while it is in the catalogue', async () => {
    expect((await render(PLAYER_ID, 'COMPLETED')).querySelector('h1 a')?.getAttribute('href')).toBe('/missions/1');
    TestBed.resetTestingModule();
    const archived = await render(PLAYER_ID, 'COMPLETED', { missionAvailable: false });
    expect(archived.querySelector('h1')?.textContent).toContain('Missione');
    expect(archived.querySelector('h1 a')).toBeNull();
  });

  it('ignores a reading that started before an action and arrives after it', async () => {
    const page = await render(PLAYER_ID, 'IN_PROGRESS');
    vi.spyOn(TestBed.inject(ConfirmService), 'ask').mockResolvedValue(true);
    const http = TestBed.inject(HttpTestingController);
    // Una notifica fa rileggere la pagina; intanto il partecipante abbandona.
    TestBed.inject(NotificationService).latest.set({ id: 1, type: 'PROOF_VERIFIED', message: '', missionId: 1,
      participationId: 7, createdAt: '2026-12-10T10:00:00Z', read: false });
    TestBed.tick();
    const reading = http.expectOne('/api/participations/7');
    page.querySelector<HTMLButtonElement>('[data-testid="abandon"]')!.click();
    await new Promise((resolve) => setTimeout(resolve));
    http.expectOne('/api/participations/7/abandon').flush(view('ABANDONED'));
    await new Promise((resolve) => setTimeout(resolve));
    reading.flush(view('IN_PROGRESS'));
    await new Promise((resolve) => setTimeout(resolve));
    TestBed.tick();
    expect(page.textContent).toContain('Hai abbandonato questa missione');
  });

  it('lets the author review a proof while the participation is open', async () => {
    expect((await render(1, 'IN_PROGRESS')).querySelector('[data-testid="approve"]')).not.toBeNull();
  });
});
