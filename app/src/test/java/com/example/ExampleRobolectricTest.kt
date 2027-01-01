package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.dub.RecordingRepository
import com.example.dub.ReferenceTtsPlayer
import com.example.dub.WavCodec
import com.example.story.StoryArtTheme
import com.example.story.StoryCatalog
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import java.io.File

@RunWith(RobolectricTestRunner::class)
class ExampleRobolectricTest {

    @Test
    fun appResourcesAndStoryDrawablesResolveCleanly() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        assertEquals("绘声", context.getString(R.string.app_name))
        assertEquals(64, StoryCatalog.stories.size)
        var assetCount = 0
        StoryCatalog.stories.forEach { story ->
            if (story.coverArtTheme == StoryArtTheme.NONE) {
                assertNotNull("Cover missing for ${story.id}", context.getDrawable(story.coverRes))
            }
            story.sentences.forEach { sentence ->
                if (sentence.artTheme == StoryArtTheme.NONE) {
                    val drawable = context.getDrawable(sentence.imageRes)
                    assertNotNull("Drawable missing for ${story.id} sentence ${sentence.index}", drawable)
                }
                val assetPath = ReferenceTtsPlayer.assetPathFor(story.id, sentence.index)
                context.assets.open(assetPath).use { stream ->
                    val bytes = stream.readBytes()
                    assertTrue("Bundled TTS audio too small: $assetPath (${bytes.size}B)", bytes.size > 2048)
                    assetCount++
                }
            }
        }
        assertEquals(353, assetCount)
    }

    @Test
    fun recordingRepositoryWorksInAppPrivateFilesDir() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val repo = RecordingRepository(File(context.filesDir, "test_dubs"))
        val file0 = repo.sentenceFile("demo", 0)
        WavCodec.writeWavAtomically(file0, ShortArray(3200) { 1200 })
        val stitched = repo.stitchAll("demo", 4)
        assertTrue(stitched.isSuccess)
        assertEquals(200L, stitched.getOrThrow().totalDurationMs)
    }

    @Test
    fun dailyChallengeStore_persistsStreakAndAudioAssetsResolve() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        com.example.dub.DailyWordCatalog.allWords.forEach { item ->
            val assetPath = ReferenceTtsPlayer.assetPathFor(item.storyId, item.sentenceIndex)
            context.assets.open(assetPath).use { stream ->
                assertTrue("Missing audio for word ${item.word}: $assetPath", stream.available() > 0)
            }
        }
        val store = com.example.dub.DailyChallengeStore(context)
        val day1 = java.time.LocalDate.of(2027, 1, 1)
        val day2 = java.time.LocalDate.of(2027, 1, 2)
        val snap1 = store.recordRoundCompleted(4, listOf("umbrella", "frog"), isDailyRound = true, today = day1)
        assertTrue(snap1.todayCompleted)
        assertEquals(1, snap1.streakDays)
        assertEquals(4, snap1.todayBestCorrect)
        assertEquals(2, snap1.masteredCount)

        val snap2 = store.recordRoundCompleted(5, listOf("cake"), isDailyRound = true, today = day2)
        assertEquals(2, snap2.streakDays)
        assertEquals(5, snap2.todayBestCorrect)
        assertEquals(3, snap2.masteredCount)
    }
}
