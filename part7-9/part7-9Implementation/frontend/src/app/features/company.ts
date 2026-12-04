import { Component, inject, signal, HostListener } from "@angular/core";
import { ReactiveFormsModule, FormBuilder, Validators } from "@angular/forms";
import { ActivatedRoute, Router, RouterLink } from "@angular/router";
import { takeUntilDestroyed } from "@angular/core/rxjs-interop";
import { Page } from "../shared/page";
import { Company, Job } from "../core/models";
import { ErrorBanner, Glow } from "../shared/ui";
@Component({
  standalone: true,
  imports: [ReactiveFormsModule, RouterLink, ErrorBanner, Glow],
  templateUrl: "./company.html",
})
export class CompanyPage extends Page {
  private route = inject(ActivatedRoute);
  private router = inject(Router);
  private fb = inject(FormBuilder);
  readonly publicView = this.route.snapshot.url[0]?.path === "companies";
  readonly onboarding = this.route.snapshot.url[1]?.path === "onboarding";
  readonly company = signal<Company | null>(null);
  readonly jobs = signal<Job[]>([]);
  readonly code = signal("");
  readonly form = this.fb.nonNullable.group({
    name: ["", [Validators.required, Validators.maxLength(160)]],
    description: ["", Validators.maxLength(16000)],
    location: ["", Validators.maxLength(160)],
    website: ["", Validators.maxLength(500)],
    version: [0],
  });
  readonly join = this.fb.nonNullable.group({
    code: ["", [Validators.required, Validators.maxLength(100)]],
  });
  constructor() {
    super();
    this.route.paramMap.pipe(takeUntilDestroyed()).subscribe((p) => {
      if (this.publicView)
        void this.run(async () => {
          const c = await this.api.get<Company>("/companies/" + p.get("id"));
          this.company.set(c);
          this.jobs.set(
            (await this.api.get<Job[]>("/jobs")).filter(
              (j) => j.companyId === c.id,
            ),
          );
        });
      else if (!this.onboarding)
        void this.run(async () => {
          const c = await this.api.get<Company>("/company");
          this.company.set(c);
          this.form.patchValue({
            name: c.name,
            description: c.description ?? "",
            location: c.location ?? "",
            website: c.website ?? "",
            version: c.version,
          });
          this.form.markAsPristine();
        });
    });
  }
  dirty() {
    return !this.publicView && !this.onboarding && this.form.dirty;
  }
  @HostListener("window:beforeunload", ["$event"]) unload(
    e: BeforeUnloadEvent,
  ) {
    if (this.dirty()) e.preventDefault();
  }
  save() {
    this.form.markAllAsTouched();
    if (this.form.invalid) {
      this.error.set("Enter a company name and check the field lengths.");
      return;
    }
    void this.run(async () => {
      const c = await this.api.send<Company>(
        this.onboarding ? "POST" : "PUT",
        this.onboarding ? "/companies" : "/company",
        this.form.getRawValue(),
      );
      this.company.set(c);
      this.form.controls.version.setValue(c.version);
      this.form.markAsPristine();
      await this.api.refreshUser();
      if (c.joinCode) this.code.set(c.joinCode);
      this.api.notify(
        this.onboarding
          ? "Your company is ready. Save the join code before continuing."
          : "Company profile saved.",
      );
    });
  }
  joinCompany() {
    if (this.join.invalid) {
      this.error.set("Enter the company join code.");
      return;
    }
    void this.run(async () => {
      await this.api.send("POST", "/companies/join", this.join.getRawValue());
      await this.api.refreshUser();
      await this.router.navigateByUrl("/recruiter/jobs");
      this.api.notify("You have joined the company.");
    });
  }
  async copy() {
    try {
      await navigator.clipboard.writeText(this.code());
      this.api.notify(
        "Company code copied. Share it only with trusted colleagues.",
      );
    } catch {
      this.api.notify("Select the displayed code and copy it manually.");
    }
  }
}
