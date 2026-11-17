# Question 2 — Justification of the Selected Design Patterns

**Project 5: Recruitment and Job Application Platform**

Builder handles job creation, Strategy handles job ordering, Observer handles recruitment notifications, and Chain of Responsibility handles application eligibility checks.

## 1. Builder — constructing job postings

**Problem.** A posting contains a title, description, requirements, location, employment type, and application deadline, with optional information such as a salary range. A constructor with many positional arguments is difficult to read and makes it easy to interchange similar values. Multiple constructors for different optional combinations would also complicate creation.

**Application.** `JobService` uses a `JobPostingBuilder` to assemble a `JobPosting` through named operations, such as `title(...)`, `description(...)`, `requirements(...)`, `location(...)`, `employmentType(...)`, `deadline(...)`, and optional `salaryRange(...)`, followed by `build()`. The result starts as a draft. Publication remains a separate operation that checks all publication requirements.

**Advantage over simpler alternatives.** A short constructor would be sufficient for an object with only a few required fields. For this richer posting, Builder makes the meaning of each value explicit and supports optional details without many overloaded constructors. Compared with scattered setter calls, it gives the service one clear construction path and a final build step.

**Tradeoff.** Builder adds a class and methods, so it should be used for the posting rather than every small DTO. It does not replace input validation, authorization, or publication rules, and the posting need not become immutable after construction.

## 2. Strategy — choosing how jobs are ordered

**Problem.** Candidates may want either recently published opportunities or jobs whose deadlines are approaching. The listing process should reuse its filtering logic while allowing the ordering behavior to change.

**Application.** `JobSortStrategy` defines the common ordering operation. `NewestFirstSortStrategy` orders by publication time descending; `DeadlineSoonestSortStrategy` orders by deadline ascending. `JobService` delegates to the implementation corresponding to the candidate's selected option. Both strategies uses a deterministic ID tie-breaker. They operate on the same filtered set of available jobs.

**Advantage over simpler alternatives.** Two inline comparator branches would be shorter initially. Strategy gives each ordering rule a clear name, a separate implementation, and an independent test while keeping the listing flow unchanged. It also directly reflects the comparator-based sorting example taught in the course. A small selector may still choose the strategy; the ordering algorithms remain outside that selector.

**Tradeoff.** Two classes and an interface introduce more structure than a small conditional. The implementation provides these two ordering options. For a small demonstration dataset, in-memory sorting is sufficient. If pagination is introduced, sorting must happen before the result is sliced into pages.

## 3. Observer — reacting to recruitment events

**Problem.** A new application should notify company recruiters; a status change or interview update should notify the candidate. Putting every recipient-specific notification rule directly into application and interview services would mix recruitment logic with notification handling.

**Application.** `RecruitmentEventPublisher` maintains registered `RecruitmentObserver` subscribers and provide subscription, unsubscription, and publication operations. `RecruiterNotificationObserver` handles relevant new-application events, while `CandidateNotificationObserver` handles relevant status and interview events. Observers uses `NotificationService` to persist in-app notifications for the intended recipients. The subscribers are application objects, not the candidate/recruiter user records themselves.

Examples include `ApplicationSubmitted`, `ApplicationStatusChanged`, `InterviewScheduled`, `InterviewRescheduled`, and `InterviewCancelled`. Dispatch occurs only after the business transaction commits; notification persistence uses a separate transaction.

**Advantage over simpler alternatives.** Direct calls to a notification service would be reasonable for one fixed notification. Observer keeps recruitment services dependent on an event publisher rather than each concrete listener. Additional reactions can subscribe without adding their logic to the business use case. The same mechanism supports several recruitment event types with recipient filtering in the listeners.

**Tradeoff.** Event flow is less direct than an ordinary method call, so event types and subscribers must stay explicit and easy to trace. In-process Observer delivery is not a message queue and does not guarantee recovery after a process failure. A process crash can therefore lose an undelivered notification. Notifications are stored in the application inbox; email is not used.

## 4. Chain of Responsibility — validating application submissions

**Problem.** Accepting an application requires several checks: the candidate must have the required profile information and a CV, the job must be open before its deadline, and the candidate must not already have applied. A failed check should stop submission immediately.

**Application.** `ApplicationService.submit()` passes an `ApplicationSubmissionContext` to linked `ApplicationValidationHandler` objects in this order:

1. `ProfileCompleteHandler` checks the required candidate profile fields and current CV.
2. `JobOpenHandler` checks publication status and application deadline.
3. `DuplicateApplicationHandler` checks for an existing application by that candidate to that job.

Each handler either reports a business validation error and stops, or forwards the context to its next handler. Only after the chain succeeds does the service persist the application, submitted profile/CV reference, and initial history. Authentication and role checks happen before this chain.

**Advantage over simpler alternatives.** A few `if` statements in the service would require less code. The chain makes each eligibility rule separately understandable and testable, expresses the short-circuit flow directly, and allows rules to be reordered or extended without turning the submission method into a large block of checks. Its use here demonstrates the sequential validation form of Chain of Responsibility.

**Tradeoff.** The chain adds indirection, so it remains short with explicit configuration. A pre-insert duplicate check cannot prevent two concurrent requests from both passing. A unique database constraint on candidate and job is still required, with conflicts translated into a clear response. The pattern organizes checks; it does not replace database integrity.

## How the patterns work together

The patterns have distinct responsibilities within the same platform:

1. The recruiter creates a posting using **Builder** and publishes it after validation.
2. The candidate browses available jobs using the chosen **Strategy**.
3. The candidate submits an application through the **Chain of Responsibility**.
4. After the application commits, **Observer** listeners create notifications for company recruiters.
5. Later status and interview changes use the same Observer mechanism to notify the candidate.

Together, the patterns separate construction, sorting, validation, and notification responsibilities. Application status transitions use an enum and explicit business rules; they are not counted as a fifth State pattern. Likewise, using Spring-managed objects does not constitute a separate custom Singleton implementation.

## References

Pattern definitions:

- [Builder — construction through explicit steps](https://refactoring.guru/design-patterns/builder).
- [Strategy — interchangeable algorithms behind a common interface](https://refactoring.guru/design-patterns/strategy).
- [Observer — publisher/subscriber notification](https://refactoring.guru/design-patterns/observer).
- [Chain of Responsibility — linked handlers and short-circuit processing](https://refactoring.guru/design-patterns/chain-of-responsibility).

Assignment source: [SDT Project Details.pdf](../../SDT%20Project%20Details.pdf), project 5, questions 1–2, page 10.
