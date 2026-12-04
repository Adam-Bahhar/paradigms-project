"""Race business mutations and assert persisted invariants on isolated QA data."""
import concurrent.futures
import json
import os
from datetime import datetime, timedelta, timezone
from pathlib import Path
import qa_api
from qa_api import Client

ROOT=Path(__file__).resolve().parents[1]
(ROOT/'evidence').mkdir(exist_ok=True)
qa_api.BASE=os.environ.get('QA_URL','http://127.0.0.1:4301')+'/api'


def race(client,operations):
    def execute(operation):
        if len(operation)==4:
            actor,method,path,body=operation
        else:
            actor=client;method,path,body=operation
        copy=Client();copy.session.cookies.update(actor.session.cookies)
        token=copy.session.get(qa_api.BASE+'/auth/csrf',timeout=10).json()
        response=copy.session.request(method,qa_api.BASE+path,json=body,headers={token['headerName']:token['token']},timeout=20)
        return response.status_code,response.json()
    with concurrent.futures.ThreadPoolExecutor(max_workers=2) as pool:return list(pool.map(execute,operations))


def main():
    r,c=Client(),Client();r.register('RECRUITER');c.register('CANDIDATE')
    company={'name':'Aspen Engineering','location':'Bucharest','description':'Isolated concurrency verification workspace.','website':'https://aspen.example','version':0}
    created=race(r,[('POST','/companies',company),('POST','/companies',company)])
    assert sorted(x[0] for x in created)==[201,409],created
    company_one=next(body for status,body in created if status==201)
    second,joining=Client(),Client();second.register('RECRUITER');joining.register('RECRUITER')
    company_two=second.call('POST','/companies',company|{'name':'Maple Engineering'},201)
    joins=race(joining,[('POST','/companies/join',{'code':company_one['joinCode']}),('POST','/companies/join',{'code':company_two['joinCode']})])
    assert sorted(x[0] for x in joins)==[200,409],joins
    assert joining.call('GET','/company')['id'] in [company_one['id'],company_two['id']]
    p=c.call('GET','/candidate/profile');c.call('PUT','/candidate/profile',{'name':'Jordan Avery','summary':'Java engineer with database testing experience.','version':p['version']})
    c.call('POST','/candidate/cv',files={'file':('jordan.pdf',(ROOT/'postman/fixtures/candidate-cv.pdf').read_bytes(),'application/pdf')},expected=201)
    now=datetime.now(timezone.utc)
    job={'title':'Backend Engineer','description':'Build tested business APIs.','requirements':'Java and SQL','location':'Bucharest','employmentType':'FULL_TIME','deadline':(now+timedelta(days=7)).isoformat(),'version':0}
    j=r.call('POST','/jobs',job,201)
    edits=race(r,[('PUT',f"/jobs/{j['id']}",job|{'title':'Java Backend Engineer','version':j['version']}),('PUT',f"/jobs/{j['id']}",job|{'title':'Platform Backend Engineer','version':j['version']})])
    assert sorted(x[0] for x in edits)==[200,409],edits
    j=next(body for status,body in edits if status==200)
    j=r.call('POST',f"/jobs/{j['id']}/publish",{'version':j['version']})
    a=c.call('POST',f"/jobs/{j['id']}/applications",{'coverLetter':'Interested in dependable backend development.'},201)
    transitions=race(r,[('POST',f"/applications/{a['id']}/status",{'status':'SCREENING','version':a['version']}),('POST',f"/applications/{a['id']}/status",{'status':'SCREENING','version':a['version']})])
    assert sorted(x[0] for x in transitions)==[200,409],transitions
    a=next(body for status,body in transitions if status==200)
    a=r.call('POST',f"/applications/{a['id']}/status",{'status':'INTERVIEW','version':a['version']})
    interview={'startsAt':(now+timedelta(days=2)).isoformat(),'endsAt':(now+timedelta(days=2,hours=1)).isoformat(),'timeZone':'UTC','mode':'ONLINE','details':'https://meet.example.com/aspen','version':0}
    results=race(r,[('POST',f"/applications/{a['id']}/interviews",interview),('POST',f"/applications/{a['id']}/status",{'status':'REJECTED','version':a['version']})])
    assert results[1][0]==200,results
    assert results[0][0] in [201,409],results
    assert r.call('GET',f"/applications/{a['id']}")['status']=='REJECTED'
    linked=[i for i in r.call('GET','/interviews') if i['applicationId']==a['id']]
    assert not any(i['status']=='SCHEDULED' for i in linked),linked
    j2=r.call('POST','/jobs',job|{'title':'Platform Quality Engineer'},201)
    j2=r.call('POST',f"/jobs/{j2['id']}/publish",{'version':j2['version']})
    a2=c.call('POST',f"/jobs/{j2['id']}/applications",{},201)
    for stage in ['SCREENING','INTERVIEW']:
        a2=r.call('POST',f"/applications/{a2['id']}/status",{'status':stage,'version':a2['version']})
    withdrawal=race(r,[('POST',f"/applications/{a2['id']}/interviews",interview),(c,'POST',f"/applications/{a2['id']}/withdraw",{'status':'WITHDRAWN','version':a2['version']})])
    assert withdrawal[1][0]==200 and withdrawal[0][0] in [201,409],withdrawal
    assert c.call('GET',f"/applications/{a2['id']}")['status']=='WITHDRAWN'
    assert not any(i['status']=='SCHEDULED' for i in r.call('GET','/interviews') if i['applicationId']==a2['id'])
    profile=c.call('GET','/candidate/profile')
    updates=race(c,[('PUT','/candidate/profile',{'name':'Jordan Avery','summary':'First concurrent edit.','version':profile['version']}),('PUT','/candidate/profile',{'name':'Jordan Avery','summary':'Second concurrent edit.','version':profile['version']})])
    assert sorted(x[0] for x in updates)==[200,409],updates
    result={'simultaneousCompanyCreation':'one company membership; second action conflicts','simultaneousCompanyJoin':'one membership; competing join conflicts','staleJobUpdates':'one success, one conflict','competingStageChanges':'one success, one conflict','schedulingVersusRejection':'terminal application has no scheduled interviews','schedulingVersusWithdrawal':'withdrawn application has no scheduled interviews','concurrentProfileEdits':'one success, one conflict'}
    (ROOT/'evidence/concurrency-results.json').write_text(json.dumps(result,indent=2),encoding='utf-8');print(json.dumps(result,indent=2))


if __name__=='__main__':main()
