package app.scalebration

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.material3.MaterialTheme
import androidx.lifecycle.compose.collectAsStateWithLifecycle

class MainActivity : ComponentActivity() {

    private val viewModel: RecorderViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            MaterialTheme {
                RecorderScreen(
                    state = viewModel.state.collectAsStateWithLifecycle().value,
                    onStart = viewModel::start,
                    onStop = viewModel::stop,
                )
            }
        }
    }

    override fun onStop() {
        super.onStop()
        // Android withholds sensor data from background apps, so save now instead of leaving a gap.
        if (!isChangingConfigurations) viewModel.stop()
    }
}
