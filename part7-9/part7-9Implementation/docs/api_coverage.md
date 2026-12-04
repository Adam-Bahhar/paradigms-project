# API coverage

| Service | Method and path | Coverage |
| --- | --- | --- |
| recruitment | `POST /api/jobs/{jobId}/applications` | Incomplete profile blocked by chain; Submit eligible application; Duplicate application rejected; Submit second application |
| recruitment | `GET /api/applications/mine` | Own applications |
| recruitment | `GET /api/company/applications` | Company applicants |
| recruitment | `GET /api/applications/{id}` | Application snapshot and history |
| recruitment | `POST /api/applications/{id}/status` | Progress to SCREENING; Progress to INTERVIEW; Cannot offer with unresolved interview; Progress to OFFERED; Progress to HIRED; Terminal status cannot change |
| recruitment | `POST /api/applications/{id}/withdraw` | Withdraw own application |
| recruitment | `GET /api/candidate/profile` | Candidate profile; Private route after logout |
| recruitment | `PUT /api/candidate/profile` | Save candidate profile |
| recruitment | `POST /api/candidate/cv` | Upload PDF CV |
| recruitment | `GET /api/cv/{id}/download` | Download private CV |
| recruitment | `GET /api/companies/{id}` | Public company |
| recruitment | `GET /api/company` | Own company; Shared company access |
| recruitment | `POST /api/companies` | Create company and capture join code |
| recruitment | `POST /api/companies/join` | Join company |
| recruitment | `PUT /api/company` | Edit company |
| recruitment | `GET /api/notifications` | Inbox via service REST facade |
| recruitment | `GET /api/notifications/unread-count` | Unread count |
| recruitment | `POST /api/notifications/{id}/read` | Mark own notification read |
| recruitment | `GET /api/auth/csrf` | CSRF token |
| recruitment | `POST /api/auth/register` | Register recruiter; Register colleague; Register candidate |
| recruitment | `POST /api/auth/login` | Sign in — recruiter; Sign in — colleague; Sign in — recruiter; Sign in — candidate; Sign in — recruiter; Sign in — candidate; Sign in — recruiter; Sign in — candidate; Sign in — recruiter; Sign in — candidate |
| recruitment | `GET /api/auth/me` | Current identity |
| recruitment | `POST /api/auth/logout` | Logout |
| recruitment | `GET /api/interviews` | List interviews |
| recruitment | `GET /api/interviews/{id}` | Candidate interview excludes private feedback |
| recruitment | `POST /api/applications/{id}/interviews` | Schedule interview; Schedule a short verification interview |
| recruitment | `PUT /api/interviews/{id}` | Reschedule interview |
| recruitment | `POST /api/interviews/{id}/actions` | Feedback cannot precede completion; Candidate cannot cancel interview; Cancel interview; Complete interview after its start; Record completed interview feedback |
| recruitment | `GET /api/jobs` | Strategy newest; Strategy deadline |
| recruitment | `GET /api/jobs/{id}` | Job details |
| recruitment | `GET /api/company/jobs` | Company jobs |
| recruitment | `POST /api/jobs` | Builder creates draft; Candidate cannot create jobs; Create second draft for withdrawal |
| recruitment | `PUT /api/jobs/{id}` | Edit draft |
| recruitment | `POST /api/jobs/{id}/publish` | Publish job; Publish second opening |
| recruitment | `POST /api/jobs/{id}/close` | Close job |
| notification | `GET /internal/notifications` | Internal service via facade plus InboxIT |
| notification | `GET /internal/notifications/unread-count` | Internal service via facade plus InboxIT |
| notification | `POST /internal/notifications/{id}/read` | Internal service via facade plus InboxIT |

## Authorization and client traceability

The machine-readable `contracts/api_inventory.json` includes role, ownership, DTO, status families, stable Postman request IDs and consuming pages for each route. Status families are conditional on the operation, not a claim that every route emits every listed status. Infrastructure `/health` and `/actuator/health` probes are deployment checks rather than business feature endpoints.

| Method and route | Role | Ownership | Request | Page | Tests |
| --- | --- | --- | --- | --- | --- |
| POST /api/jobs/{jobId}/applications | CANDIDATE | candidate own application or recruiter company | ApplicationService.Submit | Job detail / application list / application detail | PM-23, PM-28, PM-29, PM-56 |
| GET /api/applications/mine | CANDIDATE | candidate own application or recruiter company | none | Job detail / application list / application detail | PM-31 |
| GET /api/company/applications | RECRUITER | candidate own application or recruiter company | none | Job detail / application list / application detail | PM-34 |
| GET /api/applications/{id} | CANDIDATE or RECRUITER | candidate own application or recruiter company | none | Job detail / application list / application detail | PM-32 |
| POST /api/applications/{id}/status | RECRUITER | candidate own application or recruiter company | ApplicationService.Change | Job detail / application list / application detail | PM-35, PM-36, PM-41, PM-50, PM-51, PM-52 |
| POST /api/applications/{id}/withdraw | CANDIDATE | candidate own application or recruiter company | ApplicationService.Change | Job detail / application list / application detail | PM-57 |
| GET /api/candidate/profile | CANDIDATE | own profile and current CV | none | Candidate profile | PM-24, PM-65 |
| PUT /api/candidate/profile | CANDIDATE | own profile and current CV | CandidateService.Profile | Candidate profile | PM-25 |
| POST /api/candidate/cv | CANDIDATE | own profile and current CV | multipart PDF file | Candidate profile | PM-26 |
| GET /api/cv/{id}/download | CANDIDATE or RECRUITER | CV owner or recruiter in the submitted application company | none | Candidate profile / application snapshot | PM-27 |
| GET /api/companies/{id} | public | published, unexpired jobs / public company | none | Job search / company profile | PM-08 |
| GET /api/company | RECRUITER | unattached recruiter creates/joins; current company edits | none | Recruiter onboarding / company editor | PM-09, PM-13 |
| POST /api/companies | RECRUITER | unattached recruiter creates/joins; current company edits | CompanyService.Values | Recruiter onboarding / company editor | PM-07 |
| POST /api/companies/join | RECRUITER | unattached recruiter creates/joins; current company edits | CompanyController.Join | Recruiter onboarding / company editor | PM-12 |
| PUT /api/company | RECRUITER | unattached recruiter creates/joins; current company edits | CompanyService.Values | Recruiter onboarding / company editor | PM-10 |
| GET /api/notifications | CANDIDATE or RECRUITER | own inbox; server-derived recipient ID | none | Notifications / unread navigation badge | PM-61 |
| GET /api/notifications/unread-count | CANDIDATE or RECRUITER | own inbox; server-derived recipient ID | none | Notifications / unread navigation badge | PM-62 |
| POST /api/notifications/{id}/read | CANDIDATE or RECRUITER | own inbox; server-derived recipient ID | none | Notifications / unread navigation badge | PM-63 |
| GET /api/auth/csrf | public | current session | none | all mutation forms | PM-01 |
| POST /api/auth/register | public | current session | AuthController.Register | Register | PM-02, PM-03, PM-04 |
| POST /api/auth/login | public | current session | AuthController.Login | Sign in | PM-58, PM-11, PM-58, PM-60, PM-58, PM-60, PM-58, PM-60, PM-58, PM-60 |
| GET /api/auth/me | CANDIDATE or RECRUITER | current session | none | all authenticated pages | PM-06 |
| POST /api/auth/logout | CANDIDATE or RECRUITER | current session | none | Account / navigation | PM-64 |
| GET /api/interviews | CANDIDATE or RECRUITER | candidate own interview or recruiter company; feedback recruiter-only | none | Application detail / interviews / interview detail | PM-38 |
| GET /api/interviews/{id} | CANDIDATE or RECRUITER | candidate own interview or recruiter company; feedback recruiter-only | none | Application detail / interviews / interview detail | PM-43 |
| POST /api/applications/{id}/interviews | RECRUITER | candidate own interview or recruiter company; feedback recruiter-only | InterviewService.Values | Application detail / interviews / interview detail | PM-37, PM-47 |
| PUT /api/interviews/{id} | RECRUITER | candidate own interview or recruiter company; feedback recruiter-only | InterviewService.Values | Application detail / interviews / interview detail | PM-39 |
| POST /api/interviews/{id}/actions | RECRUITER | candidate own interview or recruiter company; feedback recruiter-only | InterviewService.Action | Application detail / interviews / interview detail | PM-40, PM-44, PM-46, PM-48, PM-49 |
| GET /api/jobs | public | published, unexpired jobs / public company | none | Job search / company profile | PM-19, PM-20 |
| GET /api/jobs/{id} | public or owner-company RECRUITER | published job; draft/closed details restricted to owner company | none | Job detail / job editor | PM-21 |
| GET /api/company/jobs | RECRUITER | own company | none | Own jobs / new job / job editor | PM-18 |
| POST /api/jobs | RECRUITER | own company | JobService.Values | Own jobs / new job / job editor | PM-15, PM-30, PM-53 |
| PUT /api/jobs/{id} | RECRUITER | own company | JobService.Values | Own jobs / new job / job editor | PM-16 |
| POST /api/jobs/{id}/publish | RECRUITER | own company | JobController.Version | Own jobs / new job / job editor | PM-17, PM-54 |
| POST /api/jobs/{id}/close | RECRUITER | own company | JobController.Version | Own jobs / new job / job editor | PM-59 |
| GET /internal/notifications | service credential | recipientId from authenticated Recruitment facade; recipient-owned read mutation | recipientId query parameter | Notifications through Recruitment facade | InboxIT / facade Postman coverage |
| GET /internal/notifications/unread-count | service credential | recipientId from authenticated Recruitment facade; recipient-owned read mutation | recipientId query parameter | Notifications through Recruitment facade | InboxIT / facade Postman coverage |
| POST /internal/notifications/{id}/read | service credential | recipientId from authenticated Recruitment facade; recipient-owned read mutation | InboxController.Recipient JSON body | Notifications through Recruitment facade | InboxIT / facade Postman coverage |
