package com.example.dub

import android.content.Context

enum class BadgeVisualKind {
    MIC,
    STAR,
    BOOK,
    CROWN,
    VOLUME,
    TROPHY,
    SPARKLE,
    ROCKET,
    MEDAL,
    GRADUATION,
    RAINBOW
}

data class AchievementBadge(
    val id: String,
    val titleZh: String,
    val subtitleZh: String,
    val ruleHintZh: String,
    val target: Int,
    val accentIndex: Int, // 0=Mango, 1=SkyBlue, 2=Mint, 3=Grape, 4=Berry, 5=Sunny
    val visualKind: BadgeVisualKind
)

data class AchievementStats(
    val totalRecordedSentences: Int = 0,
    val completedStoryCount: Int = 0,
    val completedStarterCount: Int = 0,
    val completedBasicCount: Int = 0,
    val completedIntermediateCount: Int = 0,
    val bestSentenceScore: Int = 0,
    val threeStarSentencesCount: Int = 0
)

data class BadgeStatus(
    val badge: AchievementBadge,
    val current: Int,
    val unlocked: Boolean
) {
    val progressFraction: Float
        get() = (current.toFloat() / badge.target.coerceAtLeast(1).toFloat()).coerceIn(0f, 1f)
}

/**
 * 12 playful kid-friendly achievement badges unlocked honestly by real recordings,
 * completed stories, level milestones, and real acoustic PracticeScorer scores.
 */
object AchievementCatalog {
    val allBadges: List<AchievementBadge> = listOf(
        AchievementBadge(
            id = "first_take",
            titleZh = "初试啼声",
            subtitleZh = "勇敢开口第一句",
            ruleHintZh = "完成任意 1 句配音录音",
            target = 1,
            accentIndex = 0,
            visualKind = BadgeVisualKind.MIC
        ),
        AchievementBadge(
            id = "first_story",
            titleZh = "故事新星",
            subtitleZh = "录完一整篇绘本",
            ruleHintZh = "完整配音 1 篇故事",
            target = 1,
            accentIndex = 5,
            visualKind = BadgeVisualKind.STAR
        ),
        AchievementBadge(
            id = "stories_3",
            titleZh = "爱讲小达人",
            subtitleZh = "连讲三篇超棒",
            ruleHintZh = "完整配音 3 篇故事",
            target = 3,
            accentIndex = 2,
            visualKind = BadgeVisualKind.BOOK
        ),
        AchievementBadge(
            id = "stories_5",
            titleZh = "绘本小收藏家",
            subtitleZh = "五篇作品集齐啦",
            ruleHintZh = "完整配音 5 篇故事",
            target = 5,
            accentIndex = 1,
            visualKind = BadgeVisualKind.MEDAL
        ),
        AchievementBadge(
            id = "stories_10",
            titleZh = "小小演说家",
            subtitleZh = "十篇故事难不倒",
            ruleHintZh = "完整配音 10 篇故事",
            target = 10,
            accentIndex = 3,
            visualKind = BadgeVisualKind.ROCKET
        ),
        AchievementBadge(
            id = "stories_20",
            titleZh = "故事大王",
            subtitleZh = "闪耀全场的声音",
            ruleHintZh = "完整配音 20 篇故事",
            target = 20,
            accentIndex = 4,
            visualKind = BadgeVisualKind.CROWN
        ),
        AchievementBadge(
            id = "score_85",
            titleZh = "音量小喇叭",
            subtitleZh = "声音响亮又好听",
            ruleHintZh = "单句评分达到 85 分",
            target = 85,
            accentIndex = 1,
            visualKind = BadgeVisualKind.VOLUME
        ),
        AchievementBadge(
            id = "score_95",
            titleZh = "高分小天才",
            subtitleZh = "超级自信满分范儿",
            ruleHintZh = "单句评分达到 95 分",
            target = 95,
            accentIndex = 5,
            visualKind = BadgeVisualKind.TROPHY
        ),
        AchievementBadge(
            id = "three_stars_5",
            titleZh = "三星闪闪",
            subtitleZh = "五句全三星亮晶晶",
            ruleHintZh = "累计 5 句获得 3 颗星",
            target = 5,
            accentIndex = 0,
            visualKind = BadgeVisualKind.SPARKLE
        ),
        AchievementBadge(
            id = "three_stars_15",
            titleZh = "星星雨冠军",
            subtitleZh = "十五句三星超厉害",
            ruleHintZh = "累计 15 句获得 3 颗星",
            target = 15,
            accentIndex = 4,
            visualKind = BadgeVisualKind.STAR
        ),
        AchievementBadge(
            id = "starter_5",
            titleZh = "入门小毕业",
            subtitleZh = "基础开口稳稳拿捏",
            ruleHintZh = "完成 5 篇 LV.1 入门故事",
            target = 5,
            accentIndex = 2,
            visualKind = BadgeVisualKind.GRADUATION
        ),
        AchievementBadge(
            id = "all_levels",
            titleZh = "全能小主播",
            subtitleZh = "三个等级全解锁",
            ruleHintZh = "LV.1 / LV.2 / LV.3 各完成 1 篇",
            target = 3,
            accentIndex = 3,
            visualKind = BadgeVisualKind.RAINBOW
        )
    )

    fun evaluateAll(stats: AchievementStats): List<BadgeStatus> = allBadges.map { badge ->
        val current = when (badge.id) {
            "first_take" -> stats.totalRecordedSentences
            "first_story", "stories_3", "stories_5", "stories_10", "stories_20" -> stats.completedStoryCount
            "score_85", "score_95" -> stats.bestSentenceScore
            "three_stars_5", "three_stars_15" -> stats.threeStarSentencesCount
            "starter_5" -> stats.completedStarterCount
            "all_levels" ->
                (if (stats.completedStarterCount > 0) 1 else 0) +
                    (if (stats.completedBasicCount > 0) 1 else 0) +
                    (if (stats.completedIntermediateCount > 0) 1 else 0)
            else -> 0
        }
        BadgeStatus(
            badge = badge,
            current = current.coerceAtMost(badge.target),
            unlocked = current >= badge.target
        )
    }
}

/**
 * Lightweight local SharedPreferences store remembering the highest acoustic score seen,
 * total 3-star sentences achieved, and which badges have already popped their unlock banner.
 */
class BadgeProgressStore(context: Context) {
    private val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun loadBestScore(): Int = prefs.getInt(KEY_BEST_SCORE, 0)

    fun recordBestScore(score: Int): Int {
        val next = maxOf(loadBestScore(), score)
        if (next != loadBestScore()) {
            prefs.edit().putInt(KEY_BEST_SCORE, next).apply()
        }
        return next
    }

    fun loadThreeStarKeys(): Set<String> =
        prefs.getStringSet(KEY_THREE_STAR_KEYS, emptySet())?.toSet().orEmpty()

    fun setThreeStarKeys(keys: Set<String>) {
        prefs.edit().putStringSet(KEY_THREE_STAR_KEYS, keys).apply()
    }

    fun markThreeStarKey(storyId: String, sentenceIndex: Int): Set<String> {
        val current = loadThreeStarKeys().toMutableSet()
        if (current.add("$storyId#$sentenceIndex")) {
            setThreeStarKeys(current)
        }
        return current
    }

    fun removeThreeStarKey(storyId: String, sentenceIndex: Int): Set<String> {
        val current = loadThreeStarKeys().toMutableSet()
        if (current.remove("$storyId#$sentenceIndex")) {
            setThreeStarKeys(current)
        }
        return current
    }

    fun loadCelebratedBadgeIds(): Set<String> =
        prefs.getStringSet(KEY_CELEBRATED_BADGES, emptySet())?.toSet().orEmpty()

    fun markBadgesCelebrated(ids: Collection<String>) {
        val current = loadCelebratedBadgeIds().toMutableSet()
        if (current.addAll(ids)) {
            prefs.edit().putStringSet(KEY_CELEBRATED_BADGES, current).apply()
        }
    }

    companion object {
        private const val PREFS_NAME = "huisheng_badge_store"
        private const val KEY_BEST_SCORE = "best_score"
        private const val KEY_THREE_STAR_KEYS = "three_star_keys"
        private const val KEY_CELEBRATED_BADGES = "celebrated_badge_ids"
    }
}
