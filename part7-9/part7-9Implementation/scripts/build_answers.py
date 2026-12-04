"""Generate concise maintained Q7–Q9 answers and diagrams from the implementation."""
from pathlib import Path
from xml.sax.saxutils import escape
import subprocess
import os
from reportlab.lib import colors
from reportlab.lib.styles import getSampleStyleSheet, ParagraphStyle
from reportlab.lib.enums import TA_LEFT
from reportlab.platypus import SimpleDocTemplate, Paragraph, Spacer, Preformatted, PageBreak, Image
from reportlab.lib.pagesizes import A4, A3, landscape

ROOT = Path(__file__).resolve().parents[1]
STAGE = ROOT.parent
JAVA = os.environ.get('JAVA', 'java')
JAR = Path(os.environ.get('PLANTUML_JAR', str(Path.home()/'AppData/Local/Programs/RecruitmentDevTools/bin/plantuml.jar')))
STYLE = '''skinparam backgroundColor white
skinparam shadowing false
skinparam defaultFontName Arial
skinparam defaultFontSize 15
skinparam componentStyle uml2
skinparam ArrowColor #172B3B
skinparam componentBackgroundColor #F7F4EE
skinparam databaseBackgroundColor #F0E7D5
'''
from uml_diagrams import DIAGRAMS, TYPES

ANSWERS = {
7: '''# Question 7 — Microservices implementation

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
''',
8: '''# Question 8 — Asynchronous messaging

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
''',
9: '''# Question 9 — Continuous integration and Docker deployment

## 1. Pipeline definition
The workflow is .github/workflows/part7-9-ci.yml at the repository root. Pushes and pull requests affecting the new stage trigger it; workflow_dispatch provides manual execution. It uses a GitHub-hosted Ubuntu runner, Java 21 and Node 22. Actions are pinned to commit identifiers and workflow permissions are limited to reading repository contents.

## 2. Build and test stages
The pipeline generates ephemeral credentials and starts isolated MySQL/RabbitMQ dependencies. Maven verify compiles both independent services and runs their unit and real-MySQL integration tests. npm ci installs the locked frontend dependencies; Angular unit tests and a production build follow. A failure prevents subsequent deployment steps.

## 3. Deployment and post-deployment checks
```yaml
- name: Build deployable images
  run: docker compose -p recruitment-q79-ci build
- name: Deploy tested images to runner Docker engine
  run: >-
    docker compose -p recruitment-q79-ci up -d
    --no-build --wait --wait-timeout 240
```

The runner starts the frontend, Recruitment, Notification, MySQL and RabbitMQ containers. Health checks gate readiness. Postman runs the exported feature collection against the deployed HTTP entry point, then API security/concurrency checks and Playwright exercise the workflows and accessibility. An allowlisted report contains test counts and results without session headers or credentials. Reports are uploaded even when a check fails; the final cleanup removes the temporary containers and volumes.

## 4. Deployment target and verified result
This is a temporary deployment to the GitHub runner's local Docker engine. It does not provide permanent public hosting and does not install a self-hosted runner on the owner's laptop. The same Compose application can be started locally on Windows or macOS using the README instructions.

GitHub Actions run 47434048390 completed successfully for commit 37b453c918bca8faa9758fddca0806eb43e36167 on branch implementation/questions-7-9. The inspected run built and tested both services and Angular, built images, deployed them to the runner's Docker engine, passed Postman/API/browser verification, uploaded reports and removed the temporary deployment.

Run evidence: https://github.com/Adam-Bahhar/paradigms-project/actions/runs/47434048390
'''
}


def header(canvas, doc):
    canvas.setStrokeColor(colors.HexColor('#d8d2c7'))
    canvas.line(42, 804, 553, 804)
    canvas.setFont('Helvetica', 9)
    canvas.setFillColor(colors.HexColor('#52606b'))
    canvas.drawString(42, 815, 'Recruitment and Job Application Platform')
    canvas.drawRightString(553, 25, f'Page {doc.page}')


def build(number):
    folder = STAGE/f'q{number}'
    folder.mkdir(exist_ok=True)
    source = ANSWERS[number]
    (folder/f'question{number}.md').write_text(source, encoding='utf-8')
    styles = getSampleStyleSheet()
    styles.add(ParagraphStyle(name='Answer', fontName='Helvetica', fontSize=11, leading=16, spaceAfter=12, allowWidows=0, allowOrphans=0, textColor=colors.HexColor('#17212d')))
    styles.add(ParagraphStyle(name='CodeAnswer', fontName='Courier', fontSize=9.5, leading=13.5, backColor=colors.HexColor('#f7f4ee'), borderPadding=8, spaceAfter=16))
    story = []
    code = False
    lines = []
    paragraph = []
    def flush():
        if paragraph:
            story.append(Paragraph(escape(' '.join(paragraph)), styles['Answer']))
            paragraph.clear()
    for line in source.splitlines():
        if line.startswith('```'):
            flush()
            if code:
                story.append(Preformatted('\n'.join(lines), styles['CodeAnswer']))
                lines.clear()
            code = not code
        elif code:
            lines.append(line)
        elif line.startswith('# '):
            flush(); story.append(Paragraph(escape(line[2:]), styles['Title'])); story.append(Spacer(1, 16))
        elif line.startswith('## '):
            flush(); story.append(Paragraph(escape(line[3:]), styles['Heading2']))
        elif not line.strip():
            flush()
        else:
            paragraph.append(line)
    flush()
    for name, body in DIAGRAMS[number]:
        puml = folder/f'{name}.puml'
        import re
        body = re.sub(r'"[^"]*"', lambda m: m.group(0).replace('\n', r'\n'), body)
        puml.write_text('@startuml\n'+STYLE+body+'\n@enduml\n', encoding='utf-8')
        subprocess.run([JAVA, '-jar', str(JAR), '-tpng', str(puml.resolve())], check=True)
        subprocess.run([JAVA, '-jar', str(JAR), '-tsvg', str(puml.resolve())], check=True)
        from svglib.svglib import svg2rlg
        from reportlab.graphics import renderPDF
        from reportlab.pdfgen import canvas
        from reportlab.pdfbase import pdfmetrics
        from reportlab.pdfbase.ttfonts import TTFont
        fonts=[Path('C:/Windows/Fonts/arial.ttf'),Path('/usr/share/fonts/truetype/dejavu/DejaVuSans.ttf'),Path('/System/Library/Fonts/Supplemental/Arial.ttf')]
        for font in fonts:
            if font.exists():
                if 'Arial' not in pdfmetrics.getRegisteredFontNames():
                    pdfmetrics.registerFont(TTFont('Arial',str(font)))
                break
        drawing=svg2rlg(str(puml.with_suffix('.svg')))
        width,height=drawing.width,drawing.height
        page_size=landscape(A3) if width>height*1.25 else A3
        factor=max(.75,min((page_size[0]-90)/width,(page_size[1]-140)/height))
        page_size=(max(page_size[0],width*factor+90),max(page_size[1],height*factor+140))
        diagram_pdf=folder/f'{name}.pdf'
        c=canvas.Canvas(str(diagram_pdf),pagesize=page_size)
        c.setTitle(TYPES[name]);c.setFont('Helvetica-Bold',14)
        c.drawString(40,page_size[1]-40,TYPES[name])
        drawing.scale(factor,factor)
        renderPDF.draw(drawing,c,40,page_size[1]-80-height*factor)
        c.save()
    SimpleDocTemplate(str(folder/f'question{number}.pdf'), pagesize=A4, leftMargin=42, rightMargin=42, topMargin=55, bottomMargin=45).build(story, onFirstPage=header, onLaterPages=header)
    from pypdf import PdfReader, PdfWriter
    target=folder/f'question{number}.pdf'
    writer=PdfWriter()
    writer.append(PdfReader(target))
    for name,_ in DIAGRAMS[number]:
        writer.append(PdfReader(folder/f'{name}.pdf'))
    with target.open('wb') as file: writer.write(file)
    print(target)


if __name__ == '__main__':
    for number in [7, 8, 9]:
        build(number)
