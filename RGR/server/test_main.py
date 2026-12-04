from uuid import UUID
from fastapi.testclient import TestClient
from main import app

client=TestClient(app)
ID='00000000-0000-0000-0000-000000000001'

def test_health_marks_simulation():
    assert client.get('/health').json()=={'status':'ok','simulated':True}

def test_object_uuid_is_required_and_validated():
    assert client.get('/v1/readings').status_code==422
    assert client.get('/v1/readings',params={'object_id':'bad'}).status_code==422

def test_repeat_request_is_deterministic_and_has_unique_nonnegative_days():
    first=client.get('/v1/readings',params={'object_id':ID})
    assert first.status_code==200
    result=first.json()
    assert result==client.get('/v1/readings',params={'object_id':ID}).json()
    assert result['simulated'] is True and result['objectId']==ID
    assert len(result['readings'])==len({r['date'] for r in result['readings']})==14
    assert all(r['kwh']>=0 for r in result['readings'])

def test_different_objects_do_not_share_identity():
    other=str(UUID(int=2))
    result=client.get('/v1/readings',params={'object_id':other}).json()
    assert result['objectId']==other
    assert result['readings']!=client.get('/v1/readings',params={'object_id':ID}).json()['readings']
