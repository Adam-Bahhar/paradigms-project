"""Maintain the portable feature collection from a deterministic request sequence."""
import json
from pathlib import Path

ROOT = Path(__file__).resolve().parents[1]
items = []


def request(name, method, path, body=None, status=200, after="", upload=False):
    req = {"method": method, "header": [], "url": "{{baseUrl}}/api" + path}
    if upload:
        req["body"] = {"mode": "formdata", "formdata": [{"key": "file", "type": "file", "src": "postman/fixtures/candidate-cv.pdf"}]}
    elif body is not None:
        req["header"].append({"key": "Content-Type", "value": "application/json"})
        req["body"] = {"mode": "raw", "raw": json.dumps(body)}
    script = f"pm.test('HTTP {status}',()=>pm.response.to.have.status({status}));\n" + after
    items.append({"name": name, "request": req, "event": [{"listen": "test", "script": {"type": "text/javascript", "exec": script.splitlines()}}]})


def login(who):
    request("Sign in — " + who, "POST", "/auth/login", {"email": "{{" + who + "Email}}", "password": "{{qaPassword}}"})


def application(status):
    request("Progress to " + status, "POST", "/applications/{{applicationId}}/status", {"status": status, "version": "{{applicationVersion}}", "reason": "Recruitment review completed."}, after="pm.environment.set('applicationVersion',pm.response.json().version);")


request("CSRF token", "GET", "/auth/csrf", after="pm.expect(pm.response.json().token).to.be.a('string');")
for who, role, name in [("recruiter", "RECRUITER", "Morgan Ellis"), ("colleague", "RECRUITER", "Robin Parker"), ("candidate", "CANDIDATE", "Taylor Morgan")]:
    request("Register " + who, "POST", "/auth/register", {"name": name, "email": "{{"+who+"Email}}", "password": "{{qaPassword}}", "role": role}, status=201)
login("recruiter")
request("Current identity", "GET", "/auth/me", after="pm.expect(pm.response.json().role).to.eql('RECRUITER');")
company = {"name": "Cedar Quality Studio", "description": "A small quality engineering team improving dependable business software.", "location": "Bucharest", "website": "https://cedar.example", "version": 0}
request("Create company and capture join code", "POST", "/companies", company, 201, "const c=pm.response.json();pm.environment.set('companyId',c.id);pm.environment.set('companyVersion',c.version);pm.environment.set('joinCode',c.joinCode);")
request("Public company", "GET", "/companies/{{companyId}}", after="pm.expect(pm.response.json()).not.to.have.property('joinCode');")
request("Own company", "GET", "/company")
company["version"] = "{{companyVersion}}"
request("Edit company", "PUT", "/company", company)
login("colleague")
request("Join company", "POST", "/companies/join", {"code": "{{joinCode}}"})
request("Shared company access", "GET", "/company", after="pm.expect(String(pm.response.json().id)).to.eql(String(pm.environment.get('companyId')));")
login("recruiter")
job = {"title": "Quality Engineer", "description": "Test Java services and improve critical user workflows with the product team.", "requirements": "Java, SQL, Postman and clear written communication.", "location": "Bucharest", "employmentType": "FULL_TIME", "deadline": "{{deadline}}", "salaryMin": 2200, "salaryMax": 3200, "version": 0}
request("Builder creates draft", "POST", "/jobs", job, 201, "const j=pm.response.json();pm.environment.set('jobId',j.id);pm.environment.set('jobVersion',j.version);pm.expect(j.status).to.eql('DRAFT');")
job["version"] = "{{jobVersion}}"
request("Edit draft", "PUT", "/jobs/{{jobId}}", job, after="pm.environment.set('jobVersion',pm.response.json().version);")
request("Publish job", "POST", "/jobs/{{jobId}}/publish", {"version": "{{jobVersion}}"}, after="pm.environment.set('jobVersion',pm.response.json().version);pm.expect(pm.response.json().available).to.eql(true);")
request("Company jobs", "GET", "/company/jobs")
request("Strategy newest", "GET", "/jobs?keyword=Quality&location=Bucharest&employmentType=FULL_TIME&sort=NEWEST")
request("Strategy deadline", "GET", "/jobs?sort=DEADLINE")
request("Job details", "GET", "/jobs/{{jobId}}")
login("candidate")
request("Incomplete profile blocked by chain", "POST", "/jobs/{{jobId}}/applications", {"coverLetter": "Interested in quality engineering."}, 400)
request("Candidate profile", "GET", "/candidate/profile", after="pm.environment.set('profileVersion',pm.response.json().version);")
request("Save candidate profile", "PUT", "/candidate/profile", {"name": "Taylor Morgan", "summary": "QA engineer with two years of experience testing web applications.", "skills": "Java, SQL, Postman", "education": "BSc Computer Science, 2024", "experience": "QA Engineer working on customer-facing applications.", "version": "{{profileVersion}}"})
request("Upload PDF CV", "POST", "/candidate/cv", status=201, after="pm.environment.set('cvId',pm.response.json().cv.id);", upload=True)
request("Download private CV", "GET", "/cv/{{cvId}}/download", after="pm.expect(pm.response.headers.get('Content-Type')).to.include('application/pdf');")
request("Submit eligible application", "POST", "/jobs/{{jobId}}/applications", {"coverLetter": "I would welcome a conversation about improving the reliability of your services."}, 201, "const a=pm.response.json();pm.environment.set('applicationId',a.id);pm.environment.set('applicationVersion',a.version);")
request("Duplicate application rejected", "POST", "/jobs/{{jobId}}/applications", {"coverLetter": "Duplicate"}, 409)
request("Candidate cannot create jobs", "POST", "/jobs", job, 403)
request("Own applications", "GET", "/applications/mine")
request("Application snapshot and history", "GET", "/applications/{{applicationId}}", after="pm.expect(pm.response.json().profileSnapshot.name).to.eql('Taylor Morgan');")
login("recruiter")
request("Company applicants", "GET", "/company/applications")
application("SCREENING")
application("INTERVIEW")
interview = {"startsAt": "{{interviewStart}}", "endsAt": "{{interviewEnd}}", "timeZone": "UTC", "mode": "ONLINE", "details": "https://meet.example.com/quality", "version": 0}
request("Schedule interview", "POST", "/applications/{{applicationId}}/interviews", interview, 201, "const i=pm.response.json();pm.environment.set('interviewId',i.id);pm.environment.set('interviewVersion',i.version);")
request("List interviews", "GET", "/interviews")
interview["version"] = "{{interviewVersion}}"
request("Reschedule interview", "PUT", "/interviews/{{interviewId}}", interview, after="pm.environment.set('interviewVersion',pm.response.json().version);")
request("Feedback cannot precede completion", "POST", "/interviews/{{interviewId}}/actions", {"action": "FEEDBACK", "feedback": "Not yet held", "version": "{{interviewVersion}}"}, 409)
request("Cannot offer with unresolved interview", "POST", "/applications/{{applicationId}}/status", {"status": "OFFERED", "version": "{{applicationVersion}}"}, 409)
login("candidate")
request("Candidate interview excludes private feedback", "GET", "/interviews/{{interviewId}}", after="pm.expect(pm.response.json()).not.to.have.property('feedback');")
request("Candidate cannot cancel interview", "POST", "/interviews/{{interviewId}}/actions", {"action": "CANCEL", "version": "{{interviewVersion}}"}, 403)
login("recruiter")
request("Cancel interview", "POST", "/interviews/{{interviewId}}/actions", {"action": "CANCEL", "version": "{{interviewVersion}}"})
request("Schedule a short verification interview", "POST", "/applications/{{applicationId}}/interviews", {"startsAt":"{{nearStart}}","endsAt":"{{nearEnd}}","timeZone":"UTC","mode":"ONLINE","details":"https://meet.example.com/verification","version":0},201,"const i=pm.response.json();pm.environment.set('interviewId',i.id);pm.environment.set('interviewVersion',i.version);setTimeout(()=>{},6000);")
items[-1]["event"].append({"listen":"prerequest","script":{"type":"text/javascript","exec":["pm.environment.set('nearStart',new Date(Date.now()+5000).toISOString());pm.environment.set('nearEnd',new Date(Date.now()+3600000).toISOString());"]}})
request("Complete interview after its start", "POST", "/interviews/{{interviewId}}/actions", {"action":"COMPLETE","version":"{{interviewVersion}}"}, after="pm.environment.set('interviewVersion',pm.response.json().version);")
request("Record completed interview feedback", "POST", "/interviews/{{interviewId}}/actions", {"action":"FEEDBACK","feedback":"Clear explanations of API testing and database checks. Recommend proceeding.","version":"{{interviewVersion}}"}, after="pm.expect(pm.response.json().feedback).to.include('Recommend');")
application("OFFERED")
application("HIRED")
request("Terminal status cannot change", "POST", "/applications/{{applicationId}}/status", {"status": "REJECTED", "version": "{{applicationVersion}}"}, 409)
request("Create second draft for withdrawal", "POST", "/jobs", dict(job,version=0,title="Support Quality Engineer"),201,"const j=pm.response.json();pm.environment.set('withdrawJobId',j.id);pm.environment.set('withdrawJobVersion',j.version);")
request("Publish second opening", "POST", "/jobs/{{withdrawJobId}}/publish", {"version":"{{withdrawJobVersion}}"})
login("candidate")
request("Submit second application", "POST", "/jobs/{{withdrawJobId}}/applications", {"coverLetter":"Interested in the support quality role."},201,"const a=pm.response.json();pm.environment.set('withdrawApplicationId',a.id);pm.environment.set('withdrawApplicationVersion',a.version);")
request("Withdraw own application", "POST", "/applications/{{withdrawApplicationId}}/withdraw", {"status":"WITHDRAWN","reason":"Focusing on another opportunity.","version":"{{withdrawApplicationVersion}}"},after="pm.expect(pm.response.json().status).to.eql('WITHDRAWN');")
login("recruiter")
request("Close job", "POST", "/jobs/{{jobId}}/close", {"version": "{{jobVersion}}"})
login("candidate")
request("Inbox via service REST facade", "GET", "/notifications", after="const list=pm.response.json();pm.expect(list).to.be.an('array');if(list.length)pm.environment.set('notificationId',list[0].id);else throw new Error('Inbox still empty: rerun this request after delivery.');")
request("Unread count", "GET", "/notifications/unread-count", after="pm.expect(pm.response.json().count).to.be.a('number');")
request("Mark own notification read", "POST", "/notifications/{{notificationId}}/read")
request("Logout", "POST", "/auth/logout")
request("Private route after logout", "GET", "/candidate/profile", status=401)

pre = """if(!pm.environment.get('runId')){
 const id=Date.now().toString();pm.environment.set('runId',id);
 for(const who of ['recruiter','colleague','candidate'])pm.environment.set(who+'Email',who+'.'+id+'@example.com');
 pm.environment.set('deadline',new Date(Date.now()+7*86400000).toISOString());
 pm.environment.set('interviewStart',new Date(Date.now()+2*86400000).toISOString());
 pm.environment.set('interviewEnd',new Date(Date.now()+2*86400000+3600000).toISOString());
}
if(pm.request.method!=='GET'){
 pm.sendRequest(pm.environment.get('baseUrl')+'/api/auth/csrf',(err,res)=>{
  if(err)throw err;const c=res.json();pm.request.headers.upsert({key:c.headerName,value:c.token});
 });
}
"""
collection = {"info": {"name": "Recruitment Q7–Q9 — core features", "schema": "https://schema.getpostman.com/json/collection/v2.1.0/collection.json", "description": "Run against a disposable QA deployment. Creates coherent test records; never use the final curated demo database. Upload paths are relative to the implementation folder. Clear runId before a fresh run."}, "event": [{"listen": "prerequest", "script": {"type": "text/javascript", "exec": pre.splitlines()}}], "item": items}
(ROOT / "postman/recruitment.postman_collection.json").write_text(json.dumps(collection, indent=2), encoding="utf-8")
environment = {"name": "Recruitment local Docker", "values": [{"key": "baseUrl", "value": "http://127.0.0.1:4300", "enabled": True}, {"key": "qaPassword", "value": "QAWorkflow!2026", "enabled": True}, {"key": "runId", "value": "", "enabled": True}], "_postman_variable_scope": "environment"}
(ROOT / "postman/local.postman_environment.json").write_text(json.dumps(environment, indent=2), encoding="utf-8")
print(f"Generated {len(items)} requests")
