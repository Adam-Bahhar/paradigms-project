import { Component, inject, OnInit, OnDestroy, signal, effect } from '@angular/core';
import { NgTemplateOutlet } from '@angular/common';
import { RouterOutlet, RouterLink, Router, RouterLinkActive, NavigationEnd } from '@angular/router';
import { DrawerModule } from 'primeng/drawer';
import { ConfirmDialogModule } from 'primeng/confirmdialog';
import { Api, Company } from './core/api';
import { Icon, ReadablePipe } from './shared/ui';
@Component({
  selector: 'app-root',
  standalone: true,
  imports: [
    RouterOutlet,
    RouterLink,
    RouterLinkActive,
    NgTemplateOutlet,
    DrawerModule,
    ConfirmDialogModule,
    Icon,
    ReadablePipe,
  ],
  template: `<a class="skip-link" href="#main-content">Skip to content</a>
    <div
      class="app-shell"
      [class.recruiter-shell]="api.user()?.role === 'RECRUITER' && api.user()?.companyId"
    >
      <header>
        <a class="brand" routerLink="/jobs"
          ><img
            class="brand-image"
            src="/brand/recruitment-icon.png"
            width="44"
            height="44"
            alt=""
          /><span
            >Recruitment Platform<span class="brand-subtitle"
              >People. Potential. Progress.</span
            ></span
          ></a
        >
        <button
          class="menu-toggle"
          aria-label="Open navigation"
          aria-controls="mobile-navigation"
          [attr.aria-expanded]="menuOpen"
          (click)="openMenu()"
        >
          <app-icon name="menu" />Menu
        </button>
        <nav class="desktop-nav" aria-label="Main navigation">
          <ng-container [ngTemplateOutlet]="navigation" />
        </nav>
        @if (api.user()) {
          <div class="sidebar-identity">
            <strong>{{ company()?.name || api.user()?.name }}</strong
            ><small>{{ api.user()?.role | readable }} workspace</small>
          </div>
        }
      </header>
      <p-drawer
        [(visible)]="menuOpen"
        appendTo="body"
        (onHide)="restoreMenuFocus()"
        (onShow)="focusMenu()"
        header="Navigation"
        ariaCloseLabel="Close navigation"
        [pt]="{ root: { role: 'dialog', 'aria-modal': 'true', 'aria-label': 'Navigation' } }"
        [blockScroll]="true"
        styleClass="navigation-drawer"
      >
        <nav
          id="mobile-navigation"
          class="mobile-nav"
          (click)="navigateFromMenu($event)"
          aria-label="Mobile navigation"
        >
          <ng-container [ngTemplateOutlet]="navigation" />
        </nav>
        @if (api.user()) {
          <div class="drawer-identity">
            <strong>{{ api.user()?.name }}</strong
            ><small>{{ company()?.name || (api.user()?.role | readable) }}</small>
          </div>
        }
      </p-drawer>
      <ng-template #navigation>
        @if (api.user()?.role === 'RECRUITER') {
          <a routerLink="/recruiter/company" routerLinkActive="current" ariaCurrentWhenActive="page"
            ><app-icon name="company" />Company</a
          >
          <a routerLink="/recruiter/jobs" routerLinkActive="current" ariaCurrentWhenActive="page"
            ><app-icon name="jobs" />Jobs</a
          >
          <a
            routerLink="/recruiter/applications"
            routerLinkActive="current"
            ariaCurrentWhenActive="page"
            ><app-icon name="applications" />Applications</a
          >
        } @else {
          <a routerLink="/jobs" routerLinkActive="current" ariaCurrentWhenActive="page"
            ><app-icon name="jobs" />Opportunities</a
          >
          @if (api.user()) {
            <a
              routerLink="/candidate/applications"
              routerLinkActive="current"
              ariaCurrentWhenActive="page"
              ><app-icon name="applications" />My applications</a
            >
            <a
              routerLink="/candidate/profile"
              routerLinkActive="current"
              ariaCurrentWhenActive="page"
              ><app-icon name="profile" />Profile</a
            >
          }
        }
        @if (api.user()) {
          <a routerLink="/interviews" routerLinkActive="current" ariaCurrentWhenActive="page"
            ><app-icon name="interviews" />Interviews</a
          >
          <a routerLink="/notifications" routerLinkActive="current" ariaCurrentWhenActive="page"
            ><app-icon name="inbox" />Inbox
            <span class="nav-count" [attr.aria-label]="api.unread() + ' unread notifications'">{{
              api.unread()
            }}</span></a
          >
          <a routerLink="/account" routerLinkActive="current" ariaCurrentWhenActive="page"
            ><app-icon />Account</a
          >
          <button class="link" (click)="logout()"><app-icon name="logout" />Sign out</button>
        } @else {
          <a routerLink="/login" routerLinkActive="current" ariaCurrentWhenActive="page">Sign in</a>
          <a routerLink="/register" routerLinkActive="current" ariaCurrentWhenActive="page"
            >Get started</a
          >
        }
      </ng-template>
      <main id="main-content" tabindex="-1">
        @if (api.user()) {
          <div class="workspace-bar">
            <span>{{
              company()?.name ||
                (api.user()?.role === 'RECRUITER' ? 'Recruiter workspace' : 'Candidate workspace')
            }}</span
            ><a routerLink="/account" class="workspace-user"
              ><span class="avatar" aria-hidden="true">{{ initials() }}</span
              >{{ api.user()?.name }}</a
            >
          </div>
        }
        <router-outlet />
      </main>
      <footer>Recruitment Platform · Connecting candidates and companies.</footer>
    </div>
    <p-confirmdialog
      [pt]="{ host: { role: 'presentation' } }"
      [style]="{ width: 'min(92vw, 30rem)' }"
      [closable]="false"
    />`,
})
export class App implements OnInit, OnDestroy {
  api = inject(Api);
  router = inject(Router);
  company = signal<Company | null>(null);
  menuOpen = false;
  private menuShouldRestoreFocus = false;
  focusMenu() {
    requestAnimationFrame(() =>
      document.querySelector<HTMLButtonElement>('.navigation-drawer button')?.focus(),
    );
  }
  navigateFromMenu(event: Event) {
    if ((event.target as HTMLElement).closest('a')) {
      this.menuShouldRestoreFocus = false;
      this.menuOpen = false;
      document.getElementById('main-content')?.focus({ preventScroll: true });
    }
  }
  openMenu() {
    this.menuShouldRestoreFocus = true;
    this.menuOpen = true;
  }
  restoreMenuFocus() {
    if (this.menuShouldRestoreFocus)
      setTimeout(() => {
        if (!this.menuOpen) document.querySelector<HTMLButtonElement>('.menu-toggle')?.focus();
      }, 200);
  }

  timer: ReturnType<typeof setInterval> | undefined;
  navigation = this.router.events.subscribe((event) => {
    if (event instanceof NavigationEnd) {
      this.menuShouldRestoreFocus = false;
      this.menuOpen = false;
      document.getElementById('main-content')?.focus({ preventScroll: true });
    }
  });
  constructor() {
    effect(() => {
      const companyId = this.api.user()?.companyId;
      this.company.set(null);
      if (companyId)
        this.api
          .get<Company>('/company')
          .then((value) => {
            if (this.api.user()?.companyId === companyId) this.company.set(value);
          })
          .catch(() => {});
    });
  }
  initials() {
    return (
      this.api
        .user()
        ?.name.split(' ')
        .filter(Boolean)
        .slice(0, 2)
        .map((n) => n[0])
        .join('') || ''
    );
  }
  ngOnInit() {
    this.api.poll();
    this.timer = setInterval(() => {
      if (document.visibilityState === 'visible') this.api.poll();
    }, 30000);
  }
  ngOnDestroy() {
    clearInterval(this.timer);
    this.navigation.unsubscribe();
  }
  async logout() {
    await this.api.logout();
    this.menuOpen = false;
    await this.router.navigateByUrl('/jobs');
  }
}
