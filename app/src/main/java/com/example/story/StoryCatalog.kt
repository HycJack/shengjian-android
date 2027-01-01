package com.example.story

import androidx.annotation.DrawableRes
import com.example.R

enum class CameraMotion {
    ZOOM_IN,
    ZOOM_OUT,
    PAN_RIGHT,
    PAN_LEFT
}

enum class StoryLevel(
    val id: String,
    val badgeZh: String,
    val labelZh: String,
    val recommendedTtsRate: Float
) {
    STARTER(
        id = "starter",
        badgeZh = "LV.1 入门",
        labelZh = "刚学英语 · 短句好开口",
        recommendedTtsRate = 0.80f
    ),
    BASIC(
        id = "basic",
        badgeZh = "LV.2 基础",
        labelZh = "小短文 · 趣味幽默",
        recommendedTtsRate = 0.88f
    ),
    INTERMEDIATE(
        id = "intermediate",
        badgeZh = "LV.3 进阶",
        labelZh = "情景小剧场 · 反转有趣",
        recommendedTtsRate = 0.92f
    )
}

/**
 * Custom playful vector storybook illustrations used by the 20 extra fun stories so every
 * single card & sentence frame visually matches its exact story without exceeding asset limits.
 */
enum class StoryArtTheme {
    NONE, // Uses bitmap drawableRes
    CAT,
    FROG,
    CAKE,
    ROCKET,
    DUCK,
    TRAIN,
    RAINBOW,
    COOKIE,
    BEAR,
    BALLOON,
    APPLE,
    BIRD,
    ROBOT,
    BEACH,
    PIZZA,
    FLOWER,
    KITE,
    SNOWMAN,
    CROWN,
    DINO,
    // Batch 2 (20 additional fun stories)
    PENGUIN,
    BUNNY,
    BUTTERFLY,
    ICE_CREAM,
    BUS,
    PANDA,
    BOAT,
    CUPCAKE,
    OWL,
    SUBMARINE,
    CAMPFIRE,
    TURTLE,
    CARROT,
    FOX,
    TREASURE,
    UNICORN,
    DOLPHIN,
    PUPPY_CLOUD,
    LANTERN,
    TREEHOUSE,
    // Batch 3 (20 additional fun stories -> 64 total)
    GIRAFFE,
    ELEPHANT,
    WHALE,
    STRAWBERRY,
    HELICOPTER,
    BEE,
    LADYBUG,
    DRUM,
    SOCK,
    MUSHROOM,
    AIRPLANE,
    CHEF,
    SEASHELL,
    OCTOPUS,
    BICYCLE,
    PAINTBRUSH,
    TELESCOPE,
    PIRATE_HAT,
    CLOCK,
    MAGIC_BOOK
}

data class StorySentence(
    val index: Int,
    val english: String,
    val chinese: String,
    val sceneLabel: String,
    val speakingTip: String,
    @DrawableRes val imageRes: Int = 0,
    val artTheme: StoryArtTheme = StoryArtTheme.NONE,
    val cameraMotion: CameraMotion = CameraMotion.ZOOM_IN
)

data class StoryPassage(
    val id: String,
    val titleEn: String,
    val titleZh: String,
    val level: StoryLevel,
    val badge: String,
    val summary: String,
    @DrawableRes val coverRes: Int = 0,
    val coverArtTheme: StoryArtTheme = StoryArtTheme.NONE,
    val accentIndex: Int, // 0=Mango, 1=SkyBlue, 2=Mint, 3=Grape, 4=Berry, 5=Sunny
    val sentences: List<StorySentence>
)

object StoryCatalog {
    /**
     * 4 original gouache-illustrated core stories + 20 fun vector-illustrated stories = 24 total!
     * All copyright-safe, lively, humorous, and graded from Starter LV.1 upward.
     */
    private val coreStories: List<StoryPassage> = listOf(
        StoryPassage(
            id = "hello_rainy_cafe",
            titleEn = "Hello, Rainy Café!",
            titleZh = "你好，雨天小茶馆",
            level = StoryLevel.STARTER,
            badge = "LV.1 入门 · 第 1 篇",
            summary = "下雨啦，一起躲进暖暖的小茶馆，认识 rain、door、tea 这些超实用基础词！",
            coverRes = R.drawable.img_scene_cafe_rain_1798661823223,
            accentIndex = 0,
            sentences = listOf(
                StorySentence(
                    index = 0,
                    english = "Hello! It is raining today.",
                    chinese = "你好！今天下雨啦。",
                    sceneLabel = "第 1 幕 · 下雨啦",
                    speakingTip = "先开心打个招呼 Hello!，语调轻轻往上扬。",
                    imageRes = R.drawable.img_scene_cafe_rain_1798661823223,
                    cameraMotion = CameraMotion.ZOOM_IN
                ),
                StorySentence(
                    index = 1,
                    english = "Let's go into the warm café.",
                    chinese = "我们进暖暖的小茶馆吧。",
                    sceneLabel = "第 2 幕 · 躲雨进屋",
                    speakingTip = "warm café 读得温柔一点，好像真的暖呼呼的。",
                    imageRes = R.drawable.img_scene_cafe_rain_1798661823223,
                    cameraMotion = CameraMotion.PAN_RIGHT
                ),
                StorySentence(
                    index = 2,
                    english = "I see a blue umbrella by the door.",
                    chinese = "我看到门边有一把蓝雨伞。",
                    sceneLabel = "第 3 幕 · 门边蓝伞",
                    speakingTip = "把 blue umbrella 读清楚，可以稍微放慢。",
                    imageRes = R.drawable.img_scene_doorway_stranger_1798661824514,
                    cameraMotion = CameraMotion.ZOOM_IN
                ),
                StorySentence(
                    index = 3,
                    english = "Hot tea is ready on the table.",
                    chinese = "桌上有准备好的热茶。",
                    sceneLabel = "第 4 幕 · 桌边热茶",
                    speakingTip = "Hot tea 重读，感受冒热气的味道。",
                    imageRes = R.drawable.img_scene_hot_tea_1798661824015,
                    cameraMotion = CameraMotion.PAN_LEFT
                ),
                StorySentence(
                    index = 4,
                    english = "Look! The sun is out now!",
                    chinese = "快看！太阳出来啦！",
                    sceneLabel = "第 5 幕 · 雨过天晴",
                    speakingTip = "开心地喊出 Look!，最后一句扬起来更有活力。",
                    imageRes = R.drawable.img_scene_sunny_street_1798661824656,
                    cameraMotion = CameraMotion.ZOOM_OUT
                )
            )
        ),
        StoryPassage(
            id = "tea_and_toast",
            titleEn = "Tea and Toast",
            titleZh = "热茶和黄油吐司",
            level = StoryLevel.STARTER,
            badge = "LV.1 入门 · 第 2 篇",
            summary = "超好跟读的午后下午茶短句：学会打招呼、表达喜欢和夸东西好吃！",
            coverRes = R.drawable.img_scene_hot_tea_1798661824015,
            accentIndex = 1,
            sentences = listOf(
                StorySentence(
                    index = 0,
                    english = "Good afternoon, my friend!",
                    chinese = "下午好，我的朋友！",
                    sceneLabel = "第 1 幕 · 开心问好",
                    speakingTip = "带着笑容读 my friend，像和好朋友见面一样。",
                    imageRes = R.drawable.img_scene_cafe_rain_1798661823223,
                    cameraMotion = CameraMotion.PAN_RIGHT
                ),
                StorySentence(
                    index = 1,
                    english = "I like a cup of hot tea.",
                    chinese = "我喜欢一杯热茶。",
                    sceneLabel = "第 2 幕 · 我喜欢热茶",
                    speakingTip = "cup of 连着轻轻读，不要一个个蹦字。",
                    imageRes = R.drawable.img_scene_hot_tea_1798661824015,
                    cameraMotion = CameraMotion.ZOOM_IN
                ),
                StorySentence(
                    index = 2,
                    english = "This warm toast tastes so good!",
                    chinese = "这块热吐司太好吃啦！",
                    sceneLabel = "第 3 幕 · 香喷喷吐司",
                    speakingTip = "拉长 so good，读出开心的满足感。",
                    imageRes = R.drawable.img_scene_hot_tea_1798661824015,
                    cameraMotion = CameraMotion.PAN_RIGHT
                ),
                StorySentence(
                    index = 3,
                    english = "Let's read a fun picture book.",
                    chinese = "我们一起看有趣的绘本吧。",
                    sceneLabel = "第 4 幕 · 一起看书",
                    speakingTip = "fun picture book 轻快读出节奏感。",
                    imageRes = R.drawable.img_scene_hot_tea_1798661824015,
                    cameraMotion = CameraMotion.ZOOM_OUT
                ),
                StorySentence(
                    index = 4,
                    english = "What a happy rainy day!",
                    chinese = "真是个开心的下雨天！",
                    sceneLabel = "第 5 幕 · 快乐时光",
                    speakingTip = "happy 轻轻重读，结尾欢快上扬。",
                    imageRes = R.drawable.img_scene_sunny_street_1798661824656,
                    cameraMotion = CameraMotion.ZOOM_IN
                )
            )
        ),
        StoryPassage(
            id = "whose_umbrella",
            titleEn = "Whose Umbrella?",
            titleZh = "这是谁的雨伞？",
            level = StoryLevel.STARTER,
            badge = "LV.1 入门 · 第 3 篇",
            summary = "超有趣的小对话！学会用英语礼貌询问“这是你的吗？”和说“谢谢”。",
            coverRes = R.drawable.img_scene_doorway_stranger_1798661824514,
            accentIndex = 2,
            sentences = listOf(
                StorySentence(
                    index = 0,
                    english = "The rain stops. Time to go home!",
                    chinese = "雨停啦，该回家了！",
                    sceneLabel = "第 1 幕 · 雨停啦",
                    speakingTip = "Time to go home! 读出轻快出发的感觉。",
                    imageRes = R.drawable.img_scene_doorway_stranger_1798661824514,
                    cameraMotion = CameraMotion.ZOOM_IN
                ),
                StorySentence(
                    index = 1,
                    english = "Wait! Where is my blue umbrella?",
                    chinese = "等等！我的蓝雨伞在哪儿？",
                    sceneLabel = "第 2 幕 · 找雨伞",
                    speakingTip = "Wait! 稍微拉长，问句结尾往上扬。",
                    imageRes = R.drawable.img_scene_doorway_stranger_1798661824514,
                    cameraMotion = CameraMotion.PAN_LEFT
                ),
                StorySentence(
                    index = 2,
                    english = "Excuse me, is this your umbrella?",
                    chinese = "请问，这是你的雨伞吗？",
                    sceneLabel = "第 3 幕 · 礼貌询问",
                    speakingTip = "Excuse me 要温柔有礼貌，问句结尾上扬。",
                    imageRes = R.drawable.img_scene_two_umbrellas_1798661825144,
                    cameraMotion = CameraMotion.ZOOM_IN
                ),
                StorySentence(
                    index = 3,
                    english = "Haha, look at the little name!",
                    chinese = "哈哈，快看手柄上的小名字！",
                    sceneLabel = "第 4 幕 · 发现小秘密",
                    speakingTip = "Haha 真的笑出来，读出好玩的语气。",
                    imageRes = R.drawable.img_scene_two_umbrellas_1798661825144,
                    cameraMotion = CameraMotion.ZOOM_OUT
                ),
                StorySentence(
                    index = 4,
                    english = "Look! Here is your blue umbrella!",
                    chinese = "看！这把才是你的蓝雨伞！",
                    sceneLabel = "第 5 幕 · 找到啦",
                    speakingTip = "Here is 要读得惊喜又清楚。",
                    imageRes = R.drawable.img_scene_sunny_street_1798661824656,
                    cameraMotion = CameraMotion.ZOOM_IN
                ),
                StorySentence(
                    index = 5,
                    english = "Thank you so much! Bye-bye!",
                    chinese = "太谢谢你啦！拜拜！",
                    sceneLabel = "第 6 幕 · 开心道谢",
                    speakingTip = "最后 Bye-bye 甜甜挥手告别。",
                    imageRes = R.drawable.img_scene_sunny_street_1798661824656,
                    cameraMotion = CameraMotion.PAN_RIGHT
                )
            )
        ),
        StoryPassage(
            id = "the_blue_umbrella",
            titleEn = "The Blue Umbrella",
            titleZh = "那把蓝雨伞",
            level = StoryLevel.BASIC,
            badge = "LV.2 基础 · 第 4 篇",
            summary = "经典新概念二风格幽默小故事：两把一模一样的蓝雨伞和一场温暖乌龙。",
            coverRes = R.drawable.img_scene_sunny_street_1798661824656,
            accentIndex = 3,
            sentences = listOf(
                StorySentence(
                    index = 0,
                    english = "Yesterday afternoon, I hurried into a small café to escape a sudden London shower.",
                    chinese = "昨天下午，为了躲避伦敦突如其来的阵雨，我匆忙跑进了一家小咖啡馆。",
                    sceneLabel = "第 1 幕 · 骤雨街角",
                    speakingTip = "重读 hurried 和 sudden，带出匆忙避雨的画面感。",
                    imageRes = R.drawable.img_scene_cafe_rain_1798661823223,
                    cameraMotion = CameraMotion.ZOOM_IN
                ),
                StorySentence(
                    index = 1,
                    english = "Before sitting down, I placed my favorite blue umbrella beside the wooden door.",
                    chinese = "坐下之前，我把自己最喜欢的蓝雨伞靠在了木门旁边。",
                    sceneLabel = "第 2 幕 · 门边蓝伞",
                    speakingTip = "favorite blue umbrella 连读自然，wooden door 稳稳落下。",
                    imageRes = R.drawable.img_scene_cafe_rain_1798661823223,
                    cameraMotion = CameraMotion.PAN_RIGHT
                ),
                StorySentence(
                    index = 2,
                    english = "Over a cup of hot tea, I watched the raindrops race slowly down the window.",
                    chinese = "喝着一杯热茶，我看着雨滴在玻璃窗上缓缓赛跑。",
                    sceneLabel = "第 3 幕 · 窗前热茶",
                    speakingTip = "放慢节奏，拉长 slowly，读出安静惬意的感觉。",
                    imageRes = R.drawable.img_scene_hot_tea_1798661824015,
                    cameraMotion = CameraMotion.PAN_LEFT
                ),
                StorySentence(
                    index = 3,
                    english = "When the rain finally stopped, I stood up and noticed my umbrella had vanished.",
                    chinese = "雨终于停了，我站起身，却发现我的雨伞不见了。",
                    sceneLabel = "第 4 幕 · 雨停寻伞",
                    speakingTip = "had vanished 稍微加重，在 stopped 后短停半拍。",
                    imageRes = R.drawable.img_scene_doorway_stranger_1798661824514,
                    cameraMotion = CameraMotion.ZOOM_IN
                ),
                StorySentence(
                    index = 4,
                    english = "A polite gentleman in a tweed coat was holding it near the doorway.",
                    chinese = "一位穿着粗花呢外套的绅士正站在门口拿着它。",
                    sceneLabel = "第 5 幕 · 门口绅士",
                    speakingTip = "polite gentleman 语调柔和，holding it 连读流畅。",
                    imageRes = R.drawable.img_scene_doorway_stranger_1798661824514,
                    cameraMotion = CameraMotion.PAN_RIGHT
                ),
                StorySentence(
                    index = 5,
                    english = "\"Excuse me,\" I laughed, \"I think that blue umbrella actually belongs to me.\"",
                    chinese = "“不好意思，”我笑着说，“我觉得那把蓝雨伞好像是我的。”",
                    sceneLabel = "第 6 幕 · 尴尬搭话",
                    speakingTip = "引号部分带出笑意，actually 轻轻抬高音调。",
                    imageRes = R.drawable.img_scene_two_umbrellas_1798661825144,
                    cameraMotion = CameraMotion.ZOOM_IN
                ),
                StorySentence(
                    index = 6,
                    english = "He checked the wooden handle and smiled warmly, for it had his initials carved inside.",
                    chinese = "他看了看木质手柄，温暖地笑了，因为里面刻着他的名字缩写。",
                    sceneLabel = "第 7 幕 · 手柄刻字",
                    speakingTip = "smiled warmly 要有画面感，initials 清晰发重音。",
                    imageRes = R.drawable.img_scene_two_umbrellas_1798661825144,
                    cameraMotion = CameraMotion.ZOOM_OUT
                ),
                StorySentence(
                    index = 7,
                    english = "Just then, the waiter returned mine from behind the counter—I had simply taken the wrong seat!",
                    chinese = "就在这时，服务员从柜台后面把我的伞拿了出来——原来我只是坐错了位置！",
                    sceneLabel = "第 8 幕 · 幽默反转",
                    speakingTip = "破折号后停顿半秒，尾句读出恍然大悟的笑感。",
                    imageRes = R.drawable.img_scene_sunny_street_1798661824656,
                    cameraMotion = CameraMotion.ZOOM_IN
                )
            )
        )
    )

    val stories: List<StoryPassage> =
        coreStories +
            ExtraStories.twentyFunStories +
            ExtraStories2.twentyMoreFunStories +
            ExtraStories3.twentyMoreStories

    val featuredStory: StoryPassage get() = stories.first()

    fun findById(id: String): StoryPassage = stories.firstOrNull { it.id == id } ?: featuredStory
}
