export type Role = "CANDIDATE" | "RECRUITER";
export interface User {
  id: number;
  name: string;
  email: string;
  role: Role;
  companyId: number | null;
}
export interface Company {
  id: number;
  version: number;
  name: string;
  description: string | null;
  location: string | null;
  website: string | null;
  joinCode?: string;
}
export interface Cv {
  id: number;
  name: string;
  size: number;
  uploadedAt: string;
}
export interface Profile {
  id: number;
  version: number;
  name: string;
  summary: string | null;
  skills: string | null;
  education: string | null;
  experience: string | null;
  cv: Cv | null;
}
export interface Job {
  id: number;
  version: number;
  companyId: number;
  companyName: string;
  title: string | null;
  description: string | null;
  requirements: string | null;
  location: string | null;
  employmentType: string | null;
  deadline: string | null;
  publishedAt: string | null;
  status: string;
  available: boolean;
  salaryMin: number | null;
  salaryMax: number | null;
}
export interface History {
  fromStatus: string | null;
  toStatus: string;
  occurredAt: string;
  reason: string | null;
}
export interface ApplicationRecord {
  id: number;
  version: number;
  jobId: number;
  jobTitle: string;
  companyId: number;
  candidateId: number;
  candidateName: string;
  status: string;
  submittedAt: string;
  cvId: number;
  profileSnapshot?: Profile;
  coverLetter?: string | null;
  history?: History[];
}
export interface Interview {
  id: number;
  version: number;
  applicationId: number;
  jobTitle: string;
  candidateName: string;
  startsAt: string;
  endsAt: string;
  timeZone: string;
  mode: string;
  details: string;
  status: string;
  scheduleVersion: number;
  feedback?: string | null;
}
export interface Notice {
  id: number;
  title: string;
  body: string;
  type: string;
  targetType: string;
  targetId: number;
  occurredAt: string;
  readAt: string | null;
}
export interface ApiErrorBody {
  code: string;
  message: string;
  fieldErrors?: Record<string, string>;
}
export class ApiError extends Error {
  constructor(
    public status: number,
    public body: ApiErrorBody,
  ) {
    super(body.message);
  }
}
export const label = (v: string | null | undefined) =>
  (v ?? "")
    .toLowerCase()
    .replaceAll("_", " ")
    .replace(/(^|\s)\S/g, (c) => c.toUpperCase());
export const date = (v: string | null | undefined, zone?: string) =>
  v
    ? new Intl.DateTimeFormat("en-GB", {
        dateStyle: "medium",
        ...(zone ? { timeStyle: "short", timeZone: zone } : {}),
      }).format(new Date(v))
    : "Not set";
export const salary = (j: Job) =>
  j.salaryMin == null
    ? "Salary discussed at interview"
    : new Intl.NumberFormat("en-IE", {
        style: "currency",
        currency: "EUR",
        maximumFractionDigits: 0,
      }).format(j.salaryMin) +
      " – " +
      new Intl.NumberFormat("en-IE", {
        style: "currency",
        currency: "EUR",
        maximumFractionDigits: 0,
      }).format(j.salaryMax ?? j.salaryMin) +
      " / month gross";
