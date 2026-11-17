"""Render Q6 architecture sources and build its illustrated PDF. No app mutations."""
from pathlib import Path
import subprocess,re
from html import escape
import pymupdf
from reportlab.platypus import SimpleDocTemplate,Paragraph,Spacer,PageBreak,Table,TableStyle
from reportlab.lib.styles import getSampleStyleSheet,ParagraphStyle
from reportlab.lib.pagesizes import A4
from reportlab.lib import colors
from reportlab.pdfbase import pdfmetrics
from reportlab.pdfbase.ttfonts import TTFont

ROOT=Path(__file__).resolve().parents[2];Q=ROOT/'part1-6/q6';Q.mkdir(exist_ok=True)
diagrams={
'01_monolith_component':('Modular monolith — component diagram', r'''
actor "Candidate / Recruiter" as User
component "Angular UI\nExecutive Navy" as UI
package "One Spring Boot application / one deployment" {
 component "REST controllers + Spring Security\nSession / CSRF / role + ownership checks" as API
 component "Identity / Company / Candidate profiles\nPrivate CV access" as Profiles
 component "Jobs\nBuilder + sorting Strategy" as Jobs
 component "Applications / Interviews\nValidation chain / transitions / history" as Recruitment
 component "RecruitmentEventPublisher\nExplicit Observer subscribers" as Events
 component "In-app notification service\nReminder scheduler + worker" as Notes
}
database "MySQL\nOne owned application schema" as DB
folder "Private CV directory" as CV
User --> UI
UI --> API : HTTP JSON / multipart\nsession cookie + CSRF
API --> Profiles
API --> Jobs
API --> Recruitment
API --> Notes : authorized inbox reads
Profiles --> DB : JPA
Profiles --> CV : validated PDF writes / reads
Jobs --> DB : JPA
Recruitment --> DB : business transaction + history
Recruitment --> Events : after successful commit
Events --> Notes : local subscriber calls
Notes --> DB : separate notification transactions\nreminder eligibility + deduplication
note bottom of Events
 Local Observer, not a broker.
 No durable replay guarantee.
end note
'''),
'02_monolith_deployment':('Modular monolith — deployment diagram', r'''
node "Student laptop / workstation" {
 node "Browser process" { artifact "Angular application\nexecuted in browser" as UI }
 node "Angular dev server\n127.0.0.1:4200" as Front { artifact "Frontend JS / CSS / HTML" as Assets }
 node "Java process\n127.0.0.1:8080" as Java { artifact "recruitment.jar\nEmbedded Tomcat + all feature modules" as App }
 node "Existing MySQL server\n127.0.0.1:3306" { database "recruitment_platform\nproject account only" as DB }
 folder "web_app/storage/cvs\nprivate local disk" as CV
}
UI --> Front : HTTP static assets\nand /api requests
Front --> Java : development /api proxy\nHTTP on loopback
App --> DB : JDBC / SQL
App --> CV : filesystem\ngenerated storage keys
note bottom of Java
 Current Q5 local topology; one backend deployable.
 Stop Java: API and reminder task stop together.
 No direct browser connection to DB or CV directory.
end note
'''),
'03_microservices_component':('REST-based microservices — component diagram (proposed)', r'''
component "Angular UI" as UI
package "Recruitment Service — independent deployable" {
 component "Public REST facade\nsession / CSRF / authorization\nnotification inbox proxy" as API
 component "Identity / Company / Profiles / Jobs\nApplications / Interviews\nBuilder / Strategy / validation chain" as Core
 component "Observer notification adapter\nafter-commit HTTP dispatcher" as Adapter
 component "Reminder eligibility scheduler" as Scheduler
}
package "Notification Service — independent deployable" {
 component "Internal authenticated REST API\ncreate notification / list by trusted recipient\nread state / unread count" as NotifyAPI
 component "Notification persistence\nidempotency by request ID" as Notify
}
database "Recruitment-owned MySQL schema\nusers / jobs / applications / interviews" as RDB
database "Notification-owned MySQL schema\ninbox / read state / request IDs" as NDB
folder "Recruitment-owned private CV storage" as CV
UI --> API : HTTP JSON / multipart
API --> Core
Core --> RDB : local transactions
Core --> CV
Core --> Adapter : local event after commit
Scheduler --> RDB : source-of-truth interview eligibility
Scheduler --> Adapter : reminder command
Adapter --> NotifyAPI : REST POST\nservice authentication + request ID
API --> NotifyAPI : REST GET / mark-read\nrecipient derived from session
NotifyAPI --> Notify
Notify --> NDB : notification-local transaction
note bottom of NotifyAPI
 No browser-trusted recipient ID.
 No shared-table queries or cross-schema foreign keys.
 Recruitment success is not rolled back by notification outage.
end note
'''),
'04_microservices_deployment':('REST-based microservices — deployment diagram (proposed)', r'''
node "Client browser" { artifact "Angular application" as UI }
node "Local demo host or deployment host" {
 node "Web server / reverse proxy\nonly public entry point" as Edge { artifact "Angular static build" as Assets }
 node "Recruitment runtime\nindependent Java process" as R { artifact "recruitment-service.jar" as RA }
 node "Notification runtime\nindependent Java process\nprivate endpoint" as N { artifact "notification-service.jar" as NA }
 node "MySQL server\ncan share physical server for a small demo" {
  database "recruitment schema\nrecruitment-only account" as RDB
  database "notifications schema\nnotification-only account" as NDB
 }
 folder "Private CV volume\nowned by Recruitment Service" as CV
}
UI --> Edge : HTTPS if externally hosted\nHTTP only for local loopback demo
Edge --> R : /api forwarding
RA --> NA : private authenticated REST\ncreate/list/read commands
RA --> RDB : JDBC
NA --> NDB : JDBC
RA --> CV : filesystem
note bottom of N
 Two deployable services with separate lifecycle and data ownership.
 Docker packaging is future Q7 work, not delivered here.
 Separate schemas/accounts are logical isolation, not separate failure domains.
end note
'''),
'05_event_driven_component':('Distributed event-driven architecture — component diagram (proposed)', r'''
component "Angular UI" as UI
package "Recruitment producer" {
 component "REST facade + session / role authorization\nJobs / Applications / Interviews" as Core
 component "Local domain events / Observer adapter" as Local
 component "Outbox relay\nretry unconfirmed publications" as Relay
}
database "Recruitment MySQL\nbusiness records + outbox\none local commit" as RDB
folder "Private CV storage" as CV
queue "RabbitMQ\ndurable exchange + notification queue\nretry / dead-letter path" as Broker
package "Notification consumer" {
 component "Consumer\nevent ID deduplication\nversion-aware handling" as Consumer
 component "Inbox + interview schedule projection\nreminder worker / notification service" as Notes
 component "Internal inbox/read-state REST API" as Inbox
}
database "Notification MySQL\ninbox + processed event IDs\nlatest schedule versions" as NDB
UI --> Core : synchronous commands / reads
Core --> CV
Core --> RDB : business change + outbox row\natomic local transaction
Core --> Local : domain event description
Local --> RDB : enqueue payload in same transaction
Relay --> RDB : poll committed outbox
Relay --> Broker : publish persistent event\nwait publisher confirmation
Broker <--> Consumer : events / redelivery to consumer\nacknowledge after local commit to broker
Consumer --> Notes
Notes --> NDB : apply event + dedup record\nnotification-local transaction
Core --> Inbox : authenticated inbox proxy\nsession-derived recipient
Inbox --> NDB
note bottom of Notes
 Consumer may maintain schedule projection for reminders.
 Duplicates and stale versions must be handled explicitly.
 Eventual consistency can briefly show outdated schedules;
 an in-process Observer alone is not this distributed style.
end note
'''),
'06_event_driven_deployment':('Distributed event-driven architecture — deployment diagram (proposed)', r'''
node "Browser" { artifact "Angular UI" as UI }
node "Demo host / multiple hosts possible" {
 node "Web server / reverse proxy" as Edge { artifact "Angular static build" as Assets }
 node "Recruitment Java runtime" as R { artifact "recruitment-service.jar\nbusiness modules + outbox relay" as RA }
 node "RabbitMQ runtime\nprivate messaging endpoint" as B { queue "Durable notification queue\nretry / dead-letter queue" as Queue }
 node "Notification Java runtime" as N { artifact "notification-service.jar\nconsumer + projection / reminders + inbox" as NA }
 node "MySQL runtime" {
  database "Recruitment schema + outbox\nrecruitment account" as RDB
  database "Notifications + processed events\nnotification account" as NDB
 }
 folder "Private CV volume" as CV
 folder "Broker persistence volume" as BV
}
UI --> Edge : HTTPS externally / HTTP loopback locally
Edge --> R : /api
RA --> RDB : JDBC
RA --> CV : filesystem
RA --> B : AMQP(S) publication / confirms
B --> NA : AMQP(S) delivery / acknowledgement
NA --> NDB : JDBC
B --> BV : durable broker state
RA --> NA : authenticated REST for inbox reads\nnot for business-event delivery
note bottom of B
 Proposed separate runtime, not an installed Q6 broker.
 Persistence volumes survive process restarts;
 single-host deployment still has a common host failure point.
end note
''')}
for stem,(title,body) in diagrams.items():
 body=re.sub(r'"[^"]*"',lambda m:m.group(0).replace('\n',r'\n'),body)
 body=body.replace('{ artifact','{\n artifact').replace('{ database','{\n database').replace('{ queue','{\n queue')
 body=re.sub(r'(as \w+) }',r'\1\n}',body)
 source='@startuml\ntitle '+title+'\nskinparam shadowing false\nskinparam backgroundColor white\nskinparam defaultFontName Arial\nskinparam defaultFontSize 15\nskinparam componentStyle rectangle\nskinparam packageStyle rectangle\n'+body+'\n@enduml\n'
 (Q/(stem+'.puml')).write_text(source,encoding='utf-8')
subprocess.run(['java','-jar',str(ROOT/'docs/tools/plantuml.jar'),'-tsvg',*[str(Q/(s+'.puml')) for s in diagrams]],check=True)
for stem in diagrams:
 svg=pymupdf.open(Q/(stem+'.svg'));d=pymupdf.open('pdf',svg.convert_to_pdf());d.save(Q/(stem+'.pdf'));p=d[0];m=min(1,1500/p.rect.width);p.get_pixmap(matrix=pymupdf.Matrix(m,m)).save(Q/(stem+'.png'))
for name,file in [('Q6','calibri.ttf'),('Q6Bold','calibrib.ttf')]:pdfmetrics.registerFont(TTFont(name,str(Path('C:/Windows/Fonts')/file)))
pdfmetrics.registerFontFamily('Q6',normal='Q6',bold='Q6Bold',italic='Q6',boldItalic='Q6Bold')
styles=getSampleStyleSheet();styles.add(ParagraphStyle(name='Text6',fontName='Q6',fontSize=11,leading=15,spaceAfter=9,allowWidows=0,allowOrphans=0));styles.add(ParagraphStyle(name='Head6',fontName='Q6Bold',fontSize=15,leading=19,spaceBefore=14,spaceAfter=8,textColor=colors.HexColor('#59352f'),keepWithNext=True));styles.add(ParagraphStyle(name='Title6',fontName='Q6Bold',fontSize=23,leading=28,spaceAfter=15));styles.add(ParagraphStyle(name='Cell6',fontName='Q6',fontSize=9,leading=12))
def inline(s):
 s=escape(s);s=re.sub(r'\[([^\]]+)\]\((https?://[^)]+)\)',r'<link href="\2" color="#59352f">\1</link>',s);s=re.sub(r'\*\*(.*?)\*\*',r'<b>\1</b>',s);return s.replace('`','')
lines=(Q/'question_6.md').read_text(encoding='utf-8').splitlines();story=[];i=0
while i<len(lines):
 line=lines[i].strip();i+=1
 if not line:continue
 if line.startswith('|'):
  rows=[]
  while True:
   parts=[x.strip() for x in line.strip('|').split('|')]
   if not all(re.fullmatch(r':?-+:?',x) for x in parts):rows.append([Paragraph(inline(x),styles['Cell6']) for x in parts])
   if i==len(lines) or not lines[i].strip().startswith('|'):break
   line=lines[i].strip();i+=1
  n=len(rows[0]);width=A4[0]-96;table=Table(rows,colWidths=[width*.22]+[width*.78/(n-1)]*(n-1),repeatRows=1)
  table.setStyle(TableStyle([('BACKGROUND',(0,0),(-1,0),colors.HexColor('#eee8df')),('VALIGN',(0,0),(-1,-1),'TOP'),('GRID',(0,0),(-1,-1),.4,colors.HexColor('#d8d0c6')),('TOPPADDING',(0,0),(-1,-1),8),('BOTTOMPADDING',(0,0),(-1,-1),8)]));story.extend([table,Spacer(1,12)]);continue
 if line.startswith('### '):style='Head6';line=line[4:]
 elif line.startswith('## '):style='Head6';line=line[3:]
 elif line.startswith('# '):style='Title6';line=line[2:]
 else:style='Text6'
 story.append(Paragraph(inline('• '+line[2:] if line.startswith('- ') else line),styles[style]))
def footer(c,d):
 c.setFont('Q6',9);c.setFillColor(colors.HexColor('#6e665f'));c.drawString(48,29,'SDT / Project 5 · Question 6 · Architecture evaluation');c.drawRightString(A4[0]-48,29,str(d.page))
temp=Q/'_explanation.pdf';SimpleDocTemplate(str(temp),pagesize=A4,leftMargin=48,rightMargin=48,topMargin=45,bottomMargin=55,title='Question 6 — Architecture Evaluation').build(story,onFirstPage=footer,onLaterPages=footer)
answer=pymupdf.open(temp);toc=[[1,'Architecture evaluation and comparison',1]]
for stem,(title,_) in diagrams.items():
 toc.append([1,title,len(answer)+1]);answer.insert_pdf(pymupdf.open(Q/(stem+'.pdf')))
answer.set_toc(toc);answer.set_metadata({'title':'Question 6 — Recruitment Platform Architecture Evaluation','author':'SDT Project 5'});answer.save(Q/'question_6.pdf');page_count=len(answer);answer.close();temp.unlink()
print('Generated six UML source/SVG/PDF/PNG sets and question_6.pdf:',page_count,'pages.')
