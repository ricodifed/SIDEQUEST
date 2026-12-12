import { provideHttpClient } from '@angular/common/http';
import { provideHttpClientTesting } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';
import { provideRouter } from '@angular/router';
import { Profile } from './core/models';
import { SessionService } from './core/session.service';
import { App } from './app';

describe('App', () => {
  beforeEach(async () => {
    await TestBed.configureTestingModule({
      imports: [App],
      providers: [provideRouter([]), provideHttpClient(), provideHttpClientTesting()],
    }).compileComponents();
  });

  it('shows login and register links to anonymous users', async () => {
    const fixture = TestBed.createComponent(App);
    await fixture.whenStable();
    const el = fixture.nativeElement as HTMLElement;
    expect(el.querySelector('.brand')?.textContent).toContain('SideQuest');
    expect(el.querySelector('[data-testid="nav-login"]')).not.toBeNull();
    expect(el.querySelector('[data-testid="nav-logout"]')).toBeNull();
  });

  it('offers mission creation and opens the account menu on click, closing it on an outside click', async () => {
    TestBed.inject(SessionService).updateProfile({ id: 1, nickname: 'giulia.esposito', role: 'USER' } as Profile);
    const fixture = TestBed.createComponent(App);
    await fixture.whenStable();
    const el = fixture.nativeElement as HTMLElement;
    expect(el.querySelector('[data-testid="nav-create"]')?.getAttribute('href')).toBe('/missions/new');
    expect(el.querySelector('[data-testid="nav-logout"]')).toBeNull();

    const toggle = el.querySelector<HTMLButtonElement>('[data-testid="nav-account"]')!;
    toggle.click();
    await fixture.whenStable();
    expect(toggle.getAttribute('aria-expanded')).toBe('true');
    expect(el.querySelector('[data-testid="nav-logout"]')).not.toBeNull();

    document.body.click();
    await fixture.whenStable();
    expect(el.querySelector('[data-testid="nav-logout"]')).toBeNull();
  });
});
