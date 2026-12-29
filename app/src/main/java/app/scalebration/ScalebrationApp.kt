package app.scalebration

import android.app.Application
import app.scalebration.backup.BackupManager
import dagger.hilt.android.HiltAndroidApp
import javax.inject.Inject

@HiltAndroidApp
class ScalebrationApp : Application() {

    @Inject lateinit var backup: BackupManager

    override fun onCreate() {
        super.onCreate()
        backup.start()
    }
}
