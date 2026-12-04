import { Directive, inject, signal, DestroyRef } from "@angular/core";
import { Api } from "../core/api";
import { ApiError, label, date, salary } from "../core/models";
@Directive()
export abstract class Page {
  readonly api = inject(Api);
  readonly destroyRef = inject(DestroyRef);
  readonly loading = signal(false);
  readonly error = signal("");
  readonly fields = signal<Record<string, string>>({});
  readonly label = label;
  readonly date = date;
  readonly salary = salary;
  async run(task: () => Promise<void>) {
    this.loading.set(true);
    this.error.set("");
    this.fields.set({});
    try {
      await task();
    } catch (e) {
      this.error.set(e instanceof Error ? e.message : "Please try again.");
      if (e instanceof ApiError) this.fields.set(e.body.fieldErrors ?? {});
    } finally {
      this.loading.set(false);
    }
  }
}
