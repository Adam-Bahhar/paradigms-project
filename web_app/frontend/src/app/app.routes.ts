import { Routes, CanActivateFn, Router } from '@angular/router';
import { inject } from '@angular/core';
import { Api } from './core/api';
const guard: CanActivateFn = (r) => {
  const a = inject(Api),
    router = inject(Router),
    u = a.user();
  if (!u) return router.parseUrl('/login');
  if (r.data['role'] && u.role !== r.data['role']) return router.parseUrl('/jobs');
  if (r.data['attached'] && !u.companyId) return router.parseUrl('/recruiter/onboarding');
  return true;
};
const jobs = () => import('./features/jobs').then((m) => m.JobsPage),
  company = () => import('./features/company').then((m) => m.CompanyPage),
  apps = () => import('./features/applications').then((m) => m.ApplicationsPage),
  interviews = () => import('./features/interviews').then((m) => m.InterviewsPage);
export const routes: Routes = [
  { path: '', pathMatch: 'full', redirectTo: 'jobs' },
  { path: 'jobs', loadComponent: jobs },
  { path: 'jobs/:id', loadComponent: jobs },
  { path: 'companies/:id', loadComponent: company },
  ...['login', 'register'].map((path) => ({
    path,
    loadComponent: () => import('./features/auth').then((m) => m.AuthPage),
  })),
  {
    path: 'account',
    canActivate: [guard],
    loadComponent: () => import('./features/account').then((m) => m.AccountPage),
  },
  {
    path: 'candidate/profile',
    canActivate: [guard],
    data: { role: 'CANDIDATE' },
    loadComponent: () => import('./features/profile').then((m) => m.ProfilePage),
  },
  {
    path: 'candidate/applications',
    canActivate: [guard],
    data: { role: 'CANDIDATE' },
    loadComponent: apps,
  },
  {
    path: 'recruiter/onboarding',
    canActivate: [guard],
    data: { role: 'RECRUITER' },
    loadComponent: company,
  },
  {
    path: 'recruiter/company',
    canActivate: [guard],
    data: { role: 'RECRUITER', attached: true },
    loadComponent: company,
  },
  ...['recruiter/jobs', 'recruiter/jobs/new', 'recruiter/jobs/:id/edit'].map((path) => ({
    path,
    canActivate: [guard],
    data: { role: 'RECRUITER', attached: true },
    loadComponent: jobs,
  })),
  {
    path: 'recruiter/applications',
    canActivate: [guard],
    data: { role: 'RECRUITER', attached: true },
    loadComponent: apps,
  },
  { path: 'applications/:id', canActivate: [guard], loadComponent: apps },
  { path: 'interviews', canActivate: [guard], loadComponent: interviews },
  { path: 'interviews/:id', canActivate: [guard], loadComponent: interviews },
  {
    path: 'notifications',
    canActivate: [guard],
    loadComponent: () => import('./features/notifications').then((m) => m.NotificationsPage),
  },
  { path: '**', redirectTo: 'jobs' },
];
