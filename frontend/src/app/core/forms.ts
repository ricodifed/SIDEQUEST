import { FormGroup } from '@angular/forms';
import { ApiError } from './api-error';

/**
 * Porta sui campi del form gli errori di validazione restituiti dal server
 * (campo "errors" del Problem Details). Restituisce true se almeno uno e' stato applicato.
 */
export function applyServerErrors(form: FormGroup, error: ApiError): boolean {
  let applied = false;
  for (const [field, message] of Object.entries(error.fieldErrors)) {
    const control = form.get(field);
    if (control) {
      control.setErrors({ ...(control.errors ?? {}), server: message });
      control.markAsTouched();
      applied = true;
    }
  }
  return applied;
}
