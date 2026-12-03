package com.somnia.orbit.ui.screens.sanctuary

import com.somnia.orbit.domain.model.SleepMood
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
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class SanctuaryViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    @Test
    fun `dream journal entry saves, calculates stats, and deletes cleanly`() = runTest {
        val sanctuaryRepo = FakeSleepSanctuaryRepository()
        val soundController = FakeSleepSoundController()
        val viewModel = SanctuaryViewModel(sanctuaryRepo, soundController)

        val collectJob = backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            viewModel.uiState.collect()
        }

        viewModel.openAddDreamSheet()
        viewModel.updateDraftTitle("银河浮岛")
        viewModel.updateDraftNote("伴随潮汐声一觉到天明")
        viewModel.updateDraftDuration(480)
        viewModel.updateDraftStars(5)
        viewModel.updateDraftMood(SleepMood.DEEP_PEACE)
        viewModel.saveDreamLog()

        assertFalse(viewModel.uiState.value.isAddLogSheetOpen)
        assertEquals(1, viewModel.uiState.value.sleepLogs.size)
        assertEquals("银河浮岛", viewModel.uiState.value.sleepLogs.first().dreamTitle)
        assertEquals(8.0f, viewModel.uiState.value.stats.averageDurationHours, 0.01f)

        val savedId = viewModel.uiState.value.sleepLogs.first().id
        viewModel.deleteDreamLog(savedId)
        assertTrue(viewModel.uiState.value.sleepLogs.isEmpty())

        collectJob.cancel()
    }
}
