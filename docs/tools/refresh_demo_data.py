"""Explicitly replace only recruitment_platform data, after a verified SQL backup.
Stop the project backend before reset. Restart without -Demo, then run seed.
"""
from pathlib import Path
import os,sys,re,json,subprocess,datetime,urllib.request
import pymupdf
from smoke_q5 import Client,BASE
ROOT=Path(__file__).resolve().parents[2];APP=ROOT/'web_app'
PASSWORD='AtelierDemo2026!' # Fictional demonstration accounts only.
def database():
 values=dict(line.split('=',1) for line in (APP/'.local.env').read_text().splitlines() if '=' in line)
 match=re.fullmatch(r'jdbc:mysql://(127\.0\.0\.1|localhost):(\d+)/recruitment_platform(?:\?.*)?',values['DB_URL']);assert match,'Reset is restricted to the local recruitment_platform schema'
 env=os.environ.copy();env['MYSQL_PWD']=values['DB_PASSWORD'];args=['-h',match[1],'-P',match[2],'-u',values['DB_USERNAME']]
 return args,env
def sql(query):
 args,env=database();return subprocess.run(['mysql',*args,'-N','recruitment_platform'],input=query,text=True,env=env,capture_output=True,check=True).stdout
def reset():
 assert '--replace-demo-data' in sys.argv,'Explicit reset flag required'
 expected={'users','companies','recruiter_profiles','candidate_profiles','cv_documents','job_postings','applications','application_status_history','interviews','notifications'}
 actual=set(sql('SHOW TABLES').split());assert actual==expected|{'flyway_schema_history'},'Unexpected table set; refusing reset'
 args,env=database();folder=APP/'.backups'/datetime.datetime.now().strftime('%Y%m%d_%H%M%S');folder.mkdir(parents=True)
 backup=folder/'recruitment_platform.sql'
 with backup.open('wb') as file:
  subprocess.run(['mysqldump',*args,'--single-transaction','--skip-lock-tables','--no-tablespaces','recruitment_platform'],env=env,stdout=file,stderr=subprocess.PIPE,check=True)
 assert backup.stat().st_size>1000
 (folder/'row_counts_before.json').write_text(json.dumps({t:int(sql(f'SELECT COUNT(*) FROM `{t}`')) for t in sorted(expected)},indent=2))
 sql('SET FOREIGN_KEY_CHECKS=0; START TRANSACTION;'+''.join(f'DELETE FROM `{t}`;' for t in sorted(expected))+'COMMIT; SET FOREIGN_KEY_CHECKS=1;')
 assert all(int(sql(f'SELECT COUNT(*) FROM `{t}`'))==0 for t in expected)
 print('Verified backup saved in ignored web_app/.backups. Cleared only recruitment_platform business tables; Flyway schema history and test database preserved.')
def account(email,name,role):
 c=Client();c.call('POST','/auth/register',{'name':name,'email':email,'password':PASSWORD,'role':role},201);c.call('POST','/auth/login',{'username':email,'password':PASSWORD},form=True);c.token=c.call('GET','/auth/csrf')['token'];return c
def cv(c,name,summary,skills,education,experience):
 c.call('PUT','/candidate/profile',dict(summary=summary,skills=skills,education=education,experience=experience))
 d=pymupdf.open();p=d.new_page();p.insert_text((55,65),name,fontsize=22);y=110
 import textwrap
 for heading,body in [('Professional summary',summary),('Skills',skills),('Education',education),('Experience',experience)]:
  p.insert_text((55,y),heading,fontsize=13);y+=24
  for line in textwrap.wrap(body,82):p.insert_text((55,y),line,fontsize=11);y+=17
  y+=20
 p.insert_text((55,790),'Fictional demonstration profile - not a real applicant.',fontsize=9)
 pdf=d.tobytes();boundary='RecruitmentDemoBoundary';filename=name.replace(' ','_')+'_CV.pdf'
 data=(f'--{boundary}\r\nContent-Disposition: form-data; name="file"; filename="{filename}"\r\nContent-Type: application/pdf\r\n\r\n').encode()+pdf+f'\r\n--{boundary}--\r\n'.encode()
 with c.opener.open(urllib.request.Request(BASE+'/candidate/cv',data=data,method='POST',headers={'X-XSRF-TOKEN':c.token,'Content-Type':'multipart/form-data; boundary='+boundary})) as response:assert response.status==201
def seed():
 assert int(sql('SELECT COUNT(*) FROM users'))==0,'Seed requires an empty business dataset; refusing duplicate seed'
 r=account('recruiter@atelier.example.test','Alex Morgan','RECRUITER');company=r.call('POST','/companies',{'name':'Northstar Labs','location':'Bucharest, Romania','website':'https://northstar.example','description':'An independent software studio building recruitment, learning and operations tools. Our Bucharest team works in small product teams with regular mentoring and code reviews.'},201)
 colleague=account('colleague@atelier.example.test','Maria Ionescu','RECRUITER');colleague.call('POST','/companies/join',{'code':company['joinCode']})
 meridian=account('recruiter@meridian.example.test','Daniel Popescu','RECRUITER');meridian.call('POST','/companies',{'name':'Meridian Digital','location':'Cluj-Napoca, Romania','website':'https://meridian.example','description':'A digital consultancy delivering accessible web applications for small businesses. We value clear communication, practical testing and sustainable delivery.'},201)
 bridge=account('recruiter@bridgewater.example.test','Elena Marin','RECRUITER');bridge.call('POST','/companies',{'name':'Bridgewater Systems','location':'Timisoara, Romania','website':'https://bridgewater.example','description':'A business software company focused on reliable data services and internal tools. Our engineering team supports hybrid and remote collaboration.'},201)
 specs=[
 (r,'Junior Java Developer','Bucharest','FULL_TIME',14,1200,1800,'Build and maintain REST endpoints for our product platform. Work with a mentor on Spring Boot services, database queries and automated tests.','Java fundamentals, SQL, Git and an understanding of REST. Spring Boot coursework or a personal project is welcome.'),
 (r,'Frontend Developer Intern','Bucharest','INTERNSHIP',7,600,900,'Join our frontend team for a mentored internship. Implement accessible Angular forms, improve responsive layouts and learn how to integrate backend APIs.','HTML, CSS and TypeScript basics. An interest in Angular and a small portfolio or university project.'),
 (r,'QA Engineer','Remote','FULL_TIME',21,1500,2200,'Design useful test cases, investigate defects and automate important browser workflows. Collaborate with developers before each release.','Experience with manual web testing, clear bug reports and basic API testing. Playwright knowledge is helpful.'),
 (r,'UX Designer','Bucharest','CONTRACT',10,1600,2400,'Review product workflows and create practical interface prototypes. Help us make application forms and recruitment dashboards easier to understand.','A portfolio demonstrating interface design, usability thinking and accessible typography. Figma experience preferred.'),
 (meridian,'Angular Developer','Cluj-Napoca','FULL_TIME',18,1800,2700,'Develop reusable Angular components and connect them to REST services. Take part in code reviews and help maintain our shared design system.','Angular, TypeScript, reactive forms, CSS and experience consuming REST APIs.'),
 (meridian,'Customer Support Specialist','Remote','PART_TIME',12,700,1100,'Help customers use our web products. Investigate reported issues, maintain clear help articles and share recurring problems with the product team.','Strong written English, patience, good organization and confidence explaining software to nontechnical users.'),
 (meridian,'Product Analyst','Cluj-Napoca','FULL_TIME',25,1700,2500,'Translate customer needs into clear product requirements. Review workflow data, document acceptance criteria and support product demonstrations.','Analytical thinking, basic SQL, clear writing and experience gathering software requirements.'),
 (bridge,'Backend Software Engineer','Timisoara','FULL_TIME',20,2300,3300,'Build reliable Java services for business applications. Improve database performance and work on clear, well-tested integration contracts.','Java, Spring Boot, MySQL, unit testing and at least two years of relevant project or professional experience.'),
 (bridge,'Data Analyst','Remote','FULL_TIME',16,1600,2400,'Prepare SQL reports and explain operational trends to internal teams. Validate data quality and document how reporting metrics are calculated.','SQL, spreadsheets, attention to detail and an ability to explain findings clearly.'),
 (bridge,'Technical Writer','Remote','CONTRACT',30,1400,2100,'Create concise setup guides and API documentation for internal tools. Test instructions and work with engineers to keep examples accurate.','Excellent written English, structured documentation skills and familiarity with web application concepts.')]
 jobs=[];now=datetime.datetime.now(datetime.timezone.utc)
 for owner,title,location,kind,days,low,high,description,requirements in specs:
  j=owner.call('POST','/jobs',dict(title=title,location=location,employmentType=kind,deadline=(now+datetime.timedelta(days=days)).isoformat(),salaryMin=low,salaryMax=high,description=description,requirements=requirements),201);j=owner.call('POST',f"/jobs/{j['id']}/publish",{'version':j['version']});jobs.append((owner,j))
 draft=r.call('POST','/jobs',{'title':'Graduate Software Engineer','description':'Draft opening for our next graduate intake. Details are being finalized.'},201)
 closed=r.call('POST','/jobs',dict(title='Office Coordinator',location='Bucharest',employmentType='FULL_TIME',deadline=(now+datetime.timedelta(days=10)).isoformat(),description='Support day-to-day office administration and team scheduling.',requirements='Organization, communication and office administration experience.'),201);closed=r.call('POST',f"/jobs/{closed['id']}/publish",{'version':closed['version']});r.call('POST',f"/jobs/{closed['id']}/close",{'version':closed['version']},204)
 people=[
 ('candidate@atelier.example.test','Jamie Taylor','Junior software developer interested in reliable Java services and clear web interfaces.','Java, Spring Boot, MySQL, Git','BSc Computer Science, final year','University recruitment project and a small inventory management application.'),
 ('emma.wilson@example.test','Emma Wilson','Frontend developer focused on accessible, responsive web applications.','Angular, TypeScript, HTML, CSS, Playwright','BSc Software Engineering','Two internships building forms and internal dashboards with Angular.'),
 ('oliver.martin@example.test','Oliver Martin','Quality assurance engineer who enjoys turning complex workflows into repeatable tests.','Manual testing, Postman, Playwright, SQL','BSc Information Systems','One year testing customer portals and documenting clear reproduction steps.'),
 ('sofia.patel@example.test','Sofia Patel','Product designer interested in simple workflows, readable interfaces and inclusive design.','Figma, prototyping, user interviews, accessibility','BA Interaction Design','Designed a university careers portal and tested application forms with students.'),
 ('lucas.bennett@example.test','Lucas Bennett','Backend engineer with experience in business systems and relational data modeling.','Java, Spring Boot, MySQL, JUnit, REST','BSc Computer Science','Three years building and maintaining internal operations services.'),
 ('amelia.clark@example.test','Amelia Clark','Analyst and technical communicator who translates complex information into practical guidance.','SQL, Excel, requirements analysis, technical writing','BSc Business Information Technology','Created operational reports, product requirements and user documentation for a small software team.')]
 candidates=[]
 for email,name,summary,skills,education,experience in people:
  c=account(email,name,'CANDIDATE');cv(c,name,summary,skills,education,experience);candidates.append(c)
 scenarios=[(0,0,'INTERVIEW'),(1,0,'SCREENING'),(2,0,'SUBMITTED'),(1,4,'INTERVIEW'),(2,2,'INTERVIEW'),(3,3,'OFFERED'),(4,7,'HIRED'),(5,6,'SCREENING'),(0,8,'REJECTED'),(5,9,'SUBMITTED'),(3,5,'WITHDRAWN'),(4,0,'SCREENING')]
 for idx,(person,position,target) in enumerate(scenarios):
  c=candidates[person];owner,j=jobs[position];a=c.call('POST',f"/jobs/{j['id']}/applications",{'coverLetter':f"I would welcome the opportunity to discuss how my experience could support the {j['title']} role. My submitted CV includes relevant projects and skills."},201)
  path=['SCREENING','INTERVIEW','OFFERED','HIRED'];steps=path[:path.index(target)+1] if target in path else []
  for stage in steps:a=owner.call('PATCH',f"/applications/{a['id']}/status",{'target':stage,'version':a['version']})
  if target=='REJECTED':a=owner.call('PATCH',f"/applications/{a['id']}/status",{'target':'REJECTED','version':a['version'],'reason':'Thank you for applying. This role requires more experience with data reporting.'})
  if target=='WITHDRAWN':a=c.call('POST',f"/applications/{a['id']}/withdraw",{'version':a['version'],'reason':'I have decided to focus on full-time opportunities.'})
  if target=='INTERVIEW':
   start=now+datetime.timedelta(hours=3 if idx==0 else 48+idx)
   owner.call('POST',f"/applications/{a['id']}/interviews",{'startAt':start.isoformat(),'endAt':(start+datetime.timedelta(minutes=45)).isoformat(),'displayZone':'Europe/Bucharest','mode':'ONLINE','meetingDetails':'https://meet.example/interview'},201)
 counts={t:int(sql(f'SELECT COUNT(*) FROM `{t}`')) for t in ['users','companies','job_postings','applications','interviews','cv_documents','notifications']}
 assert counts['users']==10 and counts['companies']==3 and counts['job_postings']==12 and counts['applications']==12 and counts['interviews']==3
 assert len(Client().call('GET','/jobs'))==10
 print('Seed complete:',json.dumps(counts));print('All familiar demo logins retained. Records and PDF CVs are fictional, realistic examples.')
if __name__=='__main__':
 if len(sys.argv)<2:raise SystemExit('Usage: refresh_demo_data.py reset --replace-demo-data | seed')
 if sys.argv[1]=='reset':reset()
 elif sys.argv[1]=='seed':seed()
 else:raise SystemExit('Unknown action')
