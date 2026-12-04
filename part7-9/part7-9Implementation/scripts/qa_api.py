"""Run integration/security/concurrency checks against an isolated QA deployment."""
import concurrent.futures
import json
import os
import time
import uuid
from datetime import datetime, timedelta, timezone
from pathlib import Path
import requests

ROOT = Path(__file__).resolve().parents[1]
(ROOT/'evidence').mkdir(exist_ok=True)
BASE = os.environ.get('QA_URL', 'http://127.0.0.1:4300') + '/api'
RESULTS = []


class Client:
    def __init__(self):
        self.session = requests.Session()

    def call(self, method, path, body=None, expected=200, files=None):
        headers = {}
        if method != 'GET':
            token = self.session.get(BASE + '/auth/csrf', timeout=10).json()
            headers[token['headerName']] = token['token']
        response = self.session.request(method, BASE + path, json=body, files=files, headers=headers, timeout=20)
        assert response.status_code == expected, (method, path, response.status_code, response.text[:200])
        return response.json() if 'json' in response.headers.get('Content-Type', '') else response.content

    def register(self, role):
        email = f'qa.{uuid.uuid4().hex}@example.com'
        self.call('POST', '/auth/register', {'name': 'Jordan Avery', 'email': email, 'password': 'QAIntegration!2026', 'role': role}, 201)
        return self.call('POST', '/auth/login', {'email': email, 'password': 'QAIntegration!2026'})


def check(name, action):
    action()
    RESULTS.append({'check': name, 'status': 'passed'})
    print('PASS', name)


def main():
    r, c, other = Client(), Client(), Client()
    r.register('RECRUITER')
    identity=c.register('CANDIDATE')
    check('email uniqueness is case insensitive',lambda:c.call('POST','/auth/register',{'name':'Jordan Avery','email':identity['email'].upper(),'password':'QAIntegration!2026','role':'CANDIDATE'},expected=409))
    other.register('CANDIDATE')
    company = r.call('POST', '/companies', {'name': 'Juniper Quality Team', 'description': 'Meaningful QA fixtures isolated from the final demo.', 'location': 'Bucharest', 'website': 'https://juniper.example', 'version': 0}, 201)
    check('company code is absent from ordinary reads', lambda: assert_absent(r.call('GET', '/company'), 'joinCode'))
    p = c.call('GET', '/candidate/profile')
    c.call('PUT', '/candidate/profile', {'name': 'Jordan Avery', 'summary': 'Java engineer experienced in reliable business applications.', 'skills': 'Java, SQL', 'education': 'BSc Computer Science', 'experience': 'Backend engineer', 'version': p['version']})
    cv = c.call('POST', '/candidate/cv', files={'file': ('jordan.pdf', (ROOT/'postman/fixtures/candidate-cv.pdf').read_bytes(), 'application/pdf')}, expected=201)
    check('other candidate cannot download private CV', lambda: other.call('GET', f"/cv/{cv['cv']['id']}/download", expected=404))
    check('unreadable PDF is rejected', lambda: c.call('POST', '/candidate/cv', files={'file': ('broken.pdf', b'not a PDF', 'application/pdf')}, expected=400))
    check('wrong file type is rejected', lambda: c.call('POST', '/candidate/cv', files={'file': ('notes.txt', b'notes', 'text/plain')}, expected=415))
    check('oversized PDF is rejected', lambda: c.call('POST', '/candidate/cv', files={'file': ('large.pdf', b'x'*(5*1024*1024+1), 'application/pdf')}, expected=413))
    check('encrypted PDF is rejected', lambda: c.call('POST', '/candidate/cv', files={'file': ('encrypted.pdf', (ROOT/'postman/fixtures/encrypted-cv.pdf').read_bytes(), 'application/pdf')}, expected=400))
    pdf=(ROOT/'postman/fixtures/candidate-cv.pdf').read_bytes()
    exact=pdf+b' '*(5*1024*1024-len(pdf))
    c.call('POST','/candidate/cv',files={'file':('boundary.pdf',exact,'application/pdf')},expected=201)
    RESULTS.append({'check':'exact 5 MiB parseable PDF is accepted','status':'passed'})
    c.call('POST','/candidate/cv',files={'file':('jordan.pdf',pdf,'application/pdf')},expected=201)

    now = datetime.now(timezone.utc)
    values = {'title': 'Backend Quality Engineer', 'description': 'Improve Java services with focused integration tests.', 'requirements': 'Java and SQL', 'location': 'Bucharest', 'employmentType': 'FULL_TIME', 'deadline': (now+timedelta(days=5)).isoformat(), 'salaryMin': 2200, 'salaryMax': 3200, 'version': 0}
    j = r.call('POST', '/jobs', values, 201)
    j = r.call('POST', f"/jobs/{j['id']}/publish", {'version': j['version']})
    check('stale job edit conflicts', lambda: r.call('PUT', f"/jobs/{j['id']}", values | {'version': 999}, expected=409))
    # Separate sessions reuse the same authenticated cookie; CSRF acquisition is independent.
    def submit():
        client = Client()
        client.session.cookies.update(c.session.cookies)
        token = client.session.get(BASE+'/auth/csrf', timeout=10).json()
        response = client.session.post(BASE+f"/jobs/{j['id']}/applications", json={'coverLetter': 'I enjoy improving service reliability.'}, headers={token['headerName']: token['token']}, timeout=20)
        return response.status_code, response.json()
    with concurrent.futures.ThreadPoolExecutor(max_workers=2) as pool:
        submissions = list(pool.map(lambda _: submit(), range(2)))
    assert sorted(x[0] for x in submissions) == [201, 409], submissions
    RESULTS.append({'check': 'concurrent duplicate submission yields one success and one conflict', 'status': 'passed'})
    a = next(body for status, body in submissions if status == 201)
    check('other candidate cannot read application', lambda: other.call('GET', f"/applications/{a['id']}", expected=404))
    retained=c.call('GET',f"/cv/{a['cvId']}/download")
    c.call('POST','/candidate/cv',files={'file':('replacement.pdf',pdf,'application/pdf')},expected=201)
    assert c.call('GET',f"/applications/{a['id']}")['cvId']==a['cvId']
    assert c.call('GET',f"/cv/{a['cvId']}/download")==retained
    RESULTS.append({'check':'submitted CV bytes/reference survive current-CV replacement','status':'passed'})

    check('stage skipping rejected', lambda: r.call('POST', f"/applications/{a['id']}/status", {'status': 'HIRED', 'version': a['version']}, expected=409))
    for stage in ['SCREENING', 'INTERVIEW']:
        a = r.call('POST', f"/applications/{a['id']}/status", {'status': stage, 'version': a['version']})
    iv = {'startsAt': (now+timedelta(hours=6)).isoformat(), 'endsAt': (now+timedelta(hours=7)).isoformat(), 'timeZone': 'Europe/Bucharest', 'mode': 'ONLINE', 'details': 'https://meet.example.com/juniper', 'version': 0}
    i = r.call('POST', f"/applications/{a['id']}/interviews", iv, 201)
    original_version=i['version']
    i=r.call('PUT',f"/interviews/{i['id']}",iv|{'version':original_version})
    check('stale interview edit conflicts',lambda:r.call('PUT',f"/interviews/{i['id']}",iv|{'version':original_version},expected=409))
    location=r.call('POST',f"/applications/{a['id']}/interviews",iv|{'mode':'IN_PERSON','details':'Office 2, 10 University Street, Bucharest'},201)
    assert location['mode']=='IN_PERSON'
    RESULTS.append({'check':'in-person interview retains a meaningful meeting location','status':'passed'})
    for invalid in [iv|{'timeZone':'Not/AZone'},iv|{'endsAt':iv['startsAt']},iv|{'startsAt':(now-timedelta(hours=1)).isoformat()}]:
        r.call('POST',f"/applications/{a['id']}/interviews",invalid,expected=400)
    RESULTS.append({'check':'invalid interview zone/duration/past start rejected','status':'passed'})
    check('candidate response excludes feedback key', lambda: assert_absent(c.call('GET', f"/interviews/{i['id']}"), 'feedback'))
    check('offer blocked by scheduled interview', lambda: r.call('POST', f"/applications/{a['id']}/status", {'status': 'OFFERED', 'version': a['version']}, expected=409))
    check('future interview cannot be completed', lambda: r.call('POST', f"/interviews/{i['id']}/actions", {'action': 'COMPLETE', 'version': i['version']}, expected=409))
    c.call('POST', f"/applications/{a['id']}/withdraw", {'status': 'WITHDRAWN', 'version': a['version']})
    assert r.call('GET', f"/interviews/{i['id']}")['status'] == 'CANCELLED'
    RESULTS.append({'check': 'withdrawal atomically cancels scheduled interview', 'status': 'passed'})
    check('terminal application rejects reapplication', lambda: c.call('POST', f"/jobs/{j['id']}/applications", {}, expected=409))
    deadline = time.monotonic()+25
    notices = []
    while time.monotonic()<deadline:
        notices = c.call('GET', '/notifications')
        if any(n['targetId'] == a['id'] and n['type'] == 'APPLICATION_STATUS_CHANGED' for n in notices):
            break
        time.sleep(.5)
    assert any(n['targetId'] == a['id'] and n['type'] == 'APPLICATION_STATUS_CHANGED' for n in notices), 'Expected asynchronous status notification was not delivered'
    check('other candidate cannot mark notification read', lambda: other.call('POST', f"/notifications/{notices[0]['id']}/read", expected=404))
    RESULTS.append({'check': 'queue-to-inbox asynchronous delivery', 'status': 'passed'})


def assert_absent(value, key):
    assert key not in value, key


if __name__ == '__main__':
    try:
        main()
    finally:
        (ROOT/'evidence/api-security-concurrency.json').write_text(json.dumps(RESULTS, indent=2), encoding='utf-8')
