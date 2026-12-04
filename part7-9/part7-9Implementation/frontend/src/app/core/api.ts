import { Injectable, signal, inject } from "@angular/core";
import { Router } from "@angular/router";
import { ApiError, ApiErrorBody, User } from "./models";
@Injectable({ providedIn: "root" })
export class Api {
  readonly user = signal<User | null>(null);
  readonly toast = signal("");
  readonly unread = signal(0);
  private router = inject(Router);
  private boot?: Promise<void>;
  private timer?: ReturnType<typeof setTimeout>;
  ready() {
    return (this.boot ??= this.refreshUser());
  }
  async refreshUser() {
    try {
      this.user.set(await this.get<User>("/auth/me"));
    } catch {
      this.user.set(null);
    }
  }
  notify(message: string) {
    clearTimeout(this.timer);
    this.toast.set(message);
    this.timer = setTimeout(() => this.toast.set(""), 6000);
  }
  async get<T>(path: string): Promise<T> {
    return this.request<T>("GET", path);
  }
  async send<T>(method: string, path: string, body?: unknown): Promise<T> {
    return this.request<T>(method, path, body);
  }
  private async request<T>(
    method: string,
    path: string,
    body?: unknown,
  ): Promise<T> {
    const headers: Record<string, string> = {};
    if (method !== "GET") {
      const res = await fetch("/api/auth/csrf", { credentials: "same-origin", signal: AbortSignal.timeout(15000) });
      if (!res.ok)
        throw new ApiError(res.status, {
          code: "CSRF_UNAVAILABLE",
          message: "Unable to establish a secure connection. Please retry.",
        });
      const token = (await res.json()) as { token: string; headerName: string };
      headers[token.headerName] = token.token;
    }
    if (body !== undefined && !(body instanceof FormData))
      headers["Content-Type"] = "application/json";
    let res: Response;
    try {
      res = await fetch("/api" + path, {
        method,
        headers,
        credentials: "same-origin",
        signal: AbortSignal.timeout(15000),
        body:
          body === undefined
            ? undefined
            : body instanceof FormData
              ? body
              : JSON.stringify(body),
      });
    } catch {
      throw new ApiError(0, {
        code: "NETWORK",
        message:
          "We cannot reach the server. Check your connection and try again.",
      });
    }
    if (!res.ok) {
      let error: ApiErrorBody;
      try {
        error = await res.json();
      } catch {
        error = {
          code: "REQUEST_FAILED",
          message: "This action could not be completed. Please retry.",
        };
      }
      if (res.status === 401) {
        const hadUser = this.user() !== null;
        this.user.set(null);
        this.unread.set(0);
        if (hadUser) {
          this.notify("Your session ended. Please sign in again.");
          void this.router.navigate(["/login"], {
            queryParams: { returnUrl: this.router.url },
          });
        }
      }
      throw new ApiError(res.status, error);
    }
    return (await res.json()) as T;
  }
  async logout() {
    await this.send("POST", "/auth/logout");
    this.user.set(null);
    this.unread.set(0);
    this.notify("You have signed out.");
    await this.router.navigateByUrl("/jobs");
  }
}
