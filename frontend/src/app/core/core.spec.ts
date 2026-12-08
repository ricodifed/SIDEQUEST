import { HttpErrorResponse } from '@angular/common/http';
import { safeReturnUrl } from '../features/auth/login';
import { toApiError } from './api-error';

describe('toApiError', () => {
  it('maps a network failure to a readable message', () => {
    const error = toApiError(new HttpErrorResponse({ status: 0 }));
    expect(error.code).toBe('NETWORK_ERROR');
    expect(error.message).toContain('server');
  });

  it('reads code, detail and field errors from Problem Details', () => {
    const error = toApiError(
      new HttpErrorResponse({
        status: 400,
        error: { status: 400, code: 'VALIDATION_FAILED', detail: 'Campi non validi', errors: { email: 'Email non valida' } },
      }),
    );
    expect(error.code).toBe('VALIDATION_FAILED');
    expect(error.message).toBe('Campi non validi');
    expect(error.fieldErrors['email']).toBe('Email non valida');
  });

  it('falls back to a message by status when the body is not JSON', () => {
    expect(toApiError(new HttpErrorResponse({ status: 503, error: 'Bad gateway' })).message).toContain('server');
  });
});

describe('safeReturnUrl', () => {
  it.each([
    ['/profile', '/profile'],
    [undefined, '/'],
    ['https://evil.example', '/'],
    ['//evil.example', '/'],
  ])('%s -> %s', (input, expected) => {
    expect(safeReturnUrl(input)).toBe(expected);
  });
});
