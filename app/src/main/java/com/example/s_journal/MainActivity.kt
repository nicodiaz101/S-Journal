package com.example.s_journal

import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.getValue
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.s_journal.core.designsystem.theme.OneUiTheme
import com.example.s_journal.domain.model.AppThemeMode
import com.example.s_journal.feature.journals.ManageJournalsDialog
import com.example.s_journal.feature.settings.SettingsPopoverSheet
import com.example.s_journal.feature.trash.TrashContentView
import com.example.s_journal.feature.workspace.JournalWorkspaceScreen
import com.example.s_journal.feature.workspace.WorkspaceViewModel
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Lock highest available display refresh rate (90 Hz on Galaxy Tab S10 FE, 120 Hz on Tab S)
        requestHighestRefreshRate()

        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.auto(Color.TRANSPARENT, Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.auto(Color.TRANSPARENT, Color.TRANSPARENT)
        )

        setContent {
            val workspaceViewModel: WorkspaceViewModel = hiltViewModel()
            val uiState by workspaceViewModel.uiState.collectAsStateWithLifecycle()
            val darkTheme = when (uiState.preferences.appTheme) {
                AppThemeMode.SYSTEM -> isSystemInDarkTheme()
                AppThemeMode.DARK -> true
                AppThemeMode.LIGHT -> false
            }

            OneUiTheme(darkTheme = darkTheme) {
                JournalWorkspaceScreen(
                    viewModel = workspaceViewModel,
                    trashContent = { _, _, _ ->
                        TrashContentView(
                            onRestoredEntry = { workspaceViewModel.refreshActiveEntry() }
                        )
                    },
                    settingsOverlay = { isTablet, onDismiss, _ ->
                        SettingsPopoverSheet(
                            isTablet = isTablet,
                            onDismissRequest = onDismiss
                        )
                    },
                    manageJournalsDialog = { onDismiss ->
                        ManageJournalsDialog(onDismissRequest = onDismiss)
                    }
                )
            }
        }
    }

    private fun requestHighestRefreshRate() {
        val maxRate = display?.supportedModes?.maxOfOrNull { it.refreshRate } ?: return
        val params = window.attributes
        params.preferredRefreshRate = maxRate
        window.attributes = params
    }
}
