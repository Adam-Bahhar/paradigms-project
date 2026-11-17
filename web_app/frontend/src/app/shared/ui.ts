import { Component, Injectable, Pipe, PipeTransform, inject, input } from '@angular/core';
import { ConfirmationService } from 'primeng/api';
import {
  LucideMenu,
  LucideBriefcase,
  LucideBuilding2,
  LucideUsers,
  LucideCalendar,
  LucideBell,
  LucideUser,
  LucideFileText,
  LucideLogOut,
} from '@lucide/angular';

export function readable(value: string | null | undefined): string {
  return (value || '')
    .toLowerCase()
    .replaceAll('_', ' ')
    .replace(/\b\w/g, (c) => c.toUpperCase());
}

@Pipe({ name: 'readable', standalone: true })
export class ReadablePipe implements PipeTransform {
  transform(value: string | null | undefined) {
    return readable(value);
  }
}

@Component({
  selector: 'app-icon',
  standalone: true,
  imports: [
    LucideMenu,
    LucideBriefcase,
    LucideBuilding2,
    LucideUsers,
    LucideCalendar,
    LucideBell,
    LucideUser,
    LucideFileText,
    LucideLogOut,
  ],
  template: `@switch (name()) {
    @case ('menu') {
      <svg lucideMenu aria-hidden="true"></svg>
    }
    @case ('company') {
      <svg lucideBuilding2 aria-hidden="true"></svg>
    }
    @case ('jobs') {
      <svg lucideBriefcase aria-hidden="true"></svg>
    }
    @case ('applications') {
      <svg lucideUsers aria-hidden="true"></svg>
    }
    @case ('interviews') {
      <svg lucideCalendar aria-hidden="true"></svg>
    }
    @case ('inbox') {
      <svg lucideBell aria-hidden="true"></svg>
    }
    @case ('profile') {
      <svg lucideFileText aria-hidden="true"></svg>
    }
    @case ('logout') {
      <svg lucideLogOut aria-hidden="true"></svg>
    }
    @default {
      <svg lucideUser aria-hidden="true"></svg>
    }
  }`,
})
export class Icon {
  name = input('account');
}

@Injectable({ providedIn: 'root' })
export class Confirm {
  private service = inject(ConfirmationService);
  ask(header: string, message: string, acceptLabel: string): Promise<boolean> {
    return new Promise((resolve) =>
      this.service.confirm({
        header,
        message,
        acceptLabel,
        rejectLabel: 'Keep unchanged',
        defaultFocus: 'reject',
        accept: () => resolve(true),
        reject: () => resolve(false),
        closeOnEscape: true,
        dismissableMask: false,
      }),
    );
  }
}
