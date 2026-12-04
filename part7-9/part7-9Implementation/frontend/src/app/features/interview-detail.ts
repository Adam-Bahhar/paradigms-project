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
import { Interview } from "../core/models";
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
  templateUrl: "./interview-detail.html",
})
export class InterviewDetail extends Page {
  private route = inject(ActivatedRoute);
  readonly interview = signal<Interview | null>(null);
  readonly editing = signal(false);
  readonly editor = viewChild(InterviewForm);
  readonly recruiter = this.api.user()?.role === "RECRUITER";
  readonly feedback = inject(FormBuilder).nonNullable.control(
    "",
    Validators.maxLength(16000),
  );
  constructor() {
    super();
    this.route.paramMap.pipe(takeUntilDestroyed()).subscribe(
      (p) =>
        void this.run(async () => {
          this.interview.set(null);
          this.feedback.reset("");
          this.editing.set(false);
          this.patch(
            await this.api.get<Interview>("/interviews/" + p.get("id")),
          );
        }),
    );
  }
  patch(i: Interview) {
    this.interview.set(i);
    this.feedback.setValue(i.feedback ?? "");
    this.feedback.markAsPristine();
  }
  saved(i: Interview) {
    this.patch(i);
    this.editing.set(false);
  }
  canComplete() {
    return new Date(this.interview()?.startsAt ?? "") <= new Date();
  }
  dirty() {
    return this.feedback.dirty || (this.editor()?.dirty() ?? false);
  }
  @HostListener("window:beforeunload", ["$event"]) unload(
    e: BeforeUnloadEvent,
  ) {
    if (this.dirty()) e.preventDefault();
  }
  action(action: string) {
    const i = this.interview();
    if (!i || this.feedback.invalid) return;
    if (
      action === "CANCEL" &&
      !confirm(
        "Cancel this interview? The candidate will receive an in-app update.",
      )
    )
      return;
    void this.run(async () => {
      this.patch(
        await this.api.send<Interview>(
          "POST",
          "/interviews/" + i.id + "/actions",
          {
            action,
            feedback: action === "FEEDBACK" ? this.feedback.value : null,
            version: i.version,
          },
        ),
      );
      this.api.notify(
        action === "FEEDBACK"
          ? "Private feedback saved."
          : "Interview updated.",
      );
    });
  }
}
