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
import app.scalebration.scale.BookooScale
import app.scalebration.scale.ScaleState
import app.scalebration.scale.ScaleStatus
import kotlin.math.roundToInt

/** Shows the scale's weight at the bottom of the screen. Asks once for the Bluetooth permission. */
@Composable
fun ScaleBar(state: ScaleState, onPermissionGranted: () -> Unit, onTare: () -> Unit) {
    val permissionRequest = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions(),
    ) { onPermissionGranted() }
    var hasAsked by rememberSaveable { mutableStateOf(false) }
    val needsPermission = state.status == ScaleStatus.NO_PERMISSION
    LaunchedEffect(needsPermission) {
        if (needsPermission && !hasAsked) {
            hasAsked = true
            permissionRequest.launch(BookooScale.PERMISSIONS)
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
            val weight = state.weightGrams
            if (weight != null) {
                Text(
                    // Rounding to whole tenths first avoids "-0.0".
                    stringResource(R.string.scale_weight, (weight * 10).roundToInt() / 10.0),
                    style = MaterialTheme.typography.displaySmall,
                    modifier = Modifier.weight(1f),
                )
            } else {
                Text(stringResource(state.status.message), modifier = Modifier.weight(1f))
            }
            if (needsPermission) {
                FilledTonalButton({ permissionRequest.launch(BookooScale.PERMISSIONS) }) {
                    Text(stringResource(R.string.scale_allow))
                }
            } else {
                FilledTonalButton(onTare, enabled = state.status == ScaleStatus.CONNECTED) {
                    Text(stringResource(R.string.scale_tare))
                }
            }
        }
    }
}

private val ScaleStatus.message: Int
    get() = when (this) {
        ScaleStatus.NO_PERMISSION -> R.string.scale_no_permission
        ScaleStatus.BLUETOOTH_OFF -> R.string.scale_bluetooth_off
        ScaleStatus.SEARCHING -> R.string.scale_searching
        ScaleStatus.CONNECTED -> R.string.scale_connected
    }
