import { inject } from "@angular/core";
import {
  CanActivateFn,
  Routes,
  Router,
  CanDeactivateFn,
} from "@angular/router";
import { Api } from "./core/api";
const guard: CanActivateFn = async (route) => {
  const a = inject(Api),
    r = inject(Router);
  await a.ready();
  const u = a.user();
  if (!u)
    return r.createUrlTree(["/login"], {
      queryParams: { returnUrl: location.pathname + location.search },
    });
  if (route.data["role"] && route.data["role"] !== u.role)
    return r.parseUrl("/jobs");
  if (route.data["company"] && !u.companyId)
    return r.parseUrl("/recruiter/onboarding");
  return true;
};
const dirty: CanDeactivateFn<{ dirty?: () => boolean }> = (c) =>
  !c.dirty?.() || confirm("You have unsaved changes. Leave without saving?");
export const routes: Routes = [
  { path: "", pathMatch: "full", redirectTo: "jobs" },
  {
    path: "jobs",
    loadComponent: () => import("./features/jobs").then((m) => m.Jobs),
  },
  {
    path: "jobs/:id",
    canDeactivate: [dirty],
    loadComponent: () =>
      import("./features/job-detail").then((m) => m.JobDetail),
  },
  {
    path: "companies/:id",
    loadComponent: () =>
      import("./features/company").then((m) => m.CompanyPage),
  },
  ...["login", "register"].map((path) => ({
    path,
    loadComponent: () => import("./features/auth").then((m) => m.Auth),
  })),
  {
    path: "account",
    canActivate: [guard],
    loadComponent: () => import("./features/account").then((m) => m.Account),
  },
  {
    path: "candidate/profile",
    canActivate: [guard],
    canDeactivate: [dirty],
    data: { role: "CANDIDATE" },
    loadComponent: () =>
      import("./features/profile").then((m) => m.ProfilePage),
  },
  {
    path: "candidate/applications",
    canActivate: [guard],
    data: { role: "CANDIDATE" },
    loadComponent: () =>
      import("./features/applications").then((m) => m.Applications),
  },
  {
    path: "recruiter/onboarding",
    canActivate: [guard],
    data: { role: "RECRUITER" },
    loadComponent: () =>
      import("./features/company").then((m) => m.CompanyPage),
  },
  {
    path: "recruiter/company",
    canActivate: [guard],
    canDeactivate: [dirty],
    data: { role: "RECRUITER", company: true },
    loadComponent: () =>
      import("./features/company").then((m) => m.CompanyPage),
  },
  {
    path: "recruiter/jobs",
    canActivate: [guard],
    data: { role: "RECRUITER", company: true },
    loadComponent: () => import("./features/jobs").then((m) => m.Jobs),
  },
  ...["recruiter/jobs/new", "recruiter/jobs/:id/edit"].map((path) => ({
    path,
    canActivate: [guard],
    canDeactivate: [dirty],
    data: { role: "RECRUITER", company: true },
    loadComponent: () =>
      import("./features/job-editor").then((m) => m.JobEditor),
  })),
  {
    path: "recruiter/applications",
    canActivate: [guard],
    data: { role: "RECRUITER", company: true },
    loadComponent: () =>
      import("./features/applications").then((m) => m.Applications),
  },
  {
    path: "applications/:id",
    canDeactivate: [dirty],
    canActivate: [guard],
    loadComponent: () =>
      import("./features/application-detail").then((m) => m.ApplicationDetail),
  },
  {
    path: "interviews",
    canActivate: [guard],
    loadComponent: () =>
      import("./features/interviews").then((m) => m.Interviews),
  },
  {
    path: "interviews/:id",
    canActivate: [guard],
    canDeactivate: [dirty],
    loadComponent: () =>
      import("./features/interview-detail").then((m) => m.InterviewDetail),
  },
  {
    path: "notifications",
    canActivate: [guard],
    loadComponent: () =>
      import("./features/notifications").then((m) => m.Notifications),
  },
  {
    path: "**",
    loadComponent: () => import("./features/account").then((m) => m.NotFound),
  },
];
