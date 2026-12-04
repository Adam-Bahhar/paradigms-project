import {
  Component,
  inject,
  signal,
  viewChild,
  HostListener,
} from "@angular/core";
import { ReactiveFormsModule, FormBuilder, Validators } from "@angular/forms";
import { ActivatedRoute, RouterLink } from "@angular/router";
import { takeUntilDestroyed } from "@angular/core/rxjs-interop";
import { Page } from "../shared/page";
import { ApplicationRecord, Interview, Company } from "../core/models";
import { ErrorBanner, Glow, Status } from "../shared/ui";
import { InterviewForm } from "../shared/interview-form";
@Component({
  standalone: true,
  imports: [
    ReactiveFormsModule,
    RouterLink,
    ErrorBanner,
    Glow,
    Status,
    InterviewForm,
  ],
  templateUrl: "./application-detail.html",
})
export class ApplicationDetail extends Page {
  private route = inject(ActivatedRoute);
  readonly application = signal<ApplicationRecord | null>(null);
  readonly interviews = signal<Interview[]>([]);
  readonly company = signal<Company | null>(null);
  readonly schedule = signal(false);
  readonly scheduler = viewChild(InterviewForm);
  readonly recruiter = this.api.user()?.role === "RECRUITER";
  readonly stages = ["SUBMITTED", "SCREENING", "INTERVIEW", "OFFERED", "HIRED"];
  readonly reason = inject(FormBuilder).nonNullable.control(
    "",
    Validators.maxLength(1000),
  );
  constructor() {
    super();
    this.route.paramMap.pipe(takeUntilDestroyed()).subscribe((p) => {
      this.schedule.set(false);
      this.load(p.get("id")!);
    });
  }
  load(id: string) {
    this.application.set(null);this.interviews.set([]);this.company.set(null);
    void this.run(async () => {
      const a = await this.api.get<ApplicationRecord>("/applications/" + id);
      this.application.set(a);
      const [all, c] = await Promise.all([
        this.api.get<Interview[]>("/interviews"),
        this.api.get<Company>("/companies/" + a.companyId),
      ]);
      this.interviews.set(all.filter((i) => i.applicationId === a.id));
      this.company.set(c);
    });
  }
  next() {
    const a = this.application();
    return a ? this.stages[this.stages.indexOf(a.status) + 1] : null;
  }
  terminal() {
    return ["HIRED", "REJECTED", "WITHDRAWN"].includes(
      this.application()?.status ?? "",
    );
  }
  unresolved() {
    return this.interviews().some((i) => i.status === "SCHEDULED");
  }
  reached(stage: string) {
    const a = this.application();
    return !!a?.history?.some((h) => h.toStatus === stage);
  }
  change(status: string) {
    const a = this.application();
    if (!a) return;
    if (this.reason.invalid) {
      this.error.set("Keep the reason within 1,000 characters.");
      return;
    }
    if (
      ["REJECTED", "WITHDRAWN"].includes(status) &&
      !confirm(
        (status === "WITHDRAWN"
          ? "Withdraw your application?"
          : "Reject this application?") +
          " This is final, and scheduled interviews will be cancelled.",
      )
    )
      return;
    void this.run(async () => {
      const updated = await this.api.send<ApplicationRecord>(
        "POST",
        "/applications/" + a.id + (this.recruiter ? "/status" : "/withdraw"),
        { status, reason: this.reason.value, version: a.version },
      );
      this.application.set(updated);
      this.interviews.set(
        (await this.api.get<Interview[]>("/interviews")).filter(
          (i) => i.applicationId === a.id,
        ),
      );
      this.reason.reset("");
      this.api.notify("Application stage updated.");
    });
  }
  scheduled(i: Interview) {
    this.interviews.update((all) => [...all, i]);
    this.schedule.set(false);
  }
  dirty() {
    return this.reason.dirty || (this.scheduler()?.dirty() ?? false);
  }
  @HostListener("window:beforeunload", ["$event"]) unload(
    e: BeforeUnloadEvent,
  ) {
    if (this.dirty()) e.preventDefault();
  }
}
