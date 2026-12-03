package com.somnia.orbit.ui.screens.driftlab

import com.somnia.orbit.domain.model.InteractiveChimeType
import com.somnia.orbit.testutil.FakePreferencesRepository
import com.somnia.orbit.testutil.FakeSleepSoundController
import com.somnia.orbit.testutil.MainDispatcherRule
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class DriftLabViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    @Test
    fun `releasing worry lantern and counting sheep update counters and play audio chimes`() = runTest {
        val soundController = FakeSleepSoundController()
        val prefsRepo = FakePreferencesRepository()
        val viewModel = DriftLabViewModel(soundController, prefsRepo)

        val collectJob = backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            viewModel.uiState.collect()
        }

        val initialWorries = viewModel.uiState.value.worriesDissolvedTotal
        viewModel.updateWorryDraft("早会压力")
        viewModel.releaseWorryLantern()

        assertEquals(initialWorries + 1, viewModel.uiState.value.worriesDissolvedTotal)
        assertEquals("", viewModel.uiState.value.worryDraft)
        assertEquals("早会压力", viewModel.uiState.value.lastReleasedWorryText)
        assertTrue(soundController.triggeredChimes.any { it.first == InteractiveChimeType.LANTERN_RELEASE })

        val initialSheep = viewModel.uiState.value.sheepCountedTotal
        viewModel.recordSheepJump(0.5f)
        assertEquals(1, viewModel.uiState.value.sessionSheepCount)
        assertEquals(initialSheep + 1, viewModel.uiState.value.sheepCountedTotal)
        assertTrue(soundController.triggeredChimes.any { it.first == InteractiveChimeType.SHEEP_PLUCK })

        viewModel.selectPondInstrument(PondInstrument.STAR_HARP)
        viewModel.triggerWaterDropChime(0.8f)
        assertEquals(PondInstrument.STAR_HARP, viewModel.uiState.value.pondInstrument)
        assertTrue(soundController.triggeredChimes.any { it.first == InteractiveChimeType.HARP_PLUCK })

        collectJob.cancel()
    }
}
