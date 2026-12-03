"""HTTP entry point for the DocTrack coursework server."""

import logging
import os
import sqlite3
from contextlib import asynccontextmanager
from pathlib import Path
from typing import Literal

from fastapi import FastAPI, HTTPException, Request
from fastapi.responses import JSONResponse
from pydantic import BaseModel

from repository import RecordRepository
from schemas import RecordId, RecordInput, RecordResponse


class HealthResponse(BaseModel):
    status: Literal["ok"]


def create_app(database_path: Path | None = None) -> FastAPI:
    default_path = Path(__file__).parent / "data" / "records.sqlite3"
    repository = RecordRepository(database_path or Path(os.getenv("DOCTRACK_DB_PATH", default_path)))

    @asynccontextmanager
    async def lifespan(_: FastAPI):
        repository.initialize()
        yield

    app = FastAPI(
        title="DocTrack API",
        description="Обмін тестовими записами DocTrack.",
        version="1.0.0",
        lifespan=lifespan,
    )

    @app.get("/health", response_model=HealthResponse, tags=["Service"])
    def health() -> HealthResponse:
        """Report that the HTTP service is responding."""
        return HealthResponse(status="ok")

    @app.exception_handler(sqlite3.Error)
    async def storage_unavailable(_: Request, error: sqlite3.Error) -> JSONResponse:
        logging.getLogger(__name__).error("Record storage failure", exc_info=error)
        return JSONResponse(status_code=503, content={"detail": "Record storage unavailable"})

    @app.put(
        "/api/v1/records/{id}", response_model=RecordResponse, tags=["Records"],
        responses={503: {"description": "Record storage unavailable"}},
    )
    def put_record(id: RecordId, record: RecordInput) -> RecordResponse:
        return repository.put(id, record)

    @app.get(
        "/api/v1/records/{id}", response_model=RecordResponse, tags=["Records"],
        responses={404: {"description": "Record not found"}, 503: {"description": "Record storage unavailable"}},
    )
    def get_record(id: RecordId) -> RecordResponse:
        record = repository.get(id)
        if record is None:
            raise HTTPException(status_code=404, detail="Record not found")
        return record

    return app


app = create_app()
