"""Repeatable local HTTP proof-of-concept check; uses fictional isolated fixture accounts."""
import urllib.request,urllib.error,http.cookiejar,json,uuid,datetime
from pathlib import Path
BASE='http://127.0.0.1:8080/api'
class Client:
 def __init__(self):
  self.opener=urllib.request.build_opener(urllib.request.HTTPCookieProcessor(http.cookiejar.CookieJar()));self.token=self.call('GET','/auth/csrf')['token']
 def call(self,method,path,data=None,expected=200,form=False):
  body=None if data is None else (urllib.parse.urlencode(data).encode() if form else json.dumps(data).encode())
  req=urllib.request.Request(BASE+path,data=body,method=method,headers={'X-XSRF-TOKEN':getattr(self,'token',''),'Content-Type':'application/x-www-form-urlencoded' if form else 'application/json'})
  try:
   with self.opener.open(req) as r:status=r.status;raw=r.read()
  except urllib.error.HTTPError as e:status=e.code;raw=e.read()
  assert status==expected,(method,path,status,raw.decode()[:500])
  return json.loads(raw) if raw else None
 def account(self,email,role):
  self.call('POST','/auth/register',{'name':'Demo '+role,'email':email,'password':'DemoPass2026!','role':role},201)
  self.call('POST','/auth/login',{'username':email,'password':'DemoPass2026!'},form=True);self.token=self.call('GET','/auth/csrf')['token']
def run():
 suffix=uuid.uuid4().hex[:10];r=Client();r.account('recruiter-'+suffix+'@example.test','RECRUITER');company=r.call('POST','/companies',{'name':'Northstar '+suffix,'location':'Bucharest'},201)
 r2=Client();r2.account('colleague-'+suffix+'@example.test','RECRUITER');r2.call('POST','/companies/join',{'code':company['joinCode']})
 job=r.call('POST','/jobs',{'title':'Junior Java Developer','description':'A focused proof of concept','requirements':'Java fundamentals','location':'Bucharest','employmentType':'FULL_TIME','deadline':(datetime.datetime.now(datetime.timezone.utc)+datetime.timedelta(days=14)).isoformat()},201)
 job=r.call('POST',f"/jobs/{job['id']}/publish",{'version':job['version']});assert job['status']=='PUBLISHED'
 c=Client();c.account('candidate-'+suffix+'@example.test','CANDIDATE');c.call('POST',f"/jobs/{job['id']}/applications",{},400)
 c.call('PUT','/candidate/profile',{'summary':'Java developer with a thoughtful approach.'})
 import pymupdf
 doc=pymupdf.open();page=doc.new_page();page.insert_text((72,72),'Synthetic CV - recruitment proof of concept');pdf=doc.tobytes();boundary='fixture'+suffix
 body=(f'--{boundary}\r\nContent-Disposition: form-data; name="file"; filename="Demo_CV.pdf"\r\nContent-Type: application/pdf\r\n\r\n').encode()+pdf+f'\r\n--{boundary}--\r\n'.encode()
 req=urllib.request.Request(BASE+'/candidate/cv',data=body,headers={'X-XSRF-TOKEN':c.token,'Content-Type':'multipart/form-data; boundary='+boundary},method='POST')
 with c.opener.open(req) as response:assert response.status==201
 a=c.call('POST',f"/jobs/{job['id']}/applications",{},201);c.call('POST',f"/jobs/{job['id']}/applications",{},409)
 assert r.call('GET','/notifications/unread-count')['count']==1
 assert r2.call('GET','/notifications/unread-count')['count']==1
 for target in ['SCREENING','INTERVIEW']:
  a=r.call('PATCH',f"/applications/{a['id']}/status",{'version':a['version'],'target':target})
 start=datetime.datetime.now(datetime.timezone.utc)+datetime.timedelta(hours=2)
 i=r.call('POST',f"/applications/{a['id']}/interviews",{'startAt':start.isoformat(),'endAt':(start+datetime.timedelta(minutes=45)).isoformat(),'displayZone':'Europe/Bucharest','mode':'ONLINE','meetingDetails':'https://example.test/meeting'},201)
 assert 'privateFeedback' not in c.call('GET',f"/interviews/{i['id']}")
 assert len(c.call('GET','/notifications'))>=3
 a=c.call('GET',f"/applications/{a['id']}");a=c.call('POST',f"/applications/{a['id']}/withdraw",{'version':a['version']});assert a['status']=='WITHDRAWN'
 assert c.call('GET',f"/interviews/{i['id']}")['status']=='CANCELLED'
 print('PASS: registration/session/CSRF, company join, Builder publication, profile/CV, chain failures, application/history, both recruiter observers, candidate notifications, interviews/privacy, withdrawal cancellation.')
 return {'companyId':company['company']['id'],'jobId':job['id'],'applicationId':a['id'],'interviewId':i['id']}
if __name__=='__main__': print(json.dumps(run()))
