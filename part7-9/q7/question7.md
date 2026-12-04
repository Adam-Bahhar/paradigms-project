# Question 7 — Microservices implementation

## 1. Service structure
The platform has two independent Java/Spring Boot applications. Recruitment owns authentication, company membership, candidate profiles and PDF CVs, jobs, applications, histories, interviews, reminder eligibility and the outbox. Notification owns notifications, read state and processed-event identifiers. Each service has its own Maven build, Docker image, migrations, database schema and database account. A single MySQL container hosts both schemas; neither service queries the other's tables.

Angular provides the candidate and recruiter interface. Nginx serves the production frontend and proxies same-origin /api requests to Recruitment. The Editorial Navy interface uses ivory surfaces, navy navigation, gold actions and locally bundled serif/sans-serif fonts. Forms, status actions and visible navigation follow the authenticated role and backend ownership rules.

## 2. Inter-service REST communication
Recruitment authenticates the browser session and derives the notification recipient from the authenticated account. Its notification facade calls Notification's internal REST endpoints using X-Service-Key. The browser cannot supply a trusted recipient or reach the internal service directly in the default Compose deployment.

```java
Long id = actors.current().id;
return client
    .get()
    .uri(path + "?recipientId=" + id)
    .retrieve()
    .body(Object.class);
```

Notification lists that recipient's inbox, counts unread records and marks a record read only when its recipient matches. A service timeout produces a recoverable inbox-unavailable response without preventing job search or application processing. Notification creation uses the asynchronous path described in Question 8; REST reads remain a real inter-service interaction in the final system.

## 3. Core recruitment behavior
Candidates register, edit a professional profile, upload a readable PDF CV of at most 5 MiB, search jobs, apply, follow status history and view interviews. Recruiters create or join a company through a private join code, manage openings, review applicants, progress or reject applications, and schedule or update interviews. Feedback is available only to company recruiters after completion. Applications retain the submitted profile and CV even when the candidate changes their current profile.

Job creation uses Builder; public ordering selects a newest-first or deadline-first Strategy; application eligibility passes through the profile/CV, available-job and duplicate handlers; explicit Observer participants map committed recruitment events to candidate/recruiter messages. Status progression remains SUBMITTED, SCREENING, INTERVIEW, OFFERED, HIRED, with rejection/withdrawal as terminal alternatives. No stage skipping or reapplication is permitted.

## 4. Docker and API testing
From part7-9Implementation, Windows users run scripts/setup.ps1; macOS/Linux users run sh scripts/setup.sh. The helper creates local secrets without overwriting existing settings. Start with docker compose up --build -d --wait, then open http://127.0.0.1:4300. Stop with docker compose stop; the named MySQL, RabbitMQ and CV volumes preserve records. The README contains demo logins and troubleshooting.

The exported Postman collection and environment are in postman/. Run from the implementation directory so the PDF upload fixture resolves correctly. The collection covers registration/login/logout, company create/join/edit, jobs and sorting, profile/CV, applications and stage management, interviews, inbox/read state and selected permission/conflict cases. It creates separate QA identities; it must run against a disposable test deployment rather than the final curated demo dataset.
