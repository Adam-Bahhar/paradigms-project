import { Component, ChangeDetectorRef, inject, input, output, computed } from '@angular/core';
import { Api, Interview } from '../core/api';
import { FormPanel, Field } from './form-panel';
import { Temporal } from '@js-temporal/polyfill';
export function zonedInstant(local: string, zone: string, choice: string): string {
  return Temporal.PlainDateTime.from(local)
    .toZonedDateTime(zone, {
      disambiguation: (choice || 'reject') as 'reject' | 'earlier' | 'later',
    })
    .toInstant()
    .toString();
}
@Component({
  selector: 'app-interview-editor',
  standalone: true,
  imports: [FormPanel],
  template: `<h2>{{ existing() ? 'Update interview' : 'Schedule interview' }}</h2>
    <p class="muted">
      Enter the interview time in the selected time zone. Scheduling is separate from the
      application stage update.
    </p>
    @if (error) {
      <p class="notice error" role="alert">{{ error }}</p>
    }
    <app-form-panel
      [fields]="fields"
      [values]="values()"
      [busy]="busy"
      button="Save interview"
      (submitted)="save($event)"
    />`,
})
export class InterviewEditor {
  cdr = inject(ChangeDetectorRef);
  api = inject(Api);
  applicationId = input.required<number>();
  existing = input<Interview | null>(null);
  saved = output<void>();
  busy = false;
  error = '';
  fields: Field[] = [
    { key: 'start', label: 'Start (local time)', type: 'datetime-local', required: true },
    { key: 'end', label: 'End (local time)', type: 'datetime-local', required: true },
    {
      key: 'displayZone',
      label: 'Time zone',
      required: true,
      hint: 'For example Europe/Bucharest or UTC. Dates and times use this zone.',
    },
    {
      key: 'offsetChoice',
      label: 'Daylight-saving time preference',
      type: 'select',
      options: ['reject', 'earlier', 'later'],
      hint: 'Reject ambiguous times by default; choose earlier/later only if the clock time occurs twice.',
    },
    {
      key: 'mode',
      label: 'Interview mode',
      type: 'select',
      required: true,
      options: ['ONLINE', 'IN_PERSON'],
    },
    { key: 'meetingDetails', label: 'Meeting URL or location', required: true, max: 1000 },
    {
      key: 'interviewerRecruiterId',
      label: 'Interviewer recruiter ID (optional)',
      type: 'number',
      hint: 'Leave blank to assign yourself. Must belong to the same company.',
    },
  ];
  values = computed(() => {
    const i = this.existing();
    return i
      ? {
          start: Temporal.Instant.from(i.startAt)
            .toZonedDateTimeISO(i.displayZone)
            .toPlainDateTime()
            .toString()
            .slice(0, 16),
          end: Temporal.Instant.from(i.endAt)
            .toZonedDateTimeISO(i.displayZone)
            .toPlainDateTime()
            .toString()
            .slice(0, 16),
          displayZone: i.displayZone,
          offsetChoice: 'reject',
          mode: i.mode,
          meetingDetails: i.meetingDetails,
          interviewerRecruiterId: i.interviewerRecruiterId,
        }
      : { displayZone: 'Europe/Bucharest', offsetChoice: 'reject', mode: 'ONLINE' };
  });
  async save(v: any) {
    this.busy = true;
    this.error = '';
    try {
      const body = {
        startAt: zonedInstant(v.start, v.displayZone, v.offsetChoice),
        endAt: zonedInstant(v.end, v.displayZone, v.offsetChoice),
        displayZone: v.displayZone,
        mode: v.mode,
        meetingDetails: v.meetingDetails,
        interviewerRecruiterId: v.interviewerRecruiterId || null,
        version: this.existing()?.version,
      };
      await this.api.send(
        this.existing() ? 'PUT' : 'POST',
        this.existing()
          ? '/interviews/' + this.existing()!.id
          : '/applications/' + this.applicationId() + '/interviews',
        body,
      );
      this.saved.emit();
    } catch (e: any) {
      this.error =
        e instanceof RangeError
          ? 'This local time or zone is invalid or ambiguous. Check the zone and daylight-saving choice.'
          : this.api.error(e);
    } finally {
      this.busy = false;
      this.cdr.markForCheck();
    }
  }
}
