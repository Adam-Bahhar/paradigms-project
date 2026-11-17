# Design-to-implementation map

All Java paths below are relative to `web_app/backend/src/main/java/ro/fils/recruitment`. This document reconciles implementation with questions 1–4 without rewriting those academic artifacts.

| Pattern | Actual participants | Working entry point | Evidence |
| --- | --- | --- | --- |
| Builder | `jobs/JobPostingBuilder`, `jobs/JobPosting`, `jobs/JobService` | `JobService.createDraft()` builds a job using named fluent steps after resolving company/author. | PatternTest builder checks; browser creates/publishes a role; RecruitmentIT publication checks. |
| Strategy | `jobs/JobSortStrategy`, `NewestFirstSortStrategy`, `DeadlineSoonestSortStrategy`, `JobSortOption`, `JobService` | `JobService.search()` filters then delegates to selected sorting behavior. | Sorting unit/integration checks; browser changes ordering. |
| Chain of Responsibility | `applications/ApplicationValidationHandler`, `ProfileCompleteHandler`, `JobOpenHandler`, `DuplicateApplicationHandler`, `ApplicationSubmissionContext`, `ApplicationService` | `submit()` executes profile → open-job/deadline → duplicate checks before persistence. | Short-circuit unit test; profile/duplicate/expiry failures in HTTP/MySQL checks. |
| Observer | `notifications/RecruitmentEventPublisher`, `RecruitmentObserver`, `RecruiterNotificationObserver`, `CandidateNotificationObserver`, `RecruitmentEvent`, `RecruitmentEventType`, `NotificationService` | Business services register callbacks; `afterCommit()` invokes `publish()`; observers persist recipient-specific notifications. | Subscriber-failure isolation, rollback/no-event, two recruiter recipients, candidate status/interview notifications, inbox UI. |

## Integrated class diagram mapping

- `RecruitmentApi` represents `identity/AuthController`, `company/CompanyController`, `candidates/CandidateController`, `jobs/JobController`, `applications/ApplicationController`, `interviews/InterviewController`, and `notifications/NotificationController`.
- `RecruitmentRepositories` expands into the ten entity-specific Spring Data repository interfaces.
- Domain entities keep the planned names and associations. Simple foreign-key identifiers are used rather than eager object graphs; service checks enforce cross-entity ownership and the database enforces foreign keys.
- The class diagram's role/status/mode enum labels describe constrained domain vocabularies. The PoC persists them as string columns and validates transitions/input at the service/domain boundary. `JobSortOption` and `RecruitmentEventType` are Java enums. This storage representation difference is deliberate; it does not implement the State pattern.
- `BaseEntity` provides generated identity; DTO maps and framework/session classes were intentionally abbreviated in question 3. No persistence entity is returned directly by controllers.
- `InterviewReminderWorker.createReminderOnce()` is the transactional helper behind `InterviewReminderScheduler`; the diagram's reminder responsibility is split to ensure Spring's transaction proxy is invoked correctly. Normal event notifications go through `NotificationService` as designed.
- The explicit `InterviewService.action()` delegates to entity cancel/complete behavior and handles the corresponding controller routes. The design's cancel/complete use cases are therefore implemented without requiring an identical service signature for every action.
- The Builder is single-use; required company and author enter through its constructor. Publication validation remains separate. A missing draft deadline is nullable until publication.

## Sequence diagram correspondence

**Question 4 / submission:** CSRF/session/role → endpoint validation → transactional candidate/job/CV lookup → handler chain → application snapshot and initial history → commit → recruiter observer callbacks → in-app notification transactions → 201 response. Racing duplicates are rejected by database uniqueness as well as the precheck.

**Question 4 / interview:** status progression commits with history and notifies the candidate; a separate request locks/rechecks the current application and persists an interview; only after that commit is its event published. Failed scheduling never reverses the earlier stage change. Candidate DTOs omit recruiter feedback. Parent application locking/version increments coordinate scheduling with terminal transitions.

## Framework and scope choices

Server sessions/CSRF, Bean/JPA configuration, transactional callbacks, optimistic versions, parent write locks and local PDF storage support the demonstration. They are not claimed as extra GoF patterns. There is no custom Singleton/Object Pool, real/simulated email, broker, microservice deployment, CI/CD, offer-acceptance workflow, calendar collision engine or production durability guarantee.

Existing question 1–4 artifacts are preserved. The preservation checksum file under docs can verify they were not changed during implementation.
