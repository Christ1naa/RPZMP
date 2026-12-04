"""Local teaching API. Every returned energy value is simulated, never a meter reading."""
from datetime import date, timedelta
from uuid import UUID
from fastapi import FastAPI, Query
from pydantic import BaseModel

app = FastAPI(title='EnergyForecast RGR — simulated daily data', version='1.0.0')

class Reading(BaseModel):
    date: str
    kwh: float

class Batch(BaseModel):
    objectId: str
    simulated: bool
    readings: list[Reading]

@app.get('/health')
def health():
    return {'status': 'ok', 'simulated': True}

@app.get('/v1/readings', response_model=Batch)
def readings(object_id: UUID = Query(...)):
    # Fixed dates and deterministic values make repeat sync idempotent and testable.
    start = date(2026, 11, 1)
    seed = object_id.int % 17
    values = [Reading(date=(start + timedelta(days=i)).isoformat(),
                      kwh=round(18 + seed + (i % 7) * 1.25, 2)) for i in range(14)]
    return Batch(objectId=str(object_id), simulated=True, readings=values)
