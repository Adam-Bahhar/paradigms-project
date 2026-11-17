import { Component, ChangeDetectorRef, inject, OnInit } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { ActivatedRoute, RouterLink, Router } from '@angular/router';
import { Api, Job } from '../core/api';
import { FormPanel, Field } from '../shared/form-panel';
import { ReadablePipe, Confirm } from '../shared/ui';
@Component({
  standalone: true,
  imports: [CommonModule, FormsModule, RouterLink, FormPanel, ReadablePipe],
  template: `
    <p class="eyebrow">{{ manage ? 'COMPANY / JOBS' : 'JOBS' }}</p>
    @if (error) {
      <p class="notice error" role="alert">{{ error }}</p>
    }
    @if (message) {
      <p class="notice" role="status">{{ message }}</p>
    }
    @if (loading) {
      <p class="loading">Loading opportunities…</p>
    } @else if (edit) {
      <h1>{{ job?.id ? 'Edit job opening' : 'Create a job opening' }}</h1>
      <p class="muted">
        Save a draft first. Publication requires all role details and a future deadline.
      </p>
      <div class="paper job-editor">
        <app-form-panel
          [fields]="fields"
          [values]="values"
          [busy]="busy"
          [button]="job?.id ? 'Save changes' : 'Save draft'"
          (submitted)="save($event)"
        />
      </div>
    } @else if (job) {
      <a routerLink="/jobs">← Opportunities</a>
      <div class="heading-row">
        <div>
          <h1>{{ job.title }}</h1>
          <p class="lead">
            <a [routerLink]="'/companies/' + job.company.id">{{ job.company.name }}</a> ·
            {{ job.location }}
          </p>
        </div>
        <span class="badge" [attr.data-status]="job.status">{{ job.status | readable }}</span>
      </div>
      <div class="split">
        <article>
          <h2>The opportunity</h2>
          <p class="preserve">{{ job.description }}</p>
          <h2>What you bring</h2>
          <p class="preserve">{{ job.requirements }}</p>
        </article>
        <aside>
          <p class="eyebrow">AT A GLANCE</p>
          <p>{{ job.employmentType | readable }}</p>
          <p>Apply before {{ job.deadline | date: 'medium' }}</p>
          @if (job.salaryMin != null) {
            <p>{{ job.salaryMin | number }}–{{ job.salaryMax | number }} EUR / month, gross</p>
          }
          @if (api.user()?.role === 'CANDIDATE' && job.available) {
            <label
              >Cover letter (optional)<textarea
                [(ngModel)]="cover"
                maxlength="10000"
                rows="5"
              ></textarea></label
            ><button [disabled]="busy" (click)="apply()">Submit application →</button
            ><small>Your current profile and PDF CV will be submitted.</small>
          } @else if (!api.user()) {
            <a class="button" routerLink="/login">Sign in to apply</a>
          }
        </aside>
      </div>
    } @else {
      <div class="heading-row">
        <div>
          <h1>{{ manage ? 'Company jobs' : 'Job opportunities' }}</h1>
          <p class="lead">
            {{
              manage
                ? 'Create and manage roles for your company.'
                : 'Explore positions that match your experience.'
            }}
          </p>
        </div>
        @if (manage) {
          <a class="button" routerLink="/recruiter/jobs/new">Create a role →</a>
        }
      </div>
      @if (!manage) {
        <form class="search-bar" (ngSubmit)="load()">
          <label for="job-keyword">Search opportunities</label>
          <div class="search-controls">
            <input
              id="job-keyword"
              aria-label="Keyword"
              name="keyword"
              [(ngModel)]="keyword"
              placeholder="Job title or skill, e.g. Java"
            /><button>Search</button>
          </div>
        </form>
      }
      <div class="jobs-layout" [class.manage-layout]="manage">
        @if (!manage) {
          <div class="filter-panel">
            <button
              class="secondary filter-toggle"
              [attr.aria-expanded]="filtersOpen"
              aria-controls="job-filters"
              (click)="filtersOpen = !filtersOpen"
            >
              Filters ({{ filterCount() }})
              <span aria-hidden="true">{{ filtersOpen ? '−' : '+' }}</span>
            </button>
            <form
              id="job-filters"
              class="toolbar job-filters"
              [class.filters-open]="filtersOpen"
              (ngSubmit)="load(); filtersOpen = false"
            >
              <h2>Refine your search</h2>
              <label
                >Location<input
                  aria-label="Location"
                  [(ngModel)]="location"
                  name="location"
                  placeholder="City or remote"
              /></label>
              <label
                >Employment type<select aria-label="Employment type" [(ngModel)]="type" name="type">
                  <option value="">All employment types</option>
                  @for (t of types; track t) {
                    <option [value]="t">{{ t | readable }}</option>
                  }
                </select></label
              >
              <button class="secondary">Apply filters</button>
              <button type="button" class="link" (click)="clear()">Clear</button>
            </form>
          </div>
        }
        <div class="directory-layout">
          <div>
            <div class="results-heading">
              <p role="status">
                {{ jobs.length }} {{ manage ? 'company roles' : 'open positions' }}
              </p>
              @if (!manage) {
                <label
                  >Sort by<select aria-label="Sort jobs" [(ngModel)]="sort" (change)="load()">
                    <option value="NEWEST">Newest first</option>
                    <option value="DEADLINE">Deadline soonest</option>
                  </select></label
                >
              }
            </div>
            @if (!manage && activeFilters.length) {
              <div class="filter-chips" aria-label="Active filters">
                @for (f of activeFilters; track f.key) {
                  <button
                    class="filter-chip"
                    [attr.aria-label]="'Remove ' + f.label + ' filter'"
                    (click)="removeFilter(f.key)"
                  >
                    {{ f.label }}: {{ f.value }} <span aria-hidden="true">×</span>
                  </button>
                }
                <button class="link" (click)="clear()">Clear all</button>
              </div>
            }
            @for (j of jobs; track j.id) {
              <article class="job-row" (mouseenter)="selected = j">
                <div>
                  <a
                    class="role-title"
                    [routerLink]="manage ? '/recruiter/jobs/' + j.id + '/edit' : '/jobs/' + j.id"
                    >{{ j.title }}</a
                  >
                  <p class="muted">{{ j.company.name }}</p>
                </div>
                <div>
                  {{ j.location || 'Draft' }}<small>{{ j.employmentType | readable }}</small>
                </div>
                <div>
                  <small>{{ manage ? (j.status | readable) : 'Apply by' }}</small
                  >{{ j.deadline | date: 'MMM d, y' }}
                </div>
                <div class="actions">
                  @if (manage) {
                    <a [routerLink]="'/recruiter/jobs/' + j.id + '/edit'">Edit</a>
                    @if (j.status === 'DRAFT') {
                      <button class="link" [disabled]="busy" (click)="action(j, 'publish')">
                        Publish
                      </button>
                    }
                    @if (j.status === 'PUBLISHED') {
                      <button class="link" [disabled]="busy" (click)="action(j, 'close')">
                        Close
                      </button>
                    }
                  } @else {
                    <a [routerLink]="'/jobs/' + j.id">View role →</a>
                  }
                </div>
              </article>
            } @empty {
              <div class="empty">
                <h2>No roles found.</h2>
                <p>Try different filters, or come back soon.</p>
              </div>
            }
          </div>
        </div>
      </div>
    }
  `,
})
export class JobsPage implements OnInit {
  cdr = inject(ChangeDetectorRef);
  confirm = inject(Confirm);
  filtersOpen = false;
  activeFilters: { key: string; label: string; value: string }[] = [];
  filterCount() {
    return [this.location, this.type].filter(Boolean).length;
  }
  removeFilter(key: string) {
    if (key === 'keyword') this.keyword = '';
    if (key === 'location') this.location = '';
    if (key === 'type') this.type = '';
    this.load();
  }
  api = inject(Api);
  route = inject(ActivatedRoute);
  router = inject(Router);
  jobs: Job[] = [];
  job: Job | null = null;
  selected: Job | null = null;
  loading = true;
  busy = false;
  error = '';
  message = '';
  keyword = '';
  location = '';
  type = '';
  sort = 'NEWEST';
  cover = '';
  values: any = {};
  types = ['FULL_TIME', 'PART_TIME', 'CONTRACT', 'INTERNSHIP'];
  manage = false;
  edit = false;
  fields: Field[] = [
    { key: 'title', label: 'Role title', section: 'Role details', required: true, max: 150 },
    { key: 'location', label: 'Location', max: 150 },
    { key: 'employmentType', label: 'Employment type', type: 'select', options: this.types },
    {
      key: 'deadline',
      label: 'Application deadline',
      type: 'datetime-local',
      hint:
        'Your local time zone: ' +
        Intl.DateTimeFormat().resolvedOptions().timeZone +
        '. Required to publish.',
    },
    {
      key: 'salaryMin',
      label: 'Minimum salary (EUR)',
      type: 'number',
      section: 'Compensation',
      hint: 'Monthly gross salary. Leave both amounts blank if undisclosed.',
    },
    { key: 'salaryMax', label: 'Maximum salary (EUR)', type: 'number' },
    {
      key: 'description',
      label: 'Description',
      type: 'textarea',
      max: 10000,
      section: 'Description and requirements',
      rows: 5,
    },
    { key: 'requirements', label: 'Requirements', type: 'textarea', max: 10000 },
  ];
  ngOnInit() {
    const path = this.route.snapshot.routeConfig?.path || '';
    this.manage = path.startsWith('recruiter/');
    this.edit = path.endsWith('/edit') || path.endsWith('/new');
    this.load();
  }
  async load() {
    this.loading = true;
    this.error = '';
    try {
      const id = this.route.snapshot.paramMap.get('id');
      if (id) {
        this.job = await this.api.get<Job>('/jobs/' + id);
        this.values = {
          ...this.job,
          deadline: this.job.deadline ? this.localDateTime(this.job.deadline) : '',
        };
      } else if (!this.edit) {
        this.jobs = await this.api.get<Job[]>(
          this.manage
            ? '/company/jobs'
            : '/jobs?' +
                new URLSearchParams({
                  keyword: this.keyword,
                  location: this.location,
                  employmentType: this.type,
                  sort: this.sort,
                }),
        );
        this.selected = this.jobs[0] || null;
        this.activeFilters = [
          { key: 'keyword', label: 'Keyword', value: this.keyword },
          { key: 'location', label: 'Location', value: this.location },
          { key: 'type', label: 'Employment', value: this.type.toLowerCase().replaceAll('_', ' ') },
        ].filter((f) => !!f.value);
      }
    } catch (e) {
      this.error = this.api.error(e);
    } finally {
      this.loading = false;
      this.cdr.markForCheck();
    }
  }
  clear() {
    this.keyword = '';
    this.location = '';
    this.type = '';
    this.sort = 'NEWEST';
    this.load();
  }
  localDateTime(instant: string) {
    const date = new Date(instant);
    return new Date(date.getTime() - date.getTimezoneOffset() * 60000).toISOString().slice(0, 16);
  }
  async save(v: any) {
    this.busy = true;
    this.error = '';
    try {
      const body = {
        ...v,
        deadline: v.deadline ? new Date(v.deadline).toISOString() : null,
        salaryMin: v.salaryMin === '' ? null : v.salaryMin,
        salaryMax: v.salaryMax === '' ? null : v.salaryMax,
        version: this.job?.version,
      };
      await this.api.send(
        this.job ? 'PUT' : 'POST',
        this.job ? '/jobs/' + this.job.id : '/jobs',
        body,
      );
      await this.router.navigateByUrl('/recruiter/jobs');
    } catch (e) {
      this.error = this.api.error(e);
    } finally {
      this.busy = false;
      this.cdr.markForCheck();
    }
  }
  async action(j: Job, action: string) {
    if (
      action === 'close' &&
      !(await this.confirm.ask(
        'Close this role?',
        'New applications will no longer be accepted. Existing applications remain available.',
        'Close role',
      ))
    )
      return;
    this.busy = true;
    this.error = '';
    try {
      await this.api.send('POST', `/jobs/${j.id}/${action}`, { version: j.version });
      await this.load();
    } catch (e) {
      this.error = this.api.error(e);
    } finally {
      this.busy = false;
      this.cdr.markForCheck();
    }
  }
  async apply() {
    this.busy = true;
    this.error = '';
    try {
      const a = await this.api.send('POST', `/jobs/${this.job!.id}/applications`, {
        coverLetter: this.cover,
      });
      await this.router.navigateByUrl('/applications/' + a.id);
    } catch (e) {
      this.error = this.api.error(e);
    } finally {
      this.busy = false;
      this.cdr.markForCheck();
    }
  }
}
