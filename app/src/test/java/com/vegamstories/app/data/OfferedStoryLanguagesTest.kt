package com.vegamstories.app.data

import android.content.Context
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.vegamstories.app.data.local.VegamDatabase
import com.vegamstories.app.data.local.entity.LanguageEntity
import com.vegamstories.app.data.settings.ContentLanguageRepositoryImpl
import com.vegamstories.app.domain.model.AppLanguage
import com.vegamstories.app.domain.model.Language
import com.vegamstories.app.domain.model.offeredOnly
import com.vegamstories.app.domain.repository.LanguageRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import java.io.File

/** For now the app offers stories only in Telugu, though they come in English and Hindi too. */
@RunWith(AndroidJUnit4::class)
class OfferedStoryLanguagesTest {

    @get:Rule
    val folder = TemporaryFolder()

    private val context: Context = ApplicationProvider.getApplicationContext()
    private val db = Room.inMemoryDatabaseBuilder(context, VegamDatabase::class.java).allowMainThreadQueries().build()
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    @After
    fun tearDown() {
        scope.cancel()
        db.close()
    }

    /** The stories' languages as the server sends them: Telugu, English and Hindi. */
    private suspend fun repository(appLanguage: AppLanguage = AppLanguage.SYSTEM): ContentLanguageRepositoryImpl {
        db.storyDao().upsertLanguages(
            listOf(
                LanguageEntity("te", "Telugu", "తెలుగు", sortOrder = 0),
                LanguageEntity("en", "English", "English", sortOrder = 1),
                LanguageEntity("hi", "Hindi", "हिन्दी", sortOrder = 2),
            ),
        )
        val dataStore = PreferenceDataStoreFactory.create(scope = scope) { File(folder.root, "settings.preferences_pb") }
        val appLanguages = object : LanguageRepository {
            override fun getLanguage() = appLanguage
            override fun setLanguage(language: AppLanguage) = Unit
        }
        return ContentLanguageRepositoryImpl(dataStore, db.storyDao(), appLanguages)
    }

    @Test
    fun `only Telugu is offered, though English and Hindi stories are saved too`() = runTest {
        val languages = repository().contentLanguages.first()

        assertEquals(listOf("te"), languages.all.map { it.code })
        assertEquals("te", languages.selected)
    }

    @Test
    fun `someone who picked English before now reads in Telugu`() = runTest {
        val repository = repository()
        repository.setContentLanguage("en")

        val languages = repository.contentLanguages.first()

        assertEquals("te", languages.selected)
        assertTrue("they chose a language once, so the first-launch screen doesn't come back", languages.isChosen)
    }

    @Test
    fun `the app in English still shows Telugu stories`() = runTest {
        assertEquals("te", repository(AppLanguage.ENGLISH).contentLanguage.first())
    }

    @Test
    fun `a story's languages keep only the offered ones, in the same order`() {
        val story = listOf(Language("en", "English", "English"), Language("te", "Telugu", "తెలుగు"), Language("hi", "Hindi", "हिन्दी"))

        assertEquals(listOf("te"), story.offeredOnly().map { it.code })
    }
}
