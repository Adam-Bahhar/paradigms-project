import { Component, input, output, OnChanges, SimpleChanges } from '@angular/core';
import {
  FormControl,
  FormGroup,
  ReactiveFormsModule,
  Validators,
  ValidatorFn,
} from '@angular/forms';
import { ReadablePipe } from './ui';
export interface Field {
  key: string;
  label: string;
  type?: string;
  required?: boolean;
  max?: number;
  maxBytes?: number;
  minLength?: number;
  options?: string[];
  hint?: string;
  section?: string;
  rows?: number;
  autocomplete?: string;
}
@Component({
  selector: 'app-form-panel',
  standalone: true,
  imports: [ReactiveFormsModule, ReadablePipe],
  template: `<form
    [formGroup]="form"
    (ngSubmit)="save()"
    class="form-grid"
    [attr.aria-busy]="busy()"
    novalidate
  >
    @if (hasRequired()) {
      <p class="form-guidance wide">
        Fields marked <span aria-hidden="true">*</span> are required.
      </p>
    }
    @for (f of fields(); track f.key) {
      @if (f.section) {
        <h2 class="form-section wide">{{ f.section }}</h2>
      }
      <div class="field" [class.wide]="f.type === 'textarea'">
        <label [for]="id + f.key"
          >{{ f.label }}
          @if (f.required) {
            <span class="required" aria-hidden="true">*</span>
          } @else {
            <span class="optional">Optional</span>
          }
        </label>
        @if (f.type === 'textarea') {
          <textarea
            [id]="id + f.key"
            [attr.aria-label]="f.label"
            [formControlName]="f.key"
            [attr.maxlength]="f.max || null"
            [rows]="f.rows || 3"
            [attr.aria-describedby]="id + f.key + '-help'"
            [attr.aria-invalid]="invalid(f)"
            [attr.aria-required]="!!f.required"
          ></textarea>
        } @else if (f.type === 'select') {
          <select
            [id]="id + f.key"
            [attr.aria-label]="f.label"
            [formControlName]="f.key"
            [attr.aria-describedby]="id + f.key + '-help'"
            [attr.aria-invalid]="invalid(f)"
            [attr.aria-required]="!!f.required"
          >
            <option value="">Choose…</option>
            @for (o of f.options; track o) {
              <option [value]="o">{{ o | readable }}</option>
            }
          </select>
        } @else {
          <div [class.password-field]="f.type === 'password'">
            <input
              [id]="id + f.key"
              [attr.aria-label]="f.label"
              [type]="f.type === 'password' && visible[f.key] ? 'text' : f.type || 'text'"
              [formControlName]="f.key"
              [attr.maxlength]="f.max || null"
              [attr.autocomplete]="
                f.autocomplete ||
                (f.type === 'password' ? 'current-password' : f.type === 'email' ? 'email' : null)
              "
              [attr.aria-describedby]="id + f.key + '-help'"
              [attr.aria-invalid]="invalid(f)"
              [attr.aria-required]="!!f.required"
            />
            @if (f.type === 'password') {
              <button
                type="button"
                class="password-toggle"
                [attr.aria-label]="visible[f.key] ? 'Hide password' : 'Show password'"
                [attr.aria-pressed]="!!visible[f.key]"
                (click)="visible[f.key] = !visible[f.key]"
              >
                {{ visible[f.key] ? 'Hide' : 'Show' }}
              </button>
            }
          </div>
        }
        <div [id]="id + f.key + '-help'">
          @if (f.hint) {
            <small>{{ f.hint }}</small>
          }
          @if (invalid(f)) {
            <small class="field-error" role="alert">{{ validation(f) }}</small>
          }
        </div>
      </div>
    }
    <div class="wide actions">
      <button type="submit" [disabled]="busy()">{{ busy() ? 'Please wait…' : button() }}</button>
    </div>
  </form>`,
})
export class FormPanel implements OnChanges {
  private static nextId = 0;
  id = 'field-' + FormPanel.nextId++ + '-';
  visible: Record<string, boolean> = {};
  fields = input<Field[]>([]);
  values = input<Record<string, any>>({});
  button = input('Save changes');
  busy = input(false);
  submitted = output<Record<string, any>>();
  form = new FormGroup<Record<string, FormControl>>({});
  hasRequired() {
    return this.fields().some((f) => f.required);
  }
  invalid(f: Field) {
    return !!(this.form.controls[f.key]?.touched && this.form.controls[f.key]?.invalid);
  }
  validation(f: Field) {
    const errors = this.form.controls[f.key].errors;
    if (errors?.['required']) return f.label + ' is required.';
    if (errors?.['maxBytes']) return 'This password is too long. Try a shorter passphrase.';
    if (errors?.['email']) return 'Enter a valid email address, such as name@example.com.';
    if (errors?.['minlength']) return 'Use at least ' + f.minLength + ' characters.';
    if (errors?.['maxlength']) return 'Use no more than ' + f.max + ' characters.';
    return 'Check this value and try again.';
  }
  ngOnChanges(changes: SimpleChanges) {
    if (!changes['fields'] && !changes['values']) return;
    const controls: Record<string, FormControl> = {};
    for (const f of this.fields()) {
      const validators: ValidatorFn[] = [];
      if (f.required) validators.push(Validators.required);
      if (f.type === 'email') validators.push(Validators.email);
      if (f.max) validators.push(Validators.maxLength(f.max));
      if (f.minLength) validators.push(Validators.minLength(f.minLength));
      if (f.maxBytes)
        validators.push((control) =>
          new TextEncoder().encode(control.value || '').length > f.maxBytes!
            ? { maxBytes: true }
            : null,
        );
      controls[f.key] = new FormControl(this.values()[f.key] ?? '', validators);
    }
    this.form = new FormGroup(controls);
  }
  save() {
    this.form.markAllAsTouched();
    if (this.form.valid && !this.busy()) this.submitted.emit(this.form.getRawValue());
    else if (this.form.invalid)
      queueMicrotask(() =>
        document
          .getElementById(
            this.id + this.fields().find((f) => this.form.controls[f.key].invalid)!.key,
          )
          ?.focus(),
      );
  }
}
