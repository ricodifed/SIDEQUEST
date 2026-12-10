import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';
import { Profile } from './models';
import { NotificationService } from './notification.service';
import { SessionService } from './session.service';

class FakeEventSource {
  static readonly CLOSED = 2;
  static opened: FakeEventSource[] = [];
  readyState = 1;
  onerror: (() => void) | null = null;

  constructor() {
    FakeEventSource.opened.push(this);
  }

  addEventListener(): void {}

  close(): void {
    this.readyState = FakeEventSource.CLOSED;
  }
}

const profile = (id: number) => ({ id, nickname: 'giulia.esposito' }) as Profile;

describe('NotificationService', () => {
  let session: SessionService;

  beforeEach(() => {
    vi.stubGlobal('EventSource', FakeEventSource);
    FakeEventSource.opened = [];
    TestBed.configureTestingModule({ providers: [provideHttpClient(), provideHttpClientTesting()] });
    session = TestBed.inject(SessionService);
    session.updateProfile(profile(1));
    TestBed.inject(NotificationService);
    TestBed.tick();
  });

  afterEach(() => {
    session.clear();
    TestBed.tick();
    vi.unstubAllGlobals();
  });

  it('waits before reopening a stream refused by the server', async () => {
    const [stream] = FakeEventSource.opened;
    stream.readyState = FakeEventSource.CLOSED;
    stream.onerror!();
    TestBed.inject(HttpTestingController).expectOne('/api/auth/session').flush({ authenticated: true, user: profile(1) });
    await new Promise((resolve) => setTimeout(resolve));
    TestBed.tick();
    expect(FakeEventSource.opened).toHaveLength(1);
  });

  it('opens a new stream when the user changes', () => {
    session.updateProfile(profile(2));
    TestBed.tick();
    expect(FakeEventSource.opened).toHaveLength(2);
    expect(FakeEventSource.opened[0].readyState).toBe(FakeEventSource.CLOSED);
  });
});
