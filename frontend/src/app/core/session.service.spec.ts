import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';
import { Profile } from './models';
import { SessionService } from './session.service';

const GIULIA = { id: 1, nickname: 'giulia.esposito', role: 'USER' } as Profile;

describe('SessionService', () => {
  let session: SessionService;
  let http: HttpTestingController;

  beforeEach(() => {
    TestBed.configureTestingModule({ providers: [provideHttpClient(), provideHttpClientTesting()] });
    session = TestBed.inject(SessionService);
    http = TestBed.inject(HttpTestingController);
    session.updateProfile(GIULIA);
  });

  it('keeps the user when the server is temporarily unreachable', async () => {
    const loading = session.load();
    http.expectOne('/api/auth/session').flush('Bad gateway', { status: 502, statusText: 'Bad Gateway' });
    await loading;
    expect(session.user()).toEqual(GIULIA);
  });

  it('becomes anonymous when the server says the session is over', async () => {
    const loading = session.load();
    http.expectOne('/api/auth/session').flush({ authenticated: false, user: null });
    await loading;
    expect(session.user()).toBeNull();
  });

  it.each([
    ['another user', { authenticated: true, user: { id: 2 } }, true],
    ['the same user', { authenticated: true, user: { id: 1 } }, false],
    ['nobody', { authenticated: false, user: null }, false],
  ])('checks who is logged in from another tab: %s', async (_case, response, expected) => {
    const checking = session.isSomeoneElse();
    http.expectOne('/api/auth/session').flush(response);
    expect(await checking).toBe(expected);
    expect(session.user()).toEqual(GIULIA);
  });

  it('does not pretend to be logged out if the logout request fails', async () => {
    const leaving = session.logout();
    http.expectOne('/api/auth/logout').error(new ProgressEvent('error'));
    await expect(leaving).rejects.toBeTruthy();
    expect(session.user()).toEqual(GIULIA);
  });
});
