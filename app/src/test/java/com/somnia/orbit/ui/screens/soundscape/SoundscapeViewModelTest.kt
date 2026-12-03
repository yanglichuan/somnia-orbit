package com.somnia.orbit.ui.screens.soundscape

import com.somnia.orbit.domain.model.CuratedSoundScenes
import com.somnia.orbit.domain.model.SoundCategory
import com.somnia.orbit.domain.model.SoundChannelId
import com.somnia.orbit.testutil.FakePreferencesRepository
import com.somnia.orbit.testutil.FakeSleepSanctuaryRepository
import com.somnia.orbit.testutil.FakeSleepSoundController
import com.somnia.orbit.testutil.MainDispatcherRule
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class SoundscapeViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    @Test
    fun `category filter and custom preset saving work with validation`() = runTest {
        val soundController = FakeSleepSoundController()
        val sanctuaryRepo = FakeSleepSanctuaryRepository()
        val prefsRepo = FakePreferencesRepository()
        val viewModel = SoundscapeViewModel(soundController, sanctuaryRepo, prefsRepo)

        val collectJob = backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            viewModel.uiState.collect()
        }

        // Category filter narrows visible channels
        viewModel.selectCategory(SoundCategory.TONAL)
        assertTrue(viewModel.uiState.value.visibleChannels.all { it.id.category == SoundCategory.TONAL })

        // Applying preset enables playback and updates active scene
        val fjord = CuratedSoundScenes.ALL[1]
        viewModel.applyPreset(fjord)
        assertTrue(viewModel.uiState.value.playback.isPlaying)
        assertEquals(fjord.id, viewModel.uiState.value.playback.activeSceneId)

        // Blank preset name fails validation
        viewModel.openSaveDialog()
        viewModel.confirmSaveCustomPreset()
        assertNotNull(viewModel.uiState.value.savePresetError)
        assertTrue(viewModel.uiState.value.isSaveDialogOpen)

        // Valid preset saves and prepends into presets list
        viewModel.updateSaveDraftName("极光小筑")
        viewModel.confirmSaveCustomPreset()
        assertFalse(viewModel.uiState.value.isSaveDialogOpen)
        assertTrue(viewModel.uiState.value.presets.any { it.name == "极光小筑" && it.isCustom })

        // Channel volume & pan updates propagate to snapshot
        viewModel.updateChannelVolume(SoundChannelId.SOFT_RAIN, 0.8f)
        viewModel.updateChannelPan(SoundChannelId.SOFT_RAIN, -0.4f)
        val rain = viewModel.uiState.value.playback.channels.first { it.id == SoundChannelId.SOFT_RAIN }
        assertEquals(0.8f, rain.volume, 0.001f)
        assertEquals(-0.4f, rain.pan, 0.001f)

        collectJob.cancel()
    }
}
