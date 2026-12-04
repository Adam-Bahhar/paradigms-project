"""Exercise the isolated Compose broker and notification recovery boundaries."""
import json
import os
import subprocess
import time
from datetime import datetime, timedelta, timezone
from pathlib import Path
from qa_api import Client

ROOT = Path(__file__).resolve().parents[1]
(ROOT/'evidence').mkdir(exist_ok=True)
os.environ.setdefault('QA_URL', 'http://127.0.0.1:4301')
import qa_api
qa_api.BASE = os.environ['QA_URL']+'/api'


def compose(*args):
    result = subprocess.run(['docker', 'compose', *args], cwd=ROOT, capture_output=True, text=True)
    if result.returncode:
        raise RuntimeError(result.stderr[:250])


def wait_for(check, seconds=60):
    end = time.monotonic()+seconds
    while time.monotonic()<end:
        try:
            if check():
                return
        except Exception:
            pass
        time.sleep(1)
    raise AssertionError('Recovery condition was not reached')


def main():
    results=[]
    r,c=Client(),Client()
    r.register('RECRUITER');c.register('CANDIDATE')
    r.call('POST','/companies',{'name':'Willow Reliability Studio','location':'Bucharest','description':'Recovery-test workspace for asynchronous delivery.','website':'https://willow.example','version':0},201)
    p=c.call('GET','/candidate/profile')
    c.call('PUT','/candidate/profile',{'name':'Jordan Avery','summary':'Backend engineer focused on reliable application workflows.','skills':'Java, SQL','education':'BSc Computer Science','experience':'Backend services','version':p['version']})
    c.call('POST','/candidate/cv',files={'file':('jordan.pdf',(ROOT/'postman/fixtures/candidate-cv.pdf').read_bytes(),'application/pdf')},expected=201)
    j=r.call('POST','/jobs',{'title':'Reliability Engineer','description':'Improve dependable business applications.','requirements':'Java and integration testing','location':'Bucharest','employmentType':'FULL_TIME','deadline':(datetime.now(timezone.utc)+timedelta(days=7)).isoformat(),'version':0},201)
    j=r.call('POST',f"/jobs/{j['id']}/publish",{'version':j['version']})
    compose('stop','rabbitmq')
    try:
        a=c.call('POST',f"/jobs/{j['id']}/applications",{'coverLetter':'I enjoy improving service reliability.'},201)
        results.append({'check':'application commits while RabbitMQ is stopped','status':'passed'})
    finally:
        compose('start','rabbitmq')
    wait_for(lambda:any(n['targetId']==a['id'] for n in r.call('GET','/notifications')),90)
    results.append({'check':'pending outbox delivers after broker restart','status':'passed'})
    compose('stop','notification')
    try:
        a=r.call('POST',f"/applications/{a['id']}/status",{'status':'SCREENING','version':a['version']})
        c.call('GET','/notifications',expected=503)
        results.append({'check':'recruitment remains available during inbox service outage','status':'passed'})
    finally:
        compose('start','notification')
    wait_for(lambda:any(n['targetId']==a['id'] and n['type']=='APPLICATION_STATUS_CHANGED' for n in c.call('GET','/notifications')),90)
    before=c.call('GET','/notifications')
    retained_cv=c.call('GET',f"/cv/{a['cvId']}/download")
    read_notice=c.call('POST',f"/notifications/{before[0]['id']}/read")
    results.append({'check':'durable queue delivers after consumer restart','status':'passed'})
    compose('restart','recruitment','notification')
    wait_for(lambda:len(c.call('GET','/notifications'))>=len(before),90)
    assert len(c.call('GET','/applications/mine'))==1
    assert c.call('GET',f"/cv/{a['cvId']}/download")==retained_cv
    assert next(n for n in c.call('GET','/notifications') if n['id']==read_notice['id'])['readAt'] is not None
    results.append({'check':'session/application/inbox persistence after service restart','status':'passed'})
    (ROOT/'evidence/recovery-results.json').write_text(json.dumps(results,indent=2),encoding='utf-8')
    for row in results:print('PASS',row['check'])


if __name__=='__main__':
    main()
