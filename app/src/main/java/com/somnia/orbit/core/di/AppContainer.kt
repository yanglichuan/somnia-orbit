package com.somnia.orbit.core.di

import android.content.Context
import androidx.room.Room
import com.somnia.orbit.audio.AndroidAudioEngineController
import com.somnia.orbit.core.common.DefaultDispatcherProvider
import com.somnia.orbit.core.common.DispatcherProvider
import com.somnia.orbit.data.local.SomniaDatabase
import com.somnia.orbit.data.preferences.DataStorePreferencesRepository
import com.somnia.orbit.data.repository.RoomSleepSanctuaryRepository
import com.somnia.orbit.domain.repository.PreferencesRepository
import com.somnia.orbit.domain.repository.SleepSanctuaryRepository
import com.somnia.orbit.domain.repository.SleepSoundController

/**
 * Application-scoped dependency graph contract for manual dependency injection.
 */
interface AppContainer {
    val dispatchers: DispatcherProvider
    val preferencesRepository: PreferencesRepository
    val soundController: SleepSoundController
    val sanctuaryRepository: SleepSanctuaryRepository
}

/**
 * Default production [AppContainer] instantiating application-scoped singletons lazily.
 */
class DefaultAppContainer(context: Context) : AppContainer {

    private val appContext: Context = context.applicationContext

    override val dispatchers: DispatcherProvider by lazy {
        DefaultDispatcherProvider()
    }

    override val preferencesRepository: PreferencesRepository by lazy {
        DataStorePreferencesRepository(appContext)
    }

    private val database: SomniaDatabase by lazy {
        Room.databaseBuilder(
            appContext,
            SomniaDatabase::class.java,
            "somnia_orbit.db"
        ).build()
    }

    override val soundController: SleepSoundController by lazy {
        AndroidAudioEngineController(
            context = appContext,
            preferencesRepository = preferencesRepository,
            dispatchers = dispatchers
        )
    }

    override val sanctuaryRepository: SleepSanctuaryRepository by lazy {
        RoomSleepSanctuaryRepository(
            sleepLogDao = database.sleepLogDao(),
            customPresetDao = database.customPresetDao(),
            preferencesRepository = preferencesRepository,
            dispatchers = dispatchers
        )
    }
}
