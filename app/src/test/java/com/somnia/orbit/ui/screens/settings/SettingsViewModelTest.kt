package com.somnia.orbit.ui.screens.settings

import com.somnia.orbit.domain.model.ThemeMode
import com.somnia.orbit.testutil.FakePreferencesRepository
import com.somnia.orbit.testutil.FakeSleepSanctuaryRepository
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
class SettingsViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    @Test
    fun `theme, oled, amber shield, and fade duration persist into uiState`() = runTest {
        val prefsRepo = FakePreferencesRepository()
        val sanctuaryRepo = FakeSleepSanctuaryRepository()
        val viewModel = SettingsViewModel(prefsRepo, sanctuaryRepo)

        val collectJob = backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            viewModel.uiState.collect()
        }

        viewModel.selectThemeMode(ThemeMode.LIGHT)
        viewModel.setOledBlackEnabled(true)
        viewModel.setNightAmberEnabled(true)
        viewModel.setHapticsEnabled(false)
        viewModel.setDefaultFadeSeconds(180)

        val state = viewModel.uiState.value
        assertEquals(ThemeMode.LIGHT, state.selectedThemeMode)
        assertTrue(state.isOledBlackEnabled)
        assertTrue(state.isNightAmberEnabled)
        assertFalse(state.isHapticsEnabled)
        assertEquals(180, state.defaultFadeSeconds)

        viewModel.openClearDataDialog()
        assertTrue(viewModel.uiState.value.isConfirmClearDialogOpen)
        viewModel.clearAllDreamData()
        assertFalse(viewModel.uiState.value.isConfirmClearDialogOpen)
        assertEquals(1, sanctuaryRepo.clearLogsCallCount)
        assertNotNull(viewModel.uiState.value.statusBannerMessage)

        collectJob.cancel()
    }

    @Test
    fun `write failure during data clear surfaces friendly error banner`() = runTest {
        val prefsRepo = FakePreferencesRepository().apply { shouldThrowOnWrite = true }
        val sanctuaryRepo = FakeSleepSanctuaryRepository()
        val viewModel = SettingsViewModel(prefsRepo, sanctuaryRepo)

        val collectJob = backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            viewModel.uiState.collect()
        }

        viewModel.clearAllDreamData()
        assertEquals("清理失败，请稍后重试", viewModel.uiState.value.statusBannerMessage)

        collectJob.cancel()
    }
}
