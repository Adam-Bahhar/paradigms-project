import { Component, inject, input, output, effect } from "@angular/core";
import { ReactiveFormsModule, FormBuilder, Validators } from "@angular/forms";
import { Page } from "./page";
import { ErrorBanner, Glow } from "./ui";
import { Interview } from "../core/models";
import { localZone, localInput, wallTime } from "../core/time";
@Component({
  selector: "app-interview-form",
  standalone: true,
  imports: [ReactiveFormsModule, ErrorBanner, Glow],
  templateUrl: "./interview-form.html",
})
export class InterviewForm extends Page {
  readonly applicationId = input.required<number>();
  readonly interview = input<Interview | null>(null);
  readonly saved = output<Interview>();
  readonly cancelled = output<void>();
  readonly form = inject(FormBuilder).nonNullable.group({
    startsAt: ["", Validators.required],
    endsAt: ["", Validators.required],
    timeZone: [localZone(), Validators.required],
    mode: ["ONLINE", Validators.required],
    details: ["", [Validators.required, Validators.maxLength(500)]],
    disambiguation: ["reject" as "reject" | "earlier" | "later"],
  });
  constructor() {
    super();
    effect(() => {
      const i = this.interview();
      if (i) {
        this.form.patchValue({
          startsAt: localInput(i.startsAt, i.timeZone),
          endsAt: localInput(i.endsAt, i.timeZone),
          timeZone: i.timeZone,
          mode: i.mode,
          details: i.details,
        });
        this.form.markAsPristine();
      }
    });
  }
  dirty() {
    return this.form.dirty;
  }
  submit() {
    this.form.markAllAsTouched();
    if (this.form.invalid) {
      this.error.set(
        "Complete the interview time, time zone and meeting details.",
      );
      return;
    }
    void this.run(async () => {
      const v = this.form.getRawValue();
      let startsAt: string, endsAt: string;
      try {
        startsAt = wallTime(v.startsAt, v.timeZone, v.disambiguation);
        endsAt = wallTime(v.endsAt, v.timeZone, v.disambiguation);
      } catch (e) {
        throw new Error(
          e instanceof Error && e.message.includes("does not exist")
            ? e.message
            : "Check the time zone. If the clocks repeat this time, choose the earlier or later occurrence below.",
        );
      }
      if (
        new Date(startsAt) <= new Date() ||
        new Date(endsAt) <= new Date(startsAt)
      )
        throw new Error("Choose a future start and an end after the start.");
      const i = this.interview();
      const result = await this.api.send<Interview>(
        i ? "PUT" : "POST",
        i
          ? "/interviews/" + i.id
          : "/applications/" + this.applicationId() + "/interviews",
        {
          startsAt,
          endsAt,
          timeZone: v.timeZone,
          mode: v.mode,
          details: v.details,
          version: i?.version ?? 0,
        },
      );
      this.form.markAsPristine();
      this.api.notify(
        i ? "Interview details updated." : "Interview scheduled.",
      );
      this.saved.emit(result);
    });
  }
}
