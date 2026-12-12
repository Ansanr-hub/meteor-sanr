/*
 * sanr：背包显示
 */
package com.xiaohe66.mc.meteor.lotus;

import java.io.File;
import java.util.ArrayList;
import java.util.List;

import meteordevelopment.meteorclient.events.render.Render2DEvent;
import meteordevelopment.meteorclient.settings.BoolSetting;
import meteordevelopment.meteorclient.settings.ColorSetting;
import meteordevelopment.meteorclient.settings.DoubleSetting;
import meteordevelopment.meteorclient.settings.IntSetting;
import meteordevelopment.meteorclient.settings.Setting;
import meteordevelopment.meteorclient.settings.SettingGroup;
import meteordevelopment.meteorclient.settings.StringListSetting;
import meteordevelopment.meteorclient.systems.modules.Module;
import meteordevelopment.meteorclient.utils.render.color.Color;
import meteordevelopment.meteorclient.utils.render.color.SettingColor;
import meteordevelopment.orbit.EventHandler;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import org.joml.Matrix3x2fStack;

/**
 * 「背包显示」模块 —— 在屏幕上列出背包里的物品（3D 图标）。
 *
 * <p>效果与 Meteor 内置的「Inventory」HUD 元素类似，但这里是<b>模块</b>形式：
 * 能在模块列表里开关、绑快捷键，位置和缩放都在设置里调。
 *
 * <h2>实现（26.2 的 HUD 绘制来自 GuiGraphicsExtractor）</h2>
 * <ul>
 *   <li>物品图标：{@code GuiGraphicsExtractor.item(ItemStack, x, y)} —— 16×16</li>
 *   <li>数量/耐久角标：{@code itemDecorations(Font, ItemStack, x, y)}</li>
 *   <li>缩放/位移：{@code graphics.pose()}（{@link Matrix3x2fStack}）
 *       → pushMatrix / translate / scale / popMatrix</li>
 * </ul>
 *
 * <h2>排列规则</h2>
 * 按「每行个数」自动换行。空槽默认隐藏 —— 也就是<b>只把有东西的格子紧凑排出来</b>，
 * 和截图里那种效果一致；关掉「隐藏空槽」则按原版格子位置排列。
 */
public class ItemDisplay extends Module {

    private static ItemDisplay INSTANCE;

    /** 液态玻璃诊断状态（变化时才打日志）——0=未初始化 2=服务不可用 3=登记失败 10=生效 11=flush false。 */
    private static int GL_STATE = 0;

    public static ItemDisplay get() {
        return INSTANCE;
    }

    public final SettingGroup sgLayout;
    public final SettingGroup sgContent;
    public final SettingGroup sgBackground;

    // ---------------------------------------------------------------- 布局

    public final Setting<Integer> posX = new IntSetting.Builder()
        .name("X 坐标")
        .description("物品栏左上角的屏幕 X 坐标（像素）。")
        .defaultValue(6)
        .range(-2000, 4000)
        .sliderRange(0, 800)
        .build();

    public final Setting<Integer> posY = new IntSetting.Builder()
        .name("Y 坐标")
        .description("物品栏左上角的屏幕 Y 坐标（像素）。")
        .defaultValue(6)
        .range(-2000, 4000)
        .sliderRange(0, 500)
        .build();

    public final Setting<Double> scale = new DoubleSetting.Builder()
        .name("缩放")
        .description("物品图标的大小倍数。1.0 = 原版 16×16。")
        .defaultValue(1.5)
        .range(0.5, 4.0)
        .sliderRange(0.5, 3.0)
        .build();

    public final Setting<Integer> columns = new IntSetting.Builder()
        .name("每行个数")
        .description("一行最多放几个物品，超出自动换行。")
        .defaultValue(9)
        .range(1, 18)
        .sliderRange(1, 12)
        .build();

    public final Setting<Integer> spacing = new IntSetting.Builder()
        .name("间距")
        .description("物品之间的空隙（缩放前的像素）。")
        .defaultValue(0)
        .range(0, 16)
        .sliderRange(0, 8)
        .build();

    // ---------------------------------------------------------------- 内容

    public final Setting<Boolean> showHotbar = new BoolSetting.Builder()
        .name("显示快捷栏")
        .description("包含快捷栏那 9 格。")
        .defaultValue(true)
        .build();

    public final Setting<Boolean> showMain = new BoolSetting.Builder()
        .name("显示主背包")
        .description("包含主背包那 27 格。")
        .defaultValue(true)
        .build();

    public final Setting<Boolean> hideEmpty = new BoolSetting.Builder()
        .name("隐藏空槽")
        .description("空格子不占位置，只把有东西的紧凑排在前面。")
        .defaultValue(true)
        .build();

    public final Setting<Boolean> hideWhenEmpty = new BoolSetting.Builder()
        .name("空背包不显示")
        .description("背包里一个物品都没有时，整个背包 HUD（背景+格子）都不画。")
        .defaultValue(true)
        .build();

    public final Setting<Boolean> showDecorations = new BoolSetting.Builder()
        .name("显示数量/耐久")
        .description("在图标角上画堆叠数量和耐久条。")
        .defaultValue(true)
        .build();

    /** 只显示壁纸：藏掉背包界面里的物品（图标/数量/悬浮说明），仍可盲操作 */
    public final Setting<Boolean> hideItems = new BoolSetting.Builder()
        .name("只显示壁纸")
        .description("开：背包/箱子里的物品图标、数量、悬浮说明都不显示，只留壁纸背景。\n"
            + "物品仍可正常点击/移动（盲操作），只是看不见有什么。\n"
            + "关：正常显示物品。")
        .defaultValue(false)
        .build();

    // ---------------------------------------------------------------- 背景

    public final Setting<Boolean> background = new BoolSetting.Builder()
        .name("背景")
        .description("在物品栏后面画一块底色。")
        .defaultValue(false)
        .build();

    public final Setting<SettingColor> backgroundColor = new ColorSetting.Builder()
        .name("背景颜色")
        .description("背景的底色和透明度。")
        .defaultValue(new SettingColor(0, 0, 0, 120))
        .visible(background::get)
        .build();

    /** ★ 圆角半径（像素，0 = 直角） */
    public final Setting<Integer> cornerRadius = new IntSetting.Builder()
        .name("圆角")
        .description("背景四角的圆角半径（像素）。0 = 直角。\n"
            + "纯色 / 真毛玻璃模式均有效（真毛玻璃是按行裁贴纹理，真圆弧）。\n"
            + "视觉模拟模式暂未接入圆角。")
        .defaultValue(12)
        .range(0, 24)
        .sliderRange(0, 16)
        .visible(background::get)
        .build();

    /** 壁纸模式：固定壁纸（一直播「背景图片」）/ 音乐联动（按歌名用「壁纸列表」） */
    public enum WallpaperMode {
        /** 固定壁纸：一直播放「背景图片」里填的那个文件 */
        FIXED("固定壁纸"),
        /** 音乐联动：播放音乐时按歌名从「壁纸列表」里匹配 */
        MUSIC("音乐联动");

        /** 下拉框显示的中文名（Meteor 的枚举设置直接显示 toString） */
        private final String zh;

        WallpaperMode(String zh) {
            this.zh = zh;
        }

        @Override
        public String toString() {
            return this.zh;
        }
    }

    /**
     * 壁纸解码画质：按「输出高度」算。
     * <p>★ H.264 解码开销跟输出尺寸无关，所以调高只增加「色彩转换 + 纹理上传」；
     * 输出永远不会超过源分辨率（{@code outDim} 里 k 封顶 1.0），源是 480p 时选 1080p
     * 也只是按 480p 解 —— 只有 1080p/4K 的源才吃得到 720/1080 档。
     */
    public enum WallpaperQuality {
        P360("360p（最省性能）", 360),
        P400("400p", 400),
        P480("480p（源画质）", 480),
        P500("500p（放大）", 500),
        P720("720p（更清晰）", 720),
        P1080("1080p（最清晰·吃性能）", 1080);

        private final String zh;
        /** 目标输出高度（像素） */
        public final int height;

        WallpaperQuality(String zh, int height) {
            this.zh = zh;
            this.height = height;
        }

        @Override
        public String toString() {
            return this.zh;
        }
    }

    /** 壁纸画质（同步到 VideoBg.TARGET_H） */
    public final Setting<WallpaperQuality> wallpaperQuality =
        new meteordevelopment.meteorclient.settings.EnumSetting.Builder<WallpaperQuality>()
            .name("壁纸画质")
            .description("视频壁纸的解码输出高度。\n"
                + "480p = 大多数壁纸的源画质；720p / 1080p 只有源本身够清晰才有收益"
                + "（源是 480p 的话选 1080p 也只会按 480p 解，放大不增加信息）。\n"
                + "调高只影响「转换+上传」开销，解码开销不变；1080p 每帧 8MB，"
                + "60fps 就是每秒 500MB 的上传，弱机建议 720p。")
            .defaultValue(WallpaperQuality.P480)
            // ★ 界面里不再直接显示这个下拉框，改由下面的 btnQuality 按钮呈现。
            //   Meteor 的下拉弹层压不住它下面的列表（弹层里的选项会和文件名糊在一起），
            //   而画质档位少，点一下切一档更省事。
            .visible(() -> false)
            .build();

    /** 壁纸画质：点一下切一档（替代下拉框，避免弹层和下面的列表叠在一起） */
    public final ButtonSetting btnQuality = ButtonSetting.dynamic(
        "壁纸画质",
        "点一下切换一档：360p → 400p → 480p（源画质）→ 500p → 720p → 1080p。\n"
            + "480p = 大多数壁纸的源画质；720p / 1080p 只有源本身够清晰才有收益。\n"
            + "1080p 每帧 8MB，60fps = 每秒 500MB 上传，弱机建议 720p。\n"
            + "（原来这里是下拉框，但 Meteor 的弹层会盖不住下面的列表，所以改成点击切换。）",
        () -> "画质：" + this.wallpaperQuality.get(),
        () -> {
            WallpaperQuality[] vs = WallpaperQuality.values();
            WallpaperQuality next = vs[(this.wallpaperQuality.get().ordinal() + 1) % vs.length];
            this.wallpaperQuality.set(next);
            VideoBg.TARGET_H = next.height;   // 立刻生效，不用等下一帧同步
            // 手动换档 = 重新按这个档位试一遍，别被之前的自适应降档压着
            VideoBg.resetAutoScale();
        });

    /**
     * 壁纸超采样倍数：实际解码高度 ≤ 面板高度 × 倍数。
     *
     * <p>★ 屏幕只有 664px 高时解 1080p 是纯浪费：每帧 8.3MB → 实际显示 664px。
     * Vulkan 后端更贵（`writeToTexture` 还要 memcpy 到 staging，8.3MB 要 16 个 512KB 块）。
     * 1.0 = 解码到面板实际像素，视觉上几乎无差。
     */
    public enum SuperSample {
        S10("1.0×（按面板像素·最省）", 1.0f),
        S15("1.5×（略超采样）", 1.5f),
        S20("2.0×（更锐利·更吃性能）", 2.0f),
        OFF("不限（照画质档位解）", 0f);

        private final String zh;
        public final float factor;

        SuperSample(String zh, float factor) {
            this.zh = zh;
            this.factor = factor;
        }

        @Override
        public String toString() {
            return this.zh;
        }
    }

    /** 壁纸超采样（同步到 VideoBg.SUPER_SAMPLE） */
    public final Setting<SuperSample> wallpaperSuperSample =
        new meteordevelopment.meteorclient.settings.EnumSetting.Builder<SuperSample>()
            .name("壁纸超采样")
            .description("实际解码高度 ≤ 面板高度 × 这个倍数。\n"
                + "1.0 = 解码到面板实际像素（几乎无损，最省）。\n"
                + "例：1080 档 + 664px 面板 + 1.0 → 实际解 664，每帧上传从 8.3MB 降到 3.1MB。\n"
                + "Vulkan 后端尤其明显（它还要多一次 staging 拷贝）。")
            .defaultValue(SuperSample.S10)
            .build();

    /**
     * 帧率对齐：把播放帧率对到「显示器刷新率 ÷ 整数」，每帧正好占同样多次刷新。
     * 只有这样才能消除 60fps 在 200Hz 上「3,3,4」交替造成的抖动。
     */
    public final Setting<Boolean> wallpaperFpsAlign = new BoolSetting.Builder()
        .name("帧率对齐")
        .description("开 = 播放帧率自动对到「刷新率÷整数」，每帧占同样多次刷新 → 不抽。\n"
            + "任何帧率的视频都能放顺（60/30/24/50…），代价是速度有 ±12% 内的变化\n"
            + "（60fps 在 200Hz 上快 11%，其余多在 5% 内，壁纸看不出）。\n"
            + "关 = 严格原速，但除不尽的帧率会出现 3,4 交替的轻微抖动。")
        .defaultValue(true)
        .build();

    public final Setting<WallpaperMode> wallpaperMode =
        new meteordevelopment.meteorclient.settings.EnumSetting.Builder<WallpaperMode>()
            .name("壁纸模式")
            .description("固定壁纸 = 一直播放「背景图片」里填的文件（与音乐无关）；\n"
                + "音乐联动 = 播放音乐时按歌名从「壁纸列表」自动选，没匹配到用默认背景。")
            .defaultValue(WallpaperMode.FIXED)
            .build();

    /** 自定义背景图片（绝对路径，或相对游戏目录；留空 = 用纯色） */
    public final Setting<String> bgImagePath = new meteordevelopment.meteorclient.settings.StringSetting.Builder()
        .name("背景图片")
        .description("【固定壁纸】一直播放这个文件。\n"
            + "可填绝对路径，也可以只填文件名（会先去「壁纸文件夹」里找）。")
        .defaultValue("")
        .wide()
        .visible(() -> wallpaperMode.get() == WallpaperMode.FIXED)
        .build();

    /** 图片拉伸方式：铺满（可能变形）/ 适应（留边） */
    public final Setting<Boolean> bgImageCover = new BoolSetting.Builder()
        .name("铺满裁剪")
        .description("开 = 铺满面板（按比例裁剪）；关 = 完整显示（留黑边）。")
        .defaultValue(true)
        .build();

    /** 壁纸文件夹：mp4 + 图片都放这里，刷新后自动列出（像音乐模块的歌单） */
    public final Setting<String> wallpaperDir = new meteordevelopment.meteorclient.settings.StringSetting.Builder()
        .name("壁纸文件夹")
        .description("【音乐模式】播放音乐时按歌名从「壁纸列表」里自动匹配。\n"
            + "默认「config/wallpaper」= 游戏目录 config 下的 wallpaper 文件夹（点「打开壁纸文件夹」会自动建好）。\n"
            + "★ 填了「背景图片」时本模式自动关闭（固定壁纸优先）。")
        .defaultValue("config/wallpaper")
        .wide()
        .visible(() -> wallpaperMode.get() == WallpaperMode.MUSIC)
        .build();

    /** 壁纸列表：扫描文件夹自动填充，可增删 */
    public final Setting<List<String>> wallpaperList = new StringListSetting(
        "壁纸列表",
        "壁纸文件夹里的文件。点「刷新壁纸列表」自动列出，可以在这里增删。\n"
            + "播放音乐时按文件名里的歌名自动匹配；没匹配到的歌用默认背景。",
        new ArrayList<>(),
        (List<String> v) -> { },
        (Setting<List<String>> st) -> { },
        () -> wallpaperMode.get() == WallpaperMode.MUSIC,
        null,
        null);

    public final ButtonSetting btnRefreshWallpaper = new ButtonSetting(
        "刷新壁纸列表", "重新扫描壁纸文件夹（放了新壁纸之后点这个）。", "刷新壁纸列表", this::doRescanWallpaper);

    public final ButtonSetting btnOpenWallpaperDir = new ButtonSetting(
        "打开壁纸文件夹", "用系统的文件管理器打开壁纸目录（不存在会自动建好）。", "打开文件夹", () -> {
            try {
                java.nio.file.Path p = wallpaperDirPath();
                if (p == null) {
                    info("§7[壁纸] §c「壁纸文件夹」填的路径不合法");
                    return;
                }
                if (!java.nio.file.Files.isDirectory(p)) {
                    java.nio.file.Files.createDirectories(p);
                    dirCacheKey = null;   // 目录刚建好，让匹配缓存重新解析
                }
                java.awt.Desktop.getDesktop().open(p.toFile());
            }
            catch (Throwable t) {
                info("§7[壁纸] §c打开文件夹失败: %s", t);
            }
        });

    /** 背景样式：关闭 / 视觉模拟 / 真毛玻璃 */
    public enum GlassMode {
        /** 纯色底 */
        OFF("关闭"),
        /** 渐变 + 高光边（视觉模拟，零开销） */
        FAKE("视觉模拟"),
        /** 把身后的世界画面真正模糊后当背景（像素级毛玻璃） */
        REAL("真毛玻璃");

        /** 下拉框显示的中文名（Meteor 的枚举设置直接显示 toString） */
        private final String zh;

        GlassMode(String zh) {
            this.zh = zh;
        }

        @Override
        public String toString() {
            return this.zh;
        }
    }

    public final Setting<GlassMode> glassMode = new meteordevelopment.meteorclient.settings.EnumSetting.Builder<GlassMode>()
        .name("液态玻璃")
        .description("关闭 = 纯色底；\n"
            + "视觉模拟 = 上亮下暗的渐变 + 顶部高光边（零开销）；\n"
            + "真毛玻璃 = 把身后的世界画面真正模糊掉再当背景。\n"
            + "（真毛玻璃每帧多一次全屏复制+模糊，轻微开销）")
        .defaultValue(GlassMode.OFF)
        .visible(background::get)
        .build();

    /**
     * 模糊半径 —— 真·液态玻璃模式下的模糊强度（像素）。
     *
     * <p>以前藏起来是因为「重复调用 PostChain.process 加强模糊」会崩
     * （{@code Cannot wait on a fence for the current submit}，环形缓冲冲突）。
     * 现在换成自建 RenderPipeline + 分离式高斯模糊，半径是 shader 的参数，
     * 想调多大调多大，所以重新放出来。
     */
    public final Setting<Integer> blurStrength = new IntSetting.Builder()
        .name("模糊半径")
        .description("液态玻璃的模糊强度（像素）。8~16 比较像玻璃，调大更磨砂。")
        .defaultValue(10)
        .range(1, 48)
        .sliderRange(2, 24)
        .visible(() -> this.background.get() && this.glassMode.get() == GlassMode.REAL)
        .build();

    /** 色调强度：用「背景颜色」的 RGB 给玻璃罩色的程度。 */
    public final Setting<Integer> glassTint = new IntSetting.Builder()
        .name("色调强度")
        .description("用「背景颜色」给玻璃罩色的程度（0~100）。0 = 纯玻璃不染色。")
        .defaultValue(0)
        .range(0, 100)
        .sliderRange(0, 100)
        .visible(() -> this.background.get() && this.glassMode.get() == GlassMode.REAL)
        .build();

    /** 投影 / 外发光强度。 */
    public final Setting<Integer> glassShadow = new IntSetting.Builder()
        .name("投影强度")
        .description("玻璃四周的柔和投影（0~100）。0 = 不画。")
        .defaultValue(21)
        .range(0, 100)
        .sliderRange(0, 100)
        .visible(() -> this.background.get() && this.glassMode.get() == GlassMode.REAL)
        .build();

    /** 模糊精度（降采样倍率）。 */
    public enum BlurQuality {
        /** 全分辨率 —— 最清晰，也最慢 */
        高,
        /** 半分辨率 —— 默认，肉眼几乎看不出差别 */
        中,
        /** 1/4 分辨率 —— 最快 */
        低
    }

    /**
     * 模糊精度 —— 控制模糊 pass 跑在几分之一分辨率上。
     *
     * <p>玻璃看到的内容本来就是模糊的，降分辨率再放大回来几乎看不出来，
     * 但全屏采样数会成平方地下降（1/2 → 1/4，1/4 → 1/16）。
     */
    public final Setting<BlurQuality> glassQuality =
        new meteordevelopment.meteorclient.settings.EnumSetting.Builder<BlurQuality>()
        .name("模糊精度")
        .description("液态玻璃模糊的分辨率，越低越快：\n"
            + "高 = 全分辨率（最清晰、最慢）\n"
            + "中 = 半分辨率（默认，基本看不出差别）\n"
            + "低 = 1/4 分辨率（最快）\n"
            + "★ 两个模块都开时取更省的那个 —— 整帧只算一份模糊，两块玻璃共用")
        .defaultValue(BlurQuality.中)
        .visible(() -> this.background.get() && this.glassMode.get() == GlassMode.REAL)
        .build();

    /** 色散强度 —— 玻璃边缘把光拆成 RGB 的程度。设 0 = 关闭（顺便省 2 次纹理采样）。 */
    public final Setting<Integer> glassDispersion = new IntSetting.Builder()
        .name("色散强度")
        .description("玻璃边缘把光拆成红绿蓝的程度（0~100）。\n"
            + "★ 设成 0 = 关闭色散 —— 除了观感更干净，还能省掉 2 次纹理采样（更快）")
        .defaultValue(35)
        .range(0, 100)
        .sliderRange(0, 100)
        .visible(() -> this.background.get() && this.glassMode.get() == GlassMode.REAL)
        .build();

    /**
     * 裁剪优化 —— **已移除**（2026-10-19）。
     *
     * <p>原因：裁剪是「玻璃只写自己那块区域」的保证。不裁剪时玻璃 pass 会写满全屏，
     * 把同帧其它模块（灵动岛）画好的玻璃整个覆盖掉 → 表现为「同时只能显示一块玻璃」。
     * 多模块共存时这是硬需求，所以改为**无条件开启**，不再暴露给用户。
     */

    /**
     * 半分辨率玻璃 —— **本模块不再单独设置**，改为跟随灵动岛的「半分辨率(性能)」
     * （全局唯一开关，见 {@link GlassService#halfResSource}）。
     *
     * <p>原因：多个玻璃模块写同一张主画面，半/全分辨率的写入方式不同
     * （直画 vs 经小缓冲放大），混用会互相覆盖。
     */

    /** 模糊精度 → 降采样倍率 */
    static int qualityToDivisor(BlurQuality q) {
        if (q == BlurQuality.高) return 1;
        if (q == BlurQuality.低) return 4;
        return 2;
    }

    /** ★ 每格一个方框（像原版背包那样） */
    public final Setting<Boolean> showBorder = new BoolSetting.Builder()
        .name("显示边框")
        .description("给每个物品格子画一个方框。")
        .defaultValue(false)
        .build();

    public final Setting<SettingColor> borderColor = new ColorSetting.Builder()
        .name("边框颜色")
        .description("格子方框的颜色和透明度。")
        .defaultValue(new SettingColor(255, 255, 255, 90))
        .visible(showBorder::get)
        .build();

    public ItemDisplay() {
        super(Sanr.SANR, "背包显示", "在屏幕上列出背包里的物品。");

        INSTANCE = this;

        sgLayout = this.settings.createGroup("布局");
        sgLayout.add((Setting) posX);
        sgLayout.add((Setting) posY);
        sgLayout.add((Setting) scale);
        sgLayout.add((Setting) columns);
        sgLayout.add((Setting) spacing);

        sgContent = this.settings.createGroup("内容");
        sgContent.add((Setting) showHotbar);
        sgContent.add((Setting) showMain);
        sgContent.add((Setting) hideEmpty);
        sgContent.add((Setting) hideWhenEmpty);
        sgContent.add((Setting) showDecorations);
        sgContent.add((Setting) hideItems);

        sgBackground = this.settings.createGroup("背景");
        sgBackground.add((Setting) background);
        sgBackground.add((Setting) cornerRadius);
        sgBackground.add((Setting) backgroundColor);
        sgBackground.add((Setting) glassMode);
        sgBackground.add((Setting) blurStrength);
        sgBackground.add((Setting) glassTint);
        sgBackground.add((Setting) glassShadow);
        sgBackground.add((Setting) glassQuality);
        sgBackground.add((Setting) glassDispersion);
        sgBackground.add((Setting) wallpaperMode);
                sgBackground.add((Setting) bgImagePath);
        sgBackground.add((Setting) bgImageCover);
        sgBackground.add((Setting) wallpaperQuality);
        sgBackground.add((Setting) btnQuality);   // 画质按钮（替代上面的下拉框）
        sgBackground.add((Setting) wallpaperFpsAlign);
        sgBackground.add((Setting) wallpaperDir);
        sgBackground.add((Setting) wallpaperList);
        sgBackground.add((Setting) btnRefreshWallpaper);
        sgBackground.add((Setting) btnOpenWallpaperDir);

        sgBackground.add((Setting) showBorder);
        sgBackground.add((Setting) borderColor);
    }

    /** 自定义背景图缓存 */
    private static net.minecraft.resources.Identifier BG_TEX = null;
    private static String BG_KEY = null;
    private static int BG_W = 1, BG_H = 1;

    /** 按路径 + 修改时间加载图片；失败返回 null */

    /** 从用户粘贴的内容里清出合法路径（去掉 <> 等非法字符，保留完整多级路径） */
    private static String cleanPath(String s) {
        if (s == null) return null;
        s = s.trim();
        // ★ 不能用 [^\\...] 类排除反斜杠 —— 会把 F:\a\b\c.mp4 在第一层 \ 处截断，
        //   得到 F:\a 这种残缺路径（AccessDenied / 文件不存在）。只剥非法字符。
        return s.replaceAll("[<>\"|?*\\r\\n\\t]", "").trim();
    }

    private net.minecraft.resources.Identifier loadBgImage(String path) {
        path = cleanPath(path);
        if (path == null || path.isBlank()) return null;
        try {
            java.nio.file.Path p = java.nio.file.Path.of(path);
            if (!p.isAbsolute()) p = mc.gameDirectory.toPath().resolve(path);
            if (!java.nio.file.Files.isRegularFile(p)) return null;

            String key = p + "|" + java.nio.file.Files.getLastModifiedTime(p).toMillis();
            if (key.equals(BG_KEY)) return BG_TEX;

            var img = com.mojang.blaze3d.platform.NativeImage.read(
                java.nio.file.Files.newInputStream(p));
            var tex = new net.minecraft.client.renderer.texture.DynamicTexture(
                () -> "sanr-bg", img);
            var id = net.minecraft.resources.Identifier.fromNamespaceAndPath("sanr", "dynamic/bg");
            mc.getTextureManager().register(id, tex);
            BG_TEX = id;
            BG_W = img.getWidth();
            BG_H = img.getHeight();
            BG_KEY = key;
            System.out.println("[sanr 背景图] 已加载 " + p + " (" + BG_W + "x" + BG_H + ")");
            return id;
        }
        catch (Throwable t) {
            System.out.println("[sanr 背景图] 加载失败: " + t);
            return null;
        }
    }

    private static final java.util.Set<String> SEEN_BRANCH =
        java.util.Collections.synchronizedSet(new java.util.HashSet<>());

    private static int vidGeoLogged = 0;

    private static void note(String what) {
        if (SEEN_BRANCH.add(what)) System.out.println("[sanr 背包背景] " + what);
    }

    @EventHandler
    private void onRender2D(Render2DEvent event) {
        if (mc.player == null) return;

        Inventory inv = mc.player.getInventory();
        float sc = this.scale.get().floatValue();
        int cols = Math.max(1, this.columns.get());
        int x0 = this.posX.get();
        int y0 = this.posY.get();

        // 按住左 Shift + 左键拖动 / HUD 编辑模式直接拖
        int cell = Math.max(8, (int) (20 * sc));
        HudDrag.tick(this, x0, y0, Math.max(1, cols) * cell, 4 * cell,
            this.posX, this.posY);
        x0 = this.posX.get();
        y0 = this.posY.get();

        // ★ 用【整数网格】排版 —— 关键修复。
        //
        //   之前是每格各自算 float 坐标再 Math.round，格子尺寸又单独取整，
        //   两个取整基准不一致 → 缩放不是整数倍时误差逐格累积，
        //   表现为「部分方框错位、互相重叠」。
        //   改成先算出一个整数步长，所有位置都由它相乘得到 ——
        //   相邻格严格相差一个步长，永远不会错位。
        int istep = Math.max(1, (int) Math.round((16.0 + this.spacing.get()) * sc));

        // ---- 先算需要画多少格，好画背景 ----
        int count = 0;
        int total = 0;
        int nonEmpty = 0;
        for (int i = 0; i < 36; i++) {
            if (!shouldShow(i)) continue;
            total++;
            if (!inv.getItem(i).isEmpty()) {
                // ★ 「空背包」只算主背包（9~35）：快捷栏（0~8）有东西不算数，
                //   主背包空着就不画整个 HUD。
                if (i >= 9) nonEmpty++;
            }
            if (!this.hideEmpty.get() || !inv.getItem(i).isEmpty()) count++;
        }
        if (count == 0) return;
        // ★ 空背包（主背包 9~35 全空）：壁纸按主背包的 3 行画
        if (this.hideWhenEmpty.get() && nonEmpty == 0) {
            if (this.background.get()) {
                int fw = cols * istep + 2;
                int fh = 3 * istep + 2;      // 3 行
                drawBgImage(event, x0 - 1, y0 - 1, fw, fh,
                    Math.max(0, this.cornerRadius.get()));
            }
            // ★ 真实包围盒：空背包分支固定 3 行
            HudDrag.box(this, x0 - 1, y0 - 1, cols * istep + 2, 3 * istep + 2);
            return;
        }

        int rows = (count + cols - 1) / cols;
        // ★ 真实包围盒：用实际步长 istep（不是 cell=20*sc）、动态行数（不是固定 4 行）
        HudDrag.box(this, x0 - 1, y0 - 1,
            Math.min(cols, count) * istep + 2, rows * istep + 2);

        // ---- 背景 ----
        if (this.background.get()) {
            Color bg = this.backgroundColor.get();
            int bw = Math.min(cols, count) * istep + 2;
            int bh = rows * istep + 2;
            int bx0 = x0 - 1;
            int by0 = y0 - 1;

            GlassMode mode = this.glassMode.get();

            if (mode == GlassMode.REAL) {
                // ================= 真「液态玻璃」=================
                //
                //   GlassService 会跑一个**全屏 pass**：先拷贝本帧画面 →
                //   可分离高斯模糊 → 在 fragment shader 里用 sdgBox 的 SDF
                //   解析地算圆角、按 SDF 法线做折射取色 + 色散，最后叠
                //   菲涅尔边缘光 / 高光 / 柔和投影。方框之外输出原画面，
                //   等于没动过。
                //
                //   ★ 为什么在这里（Render2DEvent 里）直接 flush，而不是交给 mixin：
                //     Meteor 的 Render2DEvent 是挂在 GuiRenderer.render() **内部**
                //     的（render$preGui / render$postGui），而 GUI 真正的绘制在它之后。
                //     所以此刻「主画面里是渲染好的世界、GUI 还没画」——
                //     玻璃正好落在物品图标下面。
                //     （之前把 pass 挂在 GameRenderer.render 的 GUI 之前，
                //       结果跑在 Render2DEvent **之前**，方框还没登记，什么都画不出来。）
                GlassService.Widget gw = null;
                boolean drew = false;

                // ---- 诊断：状态**变化**时报一次（不刷屏），用来定位「不生效」----
                //   0=未初始化 2=服务不可用 3=登记失败 10=生效 11=flush 返回 false
                if (!GlassService.isUsable()) {
                    if (GL_STATE != 2) {
                        GL_STATE = 2;
                        System.out.println("[sanr 背包] 液态玻璃跳过：服务不可用"
                            + "（看上面「[sanr 液态玻璃] 状态 →」那条是可用还是停用）");
                    }
                }
                else {
                    // ★ 帧令牌用 event.graphics —— Meteor 每帧 new 一个 GuiGraphicsExtractor，
                    //   能可靠区分帧。**千万别传 event 本身**：Render2DEvent 是单例，
                    //   拿它当令牌会导致清空永不执行（踩过，详见 GlassService.beginFrame）。
                    Object frameKey = event.graphics;
                    // ★ 本模块本帧已经画过（Meteor preGui/postGui 各投一次）→ 跳过登记/绘制，
                    //   并令 drew=true，避免再叠一层视觉模拟兜底。
                    //   beginFrame 内部无论是否跳过都会把 currentOwner 更新成 this，
                    //   防止紧接的 addWidget 把框记到别的模块名下（「只能显示一个」根因）。
                    if (!GlassService.beginFrame(frameKey, this)) {
                        drew = true;
                    }
                    else {
                        GlassService.syncHalfRes();   // 跟随全局唯一开关（灵动岛的「半分辨率」）
                        GlassService.setBlurRadius(this.blurStrength.get());
                        GlassService.setBlurDivisor(qualityToDivisor(this.glassQuality.get()));
                        // ★ 液态模式下圆角由 shader 画；设置是 0 时强制给 12，
                        //   否则「圆角=0」在配置里存过就永远是直角（踩过）
                        int rrReal = this.cornerRadius.get();
                        if (rrReal <= 0) rrReal = 12;
                        gw = GlassService.addWidget(
                            bx0, by0, bx0 + bw, by0 + bh,
                            rrReal,
                            bg.r / 255f, bg.g / 255f, bg.b / 255f,
                            this.glassTint.get() / 100f);

                        if (gw != null) {
                            gw.shadowFactor = this.glassShadow.get() / 100f;
                            // 0 = 关闭色散（shader 里会走一次采样的快路径）
                            gw.refDispersion = this.glassDispersion.get() / 100f * 20f;
                            try {
                                // 登记完当场画。同帧若灵动岛也画，
                                // 它会复用本帧已算好的模糊图（干净世界的），不会互相污染
                                drew = GlassService.flush(mc.gameRenderer.mainRenderTarget(), frameKey, this);
                            }
                            catch (Throwable ignored) {
                            }
                            int res = drew ? 10 : 11;
                            if (GL_STATE != res) {
                                GL_STATE = res;
                                System.out.println("[sanr 背包] 液态玻璃 " + (drew ? "生效" : "未生效"
                                    + "（flush 返回 false —— 看上面有没有「渲染失败」日志；"
                                    + "没有的话就是同帧跳过或方框为空）")
                                    + "：框=(" + bx0 + "," + by0 + ")-(" + (bx0 + bw) + "," + (by0 + bh)
                                    + ") 圆角=" + this.cornerRadius.get());
                            }
                        }
                        else {
                            if (GL_STATE != 3) {
                                GL_STATE = 3;
                                System.out.println("[sanr 背包] 液态玻璃跳过：登记失败"
                                    + "（尺寸 bw=" + bw + " bh=" + bh + "，或方框数超上限，或服务停用中）");
                            }
                        }
                    }
                }

                // 没画出来（管线挂了 / 被停用 / 登记失败）→ 退回视觉模拟，
                // 保证「效果差一点」，绝不出现「背景整个消失」。
                if (!drew) {
                    drawGlass(event, bx0, by0, bw, bh, bg, this.cornerRadius.get());
                }
            }
            else if (mode == GlassMode.FAKE) {
                drawGlass(event, bx0, by0, bw, bh, bg, this.cornerRadius.get());
            }
            else {
                int r = this.cornerRadius.get();
                if (r > 0) {
                    // ★ 液态关闭时走贴图九宫格（fillRoundRect 画出来的不是真圆角）
                    roundedBg(event, bx0, by0, bw, bh, bg, r);
                }
                else {
                    event.graphics.pose().pushMatrix();
                    event.graphics.pose().translate(x0 - 1, y0 - 1);
                    fillRect(event, 0, 0, bw, bh, bg);
                    event.graphics.pose().popMatrix();
                }
            }

            // ★ 无论哪条背景路径，都把自定义图片/视频叠上去
            drawBgImage(event, bx0, by0, bw, bh, Math.max(0, this.cornerRadius.get()));
        }

        // ---- 物品 ----
        // 「只显示壁纸」开着：格子/边框/图标/数量全不画，只留上面的背景和壁纸
        if (this.hideItems.get()) return;

        int drawn = 0;
        for (int i = 0; i < 36; i++) {
            if (!shouldShow(i)) continue;

            ItemStack stack = inv.getItem(i);
            if (stack.isEmpty()) {
                if (this.hideEmpty.get()) continue;
                // 不隐藏空槽时也要占位（跳过绘制，但序号前进）
                drawn++;
                continue;
            }

            int col = drawn % cols;
            int row = drawn / cols;
            drawn++;

            int bx = x0 + col * istep;
            int by = y0 + row * istep;

            // ---- 每格边框（画在物品之前，免得盖住图标）----
            //
            // ★ 不用 GuiGraphicsExtractor.outline() —— 实测它的参数含义
            //   和 fill 不一致，画出来是一个细长竖条（截图为证）。
            //   改用 4 条 fill 拼方框：fill(x1,y1,x2,y2,color) 已经用在背景上，
            //   参数语义明确、行为可预测。
            if (this.showBorder.get()) {
                // 方框占满一个格子（istep），再向内缩 1px ——
                // 这样相邻格子的框之间留出细缝，不会两条边线糊成一条。
                int pad = 1;
                int x1 = bx + pad;
                int y1 = by + pad;
                int x2 = bx + istep - pad;
                int y2 = by + istep - pad;
                int t = Math.max(1, Math.round(sc));      // 线宽跟着缩放
                int bc = this.borderColor.get().getPacked();
                if (x2 > x1 && y2 > y1) {
                    try {
                        event.graphics.fill(x1, y1, x2, y1 + t, bc);          // 上
                        event.graphics.fill(x1, y2 - t, x2, y2, bc);          // 下
                        event.graphics.fill(x1, y1, x1 + t, y2, bc);          // 左
                        event.graphics.fill(x2 - t, y1, x2, y2, bc);          // 右
                    }
                    catch (Throwable ignored) {
                    }
                }
            }

            Matrix3x2fStack pose = event.graphics.pose();
            pose.pushMatrix();
            pose.translate((float) bx, (float) by);
            pose.scale(sc, sc);

            try {
                event.graphics.item(stack, 0, 0);
                if (this.showDecorations.get() && mc.font != null) {
                    event.graphics.itemDecorations(mc.font, stack, 0, 0);
                }
            }
            catch (Throwable ignored) {
            }

            pose.popMatrix();
        }
    }

    /** 该格子是否属于用户选择要显示的范围（快捷栏 0-8 / 主背包 9-35）。 */
    private boolean shouldShow(int slot) {
        if (slot < 9) return this.showHotbar.get();
        return this.showMain.get();
    }

    /**
     * 「液态玻璃」视觉模拟 —— 渐变 + 光学特征（不做真模糊，零开销）。
     */
    /** 高分辨率圆形圆角贴图（256×256，圆角半径 48，4×4 超采样抗锯齿） */
    private static final net.minecraft.resources.Identifier ROUND_HI =
        net.minecraft.resources.Identifier.fromNamespaceAndPath("sanr", "textures/gui/round_hi.png");
    private static final int ROUND_TEX_SIZE = 256;
    private static final int ROUND_TEX_CR = 48;

    /**
     * 圆角背景：**九宫格**画法 —— 四角用贴图的圆角块（固定像素，不会被拉变形），
     * 中间用纯色补。直接整图缩放会把圆角拉扁，看起来"不圆"。
     */
    /** 自动壁纸路径：null=手动模式（用 bgImagePath 单文件）；""=默认背景（不叠图）；其它=匹配到的壁纸文件 */
    private static volatile String autoBgPath = null;
    private static String lastSongCheck = null;
    private static long lastRescanMs = 0;
    /** isDirectory 结果缓存（键 = bgImagePath 原始设置值） */
    private static String dirCacheKey = null;
    private static java.nio.file.Path dirCacheDir = null;
    /** 手动背景路径解析缓存（原值 → 绝对路径） */
    private static String mediaCacheKey = null;
    private static String mediaCachePath = null;

    private static final java.util.Set<String> VIDEO_EXT = java.util.Set.of("mp4", "mov");
    private static final java.util.Set<String> IMAGE_EXT =
        java.util.Set.of("png", "jpg", "jpeg", "webp", "bmp", "gif");

    /**
     * 检查当前歌曲并自动切换壁纸（每帧调用，内部按歌名节流）。
     * 「背景图片」填的是【目录】时进入自动识别：mp4/图片都放里面，按歌名匹配，
     * 优先视频、其次图片；没匹配到的歌 → 默认背景（不叠任何自定义图）。
     */
    private void checkAutoWallpaper() {
        try {
            // 壁纸文件夹（优先）；没填时「背景图片」填目录也认（老用法）
            // ★ isDirectory 是文件系统调用，按设置值缓存，别每帧 stat
            String wdSet = wallpaperDirRaw();
            String rawSet = this.bgImagePath.get();
            String cacheKey = (wdSet == null ? "" : wdSet) + "|" + (rawSet == null ? "" : rawSet);
            // 模式开关：固定壁纸 = 一直播「背景图片」，不做音乐联动
            if (this.wallpaperMode.get() == WallpaperMode.FIXED) {
                if (autoBgPath != null) {
                    autoBgPath = null;
                    lastSongCheck = null;
                }
                return;
            }
            if (!cacheKey.equals(dirCacheKey)) {
                dirCacheKey = cacheKey;
                mediaCacheKey = null;      // 设置变了，手动路径重新解析
                dirCacheDir = resolveDir(wdSet);
                if (dirCacheDir == null) dirCacheDir = resolveDir(rawSet);
            }
            java.nio.file.Path dir = dirCacheDir;
            if (dir == null) {
                // 手动模式：清掉自动状态，drawBgImage 回退 bgImagePath 单文件
                if (autoBgPath != null) {
                    autoBgPath = null;
                    lastSongCheck = null;
                }
                return;
            }

            // ---- 目录模式：按歌名自动识别 ----
            String song = null;
            var mp = meteordevelopment.meteorclient.systems.modules.Modules.get()
                .get(MusicPlayer.class);
            if (mp != null && mp.isActive()) song = getCurrentSongName(mp);
            // "-" 是 MusicPlayer 的“无曲目”占位
            if (song == null || song.isBlank() || song.equals("-")) song = "";
            if (song.equals(lastSongCheck)) {
                // 已匹配到就不用重扫；没匹配到时每 2 秒重扫一次（中途丢壁纸进目录能生效）
                if (autoBgPath != null && !autoBgPath.isEmpty()) return;
                long now = System.currentTimeMillis();
                if (now - lastRescanMs < 2000) return;
                lastRescanMs = now;
            } else {
                lastSongCheck = song;
                lastRescanMs = System.currentTimeMillis();
            }

            if (song.isEmpty()) {
                autoBgPath = "";       // 没在放歌 → 默认背景
                return;
            }

            // 关键词：文件名去掉扩展名；「歌手 - 歌名」取最后的歌名；再加各分段
            String base = song;
            int dot = base.lastIndexOf('.');
            if (dot > 0) base = base.substring(0, dot);
            java.util.List<String> keys = new java.util.ArrayList<>();
            java.util.function.Consumer<String> addKey = k -> {
                String t = k.trim().toLowerCase();
                if (t.length() >= 2 && !keys.contains(t)) keys.add(t);
            };
            addKey.accept(base);
            int dash = base.lastIndexOf(" - ");
            if (dash >= 0) addKey.accept(base.substring(dash + 3));
            for (String seg : base.split("[\\-+·—&\\s()（）\\[\\]，,]+")) addKey.accept(seg);

            // 候选 =「壁纸列表」里的文件（游戏内可见、可增删）；列表空 → 直接扫文件夹
            java.util.List<java.nio.file.Path> candidates = new java.util.ArrayList<>();
            List<String> entries = this.wallpaperList.get();
            if (entries != null && !entries.isEmpty()) {
                for (String e : entries) {
                    if (e == null || e.isBlank()) continue;
                    try {
                        java.nio.file.Path p = dir.resolve(e.trim());
                        if (java.nio.file.Files.isRegularFile(p)) candidates.add(p);
                    }
                    catch (Throwable ignored) {
                    }
                }
            }
            else {
                try (var stream = java.nio.file.Files.list(dir)) {
                    candidates.addAll(stream.toList());
                }
            }

            // 打分：整名相等 > 前缀 > 包含；同分优先视频，再优先 480p，再名字短的
            String best = null;
            int bestScore = -1;
            boolean bestIsVideo = false;
            boolean best480 = false;
            {
                var files = candidates;
                for (var p : files) {
                    String n = p.getFileName().toString();
                    String nl = n.toLowerCase();
                    int d = nl.lastIndexOf('.');
                    if (d <= 0) continue;
                    String ext = nl.substring(d + 1);
                    boolean isVideo = VIDEO_EXT.contains(ext);
                    if (!isVideo && !IMAGE_EXT.contains(ext)) continue;
                    String stem = nl.substring(0, d);

                    int score = -1;
                    for (String k : keys) {
                        int s;
                        if (stem.equals(k)) s = 1000 + k.length();
                        else if (stem.startsWith(k)) s = 500 + k.length();
                        else if (stem.contains(k)) s = k.length();
                        else continue;
                        if (s > score) score = s;
                    }
                    if (score < 0) continue;

                    boolean n480 = nl.contains("480");
                    boolean better;
                    if (score != bestScore) better = score > bestScore;
                    else if (isVideo != bestIsVideo) better = isVideo;
                    else if (n480 != best480) better = n480;
                    else if (best == null) better = true;
                    else {
                        int lc = Integer.compare(n.length(), best.length());
                        better = lc < 0 || (lc == 0 && n.compareTo(best) < 0);
                    }
                    if (better) {
                        bestScore = score;
                        bestIsVideo = isVideo;
                        best480 = n480;
                        best = p.toString();
                    }
                }
            }
            if (best != null) {
                System.out.println("[sanr 自动壁纸] " + song + " → " + best);
                autoBgPath = best;
            } else {
                System.out.println("[sanr 自动壁纸] " + song + " 无对应壁纸 → 默认背景");
                autoBgPath = "";       // ★ 没匹配到 → 默认背景（不叠图）
            }
        }
        catch (Throwable ignored) {
        }
    }

    /** 把设置里的路径解析成目录（相对路径按游戏目录算）；不是目录返回 null */
    private java.nio.file.Path resolveDir(String raw) {
        if (raw == null || raw.isBlank()) return null;
        try {
            String c = cleanPath(raw);
            if (c == null || c.isBlank()) return null;
            java.nio.file.Path p = java.nio.file.Path.of(c);
            if (!p.isAbsolute()) p = mc.gameDirectory.toPath().resolve(c);
            return java.nio.file.Files.isDirectory(p) ? p : null;
        }
        catch (Throwable ignored) {
            return null;
        }
    }

    /** 壁纸文件夹设置值（空 / 旧默认 "wallpaper" 都归一到 config/wallpaper） */
    private String wallpaperDirRaw() {
        String raw = this.wallpaperDir.get();
        if (raw == null || raw.isBlank()) return "config/wallpaper";
        String t = raw.trim();
        if (t.equalsIgnoreCase("wallpaper")) return "config/wallpaper";
        return t;
    }

    /** 「壁纸文件夹」的完整路径（不要求已存在）；空 = 默认「游戏目录/config/wallpaper」 */
    private java.nio.file.Path wallpaperDirPath() {
        String raw = wallpaperDirRaw();
        String c = cleanPath(raw);
        if (c == null || c.isBlank()) return null;
        try {
            java.nio.file.Path p = java.nio.file.Path.of(c);
            if (!p.isAbsolute()) p = mc.gameDirectory.toPath().resolve(c);
            return p;
        }
        catch (Throwable ignored) {
            return null;
        }
    }

    /** 手动背景路径解析：绝对路径照用；相对路径先按游戏目录找，再按「壁纸文件夹」找（可只填文件名） */
    private String resolveMediaPath(String raw) {
        String c = cleanPath(raw);
        if (c == null || c.isBlank()) return null;
        if (c.equals(mediaCacheKey)) return mediaCachePath;   // 命中缓存，不每帧 stat
        try {
            java.nio.file.Path p = java.nio.file.Path.of(c);
            if (p.isAbsolute()) {
                mediaCacheKey = c;
                mediaCachePath = p.toString();
                return mediaCachePath;
            }
            java.nio.file.Path inGame = mc.gameDirectory.toPath().resolve(c);
            if (java.nio.file.Files.exists(inGame)) {
                mediaCacheKey = c;
                mediaCachePath = inGame.toString();
                return mediaCachePath;
            }
            java.nio.file.Path wd = wallpaperDirPath();
            if (wd != null) {
                java.nio.file.Path inWp = wd.resolve(c);
                if (java.nio.file.Files.exists(inWp)) {
                    mediaCacheKey = c;
                    mediaCachePath = inWp.toString();
                    return mediaCachePath;
                }
            }
            return inGame.toString();   // 没找到就先返回，等文件出现后下一帧再解析
        }
        catch (Throwable ignored) {
            return c;
        }
    }

    /** 刷新壁纸列表：扫描壁纸文件夹，自动补进列表（像音乐模块的「刷新歌单」） */
    private void doRescanWallpaper() {
        java.nio.file.Path p = wallpaperDirPath();
        if (p == null) {
            info("§7[壁纸] §c「壁纸文件夹」填的路径不合法");
            return;
        }
        if (!java.nio.file.Files.isDirectory(p)) {
            // 老配置兜底：「背景图片」里填的如果是文件夹，直接拿来用
            java.nio.file.Path legacy = resolveDir(this.bgImagePath.get());
            if (legacy != null) {
                this.wallpaperDir.set(legacy.toString());
                p = legacy;
            }
        }
        if (!java.nio.file.Files.isDirectory(p)) {
            try {
                java.nio.file.Files.createDirectories(p);
                info("§7[壁纸] §f已创建壁纸文件夹：%s", p);
            }
            catch (Throwable t) {
                info("§7[壁纸] §c建不了壁纸文件夹: %s", t);
                return;
            }
        }
        dirCacheKey = null;   // 目录刚建好，让匹配缓存重新解析
        File dir = p.toFile();
        java.util.List<String> found = new java.util.ArrayList<>();
        File[] fs = dir.listFiles();
        if (fs != null) {
            java.util.Arrays.sort(fs, java.util.Comparator.comparing(File::getName));
            for (File f : fs) {
                if (!f.isFile()) continue;
                String n = f.getName().toLowerCase();
                int d = n.lastIndexOf('.');
                if (d <= 0) continue;
                String ext = n.substring(d + 1);
                if (VIDEO_EXT.contains(ext) || IMAGE_EXT.contains(ext)) found.add(f.getName());
            }
        }
        List<String> cur = this.wallpaperList.get();
        List<String> next = new ArrayList<>(cur == null ? new ArrayList<>() : cur);
        int added = 0;
        for (String n : found) {
            if (!next.contains(n)) {
                next.add(n);
                added++;
            }
        }
        this.wallpaperList.set(next);
        if (found.isEmpty()) {
            info("§7[壁纸] §c文件夹是空的：把 mp4/图片放进去再点刷新（%s）", p);
        }
        else {
            info("§7[壁纸] §f列表已刷新（%s）：扫描到 §e%d§f 个，新增 §e%d§f 个，共 §e%d§f 行",
                dir.getName(), found.size(), added, next.size());
        }
    }

    /** 读 MusicPlayer 的当前歌名（反射，避免编译依赖） */
    private static String getCurrentSongName(Object mp) {
        try {
            var f = mp.getClass().getDeclaredField("current");
            f.setAccessible(true);
            return (String) f.get(mp);
        }
        catch (Throwable ignored) {
            return null;
        }
    }

    /** 把自定义背景图铺在面板里（四周内缩 r，保留圆角） */
    private void drawBgImage(Render2DEvent event, int x, int y, int w, int h, int r) {
        checkAutoWallpaper();   // 目录模式：按歌名自动匹配壁纸
        VideoBg.TARGET_H = this.wallpaperQuality.get().height;   // 解码输出高度
        VideoBg.SUPER_SAMPLE = this.wallpaperSuperSample.get().factor;  // 面板高度 × 倍数封顶
        VideoBg.ALIGN = this.wallpaperFpsAlign.get();            // 帧率对齐刷新率
        // ★ 面板只有这么高，就没必要解更高：把「屏幕像素高度」告诉解码器。
        //   ★ 480p 及以下它会取 min(画质设置, 面板高度)，省下 YUV→RGB 和上传带宽
        //     （这正是"一卡一卡"的来源）；720p/1080p 档不参与 min —— 否则面板
        //     只有 300 多像素时永远取面板高度，那两档就等于白加。
        try {
            int scale = (mc.getWindow() == null) ? 1 : mc.getWindow().getGuiScale();
            VideoBg.PANEL_H = Math.max(120, (int) Math.round(h * (double) scale));
            // 面板宽高比：解码侧按它先 crop 再缩放，把 cover 模式要裁掉的像素直接省掉
            VideoBg.PANEL_ASPECT = w / (float) Math.max(1, h);
        }
        catch (Throwable ignored) {
        }
        // 自动模式且该歌没匹配到 → 默认背景（不叠任何自定义图）
        if (autoBgPath != null && autoBgPath.isEmpty()) {
            VideoBg.stop();
            return;
        }
        // 自动壁纸优先，否则手动设置（手动路径支持只写文件名：先去壁纸文件夹里找）
        String raw = autoBgPath != null ? cleanPath(autoBgPath)
            : resolveMediaPath(this.bgImagePath.get());
        if (raw == null || raw.isBlank()) {
            VideoBg.stop();
            return;
        }
        // 以 mp4/mov 结尾时走视频解码，其它走静态图
        if (raw.toLowerCase().endsWith(".mp4") || raw.toLowerCase().endsWith(".mov")) {
            VideoBg.ensurePlaying(raw);
            // ★ 播放权在渲染线程：先推进一帧，cur 才有值，width()/height() 才不是 0
            //   （以前播放线程提前设好 cur，所以这里不用 tick；改架构后必须加）
            VideoBg.tick();
        }
        else {
            VideoBg.stop();
        }

        // 先算裁剪区和圆角，再取纹理（texture() 会用 crop* 做圆角）
        int vw = VideoBg.width(), vh = VideoBg.height();
        if (vw > 0 && vh > 0) {
            int iw0 = Math.max(1, w), ih0 = Math.max(1, h);
            // ★ 源矩形必须取整，而且「打圆角用的 Viewport」和「blit 采样」要用同一组整数。
            //   以前 u0/v0 是 float、Viewport 里 (int) 截断 → 两者差半个像素，
            //   最底下一行就采样到打孔区**外面**（那一行没被挖圆角）→ 底边多一条细线。
            int u0, v0, uw, uh;
            float destA = iw0 / (float) ih0;
            float srcA = vw / (float) vh;
            if (srcA > destA) {
                uh = vh;
                uw = Math.min(vw, Math.max(1, Math.round(vh * destA)));
                u0 = (vw - uw) / 2;
                v0 = 0;
            }
            else {
                uw = vw;
                uh = Math.min(vh, Math.max(1, Math.round(vw / destA)));
                u0 = 0;
                v0 = (vh - uh) / 2;
            }
            // 面板圆角 → 直接交给 VideoBg，让它按「屏幕上的圆角矩形」算软边。
            // ★ 不要在纹理像素里估半径再取整：估出来的挖角会比面板的角大 1px，
            //   弧线外侧会露一圈面板边缘（看着"角上有点白"，还有台阶感）。
            int rr = Math.max(0, Math.min(r, Math.min(w, h) / 2));

            // ★ 往外扩 1px 再画。
            //   原因：视频的软边（1px 羽化）压不住底下**液态玻璃的边缘高光**（菲涅耳），
            //   羽化那一圈会让玻璃的亮边透出来 —— 看起来就是「圆角弧线上还有白色像素」。
            //   外扩 1px 后，羽化落到面板外沿，弧线内侧被视频自己盖住；
            //   外扩的量只有 1px，画面本身几乎看不出被放大。
            int ex = x - 1, ey = y - 1;
            int ew = iw0 + 2, eh = ih0 + 2;
            VideoBg.vp = new VideoBg.Viewport(u0, v0, uw, uh, ex, ey, ew, eh, rr + 1);

            var vid = VideoBg.texture();
            if (vid != null) {
                event.graphics.blit(net.minecraft.client.renderer.RenderPipelines.GUI_TEXTURED, vid,
                    ex, ey, u0, v0, ew, eh, uw, uh, vw, vh, 0xFFFFFFFF);
                return;
            }
        }

        if (raw != null && (raw.toLowerCase().endsWith(".mp4") || raw.toLowerCase().endsWith(".mov"))) {
            return;   // 视频路径不再尝试当图片加载
        }
        var id = loadBgImage(raw);
        if (id == null || BG_W <= 0 || BG_H <= 0) return;

        int ix = x + r, iy = y + r;
        int iw = Math.max(1, w - r * 2), ih = Math.max(1, h - r * 2);

        if (this.bgImageCover.get()) {
            // 铺满：保持比例，超出部分裁掉（用 uv 裁）
            float scale = Math.max(iw / (float) BG_W, ih / (float) BG_H);
            float uw = iw / scale, uh = ih / scale;
            float u0 = (BG_W - uw) / 2f, v0 = (BG_H - uh) / 2f;
            event.graphics.blit(net.minecraft.client.renderer.RenderPipelines.GUI_TEXTURED, id,
                ix, iy, u0, v0, iw, ih, (int) uw, (int) uh, BG_W, BG_H, 0xFFFFFFFF);
        }
        else {
            // 完整显示：等比缩进面板中间
            float scale = Math.min(iw / (float) BG_W, ih / (float) BG_H);
            int dw = Math.max(1, (int) (BG_W * scale)), dh = Math.max(1, (int) (BG_H * scale));
            int dx = ix + (iw - dw) / 2, dy = iy + (ih - dh) / 2;
            event.graphics.blit(net.minecraft.client.renderer.RenderPipelines.GUI_TEXTURED, id,
                dx, dy, 0f, 0f, dw, dh, BG_W, BG_H, BG_W, BG_H, 0xFFFFFFFF);
        }
    }

    private static void roundedBg(Render2DEvent event, int x, int y, int w, int h, Color c, int radius) {
        int r = Math.max(1, Math.min(radius, Math.min(w, h) / 2));
        int col = ((c.a & 0xFF) << 24) | ((c.r & 0xFF) << 16) | ((c.g & 0xFF) << 8) | (c.b & 0xFF);
        var pipe = net.minecraft.client.renderer.RenderPipelines.GUI_TEXTURED;
        int T = ROUND_TEX_SIZE;
        int CR = ROUND_TEX_CR;

        // 四角：48×48 圆弧块缩放到 r×r（缩小=双线性，边缘自然平滑，不会楼梯）
        event.graphics.blit(pipe, ROUND_HI, x, y, 0f, 0f, r, r, CR, CR, T, T, col);
        event.graphics.blit(pipe, ROUND_HI, x + w - r, y, (float) (T - CR), 0f, r, r, CR, CR, T, T, col);
        event.graphics.blit(pipe, ROUND_HI, x, y + h - r, 0f, (float) (T - CR), r, r, CR, CR, T, T, col);
        event.graphics.blit(pipe, ROUND_HI, x + w - r, y + h - r,
            (float) (T - CR), (float) (T - CR), r, r, CR, CR, T, T, col);

        // 中间 + 四边纯色填
        event.graphics.fill(x + r, y, x + w - r, y + h, col);
        event.graphics.fill(x, y + r, x + r, y + h - r, col);
        event.graphics.fill(x + w - r, y + r, x + w, y + h - r, col);
    }

    private static void drawGlass(Render2DEvent event, int x, int y, int w, int h, Color c, int radius) {
        if (radius > 0) {
            roundedBg(event, x, y, w, h, c, radius);
            return;
        }
        int x2 = x + w;
        int y2 = y + h;
        try {
            int top = argb(clamp255((int) (c.a * 1.15)),
                clamp255((int) (c.r * 1.35)), clamp255((int) (c.g * 1.35)), clamp255((int) (c.b * 1.35)));
            int bot = argb(clamp255((int) (c.a * 0.95)),
                clamp255((int) (c.r * 0.75)), clamp255((int) (c.g * 0.75)), clamp255((int) (c.b * 0.75)));
            event.graphics.fillGradient(x, y, x2, y2, top, bot);

            int hl = argb(clamp255((int) (c.a * 0.9)), 255, 255, 255);
            event.graphics.fill(x + 1, y + 1, x2 - 1, y + 2, hl);

            int dk = argb(clamp255((int) (c.a * 0.8)), 0, 0, 0);
            event.graphics.fill(x + 1, y2 - 2, x2 - 1, y2 - 1, dk);

            int side = argb(clamp255((int) (c.a * 0.35)), 255, 255, 255);
            if (w > 6 && h > 6) {
                event.graphics.fill(x + 1, y + 2, x + 2, y2 - 2, side);
                event.graphics.fill(x2 - 2, y + 2, x2 - 1, y2 - 2, side);
            }
        }
        catch (Throwable t) {
            event.graphics.pose().pushMatrix();
            event.graphics.pose().translate((float) x, (float) y);
            fillRect(event, 0, 0, w, h, c);
            event.graphics.pose().popMatrix();
        }
    }

    /** 拼一个 ARGB 整数。 */
    private static int argb(int a, int r, int g, int b) {
        return ((a & 0xFF) << 24) | ((r & 0xFF) << 16) | ((g & 0xFF) << 8) | (b & 0xFF);
    }

    /** 画一个圆角纯色矩形（逐行逼近圆弧）。 */
    private static void fillRoundRect(Render2DEvent event, int x, int y, int w, int h,
                                      int radius, int color) {
        // ★ 2026-10-20：改成贴图 9 宫格 —— fill 逐行内缩画出来的圆角是楼梯状，
        //   贴图 alpha 抗锯齿，圆角永远平滑（见 SanrBlit）。
        try {
            SanrBlit.roundRect(event, x, y, w, h, radius, color);
        }
        catch (Throwable ignored) {
        }
    }

    private static int clamp255(int v) {
        return v < 0 ? 0 : (v > 255 ? 255 : v);
    }

    /** 画一个纯色矩形（用 pose 变换后的坐标）。 */
    private static void fillRect(Render2DEvent event, float x, float y,
                                 float w, float h, Color color) {
        try {
            event.graphics.fill((int) x, (int) y, (int) (x + w), (int) (y + h), color.getPacked());
        }
        catch (Throwable t) {
            // 兜底：26.2 的方法名若有差异，不影响物品绘制
            System.out.println("[sanr 背包] 画背景失败: " + t);
        }
    }
}