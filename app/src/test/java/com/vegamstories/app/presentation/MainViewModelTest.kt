package com.vegamstories.app.presentation

import com.vegamstories.app.domain.model.ContentLanguages
import com.vegamstories.app.domain.model.Language
import com.vegamstories.app.domain.usecase.GetContentLanguagesUseCase
import com.vegamstories.app.domain.usecase.GetThemeModeUseCase
import com.vegamstories.app.domain.usecase.RefreshContentUseCase
import com.vegamstories.app.testutil.FakeContentLanguageRepository
import com.vegamstories.app.testutil.FakeSettingsRepository
import com.vegamstories.app.testutil.FakeStoryRepository
import com.vegamstories.app.testutil.MainDispatcherRule
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

/** The first launch: no language screen while only Telugu is offered, and the mascot intro, once. */
class MainViewModelTest {

    @get:Rule
    val mainDispatcher = MainDispatcherRule()

    private val settings = FakeSettingsRepository()
    private val stories = FakeStoryRepository()

    private fun viewModel(chosenBefore: Boolean = false) = MainViewModel(
        GetThemeModeUseCase(settings),
        GetContentLanguagesUseCase(
            FakeContentLanguageRepository(
                ContentLanguages(all = listOf(Language("te", "Telugu", "తెలుగు")), selected = "te", isChosen = chosenBefore),
            ),
        ),
        settings,
        RefreshContentUseCase(stories),
    )

    @Test
    fun `with only Telugu offered, a first launch opens straight on Home`() {
        assertEquals(false, viewModel().needsStoryLanguage.value)
    }

    @Test
    fun `a first launch plays the intro, and loads the stories meanwhile`() {
        val viewModel = viewModel()
        assertEquals(true, viewModel.showIntro.value)

        viewModel.onIntroStarted()
        assertEquals(1, stories.refreshes.size)
    }

    @Test
    fun `once skipped or played, the intro isn't shown again`() {
        val viewModel = viewModel()

        viewModel.onIntroDone()

        assertEquals(false, viewModel.showIntro.value)
    }

    @Test
    fun `someone who used the app before the intro existed doesn't get it`() {
        assertEquals(false, viewModel(chosenBefore = true).showIntro.value)
    }
}
