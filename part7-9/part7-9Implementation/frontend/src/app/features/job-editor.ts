import { Component, inject, signal, HostListener } from "@angular/core";
import { ReactiveFormsModule, FormBuilder, Validators } from "@angular/forms";
import { ActivatedRoute, Router, RouterLink } from "@angular/router";
import { takeUntilDestroyed } from "@angular/core/rxjs-interop";
import { Page } from "../shared/page";
import { Job } from "../core/models";
import { ErrorBanner, Glow, Status } from "../shared/ui";
import { localZone, localInput, wallTime } from "../core/time";
@Component({
  standalone: true,
  imports: [ReactiveFormsModule, RouterLink, ErrorBanner, Glow, Status],
  templateUrl: "./job-editor.html",
})
export class JobEditor extends Page {
  private fb = inject(FormBuilder);
  private route = inject(ActivatedRoute);
  private router = inject(Router);
  readonly job = signal<Job | null>(null);
  readonly zone = localZone();
  readonly salaryEnabled = signal(false);
  readonly form = this.fb.group({
    title: ["", [Validators.maxLength(160)]],
    description: ["", Validators.maxLength(16000)],
    requirements: ["", Validators.maxLength(16000)],
    location: ["", Validators.maxLength(160)],
    employmentType: ["FULL_TIME"],
    deadline: [""],
    salaryMin: [null as number | null, [Validators.min(0)]],
    salaryMax: [null as number | null, [Validators.min(0)]],
    version: [0],
  });
  constructor() {
    super();
    this.route.paramMap.pipe(takeUntilDestroyed()).subscribe((p) => {
      const id = p.get("id");
      this.job.set(null);
      if (id)
        void this.run(async () =>
          this.patch(await this.api.get<Job>("/jobs/" + id)),
        );
    });
  }
  patch(j: Job) {
    this.job.set(j);
    this.form.patchValue({
      title: j.title ?? "",
      description: j.description ?? "",
      requirements: j.requirements ?? "",
      location: j.location ?? "",
      employmentType: j.employmentType ?? "FULL_TIME",
      deadline: localInput(j.deadline, this.zone),
      salaryMin: j.salaryMin,
      salaryMax: j.salaryMax,
      version: j.version,
    });
    this.salaryEnabled.set(j.salaryMin !== null);
    this.form.markAsPristine();
    if (j.status === "CLOSED") this.form.disable();
  }
  dirty() {
    return this.form.dirty;
  }
  @HostListener("window:beforeunload", ["$event"]) unload(
    e: BeforeUnloadEvent,
  ) {
    if (this.dirty()) e.preventDefault();
  }
  toggleSalary(e: Event) {
    this.salaryEnabled.set((e.target as HTMLInputElement).checked);
    if (this.salaryEnabled())
      this.form.patchValue({ salaryMin: 2000, salaryMax: 3000 });
    else this.form.patchValue({ salaryMin: null, salaryMax: null });
    this.form.markAsDirty();
  }
  slide(field: "salaryMin" | "salaryMax", e: Event) {
    const v = Number((e.target as HTMLInputElement).value);
    this.form.controls[field].setValue(v);
    if (field === "salaryMin" && v > (this.form.value.salaryMax ?? 0))
      this.form.controls.salaryMax.setValue(v);
    if (field === "salaryMax" && v < (this.form.value.salaryMin ?? 0))
      this.form.controls.salaryMin.setValue(v);
    this.form.markAsDirty();
  }
  range(v: number | null | undefined) {
    return Math.min(20000, Math.max(0, v ?? 0));
  }
  isNew(){return !this.route.snapshot.paramMap.get("id");}
  save(publish = false) {
    if(!this.isNew()&&!this.job()){this.error.set("Load this job opening before making changes.");return;}
    this.form.markAllAsTouched();
    if (this.form.invalid) {
      this.error.set("Please check the field values and lengths.");
      return;
    }
    void this.run(async () => {
      const v = this.form.getRawValue();
      const values = {
        ...v,
        deadline: v.deadline ? wallTime(v.deadline, this.zone) : null,
        salaryMin: this.salaryEnabled() ? v.salaryMin : null,
        salaryMax: this.salaryEnabled() ? v.salaryMax : null,
      };
      if (
        publish &&
        (!v.title?.trim() ||
          !v.description?.trim() ||
          !v.requirements?.trim() ||
          !v.location?.trim() ||
          !v.deadline)
      )
        throw new Error(
          "Complete the job details and set a future deadline before publishing.",
        );
      if (
        this.salaryEnabled() &&
        (v.salaryMin == null ||
          v.salaryMax == null ||
          v.salaryMin > v.salaryMax)
      )
        throw new Error("Provide an ordered minimum and maximum salary.");
      let j = await this.api.send<Job>(
        this.job() ? "PUT" : "POST",
        this.job() ? "/jobs/" + this.job()!.id : "/jobs",
        values,
      );
      this.patch(j);
      if (publish) {
        j = await this.api.send<Job>("POST", "/jobs/" + j.id + "/publish", {
          version: j.version,
        });
        this.patch(j);
      }
      this.api.notify(
        publish ? "Your job opening is now published." : "Job opening saved.",
      );
      if (!this.route.snapshot.paramMap.get("id"))
        await this.router.navigate(["/recruiter/jobs", j.id, "edit"]);
    });
  }
  close() {
    const j = this.job();
    if (
      !j ||
      !confirm(
        "Close this opening? New applications will stop. Existing applications remain available. Unsaved edits will be discarded.",
      )
    )
      return;
    void this.run(async () => {
      this.patch(
        await this.api.send<Job>("POST", "/jobs/" + j.id + "/close", {
          version: j.version,
        }),
      );
      this.api.notify("The job opening has been closed.");
    });
  }
}
