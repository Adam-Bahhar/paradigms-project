"""Prepare/verify a fictional fixture across backend restarts (no destructive cleanup)."""
import sys,json,uuid,datetime,hashlib,urllib.request
from pathlib import Path
import pymupdf
from smoke_q5 import Client,BASE
out=Path(__file__).resolve().parents[2]/'part1-6/q5/evidence/restart_fixture.json'
password='DemoPass2026!'
def login(email):
 c=Client();c.call('POST','/auth/login',{'username':email,'password':password},form=True);c.token=c.call('GET','/auth/csrf')['token'];return c
if sys.argv[1]=='prepare':
 tag=uuid.uuid4().hex[:8];r=Client();re='restart-r-'+tag+'@example.test';r.account(re,'RECRUITER');r.call('POST','/companies',{'name':'Restart proof fixture'},201)
 j=r.call('POST','/jobs',{'title':'Restart verification','description':'Persistence demonstration','requirements':'Java','location':'Bucharest','employmentType':'FULL_TIME','deadline':(datetime.datetime.now(datetime.timezone.utc)+datetime.timedelta(days=7)).isoformat()},201);j=r.call('POST',f"/jobs/{j['id']}/publish",{'version':j['version']})
 c=Client();ce='restart-c-'+tag+'@example.test';c.account(ce,'CANDIDATE');c.call('PUT','/candidate/profile',{'summary':'Retained CV and profile snapshot.'})
 d=pymupdf.open();d.new_page();pdf=d.tobytes();boundary='test'+tag;body=(f'--{boundary}\r\nContent-Disposition: form-data; name="file"; filename="Restart_CV.pdf"\r\nContent-Type: application/pdf\r\n\r\n').encode()+pdf+f'\r\n--{boundary}--\r\n'.encode();req=urllib.request.Request(BASE+'/candidate/cv',data=body,method='POST',headers={'X-XSRF-TOKEN':c.token,'Content-Type':'multipart/form-data; boundary='+boundary})
 with c.opener.open(req) as response:assert response.status==201
 a=c.call('POST',f"/jobs/{j['id']}/applications",{},201)
 for target in ['SCREENING','INTERVIEW']:a=r.call('PATCH',f"/applications/{a['id']}/status",{'target':target,'version':a['version']})
 now=datetime.datetime.now(datetime.timezone.utc);i=r.call('POST',f"/applications/{a['id']}/interviews",{'startAt':(now+datetime.timedelta(hours=3)).isoformat(),'endAt':(now+datetime.timedelta(hours=4)).isoformat(),'displayZone':'Europe/Bucharest','mode':'ONLINE','meetingDetails':'https://example.test/restart'},201)
 out.write_text(json.dumps({'candidateEmail':ce,'recruiterEmail':re,'applicationId':a['id'],'interviewId':i['id'],'cvId':a['submittedCv']['id'],'cvSha256':hashlib.sha256(pdf).hexdigest()},indent=2));print('Restart fixture prepared.')
else:
 f=json.loads(out.read_text());c=login(f['candidateEmail']);a=c.call('GET',f"/applications/{f['applicationId']}");assert a['status']=='INTERVIEW' and len(a['history'])==3
 assert a['submittedProfile']['summary']=='Retained CV and profile snapshot.'
 with c.opener.open(BASE+f"/cv/{f['cvId']}/download") as response:assert hashlib.sha256(response.read()).hexdigest()==f['cvSha256']
 import time
 for _ in range(10):
  inbox=c.call('GET','/notifications');reminders=[n for n in inbox if n['type']=='INTERVIEW_REMINDER' and n['targetId']==f['interviewId']]
  if reminders:break
  time.sleep(1)
 assert len(reminders)==1
 print('PASS: application/history/snapshot/CV bytes/inbox persisted; startup reminder exists exactly once.')
