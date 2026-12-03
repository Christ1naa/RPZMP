"""The version 1 record contract shared by Android and the API."""

import re
from datetime import date
from typing import Annotated, Literal

from pydantic import BaseModel, ConfigDict, Field, StrictBool, field_validator, model_validator


RecordId = Annotated[str, Field(min_length=1, max_length=64, pattern=r"^[A-Za-z0-9_-]+$")]
MINOR_MAX = (1 << 63) - 1


class RecordInput(BaseModel):
    model_config = ConfigDict(extra="forbid")

    title: str
    type: Literal["DOCUMENT", "BILL"]
    deadline: date
    amountMinor: Annotated[int, Field(strict=True, gt=0, le=MINOR_MAX)] | None = None
    currency: Literal["EUR", "UAH", "USD"] | None = None
    isPaid: StrictBool

    @field_validator("title")
    @classmethod
    def validate_title(cls, value: str) -> str:
        value = value.strip()
        if not value or len(value.encode("utf-16-le")) // 2 > 120 or "\x00" in value:
            raise ValueError("title must contain 1–120 UTF-16 code units and no NUL")
        return value

    @field_validator("deadline", mode="before")
    @classmethod
    def require_date_string(cls, value: object) -> object:
        if not isinstance(value, str) or not re.fullmatch(r"[0-9]{4}-[0-9]{2}-[0-9]{2}", value):
            raise ValueError("deadline must use YYYY-MM-DD")
        return value

    @model_validator(mode="after")
    def validate_financial_fields(self) -> "RecordInput":
        if self.type == "BILL":
            if self.amountMinor is None or self.currency is None:
                raise ValueError("a bill requires amountMinor and currency")
        elif self.amountMinor is not None or self.currency is not None or self.isPaid:
            raise ValueError("a document cannot carry financial fields")
        return self


class RecordResponse(RecordInput):
    id: RecordId
