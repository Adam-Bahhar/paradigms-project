import { Component, inject, signal } from "@angular/core";
import { ReactiveFormsModule, FormBuilder } from "@angular/forms";
import { ActivatedRoute, Router, RouterLink } from "@angular/router";
import { takeUntilDestroyed } from "@angular/core/rxjs-interop";
import { Page } from "../shared/page";
import { ApplicationRecord } from "../core/models";
import { ErrorBanner, Status } from "../shared/ui";
@Component({
  standalone: true,
  imports: [ReactiveFormsModule, RouterLink, ErrorBanner, Status],
  templateUrl: "./applications.html",
})
export class Applications extends Page {
  private route = inject(ActivatedRoute);
  private router = inject(Router);
  readonly recruiter = this.api.user()?.role === "RECRUITER";
  readonly records = signal<ApplicationRecord[]>([]);
  readonly form = inject(FormBuilder).nonNullable.group({
    status: ["ALL"],
    job: ["ALL"],
  });
  constructor() {
    super();
    this.route.queryParamMap.pipe(takeUntilDestroyed()).subscribe((q) => {
      this.form.patchValue({
        status: q.get("status") ?? "ALL",
        job: q.get("job") ?? "ALL",
      });
    });
    this.load();
  }
  load(){
    void this.run(async () =>
      this.records.set(
        await this.api.get<ApplicationRecord[]>(
          this.recruiter ? "/company/applications" : "/applications/mine",
        ),
      ),
    );
  }
  filter() {
    void this.router.navigate([], {
      relativeTo: this.route,
      queryParams: this.form.getRawValue(),
    });
  }
  jobs() {
    return [
      ...new Map(this.records().map((a) => [a.jobId, a.jobTitle])).entries(),
    ];
  }
  visible() {
    const f = this.form.getRawValue();
    return this.records()
      .filter(
        (a) =>
          (f.status === "ALL" || a.status === f.status) &&
          (f.job === "ALL" || String(a.jobId) === f.job),
      )
      .sort((a, b) => b.submittedAt.localeCompare(a.submittedAt));
  }
}
