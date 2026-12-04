import { Component } from "@angular/core";
import { RouterLink } from "@angular/router";
import { Page } from "../shared/page";
import { ErrorBanner } from "../shared/ui";
@Component({
  standalone: true,
  imports: [RouterLink, ErrorBanner],
  template: `<div class="container narrow screen-enter">
    <p class="eyebrow">Your account</p>
    <h1 tabindex="-1">Account details</h1>
    <app-error [message]="error()" />
    @if (api.user(); as u) {
      <section class="card">
        <div class="profile-head">
          <div class="profile-avatar" aria-hidden="true">
            {{ u.name.charAt(0) }}
          </div>
          <div>
            <h2>{{ u.name }}</h2>
            <p class="muted">{{ label(u.role) }} account</p>
          </div>
        </div>
        <dl class="facts">
          <div>
            <dt>Email address</dt>
            <dd>{{ u.email }}</dd>
          </div>
          <div>
            <dt>Account type</dt>
            <dd>{{ label(u.role) }}</dd>
          </div>
        </dl>
        <div class="divider"></div>
        <div class="actions">
          @if (u.role === "CANDIDATE") {
            <a class="button-secondary" routerLink="/candidate/profile"
              >Edit professional profile</a
            >
          } @else {
            <a
              class="button-secondary"
              [routerLink]="
                u.companyId ? '/recruiter/company' : '/recruiter/onboarding'
              "
              >{{ u.companyId ? "Manage company" : "Set up company" }}</a
            >
          }
          <button
            class="button-danger"
            (click)="logout()"
            [disabled]="loading()"
          >
            Sign out
          </button>
        </div>
      </section>
    }
  </div>`,
})
export class Account extends Page {
  logout() {
    void this.run(async () => this.api.logout());
  }
}
@Component({
  standalone: true,
  imports: [RouterLink],
  template: `<div class="container narrow">
    <section class="card empty">
      <p class="eyebrow">Page not found</p>
      <h1 tabindex="-1">Let’s get you back on track.</h1>
      <p>This page may have moved, or the address may be incomplete.</p>
      <a class="button" routerLink="/jobs">Explore opportunities →</a>
    </section>
  </div>`,
})
export class NotFound {}
