import { Component, ChangeDetectorRef, inject, OnInit } from '@angular/core';
import { CommonModule } from '@angular/common';
import { RouterLink } from '@angular/router';
import { Api } from '../core/api';
import { readable, Icon } from '../shared/ui';
@Component({
  standalone: true,
  imports: [CommonModule, RouterLink, Icon],
  template: `<p class="eyebrow">YOUR INBOX</p>
    <h1>Notifications</h1>
    <p class="lead">Application updates, interview details and reminders.</p>
    @if (error) {
      <p class="notice error" role="alert">{{ error }}</p>
    }
    <div class="toolbar">
      <button
        class="secondary"
        [attr.aria-pressed]="unreadOnly"
        (click)="unreadOnly = !unreadOnly; load()"
      >
        {{ unreadOnly ? 'Show all' : 'Unread only' }}</button
      ><button class="link" (click)="load()">Refresh</button>
    </div>
    @if (loading) {
      <p>Loading inbox…</p>
    }
    @if (!loading) {
      @for (n of notes; track n.id) {
        <article class="notification-row" [class.unread]="!n.readAt">
          <span class="notification-icon"
            ><app-icon [name]="n.targetType === 'INTERVIEW' ? 'interviews' : 'applications'"
          /></span>
          <div class="notification-content">
            <small>{{ n.createdAt | date: 'MMM d, y, h:mm a' }}</small>
            <h3>{{ displayMessage(n.message) }}</h3>
            <a
              [routerLink]="
                (n.targetType === 'INTERVIEW' ? '/interviews/' : '/applications/') + n.targetId
              "
              >View details →</a
            >
          </div>
          @if (!n.readAt) {
            <button class="link" (click)="read(n.id)">Mark read</button>
          }
        </article>
      } @empty {
        <div class="empty">
          <h2>{{ unreadOnly ? 'You’re all caught up' : 'No notifications yet' }}</h2>
          <p>Application updates and interview reminders will appear here.</p>
        </div>
      }
    }`,
})
export class NotificationsPage implements OnInit {
  cdr = inject(ChangeDetectorRef);
  api = inject(Api);
  notes: any[] = [];
  error = '';
  loading = true;
  unreadOnly = false;
  displayMessage(message: string) {
    return message
      .replace(
        /(\d{4}-\d{2}-\d{2}T[0-9:.]+(?:Z|[+-]\d{2}:\d{2}))(?:\[([^\]]+)\])?/g,
        (_whole, instant, zone) => {
          const date = new Date(instant);
          if (!Number.isFinite(date.getTime())) return 'See interview details';
          try {
            return (
              new Intl.DateTimeFormat('en-GB', {
                dateStyle: 'medium',
                timeStyle: 'short',
                timeZone: zone || undefined,
              }).format(date) + (zone ? ' (' + zone.replaceAll('_', ' ') + ')' : '')
            );
          } catch {
            return new Intl.DateTimeFormat('en-GB', {
              dateStyle: 'medium',
              timeStyle: 'short',
            }).format(date);
          }
        },
      )
      .replace(
        / is now ([A-Z_]+)/g,
        (_whole, status) =>
          ' — ' +
          (status === 'INTERVIEW'
            ? 'Moved to interview'
            : status === 'SCREENING'
              ? 'Under screening'
              : status === 'OFFERED'
                ? 'Offer made'
                : readable(status)),
      );
  }
  ngOnInit() {
    this.load();
  }
  async load() {
    this.loading = true;
    this.error = '';
    try {
      this.notes = await this.api.get('/notifications?unreadOnly=' + this.unreadOnly);
      await this.api.poll();
    } catch (e) {
      this.error = this.api.error(e);
    } finally {
      this.loading = false;
      this.cdr.markForCheck();
    }
  }
  async read(id: number) {
    try {
      await this.api.send('PATCH', `/notifications/${id}/read`);
      await this.load();
    } catch (e) {
      this.error = this.api.error(e);
    }
  }
}
