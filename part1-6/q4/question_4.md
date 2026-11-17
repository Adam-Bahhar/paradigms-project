# Question 4 — Detailed UML Sequence Diagrams

**Project 5: Recruitment and Job Application Platform**

## Main use cases

The sequence diagrams represent candidate application submission and recruiter progression followed by interview scheduling. They show the authenticated HTTP requests, service calls, validation, persistence, transaction boundaries, and notification delivery involved in each use case.

## Diagram 1 — Candidate submits an application

**Goal.** Submit one valid application to an available job and notify the company's recruiters.

**Preconditions.** The candidate has registered and logged in. The job and candidate profile exist. Successful submission additionally requires the profile's required details, a current valid PDF CV, a published job before its deadline, and no previous application by this candidate to that job. The diagram checks these conditions rather than assuming they all hold.

The Angular client submits the job application. Spring Security checks the session, role, and CSRF token. The HTTP endpoint validates the request DTO and obtains the actor from the authenticated principal. `ApplicationService.submit()` loads the relevant records inside a transaction and constructs an `ApplicationSubmissionContext`.

The Chain of Responsibility runs `ProfileCompleteHandler`, `JobOpenHandler`, and `DuplicateApplicationHandler` in order. Each handler stops submission on failure; otherwise it forwards to the next. When the chain passes, the service persists a SUBMITTED application with the profile snapshot, retained CV reference, and initial history entry. A database unique constraint protects against concurrent duplicates even when both requests passed the earlier existence check.

Only a successful commit dispatches `ApplicationSubmitted` through `RecruitmentEventPublisher`. `RecruiterNotificationObserver` resolves the company's recruiter recipients and requests an in-app notification for each. `CandidateNotificationObserver` ignores this event type. Notification writes use separate transactions. The candidate receives a 201 response containing the submitted application, and Angular displays its initial status/history.

**Alternative outcomes.** The diagram shows authentication/CSRF failures, invalid request data, absent job, incomplete profile/CV, closed or expired job, duplicate submission, racing unique-constraint failure, and database/commit failure. Failed business transactions dispatch no event and leave no partial application/history. A notification delivery error after commit is isolated and logged; it does not undo the submitted application. Durable replay is outside this local proof of concept.

**Postconditions on success.** Exactly one application and its initial history are committed, the original submitted data remains linked, and the normal notification path creates notifications for the company's recruiters. Job construction and search precede application submission and therefore occur outside this sequence.

## Diagram 2 — Recruiter advances an applicant and schedules an interview

**Goal.** Advance a screened applicant to the interview stage, then schedule an interview and notify the candidate.

**Preconditions.** The recruiter is authenticated and belongs to the job's company. The selected application is in SCREENING and the client holds its expected version. Interview scheduling additionally requires the application still to be in INTERVIEW, a future start, an end after the start, a valid display time zone, and the required link/location for the selected mode.

**Transaction A: progression.** Angular requests a change to INTERVIEW. The secured endpoint validates input; `ApplicationService.changeStatus()` loads the application and checks company ownership, expected version, and the allowed transition. It saves the changed status and history atomically. After a successful commit, the status event produces a candidate notification through the Observer mechanism. The diagram uses a UML reference fragment for this dispatch to avoid repeating the full notification flow.

**Transaction B: scheduling.** After receiving the new stage, the recruiter submits a separate scheduling request. `InterviewService.schedule()` rechecks current ownership, stage, and time/mode rules, then saves a SCHEDULED interview with schedule version 1. Persistence must also detect a concurrent application transition so a new interview cannot be silently attached to a terminal application. Locking the application during scheduling coordinates this check with concurrent status changes.

After transaction B commits, `RecruitmentEventPublisher` sends `InterviewScheduled` to the observers. The diagram expands the candidate observer's call to `NotificationService` and its separate database transaction. Other subscribers ignore irrelevant event types; their lifelines are omitted here for readability. Angular receives 201 and shows the scheduled interview. The candidate can subsequently read its schedule/details through authorized endpoints; private recruiter feedback is excluded from candidate responses.

**Alternative outcomes.** Both requests include security and DTO failure paths. Business failures include missing/foreign-company applications, invalid or stale transitions, invalid scheduling details, concurrent changes, persistence failures, and commit failures. A scheduling failure rolls back transaction B only. The already committed INTERVIEW stage from transaction A remains intact so the recruiter can correct the scheduling form and try again.

**Postconditions on success.** Status/history and interview data are committed through their respective transactions, and the normal Observer paths create the candidate's in-app notifications. Reminders are processed later by the scheduler, not during this scheduling request. Rescheduling, feedback, cancellation, job publication, and profile maintenance remain separate operations outside these two primary use cases.

## UML notation

Solid arrows denote calls; dashed arrows denote returns. Activation bars show execution. A break fragment terminates a failed interaction; loop repeats notification creation for recruiter recipients; ref identifies the shared after-commit notification sequence. Notes identify transaction boundaries.

## References

- SDT Project Details.pdf, project 5, question 4, page 10.
- [PlantUML sequence diagram notation](https://plantuml.com/sequence-diagram).
