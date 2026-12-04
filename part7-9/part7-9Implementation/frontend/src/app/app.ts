import { Component, inject, signal, OnInit, OnDestroy } from "@angular/core";
import {
  Router,
  RouterLink,
  RouterLinkActive,
  RouterOutlet,
  NavigationEnd,
} from "@angular/router";
import { Api } from "./core/api";
import { Glow } from "./shared/ui";
import { takeUntilDestroyed } from "@angular/core/rxjs-interop";
@Component({
  selector: "app-root",
  standalone: true,
  imports: [RouterLink, RouterLinkActive, RouterOutlet, Glow],
  templateUrl: "./app.html",
})
export class App implements OnInit, OnDestroy {
  readonly api = inject(Api);
  readonly menu = signal(false);
  readonly router = inject(Router);
  private poll?: ReturnType<typeof setTimeout>;
  private polling=false;
  private delay=30000;
  private stopped=false;
  constructor() {
    this.router.events.pipe(takeUntilDestroyed()).subscribe((e) => {
      if (e instanceof NavigationEnd) {
        this.menu.set(false);
        queueMicrotask(() =>
          document.querySelector<HTMLElement>("main h1")?.focus(),
        );
      }
    });
  }
  async ngOnInit() {
    await this.api.ready();
    await this.refresh();
    
    document.addEventListener("visibilitychange", this.visible);
    window.addEventListener("focus", this.visible);
  }
  private visible = () => {
    if (!document.hidden) void this.refresh();
  };
  async refresh() {
    if(this.polling||this.stopped)return;
    clearTimeout(this.poll);
    if (!this.api.user() || document.hidden){this.poll=setTimeout(()=>void this.refresh(),30000);return;}
    this.polling=true;
    try {
      const v = await this.api.get<{ count: number }>(
        "/notifications/unread-count",
      );
      this.api.unread.set(v.count);
      this.delay=30000;
    } catch {
      this.delay=Math.min(120000,this.delay*2);
    } finally {this.polling=false;if(!this.stopped)this.poll=setTimeout(()=>void this.refresh(),this.delay);}
  }
  closeMenu(){this.menu.set(false);document.querySelector<HTMLElement>(".menu-toggle")?.focus();}
  ngOnDestroy() {
    this.stopped=true;clearTimeout(this.poll);
    document.removeEventListener("visibilitychange", this.visible);
    window.removeEventListener("focus", this.visible);
  }
  async logout() {
    try {
      await this.api.logout();
    } catch {
      this.api.notify("Could not sign out. Please try again.");
    }
  }
}
