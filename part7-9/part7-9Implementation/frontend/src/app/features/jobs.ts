import { Component, inject, signal } from "@angular/core";
import { ReactiveFormsModule, FormBuilder } from "@angular/forms";
import { ActivatedRoute, Router, RouterLink } from "@angular/router";
import { takeUntilDestroyed } from "@angular/core/rxjs-interop";
import { Page } from "../shared/page";
import { Job } from "../core/models";
import { Status, ErrorBanner, Glow } from "../shared/ui";
@Component({
  standalone: true,
  imports: [ReactiveFormsModule, RouterLink, Status, ErrorBanner, Glow],
  templateUrl: "./jobs.html",
})
export class Jobs extends Page {
  private route = inject(ActivatedRoute);
  private router = inject(Router);
  private fb = inject(FormBuilder);
  readonly own = this.route.snapshot.url[0]?.path === "recruiter";
  readonly jobs = signal<Job[]>([]);
  readonly stage = signal("ALL");
  readonly filters = this.fb.nonNullable.group({
    keyword: [""],
    location: [""],
    employmentType: [""],
    sort: ["NEWEST"],
  });
  constructor() {
    super();
    this.route.queryParamMap.pipe(takeUntilDestroyed()).subscribe((q) => {
      this.filters.patchValue({
        keyword: q.get("keyword") ?? "",
        location: q.get("location") ?? "",
        employmentType: q.get("employmentType") ?? "",
        sort: q.get("sort") ?? "NEWEST",
      });
      this.stage.set(q.get("status") ?? "ALL");
      this.load();
    });
  }
  load() {
    void this.run(async () => {
      const query = new URLSearchParams(this.filters.getRawValue());
      this.jobs.set(
        await this.api.get<Job[]>(
          this.own ? "/company/jobs" : "/jobs?" + query,
        ),
      );
    });
  }
  search() {
    void this.router.navigate([], {
      relativeTo: this.route,
      queryParams: { ...this.filters.getRawValue(), status: this.stage() },
    }).then(changed=>{if(!changed)this.load();});
  }
  clear() {
    this.filters.reset({
      keyword: "",
      location: "",
      employmentType: "",
      sort: "NEWEST",
    });
    this.search();
  }
  visible() {
    const f = this.filters.getRawValue();
    return this.jobs().filter(
      (j) =>
        !this.own ||
        ((this.stage() === "ALL" || j.status === this.stage()) &&
          (j.title ?? "").toLowerCase().includes(f.keyword.toLowerCase()) &&
          (j.location ?? "").toLowerCase().includes(f.location.toLowerCase()) &&
          (!f.employmentType || j.employmentType === f.employmentType)),
    );
  }
  count(status: string) {
    return this.jobs().filter((j) => j.status === status).length;
  }
  tab(status: string) {
    this.stage.set(status);
    this.search();
  }
}
