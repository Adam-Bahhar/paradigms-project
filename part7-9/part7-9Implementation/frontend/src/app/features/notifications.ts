import { Component, signal, inject } from "@angular/core";
import { RouterLink, ActivatedRoute, Router } from "@angular/router";
import { takeUntilDestroyed } from "@angular/core/rxjs-interop";
import { Page } from "../shared/page";
import { Notice } from "../core/models";
import { ErrorBanner } from "../shared/ui";
@Component({
  standalone: true,
  imports: [RouterLink, ErrorBanner],
  templateUrl: "./notifications.html",
})
export class Notifications extends Page {
  readonly notices = signal<Notice[]>([]);
  readonly tab = signal("ALL");
  private route = inject(ActivatedRoute);
  private router = inject(Router);
  constructor() {
    super();
    this.route.queryParamMap
      .pipe(takeUntilDestroyed())
      .subscribe((q) => this.tab.set(q.get("view") ?? "ALL"));
    this.load();
  }
  load() {
    void this.run(async () => {
      this.notices.set(await this.api.get<Notice[]>("/notifications"));
      this.api.unread.set(this.notices().filter((n) => !n.readAt).length);
    });
  }
  select(view: string) {
    void this.router.navigate([], {
      relativeTo: this.route,
      queryParams: { view },
    });
  }
  visible() {
    return this.notices().filter(
      (n) =>
        this.tab() === "ALL" ||
        (this.tab() === "UNREAD" && !n.readAt) ||
        (this.tab() === "INTERVIEWS" && n.type.startsWith("INTERVIEW")) ||
        (this.tab() === "APPLICATIONS" && n.type.startsWith("APPLICATION")),
    );
  }
  read(n: Notice) {
    void this.run(async () => {
      const row = await this.api.send<Notice>(
        "POST",
        "/notifications/" + n.id + "/read",
      );
      this.notices.update((all) => all.map((x) => (x.id === row.id ? row : x)));
      this.api.unread.set(this.notices().filter((x) => !x.readAt).length);
    });
  }
  target(n: Notice) {
    return [
      n.targetType === "INTERVIEW" ? "/interviews" : "/applications",
      n.targetId,
    ];
  }
}
