import { Component, ChangeDetectorRef, inject } from '@angular/core';
import { ActivatedRoute, Router, RouterLink } from '@angular/router';
import { Api } from '../core/api';
import { FormPanel, Field } from '../shared/form-panel';
@Component({
  standalone: true,
  imports: [FormPanel, RouterLink],
  template: `<section class="auth-layout">
    <div>
      <p class="eyebrow">RECRUITMENT PLATFORM</p>
      <h1>{{ register ? 'Create your account' : 'Welcome back' }}</h1>
      <p class="lead">Find your next opportunity or build your team.</p>
      <div class="quiet-rule"></div>
      <p class="muted">Manage applications, interviews and recruitment updates in one place.</p>
    </div>
    <div class="paper">
      <h2>{{ register ? 'Create an account' : 'Sign in' }}</h2>
      @if (error) {
        <p class="notice error" role="alert">{{ error }}</p>
      }
      @if (message) {
        <p class="notice" role="status">{{ message }}</p>
      }
      <app-form-panel
        [fields]="fields"
        [busy]="busy"
        [button]="register ? 'Create account' : 'Sign in'"
        (submitted)="submit($event)"
      />
      <p class="muted">
        {{ register ? 'Already registered?' : 'New here?' }}
        <a [routerLink]="register ? '/login' : '/register'">{{
          register ? 'Sign in' : 'Create an account'
        }}</a>
      </p>
    </div>
  </section>`,
})
export class AuthPage {
  cdr = inject(ChangeDetectorRef);
  api = inject(Api);
  route = inject(ActivatedRoute);
  router = inject(Router);
  register = this.route.snapshot.routeConfig?.path === 'register';
  busy = false;
  error = '';
  message =
    this.route.snapshot.queryParamMap.get('registered') === 'true'
      ? 'Account created. You can now sign in.'
      : '';
  fields: Field[] = [
    ...(this.register
      ? [
          { key: 'name', label: 'Full name', required: true, max: 100 },
          {
            key: 'role',
            label: 'Account type',
            type: 'select',
            required: true,
            options: ['CANDIDATE', 'RECRUITER'],
          },
        ]
      : []),
    { key: 'email', label: 'Email address', type: 'email', required: true, max: 254 },
    {
      key: 'password',
      label: 'Password',
      type: 'password',
      required: true,
      hint: this.register
        ? 'Use at least 8 characters. A short passphrase is easy to remember.'
        : undefined,
      minLength: this.register ? 8 : undefined,
      maxBytes: this.register ? 72 : undefined,
      autocomplete: this.register ? 'new-password' : 'current-password',
    },
  ];
  async submit(v: any) {
    this.busy = true;
    this.error = '';
    try {
      if (this.register) {
        await this.api.send('POST', '/auth/register', v);
        this.message = 'Account created. You can now sign in.';
        await this.router.navigate(['/login'], { queryParams: { registered: 'true' } });
      } else {
        await this.api.login(v.email, v.password);
        await this.router.navigateByUrl(
          this.api.user()?.role === 'RECRUITER' && !this.api.user()?.companyId
            ? '/recruiter/onboarding'
            : this.api.user()?.role === 'RECRUITER'
              ? '/recruiter/applications'
              : '/jobs',
        );
      }
    } catch (e) {
      this.error = this.api.error(e);
    } finally {
      this.busy = false;
      this.cdr.markForCheck();
    }
  }
}
