"""Package portable Q5 sources/evidence. Never include local secrets or dependencies."""
from pathlib import Path
import zipfile,hashlib,json
root=Path(__file__).resolve().parents[2]
dest=root/'part1-6/q5/Question5_source_and_report.zip'
exclude={'.backups','node_modules','target','dist','.angular','.git','test-results','playwright-report','.vscode','storage','__pycache__'}
files=[]
files.append(root/'SDT Project Details.pdf')
for p in (root/'web_app').rglob('*'):
 if p.is_file() and not exclude.intersection(p.relative_to(root/'web_app').parts) and p.name!='.local.env' and p.suffix not in {'.log'}:files.append(p)
for name in ['SRS.md','app_architecture.md','implementation_master_plan.md','question_5_implementation_plan.md','progrss_check_points.md','frontend_design.md','functional_security_ui_audit.md','q1_q4_preservation_checksums.json']:
 files.append(root/'docs'/name)
files.extend((root/'docs/frontend_themes/executive_navy').glob('*'))
for name in ['security_q5.py','smoke_q5.py','persistence_q5.py','finalize_q5_report.py','package_q5.py']:files.append(root/'docs/tools'/name)
for p in (root/'part1-6').glob('q[1-4]/*'):
 if p.is_file():files.append(p)
for p in (root/'part1-6/q5').rglob('*'):
 if p.is_file() and p!=dest and p.name!='backend_verify_initial.log':files.append(p)
manifest={str(p.relative_to(root)):hashlib.sha256(p.read_bytes()).hexdigest() for p in files}
with zipfile.ZipFile(dest,'w',zipfile.ZIP_DEFLATED) as z:
 for p in files:z.write(p,p.relative_to(root))
 z.writestr('Q5_MANIFEST.json',json.dumps(manifest,indent=2))
with zipfile.ZipFile(dest) as z:
 assert z.testzip() is None
 assert not any('/node_modules/' in n or n.endswith('/.local.env') or '/target/' in n or '/storage/' in n for n in z.namelist())
print('Packaged',len(files),'files; archive verified; local credentials, CV uploads and build/dependency directories excluded.')
