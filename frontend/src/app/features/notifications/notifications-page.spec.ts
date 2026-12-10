import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';
import { provideRouter } from '@angular/router';
import { AppNotification } from '../../core/notification.service';
import { settle } from '../../testing/settle';
import { NotificationsPage } from './notifications-page';

function notification(id: number): AppNotification {
  return { id, type: 'MISSION_ACCEPTED', message: `Notifica ${id}`, missionId: 1, participationId: 1,
    createdAt: '2026-12-10T10:00:00Z', read: false };
}

describe('NotificationsPage', () => {
  it('does not repeat a notification that slipped to the next page', async () => {
    TestBed.configureTestingModule({
      providers: [provideRouter([]), provideHttpClient(), provideHttpClientTesting()],
    });
    const http = TestBed.inject(HttpTestingController);
    const fixture = TestBed.createComponent(NotificationsPage);
    const respond = async (page: number, ids: number[]) => {
      fixture.detectChanges();
      http.expectOne((r) => r.url === '/api/notifications' && r.params.get('page') === String(page))
        .flush({ items: ids.map(notification), page, size: 2, totalItems: 4, totalPages: 2 });
      await settle(fixture);
    };
    await respond(0, [4, 3]);
    const buttons = [...(fixture.nativeElement as HTMLElement).querySelectorAll('button')];
    buttons.find((b) => b.textContent?.includes('Carica altre'))!.click();
    // Nel frattempo ne e' arrivata una nuova: la 3 e' scivolata in seconda pagina.
    await respond(1, [3, 2]);

    const items = [...(fixture.nativeElement as HTMLElement).querySelectorAll('.item .open > span:first-child')];
    expect(items.map((i) => i.textContent)).toEqual(['Notifica 4', 'Notifica 3', 'Notifica 2']);
  });
});
