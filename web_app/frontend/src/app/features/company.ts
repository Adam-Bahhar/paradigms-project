import { Component, ChangeDetectorRef, inject, OnInit } from '@angular/core';
import { ActivatedRoute, Router, RouterLink } from '@angular/router';
import { Api } from '../core/api';
import { FormPanel, Field } from '../shared/form-panel';
@Component({
  standalone: true,
  imports: [FormPanel, RouterLink],
  template: `<p class="eyebrow">{{ publicView ? 'COMPANY PROFILE' : 'RECRUITER / COMPANY' }}</p>
    <h1>
      {{ publicView ? company?.name : onboarding ? 'Company setup' : 'Company profile' }}
    </h1>
    @if (error) {
      <p class="notice error" role="alert">{{ error }}</p>
    }
    @if (message) {
      <p class="notice" role="status">{{ message }}</p>
    }
    @if (code) {
      <div class="notice">
        <h2>Your private company join code</h2>
        <code>{{ code }}</code>
        <p>
          Copy this now and share it privately with your fellow recruiters. It will not be shown
          again.
        </p>
        <a routerLink="/recruiter/jobs">Continue to company roles →</a>
      </div>
    } @else if (publicView) {
      <p class="lead">{{ company?.location }}</p>
      <p class="preserve">{{ company?.description }}</p>
      @if (company?.website) {
        <a [href]="company.website" target="_blank" rel="noopener">Company website ↗</a>
      }
      <p><a routerLink="/jobs">Explore opportunities →</a></p>
    } @else {
      <div class="split">
        <section>
          <h2>{{ onboarding ? 'Create a company' : 'Company details' }}</h2>
          @if (ready) {
            <app-form-panel
              [fields]="fields"
              [values]="company || {}"
              [busy]="busy"
              [button]="onboarding ? 'Create company' : 'Save company'"
              (submitted)="save($event)"
            />
          }
        </section>
        @if (onboarding) {
          <aside>
            <h2>Join an existing company</h2>
            <p>
              Your company already uses the platform? Ask a fellow recruiter for its private join
              code.
            </p>
            <app-form-panel
              [fields]="joinFields"
              [busy]="busy"
              button="Join company"
              (submitted)="join($event)"
            />
          </aside>
        }
      </div>
    }`,
})
export class CompanyPage implements OnInit {
  cdr = inject(ChangeDetectorRef);
  api = inject(Api);
  route = inject(ActivatedRoute);
  router = inject(Router);
  onboarding = this.route.snapshot.routeConfig?.path === 'recruiter/onboarding';
  publicView = this.route.snapshot.routeConfig?.path === 'companies/:id';
  company: any;
  ready = false;
  error = '';
  message = '';
  code = '';
  busy = false;
  fields: Field[] = [
    { key: 'name', label: 'Company name', required: true, max: 150 },
    { key: 'location', label: 'Location', max: 150 },
    { key: 'website', label: 'Website', type: 'url', max: 500 },
    { key: 'description', label: 'About your company', type: 'textarea', max: 5000 },
  ];
  joinFields: Field[] = [{ key: 'code', label: 'Private join code', required: true, max: 32 }];
  async ngOnInit() {
    try {
      if (this.publicView)
        this.company = await this.api.get('/companies/' + this.route.snapshot.paramMap.get('id'));
      else if (!this.onboarding) this.company = await this.api.get('/company');
      this.ready = true;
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
      const r = await this.api.send(
        this.onboarding ? 'POST' : 'PUT',
        this.onboarding ? '/companies' : '/company',
        v,
      );
      if (this.onboarding) {
        this.code = r.joinCode;
        this.company = r.company;
        await this.api.refresh();
      } else {
        this.company = r;
        this.message = 'Company details saved.';
      }
    } catch (e) {
      this.error = this.api.error(e);
    } finally {
      this.busy = false;
      this.cdr.markForCheck();
    }
  }
  async join(v: any) {
    this.busy = true;
    this.error = '';
    try {
      await this.api.send('POST', '/companies/join', v);
      await this.api.refresh();
      await this.router.navigateByUrl('/recruiter/jobs');
    } catch (e) {
      this.error = this.api.error(e);
    } finally {
      this.busy = false;
      this.cdr.markForCheck();
    }
  }
}
