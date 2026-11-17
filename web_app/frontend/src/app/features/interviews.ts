import { Component, ChangeDetectorRef, inject, OnInit } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { ActivatedRoute, RouterLink } from '@angular/router';
import { Api, Interview } from '../core/api';
import { InterviewEditor } from '../shared/interview-editor';
import { Confirm, ReadablePipe } from '../shared/ui';
@Component({
  standalone: true,
  imports: [CommonModule, FormsModule, RouterLink, InterviewEditor, ReadablePipe],
  template: `<p class="eyebrow">YOUR INTERVIEWS</p>
    <h1>{{ interview ? 'Interview details' : 'Interviews' }}</h1>
    @if (error) {
      <p class="notice error" role="alert">
        {{ error }} <button class="link" (click)="load()">Reload</button>
      </p>
    }
    @if (message) {
      <p class="notice" role="status">{{ message }}</p>
    }
    @if (loading) {
      <p>Loading interviews…</p>
    } @else if (interview) {
      <div class="split">
        <article>
          <h2>{{ dateInZone(interview.startAt, interview.displayZone) }}</h2>
          <p class="lead">
            {{ time(interview.startAt) }}–{{ time(interview.endAt) }} · {{ interview.displayZone }}
          </p>
          <span class="badge" [attr.data-status]="interview.status">{{
            interview.status | readable
          }}</span>
          <p>Interviewer: {{ interview.interviewer }}</p>
          <p>{{ interview.mode.replaceAll('_', ' ') }}</p>
          @if (interview.mode === 'ONLINE') {
            <a class="button" [href]="interview.meetingDetails" target="_blank" rel="noopener"
              >View meeting ↗</a
            >
          } @else {
            <p>{{ interview.meetingDetails }}</p>
          }
          <p><a [routerLink]="'/applications/' + interview.applicationId">View application →</a></p>
        </article>
        <aside>
          @if (recruiter) {
            @if (interview.status === 'SCHEDULED') {
              <button class="secondary" (click)="edit = !edit">
                {{ edit ? 'Hide editor' : 'Reschedule / edit' }}
              </button>
              <div class="actions">
                <button class="secondary" [disabled]="busy" (click)="action('cancel')">
                  Cancel interview</button
                ><button [disabled]="busy" (click)="action('complete')">Mark completed</button>
              </div>
            }
            @if (interview.status !== 'CANCELLED') {
              <label
                >Private recruiter feedback<textarea
                  [(ngModel)]="feedback"
                  maxlength="10000"
                  rows="5"
                ></textarea></label
              ><small
                >Visible only to your company's recruiters. Saved on completion, or updated after
                completion.</small
              >
              @if (interview.status === 'COMPLETED') {
                <button [disabled]="busy" (click)="action('feedback')">Save feedback</button>
              }
            }
          } @else {
            <p class="muted">
              Your schedule details appear here. Updates and reminders are delivered to your in-app
              inbox.
            </p>
          }
        </aside>
      </div>
      @if (edit && recruiter && interview.status === 'SCHEDULED') {
        <app-interview-editor
          [applicationId]="interview.applicationId"
          [existing]="interview"
          (saved)="edited()"
        />
      }
    } @else {
      <div class="table-wrap responsive-table">
        <table>
          <thead>
            <tr>
              <th>Interview</th>
              <th>Time zone</th>
              <th>Status</th>
              <th></th>
            </tr>
          </thead>
          <tbody>
            @for (i of list; track i.id) {
              <tr>
                <td data-label="Interview">
                  {{ dateInZone(i.startAt, i.displayZone) }} ·
                  {{ timeInZone(i.startAt, i.displayZone) }}
                </td>
                <td data-label="Time zone">{{ i.displayZone }}</td>
                <td data-label="Status">
                  <span class="badge" [attr.data-status]="i.status">{{ i.status | readable }}</span>
                </td>
                <td data-label="Action"><a [routerLink]="'/interviews/' + i.id">Details →</a></td>
              </tr>
            } @empty {
              <tr>
                <td colspan="4" class="empty">No interviews scheduled.</td>
              </tr>
            }
          </tbody>
        </table>
      </div>
    }`,
})
export class InterviewsPage implements OnInit {
  cdr = inject(ChangeDetectorRef);
  confirm = inject(Confirm);
  api = inject(Api);
  route = inject(ActivatedRoute);
  recruiter = this.api.user()?.role === 'RECRUITER';
  interview: Interview | null = null;
  list: Interview[] = [];
  loading = true;
  busy = false;
  edit = false;
  error = '';
  feedback = '';
  message = '';
  dateInZone(t: string, z: string) {
    return new Intl.DateTimeFormat('en-GB', { timeZone: z, dateStyle: 'long' }).format(new Date(t));
  }
  timeInZone(t: string, z: string) {
    return new Intl.DateTimeFormat('en-GB', { timeZone: z, timeStyle: 'short' }).format(
      new Date(t),
    );
  }
  ngOnInit() {
    this.load();
  }
  time(t: string) {
    return new Intl.DateTimeFormat('en-GB', {
      timeZone: this.interview!.displayZone,
      hour: '2-digit',
      minute: '2-digit',
    }).format(new Date(t));
  }
  async load() {
    this.loading = true;
    this.error = '';
    try {
      const id = this.route.snapshot.paramMap.get('id');
      if (id) {
        this.interview = await this.api.get<Interview>('/interviews/' + id);
        this.feedback = this.interview.privateFeedback || '';
      } else this.list = await this.api.get<Interview[]>('/interviews/mine');
    } catch (e) {
      this.error = this.api.error(e);
    } finally {
      this.loading = false;
      this.cdr.markForCheck();
    }
  }
  async action(action: string) {
    if (
      action === 'cancel' &&
      !(await this.confirm.ask(
        'Cancel this interview?',
        'The candidate will be notified. The application stage will remain unchanged.',
        'Cancel interview',
      ))
    )
      return;
    this.busy = true;
    this.error = '';
    try {
      this.interview = await this.api.send(
        action === 'feedback' ? 'PATCH' : 'POST',
        `/interviews/${this.interview!.id}/${action}`,
        { version: this.interview!.version, feedback: this.feedback },
      );
      this.message =
        action === 'feedback'
          ? 'Private feedback saved.'
          : action === 'complete'
            ? 'Interview marked as completed.'
            : 'Interview cancelled. The candidate has been notified.';
      await this.api.poll();
    } catch (e) {
      this.error = this.api.error(e);
    } finally {
      this.busy = false;
      this.cdr.markForCheck();
    }
  }
  async edited() {
    this.edit = false;
    this.message = 'Interview details updated. The candidate has been notified.';
    await this.load();
  }
}
