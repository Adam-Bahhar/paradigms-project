import {
  Component,
  Directive,
  ElementRef,
  HostListener,
  input,
  inject,
} from "@angular/core";
@Component({
  selector: "app-status",
  standalone: true,
  template: `<span class="status" [attr.data-status]="value()">{{
    pretty()
  }}</span>`,
})
export class Status {
  value = input("");
  pretty() {
    return this.value().toLowerCase().replaceAll("_", " ");
  }
}
@Component({
  selector: "app-error",
  standalone: true,
  template: `@if (message()) {
    <div class="error-banner" role="alert">
      <strong>We couldn’t complete that</strong>
      <p>{{ message() }}</p>
    </div>
  }`,
})
export class ErrorBanner {
  message = input("");
}
@Directive({ selector: "[appGlow]", standalone: true })
export class Glow {
  private el = inject(ElementRef<HTMLElement>);
  @HostListener("pointermove", ["$event"]) move(e: PointerEvent) {
    if (
      !matchMedia("(hover:hover) and (pointer:fine)").matches ||
      matchMedia("(prefers-reduced-motion:reduce)").matches
    )
      return;
    const rect = this.el.nativeElement.getBoundingClientRect();
    this.el.nativeElement.style.setProperty(
      "--pointer-x",
      `${e.clientX - rect.left}px`,
    );
    this.el.nativeElement.style.setProperty(
      "--pointer-y",
      `${e.clientY - rect.top}px`,
    );
  }
}
