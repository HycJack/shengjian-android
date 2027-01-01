package com.example.story

/**
 * 20 brand-new playful, funny, copyright-safe English stories for kids & beginners!
 * Graded cleanly: 10 LV.1 Starter + 7 LV.2 Basic + 3 LV.3 Intermediate.
 */
object ExtraStories {
    private fun story(
        id: String,
        titleEn: String,
        titleZh: String,
        level: StoryLevel,
        badge: String,
        summary: String,
        theme: StoryArtTheme,
        accent: Int,
        lines: List<Triple<String, String, String>> // english, chinese, tip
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

    val twentyFunStories: List<StoryPassage> = listOf(
        // ---- 10 New LV.1 Starter Stories ----
        story(
            id = "sleepy_mimi_cat",
            titleEn = "Sleepy Mimi the Cat",
            titleZh = "爱睡觉的小橘猫",
            level = StoryLevel.STARTER,
            badge = "LV.1 入门 · 猫咪日常",
            summary = "小橘猫咪咪每天都想睡懒觉，直到她闻到了甜甜的牛奶香味！",
            theme = StoryArtTheme.CAT,
            accent = 0,
            lines = listOf(
                Triple("This is Mimi, my little cat.", "这是咪咪，我的小猫咪。", "温柔介绍 little cat，像抱起小猫一样。"),
                Triple("She loves warm milk very much.", "她超级喜欢喝温牛奶。", "heavy loves 读出小猫馋嘴的样子。"),
                Triple("Look! She sleeps on the big sofa.", "快看！她在大沙发上呼呼大睡。", "放慢速度读 sleeps，像悄悄话。"),
                Triple("Wake up, Mimi! Milk is ready!", "醒醒啦咪咪！牛奶准备好啦！", "开心喊出 Wake up!"),
                Triple("Meow! Now she runs so fast!", "喵！她现在跑得飞快！", "可以学一声可爱的 Meow! 哦。")
            )
        ),
        story(
            id = "jumping_green_frog",
            titleEn = "The Jumping Frog",
            titleZh = "跳高小青蛙",
            level = StoryLevel.STARTER,
            badge = "LV.1 入门 · 池塘派对",
            summary = "小青蛙弗雷迪想跳到天上去，一不小心跳到了好朋友的帽子上！",
            theme = StoryArtTheme.FROG,
            accent = 2,
            lines = listOf(
                Triple("Fred is a happy green frog.", "弗雷德是一只快乐的小绿蛙。", "轻快读出 happy green frog。"),
                Triple("He jumps one, two, three!", "他一、二、三，跳起来！", "数数 one, two, three 越来越高！"),
                Triple("Look! He jumps over a flower.", "看呀！他跳过了小花朵。", "jumps over 带着弹跳的感觉。"),
                Triple("Oops! He lands on my shoe!", "哎呀！他跳到了我的鞋子上！", "Oops! 读出惊喜又好笑的语气。"),
                Triple("Good jump, little frog!", "跳得真棒，小青蛙！", "开心地给小青蛙鼓掌鼓励。")
            )
        ),
        story(
            id = "birthday_cake_wish",
            titleEn = "Five Happy Candles",
            titleZh = "五根小蜡烛",
            level = StoryLevel.STARTER,
            badge = "LV.1 入门 · 生日派对",
            summary = "今天过生日啦，奶油大蛋糕点亮了五根蜡烛，快吹口气许个愿！",
            theme = StoryArtTheme.CAKE,
            accent = 4,
            lines = listOf(
                Triple("Today is a super happy day!", "今天是超级开心的一天！", "super happy 要读得亮晶晶。"),
                Triple("We have a big yummy cake.", "我们有一个超级好吃的大蛋糕。", "拉长 big yummy，好像流口水啦。"),
                Triple("Count the candles: one to five!", "数数蜡烛：一到五！", "重读 one to five，节奏整齐。"),
                Triple("Close your eyes and make a wish.", "闭上眼睛许个愿望吧。", "放轻声音，像保守一个小秘密。"),
                Triple("Hooray! Happy birthday to you!", "耶！祝你生日快乐！", "大声欢呼 Hooray!")
            )
        ),
        story(
            id = "little_red_rocket",
            titleEn = "Zoom to the Moon",
            titleZh = "嗖地飞去月球",
            level = StoryLevel.STARTER,
            badge = "LV.1 入门 · 太空探险",
            summary = "倒数三二一，小红火箭起飞啦，去月亮上看看有没有小兔子！",
            theme = StoryArtTheme.ROCKET,
            accent = 1,
            lines = listOf(
                Triple("See my shiny red rocket!", "看我亮闪闪的小红火箭！", "shiny red rocket 读得神气十足。"),
                Triple("Three, two, one, go!", "三、二、一，发射！", "越数越激动，go! 大声喊出来。"),
                Triple("Whoosh! We fly up high!", "嗖！我们飞得高高啦！", "学着火箭飞起读 Whoosh!"),
                Triple("Hello, smiling yellow stars!", "你好呀，微笑的小黄星星！", "甜甜向星星挥手打招呼。"),
                Triple("The moon says good night!", "月亮公公说晚安啦！", "温柔轻声读 good night。")
            )
        ),
        story(
            id = "duck_bath_splash",
            titleEn = "Quack in the Tub",
            titleZh = "浴缸里的小黄鸭",
            level = StoryLevel.STARTER,
            badge = "LV.1 入门 · 洗澡时间",
            summary = "洗澡时间到啦，小黄鸭在水里嘎嘎叫，泡泡飞得满屋子都是！",
            theme = StoryArtTheme.DUCK,
            accent = 5,
            lines = listOf(
                Triple("Time for a warm bubble bath!", "暖暖的泡泡澡时间到啦！", "bubble bath 读得像泡泡一样轻。"),
                Triple("My yellow duck swims fast.", "我的小黄鸭游得真快。", "swims fast 稍微加快语速。"),
                Triple("Splash! Water is on my nose!", "哗啦！水花溅到我鼻子上啦！", "Splash! 有趣地跳一下音调。"),
                Triple("Quack, quack! He loves bubbles.", "嘎嘎！他最爱玩泡泡啦。", "笑眯眯读出 Quack, quack!"),
                Triple("Now we are clean and cozy!", "现在我们又干净又舒服！", "clean and cozy 读出幸福感。")
            )
        ),
        story(
            id = "cookie_jar_secret",
            titleEn = "The Missing Cookie",
            titleZh = "失踪的小饼干",
            level = StoryLevel.STARTER,
            badge = "LV.1 入门 · 厨房趣事",
            summary = "盘子里的曲奇饼干少了一块，是谁偷吃了呢？快看看小狗的鼻子！",
            theme = StoryArtTheme.COOKIE,
            accent = 0,
            lines = listOf(
                Triple("Mom bakes sweet cookies today.", "妈妈今天烤了香甜的小饼干。", "sweet cookies 读得软软甜甜。"),
                Triple("Hey! One cookie is gone!", "嘿！少了一块小饼干！", "Hey! 带着小侦探的惊讶语气。"),
                Triple("Did the cat eat it? No!", "是小猫吃的吗？不是哦！", "问句上扬，No! 干脆回答。"),
                Triple("Look at Puppy's brown nose.", "快看小狗棕色的小鼻子。", "故意神秘一点读 brown nose。"),
                Triple("Aha! Puppy is the cookie thief!", "啊哈！原来小狗是小馋猫！", "Aha! 笑着说出小真相。")
            )
        ),
        story(
            id = "rainbow_after_rain",
            titleEn = "Paint the Rainbow",
            titleZh = "天上的大彩虹",
            level = StoryLevel.STARTER,
            badge = "LV.1 入门 · 认识颜色",
            summary = "太阳和雨滴手拉手，在天空画出一道红橙黄绿蓝的漂亮彩虹！",
            theme = StoryArtTheme.RAINBOW,
            accent = 3,
            lines = listOf(
                Triple("Stop! Look up at the sky!", "停下来！快抬头看天空！", "Look up! 充满惊喜的感觉。"),
                Triple("I see red, orange, and yellow.", "我看到了红、橙和黄色。", "每种颜色之间轻轻停一下。"),
                Triple("Next come green and blue!", "接着是绿色和蓝色！", "语气越来越欢快明亮。"),
                Triple("It looks like a big bridge.", "它好像一座大大的桥。", "拉长 big bridge 很有画面感。"),
                Triple("I love this colorful rainbow!", "我最喜欢这道五彩彩虹啦！", "满怀开心读 colorful rainbow。")
            )
        ),
        story(
            id = "flying_red_balloon",
            titleEn = "Up Goes My Balloon",
            titleZh = "飞起来的小气球",
            level = StoryLevel.STARTER,
            badge = "LV.1 入门 · 公园玩耍",
            summary = "风儿轻轻吹，红气球差点飞走啦，幸好小鸟帮忙追了回来！",
            theme = StoryArtTheme.BALLOON,
            accent = 4,
            lines = listOf(
                Triple("I hold a round red balloon.", "我手里拿着一个圆圆的红气球。", "round red 读得圆润可爱。"),
                Triple("A funny wind says hello!", "调皮的风儿来说你好啦！", "funny wind 读出摇摇晃晃的感觉。"),
                Triple("Oh no! Up, up it goes!", "哎呀！它越飞越高啦！", "Up, up 声音跟着往上飘。"),
                Triple("A blue bird catches the string!", "一只蓝小鸟抓住了细绳子！", "catches 读得利落又惊喜。"),
                Triple("Thank you, sweet little bird!", "谢谢你呀，可爱的小鸟！", "温暖地表达感谢。")
            )
        ),
        story(
            id = "apple_tree_count",
            titleEn = "Red Apples Falling",
            titleZh = "果园里的红苹果",
            level = StoryLevel.STARTER,
            badge = "LV.1 入门 · 果园摘果",
            summary = "秋天果园结满了又大又红的苹果，摇一摇，咚咚咚掉进篮子！",
            theme = StoryArtTheme.APPLE,
            accent = 2,
            lines = listOf(
                Triple("Look at this tall apple tree.", "快看这棵高高的苹果树。", "tall 稍微拉长，感受树木好高。"),
                Triple("The apples are big and red.", "苹果又大又红真好看。", "big and red 重读清晰。"),
                Triple("Shake, shake! One falls down.", "摇一摇！掉下来一个啦。", "Shake, shake 读出摇树节奏。"),
                Triple("Catch it in the basket!", "快用小篮子接住它！", "活泼紧张地喊出 Catch it!"),
                Triple("Crunch! It is so sweet!", "咔嚓！真是太甜啦！", "学着咬苹果读 Crunch!")
            )
        ),
        story(
            id = "singing_morning_bird",
            titleEn = "Good Morning, Birdie!",
            titleZh = "早上好，小唱歌鸟",
            level = StoryLevel.STARTER,
            badge = "LV.1 入门 · 早安歌谣",
            summary = "小鸟在窗台上叽叽喳喳唱歌，叫醒了还在被窝里打哈欠的我！",
            theme = StoryArtTheme.BIRD,
            accent = 1,
            lines = listOf(
                Triple("Tweet, tweet! Morning is here!", "啾啾！早晨到啦！", "清脆开心读出 Tweet, tweet!"),
                Triple("A tiny bird sits outside.", "一只小小鸟坐在窗外。", "tiny bird 读得小巧可爱。"),
                Triple("She sings a happy little song.", "她唱着一首开心的小歌。", "声音轻快像哼歌一样。"),
                Triple("I smile and open the window.", "我笑着打开了窗户。", "open the window 读得舒展开阔。"),
                Triple("Have a sunny day, birdie!", "祝你有阳光满满的一天，小鸟！", "阳光满满地结束这句话。")
            )
        ),

        // ---- 7 New LV.2 Basic Fun Stories ----
        story(
            id = "choo_choo_picnic",
            titleEn = "The Little Blue Train",
            titleZh = "呜呜小蓝火车",
            level = StoryLevel.BASIC,
            badge = "LV.2 基础 · 奇幻旅行",
            summary = "嘟嘟嘟！小蓝火车带着玩具乘客出发去野餐，途中遇到了一群小鸭子过马路！",
            theme = StoryArtTheme.TRAIN,
            accent = 1,
            lines = listOf(
                Triple("Choo-choo! The little blue train wakes up early.", "呜呜！小蓝火车早早醒来了。", "Choo-choo! 带出火车鸣笛声。"),
                Triple("Today it takes five toys to the sunny hill.", "今天它要载五个玩具去阳光小山。", "重读 five toys 和 sunny hill。"),
                Triple("Suddenly, six baby ducks walk across the track!", "突然，六只小鸭子走过铁轨！", "Suddenly 后微微停半拍制造惊喜。"),
                Triple("The polite train stops and waits with a smile.", "礼貌的小火车笑着停下来等待。", "waits with a smile 柔和温暖。"),
                Triple("Quack! The ducks say thanks and wave goodbye.", "嘎嘎！小鸭子们挥手道谢再见。", "wave goodbye 轻快上扬。"),
                Triple("What a wonderful ride for everyone!", "对大家来说真是太棒的旅程啦！", "wonderful 充满成就感。")
            )
        ),
        story(
            id = "dancing_robot_pip",
            titleEn = "Pip the Silly Robot",
            titleZh = "爱跳舞的机器人皮普",
            level = StoryLevel.BASIC,
            badge = "LV.2 基础 · 科技童话",
            summary = "本来负责扫地的机器人皮普，一听到音乐就忍不住跳起摇摆舞！",
            theme = StoryArtTheme.ROBOT,
            accent = 3,
            lines = listOf(
                Triple("Pip is a shiny robot built to clean rooms.", "皮普是个闪亮的扫地小机器人。", "像介绍酷酷的小帮手。"),
                Triple("Beep-boop! He picks up every tiny sock.", "哔啵！他把每只小袜子都捡起来。", "学着机器人读 Beep-boop!"),
                Triple("Then somebody turns on happy dance music!", "然后有人打开了欢快的舞曲！", "happy dance music 语速轻快起来。"),
                Triple("Oh dear! Pip drops his broom and spins around.", "天哪！皮普扔下扫帚转起圈来。", "spins around 声音像在打转。"),
                Triple("Even the cat claps along to his funny dance.", "连小猫都跟着他的滑稽舞拍起手。", "claps along 读出欢笑感。"),
                Triple("Now cleaning time is our favorite party!", "现在打扫时间变成了最棒的派对！", "party 欢快收尾。")
            )
        ),
        story(
            id = "bear_honey_hat",
            titleEn = "Barnaby's Sticky Hat",
            titleZh = "小熊的蜂蜜帽子",
            level = StoryLevel.BASIC,
            badge = "LV.2 基础 · 森林幽默",
            summary = "贪吃的小熊想把蜂蜜藏进帽子里，结果一只小蜜蜂跟着帽子回家啦！",
            theme = StoryArtTheme.BEAR,
            accent = 0,
            lines = listOf(
                Triple("Barnaby Bear loved golden honey more than anything.", "巴纳比小熊最爱金黄色的蜂蜜。", "golden honey 读得甜丝丝。"),
                Triple("One morning, he hid a sweet jar inside his hat.", "一天早上，他把蜜罐藏进了帽子里。", "悄悄压低声音读 hid a sweet jar。"),
                Triple("Buzz, buzz! A friendly bee smelled the surprise.", "嗡嗡！一只小蜜蜂闻到了香味。", "学着蜜蜂发 Buzz, buzz!"),
                Triple("It followed Barnaby all the way through the woods.", "它一路跟着巴纳比穿过小树林。", "all the way 略微拉长。"),
                Triple("When Barnaby lifted his hat, everyone started laughing.", "当巴纳比摘下帽子，大家都笑翻了。", "started laughing 带出笑声。"),
                Triple("So he shared the honey with his tiny new friend!", "于是他把蜂蜜分给了新交的小朋友！", "shared 读出暖暖的善良。")
            )
        ),
        story(
            id = "sandy_beach_castle",
            titleEn = "The Big Sandcastle",
            titleZh = "海边的大城堡",
            level = StoryLevel.BASIC,
            badge = "LV.2 基础 · 夏日海滩",
            summary = "我们在沙滩上堆了一座豪华大城堡，结果淘气的小螃蟹搬进来住啦！",
            theme = StoryArtTheme.BEACH,
            accent = 5,
            lines = listOf(
                Triple("Last Sunday, we played on the warm yellow beach.", "上周日，我们在温暖的黄沙滩上玩。", "warm yellow beach 轻松惬意。"),
                Triple("With buckets and spades, we built a tall castle.", "拿着小桶和小铲，我们堆了高高城堡。", "tall castle 重读显得很壮观。"),
                Triple("We put a paper flag right on the top tower.", "我们在最高的塔尖插了一面纸旗。", "top tower 抬高一点音调。"),
                Triple("Suddenly, a tiny red crab walked through the gate.", "突然，一只小红螃蟹从城门走了进去。", "tiny red crab 读得灵动有趣。"),
                Triple("He waved one claw like a happy little king!", "他挥起一只小钳子，像位快乐的小国王！", "happy little king 很有戏感。"),
                Triple("We promised to build him a pool tomorrow!", "我们约定明天再帮他挖个游泳池！", "明天见的感觉，开心收尾。")
            )
        ),
        story(
            id = "pizza_delivery_cat",
            titleEn = "Too Much Cheese!",
            titleZh = "芝士拉丝大披萨",
            level = StoryLevel.BASIC,
            badge = "LV.2 基础 · 美食笑话",
            summary = "爸爸做披萨撒了三倍芝士，结果我把披萨拉成了长长的橡皮筋！",
            theme = StoryArtTheme.PIZZA,
            accent = 4,
            lines = listOf(
                Triple("Dad decided to bake a giant pizza tonight.", "爸爸决定今晚烤一个超大披萨。", "giant pizza 读出“超级大”！"),
                Triple("He poured way too much cheese right on top.", "他在上面倒了超级超级多的芝士。", "way too much 拖长一点更搞笑。"),
                Triple("The oven beeped and the kitchen smelled amazing.", "烤箱叮的一声，厨房香喷喷的。", "smelled amazing 陶醉地吸一口气感。"),
                Triple("I took one slice and pulled the cheese higher!", "我拿起一块，把芝士越拉越高！", "higher! 声音一路升高。"),
                Triple("It stretched all the way up to my forehead!", "它居然一路拉到了我的额头上！", "笑着用夸张语气读 forehead!"),
                Triple("Best silly pizza dinner in the whole world!", "全世界最有趣又好吃的披萨晚餐！", "欢呼着结束这句话。")
            )
        ),
        story(
            id = "talking_flower_pot",
            titleEn = "The Shy Sunflower",
            titleZh = "害羞的小向日葵",
            level = StoryLevel.BASIC,
            badge = "LV.2 基础 · 花园奇遇",
            summary = "每天给小花唱首歌、说声早安，她就会开心地转过脸来朝你笑！",
            theme = StoryArtTheme.FLOWER,
            accent = 2,
            lines = listOf(
                Triple("I planted a tiny seed in a bright blue pot.", "我在亮蓝色的花盆里种下一颗小种子。", "tiny seed 轻柔小心。"),
                Triple("Every morning, I gave it water and warm sunlight.", "每天早上，我给它浇水晒暖暖的太阳。", "节奏舒缓温暖。"),
                Triple("Soon a green leaf popped up and stretched wide.", "很快一片绿叶冒了出来，伸展开来。", "popped up 读出惊喜跳跃感。"),
                Triple("Then a golden flower opened like a happy sun.", "接着一朵金黄的花开了，像快乐的小太阳。", "happy sun 明亮温暖。"),
                Triple("Whenever I whisper hello, she nods in the breeze!", "每次我轻声说你好，她就在微风里点头！", "whisper hello 放轻一点。")
            )
        ),
        story(
            id = "windy_kite_day",
            titleEn = "Catch That Kite!",
            titleZh = "会跳舞的风筝",
            level = StoryLevel.BASIC,
            badge = "LV.2 基础 · 户外放风筝",
            summary = "风筝飞得像小龙一样高，尾巴上的蝴蝶结在空中跳起了圆圈舞！",
            theme = StoryArtTheme.KITE,
            accent = 1,
            lines = listOf(
                Triple("It was a breezy Saturday in the green park.", "那是一个微风徐徐的周六公园。", "breezy 读出风吹过的感觉。"),
                Triple("I ran fast and lifted my colorful kite up.", "我飞快跑起来，把彩风筝放上天空。", "ran fast 语速轻快。"),
                Triple("Its long tail danced happily across white clouds.", "它的长尾巴在白云间开心地跳舞。", "danced happily 轻盈流畅。"),
                Triple("Suddenly, the string tickled my brother's ear!", "突然，风筝线搔到了哥哥的耳朵！", "tickled 读出好笑痒痒的感觉。"),
                Triple("We laughed so hard we almost sat on the grass.", "我们笑得差点坐到了草地上。", "用笑着的语气朗读。"),
                Triple("That kite gave us the best afternoon ever!", "那只风筝带给了我们最棒的下午！", "best afternoon ever 响亮开心。")
            )
        ),

        // ---- 3 New LV.3 Intermediate Humorous Stories ----
        story(
            id = "snowman_lost_carrot",
            titleEn = "Where's the Carrot Nose?",
            titleZh = "雪人的胡萝卜鼻子",
            level = StoryLevel.INTERMEDIATE,
            badge = "LV.3 进阶 · 冬日悬疑",
            summary = "堆好帅气的雪人转身拿围巾，回来发现胡萝卜鼻子被一只小白兔借走啦！",
            theme = StoryArtTheme.SNOWMAN,
            accent = 1,
            lines = listOf(
                Triple("After a heavy snowfall, Maya built a cheerful snowman in the yard.", "一场大雪后，玛雅在院子里堆了个开心的雪人。", "heavy snowfall 与 cheerful snowman 对比明显。"),
                Triple("She added two buttons for eyes and a bright orange carrot nose.", "她装上两颗纽扣当眼睛，还有一根亮橙色胡萝卜鼻子。", "bright orange carrot 画面清晰。"),
                Triple("She ran inside for just one minute to grab a cozy red scarf.", "她只跑进屋一分钟去拿一条暖和的红围巾。", "just one minute 稍微轻快。"),
                Triple("When she stepped back outside, the carrot had mysteriously disappeared!", "当她走出门时，胡萝卜竟然神秘消失了！", "mysteriously disappeared 带点悬疑语气。"),
                Triple("Tiny footprints led straight toward a hungry rabbit behind the bush.", "一串小脚印直通灌木丛后面一只饿肚子的小兔子。", "hungry rabbit 读得可爱。"),
                Triple("Maya giggled loudly and gave the snowman a funny round apple nose!", "玛雅咯咯笑出声，给雪人换了个圆圆的苹果鼻子！", "happy ending，充满笑意。")
            )
        ),
        story(
            id = "crown_for_puppy",
            titleEn = "King for a Day",
            titleZh = "小狗当国王的一天",
            level = StoryLevel.INTERMEDIATE,
            badge = "LV.3 进阶 · 幽默童话",
            summary = "纸糊的小金冠掉在了沙发上，小胖狗戴上之后竟然走出了国王的步子！",
            theme = StoryArtTheme.CROWN,
            accent = 5,
            lines = listOf(
                Triple("Ben carefully made a golden paper crown for the school play.", "本认真地为学校话剧做了一顶金色纸皇冠。", "carefully 突出很认真的感觉。"),
                Triple("He placed it safely on the sofa while answering the telephone.", "接电话时，他把皇冠稳稳放在了沙发上。", "safely 和后面的反转形成笑点。"),
                Triple("Moments later, his chubby puppy trotted proudly into the hall.", "没过一会儿，他胖乎乎的小狗神气地踱步走进大厅。", "proudly 读得像真国王出场！"),
                Triple("The shiny crown sat right between the puppy's floppy brown ears.", "亮闪闪的皇冠正好卡在小狗耷拉的棕耳朵中间。", "floppy brown ears 画面超可爱。"),
                Triple("Instead of scolding him, everyone bowed and offered a biscuit.", "大家没有责怪他，反而鞠躬献上了一块小饼干。", "bowed and offered 带着逗趣礼貌感。"),
                Triple("Truly, no king has ever ruled the living room so sweetly!", "说真的，从来没有哪位国王统治客厅如此可爱过！", "结尾满满宠溺和幽默。")
            )
        ),
        story(
            id = "dino_in_garden",
            titleEn = "The Friendly Dino",
            titleZh = "花园里的恐龙大脚印",
            level = StoryLevel.INTERMEDIATE,
            badge = "LV.3 进阶 · 妙趣反转",
            summary = "院子泥地上出现了巨大的神秘脚印，以为来了恐龙，结果是爸爸的大雨靴！",
            theme = StoryArtTheme.DINO,
            accent = 2,
            lines = listOf(
                Triple("Early Sunday morning, Leo spotted giant footprints near the flowers.", "周日一大早，利奥在花丛旁发现了巨大的脚印。", "giant footprints 读得神秘又激动。"),
                Triple("Could a friendly green dinosaur have visited our backyard last night?", "难道昨晚有一只友善的绿恐龙来过我们后院？", "疑问句带出小朋友的无限想象。"),
                Triple("Grabbing his toy magnifying glass, Leo followed every muddy step.", "利奥拿起玩具放大镜，顺着每个泥脚印追踪。", "magnifying glass 清晰读出节奏。"),
                Triple("The mysterious trail stopped right outside the quiet wooden shed.", "神秘的脚印停在了安静的小木屋门口。", "quiet wooden shed 放轻制造悬念。"),
                Triple("Out walked Dad wearing huge dinosaur slippers covered in mud!", "门开了，爸爸穿着一双沾满泥巴的超大恐龙拖鞋走了出来！", "huge dinosaur slippers 爆笑重读！"),
                Triple("Leo roared with laughter—the backyard mystery was finally solved!", "利奥笑得像小恐龙大吼——后院谜案终于破啦！", "roared with laughter 欢乐爆发。")
            )
        )
    )
}
