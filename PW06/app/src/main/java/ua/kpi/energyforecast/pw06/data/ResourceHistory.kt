package ua.kpi.energyforecast.pw06.data

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.runningFold
import kotlinx.coroutines.flow.stateIn
import ua.kpi.energyforecast.pw06.domain.ResourceSample
import ua.kpi.energyforecast.pw06.domain.appendSample

internal fun Flow<ResourceSample>.shareResourceHistory(scope: CoroutineScope) =
    runningFold(emptyList<ResourceSample>()) { history, sample -> history.appendSample(sample) }
        .stateIn(scope, SharingStarted.WhileSubscribed(0, 0), emptyList())
