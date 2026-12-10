import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';
import { settle } from '../../testing/settle';
import { AdminUsers } from './admin-users';

describe('AdminUsers', () => {
  it('shows the real role again when the change is refused', async () => {
    TestBed.configureTestingModule({ providers: [provideHttpClient(), provideHttpClientTesting()] });
    const http = TestBed.inject(HttpTestingController);
    const fixture = TestBed.createComponent(AdminUsers);
    fixture.detectChanges();
    http.expectOne((r) => r.url === '/api/admin/users').flush({
      items: [{ id: 5, email: 'marco@sidequest.test', nickname: 'marco.russo', role: 'USER', enabled: true, createdAt: '' }],
      page: 0, size: 20, totalItems: 1, totalPages: 1,
    });
    await settle(fixture);
    const select = (fixture.nativeElement as HTMLElement).querySelector('select')!;
    expect(select.value).toBe('USER');

    select.value = 'ADMIN';
    select.dispatchEvent(new Event('change'));
    await settle(fixture);
    http.expectOne('/api/admin/users/5/role').flush({ detail: 'Riprova' }, { status: 409, statusText: 'Conflict' });
    await settle(fixture);

    expect(select.value).toBe('USER');
    expect((fixture.nativeElement as HTMLElement).textContent).toContain('Riprova');
  });
});
