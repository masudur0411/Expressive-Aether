package com.expressiveaether.app.ui.components

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.expressiveaether.app.BuildConfig
import com.expressiveaether.app.data.AppUpdateRepository
import kotlinx.coroutines.launch

private sealed interface UpdateUiState {
    data object Idle : UpdateUiState
    data object Checking : UpdateUiState
    data object UpToDate : UpdateUiState
    data object CheckFailed : UpdateUiState
    data class Available(val info: AppUpdateRepository.ReleaseInfo) : UpdateUiState
    data class Downloading(val info: AppUpdateRepository.ReleaseInfo) : UpdateUiState
    data class PermissionNeeded(val info: AppUpdateRepository.ReleaseInfo) : UpdateUiState
    data class Error(val message: String) : UpdateUiState
}

/**
 * Drives the whole in-app update flow (check → prompt → download → install)
 * and renders its dialogs.
 *
 * @param autoCheck when true, runs a throttled background check once on first
 *   composition and prompts only for a newer, non-skipped version.
 * @param manualCheckSignal increment this value to run a manual check
 *   (manual checks ignore the throttle and also report "up to date").
 */
@Composable
fun AppUpdateFlow(
    autoCheck: Boolean = false,
    manualCheckSignal: Int = 0
) {
    if (BuildConfig.IS_PLAY_DISTRIBUTION) return
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var state by remember { mutableStateOf<UpdateUiState>(UpdateUiState.Idle) }
    var downloadProgress by remember { mutableFloatStateOf(0f) }
    var handledSignal by remember { mutableIntStateOf(manualCheckSignal) }

    fun runCheck(manual: Boolean) {
        if (state is UpdateUiState.Checking || state is UpdateUiState.Downloading) return
        if (manual) {
            state = UpdateUiState.Checking
        }
        scope.launch {
            when (val result = AppUpdateRepository.checkForUpdate(context, manual)) {
                is AppUpdateRepository.CheckResult.UpdateAvailable -> {
                    if (manual || AppUpdateRepository.shouldAutoPromptForContext(context, result.info)) {
                        state = UpdateUiState.Available(result.info)
                    } else {
                        state = UpdateUiState.Idle
                    }
                }
                AppUpdateRepository.CheckResult.UpToDate -> {
                    state = if (manual) UpdateUiState.UpToDate else UpdateUiState.Idle
                }
                AppUpdateRepository.CheckResult.Failed -> {
                    state = if (manual) UpdateUiState.CheckFailed else UpdateUiState.Idle
                }
            }
        }
    }

    fun startDownload(info: AppUpdateRepository.ReleaseInfo) {
        downloadProgress = 0f
        state = UpdateUiState.Downloading(info)
        scope.launch {
            val file = AppUpdateRepository.downloadApk(context, info) { progress ->
                downloadProgress = progress
            }
            if (file == null) {
                state = UpdateUiState.Error(
                    "The update could not be downloaded. Check your connection and try again."
                )
                return@launch
            }
            if (!AppUpdateRepository.canInstallPackages(context)) {
                state = UpdateUiState.PermissionNeeded(info)
                return@launch
            }
            state = if (AppUpdateRepository.installApk(context, file)) {
                UpdateUiState.Idle
            } else {
                UpdateUiState.Error(
                    "This update can't be installed over the current version — " +
                        "please uninstall the test version first."
                )
            }
        }
    }

    LaunchedEffect(Unit) {
        if (autoCheck) runCheck(manual = false)
    }
    LaunchedEffect(manualCheckSignal) {
        if (manualCheckSignal != handledSignal) {
            handledSignal = manualCheckSignal
            runCheck(manual = true)
        }
    }

    when (val s = state) {
        UpdateUiState.Idle -> Unit

        UpdateUiState.Checking -> {
            AlertDialog(
                onDismissRequest = { state = UpdateUiState.Idle },
                title = { Text("Checking for updates") },
                text = {
                    Column {
                        CircularProgressIndicator()
                        Spacer(modifier = Modifier.height(12.dp))
                        Text("Looking for the latest release on GitHub…")
                    }
                },
                confirmButton = {
                    TextButton(onClick = { state = UpdateUiState.Idle }) { Text("Cancel") }
                }
            )
        }

        UpdateUiState.UpToDate -> {
            AlertDialog(
                onDismissRequest = { state = UpdateUiState.Idle },
                title = { Text("You're up to date") },
                text = {
                    Text(
                        "Expressive Aether v${AppUpdateRepository.installedVersionName(context)} " +
                            "is the latest version."
                    )
                },
                confirmButton = {
                    TextButton(onClick = { state = UpdateUiState.Idle }) { Text("OK") }
                }
            )
        }

        UpdateUiState.CheckFailed -> {
            AlertDialog(
                onDismissRequest = { state = UpdateUiState.Idle },
                title = { Text("Couldn't check for updates") },
                text = { Text("Check your internet connection and try again.") },
                confirmButton = {
                    TextButton(onClick = { state = UpdateUiState.Idle }) { Text("OK") }
                }
            )
        }

        is UpdateUiState.Available -> {
            val info = s.info
            val notes = info.notes.replace("\r", "").trim()
            AlertDialog(
                onDismissRequest = {
                    AppUpdateRepository.markVersionDeferred(context, info.version)
                    state = UpdateUiState.Idle
                },
                title = { Text("Update available — v${info.version}") },
                text = {
                    Column {
                        Text(
                            if (notes.isBlank()) {
                                "A new version of Expressive Aether is ready to download."
                            } else if (notes.length > 400) {
                                notes.take(400).trimEnd() + "…"
                            } else {
                                notes
                            }
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        TextButton(
                            onClick = {
                                AppUpdateRepository.markVersionSkipped(context, info.version)
                                state = UpdateUiState.Idle
                            }
                        ) { Text("Skip this version") }
                    }
                },
                confirmButton = {
                    TextButton(onClick = { startDownload(info) }) { Text("Update now") }
                },
                dismissButton = {
                    TextButton(
                        onClick = {
                            AppUpdateRepository.markVersionDeferred(context, info.version)
                            state = UpdateUiState.Idle
                        }
                    ) { Text("Later") }
                }
            )
        }

        is UpdateUiState.Downloading -> {
            val percent = (downloadProgress * 100).toInt()
            AlertDialog(
                onDismissRequest = { /* download in progress — not dismissable */ },
                title = { Text("Downloading update") },
                text = {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        Text("Downloading Expressive Aether v${s.info.version}… $percent%")
                        Spacer(modifier = Modifier.height(12.dp))
                        LinearProgressIndicator(
                            progress = { downloadProgress },
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                },
                confirmButton = {}
            )
        }

        is UpdateUiState.PermissionNeeded -> {
            AlertDialog(
                onDismissRequest = { state = UpdateUiState.Idle },
                title = { Text("One more step") },
                text = {
                    Text(
                        "Android needs your permission once before the app can install " +
                            "updates itself. Open Settings, turn on \"Allow from this source\", " +
                            "then come back and tap Update again — the download is already saved."
                    )
                },
                confirmButton = {
                    TextButton(
                        onClick = {
                            AppUpdateRepository.openUnknownSourcesSettings(context)
                            state = UpdateUiState.Idle
                        }
                    ) { Text("Open Settings") }
                },
                dismissButton = {
                    TextButton(onClick = { state = UpdateUiState.Idle }) { Text("Cancel") }
                }
            )
        }

        is UpdateUiState.Error -> {
            AlertDialog(
                onDismissRequest = { state = UpdateUiState.Idle },
                title = { Text("Update failed") },
                text = { Text(s.message) },
                confirmButton = {
                    TextButton(onClick = { state = UpdateUiState.Idle }) { Text("OK") }
                }
            )
        }
    }
}
