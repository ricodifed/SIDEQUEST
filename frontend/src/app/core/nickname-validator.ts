import { HttpClient } from '@angular/common/http';
import { AbstractControl, AsyncValidatorFn, ValidationErrors } from '@angular/forms';
import { Observable, catchError, first, map, of, switchMap, timer } from 'rxjs';

interface NicknameAvailability {
  nickname: string;
  valid: boolean;
  available: boolean;
}

/**
 * Verifica mentre si scrive che il nickname sia libero (GET /api/auth/nickname-availability).
 * Attende 400 ms di pausa nella digitazione prima di chiamare il server. E' solo un aiuto
 * per l'utente: il server ricontrolla l'unicita' al salvataggio e il database la garantisce.
 * Se il server non risponde non blocca il modulo.
 */
export function nicknameAvailableValidator(http: HttpClient): AsyncValidatorFn {
  return (control: AbstractControl): Observable<ValidationErrors | null> =>
    timer(400).pipe(
      switchMap(() =>
        http.get<NicknameAvailability>('/api/auth/nickname-availability', {
          params: { nickname: String(control.value ?? '').trim() },
        }),
      ),
      map((result) => (result.available ? null : { taken: true })),
      catchError(() => of(null)),
      first(),
    );
}
