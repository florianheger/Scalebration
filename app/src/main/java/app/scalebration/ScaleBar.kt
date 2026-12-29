package app.scalebration

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import app.scalebration.brew.formatTenths
import app.scalebration.scale.BookooScale
import app.scalebration.scale.ScaleState
import app.scalebration.scale.ScaleStatus

/**
 * Shows the scale's state at the bottom of the screen, and the weight if [showWeight] is set.
 * [isUsed] is false after the user has disconnected the scale in the settings.
 * Asks once for the Bluetooth permission.
 */
@Composable
fun ScaleBar(state: ScaleState, isUsed: Boolean, showWeight: Boolean, onConnect: () -> Unit, onTare: () -> Unit) {
    val askPermission = rememberScalePermission(onConnect)
    var hasAsked by rememberSaveable { mutableStateOf(false) }
    val needsPermission = isUsed && state.status == ScaleStatus.NO_PERMISSION
    LaunchedEffect(needsPermission) {
        if (needsPermission && !hasAsked) {
            hasAsked = true
            askPermission()
        }
    }

    Surface(color = MaterialTheme.colorScheme.surfaceContainerHigh) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 24.dp, vertical = 12.dp)
                .heightIn(min = 56.dp),
            horizontalArrangement = Arrangement.spacedBy(16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            val weight = state.weightGrams.takeIf { showWeight }
            if (weight != null) {
                Text(
                    stringResource(R.string.scale_weight, formatTenths(weight)),
                    style = MaterialTheme.typography.displaySmall,
                    modifier = Modifier.weight(1f),
                )
            } else {
                val message = if (isUsed) state.status.message else R.string.scale_disconnected
                Text(stringResource(message), modifier = Modifier.weight(1f))
            }
            when {
                needsPermission -> FilledTonalButton(askPermission) { Text(stringResource(R.string.scale_allow)) }
                !isUsed -> FilledTonalButton(onConnect) { Text(stringResource(R.string.scale_connect)) }
                else -> FilledTonalButton(onTare, enabled = state.status == ScaleStatus.CONNECTED) {
                    Text(stringResource(R.string.scale_tare))
                }
            }
        }
    }
}

/** Returns a function that asks for the Bluetooth permission; [onAnswered] is called after the answer. */
@Composable
fun rememberScalePermission(onAnswered: () -> Unit): () -> Unit {
    val request = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { onAnswered() }
    return { request.launch(BookooScale.PERMISSIONS) }
}

val ScaleStatus.message: Int
    get() = when (this) {
        ScaleStatus.NO_PERMISSION -> R.string.scale_no_permission
        ScaleStatus.BLUETOOTH_OFF -> R.string.scale_bluetooth_off
        ScaleStatus.SEARCHING -> R.string.scale_searching
        ScaleStatus.CONNECTED -> R.string.scale_connected
    }
