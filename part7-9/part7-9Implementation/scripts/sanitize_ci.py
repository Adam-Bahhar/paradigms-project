"""Export allowlisted verification summaries without HTTP headers or credentials."""
import json
from pathlib import Path
import xml.etree.ElementTree as ET

ROOT = Path(__file__).resolve().parents[1]
OUT = ROOT / 'evidence/ci-safe'


def main():
    OUT.mkdir(parents=True, exist_ok=True)
    summary = {'java': [], 'postman': None, 'browser': None, 'checks': {}}
    for report in sorted((ROOT / 'services').glob('*/target/*-reports/TEST-*.xml')):
        suite = ET.parse(report).getroot()
        summary['java'].append({key: suite.get(key) for key in ('name', 'tests', 'failures', 'errors', 'skipped', 'time')})
    postman = ROOT / 'evidence/ci-postman.local.json'
    if postman.exists():
        data = json.loads(postman.read_text(encoding='utf-8'))
        run = data.get('run', data)
        summary['postman'] = {
            'summary': run.get('summary', run.get('stats', {})),
            'runError': bool(run.get('runError')),
        }
    browser = ROOT / 'evidence/browser-results.json'
    if browser.exists():
        data = json.loads(browser.read_text(encoding='utf-8'))
        summary['browser'] = data.get('stats', {})
    for name in ('api-security-concurrency', 'concurrency-results'):
        source = ROOT / f'evidence/{name}.json'
        if source.exists():
            summary['checks'][name] = json.loads(source.read_text(encoding='utf-8'))
    (OUT / 'verification.json').write_text(json.dumps(summary, indent=2), encoding='utf-8')
    status = ROOT / 'evidence/ci-container-status.txt'
    if status.exists():
        (OUT / status.name).write_text(status.read_text(encoding='utf-8'), encoding='utf-8')


if __name__ == '__main__':
    main()
