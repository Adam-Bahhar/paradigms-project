import { Component, inject, signal, HostListener } from "@angular/core";
import { ReactiveFormsModule, FormBuilder, Validators } from "@angular/forms";
import { ActivatedRoute, RouterLink } from "@angular/router";
import { takeUntilDestroyed } from "@angular/core/rxjs-interop";
import { Page } from "../shared/page";
import { Job, Profile, ApplicationRecord } from "../core/models";
import { ErrorBanner, Glow } from "../shared/ui";
@Component({
  standalone: true,
  imports: [ReactiveFormsModule, RouterLink, ErrorBanner, Glow],
  templateUrl: "./job-detail.html",
})
export class JobDetail extends Page {
  private route = inject(ActivatedRoute);
  readonly job = signal<Job | null>(null);
  readonly profile = signal<Profile | null>(null);
  readonly applied = signal<ApplicationRecord | null>(null);
  readonly applyOpen = signal(false);
  readonly form = inject(FormBuilder).nonNullable.group({
    coverLetter: ["", Validators.maxLength(8000)],
  });
  constructor() {
    super();
    this.route.paramMap.pipe(takeUntilDestroyed()).subscribe(
      (p) =>
        void this.run(async () => {
          this.form.reset({coverLetter:""});
          this.job.set(null);
          this.applied.set(null);
          this.applyOpen.set(false);
          this.job.set(await this.api.get<Job>("/jobs/" + p.get("id")));
          await this.api.ready();
          if (this.api.user()?.role === "CANDIDATE") {
            const [profile, apps] = await Promise.all([
              this.api.get<Profile>("/candidate/profile"),
              this.api.get<ApplicationRecord[]>("/applications/mine"),
            ]);
            this.profile.set(profile);
            this.applied.set(
              apps.find((a) => a.jobId === this.job()?.id) ?? null,
            );
          }
        }),
    );
  }
  submit() {
    if (this.form.invalid) return;
    void this.run(async () => {
      const a = await this.api.send<ApplicationRecord>(
        "POST",
        "/jobs/" + this.job()!.id + "/applications",
        this.form.getRawValue(),
      );
      this.form.markAsPristine();
      this.applied.set(a);
      this.applyOpen.set(false);
      this.api.notify(
        "Application submitted. Follow your progress in My applications.",
      );
    });
  }
  dirty(){return this.applyOpen()&&this.form.dirty;}
  @HostListener('window:beforeunload',['$event']) unload(e:BeforeUnloadEvent){if(this.dirty())e.preventDefault();}
  ready() {
    const p = this.profile();
    return !!p?.cv && !!p.summary?.trim();
  }
}
