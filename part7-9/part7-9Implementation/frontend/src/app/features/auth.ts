import { Component, inject, signal } from "@angular/core";
import { ReactiveFormsModule, FormBuilder, Validators } from "@angular/forms";
import { Router, ActivatedRoute, RouterLink } from "@angular/router";
import { Page } from "../shared/page";
import { ErrorBanner, Glow } from "../shared/ui";
import { User } from "../core/models";
@Component({
  standalone: true,
  imports: [ReactiveFormsModule, RouterLink, ErrorBanner, Glow],
  templateUrl: "./auth.html",
})
export class Auth extends Page {
  private fb = inject(FormBuilder);
  private router = inject(Router);
  private route = inject(ActivatedRoute);
  readonly register = this.route.snapshot.url[0]?.path === "register";
  readonly reveal = signal(false);
  readonly form = this.fb.nonNullable.group({
    name: [""],
    email: ["", [Validators.required, Validators.email]],
    password: ["", [Validators.required, Validators.maxLength(72)]],
    role: ["CANDIDATE"],
  });
  constructor() {
    super();
    if (this.register) {
      this.form.controls.name.addValidators([
        Validators.required,
        Validators.maxLength(120),
      ]);
      this.form.controls.password.addValidators(Validators.minLength(10));
    }
  }
  submit() {
    this.form.markAllAsTouched();
    if (this.form.invalid) {
      this.error.set(
        "Please complete the required fields. Passwords must contain at least 10 characters when registering.",
      );
      return;
    }
    void this.run(async () => {
      const v = this.form.getRawValue();
      if (this.register) await this.api.send("POST", "/auth/register", v);
      const u = await this.api.send<User>("POST", "/auth/login", {
        email: v.email,
        password: v.password,
      });
      this.api.user.set(u);
      const target = this.route.snapshot.queryParamMap.get("returnUrl");
      await this.router.navigateByUrl(
        target?.startsWith("/") &&
          !target.startsWith("//") &&
          !target.startsWith("/login") &&
          !target.startsWith("/register")
          ? target
          : u.role === "RECRUITER"
            ? u.companyId
              ? "/recruiter/jobs"
              : "/recruiter/onboarding"
            : "/jobs",
      );
      this.api.notify(
        this.register
          ? "Welcome. Your account is ready."
          : "Welcome back, " + u.name.split(" ")[0] + ".",
      );
    });
  }
}
