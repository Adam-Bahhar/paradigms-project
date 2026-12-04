"""Formal UML views maintained with the Q7–Q9 answers."""

TYPES = {
    'components': 'UML Component Diagram',
    'deployment': 'UML Deployment Diagram',
    'rest_inbox': 'UML Sequence Diagram — Inbox REST Request',
    'producer': 'UML Sequence Diagram — Transaction and Publication',
    'consumer': 'UML Sequence Diagram — Consumption and Recovery',
    'messaging': 'UML Component Diagram — Asynchronous Notifications',
    'pipeline': 'UML Activity Diagram — CI/CD',
}

DIAGRAMS = {
7: [
('components', r'''title UML Component Diagram — Recruitment Platform
skinparam componentStyle uml2
actor Candidate
actor Recruiter
component "Angular client" as UI
interface "Recruitment REST API" as PublicAPI
component "Recruitment service" as Recruitment {
  component "REST facade\nSession / CSRF / authorization" as API
  component "Recruitment workflows\nBuilder / Strategy / validation chain" as Core
  component "Event dispatcher\nObserver participants / AMQP publisher" as Dispatcher
  component "Recruitment persistence" as RStore
}
component "Notification service" as Notifications {
  component "Internal REST API" as InboxAPI
  component "AMQP consumer\nValidation / idempotency" as Consumer
  component "Inbox persistence" as NStore
}
interface "Internal inbox REST API" as InboxInterface
interface "AMQP 0-9-1" as AMQP
component "RabbitMQ broker" as Broker
Candidate -- UI : uses
Recruiter -- UI : uses
UI ..> PublicAPI : <<use>>\nHTTP JSON / multipart
API -- PublicAPI
API ..> Core : <<use>>
Core ..> RStore : <<use>>\nlocal transactions
Dispatcher ..> RStore : <<use>>\ncommitted outbox
API ..> InboxInterface : <<use>>\nservice-authenticated HTTP
InboxAPI -- InboxInterface
InboxAPI ..> NStore : <<use>>
Consumer ..> NStore : <<use>>
Broker -- AMQP
Dispatcher ..> AMQP : <<use>>\npublish / publisher confirms
Consumer ..> AMQP : <<use>>\nconsume / acknowledge
note bottom of RStore
 Own schema: recruitment_q79.
 Private CV files belong to Recruitment.
end note
note bottom of NStore
 Own schema: notification_q79.
 No cross-schema table access or foreign keys.
end note
legend bottom left
 Component icon = logical software component.
 Circle with a solid provider line = provided interface.
 Dashed arrow labelled «use» = usage dependency, not message flow.
endlegend
'''),
('deployment', r'''title UML Deployment Diagram — Local Docker Compose
node "User laptop" <<device>> as Host {
  node "Host operating system\nWindows / macOS / Linux" <<executionEnvironment>> as OS {
    node "Web browser" <<executionEnvironment>> as Browser {
      artifact "Angular JavaScript\n(downloaded client bundles)" as ClientJS
    }
    node "Docker Engine\nLinux container runtime" <<executionEnvironment>> as Docker {
      node "frontend container\nNginx :80" <<executionEnvironment>> as Frontend {
        artifact "Angular static files\nNginx proxy configuration" as WebFiles
      }
      node "recruitment container\nJVM 21 / HTTP :8080" <<executionEnvironment>> as R {
        artifact "recruitment-service-1.0.0.jar" as RJar
        artifact "CV PDFs\ncv-data named volume" as CV
      }
      node "notification container\nJVM 21 / HTTP :8081" <<executionEnvironment>> as N {
        artifact "notification-service-1.0.0.jar" as NJar
      }
      node "rabbitmq container\nAMQP :5672" <<executionEnvironment>> as MQ {
        artifact "RabbitMQ server\nDurable queue state: rabbit-data volume" as Rabbit
      }
      node "mysql container\nMySQL :3306" <<executionEnvironment>> as DB {
        artifact "recruitment_q79 schema" as RSchema
        artifact "notification_q79 schema" as NSchema
      }
    }
  }
}
Browser -- Frontend : HTTP\n127.0.0.1:4300 mapped to :80
Frontend -- R : HTTP /api\nprivate network :8080
R -- N : authenticated HTTP\nprivate network :8081
R -- MQ : AMQP :5672\npublish / confirms
N -- MQ : AMQP :5672\ndelivery / acknowledgements
R -- DB : JDBC :3306\nrecruitment account / schema
N -- DB : JDBC :3306\nnotification account / schema
note bottom of DB
 Both schemas persist in mysql-data.
 Database and broker ports are private by default.
end note
note top of Docker
 Docker Desktop supplies a Linux VM on Windows/macOS.
 Docker Engine runs Linux containers directly on Linux.
end note
legend bottom left
 «device» = physical deployment node.
 «executionEnvironment» = software runtime node.
 Folded rectangle = deployed artifact; nesting identifies its deployment target.
 Solid undirected line = communication path between runtime nodes.
endlegend
'''),
('rest_inbox', r'''title UML Sequence Diagram — Authenticated Inbox Read
autonumber
actor User
participant "facade : NotificationController\nRecruitment service" as R
participant "api : InboxController\nNotification service" as N
participant "inbox : InboxRepository" as DB
User -> R : GET /api/notifications
activate R
R -> R : resolve authenticated recipient
R -> N : GET /internal/notifications\nrecipientId; X-Service-Key
activate N
N -> N : authenticate internal service
N -> DB : findByRecipientIdOrderByOccurredAtDescIdDesc(id)
activate DB
DB --> N : recipient's inbox records
deactivate DB
N --> R : 200 JSON
deactivate N
R --> User : 200 own notifications
deactivate R
note over R,N
 Recipient identity comes from the authenticated session.
 The browser cannot supply a trusted recipient ID.
end note
legend bottom left
 Filled arrow = synchronous call; dashed arrow = reply.
 Thin rectangle on a lifeline = execution specification.
endlegend
''')],
8: [
('messaging', r'''title UML Component Diagram — Asynchronous Notifications
component "Recruitment service" as Recruitment {
  component "Application / interview workflows" as Workflows
  component "Outbox persistence" as Outbox
  component "Scheduled outbox dispatcher\nObserver publisher" as Publisher
}
component "RabbitMQ broker" as Broker {
  component "recruitment.events.v1\nDurable topic exchange" as Exchange
  component "notification.inbox.v1\nDurable queue" as Queue
  component "notification.dead.v1\nDead-letter exchange" as DLX
  component "notification.inbox.v1.dlq\nDurable dead-letter queue" as DLQ
}
component "Notification service" as Notification {
  component "Envelope consumer" as Consumer
  component "Transactional inbox service" as Inbox
  component "Inbox + processed-event persistence" as Store
}
interface "AMQP 0-9-1" as AMQP
Broker -- AMQP
Workflows ..> Outbox : <<use>>\natomic local transaction
Publisher ..> Outbox : <<use>>\nread committed / mark SENT
Publisher ..> AMQP : <<use>>\npersistent publish / confirms
Consumer ..> AMQP : <<use>>\nconsume / ack / nack
Exchange ..> Queue : <<flow>>\nbinding: notification.requested.v1
Queue ..> DLX : <<flow>>\nrejected without requeue
DLX ..> DLQ : <<flow>>\nbinding: notification.failed.v1
Consumer ..> Inbox : <<use>>\nvalidated envelope
Inbox ..> Store : <<use>>\ncommit before acknowledgement
note bottom of Publisher
 Broker failures leave the outbox pending.
 Confirmation does not mean inbox delivery.
end note
note bottom of Inbox
 eventId / recipientId uniqueness protects inbox effects.
 Repeated delivery preserves the original eventId.
end note
legend bottom left
 UML components represent services and broker resources.
 Provided interface ball + solid line = protocol provider.
 Dashed «use» = usage dependency; «flow» = information flow.
endlegend
'''),
('producer', r'''title UML Sequence Diagram — Application Commit and Event Publication
autonumber
actor Candidate
participant "api : ApplicationController" as API
participant "service : ApplicationService" as S
participant "recruitmentDb : MySQL" as DB
participant "timer : TaskScheduler" as Timer
participant "dispatcher : OutboxDispatcher" as O
participant "broker : RabbitMQ" as MQ
Candidate -> API : POST /api/jobs/{id}/applications
activate API
API -> S : submit(authenticatedCandidate, jobId, input)
activate S
note over S,DB : {transactionScope = ApplicationService.submit}
  S -> DB : load/lock job and candidate;\nread CV and duplicate context
  activate DB
  DB --> S : submission context
  S -> S : profile/CV → availability → duplicate chain
  alt eligible
    S -> DB : persist application, snapshot, CV reference,\nhistory and outbox event
    DB --> S : writes staged
    S -> DB : COMMIT through transaction manager
    DB --> S : committed
  else ineligible
    S -> DB : ROLLBACK
    DB --> S : no business records committed
  end
  deactivate DB
S --> API : created application or domain exception
deactivate S
alt transaction committed
  API --> Candidate : 201 Created
else validation rolled back
  API --> Candidate : 400 or 409
end
deactivate API
... periodic dispatcher after business commit ...
opt this submission committed an outbox event
Timer -> O : dispatch()
activate O
note over O,DB : {transactionScope = one dispatch attempt}
  O -> DB : lock pending outbox row
  activate DB
  DB --> O : committed RecruitmentEvent
  deactivate DB
  O -> O : publisher.publish(event)\ninvokes registered notification observers
  O ->> MQ : basic.publish(persistent JSON, eventId)
  MQ ->> O : publisher confirm / routing result
  alt confirmed and routed
    O -> DB : mark outbox SENT; COMMIT
    DB --> O : committed
  else timeout, nack or unroutable
    O -> DB : retain PENDING; save backoff; COMMIT
    DB --> O : retry scheduled
  end
O --> Timer : dispatch attempt complete
deactivate O
end
note over O,MQ
 Publication is asynchronous AMQP; publisher confirmation
 is a separate asynchronous broker message, not an RPC return.
end note
legend bottom left
 Filled arrow = synchronous call; open arrow = asynchronous message.
 Dashed arrow = reply; alt guards select mutually exclusive outcomes.
endlegend
'''),
('consumer', r'''title UML Sequence Diagram — Notification Consumption and Recovery
autonumber
participant "broker : RabbitMQ" as MQ
participant "consumer : NotificationConsumer" as N
participant "inbox : InboxService" as I
participant "notificationDb : MySQL" as DB
participant "deadLetters : Queue" as DLQ
MQ ->> N : basic.deliver(envelope, deliveryTag)
activate N
N -> N : deserialize; validate envelope
alt invalid envelope
  N ->> MQ : basic.nack(tag, requeue=false)
  MQ ->> DLQ : route through dead-letter exchange
else valid envelope and transaction succeeds
  N -> I : accept(envelope)
  activate I
  note over I,DB : {transactionScope = InboxService.accept}
    I -> DB : check processed eventId
    activate DB
    DB --> I : processing state
    alt event already processed
      I -> I : skip duplicate inbox writes
    else event not processed
      I -> DB : insert inbox rows + processed-event marker
      DB --> I : writes staged
    end
    I -> DB : COMMIT through transaction manager
    DB --> I : committed
    deactivate DB
  I --> N : processing complete
  deactivate I
  N ->> MQ : basic.ack(tag)
else valid envelope and all three attempts fail
  N -> N : initialise attempt = 0
  loop attempt < 3
    N -> I : accept(envelope)
    activate I
    I -> DB : attempt local transaction
    DB --> I : persistence failure
    I -> DB : ROLLBACK
    I --> N : runtime exception
    deactivate I
    N -> N : increment attempt
  end
  N ->> MQ : basic.nack(tag, requeue=false)
  MQ ->> DLQ : route through dead-letter exchange
end
deactivate N
note over N,DB
 A crash after COMMIT but before basic.ack can cause redelivery.
 The original eventId prevents a second visible inbox effect.
 Transient failures use bounded backoff; successful retries
 follow the transaction-success path shown above.
end note
legend bottom left
 Open arrow = asynchronous AMQP message; dashed arrow = reply.
 Lifelines are typed instances; rectangles show execution specifications.
endlegend
''')],
9: [
('pipeline', r'''title UML Activity Diagram — GitHub Actions CI/CD
start
:Receive push, pull-request or manual trigger;
:Initialize runner, source checkout, Java / Node,\ncredentials and isolated database / broker\n{stopOnFirstFailure = true};
if (Initialization successful?) then ([passed])
  :Compile and test both Java services and Angular\n{stopOnFirstFailure = true};
  if (Build and test stages successful?) then ([passed])
    :Build Docker images;
    if (Images built successfully?) then ([passed])
      :Deploy to GitHub-hosted runner's Docker engine; 
      :Wait for container health;
      if (Deployment healthy?) then ([healthy])
        :Run Postman, API security / concurrency,\nand browser / accessibility checks\n{stopOnFirstFailure = true};
        if (Verification successful?) then ([passed])
          :Record verification success;
        else ([failed])
          :Record stage failure;
        endif
      else ([failed])
        :Record stage failure;
      endif
    else ([failed])
      :Record stage failure;
    endif
  else ([failed])
    :Record stage failure;
  endif
else ([failed])
  :Record initialization failure;
endif
:Collect and upload available verification reports\n{always};
:Remove ephemeral containers and volumes\n{always};
if (Any required step failed?) then ([yes])
  :Workflow result = failure;
else ([no])
  :Workflow result = success;
endif
stop
legend bottom left
 Filled circle = initial node; bullseye = activity final node.
 Rounded rectangle = action; diamond = decision / merge.
 [condition] = guard; arrows = control flow.
 Braces show execution constraints on an action.
endlegend
''')]
}
