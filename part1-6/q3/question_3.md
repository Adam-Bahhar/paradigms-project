# Question 3 — Integrated UML Class Diagram

**Project 5: Recruitment and Job Application Platform**

## Scope of the design

The integrated class diagram models users, candidate and company profiles, CV documents, jobs, applications, status history, interviews, and notifications. Builder, Strategy, Chain of Responsibility, and Observer are connected to these domain classes within a single modular backend design.

## Core classes and relationships

A `User` has a candidate or recruiter role and exactly one matching profile. A candidate owns uploaded `CvDocument` records and can select a current CV. A recruiter may initially have no company during onboarding; after joining, multiple recruiters can belong to the same `Company`.

A company publishes many `JobPosting` records, each authored by one of its recruiters. A `JobApplication` connects one candidate to one job and retains the submitted profile snapshot and CV reference. This preserves the original submission when a candidate later changes their profile or uploads a replacement CV. A unique candidate/job database constraint prevents duplicate applications.

Each application has one or more `ApplicationStatusHistory` entries, including its initial submission, and zero or more `Interview` records. A history entry identifies the acting user and timestamp. Each interview identifies its recruiter interviewer, schedule, mode, status, and private feedback. A `Notification` belongs to exactly one recipient user.

## Pattern integration in the class diagram

**Builder.** `JobService` is the creation client, `JobPostingBuilder` provides named construction operations, and `JobPosting` is the resulting product. The builder creates a draft; publication independently validates the required fields and deadline. A connected Builder note identifies all three participants.

**Strategy.** `JobService` delegates ordering to the `JobSortStrategy` interface. `NewestFirstSortStrategy` and `DeadlineSoonestSortStrategy` realize that interface. `JobSortOption` represents the candidate's selection. Both strategies order the same filtered set and use an ID tie-breaker. The Strategy note connects to the context, interface, and both implementations.

**Chain of Responsibility.** `ApplicationService` sends an `ApplicationSubmissionContext` to the chain head. `ApplicationValidationHandler` defines `handle()`, a protected validation step, and a next-handler reference. `ProfileCompleteHandler`, `JobOpenHandler`, and `DuplicateApplicationHandler` specialize it. Each check either fails or forwards to the next; only a successful complete chain permits persistence. The chain note connects to the client, context, base handler, and concrete handlers.

**Observer.** `RecruitmentEventPublisher` maintains subscribers through the `RecruitmentObserver` interface. `RecruiterNotificationObserver` handles new-application events; `CandidateNotificationObserver` handles relevant status and interview events. Both delegate notification persistence to `NotificationService`. A typed `RecruitmentEvent` carries identifiers and display data. The Observer note connects to the publisher, interface, and concrete subscribers.

## Service and transaction responsibilities

Feature services coordinate ownership checks, domain rules, and persistence. Application creation plus initial history, or a status change plus its history, is one transaction. Application/interview events are dispatched only after that transaction commits. Observers write notifications in separate transactions. This is an in-process mechanism with no durable replay guarantee, not a broker implementation.

`InterviewService` manages scheduling and feedback. Rejection or withdrawal cancels scheduled interviews within the application transaction. Advancing an application to INTERVIEW and then scheduling an interview remain separate use cases and transactions. `InterviewReminderScheduler` checks upcoming schedules and calls `NotificationService` with a uniqueness key containing recipient, interview, schedule version, and reminder type.

`CandidateService` authorizes CV access and delegates private file operations to `CvStorageService`. MySQL stores entity data and file metadata; local disk stores PDF bytes. The UI never receives password hashes, storage keys, or recruiter-only feedback through candidate responses.

## UML notation and deliberate abstractions

Class compartments show representative attributes and operations, with `+` public, `-` private, and `#` protected visibility. Association end labels show multiplicities. Hollow triangles show inheritance or interface realization; dashed arrows show dependencies; the open diamond shows the publisher's registered subscriber collection. Ordinary associations avoid implying that deleting a profile automatically deletes retained application documents.

`RecruitmentApi` groups feature controller responsibilities for readability; it is a design facade rather than a requirement to implement one large controller. `RecruitmentRepositories` groups persistence ports implemented as per-entity repository interfaces in Java. Routine DTO fields, getters/setters, framework internals, and infrastructure classes are omitted. Method parameters written as `input` represent request DTOs defined by the API contract.

Recruitment statuses use an enum with explicit transition rules, not the State pattern. Reminder scheduling is a normal service responsibility, not an extra pattern. No email delivery or email simulation is included. The diagram concentrates on domain relationships and pattern participants; routine framework details are omitted.

## Sources

- Assignment: `SDT Project Details.pdf`, project 5, question 3, page 10.
- Project baseline: `docs/SRS.md`, `docs/app_architecture.md`, and `docs/implementation_master_plan.md`.
- Diagram syntax and rendering: [PlantUML class diagrams](https://plantuml.com/class-diagram) and [command-line documentation](https://plantuml.com/command-line).
