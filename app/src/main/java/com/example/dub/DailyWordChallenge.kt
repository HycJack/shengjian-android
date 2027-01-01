package com.example.dub

import android.content.Context
import com.example.story.StoryCatalog
import com.example.story.StoryLevel
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import kotlin.random.Random

enum class QuizQuestionType(val badgeZh: String, val instructionZh: String) {
    EN_TO_ZH("看词选意", "猜猜这个英语单词是什么意思？"),
    FILL_BLANK("句子填空", "把正确的单词放回故事句子里！"),
    LISTEN_PICK("听音辨词", "点开小喇叭听句子，找出对应单词！")
}

private data class CoreWordSpec(
    val word: String,
    val meaningZh: String,
    val phoneticHint: String,
    val categoryZh: String,
    val storyId: String,
    val sentenceIndex: Int,
    val accentIndex: Int
)

data class CoreWordItem(
    val word: String,
    val meaningZh: String,
    val phoneticHint: String,
    val categoryZh: String,
    val storyId: String,
    val sentenceIndex: Int,
    val exampleEn: String,
    val exampleZh: String,
    val level: StoryLevel,
    val accentIndex: Int
) {
    /** Returns example sentence with the target word replaced by a clear blank. */
    fun blankedExampleEn(): String {
        val regex = Regex("\\b${Regex.escape(word)}\\b", RegexOption.IGNORE_CASE)
        return if (regex.containsMatchIn(exampleEn)) {
            regex.replaceFirst(exampleEn, "_____")
        } else {
            exampleEn.replace(word, "_____", ignoreCase = true)
        }
    }
}

data class QuizOption(
    val word: String,
    val displayLabel: String,
    val isCorrect: Boolean
)

data class WordQuizQuestion(
    val questionIndex: Int,
    val type: QuizQuestionType,
    val target: CoreWordItem,
    val options: List<QuizOption>,
    val accentIndex: Int
)

data class DailyChallengeSnapshot(
    val dateKey: String = DailyWordCatalog.todayKey(),
    val streakDays: Int = 0,
    val todayCompleted: Boolean = false,
    val todayBestCorrect: Int = 0,
    val masteredWords: Set<String> = emptySet(),
    val totalRoundsCompleted: Int = 0
) {
    val masteredCount: Int get() = masteredWords.size
}

/**
 * Curated bank of 36 high-value English vocabulary words extracted directly from real
 * sentences inside the app's 64 bundled stories so every quiz item plays authentic
 * offline NeuTTS Mini 1 audio from assets/tts/<storyId>/<sentenceIndex>.m4a.
 */
object DailyWordCatalog {
    const val DAILY_QUESTION_COUNT = 5

    private val specs: List<CoreWordSpec> = listOf(
        // StoryCatalog core
        CoreWordSpec("umbrella", "雨伞", "um-BREL-la", "日常", "hello_rainy_cafe", 2, 1),
        CoreWordSpec("tea", "热茶", "tea", "美食", "tea_and_toast", 1, 2),
        CoreWordSpec("toast", "烤面包", "toast", "美食", "tea_and_toast", 2, 0),
        CoreWordSpec("rain", "雨", "rain", "自然", "whose_umbrella", 0, 1),
        CoreWordSpec("afternoon", "下午", "af-ter-NOON", "日常", "the_blue_umbrella", 0, 3),

        // Batch 1 stories
        CoreWordSpec("sofa", "沙发", "SO-fa", "日常", "sleepy_mimi_cat", 2, 0),
        CoreWordSpec("milk", "牛奶", "milk", "美食", "sleepy_mimi_cat", 1, 1),
        CoreWordSpec("frog", "青蛙", "frog", "动物", "jumping_green_frog", 0, 2),
        CoreWordSpec("flower", "花朵", "FLOW-er", "自然", "jumping_green_frog", 2, 4),
        CoreWordSpec("cake", "蛋糕", "cake", "美食", "birthday_cake_wish", 1, 4),
        CoreWordSpec("candles", "蜡烛", "CAN-dles", "派对", "birthday_cake_wish", 2, 5),
        CoreWordSpec("rocket", "火箭", "ROCK-et", "探索", "little_red_rocket", 0, 3),
        CoreWordSpec("duck", "小鸭子", "duck", "动物", "duck_bath_splash", 1, 5),
        CoreWordSpec("cookies", "饼干", "COOK-ies", "美食", "cookie_jar_secret", 0, 0),
        CoreWordSpec("balloon", "气球", "bal-LOON", "玩具", "flying_red_balloon", 0, 4),
        CoreWordSpec("apple", "苹果", "AP-ple", "美食", "apple_tree_count", 0, 4),

        // Batch 2 stories
        CoreWordSpec("penguin", "企鹅", "PEN-guin", "动物", "waddling_penguin_dance", 0, 1),
        CoreWordSpec("bunny", "小兔子", "BUN-ny", "动物", "fluffy_bunny_hops", 0, 4),
        CoreWordSpec("butterfly", "蝴蝶", "BUT-ter-fly", "自然", "dancing_butterfly_wings", 0, 3),
        CoreWordSpec("summer", "夏天", "SUM-mer", "自然", "melting_ice_cream_cone", 0, 5),
        CoreWordSpec("bus", "公交车", "bus", "交通", "yellow_school_bus_song", 0, 5),
        CoreWordSpec("panda", "大熊猫", "PAN-da", "动物", "sleepy_panda_bamboo", 0, 2),
        CoreWordSpec("bamboo", "竹子", "bam-BOO", "自然", "sleepy_panda_bamboo", 1, 2),
        CoreWordSpec("boat", "小船", "boat", "交通", "paper_boat_puddle", 0, 1),
        CoreWordSpec("cupcake", "纸杯蛋糕", "CUP-cake", "美食", "sprinkle_cupcake_party", 0, 4),
        CoreWordSpec("owl", "猫头鹰", "owl", "动物", "wise_night_owl_hoot", 1, 3),

        // Batch 3 stories
        CoreWordSpec("elephant", "大象", "EL-e-phant", "动物", "happy_elephant_spray", 0, 1),
        CoreWordSpec("whale", "鲸鱼", "whale", "海洋", "singing_blue_whale", 0, 1),
        CoreWordSpec("ladybug", "瓢虫", "LA-dy-bug", "动物", "lucky_red_ladybug", 0, 4),
        CoreWordSpec("drum", "小鼓", "drum", "玩具", "boom_boom_toy_drum", 0, 0),
        CoreWordSpec("sock", "袜子", "sock", "日常", "silly_missing_sock", 0, 3),
        CoreWordSpec("mushroom", "蘑菇", "MUSH-room", "自然", "dotted_forest_mushroom", 1, 2),
        CoreWordSpec("pancake", "松饼", "PAN-cake", "美食", "pancake_flip_chef", 3, 0),
        CoreWordSpec("paintbrush", "画笔", "PAINT-brush", "艺术", "rainbow_paintbrush_mess", 0, 3),
        CoreWordSpec("telescope", "望远镜", "TEL-e-scope", "探索", "shiny_telescope_moon", 0, 1),
        CoreWordSpec("library", "图书馆", "LI-brar-y", "日常", "library_magic_storybook", 0, 3)
    )

    val allWords: List<CoreWordItem> by lazy {
        val storyById = StoryCatalog.stories.associateBy { it.id }
        specs.mapNotNull { spec ->
            val story = storyById[spec.storyId] ?: return@mapNotNull null
            val sentence = story.sentences.getOrNull(spec.sentenceIndex) ?: return@mapNotNull null
            CoreWordItem(
                word = spec.word,
                meaningZh = spec.meaningZh,
                phoneticHint = spec.phoneticHint,
                categoryZh = spec.categoryZh,
                storyId = spec.storyId,
                sentenceIndex = spec.sentenceIndex,
                exampleEn = sentence.english,
                exampleZh = sentence.chinese,
                level = story.level,
                accentIndex = spec.accentIndex
            )
        }
    }

    fun todayKey(date: LocalDate = LocalDate.now()): String =
        date.format(DateTimeFormatter.ISO_LOCAL_DATE)

    /** Picks a deterministic set of 5 varied core words for a given calendar date key. */
    fun dailyWordsFor(dateKey: String, count: Int = DAILY_QUESTION_COUNT): List<CoreWordItem> {
        val pool = allWords
        if (pool.size <= count) return pool
        val seed = dateKey.hashCode().toLong() * 31L + 2027L
        val shuffled = pool.shuffled(Random(seed))
        // Pick up to one word per category first for lively variety
        val picked = mutableListOf<CoreWordItem>()
        val usedCats = mutableSetOf<String>()
        for (item in shuffled) {
            if (picked.size >= count) break
            if (usedCats.add(item.categoryZh)) picked.add(item)
        }
        for (item in shuffled) {
            if (picked.size >= count) break
            if (item !in picked) picked.add(item)
        }
        return picked
    }

    /** Picks a fresh bonus round of 5 words for repeat play anytime. */
    fun bonusWordsFor(roundSeed: Int, count: Int = DAILY_QUESTION_COUNT): List<CoreWordItem> {
        val pool = allWords
        if (pool.size <= count) return pool
        return pool.shuffled(Random(roundSeed.toLong() * 997L + 17L)).take(count)
    }

    /** Builds 5 playful interactive quiz questions alternating between 3 question types. */
    fun buildRoundQuestions(
        targets: List<CoreWordItem>,
        seed: Int
    ): List<WordQuizQuestion> {
        val rng = Random(seed.toLong() * 131L + 7L)
        val types = listOf(
            QuizQuestionType.EN_TO_ZH,
            QuizQuestionType.FILL_BLANK,
            QuizQuestionType.LISTEN_PICK,
            QuizQuestionType.EN_TO_ZH,
            QuizQuestionType.FILL_BLANK
        )
        return targets.mapIndexed { idx, target ->
            val qType = types[idx % types.size]
            val sameCat = allWords.filter { it.word != target.word && it.categoryZh == target.categoryZh }
            val otherCat = allWords.filter { it.word != target.word && it.categoryZh != target.categoryZh }
            val distractors = (sameCat.shuffled(rng).take(1) + otherCat.shuffled(rng))
                .distinctBy { it.word }
                .take(3)
            val optionItems = (listOf(target) + distractors).shuffled(rng)
            val options = optionItems.map { item ->
                QuizOption(
                    word = item.word,
                    displayLabel = if (qType == QuizQuestionType.EN_TO_ZH) item.meaningZh else item.word,
                    isCorrect = item.word == target.word
                )
            }
            WordQuizQuestion(
                questionIndex = idx,
                type = qType,
                target = target,
                options = options,
                accentIndex = target.accentIndex
            )
        }
    }
}

/**
 * Local SharedPreferences store for daily core word challenge streak, best score today,
 * total completed rounds, and honestly mastered words (first-try correct).
 */
class DailyChallengeStore(context: Context) {
    private val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun loadSnapshot(today: LocalDate = LocalDate.now()): DailyChallengeSnapshot {
        val todayStr = DailyWordCatalog.todayKey(today)
        val storedDay = prefs.getString(KEY_TODAY_DATE, null)
        val lastCompleted = prefs.getString(KEY_LAST_COMPLETED_DATE, null)
        val savedStreak = prefs.getInt(KEY_STREAK_DAYS, 0)
        val yesterdayStr = DailyWordCatalog.todayKey(today.minusDays(1))

        val effectiveStreak = when (lastCompleted) {
            todayStr, yesterdayStr -> savedStreak
            else -> 0
        }
        val todayCompleted = storedDay == todayStr && prefs.getBoolean(KEY_TODAY_COMPLETED, false)
        val todayBest = if (storedDay == todayStr) prefs.getInt(KEY_TODAY_BEST, 0) else 0
        val mastered = prefs.getStringSet(KEY_MASTERED_WORDS, emptySet())?.toSet().orEmpty()
        val rounds = prefs.getInt(KEY_TOTAL_ROUNDS, 0)

        return DailyChallengeSnapshot(
            dateKey = todayStr,
            streakDays = effectiveStreak,
            todayCompleted = todayCompleted,
            todayBestCorrect = todayBest,
            masteredWords = mastered,
            totalRoundsCompleted = rounds
        )
    }

    fun recordRoundCompleted(
        correctCount: Int,
        newlyMastered: Collection<String>,
        isDailyRound: Boolean,
        today: LocalDate = LocalDate.now()
    ): DailyChallengeSnapshot {
        val todayStr = DailyWordCatalog.todayKey(today)
        val yesterdayStr = DailyWordCatalog.todayKey(today.minusDays(1))
        val lastCompleted = prefs.getString(KEY_LAST_COMPLETED_DATE, null)
        val prevStreak = prefs.getInt(KEY_STREAK_DAYS, 0)
        val prevDay = prefs.getString(KEY_TODAY_DATE, null)
        val prevBest = if (prevDay == todayStr) prefs.getInt(KEY_TODAY_BEST, 0) else 0
        val prevCompleted = prevDay == todayStr && prefs.getBoolean(KEY_TODAY_COMPLETED, false)

        val nextStreak = when {
            lastCompleted == todayStr -> maxOf(1, prevStreak)
            lastCompleted == yesterdayStr -> prevStreak + 1
            else -> 1
        }
        val nextMastered = prefs.getStringSet(KEY_MASTERED_WORDS, emptySet())
            ?.toMutableSet()
            ?: mutableSetOf()
        nextMastered.addAll(newlyMastered.map { it.lowercase() })

        val nextBest = if (isDailyRound) maxOf(prevBest, correctCount) else maxOf(prevBest, correctCount)
        val nextRounds = prefs.getInt(KEY_TOTAL_ROUNDS, 0) + 1

        prefs.edit()
            .putString(KEY_TODAY_DATE, todayStr)
            .putString(KEY_LAST_COMPLETED_DATE, todayStr)
            .putInt(KEY_STREAK_DAYS, nextStreak)
            .putInt(KEY_TODAY_BEST, nextBest)
            .putBoolean(KEY_TODAY_COMPLETED, prevCompleted || isDailyRound || correctCount > 0)
            .putStringSet(KEY_MASTERED_WORDS, nextMastered)
            .putInt(KEY_TOTAL_ROUNDS, nextRounds)
            .apply()

        return loadSnapshot(today)
    }

    companion object {
        private const val PREFS_NAME = "huisheng_daily_challenge_store"
        private const val KEY_TODAY_DATE = "today_date"
        private const val KEY_LAST_COMPLETED_DATE = "last_completed_date"
        private const val KEY_STREAK_DAYS = "streak_days"
        private const val KEY_TODAY_BEST = "today_best_correct"
        private const val KEY_TODAY_COMPLETED = "today_completed"
        private const val KEY_MASTERED_WORDS = "mastered_words"
        private const val KEY_TOTAL_ROUNDS = "total_rounds_completed"
    }
}
