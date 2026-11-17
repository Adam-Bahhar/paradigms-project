import { Injectable, signal } from '@angular/core';
import { HttpClient, HttpErrorResponse, HttpHeaders } from '@angular/common/http';
import { firstValueFrom } from 'rxjs';
export interface User {
  id: number;
  name: string;
  email: string;
  role: 'CANDIDATE' | 'RECRUITER';
  companyId: number | null;
}
export interface Company {
  id: number;
  name: string;
  description?: string;
  location?: string;
  website?: string;
}
export interface Job {
  id: number;
  company: Company;
  title: string;
  description: string;
  requirements: string;
  location: string;
  employmentType: string | null;
  deadline: string;
  publishedAt: string;
  status: string;
  version: number;
  available: boolean;
  salaryMin?: number;
  salaryMax?: number;
}
export interface Application {
  id: number;
  status: string;
  version: number;
  submittedAt: string;
  candidateName: string;
  job: Job;
  submittedProfile?: Record<string, string>;
  submittedCv?: { id: number; originalName: string };
  coverLetter?: string;
  history?: any[];
  interviews?: Interview[];
}
export interface Interview {
  id: number;
  applicationId: number;
  interviewer: string;
  interviewerRecruiterId: number;
  startAt: string;
  endAt: string;
  displayZone: string;
  mode: string;
  meetingDetails: string;
  status: string;
  version: number;
  scheduleVersion: number;
  privateFeedback?: string;
}
@Injectable({ providedIn: 'root' })
export class Api {
  user = signal<User | null>(null);
  unread = signal(0);
  initialized = false;
  private token = '';
  private header = 'X-XSRF-TOKEN';
  constructor(private http: HttpClient) {}
  async csrf() {
    const c = await firstValueFrom(
      this.http.get<{ token: string; headerName: string }>('/api/auth/csrf'),
    );
    this.token = c.token;
    this.header = c.headerName;
  }
  async init() {
    await this.csrf();
    try {
      this.user.set(await this.get<User>('/auth/me'));
    } catch {}
    this.initialized = true;
  }
  async get<T = any>(path: string): Promise<T> {
    return firstValueFrom(this.http.get<T>('/api' + path));
  }
  async send<T = any>(method: string, path: string, body: any = {}): Promise<T> {
    if (!this.token) await this.csrf();
    try {
      return await firstValueFrom(
        this.http.request<T>(method, '/api' + path, {
          body,
          headers: new HttpHeaders({ [this.header]: this.token }),
        }),
      );
    } catch (e) {
      if (e instanceof HttpErrorResponse && e.status === 401) this.user.set(null);
      throw e;
    }
  }
  async login(email: string, password: string) {
    const body = new URLSearchParams({ username: email, password }).toString();
    if (!this.token) await this.csrf();
    const u = await firstValueFrom(
      this.http.post<User>('/api/auth/login', body, {
        headers: new HttpHeaders({
          'Content-Type': 'application/x-www-form-urlencoded',
          [this.header]: this.token,
        }),
      }),
    );
    this.user.set(u);
    await this.csrf();
  }
  async refresh() {
    this.user.set(await this.get<User>('/auth/me'));
  }
  async logout() {
    await this.send('POST', '/auth/logout');
    this.user.set(null);
    this.unread.set(0);
    await this.csrf();
  }
  async poll() {
    if (this.user())
      try {
        this.unread.set((await this.get<{ count: number }>('/notifications/unread-count')).count);
      } catch {}
  }
  error(e: any) {
    return (
      e?.error?.message ||
      (e?.status === 0
        ? 'Cannot reach the server. Check the connection and reload before retrying.'
        : 'The operation failed. Reload and try again.')
    );
  }
}
