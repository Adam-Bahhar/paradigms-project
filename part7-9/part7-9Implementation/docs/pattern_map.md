# Q7–Q9 pattern map

Recruitment owns all four explicit Java patterns. Notification owns independent inbox persistence and consumption.

| Pattern | Files in Recruitment `src/main/java/ro/fils/recruitment` | Workflow |
| --- | --- | --- |
| Builder | `jobs/JobPostingBuilder.java`, `JobService.java` | Draft construction with named steps; separate publication checks |
| Strategy | `jobs/JobSortStrategy.java`, `NewestFirstSortStrategy.java`, `DeadlineSoonestSortStrategy.java` | Search sorting selected at runtime |
| Chain of Responsibility | `applications/ApplicationValidationHandler.java`, `ProfileCompleteHandler.java`, `JobOpenHandler.java`, `DuplicateApplicationHandler.java` | Submission stops at the first ineligible rule |
| Observer | `events/RecruitmentEventPublisher.java`, `RecruitmentObserver.java`, `CandidateNotificationObserver.java`, `RecruiterNotificationObserver.java` | Committed outbox events mapped to recipient messages before durable broker publication |

Observer mapping failure leaves the event pending. The broker is an inter-service transport, not itself the implementation of the Observer pattern. Application submission, progression and interview booking remain separate HTTP transactions.

Status: pattern unit tests and connected MySQL/browser workflows pass locally; CI execution remains tracked separately in the progress log.
