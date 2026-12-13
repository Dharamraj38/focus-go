package com.example

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.model.SessionType
import com.example.timer.AppVisibility
import com.example.ui.screens.MainAppScaffold
import com.example.ui.theme.MyApplicationTheme
import com.example.ui.viewmodel.PomodoroViewModel

class MainActivity : ComponentActivity() {
  private val viewModel: PomodoroViewModel by viewModels()

  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    enableEdgeToEdge()
    if (savedInstanceState == null) {
      handleShortcutIntent(intent)
    }
    setContent {
      val uiState by viewModel.uiState.collectAsStateWithLifecycle()
      MyApplicationTheme(
        palette = uiState.selectedPalette,
        themeMode = uiState.selectedThemeMode
      ) {
        MainAppScaffold(viewModel = viewModel)
      }
    }
  }

  override fun onNewIntent(intent: Intent) {
    super.onNewIntent(intent)
    setIntent(intent)
    handleShortcutIntent(intent)
  }

  override fun onStart() {
    super.onStart()
    AppVisibility.isForeground = true
    viewModel.onAppVisible()
  }

  override fun onStop() {
    super.onStop()
    AppVisibility.isForeground = false
    viewModel.onAppBackgrounded()
  }

  /** Launcher shortcuts ("Start focus" / "Start break"). */
  private fun handleShortcutIntent(intent: Intent?) {
    when (intent?.action) {
      ACTION_START_FOCUS -> viewModel.startPhase(SessionType.FOCUS)
      ACTION_START_BREAK -> viewModel.startPhase(SessionType.SHORT_BREAK)
    }
  }

  companion object {
    const val ACTION_START_FOCUS = "com.example.action.START_FOCUS"
    const val ACTION_START_BREAK = "com.example.action.START_BREAK"
  }
}
