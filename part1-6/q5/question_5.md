# Question 5 — Implemented Design-Pattern Proof of Concept

Project 5: Recruitment and Job Application Platform

## 1. Implemented functionality

The Java proof of concept implements the four selected patterns through connected core recruitment workflows. Recruiters create postings; candidates search/sort jobs and submit applications; recruiters progress candidates and schedule interviews; event observers create in-app notifications. The Angular interface uses the selected Executive Navy theme. MySQL persists the data, with PDF CV bytes stored privately on local disk.

The implementation focuses on job creation, job ordering, application validation, and recruitment notifications. Supporting profile, CV, status-history, and interview operations connect these patterns in working recruitment workflows.

## 2. Implementation structure

Source and tests are under web_app/backend and web_app/frontend. The backend uses Java 21 source level, verified with installed JDK 25, Spring Boot 3.5.16, Maven wrapper 3.9.9, JPA, Security, Flyway, MySQL JDBC and PDFBox. The frontend uses Angular 21.2 with locked dependency resolutions and Node 22.23.1. MySQL 9.4 is the existing local server, with dedicated application and test schemas.

Feature packages separate identity, company, candidates, jobs, applications, interviews and notifications. Controllers expose authorized DTO maps instead of persistence entities. Session/CSRF protection, foreign keys, transaction boundaries and private CV access support the demonstration without additional infrastructure.

## 3. Builder — job construction

JobPostingBuilder provides the fluent construction operations shown in question 3. JobService.createDraft() supplies the authenticated recruiter's company/author and builds the draft using title, description, requirements, location, employmentType, deadline and optional salaryRange. build() is single-use. JobPosting.publish(now) separately enforces the required publication fields and a future deadline.

Example from the implemented creation path:

```java
new JobPostingBuilder(r.companyId, r.id)
    .title(values.title)
    .description(values.description)
    .requirements(values.requirements)
    .location(values.location)
    .employmentType(values.employmentType)
    .deadline(values.deadline)
    .salaryRange(values.salaryMin, values.salaryMax)
    .build();
```

The named construction steps avoid a long positional constructor while keeping publication validation explicit. JobService invokes the builder when a recruiter creates a draft.

## 4. Strategy — interchangeable ordering

JobSortStrategy is implemented by NewestFirstSortStrategy and DeadlineSoonestSortStrategy. JobService.search() first filters available jobs and then selects a strategy from JobSortOption. Newest ordering uses publication time descending; deadline ordering uses deadline ascending; both use ID tie-breaking and return a sorted copy. Angular exposes both ordering options.

The service delegates the algorithm rather than implementing both orderings inside its selection conditional. Unit and MySQL integration tests verify ordering, and the browser test changes the sort option through the UI.

## 5. Chain of Responsibility — submission validation

ApplicationValidationHandler owns the next reference and check-then-forward operation. ApplicationService wires this chain:

```java
head = new ProfileCompleteHandler();
head.setNext(new JobOpenHandler())
    .setNext(new DuplicateApplicationHandler(repository));
```

ApplicationSubmissionContext carries the candidate, job, current CV and current instant. ProfileCompleteHandler validates the required profile/CV, JobOpenHandler validates availability/deadline, and DuplicateApplicationHandler rejects previous candidate/job submissions. Failure stops forwarding and persistence. A unique database constraint independently protects racing requests.

Successful submission captures the profile snapshot and submitted CV reference, then saves the application and initial history in one transaction. Replacing today's profile CV does not rewrite the earlier submission. Authentication/authorization precede the chain and are not counted as extra chain handlers.

## 6. Observer — recruitment events and in-app notifications

RecruitmentEventPublisher explicitly supports subscribe, unsubscribe and publish through RecruitmentObserver. RecruiterNotificationObserver handles ApplicationSubmitted for the current company's recruiters. CandidateNotificationObserver handles application status and interview schedule/update/cancellation events for the candidate. Irrelevant events are ignored by each subscriber.

Business services register immutable event data with an after-commit callback. Notifications are persisted through a separate Spring bean transaction (REQUIRES_NEW). Rolling back the business transaction dispatches no event. Subscriber failures are isolated and cannot undo an already committed application or interview; tests deliberately inject a failing observer to verify this.

Observer delivery occurs within the backend process, so undelivered events cannot be replayed after a process crash. The reminder scheduler is an ordinary supporting responsibility, with transactionally deduplicated notifications per recipient/interview/schedule version.

## 7. Pattern interaction and UML correspondence

The main connected path is Builder job creation → Strategy browsing → validation-chain submission → Observer notifications. The second main path advances an application, commits its history and notification, then schedules an interview in a separate HTTP request and transaction. A failed schedule cannot reverse the preceding stage change. This matches question 4's transaction boundaries.

The model retains the central class and pattern participant names from question 3. Its grouped RecruitmentApi expands into feature controllers; grouped RecruitmentRepositories expands into entity-specific repositories. Domain relationships use explicit foreign-key IDs rather than eager entity graphs. Logical role/status/mode vocabularies are persisted as validated string fields in the PoC, whereas the design diagram uses enum notation. The reminder transaction is implemented through InterviewReminderWorker to avoid Spring self-invocation issues. These concrete representation choices are mapped in pattern_implementation_map.md; they do not add, remove or rename a selected pattern.

## 8. Connected recruitment workflow

1. A recruiter creates a draft using Builder and publishes it after completing the required role details.
2. A candidate selects newest-first or deadline-soonest ordering through Strategy.
3. The candidate completes a profile, uploads a PDF CV, and submits an application.
4. The validation chain checks the profile/CV, job availability, and duplicate-application rule.
5. The application and initial history commit together. Observer subscribers then create recruiter notifications.
6. A recruiter advances the applicant to INTERVIEW and schedules an interview in a separate transaction. The candidate receives in-app updates.
7. Rejection or withdrawal cancels scheduled interviews and records the terminal application status.

The application runs through the Spring Boot backend and Angular frontend. Setup and execution commands are provided in web_app/README.md.

## 9. Verification

- Seven Java unit tests pass: Builder lifecycle, publication validation, interchangeable sorting, exclusive deadline, chain short-circuit, terminal rules, Observer failure isolation/unsubscription.
- Twelve real MySQL integration tests pass: retained snapshots/CVs, sorting and expiry, stale/invalid transitions, rollback without notifications, observer failure isolation, interview privacy/rescheduling/terminal cancellation, private feedback/hiring, reminder boundaries/deduplication/versioning, cancelled/completed reminder suppression, upload validation/size boundary, concurrent duplicate submissions, and scheduling raced against rejection.
- The original implementation verification recorded five Playwright checks: security boundary and keyboard navigation; the connected recruitment workflow; daylight-saving time conversion; readable responsive layouts and reduced motion; and network-failure recovery. No browser page errors occurred in the connected flow.
- Angular production compilation passes. Backend Maven verify/package passes with MySQL migration and JPA validation. A fresh test schema was successfully migrated; subsequent runs validate and reuse it.
- Restart verification confirms application/history/snapshot, CV byte hash and inbox persistence. An upcoming interview receives exactly one eligible reminder after startup; a further restart verifies deduplication.
- Desktop and narrow-width screenshots were visually inspected against the Executive Navy reference. Checked narrow screens do not overflow horizontally. These screenshots document the interface at the time of the implementation checks.

Fifteen additional direct API role/ownership/session assertions passed; see security_audit.log and docs/functional_security_ui_audit.md.

Verification logs and screenshots are stored in part1-6/q5/evidence. The subsequent interface revision passed nine targeted UI tests and four read-only regression tests, with 52 responsive checks and 14 automated accessibility scans; those results are recorded in docs/ui_refinement_report.md.

## 10. Implementation limitations

Local in-process notification callbacks have no durable replay guarantee. Reminder processing requires the backend to be running. Filters/sorting operate on small complete lists rather than implementing production-scale pagination/search. A company code is shown once and shared manually; no recovery/invitation administration is added. CVs remain on local private storage. No real email is sent.

Browser checks use Chromium on this machine, not every browser or physical device. Flyway emits an advisory that this MySQL server is newer than its tested support range; the project's actual migrations and MySQL integration checks passed. The checks establish the behavior of the tested local workflows; they do not cover every browser, deployment environment, or failure condition.

## 11. Source code and verification files

- web_app/README.md — setup, demo, run, test and restart commands.
- web_app/backend/src/main/java — implemented Java classes.
- web_app/backend/src/test/java — unit and MySQL integration tests.
- web_app/frontend/src/app — Executive Navy Angular screens/components.
- web_app/frontend/e2e — repeatable browser checks and synthetic CV.
- part1-6/q5/pattern_implementation_map.md — design-to-code crosswalk.
- part1-6/q5/evidence — actual logs, summary and screenshots.
- docs/progrss_check_points.md — implementation steps, corrections and completion record.
