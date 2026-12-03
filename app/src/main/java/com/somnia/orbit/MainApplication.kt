package com.somnia.orbit

import android.app.Application
import android.util.Log
import com.somnia.orbit.core.di.AppContainer
import com.somnia.orbit.core.di.DefaultAppContainer
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

private const val LOG_TAG = "MainApplication"

/**
 * Application entry point owning the singleton [AppContainer] and initial seed bootstrap.
 */
class MainApplication : Application() {

    lateinit var container: AppContainer
        private set

    private lateinit var appScope: CoroutineScope

    override fun onCreate() {
        super.onCreate()
        container = DefaultAppContainer(this)
        appScope = CoroutineScope(SupervisorJob() + container.dispatchers.io)
        appScope.launch {
            try {
                container.sanctuaryRepository.ensureSeedData()
            } catch (exception: Exception) {
                Log.e(LOG_TAG, "Failed seeding initial sleep sanctuary records.", exception)
            }
        }
    }

    override fun onTerminate() {
        container.soundController.release()
        super.onTerminate()
    }
}
