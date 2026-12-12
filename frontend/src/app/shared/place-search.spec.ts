import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';
import { settle } from '../testing/settle';
import { FoundPlace, PlaceSearch } from './place-search';

describe('PlaceSearch', () => {
  function setup(query: string) {
    TestBed.configureTestingModule({ providers: [provideHttpClient(), provideHttpClientTesting()] });
    const fixture = TestBed.createComponent(PlaceSearch);
    fixture.componentRef.setInput('query', query);
    fixture.detectChanges();
    return { fixture, http: TestBed.inject(HttpTestingController), page: fixture.nativeElement as HTMLElement };
  }

  it('does not call the server for a too short text', async () => {
    const { fixture, http, page } = setup('ab');
    await fixture.componentInstance.search();
    fixture.detectChanges();
    http.expectNone('/api/places/search?q=ab');
    expect(page.textContent).toContain('almeno 3 caratteri');
  });

  it('shows the places found and emits the chosen one', async () => {
    const { fixture, http, page } = setup('  Via Toledo, Napoli ');
    const chosen: FoundPlace[] = [];
    fixture.componentInstance.picked.subscribe((p) => chosen.push(p));

    const done = fixture.componentInstance.search();
    const place = { name: 'Via Toledo, San Ferdinando, Napoli', label: 'Via Toledo, San Ferdinando, Napoli, Italia',
      latitude: 40.84, longitude: 14.25 };
    http.expectOne('/api/places/search?q=Via%20Toledo,%20Napoli').flush([place]);
    await done;
    await settle(fixture);
    page.querySelector<HTMLButtonElement>('[data-testid="place-results"] button')!.click();
    await settle(fixture);

    expect(chosen).toEqual([place]);
    expect(page.querySelector('[data-testid="place-results"]')).toBeNull();
    expect(page.textContent).toContain('Luogo messo sulla mappa');
  });
});
