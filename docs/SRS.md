# Software Requirements Specification

Project: Recruitment and Job Application Platform (SDT project 5)  
Version: 0.1 — 2026-11-05  
Status: requirements baseline; question 5 proof of concept implemented and verified. See q5 report/progress for evidence and scope limits.

## 1. Purpose and authority

Build a small, understandable school project connecting candidates with recruiters. The source assignment is [SDT Project Details.pdf](../SDT%20Project%20Details.pdf), pages 10–11. Current work covers exercises 1–6. This SRS specifies expected behavior; [app_architecture.md](app_architecture.md) specifies the design; [implementation_master_plan.md](implementation_master_plan.md) specifies the work; [progrss_check_points.md](progrss_check_points.md) records actual progress and evidence.

User instructions take precedence over these documents. These four documents supersede the preliminary `part1-6/PROJECT_UNDERSTANDING.md` for ongoing work. Requirement changes must be reflected in the design, plan, and progress record when relevant.

## 2. Confirmed scope

- Java/Spring Boot backend in `web_app/backend`; Angular frontend in `web_app/frontend`; MySQL database.
- English interface, validation messages, and documentation.
- Selected frontend design: **Executive Navy**, selected 2026-11-09, replacing Atelier Edition. Follow [frontend_design.md](frontend_design.md) and its reference board for the Angular interface.
- Small working app covering profiles, jobs, applications, interviews, and notifications.
- Simple candidate/recruiter registration and login.
- Multiple recruiters can belong to one company.
- Candidates can upload PDF CVs.
- Notifications are in-app only. No real email or simulated email.
- Four taught patterns: Builder, Strategy, Observer, Chain of Responsibility.
- Straightforward local demonstration; no enterprise-scale infrastructure.

Not included now: administrator portal, AI matching, billing, chat, video calls, calendar integration, social login, password-reset email, multilingual UI, production hosting, broker implementation, CI/CD, or a microservices split. Exercises 7–9 remain a separate later stage.

## 3. Actors and permissions

| Actor | Access |
| --- | --- |
| Visitor | Browse/search available jobs, view public job and company details, register/login. |
| Candidate | Manage own profile/CV, apply, inspect own applications/interviews, withdraw eligible applications, read own notifications. |
| Recruiter | Manage own recruiter profile; manage jobs, applicants, interviews, and company details for their company; read own notifications. |

No public endpoint exposes applicant CVs, private profile data, or interview feedback. Company membership is checked on the backend. Angular route guards improve navigation but do not replace backend authorization.

## 4. Functional requirements

The acceptance column describes future checks, not tests already passed. `PDF` denotes assignment-derived functionality; `User` denotes explicit user choices; `Design` denotes project rules selected to make the brief concrete.

| ID | Requirement | Source | Acceptance condition |
| --- | --- | --- | --- |
| FR-01 | Register a candidate or recruiter with name, unique email, and password. | PDF/User | Valid registration succeeds; duplicate email and invalid input fail clearly. |
| FR-02 | Log in/out and restrict authenticated actions by role and ownership. | User | Session establishes identity; logout ends it; unauthorized requests fail. |
| FR-03 | Candidate can edit summary, skills, education, and experience. | PDF | Saved values survive reload; other candidates cannot edit them. |
| FR-04 | Candidate can upload/replace a PDF CV and download their own CV. | User | Valid file persists; invalid/oversized files fail; unauthorized downloads fail. |
| FR-05 | Recruiters can create or join a company and edit its name, description, location, and website. | PDF/User | Two recruiters can operate on the same company; another company has no access. |
| FR-06 | Company recruiters create and edit job drafts, publish jobs, and close jobs. | PDF | Valid publication succeeds; closed jobs reject new applications. |
| FR-07 | Jobs contain title, description, requirements, location, employment type, and deadline; optional salary range. | PDF/Design | Required fields and deadline are validated; optional fields may be omitted. |
| FR-08 | Browse/filter available jobs by keyword, location, and employment type. | PDF | Results meet the chosen filters; draft/closed/expired jobs are excluded. |
| FR-09 | Sort jobs by newest publication or nearest application deadline. | Design | Each ordering works through its Strategy implementation, with stable tie-breaking. |
| FR-10 | A candidate submits an application with a CV and optional cover letter. | PDF/User | Eligible submission creates one application and an initial history entry. |
| FR-11 | Reject incomplete profiles, unavailable jobs, expired deadlines, and duplicate applications. | Design | Validation chain stops at failure; no application is created. |
| FR-12 | Candidate sees own application status and chronological status history. | PDF | Candidate cannot inspect someone else's application. |
| FR-13 | Company recruiters list/review applicants and advance or reject applications. | PDF | Permitted transitions succeed and record actor/time; invalid transitions fail. |
| FR-14 | Candidate can withdraw a nonterminal application. | Design | Own eligible application becomes withdrawn; other applications are unchanged. |
| FR-15 | Recruiter schedules, reschedules, or cancels an interview and records status/feedback. | PDF | Time/stage/ownership checks apply; changes persist. |
| FR-16 | Candidate sees own interview time, mode, location/link, and status. | PDF | Recruiter-only feedback is absent from candidate responses. |
| FR-17 | Notify company recruiters when a new application is accepted. | PDF | In-app notification is created for each current company recruiter. |
| FR-18 | Notify candidate of application status changes and interview scheduling/changes. | PDF | Relevant committed change creates an in-app notification. |
| FR-19 | Create interview reminders for candidates. | PDF | Scheduled future interviews entering the reminder window receive one reminder per schedule version. |
| FR-20 | List own notifications, show unread count, and mark own notifications read. | Design | Read state persists; another user's notifications cannot be changed. |

## 5. Business rules and design defaults

These defaults refine unspecified assignment details. They can be adjusted without changing the confirmed scope; record changes explicitly.

### Identity and company membership

- One account has one role: candidate or recruiter. Email uniqueness is case-insensitive after normalization.
- Candidate registration creates a candidate profile; recruiter registration creates a recruiter profile.
- A recruiter belongs to at most one company in this school version. Unattached recruiters must create/join a company before managing recruitment data.
- Proposed membership mechanism: company creation generates an unguessable join code shared manually with fellow recruiters. No email invitation flow. Do not use a public company identifier as permission to join.
- All company recruiters have equal management permissions. Company transfers, recruiter removal, and extra company-owner roles are outside the first-stage scope.

### Jobs and applications

- Job lifecycle: `DRAFT → PUBLISHED → CLOSED`. Closed jobs are not reopened in this version. Company recruiters may edit drafts/published jobs; published edits must still pass publication validation.
- Title, description, requirements, location, employment type, and a future deadline are required for publication.
- A job is available only when published and `now < deadline`. At the deadline it stops accepting applications, even if its stored status remains published.
- Submission requires candidate name, professional summary, and an uploaded valid PDF CV. Skills/education/experience may remain simple text fields.
- One application per candidate/job for the lifetime of the record, including rejection or withdrawal. Reapplying is excluded.
- Application captures submitted profile information and a CV document reference. Later profile edits or CV replacement do not rewrite an existing application.
- Closing a job preserves existing applications and interviews; company recruiters can continue processing them.

| Current status | Recruiter actions | Candidate action |
| --- | --- | --- |
| SUBMITTED | Move to SCREENING or REJECTED | WITHDRAWN |
| SCREENING | Move to INTERVIEW or REJECTED | WITHDRAWN |
| INTERVIEW | Move to OFFERED or REJECTED | WITHDRAWN |
| OFFERED | Move to HIRED or REJECTED | WITHDRAWN |
| HIRED / REJECTED / WITHDRAWN | None | None |

No skipped/backward transitions. `HIRED` is a recruiter-recorded result; an offer acceptance workflow is not included. Statuses use an enum plus explicit rules, not the State pattern. A status change and its history entry must be one transaction. Concurrent stale changes fail with a conflict instead of silently overwriting data.

### Interviews and reminders

- An application may have multiple interviews. Create/reschedule only while its application is at INTERVIEW; completing/cancelling an existing interview does not advance the application.
- Start must be in the future for create/reschedule; end must be later than start. Store instants in UTC and an IANA display time zone. Display the time zone in the UI.
- Modes: online or in-person; require a meeting link or location respectively. The app stores meeting information; it does not host meetings.
- Interview statuses: SCHEDULED, COMPLETED, CANCELLED. Feedback is private to company recruiters; recording it is allowed for completed interviews.
- Rejecting/withdrawing an application cancels its scheduled interviews in the same transaction. Do not allow an offer while scheduled interviews remain unresolved.
- Default reminder window: 24 hours; check once per minute while the backend is running. An interview created within the window receives a reminder on the next check. Past/cancelled/completed interviews do not receive reminders.
- Rescheduling increments a schedule version; a reminder may be generated for that new version. Database uniqueness prevents duplicate reminders for the same recipient/interview/version.
- No background processing runs while the app is stopped; on restart, scan future interviews currently inside the window. No guarantee of reminders after an interview's start.

## 6. Files and persistence

- Default PDF size limit: 5 MiB, configurable. Check extension, declared type, and parseable PDF content; reject encrypted or unreadable PDFs for this demo.
- Store files outside publicly served folders using generated names; keep original display name and metadata in MySQL. Download through authorized backend endpoints with attachment disposition.
- Preserve old CV files referenced by submitted applications. Automatic cleanup and account deletion are outside scope.
- Use MySQL migrations, foreign keys, unique email and candidate/job constraints, and optimistic version columns on concurrently edited records.
- Demo seed data must be explicitly enabled and use fictional identities/documents.

## 7. Quality requirements

| ID | Requirement and verification |
| --- | --- |
| NFR-01 | English, readable forms, clear loading/empty/error states, keyboard-accessible controls, labeled inputs, and layouts usable on desktop and mobile-width screens; inspect manually. |
| NFR-02 | Persist business data in MySQL and CVs on local disk across application restart; verify with a restart scenario. |
| NFR-03 | Hash passwords; enforce role/ownership checks; do not log passwords, session tokens, CV content, or company join codes. Verify unauthorized cases. |
| NFR-04 | Use validation DTOs and consistent HTTP errors. Failed validation must not create partial business records. |
| NFR-05 | Explain each selected pattern using actual Java classes, UML, and a working feature. Avoid unused pattern classes and unnecessary infrastructure. |
| NFR-06 | Provide reproducible local setup, dependency versions, sample data, and run/test commands. No unmeasured load, availability, or production-readiness claims. |
| NFR-07 | Verify principal happy paths and failure rules with focused automated checks plus an end-to-end manual demonstration. |

## 8. Academic acceptance

| Exercise | Required deliverable |
| --- | --- |
| 1 — 0.5p | Identify at least four patterns: Builder, Strategy, Observer, Chain of Responsibility. |
| 2 — 0.5p | Explain the problem solved, benefits, and cost versus simpler alternatives for each. |
| 3 — 1p | One integrated UML class diagram for the complete project design, with connected pattern annotations. |
| 4 — 0.75p | Two detailed sequence diagrams: application submission; recruiter progression and interview scheduling. |
| 5 — 1.25p | Java/Spring Boot proof of concept showing all four patterns through working core features. |
| 6 — 2p | Compare monolithic, microservices, and distributed event-driven alternatives; structure/data flow, component and deployment diagrams for each, pros/cons, and justified recommendation. |

The current application targets all confirmed features above with simple depth. Future exercises 7–9 require at least two independent services, communication, Postman coverage, Docker, a message queue, and CI/CD. They are not current implementation deliverables.

## 9. Remaining decisions

- Deadline, team size, presentation/submission format: deferred by user.
- Company join-code mechanism and detailed lifecycle/defaults above: design defaults, not explicit user confirmations.
- Exact Java/Spring Boot/Angular/Node/MySQL versions: verify compatible stable versions and installed tooling at implementation start, then pin them.
- Product name and visual styling: implementation choices; not blockers.
