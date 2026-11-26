package ua.kpi.doctrack

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import ua.kpi.doctrack.data.local.DocTrackDatabase
import ua.kpi.doctrack.data.local.RoomRecordRepository
import ua.kpi.doctrack.ui.DocTrackApp
import ua.kpi.doctrack.ui.RecordsViewModel
import ua.kpi.doctrack.ui.theme.DocTrackTheme

class MainActivity : ComponentActivity() {
    private val recordsViewModel: RecordsViewModel by viewModels {
        viewModelFactory {
            initializer {
                val database = DocTrackDatabase.getInstance(applicationContext)
                RecordsViewModel(RoomRecordRepository(database))
            }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        setContent {
            DocTrackTheme {
                DocTrackApp(recordsViewModel)
            }
        }
    }
}
