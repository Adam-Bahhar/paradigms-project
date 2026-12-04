"""Check controller/route inventory and Postman coverage without runtime secrets."""
import json
import re
from pathlib import Path

ROOT = Path(__file__).resolve().parents[1]


def main():
    inventory = json.loads((ROOT / 'contracts/api_inventory.json').read_text(encoding='utf-8'))
    actual = set()
    for service in ('recruitment', 'notification'):
        for controller in (ROOT / f'services/{service}-service/src/main/java').rglob('*Controller.java'):
            source = controller.read_text(encoding='utf-8')
            prefix = re.search(r'@RequestMapping\("([^"]*)"\)', source)
            if not prefix:
                continue
            for match in re.finditer(r'@(Get|Post|Put|Delete|Patch)Mapping(?:\("([^"]*)"\))?', source):
                actual.add((service, match[1].upper(), prefix[1] + (match[2] or '')))
    recorded = {(x['service'], x['method'], x['path']) for x in inventory}
    assert actual == recorded, {'missing': sorted(actual-recorded), 'stale': sorted(recorded-actual)}
    collection = json.loads((ROOT / 'postman/recruitment.postman_collection.json').read_text(encoding='utf-8'))
    names = {item['name'] for item in collection['item']}
    for route in inventory:
        assert all(route.get(key) for key in ('role', 'ownership', 'requestDTO', 'statusContract', 'consumingPage', 'testIds')), route['path']
        assert all(name in names for name in route.get('postmanRequests', [])), route['path']
        if route['service'] == 'recruitment':
            assert route.get('postmanRequests'), route['path']
    schema = json.loads((ROOT / 'contracts/notification-envelope-v1.schema.json').read_text(encoding='utf-8'))
    example = json.loads((ROOT / 'contracts/notification-envelope-v1.example.json').read_text(encoding='utf-8'))
    assert set(schema['required']) <= example.keys()
    assert example['schemaVersion'] == schema['properties']['schemaVersion']['const']
    assert example['messages']
    print(f'PASS: {len(recorded)} controller routes inventoried; {len(names)} Postman requests; versioned schema/example parse and required-field checks')


if __name__ == '__main__':
    main()
