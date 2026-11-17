import { Component, ChangeDetectorRef, inject, computed } from '@angular/core';
import { Api } from '../core/api';
import { FormPanel, Field } from '../shared/form-panel';
@Component({
  standalone: true,
  imports: [FormPanel],
  template: `<p class="eyebrow">YOUR ACCOUNT</p>
    <h1>Account settings</h1>
    <p>
      {{ api.user()?.email }} · {{ api.user()?.role === 'RECRUITER' ? 'Recruiter' : 'Candidate' }}
    </p>
    @if (message) {
      <p class="notice" role="status">{{ message }}</p>
    }
    @if (error) {
      <p class="notice error" role="alert">{{ error }}</p>
    }
    <div class="paper">
      <app-form-panel
        [fields]="fields"
        [values]="values()"
        [busy]="busy"
        (submitted)="save($event)"
      />
    </div>`,
})
export class AccountPage {
  cdr = inject(ChangeDetectorRef);
  api = inject(Api);
  values = computed(() => ({ name: this.api.user()?.name }));
  fields: Field[] = [{ key: 'name', label: 'Display name', required: true, max: 100 }];
  message = '';
  error = '';
  busy = false;
  async save(v: any) {
    this.busy = true;
    this.error = '';
    try {
      this.api.user.set(await this.api.send('PATCH', '/auth/me', v));
      this.message = 'Name updated.';
    } catch (e) {
      this.error = this.api.error(e);
    } finally {
      this.busy = false;
      this.cdr.markForCheck();
    }
  }
}
