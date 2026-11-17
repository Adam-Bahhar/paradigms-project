# Question 6 — Software Architecture Evaluation

**Project 5: Recruitment and Job Application Platform**

## 1. System requirements and evaluation criteria

The recruitment platform connects candidates with company recruiters. It manages professional profiles and PDF CVs, company membership, job publication and search, applications and status history, interviews, and in-app notifications. Its stack is Angular, Spring Boot, and MySQL.

The three alternatives are a modular monolith, REST-based microservices, and a distributed event-driven architecture. They are evaluated by development effort, deployment complexity, data consistency, failure handling, and suitability for the recruitment workflows. Company ownership, CV privacy, duplicate prevention, and valid application/interview transitions apply to every alternative.

The modular monolith is implemented. The distributed alternatives are architectural proposals. Each architecture is represented by a component diagram and a deployment diagram.

## 2. Alternative A — Modular monolithic architecture

### Structure and responsibilities

Angular calls one Spring Boot application. That application contains feature modules for identity, companies, candidates/CVs, jobs, applications, interviews and notifications. Controllers enforce the HTTP boundary; services coordinate authorization and transactions; repositories persist entities to one application-owned MySQL schema. PDF bytes are kept in private local storage and downloaded through authorized endpoints.

The backend is one deployable executable, even though its packages have separate responsibilities. Builder constructs job drafts, Strategy selects job ordering, the validation chain checks application eligibility, and Observer connects committed recruitment changes to notification subscribers. These patterns do not make the system distributed.

### Interactions and data flow

On submission, the secured controller derives the candidate from the session. The application service loads the candidate, current CV and job; runs profile, availability/deadline and duplicate handlers; then persists an application snapshot and initial history together. Database uniqueness protects concurrent candidate/job requests. A successful commit triggers the local event publisher. Observers create recipient notifications in separate transactions. A failed notification does not reverse an already committed application.

Recruiter progression atomically updates status and history, including cancellation of scheduled interviews on rejection/withdrawal. Interview scheduling is a separate request and transaction, as in question 4. The reminder scheduler queries authoritative interview data and uses a unique recipient/interview/schedule-version key. Angular reads the authorized inbox through the same API.

### Deployment

The current local topology has a browser, Angular development server on loopback port 4200, Spring Boot on 8080, the existing MySQL server on 3306, and private CV disk storage on the student's machine. The Angular server proxies /api calls. The frontend server is not an additional business microservice. A packaged variation could serve the Angular static build through a web server while retaining one backend executable; that is not required to explain the current deployment.

### Advantages for this project

- A small number of processes makes setup, demonstrations and debugging straightforward.
- Application/history and application/interview cancellation rules can use local database transactions and a common lock order.
- Existing Java classes and both sequence diagrams map directly to running features; no network adapter is needed between business modules.
- A single schema and private local CV directory simplify persistence and restart demonstrations.

### Disadvantages and failure behavior

- Backend modules deploy and restart together. A stopped Java process also stops API access and reminders.
- A busy notification path shares runtime resources with recruitment; scaling is for the whole backend rather than an individual module.
- Package boundaries need discipline to avoid direct coupling through shared tables/services.
- Current after-commit events are in memory: a crash between business commit and notification persistence can lose a notification. Observer is not durable messaging. The shared host/database are common failure points.

**Assessment:** strongest fit for the current school demonstration. Its main benefit is development and presentation simplicity while retaining clear business rules.

## 3. Alternative B — REST-based microservices

### Structure and ownership

Use two independently deployable Spring Boot services. **Recruitment Service** owns identity/session authorization, companies, candidate profiles/CVs, jobs, applications, history and interviews. **Notification Service** owns notifications, read state and request-deduplication records. This is a deliberate small initial split: extracting every entity into a service would add unnecessary distributed transactions.

Each service accesses only its own schema with its own database account. The two schemas may share one physical MySQL server for a school demonstration, but that does not give physical failure isolation. User/application/interview identifiers in notifications are logical references; there are no cross-service table joins or foreign keys. Per-service data ownership is a defining boundary, not just separate controller packages. [AWS database-per-service guidance](https://docs.aws.amazon.com/prescriptive-guidance/latest/modernization-data-persistence/database-per-service.html).

Recruitment remains the owner of interview eligibility and the reminder schedule. It sends notification/reminder delivery commands to Notification Service. Thus the extracted service owns the inbox and delivery, while the original source of interview truth stays together with application transitions. This keeps reminder eligibility consistent with application and interview state.

### Interactions and data flow

After a recruitment transaction commits, a notification adapter sends an authenticated REST command containing a unique request ID, trusted recipient ID and display payload. Notification Service commits the inbox item and request ID together; repeating a request does not create another notification. Responses have bounded timeouts; transient failures may receive bounded retries. This basic REST alternative does not promise durable recovery if the recruitment process crashes before sending the command.

Angular continues to call the public recruitment facade. For inbox/read-state operations, that facade derives the user from its session and proxies a service-authenticated request. Notification Service does not trust an arbitrary browser-supplied recipient. It is not exposed as an unprotected public endpoint, and it does not receive CV bytes or passwords.

There is no global transaction across the two services. If notification delivery fails, an application may remain successfully submitted while the inbox has not yet updated. Service health and business success are therefore distinct. Keeping interview/status changes in Recruitment Service avoids a saga for those tightly related rules.

### Deployment

Deploy the frontend/static web server, recruitment executable and notification executable as distinct processes. Recruitment and notification services can be restarted independently, and communicate over a private authenticated HTTP connection. Recruitment alone mounts private CV storage. Each service owns its schema/account. On an externally hosted setup, use HTTPS and protect internal credentials; local loopback HTTP is a demonstration choice, not a public security design.

Each executable can be packaged in its own container, with separate configuration and database credentials.

### Advantages for this project

- The notification boundary is understandable and can be extracted from existing Observer subscribers/adapters.
- Independent service releases/restarts and separate ownership can be demonstrated with only two business services.
- Notification workload can be scaled separately if later evidence requires it.
- It directly prepares the two-service and inter-service communication requirements of question 7.

### Disadvantages and failure behavior

- HTTP outages, timeouts, duplicate retries, service credentials and partial success require explicit handling.
- Two applications, schemas and logs increase setup and debugging work for a small team.
- Splitting deployments does not automatically provide high availability, especially on one laptop or one database server.
- After-commit HTTP by itself has a crash window. A persisted delivery-request/outbox mechanism would improve recovery but would add scope beyond this simplest REST comparison.

**Assessment:** appropriate for the mandated next stage, but more operational work than the current proof of concept needs.

## 4. Alternative C — Distributed event-driven architecture

### Structure and event boundaries

Use a recruitment producer, a message broker such as RabbitMQ, and a notification consumer with its own MySQL schema. The producer owns recruitment business records and a transactional outbox. The consumer owns its inbox, processed event IDs and a small interview schedule projection used by its reminder worker. A relay publishes committed outbox records; there is no direct database access across the service boundary.

Producers, consumers and event channels are the main building blocks of an event-driven style. Here, recruitment commands still use REST, but the primary integration between recruitment and notification processing is asynchronous messaging. [Microsoft event-driven architecture guide](https://learn.microsoft.com/en-us/azure/architecture/guide/architecture-styles/event-driven).

Microservices and event-driven architectures can coexist. Here, the REST alternative uses synchronous delivery commands, while the event-driven alternative uses asynchronous broker-mediated events. The monolith’s local Observer callbacks do not cross a process boundary.

### Submission and status/interview data flow

The producer commits the application/history and an ApplicationSubmitted outbox record in the same local database transaction. Similarly, status/interview changes commit their business data and corresponding outbox records together. The relay polls committed records and publishes event IDs, aggregate IDs, versions, schema version and minimal display data. CV documents and credentials are not included in events.

RabbitMQ routes events to a durable notification queue. The consumer checks the event ID and version, then commits the notification/projection and processed-event record together. It acknowledges delivery only after that commit. The relay marks confirmed outbox publications as dispatched; uncertain publications can be retried. Publisher confirms and consumer acknowledgements address different delivery boundaries; neither proves that every end-to-end business action happened exactly once. [RabbitMQ acknowledgement documentation](https://www.rabbitmq.com/docs/confirms).

At-least-once delivery may produce duplicates, so deduplication is required. Reliable delivery requires broker persistence, persistent messages, retry handling, and a dead-letter path. After a crash, unacknowledged/unconfirmed work can be retried under the configured protocol. [RabbitMQ reliability guide](https://www.rabbitmq.com/docs/reliability).

### Interview projection and reminder consistency

Scheduling, rescheduling and cancellation events update a consumer-side schedule projection. A monotonically increasing interview version distinguishes scheduling, rescheduling, and cancellation events. The consumer ignores older aggregate versions, deduplicates event IDs, and creates reminder records uniquely per recipient/interview/schedule version. For the small prototype proposal, process related events in a consistent aggregate order and avoid parallel updates to the same projection.

This remains eventually consistent. If a cancellation is committed but its event is delayed, the projection can briefly appear scheduled and a stale reminder is possible. The projection therefore cannot guarantee immediate consistency with the source. Stronger guarantees would require additional source validation/coordination or keeping reminder eligibility in Recruitment Service; either approach adds coordination between the services. Inbox target pages must always recheck current authoritative application/interview permissions and state.

### Deployment

The deployment adds a RabbitMQ runtime and persistent broker volume between the recruitment and notification runtimes. Recruitment mounts its private CV volume and owns its business/outbox schema; notification owns its inbox/projection/deduplication schema. Static frontend delivery and session-authorized inbox proxying remain unchanged. AMQP(S) carries events; authenticated REST may still carry inbox reads. All processes can run on one demo host, but a single-host installation still has a shared host failure point.

### Advantages for this project

- A temporary notification outage need not block a successful application submission; queued work can be processed later.
- A transactional outbox closes the business-commit/before-publish crash gap that exists with a simple after-commit network call.
- Additional notification consumers can subscribe without adding their delivery logic to recruitment use cases.
- It provides a coherent direction for the asynchronous communication required by question 8.

### Disadvantages and failure behavior

- The broker, relay, retry/dead-letter path, event contracts, deduplication and projection versions introduce substantial teaching/debugging work.
- Updates are not instantly consistent across services; cancellation/reminder races need careful explanation and testing.
- Durable broker state, consumer commits and outbox handling must all be implemented correctly. There is no automatic exactly-once guarantee.
- Correlating a user request with delayed consumer behavior is harder than following local method calls or one REST exchange.

**Assessment:** useful as a later distributed exercise, particularly for notifications, but the most complex initial choice for this team and scope.

## 5. Side-by-side comparison

The judgments below are qualitative and specific to this project. They are not measured latency, cost, throughput or availability results.

| Criterion | Modular monolith | REST microservices | Distributed event-driven |
| --- | --- | --- | --- |
| Backend deployables | One executable | Two independent executables | Two executables plus broker and relay responsibility |
| Primary integration | Local calls and Observer | Authenticated HTTP commands | Broker-mediated events |
| Data ownership | One application schema | Schema/account per service | Schema/account per service; outbox/projection/dedup data |
| Business consistency | Local transactions for related rules | Local recruitment transactions; notification partial success | Local source/outbox atomicity; consumer eventual consistency |
| Notification crash recovery | Current callbacks not durably replayed | Basic HTTP retries retain a crash window | Proposed outbox/broker replay with duplicate handling |
| Setup/debug effort | Lowest for existing code | Moderate | Highest of these alternatives |
| Independent scaling | Whole backend scales together | Per service | Producers/consumers separately; broker must be operated |
| Fit for current Q1–6 scope | Strongest | More work than needed | Excess complexity for initial proof of concept |
| Fit for later coursework | Must be split for Q7 | Natural Q7 starting point | Natural integration direction for Q8 |

## 6. Recommendation and evolution path

**The modular monolith is the most suitable architecture for the current first-stage school project.** Its single backend, local transactions, small deployment and direct connection between UML and Java classes make the four design patterns easier to implement, test and present. The existing question 5 application already follows that choice. Its simplicity is particularly useful for the limited proof-of-concept scope.

The later microservices stage can extract Notification Service while keeping application and interview rules in Recruitment Service. Builder, Strategy, and the validation chain remain within Recruitment Service; Observer subscribers delegate notification delivery through an adapter. Broker-based events can subsequently replace synchronous delivery when asynchronous communication is required.

The component and deployment diagrams distinguish the implemented monolith from these proposed distributed alternatives. The comparison is qualitative: no distributed alternative has been deployed or benchmarked.

## 8. References

- Assignment: SDT Project Details.pdf, project 5, question 6, page 11; source for the required alternatives and deliverables.
- Local baseline: docs/SRS.md, docs/app_architecture.md, question 5 implementation and pattern map, and question 3–4 UML sources.
- [AWS: Database-per-service pattern](https://docs.aws.amazon.com/prescriptive-guidance/latest/modernization-data-persistence/database-per-service.html) — per-service ownership and persistence boundaries.
- [Microsoft: Event-driven architecture style](https://learn.microsoft.com/en-us/azure/architecture/guide/architecture-styles/event-driven) — producers, consumers, channels and asynchronous tradeoffs.
- [RabbitMQ: Consumer acknowledgements and publisher confirms](https://www.rabbitmq.com/docs/confirms) — distinct publish/consume confirmation responsibilities.
- [RabbitMQ: Reliability guide](https://www.rabbitmq.com/docs/reliability) — delivery failure and duplication considerations.

References consulted: 9 November 2026.
