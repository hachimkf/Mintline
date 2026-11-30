package com.example.mintline

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.mintline.notifications.MatchNotificationManager
import com.example.mintline.theme.MintlineTheme
import com.example.mintline.ui.main.MainScreenViewModel

class MainActivity : ComponentActivity() {

  private var initialMatchId by mutableStateOf<String?>(null)
  private var openLineup by mutableStateOf(false)
  private var initialLeague by mutableStateOf("all")

  private val requestPermissionLauncher = registerForActivityResult(
    ActivityResultContracts.RequestPermission()
  ) { _ -> }

  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)

    enableEdgeToEdge()
    MatchNotificationManager.createNotificationChannel(this)

    // Request notification permission on Android 13+
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
      if (ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS)
        != PackageManager.PERMISSION_GRANTED) {
        requestPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
      }
    }

    initialMatchId = intent?.getStringExtra("nav_match_id")
    openLineup = intent?.getBooleanExtra("nav_lineup", false) ?: false
    initialLeague = intent?.getStringExtra("nav_league_id") ?: "all"

    setContent {
      val viewModel: MainScreenViewModel = viewModel()
      val state by viewModel.uiState.collectAsStateWithLifecycle()

      LaunchedEffect(initialMatchId, openLineup) {
        initialMatchId?.takeIf { it.isNotBlank() }?.let { viewModel.openMatchDetail(it, initialLeague, openLineup) }
      }

      MintlineTheme(themeMode = state.themeMode, reducedMotion = state.reducedMotion) {
        Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
          MainNavigation(viewModel)
        }
      }
    }
  }

  override fun onResume() {
    super.onResume()
    MatchNotificationManager.restoreReminders(this)
  }

  override fun onNewIntent(intent: Intent) {
    super.onNewIntent(intent)
    setIntent(intent)
    initialMatchId = intent.getStringExtra("nav_match_id")
    openLineup = intent.getBooleanExtra("nav_lineup", false)
    initialLeague = intent.getStringExtra("nav_league_id") ?: "all"
  }
}
