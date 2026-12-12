import { TestBed } from '@angular/core/testing';
import { ConfirmDialog, ConfirmService } from './confirm-dialog';

describe('ConfirmDialog', () => {
  function setup() {
    const fixture = TestBed.createComponent(ConfirmDialog);
    fixture.detectChanges();
    return { fixture, confirm: TestBed.inject(ConfirmService), page: fixture.nativeElement as HTMLElement };
  }

  it('resolves true when the user confirms and false when they cancel', async () => {
    const { fixture, confirm, page } = setup();

    const accepted = confirm.ask('Abbandonare la missione?', { confirmLabel: 'Abbandona', danger: true });
    fixture.detectChanges();
    expect(page.textContent).toContain('Abbandonare la missione?');
    page.querySelector<HTMLButtonElement>('[data-testid="confirm-ok"]')!.click();
    expect(await accepted).toBe(true);

    const refused = confirm.ask('Archiviare?', { confirmLabel: 'Archivia' });
    fixture.detectChanges();
    page.querySelector<HTMLButtonElement>('[data-testid="confirm-cancel"]')!.click();
    expect(await refused).toBe(false);
    fixture.detectChanges();
    expect(page.querySelector('[data-testid="confirm-ok"]')).toBeNull();
  });

  it('answers no to a question left open when a new one is asked', async () => {
    const { confirm } = setup();
    const first = confirm.ask('Prima?', { confirmLabel: 'Si' });
    void confirm.ask('Seconda?', { confirmLabel: 'Si' });
    expect(await first).toBe(false);
  });
});
