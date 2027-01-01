package com.example

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.dub.AchievementBadge
import com.example.dub.AchievementCatalog
import com.example.dub.AchievementStats
import com.example.dub.BadgeProgressStore
import com.example.dub.BadgeStatus
import com.example.dub.CoreWordItem
import com.example.dub.DailyChallengeSnapshot
import com.example.dub.DailyChallengeStore
import com.example.dub.DailyWordCatalog
import com.example.dub.PracticeScoreResult
import com.example.dub.PracticeScorer
import com.example.dub.RecordingRepository
import com.example.dub.ReferenceTtsPlayer
import com.example.dub.SentenceAudioRecorder
import com.example.dub.WordQuizQuestion
import com.example.dub.SentenceTake
import com.example.dub.StitchedDubResult
import com.example.dub.WavAudioPlayer
import com.example.dub.WavCodec
import com.example.story.StoryCatalog
import com.example.story.StoryLevel
import com.example.story.StoryPassage
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

enum class AppTab {
    HOME,
    LIBRARY,
    WORDS,
    BADGES
}

enum class AppScreen {
    MAIN_TABS,
    PRACTICE,
    DAILY_QUIZ
}

enum class SubtitleMode(val labelZh: String) {
    BILINGUAL("双语"),
    ENGLISH_ONLY("仅英"),
    OFF("隐藏")
}

data class DubbingUiState(
    val currentScreen: AppScreen = AppScreen.MAIN_TABS,
    val selectedTab: AppTab = AppTab.HOME,
    val stories: List<StoryPassage> = StoryCatalog.stories,
    val selectedLevelFilter: StoryLevel? = null, // null = 全部
    val storyProgressCounts: Map<String, Int> = emptyMap(),
    val story: StoryPassage = StoryCatalog.featuredStory,
    val selectedSentenceIndex: Int = 0,
    val takes: Map<Int, SentenceTake> = emptyMap(),
    val recordingSentenceIndex: Int? = null,
    val playingSentenceIndex: Int? = null,
    val speakingRefIndex: Int? = null,
    val speakingChallengeWord: String? = null,
    val autoReadPendingIndex: Int? = null,
    val isStitching: Boolean = false,
    val theaterOpen: Boolean = false,
    val stitchedResult: StitchedDubResult? = null,
    val subtitleMode: SubtitleMode = SubtitleMode.BILINGUAL,
    val toastMessage: String? = null,
    val pendingDeleteIndex: Int? = null,
    val celebrateStarIndex: Int? = null,
    val scores: Map<Int, PracticeScoreResult> = emptyMap(),
    val activeScoreOverlay: PracticeScoreResult? = null,
    val confettiTrigger: Int = 0,
    val confettiStars: Int = 0,
    val achievementStats: AchievementStats = AchievementStats(),
    val badges: List<BadgeStatus> = AchievementCatalog.evaluateAll(AchievementStats()),
    val newlyUnlockedBadges: List<AchievementBadge> = emptyList(),
    val dailyChallengeSnapshot: DailyChallengeSnapshot = DailyChallengeSnapshot(),
    val todayCoreWords: List<CoreWordItem> = DailyWordCatalog.dailyWordsFor(DailyWordCatalog.todayKey()),
    val activeQuizQuestions: List<WordQuizQuestion> = emptyList(),
    val isBonusQuizRound: Boolean = false
) {
    val recordedCount: Int get() = takes.size
    val totalSentences: Int get() = story.sentences.size
    val totalRecordedDurationMs: Long get() = takes.values.sumOf { it.durationMs }
    val allRecorded: Boolean get() = recordedCount == totalSentences && totalSentences > 0
    val totalEarnedStars: Int get() = storyProgressCounts.values.sum()
    val totalPossibleStars: Int get() = stories.sumOf { it.sentences.size }
    val unlockedBadgeCount: Int get() = badges.count { it.unlocked }
    val isSpeakingChallengeAudio: Boolean
        get() = currentScreen == AppScreen.DAILY_QUIZ && speakingRefIndex != null
    val filteredStories: List<StoryPassage>
        get() = selectedLevelFilter?.let { lvl -> stories.filter { it.level == lvl } } ?: stories
    val heroSpotlightStory: StoryPassage
        get() {
            val inProgress = stories.firstOrNull {
                val c = storyProgressCounts[it.id] ?: 0
                c > 0 && c < it.sentences.size
            }
            if (inProgress != null) return inProgress
            val unstarted = stories.firstOrNull { (storyProgressCounts[it.id] ?: 0) == 0 }
            return unstarted ?: StoryCatalog.featuredStory
        }
    val carouselStories: List<StoryPassage>
        get() {
            val heroId = heroSpotlightStory.id
            val starter = stories.filter { it.level == StoryLevel.STARTER && it.id != heroId }.take(4)
            val basic = stories.filter { it.level == StoryLevel.BASIC && it.id != heroId }.take(3)
            val inter = stories.filter { it.level == StoryLevel.INTERMEDIATE && it.id != heroId }.take(2)
            return starter + basic + inter
        }
}

class DubbingViewModel(application: Application) : AndroidViewModel(application) {
    private val repository = RecordingRepository(File(application.filesDir, "dubbing_recordings"))
    private val recorder = SentenceAudioRecorder(application.applicationContext)
    private val player = WavAudioPlayer()
    private val referenceTts = ReferenceTtsPlayer(application.applicationContext, viewModelScope)
    private val badgeStore = BadgeProgressStore(application.applicationContext)
    private val dailyChallengeStore = DailyChallengeStore(application.applicationContext)
    private var bonusRoundCounter = 1

    private val _uiState = MutableStateFlow(
        DubbingUiState(
            dailyChallengeSnapshot = dailyChallengeStore.loadSnapshot(),
            todayCoreWords = DailyWordCatalog.dailyWordsFor(DailyWordCatalog.todayKey())
        )
    )
    val uiState: StateFlow<DubbingUiState> = _uiState.asStateFlow()

    val liveMicLevel: StateFlow<Float> = recorder.liveLevel
    val recordingElapsedMs: StateFlow<Long> = recorder.elapsedMs
    val playbackPlaying: StateFlow<Boolean> = player.isPlaying
    val playbackPositionMs: StateFlow<Long> = player.positionMs
    val playbackDurationMs: StateFlow<Long> = player.durationMs
    val playbackOutputLevel: StateFlow<Float> = player.outputLevel

    private var autoReadJob: Job? = null
    private var starCelebrateJob: Job? = null

    init {
        viewModelScope.launch {
            referenceTts.speakingIndex.collect { idx ->
                _uiState.update {
                    it.copy(
                        speakingRefIndex = idx,
                        speakingChallengeWord = if (idx == null) null else it.speakingChallengeWord
                    )
                }
            }
        }
        viewModelScope.launch {
            player.isPlaying.collect { playing ->
                if (!playing && !_uiState.value.theaterOpen && _uiState.value.playingSentenceIndex != null) {
                    if (player.positionMs.value == 0L || player.positionMs.value >= player.durationMs.value) {
                        _uiState.update { it.copy(playingSentenceIndex = null) }
                    }
                }
            }
        }
        refreshAllStoryProgress(seedCelebrated = true)
        reloadTakesFor(_uiState.value.story)
    }

    private fun computeStatsAndBadges(
        stories: List<StoryPassage>,
        counts: Map<String, Int>,
        bestScoreOverride: Int? = null,
        threeStarCountOverride: Int? = null
    ): Pair<AchievementStats, List<BadgeStatus>> {
        val completedStories = stories.filter {
            val done = counts[it.id] ?: 0
            it.sentences.isNotEmpty() && done >= it.sentences.size
        }
        val stats = AchievementStats(
            totalRecordedSentences = counts.values.sum(),
            completedStoryCount = completedStories.size,
            completedStarterCount = completedStories.count { it.level == StoryLevel.STARTER },
            completedBasicCount = completedStories.count { it.level == StoryLevel.BASIC },
            completedIntermediateCount = completedStories.count { it.level == StoryLevel.INTERMEDIATE },
            bestSentenceScore = bestScoreOverride ?: badgeStore.loadBestScore(),
            threeStarSentencesCount = threeStarCountOverride ?: badgeStore.loadThreeStarKeys().size
        )
        return stats to AchievementCatalog.evaluateAll(stats)
    }

    private fun refreshAllStoryProgress(seedCelebrated: Boolean = false) {
        val stories = _uiState.value.stories
        viewModelScope.launch(Dispatchers.IO) {
            val counts = stories.associate { story ->
                val count = (0 until story.sentences.size).count { idx ->
                    val f = repository.sentenceFile(story.id, idx)
                    f.exists() && f.length() > com.example.dub.WavCodec.HEADER_BYTES
                }
                story.id to count
            }
            val (stats, evaluated) = computeStatsAndBadges(stories, counts)
            if (seedCelebrated) {
                badgeStore.markBadgesCelebrated(evaluated.filter { it.unlocked }.map { it.badge.id })
            }
            _uiState.update {
                it.copy(
                    storyProgressCounts = counts,
                    achievementStats = stats,
                    badges = evaluated
                )
            }
        }
    }

    private fun reloadTakesFor(story: StoryPassage) {
        viewModelScope.launch(Dispatchers.IO) {
            val loaded = repository.loadAllTakes(story.id, story.sentences.size)
            val computedScores = mutableMapOf<Int, PracticeScoreResult>()
            loaded.forEach { (idx, take) ->
                val sentence = story.sentences.getOrNull(idx) ?: return@forEach
                val wav = WavCodec.readWav(take.file)
                if (wav != null) {
                    computedScores[idx] = PracticeScorer.evaluate(
                        pcm = wav.pcm16Mono,
                        sampleRateHz = wav.sampleRateHz,
                        englishSentence = sentence.english,
                        level = story.level
                    )
                }
            }
            _uiState.update { state ->
                val counts = state.storyProgressCounts.toMutableMap()
                counts[story.id] = loaded.size
                val (stats, evaluated) = computeStatsAndBadges(state.stories, counts)
                state.copy(
                    takes = loaded,
                    scores = computedScores,
                    storyProgressCounts = counts,
                    achievementStats = stats,
                    badges = evaluated
                )
            }
        }
    }

    fun hasMicPermission(): Boolean = recorder.hasMicPermission()

    fun setLevelFilter(level: StoryLevel?) {
        _uiState.update { it.copy(selectedLevelFilter = level) }
    }

    fun openStory(story: StoryPassage, startIndex: Int = 0) {
        cancelAutoRead()
        stopRecordingIfActive()
        referenceTts.stop()
        stopAudioPlayback()
        val safeIdx = startIndex.coerceIn(0, story.sentences.lastIndex)
        _uiState.update {
            it.copy(
                story = story,
                currentScreen = AppScreen.PRACTICE,
                selectedSentenceIndex = safeIdx,
                takes = emptyMap(),
                scores = emptyMap(),
                activeScoreOverlay = null,
                stitchedResult = null,
                theaterOpen = false,
                celebrateStarIndex = null
            )
        }
        reloadTakesFor(story)
        scheduleAutoRead(safeIdx)
    }

    fun selectTab(tab: AppTab) {
        cancelAutoRead()
        stopRecordingIfActive()
        referenceTts.stop()
        stopAudioPlayback()
        val snap = dailyChallengeStore.loadSnapshot()
        _uiState.update {
            it.copy(
                currentScreen = AppScreen.MAIN_TABS,
                selectedTab = tab,
                theaterOpen = false,
                speakingChallengeWord = null,
                dailyChallengeSnapshot = snap,
                todayCoreWords = DailyWordCatalog.dailyWordsFor(snap.dateKey)
            )
        }
        if (tab == AppTab.BADGES || tab == AppTab.HOME || tab == AppTab.LIBRARY) {
            refreshAllStoryProgress()
        }
    }

    fun openLibraryFiltered(level: StoryLevel?) {
        _uiState.update { it.copy(selectedLevelFilter = level) }
        selectTab(AppTab.LIBRARY)
    }

    fun openBadgeWall() {
        selectTab(AppTab.BADGES)
    }

    fun openDailyChallenge() {
        cancelAutoRead()
        stopRecordingIfActive()
        referenceTts.stop()
        stopAudioPlayback()
        val snap = dailyChallengeStore.loadSnapshot()
        val words = DailyWordCatalog.dailyWordsFor(snap.dateKey)
        val questions = DailyWordCatalog.buildRoundQuestions(words, seed = snap.dateKey.hashCode())
        _uiState.update {
            it.copy(
                currentScreen = AppScreen.DAILY_QUIZ,
                theaterOpen = false,
                speakingChallengeWord = null,
                dailyChallengeSnapshot = snap,
                todayCoreWords = words,
                activeQuizQuestions = questions,
                isBonusQuizRound = false
            )
        }
    }

    fun startBonusWordChallenge() {
        referenceTts.stop()
        bonusRoundCounter++
        val seed = (System.currentTimeMillis() / 1000L).toInt() + bonusRoundCounter * 37
        val words = DailyWordCatalog.bonusWordsFor(seed)
        val questions = DailyWordCatalog.buildRoundQuestions(words, seed = seed)
        _uiState.update {
            it.copy(
                currentScreen = AppScreen.DAILY_QUIZ,
                speakingChallengeWord = null,
                activeQuizQuestions = questions,
                isBonusQuizRound = true
            )
        }
    }

    fun playChallengeWordAudio(item: CoreWordItem) {
        _uiState.update { it.copy(speakingChallengeWord = item.word) }
        referenceTts.speakSentence(
            storyId = item.storyId,
            sentenceIndex = item.sentenceIndex,
            englishText = item.exampleEn,
            speechRate = item.level.recommendedTtsRate,
            assetSpeed = assetSpeedFor(item.level),
            toggleIfSame = false
        ) { err ->
            _uiState.update { it.copy(speakingChallengeWord = null) }
            showToast(err)
        }
    }

    fun onDailyChallengeRoundFinished(
        correctFirstTry: Int,
        masteredWords: List<String>,
        isBonus: Boolean
    ) {
        val updated = dailyChallengeStore.recordRoundCompleted(
            correctCount = correctFirstTry,
            newlyMastered = masteredWords,
            isDailyRound = !isBonus
        )
        _uiState.update { it.copy(dailyChallengeSnapshot = updated) }
    }

    fun dismissNewlyUnlockedBadges() {
        _uiState.update { it.copy(newlyUnlockedBadges = emptyList()) }
    }

    fun backToStoryList() {
        cancelAutoRead()
        stopRecordingIfActive()
        referenceTts.stop()
        stopAudioPlayback()
        val snap = dailyChallengeStore.loadSnapshot()
        _uiState.update {
            it.copy(
                currentScreen = AppScreen.MAIN_TABS,
                theaterOpen = false,
                speakingChallengeWord = null,
                newlyUnlockedBadges = emptyList(),
                dailyChallengeSnapshot = snap,
                todayCoreWords = DailyWordCatalog.dailyWordsFor(snap.dateKey)
            )
        }
        refreshAllStoryProgress()
    }

    /**
     * Called when the user flips via Previous/Next buttons or swipes the HorizontalPager.
     * Cancels any active audio/recording and schedules auto-read exactly 1 second later.
     */
    fun onPageSettled(sentenceIndex: Int) {
        val state = _uiState.value
        val max = state.story.sentences.lastIndex
        val safeIdx = sentenceIndex.coerceIn(0, max)
        if (state.currentScreen != AppScreen.PRACTICE || state.theaterOpen) return
        if (safeIdx == state.selectedSentenceIndex && (autoReadJob?.isActive == true || state.speakingRefIndex == safeIdx)) {
            return
        }
        stopRecordingIfActive()
        referenceTts.stop()
        stopAudioPlayback()
        _uiState.update { it.copy(selectedSentenceIndex = safeIdx, activeScoreOverlay = null) }
        scheduleAutoRead(safeIdx)
    }

    fun prevSentence() {
        val idx = _uiState.value.selectedSentenceIndex
        if (idx > 0) {
            onPageSettled(idx - 1)
        }
    }

    fun nextSentence() {
        val state = _uiState.value
        if (state.selectedSentenceIndex < state.story.sentences.lastIndex) {
            onPageSettled(state.selectedSentenceIndex + 1)
        }
    }

    private fun scheduleAutoRead(sentenceIndex: Int) {
        cancelAutoRead()
        val story = _uiState.value.story
        val sentence = story.sentences.getOrNull(sentenceIndex) ?: return
        _uiState.update { it.copy(autoReadPendingIndex = sentenceIndex) }
        autoReadJob = viewModelScope.launch {
            delay(AUTO_READ_DELAY_MS)
            val now = _uiState.value
            if (now.currentScreen == AppScreen.PRACTICE &&
                !now.theaterOpen &&
                now.selectedSentenceIndex == sentenceIndex &&
                now.recordingSentenceIndex == null &&
                now.playingSentenceIndex == null
            ) {
                _uiState.update { it.copy(autoReadPendingIndex = null) }
                referenceTts.speakSentence(
                    storyId = story.id,
                    sentenceIndex = sentenceIndex,
                    englishText = sentence.english,
                    speechRate = story.level.recommendedTtsRate,
                    assetSpeed = assetSpeedFor(story.level),
                    toggleIfSame = false
                )
            } else {
                _uiState.update { it.copy(autoReadPendingIndex = null) }
            }
        }
    }

    private fun cancelAutoRead() {
        autoReadJob?.cancel()
        autoReadJob = null
        if (_uiState.value.autoReadPendingIndex != null) {
            _uiState.update { it.copy(autoReadPendingIndex = null) }
        }
    }

    fun onPermissionDenied() {
        _uiState.update {
            it.copy(toastMessage = "需要麦克风权限才能录下你的声音哦，可在系统设置里开启。")
        }
    }

    fun toggleReferenceSpeech(sentenceIndex: Int) {
        val story = _uiState.value.story
        val sentence = story.sentences.getOrNull(sentenceIndex) ?: return
        cancelAutoRead()
        stopRecordingIfActive()
        stopAudioPlayback()
        _uiState.update { it.copy(selectedSentenceIndex = sentenceIndex) }
        referenceTts.speakSentence(
            storyId = story.id,
            sentenceIndex = sentenceIndex,
            englishText = sentence.english,
            speechRate = story.level.recommendedTtsRate,
            assetSpeed = assetSpeedFor(story.level),
            toggleIfSame = true
        ) { err ->
            showToast(err)
        }
    }

    private fun assetSpeedFor(level: StoryLevel): Float = when (level) {
        StoryLevel.STARTER -> 0.92f
        StoryLevel.BASIC -> 0.97f
        StoryLevel.INTERMEDIATE -> 1.0f
    }

    fun startOrStopRecording(sentenceIndex: Int) {
        cancelAutoRead()
        val currentRec = _uiState.value.recordingSentenceIndex
        if (currentRec == sentenceIndex) {
            recorder.stopAndCommit()
            return
        }
        referenceTts.stop()
        stopAudioPlayback()
        if (currentRec != null) {
            recorder.cancelRecording()
        }

        val story = _uiState.value.story
        val wasNewStar = !_uiState.value.takes.containsKey(sentenceIndex)
        val tempFile = repository.sentenceTempFile(story.id, sentenceIndex)
        val targetFile = repository.sentenceFile(story.id, sentenceIndex)

        _uiState.update {
            it.copy(
                selectedSentenceIndex = sentenceIndex,
                recordingSentenceIndex = sentenceIndex
            )
        }

        val started = recorder.startRecording(
            scope = viewModelScope,
            tempFile = tempFile,
            targetFile = targetFile,
            onSaved = {
                viewModelScope.launch(Dispatchers.IO) {
                    repository.invalidateStitched(story.id)
                    player.clearCache()
                    val take = repository.loadTake(story.id, sentenceIndex)
                    val sentence = story.sentences.getOrNull(sentenceIndex)
                    val score = if (take != null && sentence != null) {
                        val wav = WavCodec.readWav(take.file)
                        if (wav != null) {
                            PracticeScorer.evaluate(
                                pcm = wav.pcm16Mono,
                                sampleRateHz = wav.sampleRateHz,
                                englishSentence = sentence.english,
                                level = story.level
                            )
                        } else null
                    } else null
                    val bestScore = if (score != null) {
                        badgeStore.recordBestScore(score.totalScore)
                    } else {
                        badgeStore.loadBestScore()
                    }
                    val threeStarKeys = if (score != null && score.stars == 3) {
                        badgeStore.markThreeStarKey(story.id, sentenceIndex)
                    } else {
                        badgeStore.loadThreeStarKeys()
                    }
                    val alreadyCelebrated = badgeStore.loadCelebratedBadgeIds()
                    _uiState.update { state ->
                        val updated = state.takes.toMutableMap()
                        if (take != null) updated[sentenceIndex] = take
                        val updatedScores = state.scores.toMutableMap()
                        if (score != null) updatedScores[sentenceIndex] = score
                        val counts = state.storyProgressCounts.toMutableMap()
                        counts[story.id] = updated.size
                        val (stats, evaluated) = computeStatsAndBadges(
                            stories = state.stories,
                            counts = counts,
                            bestScoreOverride = bestScore,
                            threeStarCountOverride = threeStarKeys.size
                        )
                        val freshlyUnlocked = evaluated
                            .filter { it.unlocked && it.badge.id !in alreadyCelebrated }
                            .map { it.badge }
                        if (freshlyUnlocked.isNotEmpty()) {
                            badgeStore.markBadgesCelebrated(freshlyUnlocked.map { it.id })
                        }
                        state.copy(
                            takes = updated,
                            scores = updatedScores,
                            storyProgressCounts = counts,
                            achievementStats = stats,
                            badges = evaluated,
                            newlyUnlockedBadges = if (freshlyUnlocked.isNotEmpty()) {
                                (state.newlyUnlockedBadges + freshlyUnlocked).distinctBy { it.id }
                            } else {
                                state.newlyUnlockedBadges
                            },
                            recordingSentenceIndex = null,
                            stitchedResult = null,
                            activeScoreOverlay = score,
                            confettiTrigger = if (score != null || freshlyUnlocked.isNotEmpty()) {
                                state.confettiTrigger + 1
                            } else {
                                state.confettiTrigger
                            },
                            confettiStars = if (freshlyUnlocked.isNotEmpty()) 3 else (score?.stars ?: state.confettiStars)
                        )
                    }
                    if (wasNewStar) {
                        triggerStarCelebration(sentenceIndex)
                    }
                }
            },
            onError = { msg ->
                _uiState.update {
                    it.copy(
                        recordingSentenceIndex = null,
                        toastMessage = msg
                    )
                }
            }
        )

        started.onFailure { err ->
            _uiState.update {
                it.copy(
                    recordingSentenceIndex = null,
                    toastMessage = err.message ?: "无法启动录音"
                )
            }
        }
    }

    private fun triggerStarCelebration(sentenceIndex: Int) {
        starCelebrateJob?.cancel()
        starCelebrateJob = viewModelScope.launch {
            _uiState.update { it.copy(celebrateStarIndex = sentenceIndex) }
            delay(1400L)
            _uiState.update { it.copy(celebrateStarIndex = null) }
        }
    }

    fun dismissScoreOverlay() {
        _uiState.update { it.copy(activeScoreOverlay = null) }
    }

    fun openScoreOverlayFor(sentenceIndex: Int) {
        val score = _uiState.value.scores[sentenceIndex] ?: return
        _uiState.update { it.copy(activeScoreOverlay = score) }
    }

    fun togglePlayTake(sentenceIndex: Int) {
        val take = _uiState.value.takes[sentenceIndex] ?: return
        cancelAutoRead()
        stopRecordingIfActive()
        referenceTts.stop()
        _uiState.update { it.copy(selectedSentenceIndex = sentenceIndex) }

        if (_uiState.value.playingSentenceIndex == sentenceIndex) {
            if (player.isPlaying.value) {
                player.pause()
                return
            } else if (player.positionMs.value > 0L && player.positionMs.value < player.durationMs.value) {
                player.resume()
                return
            }
        }

        _uiState.update { it.copy(playingSentenceIndex = sentenceIndex) }
        player.play(
            scope = viewModelScope,
            file = take.file,
            startPositionMs = 0L,
            onCompleted = {
                _uiState.update { it.copy(playingSentenceIndex = null) }
            },
            onError = { err ->
                _uiState.update { it.copy(playingSentenceIndex = null, toastMessage = err) }
            }
        )
    }

    fun requestDeleteTake(sentenceIndex: Int) {
        cancelAutoRead()
        _uiState.update { it.copy(pendingDeleteIndex = sentenceIndex) }
    }

    fun dismissDeleteDialog() {
        _uiState.update { it.copy(pendingDeleteIndex = null) }
    }

    fun confirmDeleteTake() {
        val idx = _uiState.value.pendingDeleteIndex ?: return
        if (_uiState.value.playingSentenceIndex == idx) stopAudioPlayback()
        if (_uiState.value.recordingSentenceIndex == idx) recorder.cancelRecording()
        val story = _uiState.value.story
        viewModelScope.launch(Dispatchers.IO) {
            repository.deleteTake(story.id, idx)
            player.clearCache()
            val updatedThreeStars = badgeStore.removeThreeStarKey(story.id, idx)
            _uiState.update { state ->
                val updated = state.takes.toMutableMap().apply { remove(idx) }
                val updatedScores = state.scores.toMutableMap().apply { remove(idx) }
                val counts = state.storyProgressCounts.toMutableMap()
                counts[story.id] = updated.size
                val (stats, evaluated) = computeStatsAndBadges(
                    stories = state.stories,
                    counts = counts,
                    threeStarCountOverride = updatedThreeStars.size
                )
                state.copy(
                    takes = updated,
                    scores = updatedScores,
                    activeScoreOverlay = null,
                    storyProgressCounts = counts,
                    achievementStats = stats,
                    badges = evaluated,
                    pendingDeleteIndex = null,
                    stitchedResult = null,
                    playingSentenceIndex = if (state.playingSentenceIndex == idx) null else state.playingSentenceIndex,
                    toastMessage = "已删除第 ${idx + 1} 句录音"
                )
            }
        }
    }

    fun openStoryAndWatchTheater(story: StoryPassage) {
        cancelAutoRead()
        stopRecordingIfActive()
        referenceTts.stop()
        stopAudioPlayback()
        _uiState.update {
            it.copy(
                story = story,
                isStitching = true
            )
        }
        viewModelScope.launch {
            val takes = withContext(Dispatchers.IO) {
                repository.loadAllTakes(story.id, story.sentences.size)
            }
            if (takes.isEmpty()) {
                _uiState.update { it.copy(isStitching = false, toastMessage = "这篇还没录音哦，先录 1 句吧") }
                return@launch
            }
            val result = withContext(Dispatchers.IO) {
                repository.stitchAll(story.id, story.sentences.size)
            }
            result.fold(
                onSuccess = { stitched ->
                    player.clearCache()
                    _uiState.update {
                        it.copy(
                            takes = takes,
                            isStitching = false,
                            stitchedResult = stitched,
                            theaterOpen = true
                        )
                    }
                    playFullDubFrom(0L)
                },
                onFailure = { err ->
                    _uiState.update {
                        it.copy(isStitching = false, toastMessage = err.message ?: "合成配音失败")
                    }
                }
            )
        }
    }

    fun stitchAndOpenTheater() {
        val state = _uiState.value
        if (state.takes.isEmpty()) {
            showToast("先录至少 1 句话，就能看自己配音的小动画啦")
            return
        }
        cancelAutoRead()
        stopRecordingIfActive()
        referenceTts.stop()
        stopAudioPlayback()

        _uiState.update { it.copy(isStitching = true) }
        viewModelScope.launch {
            val result = withContext(Dispatchers.IO) {
                repository.stitchAll(state.story.id, state.story.sentences.size)
            }
            result.fold(
                onSuccess = { stitched ->
                    player.clearCache()
                    _uiState.update {
                        it.copy(
                            isStitching = false,
                            stitchedResult = stitched,
                            theaterOpen = true
                        )
                    }
                    playFullDubFrom(0L)
                },
                onFailure = { err ->
                    _uiState.update {
                        it.copy(isStitching = false, toastMessage = err.message ?: "合成配音失败")
                    }
                }
            )
        }
    }

    fun playFullDubFrom(startMs: Long) {
        val stitched = _uiState.value.stitchedResult ?: return
        player.play(
            scope = viewModelScope,
            file = stitched.outputFile,
            startPositionMs = startMs.coerceIn(0L, stitched.totalDurationMs),
            onCompleted = {},
            onError = { err -> showToast(err) }
        )
    }

    fun toggleTheaterPlayPause() {
        val stitched = _uiState.value.stitchedResult ?: return
        if (player.isPlaying.value) {
            player.pause()
        } else {
            val pos = player.positionMs.value
            if (pos >= stitched.totalDurationMs - 40L || player.durationMs.value == 0L) {
                playFullDubFrom(0L)
            } else {
                player.resume()
            }
        }
    }

    fun seekTheater(ms: Long) {
        val stitched = _uiState.value.stitchedResult ?: return
        val clamped = ms.coerceIn(0L, stitched.totalDurationMs)
        if (player.durationMs.value == 0L) {
            playFullDubFrom(clamped)
        } else {
            player.seekToMs(clamped)
        }
    }

    fun jumpTheaterToSegment(sentenceIndex: Int) {
        val seg = _uiState.value.stitchedResult?.segments?.firstOrNull { it.sentenceIndex == sentenceIndex } ?: return
        seekTheater(seg.startMs)
        if (!player.isPlaying.value) {
            player.resume()
        }
    }

    fun stepTheaterSegment(delta: Int) {
        val segments = _uiState.value.stitchedResult?.segments ?: return
        if (segments.isEmpty()) return
        val pos = player.positionMs.value
        val curIdx = segments.indexOfLast { pos >= it.startMs }.coerceAtLeast(0)
        val target = (curIdx + delta).coerceIn(0, segments.lastIndex)
        seekTheater(segments[target].startMs)
    }

    fun cycleSubtitleMode() {
        _uiState.update { state ->
            val next = when (state.subtitleMode) {
                SubtitleMode.BILINGUAL -> SubtitleMode.ENGLISH_ONLY
                SubtitleMode.ENGLISH_ONLY -> SubtitleMode.OFF
                SubtitleMode.OFF -> SubtitleMode.BILINGUAL
            }
            state.copy(subtitleMode = next)
        }
    }

    fun closeTheater() {
        stopAudioPlayback()
        _uiState.update { it.copy(theaterOpen = false, playingSentenceIndex = null) }
    }

    fun clearToast() {
        _uiState.update { it.copy(toastMessage = null) }
    }

    private fun showToast(message: String) {
        _uiState.update { it.copy(toastMessage = message) }
    }

    private fun stopRecordingIfActive() {
        if (_uiState.value.recordingSentenceIndex != null) {
            recorder.cancelRecording()
            _uiState.update { it.copy(recordingSentenceIndex = null) }
        }
    }

    private fun stopAudioPlayback() {
        player.stop()
        _uiState.update { it.copy(playingSentenceIndex = null) }
    }

    fun onAppBackgrounded() {
        cancelAutoRead()
        stopRecordingIfActive()
        referenceTts.stop()
        if (!_uiState.value.theaterOpen) {
            stopAudioPlayback()
        } else {
            player.pause()
        }
    }

    override fun onCleared() {
        super.onCleared()
        cancelAutoRead()
        recorder.cancelRecording()
        player.stop()
        referenceTts.release()
    }

    companion object {
        const val AUTO_READ_DELAY_MS = 1000L
    }
}
