package ua.kpi.doctrack.ui.screens

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import java.io.IOException
import java.time.DateTimeException
import kotlinx.coroutines.launch
import org.json.JSONException
import ua.kpi.doctrack.BuildConfig
import ua.kpi.doctrack.R
import ua.kpi.doctrack.data.remote.DocTrackApi
import ua.kpi.doctrack.data.remote.ServerHttpException
import ua.kpi.doctrack.data.remote.serverOrigin
import ua.kpi.doctrack.model.DocumentRecord
import ua.kpi.doctrack.model.RecordCurrency
import ua.kpi.doctrack.model.RecordType
import java.math.BigDecimal
import ua.kpi.doctrack.model.RecordDates
import java.time.LocalDate

private const val DEMO_ID = "doctrack-demo-invoice"

@Composable
fun ServerScreen(modifier: Modifier = Modifier) {
    var address by rememberSaveable {
        mutableStateOf(if (BuildConfig.DEBUG) "http://127.0.0.1:8000" else "")
    }
    var paid by rememberSaveable { mutableStateOf(false) }
    var result by remember { mutableStateOf<DocumentRecord?>(null) }
    var message by remember { mutableStateOf<Int?>(null) }
    var busy by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    val demo = DocumentRecord(
        id = DEMO_ID,
        title = stringResource(R.string.server_demo_bill),
        type = RecordType.BILL,
        deadline = LocalDate.of(2026, 12, 31),
        amountMinor = 42_500L,
        currency = RecordCurrency.UAH,
        isPaid = paid
    )

    fun perform(@StringRes success: Int, request: suspend (DocTrackApi) -> DocumentRecord?) {
        val origin = try {
            serverOrigin(address, BuildConfig.DEBUG)
        } catch (_: IllegalArgumentException) {
            result = null
            message = R.string.server_invalid_address
            return
        }
        busy = true
        result = null
        message = R.string.server_working
        scope.launch {
            try {
                result = request(DocTrackApi(origin))
                message = success
            } catch (error: ServerHttpException) {
                message = when (error.status) {
                    404 -> R.string.server_missing
                    422 -> R.string.server_rejected
                    503 -> R.string.server_storage_unavailable
                    else -> R.string.server_error
                }
            } catch (_: IOException) {
                message = R.string.server_unreachable
            } catch (_: JSONException) {
                message = R.string.server_bad_response
            } catch (_: DateTimeException) {
                message = R.string.server_bad_response
            } catch (_: IllegalArgumentException) {
                message = R.string.server_bad_response
            } finally {
                busy = false
            }
        }
    }

    val paidLabel = stringResource(R.string.record_paid)
    Column(
        modifier = modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(
            text = stringResource(R.string.server_empty_title),
            modifier = Modifier.semantics { heading() },
            style = MaterialTheme.typography.headlineSmall
        )
        Text(stringResource(R.string.server_demo_description))
        OutlinedTextField(
            value = address,
            onValueChange = { address = it; result = null; message = null },
            modifier = Modifier.fillMaxWidth(),
            label = { Text(stringResource(R.string.server_address)) },
            singleLine = true,
            enabled = !busy
        )
        OutlinedButton(
            enabled = !busy,
            onClick = { perform(R.string.server_online) { it.checkHealth(); null } }
        ) {
            Text(stringResource(R.string.server_check))
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            Checkbox(
                checked = paid,
                onCheckedChange = { paid = it },
                enabled = !busy,
                modifier = Modifier.semantics {
                    contentDescription = paidLabel
                }
            )
            Text(paidLabel)
        }
        Button(
            enabled = !busy,
            onClick = { perform(R.string.server_sent) { it.send(demo) } }
        ) {
            Text(stringResource(R.string.server_send))
        }
        OutlinedButton(
            enabled = !busy,
            onClick = { perform(R.string.server_loaded) { it.load(DEMO_ID) } }
        ) {
            Text(stringResource(R.string.server_load))
        }
        message?.let {
            Text(stringResource(it), modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite })
        }
        result?.let { record ->
            Text(record.title, style = MaterialTheme.typography.titleMedium)
            Text(stringResource(R.string.server_result_id, record.id))
            Text(stringResource(R.string.record_pay_until, record.deadline.format(RecordDates.formatter)))
            val amount = record.amountMinor
            val currency = record.currency
            if (amount != null && currency != null) {
                Text(stringResource(R.string.details_amount, BigDecimal.valueOf(amount, 2).toPlainString() + " " + currency.name))
            }
            Text(stringResource(if (record.isPaid) R.string.record_paid else R.string.record_unpaid))
        }
    }
}
