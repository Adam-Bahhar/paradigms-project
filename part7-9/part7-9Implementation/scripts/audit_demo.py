"""Read-only integrity check of a freshly seeded demonstration Compose project."""
import json
import os
import re
import subprocess
from pathlib import Path

ROOT=Path(__file__).resolve().parents[1]
(ROOT/'evidence').mkdir(exist_ok=True)
PROJECT=os.environ.get('COMPOSE_PROJECT_NAME','recruitment-q79')


def sql(query,account='recruitment',database='recruitment_q79'):
    # Password expands inside the container, never in a host command/output.
    variable='RECRUITMENT_DB_PASSWORD' if account=='recruitment' else 'NOTIFICATION_DB_PASSWORD'
    command=f'MYSQL_PWD="${variable}" mysql -u{account} -D{database} -N -B -e "$1"'
    result=subprocess.run(['docker','compose','-p',PROJECT,'exec','-T','mysql','sh','-c',command,'audit',query],cwd=ROOT,capture_output=True,text=True)
    if result.returncode:raise RuntimeError('Database integrity query failed: '+result.stderr[:100])
    return result.stdout.strip()


def main():
    expected={'companies':3,'users':11,'cv_documents':6,'jobs':12,'applications':12,'interviews':5}
    observed={table:int(sql(f'SELECT COUNT(*) FROM {table}')) for table in expected}
    assert observed==expected,(observed,expected)
    status=dict(line.split('\t') for line in sql('SELECT status,COUNT(*) FROM applications GROUP BY status').splitlines())
    assert {k:int(v) for k,v in status.items()}=={'SUBMITTED':2,'SCREENING':2,'INTERVIEW':3,'OFFERED':1,'HIRED':1,'REJECTED':2,'WITHDRAWN':1}
    invariants={
      'scheduled terminal interview':"SELECT COUNT(*) FROM interviews i JOIN applications a ON a.id=i.application_id WHERE i.status='SCHEDULED' AND a.status<>'INTERVIEW'",
      'interview without historical stage':"SELECT COUNT(*) FROM interviews i WHERE NOT EXISTS(SELECT 1 FROM application_history h WHERE h.application_id=i.application_id AND h.to_status='INTERVIEW')",
      'duplicate application':"SELECT COUNT(*) FROM (SELECT candidate_id,job_id FROM applications GROUP BY candidate_id,job_id HAVING COUNT(*)>1) d",
      'unavailable published job':"SELECT COUNT(*) FROM jobs WHERE status='PUBLISHED' AND deadline<=UTC_TIMESTAMP(6)",
      'bad salary range':"SELECT COUNT(*) FROM jobs WHERE salary_min<0 OR salary_max<salary_min OR (salary_min IS NULL)<>(salary_max IS NULL)",
      'history before submission':"SELECT COUNT(*) FROM application_history h JOIN applications a ON a.id=h.application_id WHERE h.occurred_at<a.submitted_at",
      'invalid interview duration':"SELECT COUNT(*) FROM interviews WHERE ends_at<=starts_at",
      'CV uploaded after application':"SELECT COUNT(*) FROM applications a JOIN cv_documents c ON c.id=a.cv_id WHERE c.uploaded_at>a.submitted_at",
      'missing snapshot':"SELECT COUNT(*) FROM applications WHERE profile_snapshot IS NULL OR JSON_VALID(profile_snapshot)=0",
      'draft public availability':"SELECT COUNT(*) FROM jobs WHERE status='DRAFT' AND published_at IS NOT NULL",
    }
    checks={name:int(sql(query)) for name,query in invariants.items()}
    assert all(v==0 for v in checks.values()),checks
    cvs=sql('SELECT storage_name,sha256 FROM cv_documents').splitlines()
    for row in cvs:
        name,expected_hash=row.split('\t');assert re.fullmatch(r'[0-9a-f-]+\.pdf',name)
        result=subprocess.run(['docker','compose','-p',PROJECT,'exec','-T','recruitment','sha256sum','/app/storage/cvs/'+name],cwd=ROOT,capture_output=True,text=True,check=True)
        assert result.stdout.split()[0]==expected_hash
    notices=int(sql('SELECT COUNT(*) FROM notifications','notification','notification_q79'))
    assert notices>0,'Seed events have not reached inbox persistence'
    for account,variable,other in [('recruitment','RECRUITMENT_DB_PASSWORD','notification_q79'),('notification','NOTIFICATION_DB_PASSWORD','recruitment_q79')]:
        command=f'MYSQL_PWD="${variable}" mysql -u{account} -N -e "SELECT COUNT(*) FROM {other}.flyway_schema_history"'
        result=subprocess.run(['docker','compose','-p',PROJECT,'exec','-T','mysql','sh','-c',command],cwd=ROOT,capture_output=True,text=True)
        assert result.returncode!=0,'Cross-schema privileges leaked'
    result={'project':PROJECT,'counts':observed,'applicationStages':status,'invariantViolations':checks,'cvHashesVerified':len(cvs),'notificationCount':notices,'schemaIsolation':'passed'}
    (ROOT/'evidence/demo-integrity.json').write_text(json.dumps(result,indent=2),encoding='utf-8');print(json.dumps(result,indent=2))


if __name__=='__main__':main()
