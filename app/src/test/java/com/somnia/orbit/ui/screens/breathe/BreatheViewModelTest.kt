package com.somnia.orbit.ui.screens.breathe

import com.somnia.orbit.domain.model.BreathPhase
import com.somnia.orbit.domain.model.BreathingStateCalculator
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
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class BreatheViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    @Test
    fun `switching protocols and starting emits inhale cue and resets cleanly`() = runTest {
        val soundController = FakeSleepSoundController()
        val prefsRepo = FakePreferencesRepository()
        val viewModel = BreatheViewModel(soundController, prefsRepo)

        val collectJob = backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            viewModel.uiState.collect()
        }

        val boxProtocol = BreathingStateCalculator.PROTOCOLS.first { it.id == "box" }
        viewModel.selectProtocol(boxProtocol)
        assertEquals("box", viewModel.uiState.value.selectedProtocol.id)
        assertFalse(viewModel.uiState.value.isRunning)

        viewModel.toggleStartPause()
        assertTrue(viewModel.uiState.value.isRunning)
        assertTrue(soundController.triggeredChimes.any { it.first == InteractiveChimeType.BREATH_INHALE })

        viewModel.resetSession()
        assertFalse(viewModel.uiState.value.isRunning)
        assertEquals(BreathPhase.INHALE, viewModel.uiState.value.moment.phase)
        assertEquals(0, viewModel.uiState.value.moment.completedCycles)

        collectJob.cancel()
    }
}
