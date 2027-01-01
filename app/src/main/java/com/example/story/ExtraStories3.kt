package com.example.story

/**
 * Batch 3: 20 more brand-new playful, funny, copyright-safe English stories for kids & beginners!
 * Graded cleanly: 10 LV.1 Starter (5 lines each) + 7 LV.2 Basic (6 lines each) + 3 LV.3 Intermediate (6 lines each) = 110 sentences.
 */
object ExtraStories3 {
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

    val twentyMoreStories: List<StoryPassage> = listOf(
        // ---- 10 New LV.1 Starter Stories (50 sentences) ----
        story(
            id = "tall_giraffe_leaves",
            titleEn = "Gerry the Tall Giraffe",
            titleZh = "高个子长颈鹿",
            level = StoryLevel.STARTER,
            badge = "LV.1 入门 · 草原动物",
            summary = "长颈鹿杰瑞脖子超级长，轻轻一抬头就能和树梢上的白云说早安！",
            theme = StoryArtTheme.GIRAFFE,
            accent = 5,
            lines = listOf(
                Triple("Gerry has a very long neck.", "杰瑞有一根超级长的脖子。", "very long 稍微拉长更有画面感。"),
                Triple("He wears cute brown spots.", "他身上有可爱的棕色斑点。", "cute brown spots 读得俏皮。"),
                Triple("He reaches up to green leaves.", "他伸长脖子够到高高的绿树叶。", "reaches up 音调跟着往上抬。"),
                Triple("Munch! Fresh leaves taste great.", "嚼呀嚼！新鲜树叶真好吃。", "开心读出 Munch!"),
                Triple("Hello, white cloud up high!", "你好呀，高高飘着的白云！", "甜甜地向天空挥手打招呼。")
            )
        ),
        story(
            id = "happy_elephant_spray",
            titleEn = "Ellie's Water Shower",
            titleZh = "小象喷水洗澡啦",
            level = StoryLevel.STARTER,
            badge = "LV.1 入门 · 热带动物",
            summary = "天气好热呀，小象艾莉甩起长鼻子，哗啦啦给自己喷了一场彩虹雨！",
            theme = StoryArtTheme.ELEPHANT,
            accent = 1,
            lines = listOf(
                Triple("Ellie is a sweet gray elephant.", "艾莉是一只可爱的灰小象。", "sweet gray elephant 温柔清楚。"),
                Triple("She has two big floppy ears.", "她有两只大大的扇子耳朵。", "big floppy 读得软乎乎。"),
                Triple("Her long trunk scoops cool water.", "她的长鼻子舀起凉凉的水。", "cool water 清爽顺畅。"),
                Triple("Whoosh! A tiny shower flies up!", "哗啦！一场小花洒飞上天啦！", "Whoosh! 读出喷水的惊喜。"),
                Triple("Haha, now Ellie is cool!", "哈哈，现在艾莉凉快多啦！", "笑着轻松结尾。")
            )
        ),
        story(
            id = "singing_blue_whale",
            titleEn = "Splash, Little Whale!",
            titleZh = "爱唱歌的蓝鲸",
            level = StoryLevel.STARTER,
            badge = "LV.1 入门 · 大海朋友",
            summary = "蔚蓝大海里住着一只温和的蓝鲸，噗地喷出一朵高高的爱心水花！",
            theme = StoryArtTheme.WHALE,
            accent = 1,
            lines = listOf(
                Triple("Look at the big blue whale.", "快看那只大大的蓝鲸鱼。", "big blue whale 声音开阔。"),
                Triple("He swims in the deep sea.", "他在深深的蓝色大海里游。", "deep sea 放慢温柔读。"),
                Triple("Puff! Water pops up high!", "噗！水花喷得高高的！", "Puff! 轻快跳起来。"),
                Triple("He sings a low ocean song.", "他唱着低低的大海之歌。", "温柔像摇篮曲一样。"),
                Triple("Bye-bye, friendly blue whale!", "再见啦，友善的大蓝鲸！", "开心地告别收尾。")
            )
        ),
        story(
            id = "sweet_red_strawberry",
            titleEn = "One Red Strawberry",
            titleZh = "红彤彤的小草莓",
            level = StoryLevel.STARTER,
            badge = "LV.1 入门 · 甜蜜水果",
            summary = "绿油油的小叶子里藏着一颗大草莓，咬一口又酸又甜满嘴香！",
            theme = StoryArtTheme.STRAWBERRY,
            accent = 4,
            lines = listOf(
                Triple("I spy a sweet red berry.", "我发现了一颗甜甜的红果子。", "I spy 像捉迷藏一样有趣。"),
                Triple("It wears a tiny green hat.", "它戴着一顶小小绿帽子。", "tiny green hat 画面好萌！"),
                Triple("Wash it with clean cold water.", "用干净的凉水洗一洗它。", "clean cold 清晰好听。"),
                Triple("Take one happy big bite!", "开心地咬一大口吧！", "big bite 读得满足。"),
                Triple("Mmm, strawberries are the best!", "嗯，草莓真是太好吃啦！", "满怀幸福收尾。")
            )
        ),
        story(
            id = "whirly_yellow_helicopter",
            titleEn = "Up Goes the Helicopter!",
            titleZh = "转呀转小直升机",
            level = StoryLevel.STARTER,
            badge = "LV.1 入门 · 天空交通",
            summary = "呼噜噜螺旋桨转起来啦，小直升机飞过彩虹山顶去给小鸟送礼物！",
            theme = StoryArtTheme.HELICOPTER,
            accent = 5,
            lines = listOf(
                Triple("Spin, spin goes the top blade!", "顶上的螺旋桨转呀转起来！", "Spin, spin 读出旋转节奏。"),
                Triple("Whirr! Up into the clouds!", "呼噜噜！飞进软绵绵白云里！", "模仿直升机声 Whirr!"),
                Triple("Houses look so tiny below.", "下面的小房子看起来好小哦。", "so tiny 声音轻轻变小。"),
                Triple("We fly right over a river.", "我们正飞过一条亮亮小河。", "fly right over 连读流畅。"),
                Triple("Zoom home safely, little pilot!", "安全飞回家啦，小飞行员！", "神气又开心结尾。")
            )
        ),
        story(
            id = "busy_striped_bee",
            titleEn = "Buzz, Little Honeybee!",
            titleZh = "嗡嗡小蜜蜂",
            level = StoryLevel.STARTER,
            badge = "LV.1 入门 · 昆虫世界",
            summary = "穿着黄黑条纹衣的小蜜蜂忙着采花蜜，回家酿出甜滋滋的金蜂蜜！",
            theme = StoryArtTheme.BEE,
            accent = 5,
            lines = listOf(
                Triple("Buzz, buzz! Here comes a bee!", "嗡嗡嗡！一只小蜜蜂飞来啦！", "开心模仿 Buzz, buzz!"),
                Triple("She wears yellow and black stripes.", "她穿着黄黑相间的条纹衣服。", "yellow and black 清晰念出。"),
                Triple("She visits a bright sunny flower.", "她拜访了一朵亮晶晶小黄花。", "sunny flower 温柔明亮。"),
                Triple("Sip, sip goes the sweet nectar.", "吸呀吸，花蜜真香甜呀。", "Sip, sip 轻巧有趣。"),
                Triple("Thank you for tasty golden honey!", "谢谢你酿出好吃的金蜂蜜！", "甜蜜礼貌收尾。")
            )
        ),
        story(
            id = "lucky_red_ladybug",
            titleEn = "Count the Ladybug Dots",
            titleZh = "数数小瓢虫的斑点",
            level = StoryLevel.STARTER,
            badge = "LV.1 入门 · 草丛发现",
            summary = "红彤彤的小瓢虫爬上绿叶子，快数数她背上有几颗亮亮小黑点！",
            theme = StoryArtTheme.LADYBUG,
            accent = 4,
            lines = listOf(
                Triple("Look! A shiny red ladybug!", "快看！一只亮闪闪的红瓢虫！", "shiny red 声音脆亮。"),
                Triple("She climbs up a green leaf.", "她慢慢爬上了一片绿叶子。", "climbs up 语调轻柔上扬。"),
                Triple("Count her dots: one to six!", "数数她的黑点：一到六！", "像数星星一样开心数数。"),
                Triple("Now she opens two thin wings.", "现在她张开了两片薄翅膀。", "thin wings 轻盈感十足。"),
                Triple("Fly away, lucky little bug!", "飞吧，幸运的小瓢虫！", "温柔挥手告别。")
            )
        ),
        story(
            id = "boom_boom_toy_drum",
            titleEn = "Boom Goes My Drum!",
            titleZh = "咚咚响的小玩具鼓",
            level = StoryLevel.STARTER,
            badge = "LV.1 入门 · 音乐时间",
            summary = "拿起两根小鼓槌，咚咚嗒、咚咚嗒，全家人一起跟着节奏原地踏步！",
            theme = StoryArtTheme.DRUM,
            accent = 0,
            lines = listOf(
                Triple("I have a round red drum.", "我有一个圆圆的红小鼓。", "round red drum 节奏清晰。"),
                Triple("Tap, tap! Hear it sing!", "哒哒！听它开心唱歌啦！", "轻敲的感觉读 Tap, tap!"),
                Triple("Boom, boom! March in a line!", "咚咚！排队踏步走起来！", "Boom, boom 响亮有力。"),
                Triple("Puppy dances to the beat!", "小狗也跟着节拍跳舞啦！", "带出笑意读 dances!"),
                Triple("Let's play one more loud song!", "我们再敲一首热闹的歌吧！", "充满活力收尾。")
            )
        ),
        story(
            id = "silly_missing_sock",
            titleEn = "Where Is My Sock?",
            titleZh = "失踪的花袜子",
            level = StoryLevel.STARTER,
            badge = "LV.1 入门 · 居家笑话",
            summary = "早上穿鞋发现少了一只蓝条纹袜子，床底下找半天，原来套在小猫尾巴上啦！",
            theme = StoryArtTheme.SOCK,
            accent = 3,
            lines = listOf(
                Triple("I have one blue striped sock.", "我只有一只蓝条纹袜子啦。", "one blue 略微无奈可爱。"),
                Triple("Where did the other one go?", "另外一只跑到哪儿去啦？", "问句结尾轻轻往上扬。"),
                Triple("Is it under my soft bed?", "它在我的软软小床下面吗？", "像低头找东西一样念。"),
                Triple("No! Look at the giggling cat!", "不是哦！快看咯咯笑的小猫！", "giggling cat 充满笑意。"),
                Triple("Silly kitty wears my warm sock!", "调皮小猫居然戴着我的暖袜子！", "幽默开心结尾。")
            )
        ),
        story(
            id = "dotted_forest_mushroom",
            titleEn = "The Red Umbrella Cap",
            titleZh = "森林里的小红蘑菇",
            level = StoryLevel.STARTER,
            badge = "LV.1 入门 · 雨后森林",
            summary = "一场小雨过后，大树脚下冒出了一顶白点点小红蘑菇，像小蚂蚁的小雨伞！",
            theme = StoryArtTheme.MUSHROOM,
            accent = 2,
            lines = listOf(
                Triple("After rain, the forest wakes up.", "下雨以后，森林醒过来啦。", "gentle 柔和开篇。"),
                Triple("A red mushroom pops out fast!", "一朵小红蘑菇嗖地冒出来！", "pops out 读出弹跳感。"),
                Triple("It has bright white polka dots.", "它有亮晶晶的白色小圆点。", "polka dots 轻快好玩。"),
                Triple("Two tiny ants stand right below.", "两只小蚂蚁正好站在下面。", "tiny ants 声音放轻柔。"),
                Triple("What a cute cozy rain umbrella!", "真是一把可爱又暖和的小雨伞！", "温暖欢喜收尾。")
            )
        ),

        // ---- 7 New LV.2 Basic Fun Stories (42 sentences) ----
        story(
            id = "paper_airplane_contest",
            titleEn = "The Sky-High Airplane",
            titleZh = "飞得最远的纸飞机",
            level = StoryLevel.BASIC,
            badge = "LV.2 基础 · 校园趣味",
            summary = "课间大家比赛折纸飞机，我的蓝条纹飞机乘着微风飞过操场，落在了篮球框里！",
            theme = StoryArtTheme.AIRPLANE,
            accent = 1,
            lines = listOf(
                Triple("During break time, our class held a friendly airplane contest.", "课间休息时，我们班举办了一场有趣的纸飞机比赛。", "friendly airplane contest 兴奋轻快。"),
                Triple("Everyone folded crisp wings and drew bright stripes on top.", "大家都折好了笔挺的机翼，还在上面画了彩条纹。", "crisp wings 清晰有力。"),
                Triple("When the whistle blew, I tossed my glider gently upward.", "哨声一响，我轻轻把我的小飞机向上抛了出去。", "gently upward 声音跟着飞起。"),
                Triple("A surprise breeze lifted it smoothly past the big oak tree.", "一阵意外的微风托着它稳稳飞过了大橡树。", "smoothly past 连读顺畅。"),
                Triple("Whoosh! It curved downward and landed straight inside the hoop!", "嗖！它划出一道弧线，居然正好落进了篮球框！", "Whoosh! 和 straight inside 充满惊喜。"),
                Triple("All my classmates cheered like we won the grand championship!", "全班同学都欢呼起来，好像我们拿了超级总冠军！", "大声欢快收尾。")
            )
        ),
        story(
            id = "pancake_flip_chef",
            titleEn = "The Flying Pancake",
            titleZh = "飞上天花板的松饼",
            level = StoryLevel.BASIC,
            badge = "LV.2 基础 · 厨房喜剧",
            summary = "周末早上学着做松饼，我用力一颠锅，圆松饼飞得老高，差点落到爸爸头顶上！",
            theme = StoryArtTheme.CHEF,
            accent = 0,
            lines = listOf(
                Triple("Sunday morning smelled wonderful when I put on my chef hat.", "周日早上我戴上小厨师帽，厨房里闻起来香极了。", "wonderful 温暖满足。"),
                Triple("Dad helped me pour golden batter into the warm pan.", "爸爸帮我把金黄的面糊倒进暖暖的平底锅。", "golden batter 柔和香甜。"),
                Triple("Ready for the big trick, I shouted before flipping the handle.", "我大喊“看我的绝招啦！”，用力一抬锅柄。", "夸张自豪演出小厨师语气！"),
                Triple("The pancake zoomed straight upward toward the shiny kitchen lamp!", "结果松饼嗖地直冲天花板上的亮灯飞了过去！", "zoomed straight upward 喜剧感满分。"),
                Triple("Dad leaped sideways and caught it neatly on a clean plate!", "爸爸一个侧跳，稳稳用干净盘子把它接住啦！", "neatly on a clean plate 利落开心。"),
                Triple("Truly, that flying pancake tasted extra sweet with honey!", "说真的，那块会飞的松饼蘸上蜂蜜超级香甜！", "笑着圆满结束。")
            )
        ),
        story(
            id = "singing_pink_seashell",
            titleEn = "The Singing Seashell",
            titleZh = "会唱歌的粉海螺",
            level = StoryLevel.BASIC,
            badge = "LV.2 基础 · 海边奇遇",
            summary = "把捡到的螺旋粉海螺轻轻贴在耳朵边，真的能听见呼呼的海浪在说悄悄话！",
            theme = StoryArtTheme.SEASHELL,
            accent = 4,
            lines = listOf(
                Triple("As waves retreated across wet sand, a pink shell glittered brightly.", "海浪退回湿沙滩时，一只粉贝壳亮晶晶地闪着光。", "glittered brightly 清亮温柔。"),
                Triple("I rinsed away the foam and admired its swirling golden curves.", "我冲掉海沫，欣赏着它螺旋状的金色花纹。", "swirling golden 语调柔美。"),
                Triple("Mom smiled and told me to hold it beside my ear.", "妈妈笑着让我把它轻轻贴在耳朵旁边。", "放轻声音像准备听秘密。"),
                Triple("Hush! Inside echoed the gentle whoosh of dancing ocean waves.", "嘘！里面真的回荡着海浪跳舞时轻柔的呼呼声。", "Hush! 悄悄读出来。"),
                Triple("I whispered hello to the sea and promised to visit again.", "我轻声向大海问好，约定明年一定再来玩。", "充满留恋和期待。"),
                Triple("Now it sits on my desk playing summer memories every night!", "现在它放在我书桌上，每晚都为我播放夏天的回忆！", "温馨诗意收尾。")
            )
        ),
        story(
            id = "eight_arm_octopus_juggle",
            titleEn = "Otto's Eight Socks",
            titleZh = "小章鱼穿八只袜子",
            level = StoryLevel.BASIC,
            badge = "LV.2 基础 · 爆笑童话",
            summary = "寒流来了，小章鱼奥托想给每只触手都穿上暖袜子，结果数来数去还是少了一只！",
            theme = StoryArtTheme.OCTOPUS,
            accent = 3,
            lines = listOf(
                Triple("When chilly autumn reached the reef, Otto Octopus shivered slightly.", "微凉的秋天来到珊瑚礁时，小章鱼奥托轻轻打了个哆嗦。", "shivered slightly 可爱演绎。"),
                Triple("He knitted cozy purple socks to warm all eight wiggly arms.", "他织了暖暖的紫袜子，想给八只扭来扭去的手臂保暖。", "eight wiggly arms 活泼好笑。"),
                Triple("Slipping on number one through seven took nearly half an hour!", "从第一只穿到第七只，整整花了他快半小时！", "夸张拉长 half an hour。"),
                Triple("Then Otto frowned because the final tiny sock had vanished!", "接着奥托皱起眉头，因为最后一只小袜子消失啦！", "vanished 惊喜转折。"),
                Triple("A giggling starfish waved cheerfully from behind a coral rock.", "一只咯咯笑的海星从珊瑚石后面挥起手臂打招呼。", "giggling starfish 生动有趣。"),
                Triple("Otto laughed and knitted matching fuzzy socks for both of them!", "奥托笑翻了，又给俩人织了一对软乎乎的情侣暖袜！", "温暖开心收尾。")
            )
        ),
        story(
            id = "shiny_bell_bicycle",
            titleEn = "Ring! My First Bike Ride",
            titleZh = "叮铃铃！第一次骑单车",
            level = StoryLevel.BASIC,
            badge = "LV.2 基础 · 成长勇气",
            summary = "去掉辅助轮的第一天心里怦怦跳，爸爸轻轻松开手的那一刻，我真的像风一样骑起来啦！",
            theme = StoryArtTheme.BICYCLE,
            accent = 2,
            lines = listOf(
                Triple("Saturday morning arrived, and my bike finally lost its training wheels.", "周六早上到了，我的小单车终于拆掉辅助轮啦。", "finally 满是小小期待。"),
                Triple("I gripped the rubber handles tightly while Dad held the seat.", "我紧紧握住橡胶车把，爸爸稳稳扶着车座后面。", "tightly 读出紧张劲儿。"),
                Triple("Eyes straight ahead, I pedaled faster down the quiet park lane.", "眼睛直看前方，我在安静的公园小路上越蹬越快。", "pedaled faster 语速渐快。"),
                Triple("When I glanced back, Dad was already clapping ten steps behind!", "当我回头一看，爸爸居然早在十步外鼓掌啦！", "惊喜大声读出来！"),
                Triple("Ring, ring! I rang the silver bell as wind tickled my cheeks.", "叮铃铃！我按响银车铃，微风挠得脸颊痒痒的。", "Ring, ring 欢快清脆。"),
                Triple("Balancing felt just like flying low above the green grass!", "学会平衡的感觉，简直就像贴着绿草地低空飞翔！", "充满自信自豪收尾。")
            )
        ),
        story(
            id = "rainbow_paintbrush_mess",
            titleEn = "The Splatter Masterpiece",
            titleZh = "打翻颜料的大杰作",
            level = StoryLevel.BASIC,
            badge = "LV.2 基础 · 艺术创意",
            summary = "想画一只安静的小蓝猫，结果小刷子溅出满纸彩点点，意外变成了一只星空魔法猫！",
            theme = StoryArtTheme.PAINTBRUSH,
            accent = 3,
            lines = listOf(
                Triple("I dipped my paintbrush into bright blue paint to sketch a kitten.", "我把小画笔蘸进亮蓝颜料里，准备画一只乖小猫。", "bright blue paint 清爽明亮。"),
                Triple("Just as I painted her whiskers, a sneeze shook my whole elbow!", "刚要画她胡须时，一个喷嚏震得我整条胳膊晃了一下！", "sneeze 俏皮演出打喷嚏感。"),
                Triple("Golden stars and pink dots splattered wildly across the white sheet.", "金星星和粉圆点哗啦一下溅满了整张白画纸。", "splattered wildly 画面感超强。"),
                Triple("At first I worried my picture was completely ruined forever.", "一开始我还担心我的画彻底毁掉了呢。", "略带小失落停半拍。"),
                Triple("Then Mom gasped and smiled, calling it a cosmic galaxy cat!", "结果妈妈惊呼着笑了，说这是一只超酷的宇宙星空猫！", "cosmic galaxy cat 惊喜亮眼！"),
                Triple("We framed my happy accident right beside the living room door!", "我们把这场美丽的“小意外”装框挂在了客厅门旁！", "充满鼓励收尾。")
            )
        ),
        story(
            id = "shiny_telescope_moon",
            titleEn = "Peeking at the Moon",
            titleZh = "望远镜里的月亮",
            level = StoryLevel.BASIC,
            badge = "LV.2 基础 · 科学探索",
            summary = "爷爷架起银色小望远镜，我凑近镜片一看，月亮脸上真的有好多圆圆的小酒窝！",
            theme = StoryArtTheme.TELESCOPE,
            accent = 1,
            lines = listOf(
                Triple("On a crisp clear evening, Grandpa carried his shiny telescope outside.", "在一个晴朗清爽的夜晚，爷爷把亮银望远镜搬到了院里。", "crisp clear evening 清新舒展。"),
                Triple("He pointed the smooth brass tube straight toward the bright full moon.", "他把光滑的镜筒稳稳对准了明亮的大满月。", "bright full moon 亮晶晶。"),
                Triple("Taking turns on a wooden stool, I carefully closed one eye.", "我踩上小木凳，认真地闭起一只眼睛往里看。", "carefully 充满专注。"),
                Triple("Wow! The glowing silver circle suddenly looked huge and close!", "哇！发光的银圆盘瞬间变得又大又近！", "Wow! 惊喜感拉满。"),
                Triple("I counted tiny round craters like funny dimples on its face.", "我数着圆圆的环形山，好像月亮脸上好玩的小酒窝。", "funny dimples 温柔可爱。"),
                Triple("Things far away feel right beside you when you stay curious!", "原来只要保持好奇心，再远的东西也像就在身边！", "温暖启发结尾。")
            )
        ),

        // ---- 3 New LV.3 Intermediate Humorous Stories (18 sentences) ----
        story(
            id = "pirate_hat_napkin",
            titleEn = "Captain Biscuit's Ship",
            titleZh = "小饼干船长的海盗船",
            level = StoryLevel.INTERMEDIATE,
            badge = "LV.3 进阶 · 想象剧场",
            summary = "客厅沙发秒变乘风破浪的大帆船，戴上纸船长帽的小妹妹宣布：不交出苹果片就不准上岸！",
            theme = StoryArtTheme.PIRATE_HAT,
            accent = 5,
            lines = listOf(
                Triple("With one folded newspaper hat, the living room sofa became a grand ship.", "只靠一顶折好的报纸船长帽，客厅沙发秒变宏伟帆船。", "grand ship 读出史诗感。"),
                Triple("Captain Mia climbed the cushions waving a wooden kitchen spoon.", "米娅船长爬上靠垫，神气地挥舞着一把木头大饭勺。", "wooden kitchen spoon 逗趣对比。"),
                Triple("Ahoy there, crew! She ordered everyone to guard the fruit bowl.", "“喂，船员们！”她命令大家牢牢看守住果盘宝藏。", "模仿海盗爽朗喊 Ahoy there!"),
                Triple("Suddenly, Dad marched past pretending to be a sneaky cookie monster.", "突然，爸爸装成一只偷偷摸摸的饼干怪兽溜了过来。", "sneaky cookie monster 好笑重读。"),
                Triple("Captain Mia bravely traded two apple slices for a giant tickle truce!", "米娅船长勇敢地用两片苹果换了一场哈哈痒痒停战协议！", "tickle truce 爆笑收尾。"),
                Triple("No stormy ocean ever heard such joyful giggles before bedtime!", "睡前从没有哪片大风浪海域听过这么快乐的咯咯笑！", "暖心欢乐结束。")
            )
        ),
        story(
            id = "tick_tock_alarm_clock",
            titleEn = "The Sleepy Alarm Clock",
            titleZh = "自己睡过头的小闹钟",
            level = StoryLevel.INTERMEDIATE,
            badge = "LV.3 进阶 · 生活幽默",
            summary = "爸爸天天笑我赖床，结果周日早上全家都醒啦，只有大红小闹钟自己电池没电呼呼大睡！",
            theme = StoryArtTheme.CLOCK,
            accent = 0,
            lines = listOf(
                Triple("Every weekday morning, our cheerful red clock buzzed sharply at seven.", "每个工作日早上，我们精神抖擞的小红闹钟都七点准时响。", "sharply at seven 脆亮准时。"),
                Triple("It loved racing sunlight across the bedroom rug to wake me up.", "它最爱追着阳光跑过卧室地毯，把我叫起床。", "racing sunlight 轻快灵动。"),
                Triple("Yet one sunny Sunday, the house stayed wonderfully quiet past nine!", "可有个阳光周日，家里一直安静到过了九点钟！", "wonderfully quiet 悠闲舒服。"),
                Triple("Stretching wide, I tiptoed toward the shelf to check the ticking friend.", "我伸个大懒腰，踮起脚尖去看架子上这位滴答朋友。", "tiptoed 放轻声音。"),
                Triple("The funny clock had stopped completely because its battery ran dry!", "原来搞笑的小闹钟电池没电，自己先睡过头啦！", "burst out 喜剧感满满。"),
                Triple("Giggling softly, I whispered that even hard-working clocks deserve a nap!", "我轻轻咯咯笑，悄悄说勤劳的小闹钟也该睡个懒觉呀！", "温暖幽默结尾。")
            )
        ),
        story(
            id = "library_magic_storybook",
            titleEn = "The Whispering Book",
            titleZh = "会说悄悄话的魔法书",
            level = StoryLevel.INTERMEDIATE,
            badge = "LV.3 进阶 · 奇幻尾声",
            summary = "图书馆最顶层放着一本发金光的老绘本，每次翻开一页，好像真有小动物跳出来陪你读英语！",
            theme = StoryArtTheme.MAGIC_BOOK,
            accent = 3,
            lines = listOf(
                Triple("At the very end of the quiet library shone a dusty golden storybook.", "安静图书馆的最尽头，闪耀着一本落满灰的金色绘本。", "shone a dusty golden 神秘梦幻。"),
                Triple("Whenever someone opened its cover, warm paper breezes smelled like pine.", "每当有人翻开封面，暖融融的书页风就像带着松树香。", "warm paper breezes 温柔生动。"),
                Triple("Tiny painted birds seemed to blink whenever readers spoke aloud.", "只要读者大声读出来，画里的小鸟好像真的在眨眼睛。", "spoke aloud 自豪鼓励感。"),
                Triple("Sora nervously read one short English line with a steady smile.", "索拉略带紧张却面带微笑，稳稳读出了一句短英语。", "steady smile 充满勇气。"),
                Triple("Instantly, glittering paper confetti danced softly between the pages!", "转眼间，闪闪发光的纸屑就在书页之间轻轻跳起舞来！", "glittering paper confetti 惊喜呼应！"),
                Triple("Because every story truly comes alive the moment you share your voice!", "因为只要你勇敢开口，每一个故事都会真的活起来！", "全书最棒的暖心收尾。")
            )
        )
    )
}
