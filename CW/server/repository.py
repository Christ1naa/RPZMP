"""Persist the public record fields in a file-backed SQLite database."""

import sqlite3
from contextlib import closing
from pathlib import Path

from schemas import RecordInput, RecordResponse


class RecordRepository:
    def __init__(self, path: Path):
        self.path = path

    def initialize(self) -> None:
        self.path.parent.mkdir(parents=True, exist_ok=True)
        with closing(sqlite3.connect(self.path, timeout=5)) as connection, connection:
            connection.execute("""
                CREATE TABLE IF NOT EXISTS records (
                    id TEXT PRIMARY KEY NOT NULL,
                    title TEXT NOT NULL,
                    type TEXT NOT NULL CHECK (type IN ('DOCUMENT', 'BILL')),
                    deadline TEXT NOT NULL,
                    amount_minor INTEGER CHECK (amount_minor > 0),
                    currency TEXT CHECK (currency IN ('EUR', 'UAH', 'USD')),
                    is_paid INTEGER NOT NULL CHECK (is_paid IN (0, 1)),
                    CHECK (
                        (type = 'DOCUMENT' AND amount_minor IS NULL
                            AND currency IS NULL AND is_paid = 0)
                        OR (type = 'BILL' AND amount_minor IS NOT NULL AND currency IS NOT NULL)
                    )
                )
            """)

    def put(self, record_id: str, record: RecordInput) -> RecordResponse:
        values = (
            record_id, record.title, record.type, record.deadline.isoformat(),
            record.amountMinor, record.currency, int(record.isPaid),
        )
        with closing(sqlite3.connect(self.path, timeout=5)) as connection, connection:
            connection.execute("""
                INSERT INTO records (id, title, type, deadline, amount_minor, currency, is_paid)
                VALUES (?, ?, ?, ?, ?, ?, ?)
                ON CONFLICT(id) DO UPDATE SET
                    title = excluded.title, type = excluded.type, deadline = excluded.deadline,
                    amount_minor = excluded.amount_minor, currency = excluded.currency,
                    is_paid = excluded.is_paid
            """, values)
        return RecordResponse(id=record_id, **record.model_dump(mode="json"))

    def get(self, record_id: str) -> RecordResponse | None:
        with closing(sqlite3.connect(self.path, timeout=5)) as connection:
            row = connection.execute("""
                SELECT title, type, deadline, amount_minor, currency, is_paid
                FROM records WHERE id = ?
            """, (record_id,)).fetchone()
        if row is None:
            return None
        title, record_type, deadline, amount, currency, is_paid = row
        return RecordResponse(
            id=record_id, title=title, type=record_type, deadline=deadline,
            amountMinor=amount, currency=currency, isPaid=bool(is_paid),
        )
