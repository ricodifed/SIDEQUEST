import { AbstractControl, ValidationErrors } from '@angular/forms';

/**
 * Regole di validazione condivise con il backend (UserDtos.java): il client controlla
 * per dare feedback immediato, il server ricontrolla sempre.
 */
export const NICKNAME_PATTERN = /^[A-Za-z0-9_.-]{3,30}$/;
export const NICKNAME_HINT = '3-30 caratteri: lettere, numeri, punto, trattino o underscore';
export const PASSWORD_PATTERN = /^(?=.*[A-Za-z])(?=.*\d).{8,72}$/;
export const INTEGER_PATTERN = /^-?\d+$/;
export const INTEGER_HINT = 'Serve un numero intero';
export const PASSWORD_HINT = '8-72 caratteri, con almeno una lettera e una cifra';

/** Messaggio in italiano per il primo errore di un controllo, oppure null. */
export function errorMessage(control: AbstractControl | null, patternHint?: string): string | null {
  if (!control || !control.errors) {
    return null;
  }
  // Gli errori del client compaiono dopo che l'utente ha toccato il campo; quelli del server subito.
  if (!control.errors['server'] && !(control.touched || control.dirty)) {
    return null;
  }
  return describe(control.errors, patternHint);
}

function describe(errors: ValidationErrors, patternHint?: string): string {
  if (errors['required']) return 'Campo obbligatorio';
  if (errors['email']) return 'Email non valida';
  if (errors['minlength']) return `Almeno ${errors['minlength'].requiredLength} caratteri`;
  if (errors['maxlength']) return `Al massimo ${errors['maxlength'].requiredLength} caratteri`;
  if (errors['min']) return `Almeno ${errors['min'].min}`;
  if (errors['max']) return `Al massimo ${errors['max'].max}`;
  if (errors['pattern']) return patternHint ?? 'Formato non valido';
  if (errors['taken']) return "Questo nickname e' gia' in uso";
  if (errors['server']) return errors['server'];
  return 'Valore non valido';
}
