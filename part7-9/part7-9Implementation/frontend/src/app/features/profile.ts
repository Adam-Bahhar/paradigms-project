import { Component, inject, signal, HostListener } from "@angular/core";
import { ReactiveFormsModule, FormBuilder, Validators } from "@angular/forms";
import { Page } from "../shared/page";
import { Profile, Cv } from "../core/models";
import { ErrorBanner, Glow } from "../shared/ui";
@Component({
  standalone: true,
  imports: [ReactiveFormsModule, ErrorBanner, Glow],
  templateUrl: "./profile.html",
})
export class ProfilePage extends Page {
  readonly profile = signal<Profile | null>(null);
  private fb = inject(FormBuilder);
  readonly form = this.fb.nonNullable.group({
    name: ["", [Validators.required, Validators.maxLength(120)]],
    summary: ["", Validators.maxLength(16000)],
    skills: ["", Validators.maxLength(16000)],
    education: ["", Validators.maxLength(16000)],
    experience: ["", Validators.maxLength(16000)],
    version: [0],
  });
  constructor() {
    super();
    void this.run(async () =>
      this.patch(await this.api.get<Profile>("/candidate/profile")),
    );
  }
  patch(p: Profile) {
    this.profile.set(p);
    this.form.patchValue({
      name: p.name,
      summary: p.summary ?? "",
      skills: p.skills ?? "",
      education: p.education ?? "",
      experience: p.experience ?? "",
      version: p.version,
    });
    this.form.markAsPristine();
  }
  dirty() {
    return this.form.dirty;
  }
  @HostListener("window:beforeunload", ["$event"]) unload(
    e: BeforeUnloadEvent,
  ) {
    if (this.dirty()) e.preventDefault();
  }
  save() {
    this.form.markAllAsTouched();
    if (this.form.invalid) {
      this.error.set(
        "Please enter your name and keep each section within 16,000 characters.",
      );
      return;
    }
    void this.run(async () => {
      this.patch(
        await this.api.send<Profile>(
          "PUT",
          "/candidate/profile",
          this.form.getRawValue(),
        ),
      );
      await this.api.refreshUser();
      this.api.notify("Your profile has been saved.");
    });
  }
  upload(event: Event) {
    const input = event.target as HTMLInputElement;
    const file = input.files?.[0];
    if (!file) return;
    if (
      file.size > 5 * 1024 * 1024 ||
      !file.name.toLowerCase().endsWith(".pdf")
    ) {
      this.error.set("Choose a PDF no larger than 5 MiB.");
      input.value = "";
      return;
    }
    void this.run(async () => {
      const body = new FormData();
      body.append("file", file);
      const result = await this.api.send<{ cv: Cv; profileVersion: number }>(
        "POST",
        "/candidate/cv",
        body,
      );
      this.profile.update((p) =>
        p ? { ...p, cv: result.cv, version: result.profileVersion } : p,
      );
      this.form.controls.version.setValue(result.profileVersion);
      input.value = "";
      this.api.notify(
        "Your CV has been uploaded. Unsaved profile edits are still here.",
      );
    });
  }
}
