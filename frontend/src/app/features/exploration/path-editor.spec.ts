import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';
import { provideRouter } from '@angular/router';
import { PathDetail } from '../../core/exploration-models';
import { settle } from '../../testing/settle';
import { PathEditor } from './path-editor';

async function open(path: Partial<PathDetail>): Promise<HTMLElement> {
  TestBed.configureTestingModule({ providers: [provideRouter([]), provideHttpClient(), provideHttpClientTesting()] });
  const fixture = TestBed.createComponent(PathEditor);
  fixture.componentRef.setInput('id', '5');
  fixture.detectChanges();
  TestBed.inject(HttpTestingController).expectOne('/api/paths/5').flush({ id: 5, title: 'Percorso', summary: '', steps: [], ...path });
  await settle(fixture);
  return fixture.nativeElement as HTMLElement;
}

describe('PathEditor', () => {
  it('opens the form for a draft of the user', async () => {
    expect((await open({ own: true, status: 'DRAFT' })).querySelector('form')).not.toBeNull();
  });

  it.each([
    ['a path of someone else', { own: false, status: 'PUBLISHED' }],
    ['a published path', { own: true, status: 'PUBLISHED' }],
  ] as [string, Partial<PathDetail>][])('explains that %s cannot be edited', async (_case, path) => {
    const page = await open(path);
    expect(page.querySelector('form')).toBeNull();
    expect(page.textContent).toContain('solo i propri percorsi in bozza');
  });
});
