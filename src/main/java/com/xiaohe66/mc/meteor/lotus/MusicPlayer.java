/*
 * sanr：音乐播放器（OpenAL 静态缓冲引擎）
 */
package com.xiaohe66.mc.meteor.lotus;

import meteordevelopment.meteorclient.events.render.Render2DEvent;
import meteordevelopment.meteorclient.events.world.TickEvent;
import meteordevelopment.meteorclient.settings.BoolSetting;
import meteordevelopment.meteorclient.settings.EnumSetting;
import meteordevelopment.meteorclient.settings.IntSetting;
import meteordevelopment.meteorclient.utils.render.color.SettingColor;
import meteordevelopment.meteorclient.settings.ColorSetting;
import meteordevelopment.meteorclient.settings.DoubleSetting;
import meteordevelopment.meteorclient.settings.Setting;
import meteordevelopment.meteorclient.settings.SettingGroup;
import meteordevelopment.meteorclient.settings.StringListSetting;
import meteordevelopment.meteorclient.settings.StringSetting;
import meteordevelopment.meteorclient.systems.modules.Module;
import meteordevelopment.orbit.EventHandler;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.sounds.SoundSource;
import net.minecraft.resources.Identifier;

import javax.sound.sampled.AudioFormat;
import java.io.File;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/**
 * 「音乐播放器」—— 播放本地音乐，后台循环，支持 ogg / mp3 / wav。
 *
 * <p>播放由 {@link PcmPlayer} 用 MC 自己的 OpenAL 完成（静态缓冲），
 * 和游戏声音走同一路输出，所以 MC 的音量滑块照常有效
 * （{@link #currentVolume()} 会主动乘上去）。
 */
public class MusicPlayer extends Module {

    public enum LoopMode {
        关闭,
        单曲,
        列表
    }

    // ---------------------------------------------------------------- 状态

    private final Map<String, File> found = new LinkedHashMap<>();
    private final List<File> tracks = new ArrayList<>();
    private final PcmPlayer player = new PcmPlayer();

    private volatile int index = -1;
    private volatile boolean playing = false;
    private volatile boolean paused = false;

    // 裁剪跟踪：记录本帧是否由我们自己 enableScissor（见 drawLyrics 的修复注释）。
    // 26.2 的 GuiGraphicsExtractor 每帧新建，裁剪栈不跨帧残留，所以只需帧内跟踪。
    private boolean scissorGuard = false;

    /**
     * 解码进行中。
     *
     * <p><b>★ 这个标志是自动切歌的安全闸，不能省。</b>
     * {@code PcmPlayer.isFinished()} 第一行是 {@code if (!started) return true;}
     * —— 「还没开始」被当成「已经播完」。而 {@code play()} 里
     * {@code player.start()} 要等解码线程跑完（1~3 秒）才调用，
     * 这段时间 {@code started} 一直是 false。
     *
     * <p>没有这道闸的后果（实测）：每帧都判成「播完了」→ 每帧 next() 一次
     * → 每帧起一个解码线程（各占 ~30 MB PCM）→ 日志被「解码中: NN MB」刷爆、
     * 内存暴涨。
     */
    private volatile boolean decoding = false;

    /** 最近一次真正进入播放态的时间戳 —— 自动切歌的防抖兜底 */
    private volatile long lastPlayMs = 0L;

    /**
     * 最近一次「被外部中断后重播」的时间戳 —— 防抖用。
     *
     * <p>见 tickGlobal() 里的中断检测：MC 切换世界/重载资源时会停掉
     * 音频通道，那不是「播完」，不能拿去切歌。
     */
    private volatile long lastInterruptRecoverMs = 0L;

    /** 判定「快播完了」的容差（秒）—— 进度距结尾小于它才算自然播完 */
    private static final double NEAR_END_TOLERANCE_SEC = 3.0;

    private volatile String current = "-";
    private volatile int playToken = 0;
    /** 当前歌曲的歌词（没找到时是个空的 Lyrics，不会为 null） */
    private volatile Lyrics lyrics = null;

    /** 无声音警告是否已提示过（避免每 tick 刷屏） */
    private boolean audibleWarned = false;

    /** 聊天栏节流：上次发言时间，避免连点刷屏 */
    private long lastChatNanos = 0L;

    /** 屏幕状态显示缓存：进度只精确到秒，一秒最多重建一次文本/宽度 */
    private long lastHudStatusFrame = 0L;
    private String hudNameKey = null;
    private String hudName = "未播放";
    private int hudSecKey = -1, hudDurKey = -1, hudFlagsKey = -1, hudScaleKey = -1;
    /** 上次用的字数上限；变了就强制重算歌名 + 重建整行 */
    private int hudLimitKey = -1;
    private String hudMapKey = null;
    private String nameMapSrc = null;
    private String[] nameMapKeys = new String[0];
    private String hudText = "";
    private int hudW = 0, hudH = 0;

    /** 暂停重申的计数器 */
    private float lastAppliedVolume = -1f;

    // ---------------------------------------------------------------- 设置

    public final SettingGroup sgMain = this.settings.getDefaultGroup();
    /** 歌单独立折叠组：列表 + 添加按钮不再挤占默认面板 */
    public final SettingGroup sgPlaylist = this.settings.createGroup("歌单");
    { this.sgPlaylist.sectionExpanded = false; }   // 默认折叠

    /** 一键打开音乐文件夹（Windows 资源管理器） */
    public final Setting<Boolean> openFolderBtn = new ButtonSetting(
        "打开音乐文件夹", "用系统的文件管理器打开歌单目录。", "打开文件夹", () -> {
            try {
                File d = musicDir();
                if (!d.exists() && !d.mkdirs()) {
                    warning("§7[音乐] §c建不了目录: %s", d);
                    return;
                }
                java.awt.Desktop.getDesktop().open(d);
            }
            catch (Throwable t) {
                warning("§7[音乐] §c打开文件夹失败: %s", t);
            }
        });

    public final Setting<String> folder = new StringSetting.Builder()
        .name("音乐文件夹")
        .description("相对游戏目录的路径；也可以填绝对路径。支持 ogg / mp3 / wav。")
        .defaultValue("music")
        .wide()
        .build();

    public final Setting<Boolean> chatFeedback = new BoolSetting.Builder()
        .name("聊天栏提示")
        .description("在聊天栏显示播放/暂停/继续的状态。连点会自动节流，不会刷屏。")
        .defaultValue(true)
        .build();

    /** 屏幕状态提示：像帧率显示那样画在屏幕上 */
    public final Setting<Boolean> hudFeedback = new BoolSetting.Builder()
        .name("屏幕状态提示")
        .description("像帧率显示一样常驻在屏幕上：歌名 + 播放/暂停状态 + 进度（已播 / 总长 / 剩余）。\n"
            + "位置、字号、颜色在下面调。")
        .defaultValue(true)
        .build();

    /** 水下音效：潜到水下时把音乐闷掉（OpenAL 低通），出水自动恢复 */
    public final Setting<Boolean> underwaterFx = new BoolSetting.Builder()
        .name("水下音效")
        .description("潜到水里时把音乐闷掉（OpenAL 低通滤波），出水自动恢复。\n"
            + "下面三项可以调闷的程度、水下音量和过渡速度；OpenAL 不支持 EFX 时会自动跳过。")
        .defaultValue(true)
        .build();

    /** 水下闷度 = 低通滤镜的高频保留比例（GAINHF），越小越闷 */
    public final Setting<Double> underwaterMuffle = new DoubleSetting.Builder()
        .name("水下闷度")
        .description("高频保留比例：越小越闷（像隔着一层水），1.0 = 完全不闷。\n"
            + "建议 0.08 ~ 0.25。")
        .defaultValue(0.12).min(0.01).max(1.0).sliderRange(0.01, 1.0)
        .build();

    /** 水下整体增益（GAIN），只在水下挂滤镜时生效，和游戏音量滑块互不干扰 */
    public final Setting<Double> underwaterGain = new DoubleSetting.Builder()
        .name("水下音量")
        .description("水下时整段音乐的整体增益：0.8 = 稍微小声，1.0 = 只闷不小声。\n"
            + "这是滤镜里的参数，不改音量设置，也不影响游戏其它声音。")
        .defaultValue(0.85).min(0.1).max(1.0).sliderRange(0.1, 1.0)
        .build();

    /** 进出水过渡时间（毫秒） */
    public final Setting<Integer> underwaterFadeMs = new IntSetting.Builder()
        .name("水下过渡(毫秒)")
        .description("进出水时音色变化的过渡时间；0 = 立刻切换，越大越柔和。")
        .defaultValue(300).min(0).max(2000).sliderRange(0, 1000)
        .build();

    /** 水下状态上次更新的时刻（全局路由每 50ms 驱动一次） */
    private long lastUnderwaterMs = 0L;

    /** 界面中隐藏：只作用于上面那行「屏幕状态提示」 */
    public final Setting<Boolean> hudHideInScreens = new BoolSetting.Builder()
        .name("界面中隐藏")
        .description("打开背包、聊天、设置等任何界面时不显示「屏幕状态提示」这一行。\n"
            + "★ HUD 编辑器不是界面，不受影响，仍能显示并拖动。\n"
            + "★ 歌词 / 进度条 / 歌名 HUD 不受这一项影响。")
        .defaultValue(true)
        .build();

    public final Setting<Integer> hudFeedbackX = new IntSetting.Builder()
        .name("状态 X").description("屏幕左上角往右的像素。")
        .defaultValue(4).min(0).max(4000).sliderRange(0, 2000).build();
    public final Setting<Integer> hudFeedbackY = new IntSetting.Builder()
        .name("状态 Y").description("屏幕左上角往下的像素。默认 16 避开歌名那行。")
        .defaultValue(16).min(0).max(4000).sliderRange(0, 2000).build();
    public final Setting<Double> hudFeedbackScale = new DoubleSetting.Builder()
        .name("状态字号").description("1.0 = 原版字体大小。")
        .defaultValue(1.0).min(0.25).max(3.0).sliderRange(0.5, 2.0).build();
    public final Setting<SettingColor> hudFeedbackColor = new ColorSetting.Builder()
        .name("状态颜色").description("文字颜色。")
        .defaultValue(new SettingColor(255, 255, 255)).build();
    /** 歌名字数上限：0 = 不限，超出用 ... 代替（按 Unicode 码点算，不会切坏 emoji） */
    public final Setting<Integer> hudNameLimit = new IntSetting.Builder()
        .name("歌名字数上限")
        .description("常驻状态行里歌名最多显示几个字，超出用 ... 代替。\n"
            + "0 = 不限制。例：设 6 -> 李常超（La...。改完立即生效。")
        .defaultValue(0).min(0).max(200).sliderRange(0, 40).build();
    /** 短歌名映射：文件名包含某个词就只显示那个词（绝不改磁盘文件 / .lrc / 歌单设置） */
    public final Setting<String> nameMap = new StringSetting.Builder()
        .name("歌名映射")
        .description("用 . 或逗号/换行分隔的短歌名。文件名包含其中某个词时，状态行/歌名 HUD/"
            + "聊天提示就只显示那个词；没命中则显示原文件名（去扩展名）。\n"
            + "留空 = 不映射。★ 只改显示，不动任何文件。")
        .defaultValue("龙武盛唐.青衣.壁上观.知我.琵琶行.难却.守护.十年人间.鸳鸯戏.牵丝戏.虞兮叹")
        .build();

    /** 「已就绪」加载详情单独一个开关 —— 默认不显示（信息量大、占 4 行，看一次就够了）。 */
    public final Setting<Boolean> showReadyMsg = new BoolSetting.Builder()
        .name("显示已就绪消息")
        .description("加载完成后在聊天栏显示「已就绪：xx MB PCM，xx Hz…」的详细信息。\n"
            + "默认关 —— 歌名/播放进度仍由上面的「聊天栏提示」控制。")
        .defaultValue(false)
        .build();

    public final Setting<Double> volume = new DoubleSetting.Builder()
        .name("音量")
        .description("0.1-80，步进 0.1。实际增益 = 本项 × Minecraft 主音量。\n"
            + "上限 80 = 不到满增益，避免爆音；\n"
            + "下限 0.1 = 几乎听不见，想要更细的小音量就调这里。\n"
            + "要彻底静音请用「暂停」或游戏主音量。")
        .defaultValue(50.0)
        .min(0.1)
        .max(80.0)
        .sliderRange(0.1, 80.0)
        .onChanged(v -> player.setVolume(currentVolume()))
        .build();

    public final Setting<LoopMode> loop = new EnumSetting.Builder<LoopMode>()
        .name("循环模式")
        .defaultValue(LoopMode.列表)
        .build();

    /** 切歌空窗：播完停顿多少秒再接下一首 */
    public final Setting<Double> gapSeconds = new DoubleSetting.Builder()
        .name("切歌空窗")
        .description("一首播完后停顿多少秒再播下一首（0 = 立刻切）。")
        .defaultValue(2.0)
        .range(0, 60)
        .sliderRange(0, 15)
        .build();

    public final Setting<Boolean> shuffle = new BoolSetting.Builder()
        .name("随机播放")
        .defaultValue(false)
        .build();

    public final Setting<Boolean> autoPlay = new BoolSetting.Builder()
        .name("开启模块时自动播放")
        .defaultValue(true)
        .build();

    public final Setting<Boolean> followMcMusic = new BoolSetting.Builder()
        .name("受 Minecraft 音乐滑块影响")
        .description("开 = 再乘上设置里的「音乐」分类音量。"
            + "注意：很多人会把那个滑块拉得很低（游戏原声本来就不响），"
            + "开着会导致本模块几乎听不见。默认关闭，用下面的「音量」控制。")
        .defaultValue(false)
        .onChanged(v -> player.setVolume(currentVolume()))
        .build();

    /** 关闭原版音乐：把「音乐」分类音量设成 0，关掉选项/停用模块时还原 */
    /**
     * ★ 恢复上次播放进度。
     *
     * <p>开启后，模块激活时会从上次听的那首、那个位置继续 ——
     * 进度由下面两个隐藏设置持久化（Meteor 会随模块配置一起存盘）。
     */
    public final Setting<Boolean> resumeLast = new BoolSetting.Builder()
        .name("恢复上次进度")
        .description("开启模块时，从上次播放的曲目和位置继续。")
        .defaultValue(true)
        .build();

    /** 内部存储：上次播放的曲目文件名（不在界面显示） */
    public final Setting<String> lastTrack = new StringSetting.Builder()
        .name("内部-上次曲目")
        .defaultValue("")
        .visible(() -> false)
        .build();

    /** 内部存储：上次播放的位置（秒，不在界面显示） */
    public final Setting<Integer> lastPosSec = new IntSetting.Builder()
        .name("内部-上次位置")
        .defaultValue(0)
        .visible(() -> false)
        .build();

    /** 距上次保存进度的毫秒数（节流用） */
    private long lastProgressSaveMs = 0L;

    /** 待执行的恢复定位（秒）：解码完成后由 tickGlobal 消费；-1 = 无 */
    private int pendingSeekSec = -1;

    /** 切歌空窗：计划执行切歌的时间戳（ms）；>0 = 等待中，-1 = 无 */
    private volatile long nextPlayAtMs = -1L;

    public final Setting<Boolean> muteVanilla = new BoolSetting.Builder()
        .name("关闭原版音乐")
        .description("播放自己的歌时，把 Minecraft 自带的背景音乐音量设为 0，避免两边叠着响。\n"
            + "关掉本选项或停用模块时，会**自动还原**你原来的音量。")
        .defaultValue(true)
        .build();

    public final Setting<Boolean> showLyrics = new BoolSetting.Builder()
        .name("显示歌词")
        .description("在屏幕上显示歌词。歌词要与歌曲同名放同一个目录，"
            + "如 歌名.lrc / 歌名.txt")
        .defaultValue(false)
        .build();

    public final Setting<Integer> lyricX = new IntSetting.Builder()
        .name("歌词 X")
        .defaultValue(10)
        .min(-2000).max(4000)
        .sliderRange(0, 1920)
        .visible(this.showLyrics::get)
        .build();

    public final Setting<Integer> lyricY = new IntSetting.Builder()
        .name("歌词 Y")
        // ⚠ 坐标是【GUI 缩放后】的：1080p + GUI缩放4 → 逻辑高度只有 270，
        //   所以别用 300 这种按像素想的数，会画到屏幕外。默认 150 是中间偏下。
        .defaultValue(150)
        .min(-2000).max(2000)
        .sliderRange(0, 1000)
        .visible(this.showLyrics::get)
        .build();

    public final Setting<Double> lyricScale = new DoubleSetting.Builder()
        .name("歌词大小")
        .description("1.0 = 原版字大小。用矩阵缩放实现，改大不会糊。")
        .defaultValue(1.3)
        .min(0.4).max(4.0)
        .sliderRange(0.6, 3.0)
        .visible(this.showLyrics::get)
        .build();

    /**
     * 行间距（逻辑像素，叠加在原版行高之上）。
     * 负数收紧、正数拉开；只影响多行歌词的行与行之间，不影响单行。
     */
    public final Setting<Integer> lyricLineGap = new IntSetting.Builder()
        .name("行间距")
        .description("多行歌词的行与行之间额外留多少像素。\n"
            + "负数收紧、正数拉开；默认 2。")
        .defaultValue(2)
        .range(-10, 40)
        .sliderRange(-6, 24)
        // 平滑字体有自己的行间距，两者互斥显示，避免混淆
        .visible(() -> this.showLyrics.get() && !this.lyricSmooth.get())
        .build();

    /** 平滑字体的字间距（只对平滑字体有效：原版 text() 的字距由字体固定） */
    public final Setting<Integer> lyricLetterGap = new IntSetting.Builder()
        .name("字间距")
        .description("同一行里字与字之间额外拉开多少像素。\n"
            + "负数收紧、正数拉开；只对「平滑字体」有效。")
        .defaultValue(0)
        .range(-8, 24)
        .sliderRange(-5, 16)
        .visible(() -> this.showLyrics.get() && this.lyricSmooth.get())
        .build();

    /** 平滑字体的独立行间距（平滑字形比原版位图字矮，行距要单独调） */
    public final Setting<Integer> lyricLineGapSmooth = new IntSetting.Builder()
        .name("平滑行间距")
        .description("只对「平滑字体」生效的行间距。\n"
            + "平滑字形比原版位图字矮，所以行距要单独调。")
        .defaultValue(2)
        .range(-10, 40)
        .sliderRange(-6, 24)
        .visible(() -> this.showLyrics.get() && this.lyricSmooth.get())
        .build();

    // ---- 屏幕上的总进度条（图形） ----

    /** 显示进度条 */
    public final Setting<Boolean> barOn = new BoolSetting.Builder()
        .name("显示进度条")
        .description("在屏幕上画一根这首歌的总进度条（像播放器底部那根）。")
        .defaultValue(true)
        .build();

    /** 进度条风格。 */
    public enum BarStyle {
        /** 原来的两块纯色矩形 */
        经典,
        /** Astra 风格：紫色渐变胶囊 + 会动的白色星点 + 白色圆钮（贴图绘制） */
        星空
    }

    public final Setting<BarStyle> barStyle = new EnumSetting.Builder<BarStyle>()
        .name("进度条风格")
        .description("经典 = 原来的两块纯色矩形。\n"
            + "星空 = Astra 风格：紫色渐变胶囊 + 白色星点 + 白色圆钮。\n"
            + "★ 星空风格自带最小粗细（太细撑不起胶囊），位置仍由下面 X/Y 控制。")
        .defaultValue(BarStyle.星空)
        .visible(this.barOn::get)
        .build();

    public final Setting<Boolean> barStars = new BoolSetting.Builder()
        .name("星点动画")
        .description("进度条上的白色星点会缓慢流动 + 明暗闪烁。\n"
            + "关掉的话星点静止（位置和亮度固定在初始状态）。")
        .defaultValue(true)
        .visible(() -> this.barOn.get() && this.barStyle.get() == BarStyle.星空)
        .build();

    public final Setting<Double> starFlow = new DoubleSetting.Builder()
        .name("流动速度")
        .description("星点横向漂移的快慢。\n"
            + "1 = 默认（40 秒走完一整条）｜0 = 完全不流动｜3 = 三倍速。")
        .defaultValue(1.0)
        .min(0.0).max(3.0)
        .sliderRange(0.0, 3.0)
        .visible(() -> this.barOn.get() && this.barStyle.get() == BarStyle.星空
            && this.barStars.get())
        .build();

    public final Setting<Double> starPulse = new DoubleSetting.Builder()
        .name("闪烁速度")
        .description("星点明暗呼吸的快慢。\n"
            + "1 = 默认（约 2.8 秒一个周期）｜0 = 不闪（亮度恒定）｜3 = 三倍速。")
        .defaultValue(1.0)
        .min(0.0).max(3.0)
        .sliderRange(0.0, 3.0)
        .visible(() -> this.barOn.get() && this.barStyle.get() == BarStyle.星空
            && this.barStars.get())
        .build();

    /** 星点横向漂移的方向。 */
    public enum StarFlowDir {
        /** 向左漂移（走到左端后从右端回来） */
        向左,
        /** 向右漂移 */
        向右
    }

    public final Setting<StarFlowDir> starDir = new EnumSetting.Builder<StarFlowDir>()
        .name("星点流向")
        .description("星点横向漂移的方向。\n"
            + "向左 = 从右端往左飘（走到左端后从右端回来）")
        .defaultValue(StarFlowDir.向右)
        .visible(() -> this.barOn.get() && this.barStyle.get() == BarStyle.星空
            && this.barStars.get() && this.starFlow.get() > 0)
        .build();

    public final Setting<Integer> starDensity = new IntSetting.Builder()
        .name("星点数量")
        .description("进度条上放多少颗星。\n0 = 一颗都没有。")
        .defaultValue(12)
        .min(0).max(80)
        .sliderRange(0, 60)
        .visible(() -> this.barOn.get() && this.barStyle.get() == BarStyle.星空)
        .build();

    public final Setting<Double> knobScale = new DoubleSetting.Builder()
        .name("圆钮大小")
        .description("白色圆钮的直径，相对进度条粗细的倍数。\n"
            + "1.05 = 参照图实测比例（圆钮比条粗 5%，几乎齐平）｜0 = 不显示圆钮。")
        .defaultValue(1.05)
        .min(0.0).max(3.0)
        .sliderRange(0.0, 3.0)
        .visible(() -> this.barOn.get() && this.barStyle.get() == BarStyle.星空)
        .build();

    public final Setting<Integer> barX = new IntSetting.Builder()
        .name("进度条 X")
        .description("进度条左端的位置。\n坐标是【GUI 缩放后】的 —— 1080p+GUI4 时逻辑屏是 480x270。")
        .defaultValue(10)
        .min(-2000).max(4000)
        .sliderRange(0, 480)
        .visible(this.barOn::get)
        .build();

    public final Setting<Integer> barY = new IntSetting.Builder()
        .name("进度条 Y")
        .description("进度条上端的位置（同样按 GUI 缩放后的坐标）。")
        .defaultValue(240)
        .min(-2000).max(2000)
        .sliderRange(0, 270)
        .visible(this.barOn::get)
        .build();

    public final Setting<Integer> barW = new IntSetting.Builder()
        .name("进度条长度")
        .description("进度条有多长（横向）。\n"
            + "（星空风格专用；经典风格用下面「经典：长度」）")
        .defaultValue(200)
        .min(10).max(2000)
        .sliderRange(20, 480)
        .visible(() -> this.barOn.get() && this.barStyle.get() == BarStyle.星空)
        .build();

    public final Setting<Integer> barH = new IntSetting.Builder()
        .name("进度条粗细")
        .description("进度条有多粗（纵向）。\n"
            + "（星空风格专用；经典风格用下面「经典：粗细」。"
            + "星空有最小粗细保底，设 1~10 都会显示 10。）")
        .defaultValue(4)
        .min(1).max(40)
        .sliderRange(1, 20)
        .visible(() -> this.barOn.get() && this.barStyle.get() == BarStyle.星空)
        .build();

    /**
     * 整体大小 —— 宽、高、圆钮一起等比缩放。
     *
     * <p>为什么要有这个：长度和粗细是两个独立的滑块，想「整根条放大一点」
     * 得同时拖两个、还要记住比例。这个滑块把三者绑在一起等比缩放：
     * 1.0 = 原样；2.0 = 长宽圆钮全翻倍；0.5 = 全减半。
     *
     * <p>位置（X / Y）不受影响 —— X/Y 是锚点（左端、上端），缩放只改尺寸。
     *
     * <p>星空的「最小粗细保底 10」也随它缩放（缩到 0.5 → 保底变 5），
     * 否则缩小后高度会卡在 10 不动、宽度却变短，比例失真。
     */
    public final Setting<Double> barScale = new DoubleSetting.Builder()
        .name("进度条大小")
        .description("整根条的整体缩放（宽、高、圆钮一起等比变）。\n"
            + "1.0 = 按「长度 / 粗细」的设置值原样画；2.0 = 翻倍；0.5 = 减半。\n"
            + "位置（X / Y）不受影响，只缩放尺寸。\n"
            + "（星空风格专用；经典风格用下面「经典：大小」）")
        .defaultValue(1.0)
        .min(0.2).max(4.0)
        .sliderRange(0.2, 3.0)
        .visible(() -> this.barOn.get() && this.barStyle.get() == BarStyle.星空)
        .build();

    // ---- 经典风格专属尺寸：和星空的完全分开，各用各的，切风格不用重调 ----

    public final Setting<Integer> classicW = new IntSetting.Builder()
        .name("经典：长度")
        .description("经典风格的进度条有多长（横向）。\n和星空风格的「进度条长度」互不影响。")
        .defaultValue(200)
        .min(10).max(2000)
        .sliderRange(20, 480)
        .visible(() -> this.barOn.get() && this.barStyle.get() == BarStyle.经典)
        .build();

    public final Setting<Integer> classicH = new IntSetting.Builder()
        .name("经典：粗细")
        .description("经典风格的进度条有多粗（纵向）。\n"
            + "经典风格没有星空那种最小粗细保底 —— 设 1 就是 1 像素细线。")
        .defaultValue(4)
        .min(1).max(40)
        .sliderRange(1, 20)
        .visible(() -> this.barOn.get() && this.barStyle.get() == BarStyle.经典)
        .build();

    public final Setting<Double> classicScale = new DoubleSetting.Builder()
        .name("经典：大小")
        .description("经典风格的整体缩放（长度、粗细一起等比变）。\n"
            + "1.0 = 按「经典：长度 / 经典：粗细」的设置值原样画。")
        .defaultValue(1.0)
        .min(0.2).max(4.0)
        .sliderRange(0.2, 3.0)
        .visible(() -> this.barOn.get() && this.barStyle.get() == BarStyle.经典)
        .build();

    /**
     * 经典风格的圆角大小（贴图实现）。
     *
     * <p>原理：白色圆角形状贴图 + 颜色调制（26.2 的 blit 带 color 参数，
     * 白色 R×任意色 = 该色的圆角形状）。圆角按条高比例缩放，条越粗圆角越大。
     */
    public final Setting<Integer> classicCorner = new IntSetting.Builder()
        .name("经典：圆角")
        .description("经典风格的圆角大小（贴图实现，按条高比例缩放）。\n"
            + "0 = 直角｜1 = 微圆｜2 = 小圆｜3 = 中圆｜4 = 全胶囊（两端圆头）。")
        .defaultValue(0)
        .min(0).max(4)
        .sliderRange(0, 4)
        .visible(() -> this.barOn.get() && this.barStyle.get() == BarStyle.经典)
        .build();

    /** 已播色彩虹 —— 颜色随时间循环流动。 */
    public final Setting<Boolean> fillRainbow = new BoolSetting.Builder()
        .name("已播色彩虹")
        .description("已播部分的颜色随时间循环流动（整段一个色相，红橙黄绿青蓝紫轮转）。\n"
            + "开启后「进度条已播色」的颜色值就不用了。")
        .defaultValue(false)
        .visible(() -> this.barOn.get() && this.barStyle.get() == BarStyle.经典)
        .build();

    /** 彩虹速度 —— 颜色流动的快慢。 */
    public final Setting<Double> rainbowSpeed = new DoubleSetting.Builder()
        .name("彩虹速度")
        .description("彩虹颜色流动的快慢。\n1.0 = 默认（约 7 秒转完一圈）；越大转得越快。")
        .defaultValue(1.0)
        .min(0.1).max(5.0)
        .sliderRange(0.1, 3.0)
        .visible(() -> this.barOn.get() && this.barStyle.get() == BarStyle.经典
            && this.fillRainbow.get())
        .build();

    public final Setting<SettingColor> barTrack = new ColorSetting.Builder()
        .name("进度条底色")
        .description("还没播到的那段（底槽）的颜色。\n（经典风格专用 —— 星空的颜色来自贴图）")
        .defaultValue(new SettingColor(255, 255, 255, 60))
        .visible(() -> this.barOn.get() && this.barStyle.get() == BarStyle.经典)
        .build();

    public final Setting<SettingColor> barFill = new ColorSetting.Builder()
        .name("进度条已播色")
        .description("已经播过的那段颜色。\n（经典风格专用 —— 星空的颜色来自贴图）")
        .defaultValue(new SettingColor(120, 230, 255, 230))
        .visible(() -> this.barOn.get() && this.barStyle.get() == BarStyle.经典)
        .build();

    /** 播放进度文本（实时刷新；按钮上显示，点一下在聊天栏打印） */
    public static volatile String PROGRESS_STR = "未播放";

    public final ButtonSetting progressBtn = ButtonSetting.dynamic(
        "播放进度",
        "显示当前播放到哪儿/总时长 + 进度条。\n"
            + "Meteor 的按钮文字不会自己刷新 —— 点下面的「刷新进度显示」更新。",
        () -> PROGRESS_STR,
        () -> {
            if (INSTANCE != null) INSTANCE.info("%s", PROGRESS_STR);
        });

    public final Setting<Boolean> progressRefreshBtn = new ButtonSetting(
        "刷新进度显示",
        "点一下刷新上面「播放进度」按钮上的文字。",
        "刷新",
        () -> {
            if (this.progressBtn.widget != null) {
                this.progressBtn.widget.set(PROGRESS_STR);
            }
        });

    /** 逐字进度（酷狗那种：已唱的字亮色、未唱的暗色） */
    public final Setting<Boolean> ktv = new BoolSetting.Builder()
        .name("逐字进度")
        .description("像酷狗那样：当前这句里**已经唱到的字**用亮色，还没唱到的用暗色。")
        .defaultValue(true)
        .build();

    /** 已唱字的颜色 */
    public final Setting<SettingColor> ktvSung = new ColorSetting.Builder()
        .name("已唱颜色")
        .description("逐字进度里「已经唱到」的文字颜色。")
        .defaultValue(new SettingColor(120, 230, 255, 255))
        .visible(this.ktv::get)
        .build();

    /** 未唱字的颜色 */
    public final Setting<SettingColor> ktvUnsung = new ColorSetting.Builder()
        .name("未唱颜色")
        .description("逐字进度里「还没唱到」的文字颜色。")
        .defaultValue(new SettingColor(150, 150, 150, 255))
        .visible(this.ktv::get)
        .build();

    /**
     * 逐字推进速度倍率。1.0 = 按歌词时间轴原速；
     * 调大 → 颜色更早爬满整句（觉得"唱到哪还没亮到哪"时用）。
     */
    public final Setting<Double> ktvSpeed = new DoubleSetting.Builder()
        .name("逐字速度")
        .description("逐字颜色推进的快慢。1.0 = 跟随歌词时间轴；\n"
            + "调大更快（2.0 = 两倍速），调小更慢。")
        .defaultValue(1.0)
        .range(0.3, 4.0)
        .sliderRange(0.5, 3.0)
        .visible(this.ktv::get)
        .build();

    /** 显示歌词背景 —— 关掉就只剩文字，没有背后的半透明框 */
    public final Setting<Boolean> lyricBgOn = new BoolSetting.Builder()
        .name("显示歌词背景")
        .description("关掉 → 只有歌词文字，没有背后的半透明色块。")
        .defaultValue(true)
        .build();

    /**
     * 伴奏段（歌词唱完了但歌还没结束）是否继续显示最后一句。
     *
     * <p>默认开。为什么需要这个选项：
     * 很多歌的尾巴是一大段纯伴奏 —— 比如《青衣》最后一句在 2:27，
     * 而全曲长 3:07，后面整整 40 秒没有词。
     * 关掉它，这 40 秒屏幕上的歌词区就整片空掉，看着像功能坏了。
     */
    public final Setting<Boolean> holdLastLine = new BoolSetting.Builder()
        .name("伴奏段保留最后一句")
        .description("歌词唱完之后、歌曲还没结束时，继续显示最后一句；关掉则清空。")
        .defaultValue(true)
        .visible(this.showLyrics::get)
        .build();


    public final Setting<SettingColor> lyricBg = new ColorSetting.Builder()
        .name("歌词背景色")
        .description("把透明度拉到 0 就是不显示背景。")
        .defaultValue(new SettingColor(0, 0, 0, 120))
        .visible(this.showLyrics::get)
        .build();

    public final Setting<SettingColor> lyricFg = new ColorSetting.Builder()
        .name("歌词文字颜色")
        .defaultValue(new SettingColor(255, 255, 255, 255))
        .visible(this.showLyrics::get)
        .build();

    /**
     * ★ 2026-11-16：平滑字体（TrueType / 微软雅黑）。
     * 关 = 原版 16x16 位图字（一格格像素）；开 = 系统微软雅黑渲染的平滑字。
     * 只在歌词行变化时渲染一次纹理，之后每帧只 blit，帧数几乎无影响。
     */
    public final Setting<Boolean> lyricSmooth = new BoolSetting.Builder()
        .name("平滑字体")
        .description("用系统微软雅黑渲染歌词，不再是像素格。\n"
            + "★ 帧数友好：只在歌词换句时渲染一次纹理，每帧只画缓存。\n"
            + "找不到字体时自动回退原版字。")
        .defaultValue(false)
        .visible(this.showLyrics::get)
        .build();

    public final Setting<Boolean> lyricCenter = new BoolSetting.Builder()
        .name("歌词水平居中")
        .description("以「歌词 X」为水平中心，而不是左边缘。")
        .defaultValue(true)
        .visible(this.showLyrics::get)
        .build();

    public final Setting<Boolean> lyricCenteredOnScreen = new BoolSetting.Builder()
        .name("歌词按屏幕居中")
        .description("忽略「歌词 X」，直接按屏幕宽度居中。")
        .defaultValue(false)
        .visible(this.showLyrics::get)
        .build();

    public final Setting<Boolean> showHud = new BoolSetting.Builder()
        .name("显示当前曲目")
        .defaultValue(true)
        .build();

    public final Setting<Boolean> dbg = new BoolSetting.Builder()
        .name("调试")
        .defaultValue(false)
        .build();

    public final Setting<List<String>> customList = new StringListSetting(
        "自定义列表",
        "要播放的歌曲。扫描文件夹后会自动列出全部，可以直接在这里增删。",
        new ArrayList<>(),
        (List<String> v) -> applyFilter(),
        (Setting<List<String>> st) -> { },
        () -> true,
        null,
        null);

    /**
     * 禁用的歌 —— 填进来的不会播放。
     *
     * <p>过滤做在 {@link #applyFilter()}（tracks 构建层）：禁用的歌
     * <b>根本不进播放列表</b>，于是自动切歌、上一首/下一首、模块启动时的
     * 恢复播放、随机选歌，所有入口都天然跳过它们 —— 不用在每个入口各写一遍。
     *
     * <p>填文件名即可，和「自定义列表」里显示的一模一样（子目录里的歌要带路径，
     * 例如 {@code 子目录/歌名.mp3}）。从本列表移除 = 重新启用，立即生效。
     */
    public final Setting<List<String>> disabled = new StringListSetting(
        "禁用的歌",
        "填进来的歌不会播放 —— 自动切歌、上一首/下一首、启动时的恢复播放都会跳过它们。"
            + "填文件名即可（和「自定义列表」里显示的一样，子目录歌要带路径）。移除即重新启用。",
        new ArrayList<>(),
        (List<String> v) -> applyFilter(),
        (Setting<List<String>> st) -> { },
        () -> true,
        null,
        null);

    // ---- 按钮 ----
    public final ButtonSetting btnPlay = new ButtonSetting(
        "播放/暂停", "切换播放与暂停。", "播放 / 暂停", this::togglePlayback);
    public final ButtonSetting btnRestart = new ButtonSetting(
        "重置到开头", "立刻从这首歌的开头重新播（不是暂停，进度会归零）。",
        "重置到开头", this::restart);
    public final ButtonSetting btnPrev = new ButtonSetting(
        "上一首", "回到歌单上一首。", "上一首", this::prev);
    public final ButtonSetting btnNext = new ButtonSetting(
        "下一首", "跳到歌单下一首。", "下一首", this::next);
    public final ButtonSetting btnRefresh = new ButtonSetting(
        "刷新歌单", "重新扫描音乐文件夹（放了新歌之后点这个）。", "刷新歌单", this::doRescan);
    public final ButtonSetting btnDelete = new ButtonSetting(
        "删除当前这首文件",
        "永久删除音乐文件夹里正在播放的这个音频文件（不可恢复！需点两次确认）。",
        "删除当前这首文件", this::confirmDelete);

    public MusicPlayer() {
        super(Sanr.SANR, "音乐播放器", "播放本地音乐，后台循环，支持 ogg / mp3 / wav。");
        // ★ 记下实例引用（必须放在 super 之后 —— Java 不允许在 super 前用 this）
        INSTANCE = this;

        this.sgMain.add((Setting)this.folder);
        this.sgMain.add((Setting)this.openFolderBtn);
        this.sgMain.add((Setting)this.chatFeedback);
        this.sgMain.add((Setting)this.hudFeedback);
        this.sgMain.add((Setting)this.underwaterFx);
        this.sgMain.add((Setting)this.underwaterMuffle);
        this.sgMain.add((Setting)this.underwaterGain);
        this.sgMain.add((Setting)this.underwaterFadeMs);
        this.sgMain.add((Setting)this.hudHideInScreens);
        this.sgMain.add((Setting)this.hudFeedbackX);
        this.sgMain.add((Setting)this.hudFeedbackY);
        this.sgMain.add((Setting)this.hudFeedbackScale);
        this.sgMain.add((Setting)this.hudFeedbackColor);
        this.sgMain.add((Setting)this.hudNameLimit);
        this.sgMain.add((Setting)this.nameMap);
        this.sgMain.add((Setting)this.showReadyMsg);
        this.sgMain.add((Setting)this.volume);
        this.sgMain.add((Setting)this.loop);
        this.sgMain.add((Setting)this.gapSeconds);
        this.sgMain.add((Setting)this.shuffle);
        this.sgMain.add((Setting)this.autoPlay);
        this.sgMain.add((Setting)this.followMcMusic);
        this.sgMain.add((Setting)this.resumeLast);
        this.sgMain.add((Setting)this.lastTrack);
        this.sgMain.add((Setting)this.lastPosSec);
        this.sgMain.add((Setting)this.muteVanilla);
        this.sgPlaylist.add((Setting)this.customList);
        this.sgPlaylist.add((Setting)this.disabled);
        this.sgMain.add(this.btnPlay);
        this.sgMain.add(this.btnRestart);
        this.sgMain.add(this.btnPrev);
        this.sgMain.add(this.btnNext);
        this.sgMain.add(this.btnRefresh);
        this.sgMain.add(this.btnDelete);
        this.sgMain.add((Setting)this.showLyrics);
        this.sgMain.add((Setting)this.lyricX);
        this.sgMain.add((Setting)this.lyricY);
        this.sgMain.add((Setting)this.lyricScale);
        this.sgMain.add((Setting)this.lyricLineGap);
        this.sgMain.add((Setting)this.lyricLineGapSmooth);
        this.sgMain.add((Setting)this.lyricLetterGap);
        this.sgMain.add((Setting)this.lyricBgOn);
        this.sgMain.add((Setting)this.holdLastLine);
        this.sgMain.add((Setting)this.progressBtn);
        this.sgMain.add((Setting)this.progressRefreshBtn);
        this.sgMain.add((Setting)this.barOn);
        this.sgMain.add((Setting)this.barStyle);
        this.sgMain.add((Setting)this.barStars);
        this.sgMain.add((Setting)this.starFlow);
        this.sgMain.add((Setting)this.starPulse);
        this.sgMain.add((Setting)this.starDensity);
        this.sgMain.add((Setting)this.starDir);
        this.sgMain.add((Setting)this.knobScale);
        this.sgMain.add((Setting)this.barX);
        this.sgMain.add((Setting)this.barY);
        this.sgMain.add((Setting)this.barW);
        this.sgMain.add((Setting)this.barH);
        this.sgMain.add((Setting)this.barScale);
        this.sgMain.add((Setting)this.classicW);
        this.sgMain.add((Setting)this.classicH);
        this.sgMain.add((Setting)this.classicScale);
        this.sgMain.add((Setting)this.classicCorner);
        this.sgMain.add((Setting)this.fillRainbow);
        this.sgMain.add((Setting)this.rainbowSpeed);
        this.sgMain.add((Setting)this.barTrack);
        this.sgMain.add((Setting)this.barFill);
        this.sgMain.add((Setting)this.ktv);
        this.sgMain.add((Setting)this.ktvSung);
        this.sgMain.add((Setting)this.ktvUnsung);
        this.sgMain.add((Setting)this.ktvSpeed);
        this.sgMain.add((Setting)this.lyricBg);
        this.sgMain.add((Setting)this.lyricFg);
this.sgMain.add((Setting)this.lyricSmooth);
        this.sgMain.add((Setting)this.lyricCenter);
        this.sgMain.add((Setting)this.lyricCenteredOnScreen);
        this.sgMain.add((Setting)this.showHud);
        this.sgMain.add((Setting)this.dbg);

        rescan();
    }

    /** 记住原版「音乐」音量的原值（<0 表示没存过） */
    private double savedMusicVolume = -1;

    /**
     * 应用 / 还原原版音乐音量为 0。
     *
     * <p>改的是 MC 自己的「音乐」音量滑块 —— 你在设置里会看到它变成 0，
     * 这是预期行为。停用模块时会还原成你原来的值。
     */
    private void applyVanillaMute() {
        try {
            // ★ 缓存 OptionInstance —— 每帧去 options 里查一次是白花的
            if (this.musicVolumeOpt == null) {
                this.musicVolumeOpt = mc.options.getSoundSourceOptionInstance(
                    net.minecraft.sounds.SoundSource.MUSIC);
            }
            net.minecraft.client.OptionInstance<Double> opt = this.musicVolumeOpt;
            if (opt == null) return;
            if (this.muteVanilla.get()) {
                double cur = opt.get();
                if (cur > 0.0) {
                    if (this.savedMusicVolume < 0) this.savedMusicVolume = cur;
                    opt.set(0.0);
                }
            }
            else if (this.savedMusicVolume >= 0) {
                opt.set(this.savedMusicVolume);
                this.savedMusicVolume = -1;
            }
        }
        catch (Throwable ignored) {
        }
    }

    @Override
    public void onActivate() {
        // ★ 防御式：任何一步失败都不能让「开启」失败
        //   （之前 rescan() 抛异常会让整个 onActivate 中断 →
        //     模块看起来点不开/不高亮、事件也不注册 → 歌词不显示）
        System.out.println("[sanr 音乐] onActivate 被调用（模块正在开启）");

        // 开音乐时自动关掉细节盔甲条
        try {
            var dab = meteordevelopment.meteorclient.systems.modules.Modules.get()
                .get(DetailArmorBar.class);
            if (dab != null && dab.isActive()) dab.disable();
        }
        catch (Throwable ignored) {
        }
        try {
            rescan();
            System.out.println("[sanr 音乐] 歌单扫描完成，共 " + this.tracks.size() + " 首");
        }
        catch (Throwable t) {
            System.out.println("[sanr 音乐] rescan 失败（已忽略）: " + t);
        }
        try {
            // ---- 1) 优先恢复上次进度（★ 不依赖「自动播放」开关）----
            //
            //   教训：这段逻辑原本套在 `if (autoPlay)` 里，结果用户的
            //   「自动播放」是关的 → 恢复分支整个被跳过，
            //   表现就是「关闭再开启没有保存进度」。
            //   「恢复进度」和「自动播放」是两个独立意图，必须分开判断：
            //     - 恢复进度：只要开了 resumeLast 就该尝试
            //     - 自动播放：恢复不成时，才决定要不要从头开播
            boolean restoredOk = false;
            if (this.resumeLast.get() && !this.playing && !this.tracks.isEmpty()) {
                String want = this.lastTrack.get();
                int idx = -1;
                if (want != null && !want.isBlank()) {
                    for (int i = 0; i < this.tracks.size(); i++) {
                        if (this.tracks.get(i).getName().equals(want)) {
                            idx = i;
                            break;
                        }
                    }
                }

                if (idx >= 0) {
                    int pos = Math.max(0, this.lastPosSec.get());
                    play(idx);
                    // 解码是异步的，这里只登记目标位置；
                    // 等真正开播后由 tickGlobal 执行定位。
                    this.pendingSeekSec = pos;
                    restoredOk = true;
                    System.out.println("[sanr 音乐] 准备恢复："
                        + this.tracks.get(idx).getName() + " @ " + fmtTime(pos));
                }
                else {
                    System.out.println("[sanr 音乐] 恢复未命中：歌单里找不到 '"
                        + want + "'（共 " + this.tracks.size() + " 首）");
                }
            }

            // ---- 2) 没恢复成 → 按「自动播放」决定从头开播 ----
            if (!restoredOk && this.autoPlay.get()
                && !this.tracks.isEmpty() && !this.playing) {
                play(0);
            }
        }
        catch (Throwable t) {
            System.out.println("[sanr 音乐] 自动播放失败（已忽略）: " + t);
        }
        System.out.println("[sanr 音乐] onActivate 正常结束 ✓");

        // ★ 聊天栏反馈 —— 之前这里【只有 System.out】（写日志文件），
        //   用户按快捷键/点模块开启后聊天栏什么都不显示，看着像「没生效」；
        //   而关闭那边有提示，两边不对称。这里补上。
        //   用 chatThrottled（500ms 节流）避免和 play() 的「正在播放 X」刷屏。
        chatThrottled("§7[音乐] §a音乐模块 §a已开启");
    }

    @Override
    public void onDeactivate() {
        // ★ 停止之前先把位置精确记下来 ——
        //   否则「停用模块 → 再开启」只能恢复到最多 5 秒前的定期保存点，
        //   听感上就是「重新播放」而不是「接着播」。
        saveProgressNow();
        stopPlayback();
        try {
            if (this.savedMusicVolume >= 0) {
                net.minecraft.client.OptionInstance<Double> opt =
                    mc.options.getSoundSourceOptionInstance(net.minecraft.sounds.SoundSource.MUSIC);
                if (opt != null) opt.set(this.savedMusicVolume);
            }
        }
        catch (Throwable ignored) {
        }
        this.savedMusicVolume = -1;

        // ★ 与 onActivate 对称的关闭提示
        chatThrottled("§7[音乐] §8音乐模块已关闭");
    }

    // ---------------------------------------------------------------- 歌单

    public String relOf(File f) {
        try {
            String b = musicDir().getAbsoluteFile().getPath().replace('\\', '/');
            String p = f.getAbsolutePath().replace('\\', '/');
            return p.startsWith(b) && p.length() > b.length()
                ? p.substring(b.length() + 1) : f.getName();
        }
        catch (Throwable t) {
            return f.getName();
        }
    }

    public void applyFilter() {
        // ★ 先记住「正在放的是哪个文件」——
        //   拖动排序会重排 tracks，如果 index 还认着老的位置，
        //   它指向的就会变成**另一首歌**：界面显示错、下一首也会跳错。
        //   （rescan() 里早就有这套按文件重新定位的逻辑，这里当初漏了。）
        File cur = currentlyPlayingFile();

        List<File> keep = new ArrayList<>();
        List<String> want = this.customList.get();
        // ★ 禁用的歌不进 tracks（见 disabled 设置的注释）——
        //   在构建层一次过滤，下游所有选歌入口自动跳过。
        List<String> dis = this.disabled.get();
        final Set<String> disSet = (dis == null || dis.isEmpty())
            ? Collections.emptySet() : new HashSet<>(dis);
        if (want != null && !want.isEmpty()) {
            for (String k : want) {
                File f = this.found.get(k);
                if (f != null && f.isFile() && !disSet.contains(k)) keep.add(f);
            }
        }
        else {
            // 没自定义列表 = 全量播放，也要剔除禁用的
            for (Map.Entry<String, File> e : this.found.entrySet()) {
                if (!disSet.contains(e.getKey())) keep.add(e.getValue());
            }
        }
        this.tracks.clear();
        this.tracks.addAll(keep);

        // ★ 按文件把 index 重新定位到新顺序里的位置
        if (cur != null) {
            String rel = relOf(cur);
            for (int i = 0; i < this.tracks.size(); i++) {
                if (relOf(this.tracks.get(i)).equals(rel)) {
                    this.index = i;
                    return;
                }
            }
            // ★ 当前歌不在新列表里（被禁用 / 被移出自定义列表）——
            //   必须把 index 置 -1。原来只处理了「越界」一种情况，
            //   没越界时 index 会继续指着老位置，而那已经是另一首歌了。
            this.index = -1;
        }
        if (this.index >= this.tracks.size()) this.index = -1;
    }

    public void rescan() {
        String keep = null;
        File cur = currentlyPlayingFile();
        if (cur != null) keep = relOf(cur);

        this.found.clear();
        File dir = musicDir();
        if (dir.isDirectory()) {
            scan(dir, 0);
            List<String> keys = new ArrayList<>(this.found.keySet());
            Collections.sort(keys);
            Map<String, File> sorted = new LinkedHashMap<>();
            for (String k : keys) sorted.put(k, this.found.get(k));
            this.found.clear();
            this.found.putAll(sorted);
        }

        List<String> cur2 = this.customList.get();
        List<String> next = new ArrayList<>(cur2 == null ? new ArrayList<>() : cur2);

        // ★ 自动移除：磁盘上已经不存在的曲目，从列表里一并删掉。
        //   以前只「加」不「删」—— 把文件移走/删掉后，列表里会一直留着
        //   点不开的僵尸条目，还得手动一个个点「-」。
        //   护栏：found 为空时一律不动。歌单目录临时不可用（路径写错 / 盘没挂上）
        //   不能当成「所有歌都被删了」，否则一次误判就把列表清空。
        int removed = 0;
        if (!this.found.isEmpty()) {
            java.util.Iterator<String> it = next.iterator();
            while (it.hasNext()) {
                String k = it.next();
                if (!this.found.containsKey(k)) {
                    System.out.println("[sanr 音乐] 列表自动移除（文件已不存在）: " + k);
                    it.remove();
                    removed++;
                }
            }
        }

        int added = 0;
        for (String k : this.found.keySet()) {
            if (!next.contains(k)) {
                next.add(k);
                added++;
            }
        }
        if (added > 0 || removed > 0 || next.isEmpty()) this.customList.set(next);
        applyFilter();

        if (keep != null) {
            for (int i = 0; i < this.tracks.size(); i++) {
                if (relOf(this.tracks.get(i)).equals(keep)) {
                    this.index = i;
                    break;
                }
            }
        }
        if (this.dbg.get()) {
            info("§7[音乐] §f扫描到 §e%d§f 首，列表 §e%d§f 首，新增 §e%d§f，自动移除 §e%d§f",
                this.found.size(), this.tracks.size(), added, removed);
        }
    }

    private void scan(File dir, int depth) {
        if (depth > 8) return;
        File[] fs = dir.listFiles();
        if (fs == null) return;
        for (File f : fs) {
            if (f.isDirectory()) {
                scan(f, depth + 1);
                continue;
            }
            String n = f.getName().toLowerCase(Locale.ROOT);
            if (n.endsWith(".ogg") || n.endsWith(".mp3") || n.endsWith(".wav") || n.endsWith(".flac")) {
                this.found.put(relOf(f), f);
            }
        }
    }

    public void doRescan() {
        rescan();
        // ★ 走「聊天栏提示」开关（之前这里绕过了开关直接发）
        if (this.chatFeedback.get()) {
            info("§7[音乐] §f歌单已刷新：扫描到 §e%d§f 首，列表 §e%d§f 首",
                this.found.size(), this.customList.get().size());
        }
    }

    private File musicDir() {
        String p = this.folder.get();
        p = (p == null || p.isBlank()) ? "music" : p.trim();
        File f = new File(p);
        if (f.isAbsolute()) return f;
        return new File(mc.gameDirectory, p);
    }

    // ---------------------------------------------------------------- 播放

    /**
     * 切换「播放 / 暂停」。
     *
     * <p>★★ 方法名<b>绝对不能</b>叫 {@code toggle}！★
     *
     * <p>Meteor 的 {@code Module} 有一个 {@code public void toggle()}，
     * 用来<b>切换模块的激活状态</b>（GUI 左键点击、快捷键都调它）。
     * 本类早先把这个播放控制方法也叫 {@code toggle()}，
     * <b>无意中覆盖了父类方法</b>，后果是：
     * <ul>
     *   <li>左键点击模块 → 只暂停/继续音乐，<b>模块永远激活不了</b></li>
     *   <li>模块左侧的紫色激活条<b>从不出现</b></li>
     *   <li>而且只有音乐模块这样 —— 其他模块没覆盖 toggle</li>
     * </ul>
     * <b>编译期不会报错</b>（签名完全合法），只在运行期表现为「点不动」，
     * 极难定位。已踩过。
     */
    public void togglePlayback() {
        if (this.playing && !this.paused) pause();
        else if (this.paused) resume();
        else play(this.index < 0 ? 0 : this.index);
    }

    public void pause() {
        if (!this.playing) return;
        boolean ok = this.player.pause();
        this.paused = true;
        // ★ 暂停时也把位置精确保存一次（暂停后定期保存不再触发）
        saveProgressNow();

        // 无论开关如何，都往日志文件里记一行（方便排查）
        System.out.println("[sanr 音乐] 已暂停于 " + fmtTime(this.player.positionSeconds()));
        chatThrottled("§8[音乐] §8已暂停于 %s",
            fmtTime(this.player.positionSeconds()));
    }

    /**
     * 供其它模块查询：音乐【是否处于暂停状态】。
     *
     * <p>「跟随音乐」联动用它判断 —— 暂停视为「没在播放」，
     * 跟随方（隐藏盔甲值）会一并关闭。
     *
     * <p>只暴露这一个只读查询，<b>不加 setter</b>：
     * 播放状态只能由播放控制方法改变，外部不该能改。
     */
    public boolean isPausedNow() {
        return this.paused;
    }

    /** 供其它模块查询：是否正在出声（已开播且未暂停）。 */
    public boolean isPlayingNow() {
        return this.playing && !this.paused;
    }

    public void resume() {
        if (!this.playing) {
            play(this.index < 0 ? 0 : this.index);
            return;
        }
        this.audibleWarned = false;
        boolean ok = this.player.resume();
        if (!ok) {
            // ★ 关键兜底：恢复不了就从头重播，绝不让「点了继续播放没声音」发生。
            //   （PcmPlayer.resume() 会因为越界/没有 PCM 等原因拒绝，
            //     以前那种情况是静默 return，界面上却显示「继续播放」，很难查。）
            warning("§7[音乐] §8无法从暂停位置恢复，改为从头播放");
            play(this.index < 0 ? 0 : this.index);
            return;
        }
        this.paused = false;
        // ★★ 恢复播放时也要加载歌词！
        //   歌词原来只在 play() 里加载 —— 但「暂停后继续播放」走的是 resume()，
        //   根本不会经过 play()，于是出现「歌在放、歌词不显示」。
        //   （和之前"两条路径只修一条"是同一个坑。）
        try {
            File cf = (this.index >= 0 && this.index < this.tracks.size())
                ? this.tracks.get(this.index) : null;
            if (cf != null) {
                Lyrics lyr = Lyrics.load(cf);
                this.lyrics = (lyr != null && !lyr.isEmpty()) ? lyr : null;
            }
        }
        catch (Throwable ignored) {
        }
        System.out.println("[sanr 音乐] 继续播放 从 " + fmtTime(this.player.positionSeconds()));
        chatThrottled("§8[音乐] §f继续播放 §f%s §8(从 %s)", this.current,
            fmtTime(this.player.positionSeconds()));
    }

    /**
     * 重置到开头继续播（独立于「播放/暂停」）。
     *
     * <p>为什么不复用 pause/resume：用户要的是「重新从头听」，
     * 不是「停住」——暂停会保留位置，再点继续还是回到原地。
     *
     * <p>没在播、或内存里没有可复用的 PCM（刚启动 / 切过歌）时，
     * 退回 {@code play()} 整首重播。
     */
    public void restart() {
        if (this.tracks.isEmpty()) {
            warning("§7[音乐] §8歌单是空的");
            return;
        }
        if (!this.playing || !this.player.restart()) {
            // 没有可复用的 PCM（或压根没在播）→ 整首重播
            play(this.index < 0 ? 0 : this.index);
            return;
        }
        this.paused = false;
        this.audibleWarned = false;
        // ★ 歌词时钟必须显式归零。
        //   lyricClockSec 只在「playing && !paused」时累加，
        //   但"不累加"并不会倒退 —— 不清 0 的话进度条回到开头、
        //   歌词还停在原来的位置。
        this.lyricClockSec = 0.0;
        this.lyricClockLastMs = 0;
        System.out.println("[sanr 音乐] 已重置到开头: " + this.current);
        chatThrottled("§8[音乐] §f已重置到开头 §f%s", this.current);
    }

    public void next() {
        if (this.tracks.isEmpty()) {
            warning("§7[音乐] §8歌单是空的");
            return;
        }
        int i;
        if (this.shuffle.get() && this.tracks.size() > 1) {
            i = this.index;
            while (i == this.index) i = (int) (Math.random() * this.tracks.size());
        }
        else {
            i = this.index + 1;
        }
        play(i);
    }

    public void prev() {
        if (this.tracks.isEmpty()) return;
        int i = this.index - 1;
        if (i < 0) i = this.tracks.size() - 1;
        play(i);
    }

    public synchronized void stopPlayback() {
        this.playToken++;
        this.nextPlayAtMs = -1L;   // 手动停止/切歌 → 取消待执行的切歌空窗
        this.player.stop();
        this.playing = false;
        this.paused = false;
    }

    /** 播放歌单里第 i 首（越界取模）。解码在后台线程，不卡游戏。 */
    /**
     * 带节流的聊天栏发言。
     *
     * <p>为什么：调试期把详细提示直接关掉是矫枉过正 —— 用户什么都看不到，
     * 反而分不清「没生效」和「生效了但没提示」。正确做法是**保留提示 + 限流**：
     * 两条之间至少间隔 {@code 500ms}，连点时就只显示最后几次，
     * 不会刷屏，也不会完全没有反馈。
     */
    private void chatThrottled(String fmt, Object... args) {
        long now = System.nanoTime();
        if (now - this.lastChatNanos < 500_000_000L) return;   // 500ms
        this.lastChatNanos = now;

        if (this.chatFeedback.get()) info(fmt, args);
    }

    /** 两个 ARGB 颜色按 t(0..1) 插值 —— 逐字进度的边界字用它做渐变 */
    public static int lerpArgbPublic(int a, int b, double t) {
        if (t <= 0) return a;
        if (t >= 1) return b;
        int aa = (a >>> 24) & 0xFF, ar = (a >> 16) & 0xFF;
        int ag = (a >> 8) & 0xFF, ab = a & 0xFF;
        int ba = (b >>> 24) & 0xFF, br = (b >> 16) & 0xFF;
        int bg = (b >> 8) & 0xFF, bb = b & 0xFF;
        int ra = (int) Math.round(aa + (ba - aa) * t);
        int rr = (int) Math.round(ar + (br - ar) * t);
        int rg = (int) Math.round(ag + (bg - ag) * t);
        int rb = (int) Math.round(ab + (bb - ab) * t);
        return (ra << 24) | (rr << 16) | (rg << 8) | rb;
    }

    private static int argbOf(SettingColor c) {
        if (c == null) return 0;
        return ((c.a & 0xFF) << 24) | ((c.r & 0xFF) << 16)
             | ((c.g & 0xFF) << 8) | (c.b & 0xFF);
    }

    /**
     * 画歌词。
     *
     * <p>「大小」是用 {@code graphics.pose()} 的矩阵缩放做的 ——
     * 所以放大不会糊（不是位图拉伸，是矢量重绘）。
     * 缩放之后坐标系也跟着放大，所以位置都要先除以 scale 换算回缩放空间。
     */
    /** 歌词诊断的节流时间戳（调试模式用） */
    private static long LYRIC_DIAG_LAST = 0;

    /**
     * 当前这首歌的时长（秒）。
     * ★ 单曲循环时播放位置【不会归零】——会一直涨过总时长，
     *   所以歌词要按 {@code pos % 时长} 折算回歌内位置，否则循环后就对不上了。
     */
    private volatile double songDurationSec = 0.0;

    /**
     * 歌词专用的「播放时钟」（秒）——自己累加，不依赖 player.positionSeconds()。
     *
     * <p>★ 为什么不能用 player.positionSeconds()：
     *   PcmPlayer 的循环是交给 MC 声道的 {@code setLooping(true)} 做的 ——
     *   音频确实会重播，但那个位置是「已写入字节数 ÷ 每秒字节」算出来的，
     *   一轮写满之后就【不再增长了】（实测停在 182.1 秒）。
     *   所以歌词在第二轮就彻底对不上。
     *
     * <p>这个时钟只在「正在播放且未暂停」时累加，播放新歌时归零。
     */
    private double lyricClockSec = 0.0;
    private long lyricClockLastMs = 0;

    /** 进度显示刷新的节流时间戳 */
    private static long PROGRESS_LAST = 0;

    /** tick 诊断的节流时间戳 */
    private static long TICK_DIAG_LAST = 0;

    /** 绘制诊断的节流时间戳 */
    private static long DRAW_DIAG_LAST = 0;

    /** 全局实例引用 —— 让不依赖模块状态的路由也能拿到它渲染歌词 */
    public static volatile MusicPlayer INSTANCE = null;

    /**
     * 供全局渲染路由调用（不依赖模块是否激活）。
     * 见 {@code LyricsGlobal}。
     */
    public void renderLyricsGlobal(Render2DEvent event) {
        try {
            drawLyrics(event);
        }
        catch (Throwable ignored) {
        }
    }

    /**
     * 屏幕上的总进度条（图形）。
     *
     * <p><b>为什么单独成一个方法：</b>进度条和歌词是两件互相独立的事 ——
     * 它只依赖「歌在放」+「总时长已知」。以前这段代码跟在歌词绘制流程里、
     * 而且在 {@code if (draw.isEmpty()) return;} 之后，
     * 结果任何一个歌词相关的提前返回都会把进度条一起带走
     * （歌尾纯伴奏 / 没有歌词文件 / 关掉歌词显示）。
     *
     * <p>用【普通 GUI 坐标】画 —— 不参与歌词的缩放，位置长宽全由设置决定。
     */
    private void drawProgressBar(Render2DEvent event) {
        if (!this.barOn.get()) return;
        if (!this.playing) return;                 // 没在播就不画
        if (this.songDurationSec <= 1.0) return;   // 还没解码完，不知道总长
        try {
            double bpos = this.lyricClockSec % this.songDurationSec;
            double br = bpos / this.songDurationSec;
            // ★ 暂停时【保留】当前位置，不清零。
            //   原来写的是 `(playing && !paused) ? bpos/dur : 0.0` ——
            //   一暂停进度条就整根空掉，暂停时反而看不到"停在哪了"。
            //   时钟本来就在暂停时不走，所以这里直接取位置即可。
            if (br < 0) br = 0;
            if (br > 1) br = 1;
            int bx0 = this.barX.get();
            int by0 = this.barY.get();

            // ★ 尺寸两套分开：星空用「进度条长度/粗细/大小」，
            //   经典用「经典：长度/粗细/大小」—— 各用各的，切风格不用重调。
            boolean astraStyle = this.barStyle.get() == BarStyle.星空;
            int bw0 = astraStyle ? Math.max(2, this.barW.get())
                                 : Math.max(2, this.classicW.get());
            int bh0 = astraStyle ? Math.max(1, this.barH.get())
                                 : Math.max(1, this.classicH.get());
            double bsc = astraStyle ? this.barScale.get() : this.classicScale.get();
            if (bsc < 0.05) bsc = 0.05;
            bw0 = Math.max(2, (int) Math.round(bw0 * bsc));
            bh0 = Math.max(1, (int) Math.round(bh0 * bsc));

            // 按住左 Shift + 左键拖动进度条位置
            HudDrag.tick(this.barX, bx0, by0, bw0, Math.max(6, bh0), this.barX, this.barY);
            bx0 = this.barX.get();
            by0 = this.barY.get();

            // ★ 框按真实绘制：星空样式会加高并上移，经典样式就是 bh0
            int hBox = astraStyle
                ? Math.max(bh0, Math.max(4, (int) Math.round(10 * bsc))) : bh0;
            int yBox = by0 - (hBox - bh0) / 2;
            HudDrag.box(this.barX, bx0, yBox, bw0, Math.max(6, hBox));

            if (astraStyle) {
                // ★ 星空的最小粗细保底也随整体大小缩放 ——
                //   否则缩小时高度卡在 10 不动、宽度却变短，比例失真。
                int minH = Math.max(4, (int) Math.round(10 * bsc));
                int hEff = Math.max(bh0, minH);
                int yEff = by0 - (hEff - bh0) / 2;   // 保持纵向中心不变
                drawAstraBar(event, br, bx0, yEff, bw0, hEff);
                return;
            }

            int track = argbOf(this.barTrack.get());
            int doneW = (int) Math.round(bw0 * br);
            int shapeIdx = this.classicCorner.get();
            if (shapeIdx <= 0) {
                // 圆角 0 = 直角：直接用 fill（原来的做法）
                if (((track >>> 24) & 0xFF) > 0) {
                    event.graphics.fill(bx0, by0, bx0 + bw0, by0 + bh0, track);
                }
                if (doneW > 0) {
                    int fillC = fillColorNow();
                    if (((fillC >>> 24) & 0xFF) > 0) {
                        event.graphics.fill(bx0, by0, bx0 + doneW, by0 + bh0, fillC);
                    }
                }
            }
            else {
                // ★ 圆角 > 0：白色圆角形状贴图 + 颜色调制（26.2 的 blit 带 color 参数）。
                //   已播段整条画、scissor 裁到已播宽度（和星空同一手法）。
                Identifier shape = CLASSIC_SHAPES[
                    Math.min(shapeIdx, CLASSIC_SHAPES.length) - 1];
                if (((track >>> 24) & 0xFF) > 0) {
                    blitShape(event, shape, bx0, by0, bx0 + bw0, by0 + bh0, track);
                }
                if (doneW > 0) {
                    int fillC = fillColorNow();
                    if (((fillC >>> 24) & 0xFF) > 0) {
                        event.graphics.enableScissor(bx0, by0, bx0 + doneW, by0 + bh0);
                        this.scissorGuard = true;
                        try {
                            blitShape(event, shape, bx0, by0, bx0 + bw0, by0 + bh0, fillC);
                        }
                        finally {
                            this.scissorGuard = false;
                            event.graphics.disableScissor();
                        }
                    }
                }
            }
        }
        catch (Throwable ignored) {
        }
    }

    // ---- 经典风格圆角形状（白色圆角矩形贴图，靠颜色调制染色）----

    /** 4 档圆角（半径 4/8/12/24，相对 48 高），对应设置值 1~4。 */
    private static final Identifier[] CLASSIC_SHAPES = new Identifier[] {
        Identifier.fromNamespaceAndPath("sanr", "textures/gui/classic_bar_r4.png"),
        Identifier.fromNamespaceAndPath("sanr", "textures/gui/classic_bar_r8.png"),
        Identifier.fromNamespaceAndPath("sanr", "textures/gui/classic_bar_r12.png"),
        Identifier.fromNamespaceAndPath("sanr", "textures/gui/classic_bar_r24.png"),
    };

    /**
     * 白色形状贴图 + 颜色调制：整图缩放到 (x0,y0)-(x1,y1)。
     *
     * <p>★ 用的是带 color 的 blit 重载（javap 实测 26.2）：
     * {@code blit(pipeline, id, x, y, u, v, w, h, uWidth, vHeight, texW, texH, color)} ——
     * 顶点色 × 贴图色，白色贴图 × 任意 ARGB = 任意颜色的形状。
     * <b>不带 pipeline 的 blit 重载没有颜色调制</b>，别用错（那个的 u,v 还是
     * 像素单位、uWidth 固定 = w，做不到整图缩放）。
     */
    private static void blitShape(Render2DEvent event, Identifier id,
                                  int x0, int y0, int x1, int y1, int color) {
        event.graphics.blit(RenderPipelines.GUI_TEXTURED, id,
            x0, y0, 0f, 0f,
            x1 - x0, y1 - y0,
            512, 48, 512, 48,
            color);
    }

    /**
     * 已播部分的当前颜色 —— 彩虹模式时按时间循环色相，否则用「进度条已播色」。
     */
    private int fillColorNow() {
        if (this.fillRainbow.get()) {
            // ★ 20Hz 就够了：彩虹每 50ms 变一次，肉眼完全分辨不出，
            //   却能省掉大部分帧的 HSV 计算（进度条一次、星星一次）。
            long now = System.currentTimeMillis();
            if (now - this.fillColorAtMs < 50L) return this.fillColorCached;
            this.fillColorAtMs = now;
            double t = (now % 6000000L) / 1000.0;   // 100 分钟回绕
            double hue = (t * 0.15 * this.rainbowSpeed.get()) % 1.0;
            this.fillColorCached = hsvArgb(hue);
            return this.fillColorCached;
        }
        return argbOf(this.barFill.get());
    }

    /** 彩虹色的 50ms 缓存（20Hz） */
    private long fillColorAtMs = 0;
    private int fillColorCached = 0;

    /** HSV(h, 1, 1) → ARGB（s=1、v=1 的快速式，彩虹够用）。 */
    private static int hsvArgb(double h) {
        h = h - Math.floor(h);
        double r = clip01(Math.abs(h * 6 - 3) - 1);
        double g = clip01(2 - Math.abs(h * 6 - 2));
        double b = clip01(2 - Math.abs(h * 6 - 4));
        return 0xFF000000 | ((int) (r * 255) << 16) | ((int) (g * 255) << 8) | (int) (b * 255);
    }

    private static double clip01(double v) {
        return v < 0 ? 0 : (v > 1 ? 1 : v);
    }

    // ---- Astra 星空风格（贴图：轨道 / 渐变填充 / 白色圆钮）----
    private static final Identifier ASTRA_TRACK = Identifier.fromNamespaceAndPath("sanr", "textures/gui/astra_bar_track.png");
    private static final Identifier ASTRA_FILL  = Identifier.fromNamespaceAndPath("sanr", "textures/gui/astra_bar_fill.png");
    private static final Identifier ASTRA_KNOB  = Identifier.fromNamespaceAndPath("sanr", "textures/gui/astra_bar_knob.png");

    /**
     * Astra 风格进度条。
     *
     * <p>圆角全靠贴图（用户要求「圆角最好贴图」）—— 胶囊两端是贴图自带的圆弧，
     * 不逐行算圆。进度的裁剪用 scissor：整根渐变按全宽画，剪到已播宽度为止，
     * 这样渐变永远铺满整根条（左浅右深），不会随进度压缩。
     *
     * <p>圆钮直径比条粗一圈（+6），中心被夹在两条圆头的圆心之间 ——
     * 0% 时贴在左端、100% 时贴在右端，和 Astra 截图一致。
     */
    /** 星点数量上限（实际数量看「星点数量」设置）。 */
    private static final int STAR_MAX = 80;

    /**
     * 会动的白色小星点 —— 缓慢向右流动 + 明暗呼吸。
     *
     * <p>必须在「已播部分」的 scissor 里调用：星点按**整条宽度**算位置，
     * 被 scissor 自然裁掉，所以没播到的那段不会有星点。
     *
     * <p>位置用**黄金比例低差异序列**（不是 Random）—— 分布均匀，
     * 而且每帧都一样，不会跳。{@code tMs} 传 0 就是静止状态。
     * {@code flow} / {@code pulse} 是速度倍率：0 = 该项不动，1 = 默认，3 = 三倍速。
     */
    private static void drawAstraStars(Render2DEvent event, int x, int y, int w, int h,
                                       long tMs, double flow, double pulseSpd,
                                       int count, boolean toLeft, int clipRight) {
        int r = h / 2;                       // 圆头半径，星点避开两端圆弧
        int usable = w - 2 * r - 4;
        if (usable <= 0 || h <= 4 || count <= 0) return;

        double t = tMs / 1000.0;
        double dir = toLeft ? -1.0 : 1.0;
        for (int i = 0; i < count; i++) {
            double bx = (i * 0.6180339887) % 1.0;
            double by = (i * 0.3819660113) % 1.0;
            double fx = (bx + t / 40.0 * flow * dir) % 1.0;
            if (fx < 0) fx += 1.0;           // Java 负数取模会得到负值，要补回来
            int sx = x + r + 2 + (int) Math.round(fx * usable);
            // ★ 已被 scissor 裁掉的那半边根本看不见 —— 直接不提交这次 blit，
            //   画面像素完全一样，但少画一半的贴图。
            if (clipRight > 0 && sx >= clipRight) continue;
            int sy = y + 2 + (int) Math.round(by * (h - 4));

            double pulse = 0.35 + 0.65 * (0.5 + 0.5 * Math.sin(t * 2.2 * pulseSpd + i * 1.7));

            // ★ 星点是**贴图圆点**（用户要求），不是 fill 出来的方块 ——
            //   fill 只能画矩形，在 GUI 缩放 4 下就是明显的方疙瘩。
            //   闪烁亮度靠 8 档预生成的圆点贴图切换（blit 没法传颜色调制）。
            int lvl = (int) Math.round((pulse - 0.35) / 0.65 * 7.0);
            if (lvl < 0) lvl = 0;
            if (lvl > 7) lvl = 7;
            // 星点画在条内，圆心对齐像素中心让圆更周正
            // ★ 尺寸随条高缩放（参照图实测：星点直径 ≈ 条高的 0.12）——
            //   条高 10 时算出约 1px，太小看不清，保底 2px。
            int sz = Math.max(2, (int) Math.round(h * 0.12));
            if (i % 4 == 0) sz += 1;                        // 少数稍大的星
            // ★ blit 参数签名（javap 实测 26.2）：
            //   blit(id, x0, y0, x1, y1, u0, u1, v0, v1)
            //   前四个是【两个角坐标】不是 (x,y,w,h)；后四个是 u0,u1,v0,v1
            //   —— 不是直觉的 u0,v0,u1,v1！(0,0,1,1) 会变成 UV 零跨度（只采样一个点）。
            event.graphics.blit(ASTRA_STARS[lvl], sx - 1, sy - 1, sx - 1 + sz, sy - 1 + sz,
                0f, 1f, 0f, 1f);
        }
    }

    /** 8 档亮度的白色圆点贴图（闪烁时按相位切档）。 */
    private static final Identifier[] ASTRA_STARS = new Identifier[8];

    static {
        for (int i = 0; i < ASTRA_STARS.length; i++) {
            ASTRA_STARS[i] = Identifier.fromNamespaceAndPath(
                "sanr", "textures/gui/astra_star_" + i + ".png");
        }
    }

    private void drawAstraBar(Render2DEvent event, double br, int x, int yEff, int w, int hEff) {
        // ★ 最小粗细保底与纵向修正已挪到调用方（drawProgressBar）——
        //   因为保底值要跟着「进度条大小」等比缩放，而缩放只有那边知道。
        //   这里直接吃算好的 yEff / hEff。
        long nowMs = this.barStars.get() ? System.currentTimeMillis() : 0L;
        try {
            // 轨道（浅紫灰胶囊）
            // ★ blit(id, x0, y0, x1, y1, u0, u1, v0, v1) —— 实测签名见 drawAstraStars
            event.graphics.blit(ASTRA_TRACK, x, yEff, x + w, yEff + hEff,
                0f, 1f, 0f, 1f);

            // 填充（紫渐变），scissor 裁到已播宽度；星点画在同一个 scissor 里
            int doneW = (int) Math.round(w * br);
            if (doneW > 0) {
                event.graphics.enableScissor(x, yEff - 2, x + doneW, yEff + hEff + 2);
                this.scissorGuard = true;
                try {
                    event.graphics.blit(ASTRA_FILL, x, yEff, x + w, yEff + hEff,
                        0f, 1f, 0f, 1f);
                    drawAstraStars(event, x, yEff, w, hEff, nowMs,
                        this.starFlow.get(), this.starPulse.get(),
                        Math.min(STAR_MAX, Math.max(0, this.starDensity.get())),
                        this.starDir.get() == StarFlowDir.向左, x + doneW);
                }
                finally {
                    this.scissorGuard = false;
                    event.graphics.disableScissor();
                }
            }

            // 白色圆钮（大小可调；设 0 就不画）
            int r = hEff / 2;
            int kr = (int) Math.round(hEff * this.knobScale.get() / 2.0);
            if (kr > 0) {
                int cx = x + r + (int) Math.round((w - 2 * r) * br);
                int cy = yEff + hEff / 2;
                event.graphics.blit(ASTRA_KNOB, cx - kr, cy - kr, cx + kr, cy + kr,
                    0f, 1f, 0f, 1f);
            }
        }
        catch (Throwable t) {
            System.out.println("[sanr 音乐] Astra 进度条绘制失败: " + t);
        }
    }

    /**
     * HUD 编辑：每帧无条件登记歌词 / 进度条的框（没播放、没歌词时也画框）。
     *
     * <p>几何与坐标换算全部照抄真实绘制：进度条按星空/经典风格分别取 W/H
     * 再乘 scale；歌词按 lyricScale + 真实行宽 + 行数，并处理居中/屏幕居中。
     * 这样同一个 owner 的框永远跟实际内容一致，拖动写回也走同一套换算。
     * 播放中 drawProgressBar / drawLyrics 末尾的 box 会再覆盖成更精确的值。
     */
    private void registerHudBoxes(Render2DEvent event) {
        try {
            // ---- 进度条：与 drawProgressBar 相同的风格 / 缩放换算 ----
            boolean astra = this.barStyle.get() == BarStyle.星空;
            int bw = astra ? Math.max(2, this.barW.get()) : Math.max(2, this.classicW.get());
            int bh = astra ? Math.max(1, this.barH.get()) : Math.max(1, this.classicH.get());
            double bsc = astra ? this.barScale.get() : this.classicScale.get();
            if (bsc < 0.05) bsc = 0.05;
            int bwPx = Math.max(2, (int) Math.round(bw * bsc));
            int bhPx = Math.max(1, (int) Math.round(bh * bsc));
            int hBar = astra
                ? Math.max(bhPx, Math.max(4, (int) Math.round(10 * bsc))) : bhPx;
            int yBar = this.barY.get() - (hBar - bhPx) / 2;
            HudDrag.tick(this.barX, this.barX.get(), this.barY.get(), bwPx,
                Math.max(6, bhPx), this.barX, this.barY);
            HudDrag.box(this.barX, this.barX.get(), yBar, bwPx, Math.max(6, hBar));

            // ---- 歌词：与 drawLyrics 相同的缩放 / 居中换算 ----
            double scD = this.lyricScale.get();
            float sc = (float) Math.max(0.1, scD);
            boolean hasLines = this.playing && !this.drawBuf.isEmpty();
            int maxLW = 1;
            if (hasLines) {
                for (String lt : this.drawBuf) maxLW = Math.max(maxLW, lyricWidth(lt));
            }
            if (maxLW <= 1) maxLW = mc.font.width("歌词");
            int boxW = Math.max(1, Math.round(maxLW * sc));
            int halfLW = Math.round(maxLW * sc / 2f);
            int screenHalfX = Math.round((event.screenWidth - maxLW * sc) / 2f);
            boolean center = this.lyricCenter.get();
            boolean screenCenter = this.lyricCenteredOnScreen.get();
            int boxX = screenCenter ? screenHalfX
                : (center ? this.lyricX.get() - halfLW : this.lyricX.get());
            int lines = hasLines ? this.drawBuf.size() : 1;
            int boxH = Math.max(1, Math.round(lines * (mc.font.lineHeight + 2) * sc));
            HudDrag.tick(this.lyricX, boxX, this.lyricY.get(), boxW, boxH,
                () -> screenCenter ? screenHalfX
                    : (center ? this.lyricX.get() - halfLW : this.lyricX.get()),
                () -> this.lyricY.get(),
                v -> { if (!screenCenter) this.lyricX.set(center ? v + halfLW : v); },
                v -> this.lyricY.set(v));
            HudDrag.box(this.lyricX, boxX, this.lyricY.get(), boxW, boxH);
        }
        catch (Throwable ignored) {
        }
    }

    private void drawLyrics(Render2DEvent event) {
        // ★ 修复(2026-10-18)：这里原来每帧无条件 disableScissor()「防御残留裁剪」。
        //   但 26.2 的 GuiGraphicsExtractor 每帧新建（裁剪栈不跨帧残留），且本类所有
        //   enable/disable 都是 try/finally 配对 —— 栈空时 pop() 会抛
        //   IllegalStateException，被 catch 吞掉但异常要捕获堆栈，
        //   spark 实测白吃掉 1704ms/85s ≈ 2% 渲染线程。
        //   改为按自己的跟踪标记清理：只有真启用过才禁用，且不再抛异常。
        if (this.scissorGuard) {
            this.scissorGuard = false;
            try {
                event.graphics.disableScissor();
            }
            catch (Throwable ignored) {
            }
        }

        // ★★ 总进度条必须【独立于歌词】先画。
        //   它只跟「歌在放 + 知道总时长」有关，跟有没有歌词、歌词开没开、
        //   歌词是不是刚好唱完了，全都没关系。
        //   以前它画在下面 `if (draw.isEmpty()) return;` 的**后面**，
        //   于是这几种情况进度条会一起消失：
        //     ① 歌尾的大段纯伴奏（《青衣》末句 2:27、全曲 3:07，空 40 秒）← 用户报的
        //     ② 这首歌根本没有 .lrc 文件
        //     ③ 关掉「显示歌词」—— 两个独立开关被绑死在一起
        this.drawProgressBar(event);

        // ★ HUD 编辑：每帧无条件登记歌词/进度条的【真实包围盒】。
        //   没播放 / 没歌词时模块本来不登记框，以前由 HudEditor 用硬编码尺寸补，
        //   导致框错位 + 每 200ms 闪一次。现在由模块自己（唯一知道缩放/居中/
        //   星空-经典风格换算的地方）每帧登记；播放中会被后面的精确登记覆盖。
        if (HudDrag.editMode) registerHudBoxes(event);

        if (!this.showLyrics.get()) return;
        // ★ 歌没在放就不画歌词 ——
        //   播放停止/播完后 player.positionSeconds() 还在往上涨，
        //   不拦的话歌词会「音乐都停了还在自己走」。
        if (!this.playing) return;
        final Lyrics lyr = this.lyrics;
        if (lyr == null || lyr.isEmpty()) return;
        if (mc.player == null) return;

        double scD = this.lyricScale.get();
        float sc = (float) scD;
        if (sc < 0.1f) sc = 0.1f;

        // 定时歌词只显示当前一句；纯文本（.txt）最多显示前 8 行
        // ★ 复用同一个列表，别每帧 new（渲染每帧都跑一次）
        java.util.List<String> draw = this.drawBuf;
        draw.clear();
        if (lyr.isTimed()) {
            // ★★ 时钟基准：优先用「音频真实字节位置」换算成秒，
            //   而不是自己拿墙钟一帧帧累加。
            //
            //   为什么：墙钟累加有两个系统性误差，都会让歌词越走越慢 ——
            //     ①解码要1~3秒才开始出声，但歌词时钟从「请求播放」那刻就走了；
            //     ② 每帧 dt 截断到毫秒再累加，误差单向累积、不会自己消掉。
            //   跑几分钟就能差出好几秒，表现为逐字高亮明显跟不上人声
            //   （用户反馈「逐字速度太慢了」）。
            //
            //   player.positionBytes() 直接由 playStartNanos + 已播字节算出，
            //   和真正送进声卡的数据同源，不存在上述漂移；
            //   单曲循环时它已经对整段取模，正好等于「本轮内位置」。
            //
            //   取不到（有解码线程正在跑、还没给PCM）时退回墙钟，
            //   保证歌词至少有反应、不会整段空白。
            double pos = -1;
            try {
                int bps = this.player.bytesPerSecondPublic();
                // ★ 判据不能用 pb > 0 —— 刚开始播时 pb 恰好是 0，
                //   会被误判成「取不到」而掉回墙钟，于是又变回原来的慢。
                //   只要 bps 有效（已解码出 PCM），就直接采信 positionBytes()。
                if (bps > 0) {
                    pos = this.player.positionBytes() / (double) bps;
                }
            }
            catch (Throwable ignored) {
            }
            // ★ 只有「还没解码完 / 无 PCM」才退回墙钟（此时歌词会从头等）。
            if (pos < 0) {
                long nowClock = System.currentTimeMillis();
                if (this.lyricClockLastMs == 0) this.lyricClockLastMs = nowClock;
                double dt = (nowClock - this.lyricClockLastMs) / 1000.0;
                this.lyricClockLastMs = nowClock;
                if (dt > 0 && dt < 1.0 && this.playing && !this.paused) {
                    this.lyricClockSec += dt;
                }
                pos = this.lyricClockSec;
            }
            else {
                this.lyricClockSec = pos;    // 顺手同步，供暂停/重置等处读取
            }
            // ★ 把播放位置折算回「歌内位置」：
            //   单曲循环时位置不会归零（182 秒后继续涨到 364、546…），
            //   取模之后每轮都能从第一句重新开始。
            if (this.songDurationSec > 1.0) {
                pos = pos % this.songDurationSec;
            }
            // ★ 歌词唱完之后怎么显示（见 holdLastLine 的说明）。
            //   开（默认）：一直显示最后一句，直到整首播完 ——
            //              lineAt() 在超出末句时间戳时会返回最后一行，
            //              正好就是我们要的效果，不用额外处理。
            //   关：回到旧行为，超出末句 8 秒就清空。
            //   （旧行为的问题：《青衣》末句在 2:27、全曲 3:07，
            //     后面 40 秒纯伴奏会让歌词区整片空掉，看着像坏了。）
            if (this.holdLastLine.get() || pos <= lyr.lastTimeSeconds() + 8.0) {
                String s = lyr.lineAt(pos);
                if (!s.isEmpty()) draw.add(s);
            }
        }
        else {
            java.util.List<String> all = lyr.plainLines();
            int n = Math.min(all.size(), 8);
            for (int i = 0; i < n; i++) draw.add(all.get(i));
        }
        if (draw.isEmpty()) return;

        // ★ 逐字进度：算当前句「唱到第几个字」
        double sungProgress = -1;          // 0..1；-1 = 不用逐字效果
        int cSung = argbOf(this.ktvSung.get());
        int cUnsung = argbOf(this.ktvUnsung.get());
        if (this.ktv.get() && lyr.isTimed() && !draw.isEmpty()) {
            try {
                // ★ 必须用【取模后】的位置 —— 否则第二轮时时钟已 190+ 秒，
                //   超出歌词范围就再也算不出逐字进度了（第一轮正常、第二轮失效）
                double kpos = this.lyricClockSec;
                if (this.songDurationSec > 1.0) {
                    kpos = kpos % this.songDurationSec;
                }
                double st = lyr.currentStartSeconds(kpos);
                double en = lyr.nextTimeAt(kpos);
                if (en > st + 0.05) {
                    double t = (kpos - st) / (en - st) * this.ktvSpeed.get();
                    if (t < 0) t = 0;
                    if (t > 1) t = 1;
                    sungProgress = t;      // ★ 直接存比例，交给裁剪做像素级过渡
                }
            }
            catch (Throwable ignored) {
            }
        }

        final int bg = argbOf(this.lyricBg.get());
        final int fg = argbOf(this.lyricFg.get());
        int baseX = this.lyricX.get();
        int baseY = this.lyricY.get();

        // ★ 真实歌词宽度（缩放空间 px）：框与拖动换算都按它算，不再固定 320
        int maxLW = 1;
        for (String lt : this.drawBuf) maxLW = Math.max(maxLW, lyricWidth(lt));
        final int boxW = Math.max(1, Math.round(maxLW * sc));
        final int halfLW = Math.round(maxLW * sc / 2f);
        final int screenHalfX = Math.round((event.screenWidth - maxLW * sc) / 2f);
        final boolean center = this.lyricCenter.get();
        final boolean screenCenter = this.lyricCenteredOnScreen.get();
        final int boxX = screenCenter ? screenHalfX
            : (center ? baseX - halfLW : baseX);

        // 拖动写回：center 时 lyricX 存「中心 x」；screenCenter 时位置与设置无关
        // ★ 只有真的在拖这个元素时，才走带 lambda 的 tick 重载 ——
        //   lambda 在调用点求值，平时每帧白造 4 个对象。不拖时只要登记一下命中框，
        //   真正精确的框在后面还会用 box() 覆盖一次，行为完全等价。
        if (HudDrag.isDragging(this.lyricX)) {
            HudDrag.tick(this.lyricX, boxX, baseY, boxW, 32,
                () -> screenCenter ? screenHalfX
                    : (center ? this.lyricX.get() - halfLW : this.lyricX.get()),
                () -> this.lyricY.get(),
                v -> { if (!screenCenter) this.lyricX.set(center ? v + halfLW : v); },
                v -> this.lyricY.set(v));
        }
        else {
            HudDrag.box(this.lyricX, boxX, baseY, boxW, 32);
        }
        baseX = this.lyricX.get();
        baseY = this.lyricY.get();
        final int fh = mc.font.lineHeight;
        // ★★ 26.2 的 lineHeight = 13，但中文（unicode 页）字形实际只有 ~9px 高。
        //   之前拿 lineHeight 当字高 → 平滑字比原版大 44%（实测 62px vs 43px）。
        //   中文字形宽高相等，用「中」字的宽度作为真实字高最准。
        final int glyphH = Math.max(1, mc.font.width("中"));
        // ★ 行间距可调；平滑字体用自己那一份（两者互斥显示）
        final boolean smoothForLine = this.lyricSmooth.get();
        final int gap = smoothForLine ? this.lyricLineGapSmooth.get()
                                      : this.lyricLineGap.get();
        final int lh = Math.max(1, fh + gap);
        final float screenW = event.screenWidth;
        // 真实高度：行数 × 行高 × 缩放（原来固定 32）
        HudDrag.box(this.lyricX, boxX, baseY, boxW,
            Math.max(1, Math.round(this.drawBuf.size() * lh * sc)));

        // ★ 每帧只做一次：重置平滑纹理的新建预算（防止多行同时首次出现卡顿）
        SmoothLyric.beginFrame();
        final boolean smoothAll = this.lyricSmooth.get();
        // ★ 循环不变式提到循环外：8 行 × 60fps 省掉 400+ 次除法/比较
        final float invSc = sc > 0.01f ? 1f / sc : 1f;
        final int baseXs = Math.round(baseX * invSc);
        final int baseYs = Math.round(baseY * invSc);
        final int screenWl = Math.round(screenW * invSc);
        final boolean bgOn = this.lyricBgOn.get() && ((bg >>> 24) & 0xFF) > 0;
        var pose = event.graphics.pose();
        pose.pushMatrix();
        pose.scale(sc, sc);
        for (int i = 0; i < draw.size(); i++) {
            String t = draw.get(i);
            // ★ 平滑模式优先用纹理宽度，成功时不必再调 mc.font.width（省 glyph 查找）
            int w = 0;
            // ★ 位置计算永远用原版宽度 —— 平滑字体只负责「画得更平滑」，
            //   绝不碰 sx/sy/w 的计算，保证开关前后位置一模一样。
            final boolean smoothNow = smoothAll;   // 复用循环外取好的开关，不重复 get()
            SmoothLyric.Text smoothBase = null;
            if (smoothNow) {
                boolean ktvNow = sungProgress >= 0 && i == 0 && sungProgress < 1.0;
                smoothBase = SmoothLyric.get(t, sc, ktvNow ? cUnsung : fg,
                    this.lyricLetterGap.get());
                // ★ 宽度必须和 blitSmooth 的算法完全一致（都用预存的 drawLogicalW）
                if (smoothBase != null) w = smoothBase.drawLogicalW;
                // ★ 宽度按纹理比例算（和绘制完全一致），否则居中/背景框会错位
            }
            if (w <= 0) w = lyricWidth(t);      // 平滑不可用才量原版宽度
            int sx;
            if (screenCenter) {
                sx = Math.round((screenWl - w) / 2f);
            }
            else if (center) {
                sx = Math.round(baseXs - w / 2f);
            }
            else {
                sx = baseXs;
            }
            int sy = baseYs + i * lh;

            if (bgOn) {
                event.graphics.fill(sx - 3, sy - 2, sx + w + 3, sy + fh + 2, bg);
            }
            // ★ 2026-11-16 平滑字体开关：开 = 缓存的 TrueType 纹理（每帧只 blit）
            if (smoothNow && drawSmoothLine(event, t, sx, sy, sc, fg, sungProgress, i,
                    cUnsung, cSung, smoothBase, w, glyphH)) {
                // 平滑路径已画完，跳过原版文字（★ 必须是 else if，
                // 否则两套字叠在一起，看着就是「位置变了/糊成一片」）
            }
            else if (sungProgress >= 0 && i == 0 && sungProgress < 1.0) {
                // ★ 平滑逐字（不用裁剪 —— 裁剪那个方案不稳定）：
                //   按浮点进度算「唱到第几个字」，
                //   已唱的整字用亮色、未唱的整字用暗色、
                //   而**边界那一个字用两个颜色的插值色** ——
                //   肉眼上就是"颜色在字里渐变"，比整字硬跳平滑得多。
                event.graphics.text(mc.font, HudText.of(t), sx, sy, cUnsung);
                int total = t.length();
                double exact = total * sungProgress;
                int whole = (int) Math.floor(exact);
                if (whole > total) whole = total;
                double frac = exact - whole;
                if (whole > 0) {
                    sungPart(t, whole);                 // 顺带把 ktvWholeSeq 填好
                    event.graphics.text(mc.font, this.ktvWholeSeq, sx, sy, cSung);
                }
                if (whole < total) {
                    // 边界字：未唱色 → 已唱色 按 frac 插值
                    int mix = lerpArgbPublic(cUnsung, cSung, frac);
                    boundaryChar(t, whole);             // 填 ktvEdgeSeq
                    int offX = sungPartWidth(t, whole);
                    event.graphics.text(mc.font, this.ktvEdgeSeq, sx + offX, sy, mix);
                }
            }
            else {
                event.graphics.text(mc.font, HudText.of(t), sx, sy, fg);
            }
        }
        pose.popMatrix();
    }

    /**
     * ★ 平滑字体绘制（2026-11-16）：返回 true = 已画完。
     *
     * <p>★ 只有两张纹理：整句「未唱色」和整句「已唱色」，已唱部分用 scissor
     * 裁到进度宽度 —— 不再为半句 substring 新建纹理（少一个失败点、少占缓存）。
     * 任何一步失败都返回 false，交给外层原版字，绝不半画。
     */
    private boolean drawSmoothLine(meteordevelopment.meteorclient.events.render.Render2DEvent event,
                                   String t, int sx, int sy, float sc, int fg,
                                   double sungProgress, int lineIndex,
                                   int cUnsung, int cSung,
                                   SmoothLyric.Text base,
                                   int targetW, int targetH) {
        boolean painted = false;
        try {
            if (base == null) return false;
            com.mojang.blaze3d.textures.GpuSampler smp = SmoothLyric.sampler();
            if (smp == null) return false;

            boolean ktv = sungProgress >= 0 && lineIndex == 0 && sungProgress < 1.0;
            if (!ktv) {
                blitSmooth(event.graphics, base, smp, sx, sy, targetW, targetH, sc);
                return true;
            }

            // ① 先画整句未唱色
            blitSmooth(event.graphics, base, smp, sx, sy, targetW, targetH, sc);
            painted = true;

            // ② 已唱部分：同一句的「已唱色」纹理，用 **UV 裁剪** 只采样左边进度部分。
            //   ★ 不用 scissor：scissor 高度若取了 sungTex 自己的 drawLogicalH，
            //   一旦它比 base 小就会把已唱层底部切掉（就是「逐字最下面被切」）。
            //   ★ 尺寸一律用 base 的，两层严格对齐。
            double prog = Math.max(0.0, Math.min(1.0, sungProgress));
            if (prog > 0) {
                SmoothLyric.Text sungTex = SmoothLyric.get(t, sc, cSung,
                    this.lyricLetterGap.get());
                if (sungTex != null) {
                    int drawW2 = base.drawLogicalW;
                    int drawH2 = base.drawLogicalH;
                    int cutPx = (int) Math.round(drawW2 * prog);
                    if (cutPx > 0) {
                        float u1 = Math.min(1f, (float) cutPx / Math.max(1, drawW2));
                        // 26.2 blit 的 float 顺序：u0, u1, v0, v1
                        event.graphics.blit(sungTex.view, smp, sx, sy,
                            sx + cutPx, sy + drawH2, 0f, u1, 0f, 1f);
                    }
                }
            }
            return true;
        }
        catch (Throwable e) {
            // ★ 双通道：文件 + stderr（PCL 不捕获 stdout，但 stderr 至少进日志）
            try {
                SmoothLyric.diag("drawSmoothLine 异常: " + e);
            }
            catch (Throwable ignored) {
            }
            System.err.println("[sanr 平滑歌词] drawSmoothLine 异常: " + e);
            // ★ 已经画过就返回 true —— 否则外层再画一遍原版字，两套叠加就是「糊+重影」
            return painted;
        }
    }

    /** 把一张平滑歌词纹理画到（已经 pose.scale 过的）GUI 坐标 */
    private void blitSmooth(net.minecraft.client.gui.GuiGraphicsExtractor g,
                            SmoothLyric.Text tx,
                            com.mojang.blaze3d.textures.GpuSampler smp,
                            int x, int y, int targetW, int targetH, float sc) {
        // ★★ 尺寸锚定原版：宽 = lyricWidth（原版像素字宽度），高 = lineHeight(9)。
        //   纹理按物理分辨率渲染，缩放到这个尺寸时比例≈1:1，不糊且大小完全一致。
        // ★ 高度锚定原版字形高（8 逻辑），宽度按纹理原始宽高比推算 ——
        //   强行用 lyricWidth 会把雅黑的字距压扁，字就「变窄/变形」。
        // ★ 预存值直接用，不再每帧算浮点比例
        int drawH = tx.drawLogicalH;
        int drawW = tx.drawLogicalW;
        // ★ 26.2：int 是「两个角」x0,y0,x1,y1；float 是 u0,u1,v0,v1
        g.blit(tx.view, smp, x, y, x + drawW, y + drawH, 0f, 1f, 0f, 1f);
    }

    // ---- 每帧渲染用的缓存（避免每帧 new / 重复拼接）----

    /** 歌词行列表复用（渲染每帧跑一次） */
    private final java.util.List<String> drawBuf = new java.util.ArrayList<>(4);

    /** 逐字高亮：已唱部分（整句前 N 字）的缓存 */
    private String ktvWholeSrc = null;
    private String ktvWholeText = null;
    private int ktvWholeLen = -1;

    /** 逐字高亮：边界字（第 N 字）的缓存 */
    private String ktvEdgeSrc = null;
    private String ktvEdgeText = null;
    private int ktvEdgeLen = -1;

    /** 已唱部分的像素宽（跟着 sungPart 一起缓存） */
    private int ktvWholeWidth = 0;

    /**
     * 已唱部分 / 边界字的 FormattedCharSequence 缓存。
     *
     * <p>★ 26.2 的 {@code text(Font, String, …)} 每次调用都要
     * {@code FormattedText.of} + {@code Language.getVisualOrder}（bidi 重排），
     * 而歌词一帧要画 3 次（整句 / 已唱 / 边界字）→ 每秒 180 次白造对象 + 重排。
     * 这两条字符串每帧都跟着逐字进度变，用 HudText 的 16 槽会被挤出，
     * 所以单独缓存「跟字符串同一时刻更新」的 seq。
     */
    private net.minecraft.util.FormattedCharSequence ktvWholeSeq = null;
    private net.minecraft.util.FormattedCharSequence ktvEdgeSeq = null;

    /** 整句歌词的像素宽（同一句宽度不变，缓存住省掉每帧遍历字符） */
    private String lyricWidthSrc = null;
    private int lyricWidthVal = 0;

    /** 原版音乐音量的设置项（缓存住，别每帧去 options 里翻） */
    private net.minecraft.client.OptionInstance<Double> musicVolumeOpt = null;

    /** HUD 文本缓存 */
    private String hudTitleKey = null;
    private String hudTitleCache = null;
    private String hudTitleMapKey = null;
    private String hudStateCache = null;
    private int hudStateKind = -1;
    private int hudStateIdx = -1;
    private int hudStateTotal = -1;

    /**
     * 已唱部分（整句的前 {@code whole} 个字）—— 缓存起来，别每帧 substring。
     *
     * <p>判定用「引用相同 + 长度相同」：同一句歌词在整句不变时是同一个 String 对象，
     * 引用比较比 equals 快得多，也不会出错。
     */
    private String sungPart(String t, int whole) {
        if (whole <= 0) {
            // ★ 这里必须把宽度缓存清零 —— 否则下一句刚开始唱（whole=0）时，
            //   sungPartWidth 会拿到【上一句】的宽度，边界字就画到错的位置，
            //   叠在别的字上面（用户截图里那个青色重影就是这么来的）。
            this.ktvWholeWidth = 0;
            this.ktvWholeSeq = null;
            return "";
        }
        if (this.ktvWholeSrc == t && this.ktvWholeLen == whole) return this.ktvWholeText;
        String s = t.substring(0, whole);
        this.ktvWholeSrc = t;
        this.ktvWholeText = s;
        this.ktvWholeLen = whole;
        this.ktvWholeWidth = mc.font.width(s);
        this.ktvWholeSeq = HudText.of(s);
        return s;
    }

    /** 已唱部分的像素宽（宽度也跟着缓存，省掉每帧遍历字符串） */
    private int sungPartWidth(String t, int whole) {
        if (whole <= 0) return 0;
        sungPart(t, whole);
        return this.ktvWholeWidth;
    }

    /** 整句歌词宽度缓存 */
    private int lyricWidth(String t) {
        if (this.lyricWidthSrc == t) return this.lyricWidthVal;
        int w = mc.font.width(t);
        this.lyricWidthSrc = t;
        this.lyricWidthVal = w;
        return w;
    }

    /** 边界字（第 {@code whole} 个字）—— 同样缓存 */
    private String boundaryChar(String t, int whole) {
        if (whole < 0 || whole >= t.length()) {
            this.ktvEdgeSeq = null;
            return "";
        }
        if (this.ktvEdgeSrc == t && this.ktvEdgeLen == whole) return this.ktvEdgeText;
        String s = t.substring(whole, whole + 1);
        this.ktvEdgeSrc = t;
        this.ktvEdgeText = s;
        this.ktvEdgeLen = whole;
        this.ktvEdgeSeq = HudText.of(s);
        return s;
    }

    /** 秒 → mm:ss */
    private static String fmtTime(double sec) {
        if (sec < 0 || Double.isNaN(sec)) sec = 0;
        int s = (int) sec;
        return String.format("%d:%02d", s / 60, s % 60);
    }

    public void play(int i) {
        stopPlayback();
        if (this.tracks.isEmpty()) {
            rescan();
            if (this.tracks.isEmpty()) {
                // ★ 区分「真没歌」和「全被禁用了」—— 后者去禁用列表放几首出来即可
                if (!this.found.isEmpty()) {
                    warning("§7[音乐] §8歌都被禁用了 —— 去「禁用的歌」里移除几首");
                }
                else {
                    warning("§7[音乐] §8歌单是空的 —— 把 ogg / mp3 / wav 放进 %s", musicDir());
                }
                return;
            }
        }
        this.index = Math.floorMod(i, this.tracks.size());
        final File f = this.tracks.get(this.index);
        this.current = f.getName();
        this.playing = true;
        this.paused = false;
        // ★★ 从这里开始挂起「播完」判定（详见 decoding 字段的注释）。
        //   必须在起解码线程【之前】置位 —— 解码要 1~3 秒，
        //   这期间 started==false，会被 isFinished() 误判成播完。
        this.decoding = true;
        this.lastPlayMs = System.currentTimeMillis();
        final int token = this.playToken;
        final float vol = currentVolume();
        this.lastAppliedVolume = vol;
        // 单曲模式交给 OpenAL 自己循环（静态缓冲下没有续流冲突）
        final boolean one = this.loop.get() == LoopMode.单曲;

        // ★ 用节流版：正常切歌只发一条，但万一将来又出现「每帧切歌」之类的
        //   失控，聊天栏不会被刷爆（500ms 窗口，同 chatThrottled 的语义）。
        chatThrottled("§7[音乐] §f%s §8(%d/%d)", displayName(f.getName()),
            this.index + 1, this.tracks.size());

        Thread t = new Thread(() -> {
            try {
                AudioLoader.PcmData pd = new AudioLoader.PcmData();
                // ★ 切歌后让旧解码线程立刻中止，别把整首歌白解完（~30MB 内存）
                pd.abort = () -> token != MusicPlayer.this.playToken;
                byte[] pcm = AudioLoader.decodeAll(f, pd);
                if (token != MusicPlayer.this.playToken) return;
                if (pcm == null || pcm.length == 0) {
                    warning("§7[音乐] §8解码结果为空：%s", f.getName());
                    MusicPlayer.this.playing = false;
                    return;
                }
                AudioFormat af = new AudioFormat(AudioFormat.Encoding.PCM_SIGNED,
                    pd.rate, 16, pd.channels, pd.channels * 2, pd.rate, pd.bigEndian);
                MusicPlayer.this.songDurationSec =
                    PcmPlayer.secondsOf(pcm.length, pd.rate, pd.channels);
                MusicPlayer.this.lyricClockSec = 0.0;
                MusicPlayer.this.lyricClockLastMs = 0;

                MusicPlayer.this.player.start(pcm, af, vol, one);
                // 歌词在解码线程里读 —— 别在渲染线程做文件 IO
                {
                    Lyrics lyr = Lyrics.load(f);
                    // 空歌词存 null，渲染端判 null 直接跳过（保持一致）
                    MusicPlayer.this.lyrics = (lyr != null && !lyr.isEmpty()) ? lyr : null;
                    if (MusicPlayer.this.lyrics == null && MusicPlayer.this.dbg.get()) {
                        System.out.println("[sanr 音乐] 没找到歌词：" + f.getName()
                            + " → 需要同名 .lrc 或 .txt");
                    }
                }
                // 注意：Meteor 的聊天消息要在渲染线程发，跨线程会被丢弃
                final String msg = String.format(
                    // ★ 消息里不能有【裸的 %】！Meteor 的 Module.info() -> ChatUtils.sendMsg()
                    //   内部会对消息再做一次 String.format —— 这条消息就是它的「格式串」。
                    //   写成「最终增益 40%」会抛 UnknownFormatConversionException。
                    //   所以改用「百分之 40」，彻底避开 %。
                    "§8[音乐] §f已就绪：%.1f MB PCM，%d Hz，%d 声道，%.1f 秒，最终增益 百分之 %.0f",
                    pcm.length / 1048576.0, pd.rate, pd.channels,
                    PcmPlayer.secondsOf(pcm.length, pd.rate, pd.channels), vol * 100);
                // ★ 需要同时满足「聊天栏提示」和「显示已就绪消息」（用户要求
                //   只隐藏这条长的，歌名/播放进度照旧）
                if (this.chatFeedback.get() && this.showReadyMsg.get()) {
                    try {
                        mc.execute(() -> info(msg));
                    }
                    catch (Throwable ignored) {
                    }
                }
            }
            catch (Throwable ex) {
                if (token == MusicPlayer.this.playToken) {
                    warning("§7[音乐] §c解码失败 %s：%s", f.getName(), String.valueOf(ex));
                    MusicPlayer.this.playing = false;
                }
                // else: 旧请求被切歌中止，静默（预期行为，不是错误）
            }
            finally {
                // ★ 解除「解码中」挂起。必须判 token：
                //   如果这期间已经切到新一代，新线程自己会置 decoding=true，
                //   我无条件清零就把它的安全闸拆了（→ 又是每帧切歌）。
                //   finally 覆盖所有出口（含 catch 里的 return）。
                if (token == MusicPlayer.this.playToken) {
                    MusicPlayer.this.decoding = false;
                }
            }
        }, "sanr-music-decode");
        t.setDaemon(true);
        t.start();
    }

    /**
     * 最终增益 = 模块音量 × MC 主音量（× MC 音乐分类音量，可选）。
     *
     * <p><b>默认只乘主音量</b>。曾经默认也乘「音乐」分类音量，结果踩了大坑：
     * 玩家觉得原声吵、把游戏设置里的「音乐」滑块拉到 15%，
     * 本模块就被一起压到 4% —— 表现为「完全没声音」，查了很久。
     */
    private float currentVolume() {
        // ★ 旧配置文件可能存着 0 或 100（改范围之前设的），这里钳制到新范围
        double vRaw = this.volume.get();
        double vClamped = Math.max(0.1, Math.min(80.0, vRaw));
        float mine = (float) (vClamped / 100.0);
        try {
            float f = mine * mc.options.getFinalSoundSourceVolume(SoundSource.MASTER);
            if (this.followMcMusic.get()) {
                f *= mc.options.getSoundSourceVolume(SoundSource.MUSIC);
            }
            return Math.max(0f, Math.min(1f, f));
        }
        catch (Throwable t) {
            return Math.max(0f, Math.min(1f, mine));
        }
    }

    private static String stripExt(String n) {
        int i = n.lastIndexOf('.');
        return i > 0 ? n.substring(0, i) : n;
    }

    // ---------------------------------------------------------------- 每刻

    /**
     * 每帧维护：通道释放 → 进度显示 → 音量/静音 → <b>播完自动切歌</b>。
     *
     * <p><b>★ 由全局路由 {@code LyricsGlobal} 每帧调用，不再是模块的 @EventHandler。</b>
     *
     * <p>为什么必须挪出来：Meteor 的模块只有在【激活状态】下才会注册它的事件处理器。
     * 模块一关，下面整段代码就从来不执行 —— 用户看到的现象是：
     * <ul>
     *   <li>歌放完了<b>不自动切下一首</b>，一直停在最后一秒（列表循环形同虚设）</li>
     *   <li>因为没人把 {@code playing} 置回 false，歌词时钟还在走、还会取模回绕，
     *       于是出现「<b>有词没声</b>」—— 歌词从头又滚一遍，声音早就没了</li>
     *   <li>「关闭原版音乐」也不生效（applyVanillaMute 在这段里）</li>
     * </ul>
     *
     * <p>歌词当初就是踩了同一个坑才加的全局路由。教训：<b>必须常驻的功能，
     * 注册全局监听，不要塞在模块里。</b>（这是本项目第三次栽在同一件事上。）
     */
    /**
     * 立即把「当前曲目 + 位置」写进持久化设置。
     *
     * <p>定期保存（每 5 秒）只是兜底；停用模块 / 暂停这类
     * <b>「用户主动中断」</b>的时刻要精确保存，否则恢复时会退回 5 秒前的点。
     */
    private void saveProgressNow() {
        try {
            String cur = this.current;
            if (cur == null || cur.equals("-")) return;
            double pos = this.player.positionSeconds();
            if (pos <= 0.5) return;                  // 还没真正开始播，不值得记
            this.lastTrack.set(cur);
            this.lastPosSec.set((int) pos);
        }
        catch (Throwable t) {
            System.out.println("[sanr 音乐] 保存进度异常: " + t);
        }
    }

    public void tickGlobal() {
        // ★ 通道释放必须在每帧都做 —— 它原来是跟着模块的 onRender2D 跑的，
        //   模块一关就没人释放通道了，会一路泄漏到「无法创建新的音频通道」。
        this.player.drainPendingRelease();

        // ---- 水下音效：由全局路由每 50ms 驱动（20Hz）----
        // ★ 不能用模块的 @EventHandler(TickEvent.Post)：单人游戏打开界面时
        //   runTick() 提前 return，那个事件根本不触发 → 水下状态会冻结；
        //   而且模块关闭时也不该让「闷」的状态卡在通道里。
        long fxNow = System.currentTimeMillis();
        if (fxNow - this.lastUnderwaterMs >= 50L) {
            this.lastUnderwaterMs = fxNow;
            this.updateUnderwaterFx();
        }

        // ---- 消费「待恢复的定位」----
        //   解码是异步的，play() 之后要等真正开播（有通道）才能 seek。
        if (this.pendingSeekSec >= 0 && this.playing && !this.decoding
            && this.player.hasHandle()) {
            int target = this.pendingSeekSec;
            this.pendingSeekSec = -1;
            try {
                long bytes = (long) target * this.player.bytesPerSecondPublic();
                if (this.player.seekTo(bytes)) {
                    System.out.println("[sanr 音乐] 已恢复播放进度到 " + fmtTime(target));
                }
            }
            catch (Throwable t) {
                System.out.println("[sanr 音乐] 恢复定位失败: " + t);
            }
        }

        // ---- 定期保存播放进度（每 5 秒一次）----
        //   不依赖「游戏退出时」的钩子（客户端没有可靠的回调），
        //   定时存最稳 —— 即使崩溃/强退也最多丢 5 秒。
        if (this.playing && !this.paused
            && this.current != null && !this.current.equals("-")
            && this.player.positionSeconds() > 1.0) {
            long now = System.currentTimeMillis();
            if (now - this.lastProgressSaveMs > 5000L) {
                this.lastProgressSaveMs = now;
                this.lastTrack.set(this.current);
                this.lastPosSec.set((int) this.player.positionSeconds());
            }
        }

        // ★ 刷新「播放进度」显示（每 50ms 一次）
        try {
            // 50ms = 每个游戏刻刷新一次（MC 是 20 tick/秒）
            if (System.currentTimeMillis() - PROGRESS_LAST > 50L) {
                PROGRESS_LAST = System.currentTimeMillis();
                double dur = this.songDurationSec;
                double pos = this.lyricClockSec;
                if (dur > 1.0) {
                    if (!this.playing) {
                        PROGRESS_STR = fmtTime(pos) + " / " + fmtTime(dur) + "  已停止";
                    }
                    else {
                        double r = pos / dur;
                        if (r < 0) r = 0;
                        if (r > 1) r = 1;
                        int N = 24;
                        int filled = (int) Math.floor(N * r);
                        StringBuilder bar = new StringBuilder();
                        for (int i = 0; i < N; i++) {
                            bar.append(i < filled ? '\u2588' : '\u2591');
                        }
                        PROGRESS_STR = String.format(
                            java.util.Locale.ROOT, "%s / %s  %s %.1f%%",
                            fmtTime(pos), fmtTime(dur), bar.toString(), r * 100.0);
                    }
                }
                else {
                    PROGRESS_STR = "未播放";
                }
            }
        }
        catch (Throwable ignored) {
        }


        applyVanillaMute();
        float v = currentVolume();
        if (this.playing && Math.abs(v - this.lastAppliedVolume) > 0.002f) {
            this.lastAppliedVolume = v;
            this.player.setVolume(v);
        }

        // ---- 切歌空窗消费：到点执行真正切歌（必须在 !playing 早退之前）----
        if (this.nextPlayAtMs > 0 && System.currentTimeMillis() >= this.nextPlayAtMs) {
            afterGap();
            return;
        }

        if (!this.playing) return;

        // ★★ 自动切歌的两道安全闸，少一道就会「每帧切一首」。
        //   第一道：解码期间不许判「播完」——
        //     这时 player.start() 还没调用，started==false，
        //     isFinished() 会一路返回 true。没有这道闸就是每帧 next()
        //     → 每帧一个解码线程 → 日志刷屏 + 内存暴涨（已实测踩过一次）。
        if (this.decoding) return;
        //   第二道（兜底）：刚开播不到 1.5 秒，物理上不可能真的播完。
        //     防的是任何还没被识别出来的「started 暂时为 false」窗口。
        if (System.currentTimeMillis() - this.lastPlayMs < 1500L) return;

        // ★ 暂停重申【不能放这里】。
        //   TickEvent.Post 由 Minecraft.runTick() 抛出，而单人游戏打开界面时
        //   游戏处于暂停、runTick() 会提前 return —— 事件根本不触发。
        //   所以之前放在 onTick 的重申从来没执行过（探针日志一行都没有）。
        //   现在挪到 onRender2D（渲染事件每帧都跑）。见下面。
        if (this.paused) return;

        // ★ 看门狗：恢复了但 3 秒都没建起通道 → 判定卡死，兜底重播，
        //   保证「点继续播放一定有声音」，而不是静默无声。
        // ★ 只【报告】不自动重播。
        //   之前那版会自动 play() 从头重播 —— 那会悄悄丢掉用户的播放进度，
        //   和「确保播放进度从暂停位置恢复」的需求直接冲突，是拿掩盖问题换"看起来能用"。
        //   根因（渲染线程跨线程调 alDeleteBuffers）已经修掉，
        //   如果这里还有输出，说明另有原因，需要报告出来而不是自动抹掉。
        // ★ audibleWarned 之前【只写不读】—— 注释写着「避免刷屏」，
        //   实际每帧都在 warning()，真出问题时能把聊天栏刷爆。
        //   现在真正用作抑制标志：一首歌只报一次，切歌时复位。
        if (!this.audibleWarned && this.player.notAudible(1500L)) {
            warning("§8[音乐] §c检测到无声音（通道=%s），"
                + "请把这个提示连同日志发给作者", this.player.hasHandle() ? "有" : "无");
            this.audibleWarned = true;
        }

        if (!this.player.isFinished()) return;

        // ★★ 区分「真的播完」与「被外部中断」（2026-10-13 新增）
        //
        // 现象：退出存档再进入，音乐会跳到下一首。
        //
        // 根因：MC 在切换世界（以及重载资源）时会调用 SoundEngine 的
        //   stopAll()/pauseAllExcept()，把底下所有 OpenAL 通道停掉 ——
        //   而我们的通道正是从 SoundEngine.channelAccess 借来的。
        //   通道被停 -> ChannelHandle.isStopped() 返回 true ->
        //   PcmPlayer.isFinished() 判成「播完」-> 这里就 next() 了。
        //
        // 判据：自然播完时播放进度必然接近总时长；
        //   被外部中断时进度会明显停在半路。用这个差异把两者分开。
        //
        // 行为：判定为「中断」时【不切歌】，从断点恢复当前这首。
        //   （playFrom 可以从任意字节偏移重建缓冲 —— 通道没了不等于只能从头放。
        //     用 pendingSeekSec 登记断点，解码开播后由 tickGlobal 定位，
        //     和 onActivate 恢复进度是同一条已验证的路。）
        if (this.songDurationSec > 1.0
            && this.lyricClockSec < this.songDurationSec - NEAR_END_TOLERANCE_SEC) {

            long nowMs = System.currentTimeMillis();
            // 防抖：3 秒内只恢复一次，避免通道反复被停时无限重播
            if (nowMs - this.lastInterruptRecoverMs > 3000L) {
                this.lastInterruptRecoverMs = nowMs;
                int resumeSec = (int) this.lyricClockSec;
                System.out.println("[sanr 音乐] 检测到播放被外部中断（进度 "
                    + String.format(java.util.Locale.ROOT, "%.0f", this.lyricClockSec)
                    + "s / "
                    + String.format(java.util.Locale.ROOT, "%.0f", this.songDurationSec)
                    + "s），从断点恢复: " + this.current);
                play(this.index);
                // 解码是异步的，这里只登记目标位置；
                // 等真正开播后由 tickGlobal 执行定位（同 onActivate 的恢复）。
                this.pendingSeekSec = resumeSec;
            }
            return;
        }

        this.playing = false;
        this.paused = false;
        // ★ 切歌空窗：播完不立刻切，等 gapSeconds 秒（到点由 tickGlobal 的
        //   「空窗消费」执行真正切歌 —— 那段代码在 playing=false 时也会跑）。
        double gap = this.gapSeconds.get();
        if (gap > 0) {
            this.nextPlayAtMs = System.currentTimeMillis() + (long) (gap * 1000.0);
            return;
        }
        afterGap();
    }

    /** 空窗结束后真正执行的切换逻辑（gap=0 时播完直接调用） */
    private void afterGap() {
        this.nextPlayAtMs = -1L;
        LoopMode m = this.loop.get();
        if (m == LoopMode.关闭) {
            if (this.chatFeedback.get()) info("§7[音乐] §8播放完毕");
            this.current = "-";
            return;
        }
        if (m == LoopMode.单曲) {
            play(this.index);
            return;
        }
        next();
    }

    // ---------------------------------------------------------------- HUD

    /**
     * 模块自己的渲染事件 —— <b>现在只负责画顶部那行状态 HUD</b>。
     *
     * <p>歌词、通道释放、每帧维护全都搬到 {@link #tickGlobal()}（由全局路由调用）。
     *
     * <p>顺带修掉一个老问题：以前模块的 onRender2D 会 {@code drawLyrics()} 一次，
     * 全局路由 {@code LyricsGlobal} 又画一次 —— <b>模块处于激活状态时歌词会被叠画两遍</b>
     * （半透明文字叠两次会明显更粗更暗）。两个入口只能留一个，留全局的。
     */
    /** 拆分映射关键词；设置没变就复用，避免每次 split */
    private String[] nameKeys() {
        String src = this.nameMap.get();
        if (src == null) src = "";
        if (!src.equals(this.nameMapSrc)) {
            this.nameMapSrc = src;
            this.nameMapKeys = src.split("[.\\n,，;；]");
        }
        return this.nameMapKeys;
    }

    /** 显示名：文件名包含映射词就只显示那个词，否则原文件名去扩展名 */
    private String displayName(String fileName) {
        String raw = stripExt(fileName);
        if (raw.isEmpty() || raw.equals("-")) return raw;
        for (String k : nameKeys()) {
            String key = k.trim();
            if (!key.isEmpty() && raw.contains(key)) return key;
        }
        return raw;
    }

    /** 歌名截断：按码点计数，超出补 ...；limit <= 0 表示不限制 */
    private static String limitName(String raw, int limit) {
        if (limit <= 0) return raw;
        int n = raw.codePointCount(0, raw.length());
        if (n <= limit) return raw;
        return raw.substring(0, raw.offsetByCodePoints(0, limit)) + "...";
    }

    /**
     * 水下音效：由 {@link #tickGlobal()} 每 50ms 调用一次。
     *
     * <p>★ 走全局路由而不是模块的 @EventHandler —— 后者在打开界面 /
     *   模块关闭时收不到事件，会让「闷」的状态冻结在通道上。
     *   本类由 {@code LyricsGlobal} 每帧驱动，不依赖模块激活状态。
     *
     * <p>设置改动会在 50ms 内生效，参数每轮一起下发（3 次 Setting.get / 20Hz，
     * 开销可忽略），不需要给设置挂 onChanged。
     */
    private void updateUnderwaterFx() {
        boolean on = this.underwaterFx.get();
        boolean uw = on && mc.player != null && mc.player.isUnderWater();
        this.player.setUnderwater(uw);
        this.player.setFxConfig(this.underwaterMuffle.get(),
            this.underwaterGain.get(), this.underwaterFadeMs.get());
        this.player.tickUnderwaterFx();
    }

    /** 屏幕状态显示：常驻一行「歌名 + 状态 + 进度」，带缓存 + HUD 拖动 */
    @EventHandler
    private void onRender2DStatus(Render2DEvent event) {
        if (!this.hudFeedback.get()) return;
        // 和帧数显示一致：打开背包/聊天/设置等任何界面时不画这一行
        if (this.hudHideInScreens.get() && mc.gui != null && mc.gui.screen() != null) return;
        if (mc.font == null) return;

        // Render2DEvent 一帧投两次（preGui / postGui），按帧令牌去重避免叠画
        long stamp = 0L;
        try { stamp = mc.getFrameTimeNs(); } catch (Throwable ignored) {}
        if (stamp != 0L) {
            if (stamp == this.lastHudStatusFrame) return;
            this.lastHudStatusFrame = stamp;
        }

        // ★ 缓存：进度只精确到秒，所以一秒最多重建一次。
        //   不缓存的话每帧要 3 次 String.format + 拼接 + font.width，纯浪费。
        double sc = this.hudFeedbackScale.get();
        int limit = this.hudNameLimit.get();
        String map = this.nameMap.get();
        String cur = (this.current == null) ? "-" : this.current;
        if (!cur.equals(this.hudNameKey) || limit != this.hudLimitKey
            || this.hudMapKey == null || !this.hudMapKey.equals(map)) {
            this.hudNameKey = cur;
            this.hudLimitKey = limit;
            this.hudMapKey = map;
            String raw = cur.equals("-") ? "未播放" : displayName(cur);
            this.hudName = limitName(raw, limit);
            // ★ 换歌 / 改字数上限都要强制重建整行：重建条件里没有「歌名」这一项，
            //   暂停切歌、两首时长相同且都从 0 开始时，会一直显示上一首的歌名。
            this.hudSecKey = -1;
        }

        double dur = this.songDurationSec;
        double pos = this.lyricClockSec;
        int pi = (int) pos;
        int di = (int) dur;
        int flags = (this.paused ? 1 : 0) | (this.playing ? 2 : 0);
        int sk = (int) (sc * 100.0);

        if (pi != this.hudSecKey || di != this.hudDurKey
            || flags != this.hudFlagsKey || sk != this.hudScaleKey
            || this.hudText.isEmpty()) {
            this.hudSecKey = pi;
            this.hudDurKey = di;
            this.hudFlagsKey = flags;
            this.hudScaleKey = sk;

            String state = this.paused ? "已暂停"
                : (this.playing ? "播放中" : "已停止");
            String prog;
            if (dur > 1.0) {
                double left = dur - pos;
                if (left < 0) left = 0;
                prog = fmtTime(pos) + "/" + fmtTime(dur) + " 剩" + fmtTime(left);
            }
            else {
                prog = "0:00 / 0:00";
            }
            // 不用 ♪ / ▶ / ⏸ / ⏹：MC 默认字体对这些符号支持不全，容易显示成方框
            this.hudText = this.hudName + " " + state + " " + prog;
            this.hudW = (int) Math.round(mc.font.width(this.hudText) * sc);
            this.hudH = (int) Math.round(mc.font.lineHeight * sc);
        }

        int x = this.hudFeedbackX.get();
        int y = this.hudFeedbackY.get();
        int argb = this.hudFeedbackColor.get().getPacked();

        // 登记到 HUD 编辑器：开着「HUD 编辑」时能直接拖动这一行
        HudDrag.tick(this.hudFeedbackX, x, y, this.hudW, this.hudH,
            this.hudFeedbackX, this.hudFeedbackY);
        x = this.hudFeedbackX.get();
        y = this.hudFeedbackY.get();

        if (sc == 1.0) {
            event.graphics.text(mc.font, HudText.of(this.hudText), x, y, argb);
        }
        else {
            var pose = event.graphics.pose();
            pose.pushMatrix();
            pose.translate((float) x, (float) y);
            pose.scale((float) sc, (float) sc);
            event.graphics.text(mc.font, HudText.of(this.hudText), 0, 0, argb);
            pose.popMatrix();
        }
    }

    @EventHandler
    private void onRender2D(Render2DEvent event) {
        if (!this.showHud.get()) return;
        if (mc.player == null) return;
        if (!this.playing && this.current.equals("-")) return;

        int x = 4;
        int y = 4;
        // ★ 歌名/映射没变就不重新拼字符串（每帧省一次拼接 + 一个临时对象）
        String mapNow = this.nameMap.get();
        if (this.hudTitleKey == null || !this.hudTitleKey.equals(this.current)
            || this.hudTitleMapKey == null || !this.hudTitleMapKey.equals(mapNow)) {
            this.hudTitleKey = this.current;
            this.hudTitleMapKey = mapNow;
            this.hudTitleCache = displayName(this.current);   // 不用 ♪：MC 默认字体可能显示成方框
        }
        event.graphics.text(mc.font, HudText.of(this.hudTitleCache), x, y, 0xFFFFFF);

        String state;
        int color;
        if (this.paused) {
            state = "已暂停";
            color = 0xFFAA00;
        }
        else if (this.playing) {
            state = "播放中";
            color = 0x55FF55;
        }
        else {
            state = "已停止";
            color = 0xFFAA00;
        }
        // ★ 同理：状态/序号没变就复用上次拼好的字符串
        int idxNum = (this.index >= 0 ? this.index + 1 : 0);
        int totalNum = this.tracks.size();
        int kind = this.paused ? 1 : (this.playing ? 2 : 3);
        if (kind != this.hudStateKind || idxNum != this.hudStateIdx
            || totalNum != this.hudStateTotal) {
            this.hudStateKind = kind;
            this.hudStateIdx = idxNum;
            this.hudStateTotal = totalNum;
            this.hudStateCache = state + "  " + idxNum + "/" + totalNum;
        }
        event.graphics.text(mc.font, HudText.of(this.hudStateCache), x, y + 11, color);
    }

    // ---------------------------------------------------------------- 删除

    private File currentlyPlayingFile() {
        if (this.index < 0 || this.index >= this.tracks.size()) return null;
        return this.tracks.get(this.index);
    }

    private File pendingDelete = null;
    private long pendingDeleteUntil = 0;

    private void confirmDelete() {
        File target = this.currentlyPlayingFile();
        if (target == null) {
            warning("§7[音乐] §8没有正在播放的歌曲 —— 先点「播放/暂停」");
            this.pendingDelete = null;
            return;
        }
        long now = System.currentTimeMillis();
        if (this.pendingDelete != null
            && this.pendingDelete.equals(target)
            && now < this.pendingDeleteUntil) {
            this.pendingDelete = null;
            doDelete(target);
            return;
        }
        this.pendingDelete = target;
        this.pendingDeleteUntil = now + 5000L;
        warning("§7[音乐] §c真的要删掉这个文件吗？§f %s", target.getName());
        warning("§7[音乐] §c5 秒内再点一次「删除当前这首文件」才会执行，文件不可恢复。");
    }

    private void doDelete(File f) {
        File base = musicDir().getAbsoluteFile();
        File abs = f.getAbsoluteFile();
        String b = base.getPath().replace('\\', '/');
        String p = abs.getPath().replace('\\', '/');
        if (!p.startsWith(b + "/")) {
            error("§7[音乐] §c拒绝删除：不在音乐文件夹内 -> %s", abs.getPath());
            return;
        }
        String n = abs.getName().toLowerCase(Locale.ROOT);
        if (!(n.endsWith(".ogg") || n.endsWith(".mp3") || n.endsWith(".wav") || n.endsWith(".flac"))) {
            error("§7[音乐] §c拒绝删除：不是音频文件 -> %s", abs.getName());
            return;
        }
        if (!this.found.containsValue(abs)) {
            error("§7[音乐] §c拒绝删除：不在扫描结果里 -> %s", abs.getName());
            return;
        }

        String title = abs.getName();
        stopPlayback();
        boolean ok;
        try {
            ok = abs.delete();
        }
        catch (Throwable t) {
            ok = false;
        }
        if (!ok) {
            error("§7[音乐] §c删除失败（文件可能正被占用或没有权限）：%s", title);
            return;
        }
        if (this.chatFeedback.get()) info("§7[音乐] §f已删除 §e%s", title);
        this.index = -1;
        this.current = "-";
        rescan();
        if (this.autoPlay.get() && !this.tracks.isEmpty()) play(0);
    }
}
