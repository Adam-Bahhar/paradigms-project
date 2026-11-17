"""Non-destructive HTTP role/ownership checks with fictional fixture accounts."""
from smoke_q5 import Client,BASE
import uuid,datetime,urllib.request,urllib.error,json
tag=uuid.uuid4().hex[:8];checks=[]
def ok(name):checks.append(name)
c=Client();c.account('security-c-'+tag+'@example.test','CANDIDATE')
r=Client();r.account('security-r-'+tag+'@example.test','RECRUITER')
other=Client();other.account('security-other-'+tag+'@example.test','RECRUITER')
company=r.call('POST','/companies',{'name':'Security fixture '+tag},201)
other.call('POST','/companies',{'name':'Other fixture '+tag},201)
for path in ['/company','/company/jobs','/company/applications']:
 c.call('GET',path,expected=403);ok('Candidate denied '+path)
for path in ['/candidate/profile','/applications/mine']:
 r.call('GET',path,expected=403);ok('Recruiter denied '+path)
c.call('POST','/companies',{'name':'Forbidden'},403)
c.call('POST','/companies/join',{'code':company['joinCode']},403)
c.call('POST','/jobs',{'title':'Forbidden'},403);ok('Candidate recruiter mutations denied')
j=r.call('POST','/jobs',{'title':'Private draft'},201)
other.call('PUT',f"/jobs/{j['id']}",{'title':'Hijacked','version':j['version']},403);ok('Foreign-company mutation denied')
Client().call('GET',f"/jobs/{j['id']}",expected=404);ok('Anonymous draft hidden')
future=(datetime.datetime.now(datetime.timezone.utc)+datetime.timedelta(days=10)).isoformat()
j=r.call('PUT',f"/jobs/{j['id']}",{'title':'Published security fixture','description':'Test','requirements':'Test','location':'Bucharest','employmentType':'FULL_TIME','deadline':future,'version':j['version']})
j=r.call('POST',f"/jobs/{j['id']}/publish",{'version':j['version']})
# Use the already-maintained synthetic fixture creator for an owned CV.
import pymupdf
def upload(client):
 d=pymupdf.open();d.new_page();pdf=d.tobytes();boundary='test'+uuid.uuid4().hex
 body=(f'--{boundary}\r\nContent-Disposition: form-data; name="file"; filename="Security_CV.pdf"\r\nContent-Type: application/pdf\r\n\r\n').encode()+pdf+f'\r\n--{boundary}--\r\n'.encode()
 with client.opener.open(urllib.request.Request(BASE+'/candidate/cv',data=body,method='POST',headers={'X-XSRF-TOKEN':client.token,'Content-Type':'multipart/form-data; boundary='+boundary})) as result:return json.loads(result.read())
c.call('PUT','/candidate/profile',{'summary':'Private security fixture'});cv=upload(c)
a=c.call('POST',f"/jobs/{j['id']}/applications",{},201)
stranger=Client();stranger.account('security-stranger-'+tag+'@example.test','CANDIDATE')
stranger.call('GET',f"/applications/{a['id']}",expected=403)
other.call('GET',f"/applications/{a['id']}",expected=403);ok('Candidate and company IDOR denied')
for client in [stranger,other]:
 try:client.opener.open(BASE+f"/cv/{cv['id']}/download");raise AssertionError('Private CV leaked')
 except urllib.error.HTTPError as error:assert error.code==403
ok('Private CV ownership enforced')
c.call('PATCH',f"/applications/{a['id']}/status",{'target':'HIRED','version':a['version']},403)
r.call('POST',f"/applications/{a['id']}/withdraw",{'version':a['version']},403);ok('Transition role restrictions enforced')
notes=r.call('GET','/notifications');assert notes
c.call('PATCH',f"/notifications/{notes[0]['id']}/read",{},403);ok('Notification IDOR denied')
c.call('PATCH','/auth/me',{'name':'Candidate unchanged role','role':'RECRUITER'})
assert c.call('GET','/auth/me')['role']=='CANDIDATE';ok('Client cannot change account role')
csrf=c.token;c.call('POST','/auth/logout',{},204);c.call('GET','/auth/me',expected=401);ok('Logout invalidates authenticated session')
cookie=next((v for v in r.opener.handlers if isinstance(v,urllib.request.HTTPCookieProcessor))).cookiejar
session=next(x for x in cookie if x.name=='JSESSIONID');assert session.has_nonstandard_attr('HttpOnly');ok('Session cookie HttpOnly')
print('PASS:',len(checks),'role/ownership/session security assertions')
for name in checks:print(' -',name)
