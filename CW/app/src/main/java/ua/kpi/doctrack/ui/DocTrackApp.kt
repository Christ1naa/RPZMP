package ua.kpi.doctrack.ui

import android.net.Uri
import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Icon
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavType
import androidx.navigation.navArgument
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import ua.kpi.doctrack.R
import ua.kpi.doctrack.model.DocumentRecord
import ua.kpi.doctrack.ui.screens.DeadlinesScreen
import ua.kpi.doctrack.ui.screens.RecordFormScreen
import ua.kpi.doctrack.ui.screens.RecordDetailsScreen
import ua.kpi.doctrack.ui.screens.RecordsScreen
import ua.kpi.doctrack.ui.screens.ServerScreen

private const val RECORD_NEW_ROUTE = "record_new"
private const val RECORD_EDIT_ROUTE = "record_edit/{recordId}"
private const val RECORD_DETAILS_ROUTE = "record_details/{recordId}"

private enum class TopLevelDestination(
    val route: String,
    @param:StringRes val labelRes: Int,
    @param:DrawableRes val iconRes: Int
) {
    RECORDS("records", R.string.nav_records, R.drawable.ic_records),
    DEADLINES("deadlines", R.string.nav_deadlines, R.drawable.ic_deadlines),
    SERVER("server", R.string.nav_server, R.drawable.ic_server)
}

@Composable
fun DocTrackApp(viewModel: RecordsViewModel) {
    val navController = rememberNavController()
    val today by rememberCurrentDate()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route
    val recordsState by viewModel.records.collectAsStateWithLifecycle()

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        bottomBar = {
            if (TopLevelDestination.entries.any { it.route == currentRoute }) {
                NavigationBar {
                    TopLevelDestination.entries.forEach { destination ->
                        val label = stringResource(destination.labelRes)

                        NavigationBarItem(
                            selected = currentRoute == destination.route,
                            onClick = {
                                navController.navigate(destination.route) {
                                    popUpTo(
                                        navController.graph.findStartDestination().id
                                    ) {
                                        saveState = true
                                    }
                                    launchSingleTop = true
                                    restoreState = true
                                }
                            },
                            icon = {
                                Icon(
                                    painter = painterResource(destination.iconRes),
                                    contentDescription = null
                                )
                            },
                            label = {
                                Text(text = label)
                            }
                        )
                    }
                }
            }
        }
    ) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = TopLevelDestination.RECORDS.route,
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            composable(TopLevelDestination.RECORDS.route) {
                WithRecords(recordsState, viewModel::reload) { records ->
                    RecordsScreen(
                        records = records,
                        today = today,
                        onAddRecord = {
                            navController.navigate(RECORD_NEW_ROUTE) { launchSingleTop = true }
                        },
                        onRecordClick = { record ->
                            navController.navigate("record_details/${Uri.encode(record.id)}") {
                                launchSingleTop = true
                            }
                        }
                    )
                }
            }

            composable(
                route = RECORD_DETAILS_ROUTE,
                arguments = listOf(
                    navArgument("recordId") {
                        type = NavType.StringType
                    }
                )
            ) { entry ->
                WithRecords(recordsState, viewModel::reload) { records ->
                    val recordId = entry.arguments?.getString("recordId")
                    val record = records.find { it.id == recordId }
                    RecordDetailsScreen(
                        record = record,
                        today = today,
                        onBack = { navController.popBackStack() },
                        onEdit = {
                            if (record != null) {
                                navController.navigate("record_edit/${Uri.encode(record.id)}") {
                                    launchSingleTop = true
                                }
                            }
                        }
                    )
                }
            }

            composable(RECORD_NEW_ROUTE) { entry ->
                PersistedRecordForm(
                    formId = entry.id,
                    record = null,
                    viewModel = viewModel,
                    onClose = {
                        if (navController.currentBackStackEntry == entry) navController.popBackStack()
                    },
                )
            }

            composable(
                route = RECORD_EDIT_ROUTE,
                arguments = listOf(navArgument("recordId") { type = NavType.StringType })
            ) { entry ->
                WithRecords(recordsState, viewModel::reload) { records ->
                    val recordId = entry.arguments?.getString("recordId")
                    val record = records.find { it.id == recordId }
                    if (record == null) {
                        RecordDetailsScreen(
                            record = null,
                            today = today,
                            onBack = { navController.popBackStack() },
                            onEdit = {}
                        )
                    } else {
                        PersistedRecordForm(
                            formId = entry.id,
                            record = record,
                            viewModel = viewModel,
                            onClose = {
                                if (navController.currentBackStackEntry == entry) navController.popBackStack()
                            }
                        )
                    }
                }
            }

            composable(TopLevelDestination.DEADLINES.route) {
                WithRecords(recordsState, viewModel::reload) { records ->
                    DeadlinesScreen(
                        records = records,
                        today = today,
                        onRecordClick = { record ->
                            navController.navigate("record_details/${Uri.encode(record.id)}") {
                                launchSingleTop = true
                            }
                        }
                    )
                }
            }

            composable(TopLevelDestination.SERVER.route) {
                ServerScreen()
            }
        }
    }
}

@Composable
private fun WithRecords(
    state: RecordsUiState,
    onRetry: () -> Unit,
    content: @Composable (List<DocumentRecord>) -> Unit
) {
    when (state) {
        is RecordsUiState.Ready -> content(state.records)
        RecordsUiState.Loading, RecordsUiState.Failed -> Column(
            modifier = Modifier.fillMaxSize().padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterVertically)
        ) {
            if (state == RecordsUiState.Loading) {
                CircularProgressIndicator()
                Text(stringResource(R.string.records_loading))
            } else {
                Text(stringResource(R.string.records_load_error))
                Button(onClick = onRetry) { Text(stringResource(R.string.records_retry)) }
            }
        }
    }
}

@Composable
private fun PersistedRecordForm(
    formId: String,
    record: DocumentRecord?,
    viewModel: RecordsViewModel,
    onClose: () -> Unit
) {
    val currentSave by viewModel.saveState.collectAsStateWithLifecycle()
    val save = currentSave?.takeIf { it.formId == formId }
    LaunchedEffect(save) {
        if (save is RecordSaveState.Saved) {
            onClose()
            viewModel.clearSaveState(formId)
        }
    }
    RecordFormScreen(
        record = record,
        onSave = { viewModel.save(formId, it, isNew = record == null) },
        onCancel = {
            viewModel.clearSaveState(formId)
            onClose()
        },
        isSaving = save is RecordSaveState.Saving || save is RecordSaveState.Saved,
        saveFailed = save is RecordSaveState.Failed
    )
}

