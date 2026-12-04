import { Component, inject, signal } from "@angular/core";
import { ActivatedRoute, Router, RouterLink } from "@angular/router";
import { takeUntilDestroyed } from "@angular/core/rxjs-interop";
import { Page } from "../shared/page";
import { Interview } from "../core/models";
import { ErrorBanner, Status } from "../shared/ui";
@Component({
  standalone: true,
  imports: [RouterLink, ErrorBanner, Status],
  templateUrl: "./interviews.html",
})
export class Interviews extends Page {
  private route = inject(ActivatedRoute);
  private router = inject(Router);
  readonly records = signal<Interview[]>([]);
  readonly tab = signal("UPCOMING");
  readonly recruiter = this.api.user()?.role === "RECRUITER";
  constructor() {
    super();
    this.route.queryParamMap
      .pipe(takeUntilDestroyed())
      .subscribe((q) => this.tab.set(q.get("view") ?? "UPCOMING"));
    this.load();
  }
  load() {
    void this.run(async () =>
      this.records.set(await this.api.get<Interview[]>("/interviews")),
    );
  }
  select(tab: string) {
    void this.router.navigate([], {
      relativeTo: this.route,
      queryParams: { view: tab },
    });
  }
  visible() {
    return this.records()
      .filter(
        (i) =>
          this.tab() === "ALL" ||
          (this.tab() === "CANCELLED" && i.status === "CANCELLED") ||
          (this.tab() === "UPCOMING" &&
            i.status === "SCHEDULED" &&
            new Date(i.startsAt) > new Date()) ||
          (this.tab() === "PAST" &&
            i.status !== "CANCELLED" &&
            (i.status === "COMPLETED" || new Date(i.startsAt) <= new Date())),
      )
      .sort((a, b) => a.startsAt.localeCompare(b.startsAt));
  }
}
