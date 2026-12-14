import { HttpClient } from '@angular/common/http';
import { Component, OnInit, computed, inject, input, signal, viewChild } from '@angular/core';
import { toSignal } from '@angular/core/rxjs-interop';
import {
  AbstractControl,
  FormArray,
  FormBuilder,
  FormGroup,
  ReactiveFormsModule,
  ValidationErrors,
  Validators,
} from '@angular/forms';
import { Router, RouterLink } from '@angular/router';
import { firstValueFrom } from 'rxjs';
import { toApiError } from '../../core/api-error';
import { count } from '../../core/count';
import { applyServerErrors } from '../../core/forms';
import {
  AuthorMission,
  CATEGORIES,
  CATEGORY_LABELS,
  GeoLocation,
  MISSION_LIMITS,
  MissionCategory,
  MissionInput,
  MissionMode,
  ObjectiveInput,
  STATUS_LABELS,
  VerificationType,
} from '../../core/mission-models';
import { INTEGER_HINT, INTEGER_PATTERN, errorMessage } from '../../core/validation';
import { LocationPicker } from '../../shared/location-picker';
import { MissionParticipants } from './mission-participants';
import { FoundPlace, PlaceSearch } from '../../shared/place-search';

/** Risposta attesa obbligatoria solo per gli obiettivi AUTO (stessa regola di ObjectiveSpec). */
function answerRequiredForAuto(group: AbstractControl): ValidationErrors | null {
  const type = group.get('verificationType')?.value as VerificationType;
  const answer = (group.get('expectedAnswer')?.value as string | null)?.trim();
  return type === 'AUTO' && !answer ? { answerRequired: true } : null;
}

function atLeastOneMandatory(array: AbstractControl): ValidationErrors | null {
  const values = (array as FormArray).getRawValue() as { mandatory: boolean }[];
  return values.some((o) => o.mandatory) ? null : { noMandatory: true };
}

@Component({
  selector: 'app-mission-editor',
  imports: [ReactiveFormsModule, RouterLink, LocationPicker, PlaceSearch, MissionParticipants],
  templateUrl: './mission-editor.html',
  styleUrl: './mission-editor.scss',
})
export class MissionEditor implements OnInit {
  private readonly http = inject(HttpClient);
  private readonly router = inject(Router);
  private readonly fb = inject(FormBuilder).nonNullable;

  /** Parametro di rotta: assente in creazione. */
  readonly id = input<string>();

  protected readonly count = count;
  protected readonly categories = CATEGORIES;
  protected readonly categoryLabels = CATEGORY_LABELS;
  protected readonly statusLabels = STATUS_LABELS;
  protected readonly limits = MISSION_LIMITS;
  protected readonly integerHint = INTEGER_HINT;

  protected readonly mission = signal<AuthorMission | null>(null);
  protected readonly location = signal<GeoLocation | null>(null);
  protected readonly busy = signal(false);
  protected readonly error = signal<string | null>(null);
  protected readonly loading = signal(false);

  /** Id della missione appena creata: se la pubblicazione fallisce, il salvataggio successivo la aggiorna. */
  private readonly createdId = signal<number | null>(null);

  private readonly picker = viewChild(LocationPicker);

  protected readonly isNew = computed(() => !this.id() && this.createdId() === null);
  protected readonly readOnly = computed(() => this.mission() !== null && !this.mission()!.editable);

  protected readonly form = this.fb.group({
    title: ['', [Validators.required, Validators.minLength(3), Validators.maxLength(100)]],
    summary: ['', [Validators.required, Validators.minLength(10), Validators.maxLength(500)]],
    category: ['EXPLORATION' as MissionCategory, Validators.required],
    mode: ['ORDINARY' as MissionMode, Validators.required],
    durationMinutes: this.fb.control<number | null>(
      { value: null, disabled: true },
      [Validators.required, Validators.pattern(INTEGER_PATTERN), Validators.min(1), Validators.max(MISSION_LIMITS.maxDurationMinutes)],
    ),
    placeName: ['', Validators.maxLength(120)],
    conditions: ['', Validators.maxLength(1000)],
    objectives: this.fb.array<FormGroup>([], { validators: atLeastOneMandatory }),
  });

  private readonly mode = toSignal(this.form.controls.mode.valueChanges, { initialValue: this.form.controls.mode.value });
  protected readonly isSecret = computed(() => this.mode() === 'TIMED_SECRET');

  constructor() {
    // La durata esiste solo per le missioni segrete: il campo si abilita/disabilita con la modalita'.
    this.form.controls.mode.valueChanges.subscribe((mode) => {
      const duration = this.form.controls.durationMinutes;
      if (mode === 'TIMED_SECRET') {
        if (!this.readOnly()) duration.enable();
      } else {
        duration.reset(null);
        duration.disable();
      }
    });
  }

  protected get objectives(): FormArray<FormGroup> {
    return this.form.controls.objectives;
  }

  async ngOnInit(): Promise<void> {
    if (this.isNew()) {
      this.addObjective(true);
      return;
    }
    this.loading.set(true);
    try {
      const mission = await firstValueFrom(this.http.get<AuthorMission>(`/api/missions/${this.id()}/manage`));
      this.fill(mission);
    } catch (e) {
      this.error.set(toApiError(e).message);
    } finally {
      this.loading.set(false);
    }
  }

  protected addObjective(mandatory = false, value?: Partial<ObjectiveInput>): void {
    const group = this.fb.group(
      {
        title: [value?.title ?? '', [Validators.required, Validators.maxLength(100)]],
        description: [value?.description ?? '', Validators.maxLength(1000)],
        points: [value?.points ?? 10,
          [Validators.required, Validators.pattern(INTEGER_PATTERN), Validators.min(0), Validators.max(MISSION_LIMITS.maxPoints)]],
        mandatory: [value?.mandatory ?? mandatory],
        verificationType: [(value?.verificationType ?? 'REVIEW') as VerificationType],
        expectedAnswer: [value?.expectedAnswer ?? '', Validators.maxLength(200)],
      },
      { validators: answerRequiredForAuto },
    );
    this.objectives.push(group);
  }

  protected removeObjective(index: number): void {
    this.objectives.removeAt(index);
  }

  protected moveObjective(index: number, delta: -1 | 1): void {
    const target = index + delta;
    if (target < 0 || target >= this.objectives.length) return;
    const control = this.objectives.at(index);
    this.objectives.removeAt(index);
    this.objectives.insert(target, control);
  }

  /** Luogo scelto tra i risultati della ricerca: punto sulla mappa e nome breve nel campo. */
  protected pickPlace(place: FoundPlace): void {
    this.form.controls.placeName.setValue(place.name);
    const point = { latitude: place.latitude, longitude: place.longitude };
    this.setLocation(point);
    this.picker()?.focus(point);
  }

  protected setLocation(value: GeoLocation | null): void {
    this.location.set(value);
    this.form.markAsDirty();
  }

  protected msg(control: AbstractControl | null, hint?: string): string | null {
    return errorMessage(control, hint);
  }

  protected answerMissing(index: number): boolean {
    const group = this.objectives.at(index);
    return group.hasError('answerRequired') && (group.touched || group.dirty);
  }

  protected async save(publish: boolean): Promise<void> {
    if (this.form.invalid) {
      this.form.markAllAsTouched();
      this.error.set('Controlla i campi evidenziati.');
      return;
    }
    this.busy.set(true);
    this.error.set(null);
    try {
      const body = this.toInput();
      const existingId = this.id() ?? this.createdId();
      const saved = existingId === null
        ? await firstValueFrom(this.http.post<AuthorMission>('/api/missions', body))
        : await firstValueFrom(this.http.put<AuthorMission>(`/api/missions/${existingId}`, body));
      this.createdId.set(saved.id);
      if (publish && saved.status === 'DRAFT') {
        await firstValueFrom(this.http.post<AuthorMission>(`/api/missions/${saved.id}/publish`, {}));
      }
      await this.router.navigateByUrl('/my/missions');
    } catch (e) {
      const apiError = toApiError(e);
      applyServerErrors(this.form, apiError);
      this.error.set(apiError.message);
    } finally {
      this.busy.set(false);
    }
  }

  private toInput(): MissionInput {
    const v = this.form.getRawValue();
    return {
      title: v.title,
      summary: v.summary,
      category: v.category,
      mode: v.mode,
      durationMinutes: v.mode === 'TIMED_SECRET' ? v.durationMinutes : null,
      location: this.location(),
      placeName: v.placeName || null,
      conditions: v.conditions || null,
      objectives: (v.objectives as ObjectiveInput[]).map((o) => ({
        title: o.title,
        description: o.description || null,
        points: Number(o.points),
        mandatory: o.mandatory,
        verificationType: o.verificationType,
        expectedAnswer: o.verificationType === 'AUTO' ? o.expectedAnswer : null,
      })),
    };
  }

  private fill(mission: AuthorMission): void {
    this.mission.set(mission);
    this.location.set(mission.location);
    this.form.patchValue({
      title: mission.title,
      summary: mission.summary,
      category: mission.category,
      mode: mission.mode,
      durationMinutes: mission.durationMinutes,
      placeName: mission.placeName ?? '',
      conditions: mission.conditions ?? '',
    });
    this.objectives.clear();
    mission.objectives.forEach((o) => this.addObjective(o.mandatory, o));
    if (!mission.editable) {
      this.form.disable();
    }
  }
}
