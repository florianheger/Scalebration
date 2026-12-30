package app.scalebration

import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.runtime.CompositionLocalProvider
import app.scalebration.brew.BrewViewModel
import app.scalebration.brew.BrewsViewModel
import app.scalebration.entries.EntriesViewModel
import app.scalebration.entries.ImageStore
import app.scalebration.entries.LocalImageStore
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject

@AndroidEntryPoint
class MainActivity : ComponentActivity() {

    private val viewModel: BrewViewModel by viewModels()
    private val entriesViewModel: EntriesViewModel by viewModels()
    private val brewsViewModel: BrewsViewModel by viewModels()

    @Inject lateinit var images: ImageStore

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // The icons in the system bars are dark on light and light on dark.
        val barStyle = SystemBarStyle.auto(Color.TRANSPARENT, Color.TRANSPARENT)
        enableEdgeToEdge(statusBarStyle = barStyle, navigationBarStyle = barStyle)
        // Lists scroll behind Android's three buttons; without them, this changes nothing.
        window.isNavigationBarContrastEnforced = true
        setContent {
            ScalebrationTheme {
                CompositionLocalProvider(LocalImageStore provides images) {
                    AppScreen(viewModel, entriesViewModel, brewsViewModel)
                }
            }
        }
    }

    override fun onStart() {
        super.onStart()
        viewModel.onAppVisible()
    }

    override fun onStop() {
        super.onStop()
        if (!isChangingConfigurations) viewModel.onAppHidden()
    }
}
