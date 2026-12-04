"""Local operator inspection/replay and isolated real-broker QA.

Use the debug Compose overlay. Replay is explicit and preserves the event ID.
No public application endpoint exposes these operations.
"""
import argparse
import json
import time
import uuid
from datetime import datetime, timezone
from pathlib import Path
from urllib.parse import quote
import requests

ROOT=Path(__file__).resolve().parents[1]
(ROOT/'evidence').mkdir(exist_ok=True)
settings=dict(line.split('=',1) for line in (ROOT/'.env').read_text(encoding='utf-8').splitlines() if '=' in line and not line.startswith('#'))
client=requests.Session()
client.auth=(settings['RABBIT_USERNAME'],settings['RABBIT_PASSWORD'])
BASE='http://127.0.0.1:15685/api'
VHOST=quote('/recruitment',safe='')
DLQ='notification.inbox.v1.dlq'


def call(method,path,body=None):
    response=client.request(method,BASE+path,json=body,timeout=10)
    response.raise_for_status()
    return response.json() if response.content else None


def publish(payload,exchange='recruitment.events.v1',key='notification.requested.v1'):
    result=call('POST',f'/exchanges/{VHOST}/{exchange}/publish',{'properties':{'delivery_mode':2,'content_type':'application/json'},'routing_key':key,'payload':json.dumps(payload),'payload_encoding':'string'})
    assert result['routed'], 'Message was not routed'


def inspect():
    return call('POST',f'/queues/{VHOST}/{DLQ}/get',{'count':20,'ackmode':'ack_requeue_true','encoding':'auto'})


def replay(event_id):
    # Inspect before removal. Re-publish first: a crash can duplicate delivery,
    # which the inbox must safely deduplicate by the original event ID.
    found=[]
    for row in inspect():
        try: body=json.loads(row['payload'])
        except ValueError: continue
        if body.get('eventId')==event_id:found.append(body)
    if not found: raise ValueError('The inspected event ID is not in the first 20 dead-lettered messages.')
    payload=found[0]
    if payload.get('schemaVersion')!=1 or not payload.get('messages'):raise ValueError('Correct the unsupported contract before replaying.')
    import pika
    connection=pika.BlockingConnection(pika.ConnectionParameters('127.0.0.1',15684,'/recruitment',pika.PlainCredentials(settings['RABBIT_USERNAME'],settings['RABBIT_PASSWORD'])))
    try:
        channel=connection.channel();channel.confirm_delivery()
        for _ in range(20):
            method,properties,raw=channel.basic_get(DLQ,auto_ack=False)
            if method is None:break
            try:body=json.loads(raw)
            except ValueError:body={}
            if body.get('eventId')==event_id:
                channel.basic_publish('recruitment.events.v1','notification.requested.v1',raw,properties=pika.BasicProperties(content_type='application/json',delivery_mode=2,message_id=event_id),mandatory=True)
                channel.basic_ack(method.delivery_tag)
                return
        raise ValueError('Selected event is no longer available for replay.')
    finally:
        # Unselected deliveries remain unacknowledged and are requeued on close.
        connection.close()


def wait(check):
    deadline=time.monotonic()+25
    while time.monotonic()<deadline:
        if check():return
        time.sleep(.5)
    raise AssertionError('Expected broker/consumer outcome was not reached')


def qa():
    recipient=int(time.time()*1000)
    event={'schemaVersion':1,'eventId':str(uuid.uuid4()),'eventType':'APPLICATION_SUBMITTED','occurredAt':datetime.now(timezone.utc).isoformat(),'aggregateType':'APPLICATION','aggregateId':999999,'aggregateVersion':0,'correlationId':'isolated-broker-qa','messages':[{'recipientId':recipient,'type':'APPLICATION_SUBMITTED','title':'QA delivery','body':'A meaningful isolated duplicate-delivery check.','targetType':'APPLICATION','targetId':999999}]}
    def inbox():
        response=requests.get('http://127.0.0.1:18081/internal/notifications',params={'recipientId':recipient},headers={'X-Service-Key':settings['INTERNAL_SECRET']},timeout=10)
        response.raise_for_status();return response.json()
    publish(event);publish(event)
    wait(lambda:len(inbox())==1)
    malformed_id=str(uuid.uuid4())
    publish({'schemaVersion':999,'eventId':malformed_id})
    wait(lambda:any(malformed_id in r['payload'] for r in inspect()))
    publish(event,'notification.dead.v1','notification.failed.v1')
    wait(lambda:any(event['eventId'] in r['payload'] for r in inspect()))
    replay(event['eventId'])
    wait(lambda:not any(event['eventId'] in r['payload'] for r in inspect()))
    assert len(inbox())==1
    result={'duplicateDeliveries':'one inbox effect','invalidSchema':'dead-lettered without inbox write','explicitReplay':'original eventId retained; no duplicate effect'}
    (ROOT/'evidence/broker-contract-results.json').write_text(json.dumps(result,indent=2),encoding='utf-8')
    print(json.dumps(result,indent=2))


if __name__=='__main__':
    parser=argparse.ArgumentParser();parser.add_argument('action',choices=['inspect','replay','qa']);parser.add_argument('--event-id')
    args=parser.parse_args()
    if args.action=='qa':qa()
    elif args.action=='replay':
        if not args.event_id:parser.error('Replay requires the inspected --event-id')
        replay(args.event_id);print('Selected event replayed with its original ID.')
    else:
        for row in inspect():
            try:body=json.loads(row['payload']);print(json.dumps({'eventId':body.get('eventId'),'schemaVersion':body.get('schemaVersion'),'bytes':row['payload_bytes']}))
            except ValueError:print(json.dumps({'invalidJSON':True,'bytes':row['payload_bytes']}))
