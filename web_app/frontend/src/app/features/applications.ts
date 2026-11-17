import { Component, ChangeDetectorRef, inject, OnInit } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { ActivatedRoute, RouterLink } from '@angular/router';
import { Api, Application, Job } from '../core/api';
import { InterviewEditor } from '../shared/interview-editor';
import { DrawerModule } from 'primeng/drawer';
import { NgTemplateOutlet } from '@angular/common';
import { Confirm, ReadablePipe } from '../shared/ui';
@Component({
  standalone: true,
  imports: [
    CommonModule,
    FormsModule,
    RouterLink,
    InterviewEditor,
    DrawerModule,
    NgTemplateOutlet,
    ReadablePipe,
  ],
  template: ` <p class="eyebrow">
      {{ recruiter ? 'RECRUITMENT / APPLICATIONS' : 'APPLICATION DETAILS' }}
    </p>
    @if (error) {
      <p class="notice error" role="alert">
        {{ error }} <button class="link" (click)="load()">Reload</button>
      </p>
    }
    @if (loading) {
      <p>Loading applications…</p>
    } @else if (application) {
      <a [routerLink]="recruiter ? '/recruiter/applications' : '/candidate/applications'"
        >← Applications</a
      >
      <div class="heading-row">
        <div>
          <h1>{{ application.job.title }}</h1>
          <p class="lead">{{ application.job.company.name }} · {{ application.job.location }}</p>
        </div>
        <span class="badge" [attr.data-status]="application.status">{{
          application.status | readable
        }}</span>
      </div>
      @if (application.status === 'REJECTED' || application.status === 'WITHDRAWN') {
        <div class="notice" role="status">
          <strong>Application {{ application.status | readable }}</strong>
          <p>
            {{
              application.status === 'WITHDRAWN'
                ? 'This application is closed. Reapplication to this role is unavailable.'
                : 'This recruitment process has ended. Your application history remains available below.'
            }}
          </p>
        </div>
      } @else {
        <ol class="stages" aria-label="Recruitment progress">
          @for (s of stages; track s) {
            <li
              [class.active]="s === application.status"
              [class.completed]="stages.indexOf(s) < stages.indexOf(application.status)"
              [attr.aria-current]="s === application.status ? 'step' : null"
            >
              <span class="step-dot" aria-hidden="true">{{
                stages.indexOf(s) < stages.indexOf(application.status) ? '✓' : stages.indexOf(s) + 1
              }}</span
              ><span>{{ s | readable }}</span
              ><span class="sr-only">{{
                s === application.status
                  ? 'Current stage'
                  : stages.indexOf(s) < stages.indexOf(application.status)
                    ? 'Completed'
                    : 'Upcoming'
              }}</span>
            </li>
          }
        </ol>
      }
      <div class="split">
        <article>
          @if (recruiter) {
            <p class="eyebrow">SUBMITTED PROFILE</p>
            <h2>{{ application.submittedProfile?.['name'] }}</h2>
            <p>{{ application.submittedProfile?.['email'] }}</p>
            @for (key of profileKeys; track key) {
              @if (application.submittedProfile?.[key]) {
                <h3>{{ key | readable }}</h3>
                <p class="preserve">{{ application.submittedProfile?.[key] }}</p>
              }
            }
            @if (application.coverLetter) {
              <h3>Cover letter</h3>
              <p class="preserve">{{ application.coverLetter }}</p>
            }
          }
          <p class="eyebrow">APPLICATION STATUS HISTORY</p>
          <ol class="timeline">
            @for (h of application.history; track h.id) {
              <li>
                <time>{{ h.changedAt | date: 'mediumDate' }}</time>
                <div>
                  <h3>{{ h.newStatus | readable }}</h3>
                  <p class="muted">{{ h.actorName }} · {{ h.actorRole.toLowerCase() }}</p>
                  @if (h.reason) {
                    <p>{{ h.reason }}</p>
                  }
                </div>
              </li>
            }
          </ol>
        </article>
        <aside>
          <p class="eyebrow">APPLICATION DOCUMENTS</p>
          <p>
            <a [href]="'/api/cv/' + application.submittedCv?.id + '/download'"
              >{{ application.submittedCv?.originalName }} ↓</a
            >
          </p>
          <p class="muted">The profile and CV captured at submission are preserved.</p>
          <p class="eyebrow">INTERVIEW DETAILS</p>
          @for (i of application.interviews; track i.id) {
            <div class="interview-summary">
              <h3>{{ formatDate(i.startAt, i.displayZone) }}</h3>
              <p>
                {{ formatTime(i.startAt, i.displayZone) }}–{{
                  formatTime(i.endAt, i.displayZone)
                }}
                · {{ i.displayZone }}
              </p>
              <span class="badge" [attr.data-status]="i.status">{{ i.status | readable }}</span>
              <p><a [routerLink]="'/interviews/' + i.id">View interview →</a></p>
            </div>
          } @empty {
            <p class="muted">No interview scheduled yet.</p>
          }
          @if (recruiter && !terminal(application.status)) {
            <label
              >Reason (optional; candidate-visible)<textarea
                [(ngModel)]="reason"
                maxlength="1000"
                rows="2"
              ></textarea>
            </label>
            <div class="actions vertical">
              @for (s of targets(); track s) {
                <button
                  [class.secondary]="s === 'REJECTED'"
                  [disabled]="busy"
                  (click)="transition(s)"
                >
                  {{ s === 'REJECTED' ? 'Reject application' : 'Move to ' + s.toLowerCase() }} →
                </button>
              }
            </div>
            @if (application.status === 'INTERVIEW') {
              <button class="secondary" (click)="schedule = !schedule">
                {{ schedule ? 'Hide scheduling form' : 'Schedule interview' }}
              </button>
            }
          } @else if (!recruiter && !terminal(application.status)) {
            <button class="link danger" [disabled]="busy" (click)="withdraw()">
              Withdraw application
            </button>
          }
        </aside>
      </div>
      @if (schedule && recruiter && application.status === 'INTERVIEW') {
        <div class="paper">
          <app-interview-editor [applicationId]="application.id" (saved)="scheduled()" />
        </div>
      }
    } @else {
      <h1>{{ recruiter ? 'Applications' : 'My applications' }}</h1>
      <p class="lead">
        {{
          recruiter
            ? 'Review applications and move the right conversations forward.'
            : 'Follow the progress of your applications.'
        }}
      </p>
      <div class="toolbar application-filters">
        <label
          >Application stage<select
            aria-label="Filter application status"
            [(ngModel)]="status"
            (change)="load()"
          >
            <option value="">All stages</option>
            @for (s of allStatuses; track s) {
              <option [value]="s">{{ s | readable }}</option>
            }
          </select></label
        >
        @if (recruiter) {
          <label
            >Job opening<select
              aria-label="Filter job opening"
              [(ngModel)]="jobId"
              (change)="load()"
            >
              <option value="">All job openings</option>
              @for (j of companyJobs; track j.id) {
                <option [value]="j.id">{{ j.title }}</option>
              }
            </select></label
          >
        }
        @if (status || jobId) {
          <button class="link" (click)="status = ''; jobId = ''; load()">Clear filters</button>
        }
        <span class="results-count" role="status">{{ list.length }} applications</span>
      </div>
      <div class="recruiter-review" [class.has-preview]="recruiter && previewed">
        <div class="table-wrap responsive-table">
          <table>
            <caption class="sr-only">
              {{
                recruiter ? 'Company applicants' : 'Your applications'
              }}
            </caption>
            <thead>
              <tr>
                <th scope="col">{{ recruiter ? 'Applicant' : 'Company' }}</th>
                <th scope="col">Role</th>
                <th scope="col">Stage</th>
                <th scope="col">Applied</th>
                <th scope="col">Action</th>
              </tr>
            </thead>
            <tbody>
              @for (a of list; track a.id) {
                <tr [class.selected-row]="previewed?.id === a.id">
                  <td [attr.data-label]="recruiter ? 'Applicant' : 'Company'">
                    {{ recruiter ? a.candidateName : a.job.company.name }}
                  </td>
                  <td data-label="Role">{{ a.job.title }}</td>
                  <td data-label="Stage">
                    <span class="badge" [attr.data-status]="a.status">{{
                      a.status | readable
                    }}</span>
                  </td>
                  <td data-label="Applied">{{ a.submittedAt | date: 'mediumDate' }}</td>
                  <td data-label="Action">
                    @if (recruiter) {
                      <button
                        class="link"
                        [attr.aria-label]="'View applicant ' + a.candidateName"
                        [attr.aria-pressed]="previewed?.id === a.id"
                        (click)="preview(a.id, $event)"
                      >
                        View applicant →
                      </button>
                    } @else {
                      <a [routerLink]="'/applications/' + a.id">View application →</a>
                    }
                  </td>
                </tr>
              } @empty {
                <tr>
                  <td colspan="5" class="empty">
                    <h2>No applications here yet</h2>
                    <p>
                      {{
                        status || jobId
                          ? 'Try another stage or clear your filters.'
                          : recruiter
                            ? 'New applications will appear when candidates apply to your roles.'
                            : 'Explore job opportunities to submit your first application.'
                      }}
                    </p>
                    @if (!recruiter && !status) {
                      <a class="button" routerLink="/jobs">Explore opportunities</a>
                    }
                  </td>
                </tr>
              }
            </tbody>
          </table>
        </div>
        @if (recruiter && previewed) {
          <aside class="review-pane desktop-preview" aria-label="Selected applicant">
            <ng-container [ngTemplateOutlet]="previewContent" />
          </aside>
        }
      </div>
      <ng-template #previewContent>
        @if (previewed) {
          <p class="eyebrow">APPLICANT OVERVIEW</p>
          <h2>{{ previewed.candidateName }}</h2>
          <p class="muted">{{ previewed.job.title }}</p>
          <span class="badge" [attr.data-status]="previewed.status">{{
            previewed.status | readable
          }}</span>
          <h3>Professional summary</h3>
          <p>{{ previewed.submittedProfile?.['summary'] || 'No summary provided.' }}</p>
          <div class="document-card">
            <span class="eyebrow">SUBMITTED CV</span
            ><a [href]="'/api/cv/' + previewed.submittedCv?.id + '/download'"
              >{{ previewed.submittedCv?.originalName }} ↓</a
            >
          </div>
          <a class="button" [routerLink]="'/applications/' + previewed.id">{{ previewLabel() }} →</a
          ><small>View the full profile and history before taking the next step.</small>
        }
      </ng-template>
      <p-drawer
        [(visible)]="previewOpen"
        appendTo="body"
        (onHide)="restorePreviewFocus()"
        (onShow)="focusPreview()"
        header="Applicant overview"
        ariaCloseLabel="Close applicant overview"
        [pt]="{
          root: { role: 'dialog', 'aria-modal': 'true', 'aria-label': 'Applicant overview' },
        }"
        position="right"
        [blockScroll]="true"
        styleClass="applicant-drawer"
        ><ng-container [ngTemplateOutlet]="previewContent"
      /></p-drawer>
    }`,
})
export class ApplicationsPage implements OnInit {
  cdr = inject(ChangeDetectorRef);
  confirm = inject(Confirm);
  previewOpen = false;
  companyJobs: Job[] = [];
  api = inject(Api);
  route = inject(ActivatedRoute);
  recruiter = this.api.user()?.role === 'RECRUITER';
  application: Application | null = null;
  list: Application[] = [];
  previewed: Application | null = null;
  private previewTrigger: HTMLElement | null = null;
  focusPreview() {
    requestAnimationFrame(() =>
      document.querySelector<HTMLButtonElement>('.applicant-drawer button')?.focus(),
    );
  }
  restorePreviewFocus() {
    const trigger = this.previewTrigger;
    setTimeout(() => {
      if (!this.previewOpen && trigger?.isConnected) trigger.focus();
    }, 200);
  }
  async preview(id: number, event?: Event) {
    this.previewTrigger = (event?.currentTarget as HTMLElement) || null;
    try {
      this.previewed = await this.api.get<Application>('/applications/' + id);
      this.previewOpen = window.matchMedia('(max-width: 1100px)').matches;
    } catch (e) {
      this.error = this.api.error(e);
    } finally {
      this.cdr.markForCheck();
    }
  }
  previewLabel() {
    return (
      (
        {
          SUBMITTED: 'Review for screening',
          SCREENING: 'Review for interview',
          INTERVIEW: 'Review interview',
          OFFERED: 'Review hiring decision',
        } as Record<string, string>
      )[this.previewed?.status || ''] || 'View full application'
    );
  }
  loading = true;
  busy = false;
  schedule = false;
  error = '';
  reason = '';
  status = '';
  jobId = '';
  stages = ['SUBMITTED', 'SCREENING', 'INTERVIEW', 'OFFERED', 'HIRED'];
  allStatuses = [...this.stages, 'REJECTED', 'WITHDRAWN'];
  profileKeys = ['summary', 'skills', 'education', 'experience'];
  ngOnInit() {
    this.load();
  }
  terminal(s: string) {
    return ['HIRED', 'REJECTED', 'WITHDRAWN'].includes(s);
  }
  targets() {
    return (
      {
        SUBMITTED: ['SCREENING', 'REJECTED'],
        SCREENING: ['INTERVIEW', 'REJECTED'],
        INTERVIEW: ['OFFERED', 'REJECTED'],
        OFFERED: ['HIRED', 'REJECTED'],
      }[this.application!.status] || []
    );
  }
  formatDate(t: string, z: string) {
    return new Intl.DateTimeFormat('en-GB', { timeZone: z, dateStyle: 'medium' }).format(
      new Date(t),
    );
  }
  formatTime(t: string, z: string) {
    return new Intl.DateTimeFormat('en-GB', {
      timeZone: z,
      hour: '2-digit',
      minute: '2-digit',
    }).format(new Date(t));
  }
  async load() {
    this.loading = true;
    this.error = '';
    try {
      const id = this.route.snapshot.paramMap.get('id');
      if (this.recruiter && !id && !this.companyJobs.length)
        this.companyJobs = await this.api.get<Job[]>('/company/jobs');
      if (id) this.application = await this.api.get<Application>('/applications/' + id);
      else
        this.list = await this.api.get<Application[]>(
          (this.recruiter ? '/company/applications' : '/applications/mine') +
            '?' +
            new URLSearchParams({
              ...(this.status ? { status: this.status } : {}),
              ...(this.jobId ? { jobId: this.jobId } : {}),
            }),
        );
      if (!id && this.recruiter) {
        this.previewed = this.list.length
          ? await this.api.get<Application>('/applications/' + this.list[0].id)
          : null;
      }
    } catch (e) {
      this.error = this.api.error(e);
    } finally {
      this.loading = false;
      this.cdr.markForCheck();
    }
  }
  async transition(target: string) {
    if (
      target === 'REJECTED' &&
      !(await this.confirm.ask(
        'Reject this application?',
        'The candidate will be notified and scheduled interviews will be cancelled. This ends the application process.',
        'Reject application',
      ))
    )
      return;
    this.busy = true;
    this.error = '';
    try {
      this.application = await this.api.send(
        'PATCH',
        `/applications/${this.application!.id}/status`,
        { target, version: this.application!.version, reason: this.reason },
      );
      this.reason = '';
      await this.api.poll();
    } catch (e) {
      this.error = this.api.error(e);
    } finally {
      this.busy = false;
      this.cdr.markForCheck();
    }
  }
  async withdraw() {
    if (
      !(await this.confirm.ask(
        'Withdraw this application?',
        'Your application will close and scheduled interviews will be cancelled. You cannot reapply to this job.',
        'Withdraw application',
      ))
    )
      return;
    this.busy = true;
    this.error = '';
    try {
      this.application = await this.api.send(
        'POST',
        `/applications/${this.application!.id}/withdraw`,
        { version: this.application!.version },
      );
      await this.api.poll();
    } catch (e) {
      this.error = this.api.error(e);
    } finally {
      this.busy = false;
      this.cdr.markForCheck();
    }
  }
  async scheduled() {
    this.schedule = false;
    await this.load();
  }
}
