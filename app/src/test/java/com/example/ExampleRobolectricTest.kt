package com.example

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.HistoryDatabase
import com.example.data.HistoryRepository
import com.example.models.ModelCatalogValidator
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36]) // Keep pinned to 36; Robolectric 4.16.1 does not support API 37
class ExampleRobolectricTest {

    @Test
    fun `app name and catalog asset load cleanly`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        assertEquals("声间", context.getString(R.string.app_name))
        val raw = context.assets.open("model_catalog.json").bufferedReader().use { it.readText() }
        val models = ModelCatalogValidator.parseCatalogJson(raw)
        assertTrue(models.any { it.id == "sherpa-zipformer-small-bilingual-zh-en" })
        assertTrue(models.any { it.id == "sherpa-zipformer-large-bilingual-zh-en" })
        assertTrue(models.any { it.id == "neutts-mini-1" })
        models.forEach { model ->
            val errors = ModelCatalogValidator.validateDescriptor(model)
            assertTrue("Catalog errors for ${model.id}: $errors", errors.isEmpty())
        }
        val large = models.first { it.id == "sherpa-zipformer-large-bilingual-zh-en" }
        val hfLarge = large.sources.values.first()
        assertTrue(hfLarge.revisionPinned)
        assertTrue(hfLarge.hasAllHashesPinned)
        val neuTts = models.first { it.id == "neutts-mini-1" }
        assertEquals(listOf("mei", "wei", "hao", "amelia", "oscar"), neuTts.voices.map { it.id })
        assertTrue(neuTts.voices.none { it.verified })
    }

    @Test
    fun `history repository respects privacy toggle and isolates configs`() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val db = Room.inMemoryDatabaseBuilder(context, HistoryDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        try {
            val repo = HistoryRepository(db.historyDao())
            val keyA = HistoryRepository.computeConfigKey("https://a.example/v1", "m1")
            val keyB = HistoryRepository.computeConfigKey("https://b.example/v1", "m2")

            // Disabled toggle MUST NOT write to Room
            repo.recordMessage(false, "s-off", "Temp", "user", "hi", "日常", "auto", keyA)
            assertTrue(repo.observeAllSessions().first().isEmpty())

            // Enabled toggle persists and isolates by configKey
            repo.recordMessage(true, "s1", "Coffee", "user", "I want coffee", "咖啡店", "en", keyA)
            val aRows = repo.loadIsolatedContext("s1", keyA)
            val bRows = repo.loadIsolatedContext("s1", keyB)
            assertEquals(1, aRows.size)
            assertTrue(bRows.isEmpty())

            repo.deleteSession("s1")
            assertTrue(repo.observeAllSessions().first().isEmpty())
        } finally {
            db.close()
        }
    }
}
