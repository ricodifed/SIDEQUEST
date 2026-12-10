import { FormGroup } from '@angular/forms';
import { ApiError } from './api-error';

/**
 * Porta sui campi del form gli errori di validazione restituiti dal server
 * (campo "errors" del Problem Details). Restituisce true se almeno uno e' stato applicato.
 */
export function applyServerErrors(form: FormGroup, error: ApiError): boolean {
  let applied = false;
  for (const [field, message] of Object.entries(error.fieldErrors)) {
    // Il server scrive objectives[0].title, Angular objectives.0.title.
    const control = form.get(field.replace(/\[(\d+)\]/g, '.$1'));
    if (control) {
      control.setErrors({ ...(control.errors ?? {}), server: message });
      control.markAsTouched();
      applied = true;
    }
  }
  return applied;
}
