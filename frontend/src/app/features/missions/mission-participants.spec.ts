import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';
import { provideRouter } from '@angular/router';
import { settle } from '../../testing/settle';
import { MissionParticipants } from './mission-participants';

describe('MissionParticipants', () => {
  it('lists each participant with outcome and score', async () => {
    TestBed.configureTestingModule({ providers: [provideRouter([]), provideHttpClient(), provideHttpClientTesting()] });
    const fixture = TestBed.createComponent(MissionParticipants);
    fixture.componentRef.setInput('missionId', 4);
    fixture.detectChanges();
    TestBed.inject(HttpTestingController).expectOne('/api/missions/4/participations').flush([
      { id: 1, participantNickname: 'anna.romano', status: 'COMPLETED', acceptedAt: '2026-12-10T10:00:00Z',
        closedAt: '2026-12-10T11:00:00Z', score: 40, maxScore: 40 },
      { id: 2, participantNickname: 'marco.russo', status: 'EXPIRED', acceptedAt: '2026-12-11T10:00:00Z',
        closedAt: '2026-12-11T10:20:00Z', score: 0, maxScore: 40 },
      { id: 3, participantNickname: 'giulia.esposito', status: 'IN_PROGRESS', acceptedAt: '2026-12-12T10:00:00Z',
        closedAt: null, score: 0, maxScore: 40 },
    ]);
    await settle(fixture);
    const text = (fixture.nativeElement as HTMLElement).textContent!;
    expect(text).toContain('3 partecipanti · 1 completata · 1 in corso');
    expect(text).toContain('40 su 40 punti');
    expect(text).toContain('Scaduta');
    expect(text).toContain('ancora in corso');
  });
});
