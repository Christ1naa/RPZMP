package ua.kpi.doctrack.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey
import java.time.LocalDate
import ua.kpi.doctrack.model.DocumentRecord
import ua.kpi.doctrack.model.RecordCurrency
import ua.kpi.doctrack.model.RecordType

@Entity(tableName = "records")
internal data class RecordEntity(
    @PrimaryKey val id: String,
    val title: String,
    val type: String,
    val deadlineEpochDay: Long,
    val issuer: String?,
    val issuedOnEpochDay: Long?,
    val amountMinor: Long?,
    val currency: String?,
    val isPaid: Boolean,
    val note: String?,
    val imagePath: String?,
    val recognizedText: String?
)

internal fun DocumentRecord.toEntity() = RecordEntity(
    id = id,
    title = title,
    type = type.name,
    deadlineEpochDay = deadline.toEpochDay(),
    issuer = issuer,
    issuedOnEpochDay = issuedOn?.toEpochDay(),
    amountMinor = amountMinor,
    currency = currency?.name,
    isPaid = isPaid,
    note = note,
    imagePath = imagePath,
    recognizedText = recognizedText
)

internal fun RecordEntity.toDomain() = DocumentRecord(
    id = id,
    title = title,
    type = RecordType.valueOf(type),
    deadline = LocalDate.ofEpochDay(deadlineEpochDay),
    issuer = issuer,
    issuedOn = issuedOnEpochDay?.let(LocalDate::ofEpochDay),
    amountMinor = amountMinor,
    currency = currency?.let(RecordCurrency::valueOf),
    isPaid = isPaid,
    note = note,
    imagePath = imagePath,
    recognizedText = recognizedText
)
