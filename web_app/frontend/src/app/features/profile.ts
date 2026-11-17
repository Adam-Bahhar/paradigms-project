import { Component, ChangeDetectorRef, inject, OnInit } from '@angular/core';
import { Api } from '../core/api';
import { FormPanel, Field } from '../shared/form-panel';
@Component({
  standalone: true,
  imports: [FormPanel],
  template: `<p class="eyebrow">CANDIDATE / PROFILE</p>
    <h1>Candidate profile</h1>
    <p class="lead">Keep your professional information and CV up to date.</p>
    @if (error) {
      <p class="notice error" role="alert">{{ error }}</p>
    }
    @if (message) {
      <p class="notice" role="status">{{ message }}</p>
    }
    @if (profile) {
      <div class="split">
        <section>
          <app-form-panel
            [fields]="fields"
            [values]="profile"
            [busy]="busy"
            (submitted)="save($event)"
          />
        </section>
        <aside>
          <p class="eyebrow">CURRICULUM VITAE</p>
          <h2>Your current CV</h2>
          <p>PDF only, up to 5 MiB. A name, summary and CV are required before applying.</p>
          @if (profile.currentCv) {
            <div class="document-card">
              <span class="eyebrow">PDF DOCUMENT</span
              ><a [href]="'/api/cv/' + profile.currentCv.id + '/download'"
                >{{ profile.currentCv.originalName }} ↓</a
              >
            </div>
          }
          <label class="upload"
            >Upload or replace CV<input
              type="file"
              accept="application/pdf,.pdf"
              [disabled]="busy"
              (change)="upload($event)" /></label
          ><small>Previous applications keep the profile and CV originally submitted.</small>
          <p class="badge" [attr.data-status]="profile.complete ? 'HIRED' : 'SCREENING'">
            {{ profile.complete ? 'Ready to apply' : 'Profile incomplete' }}
          </p>
        </aside>
      </div>
    } @else {
      <p>Loading profile…</p>
    }`,
})
export class ProfilePage implements OnInit {
  cdr = inject(ChangeDetectorRef);
  api = inject(Api);
  profile: any = null;
  busy = false;
  error = '';
  message = '';
  fields: Field[] = [
    {
      key: 'summary',
      label: 'Professional summary',
      type: 'textarea',
      max: 5000,
      rows: 3,
      hint: 'Required before applying. Introduce your experience and career interests.',
    },
    {
      key: 'skills',
      label: 'Skills',
      type: 'textarea',
      max: 3000,
      rows: 2,
      hint: 'Separate skills with commas, e.g. Java, Spring Boot, teamwork.',
    },
    { key: 'education', label: 'Education', type: 'textarea', max: 10000, rows: 2 },
    { key: 'experience', label: 'Experience', type: 'textarea', max: 10000, rows: 3 },
  ];
  ngOnInit() {
    this.load();
  }
  async load() {
    try {
      this.profile = await this.api.get('/candidate/profile');
    } catch (e) {
      this.error = this.api.error(e);
    } finally {
      this.cdr.markForCheck();
    }
  }
  async save(v: any) {
    this.busy = true;
    this.error = '';
    try {
      this.profile = await this.api.send('PUT', '/candidate/profile', v);
      this.message = 'Profile updated.';
      this.error = '';
    } catch (e) {
      this.error = this.api.error(e);
    } finally {
      this.busy = false;
      this.cdr.markForCheck();
    }
  }
  async upload(e: Event) {
    const f = (e.target as HTMLInputElement).files?.[0];
    if (!f) return;
    this.message = '';
    if (!f.name.toLowerCase().endsWith('.pdf') || (f.type && f.type !== 'application/pdf')) {
      this.error = 'Choose a PDF document.';
      return;
    }
    if (f.size > 5242880) {
      this.error = 'PDF must not exceed 5 MiB.';
      return;
    }
    const data = new FormData();
    data.append('file', f);
    this.busy = true;
    this.error = '';
    try {
      await this.api.send('POST', '/candidate/cv', data);
      await this.load();
      this.message = 'CV updated. Existing applications retain the earlier document.';
      this.error = '';
    } catch (e) {
      this.error = this.api.error(e);
    } finally {
      this.busy = false;
      this.cdr.markForCheck();
    }
  }
}
