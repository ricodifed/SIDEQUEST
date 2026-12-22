import { provideHttpClient } from '@angular/common/http';
import { provideHttpClientTesting } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';
import { provideRouter } from '@angular/router';
import { settle } from '../../testing/settle';
import { Explore } from './explore';

describe('Explore', () => {
  // jsdom non ha ResizeObserver, usato dalla mappa.
  beforeEach(() => vi.stubGlobal('ResizeObserver', class { observe() {} disconnect() {} }));
  afterEach(() => vi.unstubAllGlobals());

  it('clears a text that was typed but never searched', async () => {
    TestBed.configureTestingModule({ providers: [provideRouter([]), provideHttpClient(), provideHttpClientTesting()] });
    const fixture = TestBed.createComponent(Explore);
    await settle(fixture);
    const page = fixture.nativeElement as HTMLElement;
    const search = page.querySelector<HTMLInputElement>('[data-testid="explore-search"]')!;
    search.value = 'castello';
    search.dispatchEvent(new Event('input'));
    await settle(fixture);

    page.querySelector<HTMLButtonElement>('button.link-reset')!.click();
    await settle(fixture);

    expect(search.value).toBe('');
  });
});
