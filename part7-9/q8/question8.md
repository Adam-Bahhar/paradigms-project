# Question 8 — Asynchronous messaging

## 1. Communication flow
Recruitment publishes notification requests to RabbitMQ; Notification consumes them and persists recipient inbox records in its own schema. Recruitment's application transaction writes the application, submitted snapshot, initial history and outbox event together. A rollback therefore creates no deliverable notification event.

The scheduled outbox dispatcher reads committed pending events, invokes the explicit candidate/recruiter observers and serializes a versioned notification envelope. It publishes persistent messages through the durable topic exchange recruitment.events.v1, using routing key notification.requested.v1. The durable notification.inbox.v1 queue receives these messages.

## 2. Publisher implementation
```java
var event = json.readValue(e.payload, RecruitmentEvent.class);
var envelope = publisher.publish(event);
byte[] bytes = json.writeValueAsBytes(envelope);
var props = new MessageProperties();
props.setContentType("application/json");
props.setMessageId(e.eventId);
props.setDeliveryMode(MessageDeliveryMode.PERSISTENT);
var correlation = new CorrelationData(e.eventId);
rabbit.send("recruitment.events.v1",
    "notification.requested.v1",
    new Message(bytes, props), correlation);
var confirm = correlation.getFuture().get(3, TimeUnit.SECONDS);
if (!confirm.isAck() || correlation.getReturned() != null)
    throw new IllegalStateException("Broker did not route and confirm event");
e.status = "SENT";
```

An event carries schemaVersion, eventId, eventType, occurredAt, aggregate identity/version, correlationId and recipient-specific message fields. Messages contain safe display text and typed target identifiers; they contain no CV content, credentials, join codes or private interview feedback. Supported events include new applications, status changes, interview changes and reminders.

## 3. Consumer implementation and duplicate handling
The consumer validates the envelope before writing. InboxService.accept executes a local transaction: if the eventId was already processed it returns; otherwise it writes recipient records and a processed-event marker. Database uniqueness on eventId/recipientId protects duplicate effects. Only after the transaction commits does the consumer acknowledge the delivery.

```java
service.accept(e); // inbox + processed marker transaction
channel.basicAck(tag, false);
```

A crash after commit but before acknowledgement can cause a repeat delivery. The stored marker makes that repeat harmless. Publisher confirmation and consumer acknowledgement are separate boundaries: broker acceptance does not prove that the recipient inbox transaction has completed.

## 4. Versioned message example
```json
{
  "schemaVersion": 1,
  "eventId": "7c607d38-b131-4f4b-97fd-33055f849ead",
  "eventType": "APPLICATION_SUBMITTED",
  "occurredAt": "2026-12-04T12:00:00Z",
  "aggregateType": "APPLICATION",
  "aggregateId": 42,
  "aggregateVersion": 0,
  "correlationId": "7c607d38-b131-4f4b-97fd-33055f849ead",
  "messages": [{
    "recipientId": 7,
    "type": "APPLICATION_SUBMITTED",
    "title": "New application",
    "body": "Emma Wilson applied for Junior Java Developer.",
    "targetType": "APPLICATION", "targetId": 42
  }]
}
```

## 5. Failure behavior
Broker publication failures leave the outbox event pending and schedule bounded exponential retry. Notification service downtime leaves persistent messages queued. Transient consumer failures receive bounded retry; malformed or exhausted messages are negatively acknowledged without requeue and routed to notification.inbox.v1.dlq. Delivery is at least once with idempotent inbox effects, not exactly once.

Recruitment actions do not wait for notification consumption, so inbox updates are eventually consistent. The UI polls while signed in and offers retry for inbox outages. Recruitment retains interview/reminder truth: reminders are eligible only for upcoming scheduled interviews within 24 hours, with uniqueness per candidate/interview/schedule version.

In the Docker recovery checks, an application committed during a broker outage and its notification arrived after restart. Messages also survived a stopped consumer. Duplicate publication and inspected dead-letter replay produced one visible inbox effect for the original event identifier.
