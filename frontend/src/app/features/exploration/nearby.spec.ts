import { geolocationErrorMessage } from './nearby';

describe('geolocationErrorMessage', () => {
  it.each([
    [1, 'negato'],
    [2, 'non disponibile'],
    [3, 'in tempo'],
    ['unsupported' as const, 'non supporta'],
  ])('code %s explains the problem and offers the manual alternative', (code, text) => {
    const message = geolocationErrorMessage(code);
    expect(message).toContain(text);
    expect(message).toContain('clic sulla mappa');
  });
});
