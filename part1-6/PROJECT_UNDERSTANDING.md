# Project 5 — Recruitment and Job Application Platform

Source: `../SDT Project Details.pdf`, pages 10–11. This document records the initial understanding and proposed design; it is not a claim that the deliverables or application have been implemented.

## Agreed scope and technology

- Current stage: exercises 1–6 only.
- Backend: Java with Spring Boot.
- Frontend: Angular.
- Database: MySQL.
- Application interface and project documentation: English.
- Confirmed scope: a small working app, simple registration/login, multiple recruiters per company, and PDF CV uploads.
- Notifications are in-app only. The user explicitly excluded email simulation; real email is also outside the agreed scope.
- School-project scope: straightforward implementation and clear pattern demonstrations; avoid enterprise infrastructure.
- Deadline, team size, and submission format: deferred by the user.
- A company creator can share a join code with fellow recruiters; this is a proposed simple membership mechanism, still to be settled before implementation.
- Application statuses use an enum and explicit transition rules, not the State design pattern.
- `part1-6/`: first-stage answers, UML sources and exports, architecture evaluation, and demonstration instructions.
- `part7-9/`: reserved for the later stage.
- `web_app/`: actual backend and frontend source code, database migrations, and application run instructions.

The brief explicitly permits a limited proof of concept for exercise 5. We should design the whole platform coherently but implement a manageable vertical slice first. A complete production recruitment product is not required for this first submission.

## Required platform capabilities

| Area | Required behavior from the brief |
| --- | --- |
| Users and profiles | Register candidates and recruiters; create/update candidate profiles; manage company profiles. |
| Jobs | Create, update, and close openings; define requirements and deadlines; search/filter available positions. |
| Applications | Apply to open jobs; track progress; let recruiters review and manage applicants. |
| Interviews | Schedule and update interviews; record status and feedback. |
| Notifications | Notify candidates of status changes; remind them of interviews; notify recruiters of new applications. |

Proposed actors: visitors browsing jobs, authenticated candidates, and authenticated recruiters associated with a company. An administrator role is not required by the brief and need not be introduced for the initial demonstration.

## Answers and deliverables for exercises 1–6

### 1. Identify at least four design patterns — 0.5 points

Proposed selection: **Chain of Responsibility, Observer, Strategy, and Builder**. Each must have identifiable Java participants and observable behavior. Merely using Spring dependency injection or naming a service after a pattern is insufficient.

### 2. Explain and justify each pattern — 0.5 points

| Pattern | Concrete recruitment problem and proposed participants | Advantage and cost compared with a simpler implementation |
| --- | --- | --- |
| Chain of Responsibility | An application request passes through linked `ApplicationValidationHandler` objects: profile/CV completeness, open job and deadline, then duplicate application checks. Each handler rejects or forwards to the next. | Makes the acceptance checks separately understandable and testable. Adds classes compared with a few conditions; keep the chain short and explicit for the school demonstration. Database uniqueness remains necessary. |
| Observer | An application event publisher informs notification listeners when applications are submitted, statuses change, or interviews are changed. | Recruitment services do not need to know every notification consumer. Direct notification calls would be simpler for one consumer but couple business actions to delivery concerns. Publish only after successful persistence; document that local events are not durable messaging. |
| Strategy | `JobSortStrategy` has `NewestFirstSortStrategy` and `DeadlineSoonestSortStrategy`; the candidate selects the ordering when browsing available jobs. | Makes sorting algorithms interchangeable through a shared interface, closely matching the sorting example taught in class. Two simple strategies are enough; use deterministic tie-breaking and apply ordering before pagination if pagination is introduced. |
| Builder | `JobPostingBuilder` assembles a job draft with requirements, location, employment type, description, and deadline before publication. | Named construction steps make optional fields and collections clearer than a long constructor. Adds code compared with a short constructor; the builder is useful for the richer posting model. Domain validation remains mandatory at publication. |

These are proposed project decisions, not patterns prescribed by the PDF. Keep their names and participants consistent across code, explanations, and UML.

### 3. One integrated UML class diagram — 1 point

Produce one comprehensive design class diagram for the platform, not four disconnected pattern examples. Include key attributes, methods, visibility where useful, relationships, cardinalities, inheritance, and interface realizations. Connect pattern notes to their participating classes.

Proposed domain classes:

- `User`: account identity, password hash, and role.
- `CandidateProfile`: professional summary, experience, education, skills, and optional CV reference.
- `Company`: company details.
- `RecruiterProfile`: user linked to a company.
- `JobPosting`: company, author, title, description, requirements, location, employment type, deadline, and publication status.
- `JobApplication`: candidate, job, submitted information snapshot, current recruitment status, and timestamps.
- `ApplicationStatusHistory`: previous/new status, actor, timestamp, and optional reason.
- `Interview`: application, interviewer, start/end, time zone, meeting details, status, and feedback.
- `Notification`: recipient, type, message, creation time, and read time.

Relationships: one company has many recruiters and jobs; one candidate has many applications; one job has many applications; one application has many history entries and interviews; one user has many notifications. A unique candidate/job pair prevents duplicate applications.

Include controllers, core services, repository interfaces, and the pattern participants at a readable design level. Distinguish planned full-platform classes from the subset implemented in the proof of concept. Framework internals and every DTO field need not overwhelm the diagram.

### 4. Two detailed UML sequence diagrams — 0.75 points

1. **Candidate submits an application:** Angular → controller → application service → job/candidate repositories → application validation chain → application repository → after-commit event publisher → in-app notification listener. Include authentication, job/deadline checks, duplicate application handling, transaction outcome, and the response.
2. **Recruiter advances a candidate and schedules an interview:** Angular → controller → recruitment/interview services → ownership checks → status transition rules → persistence and history → after-commit events → in-app notification creation. Include forbidden transitions, invalid interview times, and failed authorization. Define transaction boundaries explicitly rather than implying two HTTP requests form one atomic transaction.

Show messages, return values, activation bars, and `alt`/`opt` fragments where appropriate. Use precisely the same method/class names as the implementation.

### 5. Java implementation of the patterns — 1.25 points

Build a Spring Boot proof of concept in `web_app/backend`, backed by MySQL, and a focused Angular interface in `web_app/frontend`.

Proposed first-stage demonstration:

1. Candidate and recruiter accounts with role and company ownership checks.
2. Recruiter builds, publishes, edits, and closes a job posting.
3. Candidate searches jobs and submits an application.
4. Recruiter reviews the applicant and progresses the application through valid statuses.
5. Recruiter schedules or updates an interview and records feedback.
6. Candidate sees status history and in-app notifications. No email delivery or email simulation is included.
7. A reminder task creates an interview reminder once per configured reminder window.

Keep profiles and filtering simple. PDF CV uploads are included, alongside plain-text profile details. Store files locally outside the publicly served frontend, keep file metadata in MySQL, check PDF content and a simple size limit, use generated storage names, and authorize downloads for the candidate and recruiters reviewing their application. Preserve the submitted CV reference when a candidate later replaces their profile CV. Email delivery and simulation, calendar integrations, video meetings, AI matching, billing, and multi-language support are outside the initial scope.

Suggested backend modules/packages: `identity`, `company`, `jobs`, `applications`, `interviews`, and `notifications`. Inside each, separate HTTP handling, use-case services, domain behavior, and persistence as needed. Use DTOs at the HTTP boundary, validation, database migrations, centralized error responses, and transactions around business changes. Do not expose password hashes or serialize persistence entities directly as API responses.

Persist data in MySQL. Enforce duplicate prevention in the database as well as the service layer, and use optimistic locking for concurrent application updates. Derive the acting user from the authenticated session/token, never a client-supplied recruiter or candidate identifier.

Meaningful checks should demonstrate valid and invalid status transitions, duplicate submissions, deadlines, company ownership, interview validation, successful persistence, and notification behavior after commit. Provide a repeatable demo with sample data and clear startup instructions. Exact dependency versions should be verified when scaffolding begins.

### 6. Investigate and compare three architectures — 2 points

For **each** alternative, deliver a description of components, interactions and data flow, a UML component diagram, a UML deployment diagram, and project-specific pros/cons. This means six architecture diagrams in total, in addition to the class and sequence diagrams.

| Alternative | Structure and data flow | Strengths | Costs |
| --- | --- | --- | --- |
| Modular monolith | Angular calls one Spring Boot application. Internal identity, jobs, recruitment, and notification modules share one MySQL database with explicit logical ownership. Domain events remain inside the process. | Straightforward deployment, local transactions, easier debugging and demonstration. | Modules deploy together; weak boundaries can lead to coupling; whole backend scales together. |
| REST-based microservices | Angular reaches independently deployed recruitment and notification services, with an identity mechanism and separately owned MySQL schemas/databases. Recruitment owns jobs, applications, and interviews; notifications are requested through authenticated service APIs. | Independent deployment and scaling, explicit boundaries, direct fit for exercise 7. | Network failures, retries, service authentication, operational overhead, and cross-service consistency. Services must not query each other's tables. |
| Distributed event-driven architecture | Recruitment commits business data and an outbox record; a relay publishes events to a broker such as RabbitMQ. Notification workers consume events and persist their results in their own database. | Notification processing can retry independently; business writes do not depend on immediate notification delivery; additional consumers can subscribe. | Eventual consistency, duplicate delivery, idempotency, broker operations, and more difficult tracing. Requires a durable outbox/retry design for reliable delivery. |

The third alternative uses asynchronous events as its primary integration style; simply adding an in-process observer to the monolith does not make it distributed. Event-driven systems may also use microservices, so compare the REST-centric and broker-centric alternatives by their actual communication and consistency decisions rather than claiming the styles are mutually exclusive.

Proposed conclusion: a **modular monolith is most suitable for the first-stage proof of concept and the small project team**. However, exercise 7 explicitly requires microservices, so the final coursework implementation must move to at least two independent services regardless of that first-stage recommendation. Keeping notifications behind an interface now gives a practical extraction boundary later.

## Proposed business rules to establish before coding

These rules refine gaps in the brief and should be documented as our choices:

- Jobs move from draft to published to closed; only published jobs before their deadline accept applications. Store deadline instants consistently and display times with an explicit time zone.
- A candidate may submit one application per job. Closing a job prevents new submissions but preserves existing applications and interviews.
- Initial application state is `SUBMITTED`. Proposed normal path: `SUBMITTED → SCREENING → INTERVIEW → OFFERED → HIRED`.
- A recruiter may reject from any nonterminal stage. A candidate may withdraw from any nonterminal stage. `HIRED`, `REJECTED`, and `WITHDRAWN` are terminal in the proof of concept.
- Recruiters may modify only their company's jobs, applications, and interviews. Candidates may see and change only their own private data and permitted application actions.
- Schedule interviews for applications in the interview stage. End must be after start. Interview status is separate from application status: scheduled, completed, or cancelled. Rescheduling does not itself advance an application.
- Keep recruiter feedback private to the company; candidates see scheduling details and their application progress.
- Persist status history and notify only when a change succeeds. Prevent repeated reminder creation for the same interview and reminder window.

## Preparation order

1. Finalize domain terms, rules, and the four pattern responsibilities.
2. Draft exercises 1–2 and the integrated class diagram.
3. Draft the two sequence diagrams against that design.
4. Implement and verify the Java proof of concept with the focused Angular screens.
5. Reconcile all UML and explanations with the actual implementation.
6. Complete the three architecture evaluations and six diagrams.
7. Package first-stage answers, diagram sources/exports, code/run instructions, and demo evidence.

No microservice split, message broker implementation, Docker delivery requirement, Postman collection requirement, or CI/CD implementation is being claimed for this stage. Those are later exercises 7–9; their requirements influence the boundaries chosen now.

## Pattern selection references

The selected patterns are all included in the user-provided class syllabus. The application-specific selection is our design judgment, based on their responsibilities and demonstration value rather than a universal ranking.

- Builder: https://refactoring.guru/design-patterns/builder
- Strategy: https://refactoring.guru/design-patterns/strategy
- Observer: https://refactoring.guru/design-patterns/observer
- Chain of Responsibility: https://refactoring.guru/design-patterns/chain-of-responsibility

Pattern interaction example: a recruiter creates a posting through Builder; a candidate submission passes the validation chain; a successful commit triggers Observer notifications; the candidate chooses a job sorting Strategy when browsing postings. Implement the participants explicitly enough to explain them in Java and UML. Use ordinary status rules and framework-managed resources instead of adding State, custom Singleton, or Object Pool implementations.
