import { FormArray, FormControl, FormGroup } from '@angular/forms';
import { applyServerErrors } from './forms';

describe('applyServerErrors', () => {
  it('finds the fields inside a list too', () => {
    const form = new FormGroup({
      title: new FormControl(''),
      objectives: new FormArray([new FormGroup({ title: new FormControl('') }), new FormGroup({ title: new FormControl('') })]),
    });
    const applied = applyServerErrors(form, {
      status: 400, code: 'VALIDATION_FAILED', message: '', fieldErrors: { 'objectives[1].title': 'Campo obbligatorio' },
    });
    expect(applied).toBe(true);
    expect(form.get('objectives.1.title')?.errors).toEqual({ server: 'Campo obbligatorio' });
    expect(form.get('objectives.0.title')?.errors).toBeNull();
  });
});
