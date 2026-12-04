package ua.kpi.energyforecast.rgr.data

import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import retrofit2.http.GET
import retrofit2.http.Query
import okhttp3.OkHttpClient
import java.util.concurrent.TimeUnit
import ua.kpi.energyforecast.rgr.domain.*
import com.google.gson.GsonBuilder
import com.google.gson.TypeAdapter
import com.google.gson.stream.JsonReader
import com.google.gson.stream.JsonWriter
import com.google.gson.stream.JsonToken

// Nullable transport fields are checked before entering the domain or a Room transaction.
data class RemoteReading(val date: String?, val kwh: Double?)
data class RemoteBatch(val objectId: String?, val simulated: Boolean?, val readings: List<RemoteReading?>?)
interface EnergyApi {
    @GET("v1/readings") suspend fun readings(@Query("object_id") objectId: String): RemoteBatch
}
fun energyApi(baseUrl: String = "http://10.0.2.2:8000/"): EnergyApi = Retrofit.Builder()
    .baseUrl(baseUrl)
    .client(OkHttpClient.Builder().connectTimeout(10, TimeUnit.SECONDS).readTimeout(15, TimeUnit.SECONDS).build())
    .addConverterFactory(GsonConverterFactory.create(GsonBuilder()
        .registerTypeAdapter(java.lang.Double::class.java, object:TypeAdapter<Double>() {
            override fun read(input:JsonReader):Double {
                require(input.peek()==JsonToken.NUMBER) { "API: kwh має бути числом JSON." }
                return input.nextDouble()
            }
            override fun write(output:JsonWriter,value:Double?) { output.value(value) }
        }).create())).build().create(EnergyApi::class.java)

fun RemoteBatch.validated(obj: EnergyObject): List<EnergyReading> {
    require(objectId == obj.id && simulated == true) { "Невідповідний об’єкт або непозначені демонстраційні дані API." }
    val rows = requireNotNull(readings) { "Відсутній масив readings." }
    require(rows.size in 1..ReadingFiles.MAX_READINGS) { "Некоректна кількість показників API." }
    return rows.map { row ->
        requireNotNull(row) { "Порожній запис API." }
        EnergyReading(obj.name, readingDate(requireNotNull(row.date) { "Відсутня дата API." }),
            requireNotNull(row.kwh) { "Відсутнє споживання API." })
    }.also { require(it.distinctBy { r -> r.key }.size == it.size) { "API містить повторні дати." } }
}
