package ua.kpi.energyforecast.rgr.domain

import java.util.UUID

data class EnergyObject(val id: String = UUID.randomUUID().toString(), val name: String,
                        val type: String = "Будівля", val address: String = "") {
    init {
        require(runCatching { UUID.fromString(id).toString() == id }.getOrDefault(false)) { "Некоректний ID об’єкта." }
        require(name.length in 1..100 && name == name.trim() && name.none(Char::isISOControl)) { "Назва: 1–100 символів без керівних символів." }
        require(type in OBJECT_TYPES) { "Невідомий тип об’єкта." }
        require(address.length <= 200 && address.none(Char::isISOControl)) { "Адреса: до 200 символів." }
    }
}
val OBJECT_TYPES = listOf("Будівля", "Підприємство", "Обладнання")
data class ChartPoint(val label: String, val kwh: Double)
