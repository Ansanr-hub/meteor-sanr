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
import net.minecraft.sounds.SoundSource;

import javax.sound.sampled.AudioFormat;
import java.io.File;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Locale;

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

    /** 暂停重申的计数器 */
    private float lastAppliedVolume = -1f;

    // ---------------------------------------------------------------- 设置

    public final SettingGroup sgMain = this.settings.getDefaultGroup();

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

    public final Setting<Integer> volume = new IntSetting.Builder()
        .name("音量")
        .description("0-100。实际增益 = 本项 × Minecraft 主音量。")
        .defaultValue(50)
        .min(0)
        .max(100)
        .sliderRange(0, 100)
        .onChanged(v -> player.setVolume(currentVolume()))
        .build();

    public final Setting<LoopMode> loop = new EnumSetting.Builder<LoopMode>()
        .name("循环模式")
        .defaultValue(LoopMode.列表)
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
    // ---- 屏幕上的总进度条（图形） ----

    /** 显示进度条 */
    public final Setting<Boolean> barOn = new BoolSetting.Builder()
        .name("显示进度条")
        .description("在屏幕上画一根这首歌的总进度条（像播放器底部那根）。")
        .defaultValue(true)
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
        .description("进度条有多长（横向）。")
        .defaultValue(200)
        .min(10).max(2000)
        .sliderRange(20, 480)
        .visible(this.barOn::get)
        .build();

    public final Setting<Integer> barH = new IntSetting.Builder()
        .name("进度条粗细")
        .description("进度条有多粗（纵向）。")
        .defaultValue(4)
        .min(1).max(40)
        .sliderRange(1, 20)
        .visible(this.barOn::get)
        .build();

    public final Setting<SettingColor> barTrack = new ColorSetting.Builder()
        .name("进度条底色")
        .description("还没播到的那段（底槽）的颜色。")
        .defaultValue(new SettingColor(255, 255, 255, 60))
        .visible(this.barOn::get)
        .build();

    public final Setting<SettingColor> barFill = new ColorSetting.Builder()
        .name("进度条已播色")
        .description("已经播过的那段颜色。")
        .defaultValue(new SettingColor(120, 230, 255, 230))
        .visible(this.barOn::get)
        .build();

    /** 播放进度 —— 只读显示（像进度条：「1:23 / 3:02 ████████░░░░ 45%」） */
    public final Setting<String> progressText = new StringSetting.Builder()
        .name("播放进度")
        .description("只读显示 —— 当前播放到哪儿/总时长 + 进度条。\n"
            + "（这就是个显示用的，别手动改它，过一会儿会被自动刷新）")
        .defaultValue("未播放")
        .build();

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
        this.sgMain.add((Setting)this.chatFeedback);
        this.sgMain.add((Setting)this.volume);
        this.sgMain.add((Setting)this.loop);
        this.sgMain.add((Setting)this.shuffle);
        this.sgMain.add((Setting)this.autoPlay);
        this.sgMain.add((Setting)this.followMcMusic);
        this.sgMain.add((Setting)this.resumeLast);
        this.sgMain.add((Setting)this.lastTrack);
        this.sgMain.add((Setting)this.lastPosSec);
        this.sgMain.add((Setting)this.muteVanilla);
        this.sgMain.add((Setting)this.customList);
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
        this.sgMain.add((Setting)this.lyricBgOn);
        this.sgMain.add((Setting)this.holdLastLine);
        this.sgMain.add((Setting)this.progressText);
        this.sgMain.add((Setting)this.barOn);
        this.sgMain.add((Setting)this.barX);
        this.sgMain.add((Setting)this.barY);
        this.sgMain.add((Setting)this.barW);
        this.sgMain.add((Setting)this.barH);
        this.sgMain.add((Setting)this.barTrack);
        this.sgMain.add((Setting)this.barFill);
        this.sgMain.add((Setting)this.ktv);
        this.sgMain.add((Setting)this.ktvSung);
        this.sgMain.add((Setting)this.ktvUnsung);
        this.sgMain.add((Setting)this.lyricBg);
        this.sgMain.add((Setting)this.lyricFg);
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
            net.minecraft.client.OptionInstance<Double> opt =
                mc.options.getSoundSourceOptionInstance(net.minecraft.sounds.SoundSource.MUSIC);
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
        if (want != null && !want.isEmpty()) {
            for (String k : want) {
                File f = this.found.get(k);
                if (f != null && f.isFile()) keep.add(f);
            }
        }
        else {
            keep.addAll(this.found.values());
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
        int added = 0;
        for (String k : this.found.keySet()) {
            if (!next.contains(k)) {
                next.add(k);
                added++;
            }
        }
        if (added > 0 || next.isEmpty()) this.customList.set(next);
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
            info("§7[音乐] §f扫描到 §e%d§f 首，列表 §e%d§f 首，新增 §e%d§f",
                this.found.size(), this.tracks.size(), added);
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
            if (n.endsWith(".ogg") || n.endsWith(".mp3") || n.endsWith(".wav")) {
                this.found.put(relOf(f), f);
            }
        }
    }

    public void doRescan() {
        rescan();
        info("§7[音乐] §f歌单已刷新：扫描到 §e%d§f 首，列表 §e%d§f 首",
            this.found.size(), this.customList.get().size());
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
        if (!this.chatFeedback.get()) return;
        long now = System.nanoTime();
        if (now - this.lastChatNanos < 500_000_000L) return;   // 500ms
        this.lastChatNanos = now;
        info(fmt, args);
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
            int bw0 = Math.max(2, this.barW.get());
            int bh0 = Math.max(1, this.barH.get());
            int track = argbOf(this.barTrack.get());
            int fillC = argbOf(this.barFill.get());
            // 底槽
            if (((track >>> 24) & 0xFF) > 0) {
                event.graphics.fill(bx0, by0, bx0 + bw0, by0 + bh0, track);
            }
            // 已播部分
            int doneW = (int) Math.round(bw0 * br);
            if (doneW > 0 && ((fillC >>> 24) & 0xFF) > 0) {
                event.graphics.fill(bx0, by0, bx0 + doneW, by0 + bh0, fillC);
            }
        }
        catch (Throwable ignored) {
        }
    }

    private void drawLyrics(Render2DEvent event) {
        // ★ 防御：先清掉可能残留的裁剪（上一帧若异常中断会留下，
        //   残留的裁剪会把后面所有绘制都裁掉 → 界面"空了"）
        try {
            event.graphics.disableScissor();
        }
        catch (Throwable ignored) {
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
        java.util.List<String> draw = new java.util.ArrayList<>();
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
                    double t = (kpos - st) / (en - st);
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
        final int baseX = this.lyricX.get();
        final int baseY = this.lyricY.get();
        final boolean center = this.lyricCenter.get();
        final boolean screenCenter = this.lyricCenteredOnScreen.get();
        final int fh = mc.font.lineHeight;
        final int lh = fh + 2;
        final float screenW = event.screenWidth;

        var pose = event.graphics.pose();
        pose.pushMatrix();
        pose.scale(sc, sc);
        for (int i = 0; i < draw.size(); i++) {
            String t = draw.get(i);
            int w = mc.font.width(t);
            int sx;
            if (screenCenter) {
                sx = Math.round((screenW / sc - w) / 2f);
            }
            else if (center) {
                sx = Math.round(baseX / sc - w / 2f);
            }
            else {
                sx = Math.round(baseX / sc);
            }
            int sy = Math.round(baseY / sc) + i * lh;

            if (this.lyricBgOn.get() && ((bg >>> 24) & 0xFF) > 0) {
                event.graphics.fill(sx - 3, sy - 2, sx + w + 3, sy + fh + 2, bg);
            }
            if (sungProgress >= 0 && i == 0 && sungProgress < 1.0) {
                // ★ 平滑逐字（不用裁剪 —— 裁剪那个方案不稳定）：
                //   按浮点进度算「唱到第几个字」，
                //   已唱的整字用亮色、未唱的整字用暗色、
                //   而**边界那一个字用两个颜色的插值色** ——
                //   肉眼上就是"颜色在字里渐变"，比整字硬跳平滑得多。
                event.graphics.text(mc.font, t, sx, sy, cUnsung);
                int total = t.length();
                double exact = total * sungProgress;
                int whole = (int) Math.floor(exact);
                if (whole > total) whole = total;
                double frac = exact - whole;
                if (whole > 0) {
                    event.graphics.text(mc.font, t.substring(0, whole), sx, sy, cSung);
                }
                if (whole < total) {
                    // 边界字：未唱色 → 已唱色 按 frac 插值
                    int mix = lerpArgbPublic(cUnsung, cSung, frac);
                    String bc = t.substring(whole, whole + 1);
                    int offX = mc.font.width(t.substring(0, whole));
                    event.graphics.text(mc.font, bc, sx + offX, sy, mix);
                }
            }
            else {
                event.graphics.text(mc.font, t, sx, sy, fg);
            }
        }
        pose.popMatrix();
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
                warning("§7[音乐] §8歌单是空的 —— 把 ogg / mp3 / wav 放进 %s", musicDir());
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
        chatThrottled("§7[音乐] §f%s §8(%d/%d)", stripExt(f.getName()),
            this.index + 1, this.tracks.size());

        Thread t = new Thread(() -> {
            try {
                AudioLoader.PcmData pd = new AudioLoader.PcmData();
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
                try {
                    mc.execute(() -> info(msg));
                }
                catch (Throwable ignored) {
                }
            }
            catch (Throwable ex) {
                if (token == MusicPlayer.this.playToken) {
                    warning("§7[音乐] §c解码失败 %s：%s", f.getName(), String.valueOf(ex));
                    MusicPlayer.this.playing = false;
                }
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
        float mine = this.volume.get() / 100f;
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
                        this.progressText.set(fmtTime(pos) + " / " + fmtTime(dur) + "  已停止");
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
                        this.progressText.set(String.format(
                            java.util.Locale.ROOT, "%s / %s  %s %.1f%%",
                            fmtTime(pos), fmtTime(dur), bar.toString(), r * 100.0));
                    }
                }
                else {
                    this.progressText.set("未播放");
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
        // 行为：判定为「中断」时【不切歌】，重播当前这首
        //   —— 保住「歌不变」，代价是从头开始（不做 seek 恢复，
        //   因为通道已经没了，重新建通道本来就是从头放）。
        if (this.songDurationSec > 1.0
            && this.lyricClockSec < this.songDurationSec - NEAR_END_TOLERANCE_SEC) {

            long nowMs = System.currentTimeMillis();
            // 防抖：3 秒内只恢复一次，避免通道反复被停时无限重播
            if (nowMs - this.lastInterruptRecoverMs > 3000L) {
                this.lastInterruptRecoverMs = nowMs;
                System.out.println("[sanr 音乐] 检测到播放被外部中断（进度 "
                    + String.format(java.util.Locale.ROOT, "%.0f", this.lyricClockSec)
                    + "s / "
                    + String.format(java.util.Locale.ROOT, "%.0f", this.songDurationSec)
                    + "s），重播当前曲目而不切歌: " + this.current);
                play(this.index);
            }
            return;
        }

        this.playing = false;
        this.paused = false;
        LoopMode m = this.loop.get();
        if (m == LoopMode.关闭) {
            info("§7[音乐] §8播放完毕");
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
    @EventHandler
    private void onRender2D(Render2DEvent event) {
        if (!this.showHud.get()) return;
        if (mc.player == null) return;
        if (!this.playing && this.current.equals("-")) return;

        int x = 4;
        int y = 4;
        event.graphics.text(mc.font, "♪ " + stripExt(this.current), x, y, 0xFFFFFF);

        String state;
        int color;
        if (this.paused) {
            state = "⏸ 已暂停";
            color = 0xFFAA00;
        }
        else if (this.playing) {
            state = "▶ 播放中";
            color = 0x55FF55;
        }
        else {
            state = "⏹ 已停止";
            color = 0xFFAA00;
        }
        String idx = (this.index >= 0 ? this.index + 1 : 0) + "/" + this.tracks.size();
        event.graphics.text(mc.font, state + "  " + idx, x, y + 11, color);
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
        if (!(n.endsWith(".ogg") || n.endsWith(".mp3") || n.endsWith(".wav"))) {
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
        info("§7[音乐] §f已删除 §e%s", title);
        this.index = -1;
        this.current = "-";
        rescan();
        if (this.autoPlay.get() && !this.tracks.isEmpty()) play(0);
    }
}
