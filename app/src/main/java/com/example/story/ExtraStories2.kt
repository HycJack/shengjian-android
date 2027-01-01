package com.example.story

/**
 * Batch 2: 20 more brand-new playful, funny, copyright-safe English stories for kids & beginners!
 * Graded cleanly: 10 LV.1 Starter (5 lines each) + 7 LV.2 Basic (6 lines each) + 3 LV.3 Intermediate (6 lines each) = 110 sentences.
 */
object ExtraStories2 {
    private fun story(
        id: String,
        titleEn: String,
        titleZh: String,
        level: StoryLevel,
        badge: String,
        summary: String,
        theme: StoryArtTheme,
        accent: Int,
        lines: List<Triple<String, String, String>>
    ): StoryPassage = StoryPassage(
        id = id,
        titleEn = titleEn,
        titleZh = titleZh,
        level = level,
        badge = badge,
        summary = summary,
        coverArtTheme = theme,
        accentIndex = accent,
        sentences = lines.mapIndexed { idx, (en, zh, tip) ->
            StorySentence(
                index = idx,
                english = en,
                chinese = zh,
                sceneLabel = "第 ${idx + 1} 幕",
                speakingTip = tip,
                artTheme = theme,
                cameraMotion = when (idx % 4) {
                    0 -> CameraMotion.ZOOM_IN
                    1 -> CameraMotion.PAN_RIGHT
                    2 -> CameraMotion.PAN_LEFT
                    else -> CameraMotion.ZOOM_OUT
                }
            )
        }
    )

    val twentyMoreFunStories: List<StoryPassage> = listOf(
        // ---- 10 New LV.1 Starter Stories (50 sentences) ----
        story(
            id = "waddling_penguin_dance",
            titleEn = "Waddle, Little Penguin!",
            titleZh = "摇摇摆摆小企鹅",
            level = StoryLevel.STARTER,
            badge = "LV.1 入门 · 冰雪动物",
            summary = "圆滚滚的小企鹅在冰面上摇摇摆摆走路，一不小心溜出了一串漂亮滑痕！",
            theme = StoryArtTheme.PENGUIN,
            accent = 1,
            lines = listOf(
                Triple("Pip is a cute black penguin.", "皮普是一只可爱的黑企鹅。", "cute black penguin 读得圆润可爱。"),
                Triple("He lives on shiny cold ice.", "他住在亮晶晶的冷冰面上。", "shiny cold 轻轻强调质感。"),
                Triple("Waddle left, then waddle right!", "向左摇摇，再向右摇摇！", "边读边左右摇晃很有节奏。"),
                Triple("Whee! He slides on his belly!", "嗖！他用肚皮滑起来啦！", "拉长 Whee! 读出滑冰的快乐。"),
                Triple("Splash! Time for a happy swim!", "扑通！开心游泳时间到啦！", "Splash! 欢快上扬收尾。")
            )
        ),
        story(
            id = "fluffy_bunny_hops",
            titleEn = "Hop, Little Bunny!",
            titleZh = "爱蹦跳的小白兔",
            level = StoryLevel.STARTER,
            badge = "LV.1 入门 · 森林朋友",
            summary = "小白兔露露竖起长耳朵，在开满野花的草地上蹦蹦跳跳找朋友！",
            theme = StoryArtTheme.BUNNY,
            accent = 4,
            lines = listOf(
                Triple("Lulu is a soft white bunny.", "露露是一只软软的小白兔。", "soft white 读得轻柔温暖。"),
                Triple("Look at her two long ears!", "快看她那两只长长的耳朵！", "two long ears 清晰加重。"),
                Triple("Hop, hop, over the green grass!", "蹦呀蹦，跳过绿绿的小草地！", "Hop, hop 读出小兔弹跳感。"),
                Triple("She smells a sweet pink flower.", "她闻到了一朵香甜的小粉花。", "sweet pink 温柔拉长一点。"),
                Triple("Good morning, happy little grass!", "早上好呀，快乐的小草地！", "开心地打招呼收尾。")
            )
        ),
        story(
            id = "dancing_butterfly_wings",
            titleEn = "Fly, Pretty Butterfly!",
            titleZh = "彩翅膀小蝴蝶",
            level = StoryLevel.STARTER,
            badge = "LV.1 入门 · 花园捉迷藏",
            summary = "一只穿着花裙子的小蝴蝶飞过花园，最后停在了我的小鼻尖上！",
            theme = StoryArtTheme.BUTTERFLY,
            accent = 3,
            lines = listOf(
                Triple("Look at that bright butterfly!", "快看那只亮丽的小蝴蝶！", "bright butterfly 语调明亮。"),
                Triple("Her wings are yellow and blue.", "她的翅膀是黄色和蓝色的。", "yellow and blue 清晰分开读。"),
                Triple("She flies up into the sun.", "她飞向高高的太阳光里。", "up into 声音轻轻往上飘。"),
                Triple("Now she sits on my nose!", "现在她停在我的鼻尖上啦！", "压低一点笑声，像怕吓跑她。"),
                Triple("Hold still! Do not sneeze!", "别动哦！可千万别打喷嚏！", "俏皮紧张地读 Do not sneeze!")
            )
        ),
        story(
            id = "melting_ice_cream_cone",
            titleEn = "Yummy Ice Cream!",
            titleZh = "快要化掉的冰淇淋",
            level = StoryLevel.STARTER,
            badge = "LV.1 入门 · 夏日甜品",
            summary = "大太阳下拿着双球冰淇淋，滴答滴答快要化掉啦，赶紧大口舔一口！",
            theme = StoryArtTheme.ICE_CREAM,
            accent = 4,
            lines = listOf(
                Triple("The summer sun is very hot.", "夏天的太阳真是暖烘烘。", "very hot 轻轻拉长。"),
                Triple("I have a big pink cone.", "我有一个大大的粉甜筒。", "big pink cone 读得开心。"),
                Triple("Oh no! One drop falls down!", "哎呀！一滴掉下来啦！", "Oh no! 惊讶地往上扬。"),
                Triple("Lick fast before it melts!", "快点舔一口，别化掉啦！", "稍微加快语速更有画面感。"),
                Triple("Mmm, cold and super sweet!", "嗯，冰冰凉又超级甜！", "满意地读出 Mmm!")
            )
        ),
        story(
            id = "yellow_school_bus_song",
            titleEn = "Beep! Here Comes the Bus",
            titleZh = "嘀嘀！黄色小校车",
            level = StoryLevel.STARTER,
            badge = "LV.1 入门 · 上学路上",
            summary = "嘀嘀嘀！圆圆车轮转呀转，黄色小校车接上小朋友们去幼儿园啦！",
            theme = StoryArtTheme.BUS,
            accent = 5,
            lines = listOf(
                Triple("Beep, beep! The yellow bus stops.", "嘀嘀！黄色校车停下来啦。", "清脆学两声 Beep, beep!"),
                Triple("The big doors open wide!", "大大车门敞得开开的！", "open wide 拉开声音。"),
                Triple("Climb up and take a seat.", "爬上去找个舒服座位吧。", "轻快友善地读 take a seat。"),
                Triple("Round and round go the wheels.", "车轮圆圆转呀转不停。", "读出唱歌一样的摇摆节奏。"),
                Triple("Hello school! Let's play together!", "学校你好！我们一起玩吧！", "充满活力结束这句。")
            )
        ),
        story(
            id = "sleepy_panda_bamboo",
            titleEn = "Snack Time for Panda",
            titleZh = "爱吃竹子的小熊猫",
            level = StoryLevel.STARTER,
            badge = "LV.1 入门 · 国宝趣事",
            summary = "圆嘟嘟的大熊猫抱着翠绿小竹子，咔嚓咔嚓吃饱了就打起了小呼噜！",
            theme = StoryArtTheme.PANDA,
            accent = 2,
            lines = listOf(
                Triple("Meet Bao, my round black panda.", "认识一下宝宝，圆圆的大熊猫。", "round black panda 声音软乎乎。"),
                Triple("He holds a tall green bamboo.", "他抱着一根高高的绿竹子。", "tall green 清晰重读。"),
                Triple("Munch, munch! He loves his lunch.", "嚼呀嚼！他最爱他的午饭啦。", "Munch, munch 读出脆脆感。"),
                Triple("Now his tummy is so full.", "现在他的小肚子吃得鼓鼓的。", "so full 语调圆润可爱。"),
                Triple("Sweet dreams, sleepy panda bear!", "做个好梦吧，困困小熊猫！", "轻轻温柔收尾。")
            )
        ),
        story(
            id = "paper_boat_puddle",
            titleEn = "Sail My Little Boat",
            titleZh = "水坑里的小纸船",
            level = StoryLevel.STARTER,
            badge = "LV.1 入门 · 雨后游戏",
            summary = "雨后路边出现了一面亮亮的小水坑，我们折了一只小红纸船去探险！",
            theme = StoryArtTheme.BOAT,
            accent = 1,
            lines = listOf(
                Triple("I fold a tiny red boat.", "我折了一只小小红纸船。", "tiny red boat 轻快可爱。"),
                Triple("Put it on the blue water.", "把它轻轻放进蓝水里。", "blue water 柔和平稳。"),
                Triple("Blow, blow! Go, little boat!", "吹呀吹！快出发小纸船！", "像吹气一样轻读 Blow, blow!"),
                Triple("Look! It sails past a leaf!", "看呀！它驶过了一片树叶！", "sails past 连读顺畅。"),
                Triple("Yay! You are a brave captain!", "耶！你是最勇敢的小船长！", "欢呼鼓励 brave captain!")
            )
        ),
        story(
            id = "sprinkle_cupcake_party",
            titleEn = "One Sweet Cupcake",
            titleZh = "彩虹糖纸杯蛋糕",
            level = StoryLevel.STARTER,
            badge = "LV.1 入门 · 烘焙厨房",
            summary = "挤上白白的奶油，再撒一把五颜六色的彩虹糖，小蛋糕闪闪发光！",
            theme = StoryArtTheme.CUPCAKE,
            accent = 0,
            lines = listOf(
                Triple("Let's bake a tiny cupcake today!", "我们今天烤个小纸杯蛋糕吧！", "tiny cupcake 轻快甜蜜。"),
                Triple("Swirl white cream on top!", "在顶上转圈挤上白奶油！", "Swirl 读出转圈圈的感觉。"),
                Triple("Add a cherry, bright and red.", "放上一颗又红又亮的小樱桃。", "bright and red 清晰脆亮。"),
                Triple("Shake some rainbow sprinkles on!", "再撒一点五彩糖针上去！", "撒糖针一样俏皮轻跳。"),
                Triple("One for me, one for you!", "一个给我，一个给你！", "开心分享收尾。")
            )
        ),
        story(
            id = "wise_night_owl_hoot",
            titleEn = "Hoo Goes There?",
            titleZh = "树梢上的小猫头鹰",
            level = StoryLevel.STARTER,
            badge = "LV.1 入门 · 晚安故事",
            summary = "月亮升起的时候，大眼睛小猫头鹰在树枝上呼呼唱歌，守护安静的森林！",
            theme = StoryArtTheme.OWL,
            accent = 3,
            lines = listOf(
                Triple("The stars shine in the sky.", "小星星在夜空中亮晶晶。", "温柔安静地读 stars shine。"),
                Triple("Ollie the owl opens his eyes.", "猫头鹰奥利睁开了大眼睛。", "opens his eyes 惊喜一点。"),
                Triple("Hoo, hoo! Who is awake?", "咕咕！是谁还醒着呀？", "模仿可爱猫头鹰 Hoo, hoo!"),
                Triple("Only a sleepy little mouse!", "原来只有一只困困小老鼠！", "轻轻笑着回答。"),
                Triple("Good night, forest friends!", "晚安啦，森林好朋友们！", "柔柔地结束。")
            )
        ),
        story(
            id = "carrot_crunch_garden",
            titleEn = "Pull the Big Carrot!",
            titleZh = "拔出一根大胡萝卜",
            level = StoryLevel.STARTER,
            badge = "LV.1 入门 · 菜园劳动",
            summary = "菜园里的橘色胡萝卜藏得太深啦，一二三大家一起用力拔出来！",
            theme = StoryArtTheme.CARROT,
            accent = 0,
            lines = listOf(
                Triple("See these leafy green tops?", "看到这些绿油油的叶子了吗？", "问句结尾轻轻往上扬。"),
                Triple("A giant carrot hides below.", "下面藏着一根大胡萝卜。", "giant carrot 重读显得很大！"),
                Triple("Pull, pull with both hands!", "用两只手一起拉呀拉！", "Pull, pull 读出使劲感。"),
                Triple("Pop! Out comes the orange root!", "波！橘色大萝卜出来啦！", "Pop! 脆亮跳一下！"),
                Triple("Yum! Crunchy soup for dinner!", "真香！晚餐有脆甜萝卜汤啦！", "开心欢呼 Yum!")
            )
        ),

        // ---- 7 New LV.2 Basic Fun Stories (42 sentences) ----
        story(
            id = "yellow_submarine_bubble",
            titleEn = "Dive in the Submarine",
            titleZh = "黄色小潜艇出海啦",
            level = StoryLevel.BASIC,
            badge = "LV.2 基础 · 海底探秘",
            summary = "坐上圆圆窗子的黄色潜艇，潜到蔚蓝海底和吐泡泡的小鱼挥手打招呼！",
            theme = StoryArtTheme.SUBMARINE,
            accent = 5,
            lines = listOf(
                Triple("Our bright yellow submarine sinks gently below the waves.", "我们亮黄色的小潜艇轻轻潜入海浪下面。", "gently below 放柔放慢。"),
                Triple("Through the round glass window, blue bubbles race upward.", "透过圆玻璃窗，蓝泡泡争先恐后往上飘。", "race upward 轻快上扬。"),
                Triple("A shy striped fish peeks inside with big curious eyes.", "一只害羞的条纹鱼睁大好奇的眼睛往里偷看。", "peeks inside 带点神秘感。"),
                Triple("Soon a smiling sea turtle glides right past the nose.", "很快一只微笑的海龟从艇尖旁缓缓滑过。", "glides right past 顺滑流畅。"),
                Triple("Blink! We flash our little headlight to say hello.", "闪闪！我们眨眨小探照灯向它打招呼。", "Blink! 灵动清晰。"),
                Triple("Up to the sunny surface we go for warm dry towels!", "回到阳光海面啦，快拿暖暖的干毛巾！", "开心温暖收尾。")
            )
        ),
        story(
            id = "cozy_campfire_stars",
            titleEn = "Songs by the Campfire",
            titleZh = "温暖的露营篝火",
            level = StoryLevel.BASIC,
            badge = "LV.2 基础 · 户外露营",
            summary = "搭起小帐篷点亮暖暖的篝火，烤着甜棉花糖，听爷爷讲好笑的星星故事！",
            theme = StoryArtTheme.CAMPFIRE,
            accent = 0,
            lines = listOf(
                Triple("As twilight arrived, Dad built a tiny safe campfire.", "黄昏降临时，爸爸搭起了一堆安全的小篝火。", "tiny safe campfire 语气温馨。"),
                Triple("Orange sparks floated upward like sleepy golden fireflies.", "橙色小火花飘向夜空，像困倦的金萤火虫。", "golden fireflies 读出画面感。"),
                Triple("We toasted fluffy marshmallows until they turned lightly brown.", "我们烤着松软的棉花糖，直到它们变得微微焦黄。", "fluffy 轻软重读。"),
                Triple("Mine puffed up so big it almost slipped off the stick!", "我的膨胀得超大，差点从树枝上滑下去！", "almost slipped 带出小紧张与笑意。"),
                Triple("Then everyone hummed happy camp songs under silver stars.", "然后大家在银色星空下哼起了快乐的营地歌谣。", "银色星空下声音柔柔的。"),
                Triple("Sleeping inside our cozy tent felt like a real adventure!", "睡在暖暖小帐篷里，感觉像一场真正的探险！", "real adventure 满是自豪。")
            )
        ),
        story(
            id = "speedy_turtle_race",
            titleEn = "Toby's Shortcut",
            titleZh = "慢慢小乌龟的智慧",
            level = StoryLevel.BASIC,
            badge = "LV.2 基础 · 寓言新编",
            summary = "小乌龟托比跑不快，但他一路捡起迷路的小松果送回树妈妈身边，赢得了最好的奖牌！",
            theme = StoryArtTheme.TURTLE,
            accent = 2,
            lines = listOf(
                Triple("Toby the turtle walked slowly along the sunny garden path.", "小乌龟托比沿着阳光花园小路慢慢往前走。", "slowly 真的放慢一点读。"),
                Triple("While speedy squirrels zoomed past, Toby checked every corner.", "当飞快的小松鼠嗖地跑过时，托比仔细看着每个角落。", "zoomed past 与仔细形成对比。"),
                Triple("He found a lost baby pine cone stuck beside a pebble.", "他发现一颗迷路的小松果卡在小石子旁边。", "lost baby 声音怜爱轻柔。"),
                Triple("Carefully, Toby carried it on his bumpy green shell.", "托比小心翼翼地把它驮在坑洼不平的绿背壳上。", "carefully 稳稳读出。"),
                Triple("Mother Pine cheered happily when her little cone came home.", "松树妈妈看到小宝贝回家，开心地欢呼起来。", "cheered happily 明亮欢快。"),
                Triple("Toby didn't win the race—he won a shiny leaf medal!", "托比没拿跑步第一，却赢得了闪亮亮的树叶奖牌！", "破折号后自豪微笑着读。")
            )
        ),
        story(
            id = "clever_fox_scarf",
            titleEn = "The Red Fox's Scarf",
            titleZh = "小红狐的暖围巾",
            level = StoryLevel.BASIC,
            badge = "LV.2 基础 · 秋日童话",
            summary = "秋风吹落金黄树叶，小红狐不小心把围巾挂在了矮树上，没想到小麻雀拿它当暖窝啦！",
            theme = StoryArtTheme.FOX,
            accent = 0,
            lines = listOf(
                Triple("Rustle, rustle! Crisp autumn leaves covered the forest trail.", "沙沙沙！干爽的秋叶铺满了森林小路。", "模仿树叶声 Rustle, rustle!"),
                Triple("Freddy Fox wrapped a bright blue scarf around his neck.", "小狐狸弗雷迪把亮蓝围巾绕在脖子上。", "bright blue scarf 读清楚。"),
                Triple("A playful gust lifted one end right onto a low branch.", "一阵调皮的风把围巾一角吹挂到了矮树枝上。", "playful gust 轻快跳跃。"),
                Triple("When Freddy ran back, two tiny sparrows sat inside cozy wool.", "弗雷迪跑回来时，两只小麻雀正窝在暖羊毛里。", "tiny sparrows 温柔放轻。"),
                Triple("They chirped so sweetly that Freddy smiled with warm ears.", "它们叽叽叫得太甜啦，弗雷迪笑得耳朵都暖了。", "smiled with warm ears 超可爱。"),
                Triple("He decided to share half the scarf until winter ended!", "他决定把半条围巾借给它们，直到冬天结束！", "满满温柔收尾。")
            )
        ),
        story(
            id = "backyard_treasure_map",
            titleEn = "The Mystery Map",
            titleZh = "后院藏宝图",
            level = StoryLevel.BASIC,
            badge = "LV.2 基础 · 寻宝游戏",
            summary = "妈妈画了一张神奇的藏宝图，顺着十步大树和三块石头挖呀挖，找到了装满贴纸的小铁盒！",
            theme = StoryArtTheme.TREASURE,
            accent = 5,
            lines = listOf(
                Triple("One rainy Saturday, Mom handed me a crumpled paper map.", "一个下雨的周六，妈妈递给我一张皱巴巴的藏宝图。", "crumpled paper map 充满好奇。"),
                Triple("A bold red cross waited beneath the oldest oak tree.", "一个大红叉叉画在最古老的橡树下面。", "bold red cross 重读强调。"),
                Triple("Counting ten big steps, I spotted three smooth gray stones.", "我数了十大步，发现了三块光滑的灰石头。", "数步节奏明快。"),
                Triple("My heart thumped wildly as I lifted the middle stone.", "当我搬开中间那块石头时，心怦怦跳得飞快。", "thumped wildly 激动轻促。"),
                Triple("Inside gleamed a tin box packed with shiny star stickers!", "里面闪闪发光的是个铁盒，装满了亮星星贴纸！", "shiny star stickers 惊喜喊出。"),
                Triple("Best rainy treasure hunt I ever had with Mom!", "和妈妈一起玩的这次雨天寻宝真是太棒啦！", "充满幸福感结束。")
            )
        ),
        story(
            id = "splashy_dolphin_jump",
            titleEn = "Playful Ocean Dolphin",
            titleZh = "跃出海面的小海豚",
            level = StoryLevel.BASIC,
            badge = "LV.2 基础 · 海洋奇遇",
            summary = "阳光洒在海面上像碎钻石，调皮的小海豚翻了个漂亮跟斗，溅起了七彩小水花！",
            theme = StoryArtTheme.DOLPHIN,
            accent = 1,
            lines = listOf(
                Triple("Early morning sunlight sparkled across the gentle blue bay.", "清晨的阳光洒在轻柔的蓝色海湾上闪闪发光。", "sparkled 明亮舒展。"),
                Triple("Suddenly, a silver splash broke right beside our ferry!", "突然，一道银色水花就在我们的渡轮旁溅起！", "Suddenly 后短停一拍。"),
                Triple("A smiling dolphin leaped high into the salty morning air.", "一只微笑的小海豚高高跃进咸咸的晨风里。", "leaped high 声音跟着跃起。"),
                Triple("It twirled gracefully and dropped a rainbow mist around us.", "它优雅地转了个身，洒下了一片彩虹水雾。", "twirled gracefully 轻盈优美。"),
                Triple("All the kids clapped loudly and cheered from the deck.", "所有小朋友都在甲板上大声鼓掌欢呼。", "cheered 欢快热烈。"),
                Triple("The dolphin clicked happily before racing the silver waves!", "小海豚开心地咔嗒叫了几声，便追逐浪花游远啦！", "racing the waves 活泼结尾。")
            )
        ),
        story(
            id = "cloud_puppy_shapes",
            titleEn = "The Cloud Puppy",
            titleZh = "天上的棉花糖小狗",
            level = StoryLevel.BASIC,
            badge = "LV.2 基础 · 奇思妙想",
            summary = "躺在软绵绵的草坪上看云朵，一朵像摇尾巴的小狗，一朵像戴墨镜的大冰淇淋！",
            theme = StoryArtTheme.PUPPY_CLOUD,
            accent = 3,
            lines = listOf(
                Triple("After lunch, we stretched out comfortably on soft green clover.", "午饭后，我们舒舒服服地躺在软软的三叶草上。", "comfortably 放慢享受。"),
                Triple("High above, fluffy white clouds drifted lazily across blue sky.", "高高的蓝天上，蓬松白云懒洋洋地飘过。", "drifted lazily 轻轻拖长。"),
                Triple("Look! One puffy cloud turned straight into a wagging puppy.", "看哪！一朵蓬蓬云正变成了一只摇尾巴的小狗。", "wagging puppy 惊喜可爱。"),
                Triple("A minute later, it stretched long like a silly noodle.", "过了一分钟，它居然拉长得像一根滑稽的大面条。", "silly noodle 笑着读！"),
                Triple("My sister shouted that another looked like a flying banana.", "妹妹大喊说另一朵看起来像会飞的香蕉。", "flying banana 好笑重读。"),
                Triple("Sky cartoons are free and always play a brand new show!", "天空动画片不要门票，而且每天都有新剧情！", "活泼俏皮收尾。")
            )
        ),

        // ---- 3 New LV.3 Intermediate Humorous Stories (18 sentences) ----
        story(
            id = "magic_rainbow_unicorn",
            titleEn = "The Paint-Bucket Unicorn",
            titleZh = "打翻颜料的小马驹",
            level = StoryLevel.INTERMEDIATE,
            badge = "LV.3 进阶 · 奇幻幽默",
            summary = "小镇传说后山住着一只彩虹独角兽，结果大家一看，是调皮小白马蹭到了画家打翻的彩漆！",
            theme = StoryArtTheme.UNICORN,
            accent = 4,
            lines = listOf(
                Triple("Whispers spread quickly that a rainbow unicorn hid behind Sunny Hill.", "镇上迅速传开谣言，说阳光小山后藏着一只彩虹独角兽。", "whispers spread 压低制造神秘感。"),
                Triple("Armed with cameras and apple slices, curious kids marched uphill.", "好奇的孩子们带着相机和苹果片，浩浩荡荡往山上走。", "curious kids 活泼生动。"),
                Triple("Behind the berry bushes stood a gleaming pony covered in sparkles!", "浆果灌木丛后，站着一匹闪着彩光的小马驹！", "gleaming pony 惊叹上扬。"),
                Triple("Purple streaks decorated its mane while pink stripes crossed its tail.", "它的鬃毛上涂着紫条纹，尾巴上还划着粉条纹。", "purple / pink 对比清晰。"),
                Triple("Just then, the village painter gasped while holding three empty buckets.", "就在这时，村里的画师提着三个空颜料桶倒吸一口气。", "gasped 演出搞笑反转！"),
                Triple("The magical unicorn was simply Daisy the pony wanting a fresh makeover!", "原来哪有什么魔法独角兽，只是小马黛西想换个新造型！", "欢笑幽默收尾。")
            )
        ),
        story(
            id = "festival_lantern_chase",
            titleEn = "The Runaway Lantern",
            titleZh = "跑掉的红灯笼",
            level = StoryLevel.INTERMEDIATE,
            badge = "LV.3 进阶 · 节日奇遇",
            summary = "元宵灯会上，爷爷新扎的兔子红灯笼被风吹得滚过石板路，全家人追着灯笼笑成一团！",
            theme = StoryArtTheme.LANTERN,
            accent = 0,
            lines = listOf(
                Triple("Warm glowing paper lanterns swayed above the lively evening street.", "暖融融发光的纸灯笼在热闹的晚街上方轻轻摇曳。", "warm glowing 读出节日温柔。"),
                Triple("Grandpa proudly carried a bright red lantern shaped like a rabbit.", "爷爷自豪地提着一盏兔子造型的亮红灯笼。", "proudly 带着喜气。"),
                Triple("When he stopped to tie his shoelace, a breeze bounced it away!", "当他蹲下系鞋带时，一阵风把灯笼吹得蹦蹦跳走了！", "bounced it away 生动有趣。"),
                Triple("Laughing loudly, the whole family jogged past bakeries and toy stalls.", "全家人哈哈大笑，一路小跑追过面包店和玩具摊。", "jogged past 语速略轻快。"),
                Triple("A kind noodle chef gently caught the glowing string with chopsticks.", "一位热心的面馆大厨居然用筷子稳稳夹住了灯笼绳。", "with chopsticks 搞笑重读！"),
                Triple("Everyone cheered louder than fireworks and shared sweet warm dumplings!", "大家欢呼得比烟花还响，一起分享了甜甜的热汤圆！", "团圆欢乐收尾。")
            )
        ),
        story(
            id = "secret_treehouse_password",
            titleEn = "The Secret Password",
            titleZh = "树屋的神秘口令",
            level = StoryLevel.INTERMEDIATE,
            badge = "LV.3 进阶 · 侦探爆笑",
            summary = "哥哥给新树屋设了超级保密口令，结果全家人都忘了密码，只有小鹦鹉大声喊了出来！",
            theme = StoryArtTheme.TREEHOUSE,
            accent = 2,
            lines = listOf(
                Triple("After building a sturdy wooden treehouse, Leo invented a top-secret password.", "搭好结实的木头树屋后，利奥发明了一个绝密口令。", "top-secret password 神秘有趣。"),
                Triple("Nobody could climb the rope ladder without whispering the magic phrase.", "不轻声说出神奇口令，谁也不准爬上绳梯。", "magic phrase 带着小规则感。"),
                Triple("Saturday afternoon arrived, bringing rain clouds and fresh peanut cookies.", "周六下午到了，天空飘来雨云，也飘来了新鲜花生饼干香。", "fresh peanut cookies 读得诱人。"),
                Triple("Standing below, Leo tapped his forehead—he had completely forgotten it himself!", "站在树下，利奥拍拍额头——他自己竟然彻底忘光了！", "破折号后喜剧停顿。"),
                Triple("Suddenly, the family parrot squawked 'BANANA SOCKS!' from the windowsill.", "突然，家里的小鹦鹉在窗台上嘎地大喊：“香蕉袜子！”", "俏皮夸张喊出 BANANA SOCKS!"),
                Triple("Red-faced and giggling, Leo climbed up to share the warm cookies!", "利奥红着脸咯咯笑，赶紧爬上去分享热乎乎的饼干！", "圆满爆笑结局。")
            )
        )
    )
}
