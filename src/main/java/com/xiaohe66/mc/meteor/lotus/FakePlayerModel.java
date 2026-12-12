/*
 * sanr：假人 YSM 模型（纯客户端）
 *
 * 背景：联机服务器没装 sparkle-morpher 时，服务端不会下发"这个实体用哪个模型"，
 *       /ysm 命令、假人管理器的 C2S 包、Cloud 分享三条路全都失效。
 *       但客户端自己装了 SPM，渲染层读的是 PlayerCapabilityClientStore（纯客户端静态存储），
 *       所以客户端自己往这个能力里写模型 ID 就够了。
 *
 * 做法：反射调 PlayerCapability.get(entity) → GeoEntity.setModelId(modelId)。
 *       setModelId 是 public final，内部直接 refreshModel()，不发包、不碰服务端。
 *       全程 Class.forName + Method，编译期不依赖 SPM；没装就静默不做事。
 *
 * ★ v1.3.28：加「调试输出」和未就绪重试
 *   - SPM 的模型是懒加载：getModelContext() 首次可能返回 empty 并异步装配，
 *     如果只比较 modelId 是否相等就不再调用，会永远停在"ID 已设但没模型"的状态。
 *     现在 isModelReady() 为 false 时按 3 秒节流重试（最多 10 次）。
 *   - onActivate 和首个间隔会把反射状态、视野内玩家、模型是否已装配打到聊天栏，
 *     用来定位"模块没执行 / 反射失败 / 模型没装配"三种情况。
 *
 * 换假人：改「假人名字」一行即可，支持多个名字和 * 通配，不用 UUID、不用重启。
 *
 * ★ v1.5.5：加「自动识别 sparkle 收藏模型」（默认关，不改动原行为）
 *   - 反射 StarModelsCapability.getStarModels() 拿内存里最新的星标；
 *     反射拿不到再读 config/sparkle_morpher/local_starred_models.json。
 *   - 收藏里的 default 不算；手填值在收藏里就保持，否则自动用第一个。
 *   - 按「收藏刷新间隔」重扫，在 sparkle 界面点/取消星标会自动跟上。
 *
 * 局限：只有自己这个客户端看得到；模型必须已在本地 custom/ 里。
 */
package com.xiaohe66.mc.meteor.lotus;

import meteordevelopment.meteorclient.events.render.Render2DEvent;
import meteordevelopment.meteorclient.events.world.TickEvent;
import meteordevelopment.meteorclient.settings.BoolSetting;
import meteordevelopment.meteorclient.settings.IntSetting;
import meteordevelopment.meteorclient.settings.Setting;
import meteordevelopment.meteorclient.settings.SettingGroup;
import meteordevelopment.meteorclient.settings.StringSetting;
import meteordevelopment.meteorclient.systems.modules.Module;
import meteordevelopment.orbit.EventHandler;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.world.entity.Entity;

import java.lang.reflect.Method;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

public class FakePlayerModel extends Module {

    private static final long RETRY_INTERVAL_NS = 3_000_000_000L;
    private static final int MAX_RETRY = 10;

    private final SettingGroup sg = this.settings.getDefaultGroup();

    public final Setting<String> targets = new StringSetting.Builder()
        .name("假人名字")
        .description("逗号分隔，支持中文；填 * 表示所有其他玩家。换假人只改这里，不用 UUID、不用改配置文件、不用重启。")
        .defaultValue("黑")
        .build();

    public final Setting<String> modelId = new StringSetting.Builder()
        .name("模型ID")
        .description("config/sparkle_morpher/custom/ 里的模型文件名去掉扩展名，例如 魔法酒狐v4.4")
        .defaultValue("魔法酒狐v4.4")
        .build();

    public final Setting<String> texture = new StringSetting.Builder()
        .name("贴图ID")
        .description("模型自带的贴图名，例如 skin_spell（魔法酒狐）。留空或填 - 用模型默认贴图。")
        .defaultValue("skin_spell")
        .build();

    public final Setting<Boolean> allPlayers = new BoolSetting.Builder()
        .name("应用到所有其他玩家")
        .description("开：忽略名字列表，给视野里所有其他玩家/假人套同一个模型。")
        .defaultValue(false)
        .build();

    public final Setting<Integer> interval = new IntSetting.Builder()
        .name("检查间隔(tick)")
        .description("每隔多少游戏刻检查一次。")
        .defaultValue(1).min(1).max(200).sliderRange(1, 60)
        .build();

    public final Setting<Integer> renderDistance = new IntSetting.Builder()
        .name("渲染距离(格)")
        .description("超过这个距离就不给假人挂模型（SPM 会清掉，变回原版皮肤），走回来会重建一次。0 = 不限。")
        .defaultValue(48).min(0).max(256).sliderRange(8, 128)
        .build();

    public final Setting<Boolean> debug = new BoolSetting.Builder()
        .name("调试输出")
        .description("把反射状态、视野内实体、模型是否已装配打到聊天栏。排查完可以关掉。")
        .defaultValue(true)
        .build();

    // ---- sparkle 收藏（星标）模型自动识别 ----
    private final SettingGroup sgStar = this.settings.createGroup("sparkle 收藏");

    public final Setting<Boolean> autoStarred = new BoolSetting.Builder()
        .name("自动识别收藏模型")
        .description("开：自动读取 sparkle 里星标/收藏的模型，不用再手打中文模型名。\n"
            + "手填值若已在收藏里会保持不变；不在收藏里才自动用收藏第一个（跳过 default）。\n"
            + "在 sparkle 界面点/取消星标后会自动跟上。关：照旧只用手填的「模型ID」。")
        .defaultValue(false)
        .build();

    public final Setting<String> starFilter = new StringSetting.Builder()
        .name("收藏模型关键字")
        .description("强制指定收藏里的某个模型：填名字的一部分（支持中文）。\n"
            + "留空 = 自动选（优先保留手填值，否则用第一个非 default 的收藏）。\n"
            + "开启「调试输出」会在聊天栏列出识别到的全部收藏名。")
        .defaultValue("")
        .build();

    public final Setting<Integer> starRefresh = new IntSetting.Builder()
        .name("收藏刷新间隔(秒)")
        .description("每隔多少秒重新读一次 sparkle 收藏；在 sparkle 界面新点星标后会自动跟上。")
        .defaultValue(2).min(1).max(60).sliderRange(1, 20)
        .build();

    public final Setting<Boolean> starDefaultTexture = new BoolSetting.Builder()
        .name("自动模式用模型默认贴图")
        .description("开：自动识别的模型用自带默认贴图（忽略手填的贴图ID，避免不同模型串贴图）。\n"
            + "关：仍用手填的贴图ID。")
        .defaultValue(true)
        .build();

    /** 打开收藏列表：每个收藏模型后面一个「应用」按钮 */
    public final ButtonSetting pickStarBtn = new ButtonSetting(
        "收藏列表",
        "列出 sparkle 里所有星标模型，点后面的「应用」直接换到假人身上。\n"
            + "改完会自动记住选择（写进「模型ID」）。",
        "打开收藏列表",
        () -> {
            try {
                net.minecraft.client.Minecraft mc = net.minecraft.client.Minecraft.getInstance();
                mc.setScreenAndShow(new StarPickScreen());
            }
            catch (Throwable ignored) {
            }
        });

    // SPM 的反射入口，只查一次
    private static boolean initDone = false;
    private static boolean available = false;
    private static Method mGetCap = null;
    private static Method mSetModelId = null;
    private static Method mGetModelId = null;
    private static Method mIsReady = null;
    private static Method mGetAvailable = null;
    private static Method mGetContext = null;
    private static Method mMarkInit = null;
    private static Method mInitTex = null;
    private static Method mIsActive = null;
    private static Method mHasRenderable = null;
    private static Method mMarkUsed = null;
    private static Method mGetAssemblies = null;
    private static Method mRequestReal = null;
    private static Method mIsResident = null;
    private static Method mCanonical = null;
    private static Method mGetExpr = null;
    private static Method mGetBundle = null;
    private static java.lang.reflect.Field mLastLazy = null;
    private static int lifted = 0;
    private static Method mIsPending = null;
    private static java.lang.reflect.Field mInitField = null;
    private static Method mSetForce = null;
    private static Method mClearModel = null;

    private static java.lang.reflect.Field fRenderShape = null;
    private static java.lang.reflect.Field fModelAssembly = null;
    private static java.lang.reflect.Field fWalkSpeed = null;
    private static java.lang.reflect.Field fWalkPos = null;
    private static java.lang.reflect.Field fHasRenderState = null;
    private static java.lang.reflect.Constructor<?> mWrapperCtor = null;
    private static java.lang.reflect.Field fWrapperContext = null;
    private static java.lang.reflect.Field fWrapperIsDefault = null;
    private static int defFixes = 0;
    private static int timeFixes = 0;
    private static int farCleared = 0;
    private static java.lang.reflect.Method mGetTracker = null;
    private static java.lang.reflect.Field fCurrentTime = null;
    private static java.lang.reflect.Field fSeekTime = null;
    private static java.lang.reflect.Field fCpuReload = null;
    private static Object originalPendingSet = null;
    private static boolean pendingInstalled = false;

    /** 模块是否处于启用状态（SpmCloudClearMixin 用它决定要不要拦 SPM 的清理） */
    public static volatile boolean ACTIVE = false;
    private static java.lang.reflect.Field fLoaded = null;

    private static FakePlayerModel INSTANCE = null;
    private long lastProbeNs = 0L;
    private long lastTickNs = 0L;
    private static long driveCalls = 0L;
    private static Throwable lastError = null;
    private long lastRenderRepairNs = 0L;
    private long lastSampleNs = 0L;
    private long renderFrames = 0L;
    private int renderRepairs = 0;

    private int ticks = 0;
    private String cachedRawNames = null;
    private Set<String> parsedNames = new HashSet<>();
    private boolean dumped = false;
    private long lastBeatNs = 0;
    private int flickers = 0;
    private boolean lastActive = false;
    private int markCalls = 0;
    private int markFailed = 0;
    private final Map<UUID, long[]> retry = new HashMap<>();

    // ---- sparkle 收藏自动识别的缓存（渲染线程用，不做锁） ----
    private long lastStarScanNs = 0L;
    private String starredPicked = "";
    private String starredSource = "";
    private String lastStarredLog = "";

    public FakePlayerModel() {
        super(Sanr.SANR, "假人模型",
            "纯客户端给指定假人套本地 YSM 模型，不需要服务端装 sparkle-morpher。");
        INSTANCE = this;

        sg.add((Setting) targets);
        sg.add((Setting) modelId);
        sg.add((Setting) texture);
        sg.add((Setting) allPlayers);
        sg.add((Setting) interval);
        sg.add((Setting) renderDistance);
        sg.add((Setting) debug);

        sgStar.add((Setting) autoStarred);
        sgStar.add((Setting) starFilter);
        sgStar.add((Setting) starRefresh);
        sgStar.add((Setting) starDefaultTexture);
        sgStar.add((Setting) pickStarBtn);
    }

    /** 当前收藏模型列表（给列表界面用；读不到就返回空） */
    public static java.util.List<String> starModels() {
        FakePlayerModel self = INSTANCE;
        if (self == null) return java.util.Collections.emptyList();
        try {
            return self.scanStarred();
        }
        catch (Throwable t) {
            return java.util.Collections.emptyList();
        }
    }

    /**
     * 把假人模型换成指定收藏：
     * 写进「模型ID」（下次开模块仍是它），并立刻让它成为当前生效模型，
     * 不走「等下一个扫描周期」。
     */
    public static void applyStarModel(String name) {
        FakePlayerModel self = INSTANCE;
        if (self == null || name == null) return;
        String v = name.trim();
        if (v.isEmpty()) return;
        try {
            // ★ 模块没开时，反射 / onTick 都没初始化 → 光写 modelId 假人不会变。
            //   点「应用」就顺手把模块开起来，避免出现「点了没反应」。
            if (!self.isActive()) self.toggle();
            self.modelId.set(v);
            self.starredPicked = v;
            // 把扫描时间戳推到当前 → 本周期内 effectiveModel() 直接用 starredPicked，
            // 不会被"重扫 → 挑第一个"覆盖掉。
            self.lastStarScanNs = System.nanoTime();
        }
        catch (Throwable ignored) {
        }
    }

    /**
     * ★ 2026-11-18 重写：原来一个小字段（lastLazyModelLoading 在 SPM 2.3.2 被删）
     *   就让整段反射抛异常、available 永远 false → 假人完全失效。
     *   现在：核心 4 个类拿到就算可用；其余增强每一项独立 try，缺了只跳过那一项。
     */
    private static void reflectQuiet(Runnable r) {
        try {
            r.run();
        }
        catch (Throwable ignored) {
        }
    }

    private static void initReflection() {
        if (initDone) return;
        initDone = true;

        Class<?> pc = null, geo = null, anim = null, living = null, cmm = null;
        // ---- 核心：拿到这几个就能换模型 ----
        try {
            pc = Class.forName("com.micaftic.morpher.capability.PlayerCapability");
            mGetCap = pc.getMethod("get", Entity.class);
        }
        catch (Throwable ignored) {
        }
        try {
            geo = Class.forName("com.micaftic.morpher.client.entity.GeoEntity");
            mSetModelId = geo.getMethod("setModelId", String.class);
            mGetModelId = geo.getMethod("getModelId");
            mIsReady = geo.getMethod("isModelReady");
            mHasRenderable = geo.getMethod("hasRenderableModel");
        }
        catch (Throwable ignored) {
        }
        try {
            anim = Class.forName("com.micaftic.morpher.geckolib3.core.AnimatableEntity");
            mMarkInit = anim.getMethod("markModelInitialized");
        }
        catch (Throwable ignored) {
        }
        try {
            living = Class.forName("com.micaftic.morpher.client.entity.LivingAnimatable");
            mIsActive = living.getMethod("isModelActive");
            mInitTex = living.getMethod("initModelWithTexture", String.class, String.class);
            mSetForce = living.getMethod("setForceDisabled", boolean.class);
        }
        catch (Throwable ignored) {
        }

        // ★ 可用判据：换模型必需的三件套都在（不依赖任何增强字段）
        available = mGetCap != null && mSetModelId != null
            && mInitTex != null && mMarkInit != null;

        if (!available) return;

        // ---- 以下全是增强：任何一个失败都不影响核心换模型 ----
        final Class<?> PC = pc, GEO = geo, ANIM = anim, CMM0 = cmm;
        reflectQuiet(() -> {
            try {
                mInitField = ANIM.getField("modelInitialized");
            }
            catch (Throwable ignored) {
            }
        });
        final Class<?> cmmF = reflectCmm();
        reflectQuiet(() -> {
            if (cmmF == null) return;
            try {
                mGetAvailable = cmmF.getMethod("getAvailableModelIds");
                mGetContext = cmmF.getMethod("getModelContext", String.class);
                mMarkUsed = cmmF.getMethod("markModelUsed", String.class);
                mGetAssemblies = cmmF.getMethod("getModelAssemblyMap");
                mIsPending = cmmF.getMethod("isModelLoadPending", String.class);
            }
            catch (Throwable ignored) {
            }
        });
        reflectQuiet(() -> {
            try {
                Class<?> asm = Class.forName("com.micaftic.morpher.client.model.ModelAssembly");
                mIsResident = asm.getMethod("isRuntimeResident");
                mGetExpr = asm.getMethod("getExpressionCache");
                mGetBundle = asm.getMethod("getAnimationBundle");
            }
            catch (Throwable ignored) {
            }
        });
        reflectQuiet(() -> {
            try {
                Class<?> lazy = Class.forName("com.micaftic.morpher.client.ClientModelManager$LazyModelAssembly");
                mRequestReal = lazy.getDeclaredMethod("requestAndGetFallback");
                mRequestReal.setAccessible(true);
            }
            catch (Throwable ignored) {
            }
        });
        reflectQuiet(() -> {
            try {
                Class<?> cat = Class.forName("com.micaftic.morpher.core.model.catalog.LocalModelCatalog");
                mCanonical = cat.getMethod("canonicalKey", String.class);
            }
            catch (Throwable ignored) {
            }
        });
        // ★ lastLazyModelLoading 在 SPM 2.3.2 已删除 —— 缺了就跳过，不再拖垮整个反射
        reflectQuiet(() -> {
            if (cmmF == null) return;
            try {
                java.lang.reflect.Field lz = cmmF.getDeclaredField("lastLazyModelLoading");
                lz.setAccessible(true);
                mLastLazy = lz;
            }
            catch (Throwable ignored) {
            }
        });
        reflectQuiet(() -> {
            if (GEO == null) return;
            try {
                fRenderShape = GEO.getDeclaredField("renderShape");
                fRenderShape.setAccessible(true);
                fLoaded = GEO.getDeclaredField("loaded");
                fLoaded.setAccessible(true);
                fModelAssembly = GEO.getDeclaredField("modelAssembly");
                fModelAssembly.setAccessible(true);
            }
            catch (Throwable ignored) {
            }
        });
        reflectQuiet(() -> {
            if (PC == null) return;
            try {
                fWalkSpeed = PC.getDeclaredField("renderStateWalkAnimationSpeed");
                fWalkSpeed.setAccessible(true);
                fWalkPos = PC.getDeclaredField("renderStateWalkAnimationPos");
                fWalkPos.setAccessible(true);
                fHasRenderState = PC.getDeclaredField("hasRenderState");
                fHasRenderState.setAccessible(true);
                mClearModel = PC.getMethod("clearModel");
                mGetTracker = PC.getMethod("getPositionTracker");
            }
            catch (Throwable ignored) {
            }
        });
        reflectQuiet(() -> {
            try {
                Class<?> mw = Class.forName("com.micaftic.morpher.client.entity.GeoEntity$ModelWrapper");
                fWrapperContext = mw.getField("context");
                fWrapperIsDefault = mw.getField("isDefault");
                Class<?> asmCls = Class.forName("com.micaftic.morpher.client.model.ModelAssembly");
                mWrapperCtor = mw.getConstructor(asmCls, boolean.class);
            }
            catch (Throwable ignored) {
            }
        });
        reflectQuiet(() -> {
            if (cmmF == null) return;
            try {
                fCpuReload = cmmF.getDeclaredField("cpuReloadInFlight");
                fCpuReload.setAccessible(true);
            }
            catch (Throwable ignored) {
            }
        });
        reflectQuiet(() -> {
            if (ANIM == null) return;
            try {
                Class<?> trk = Class.forName("com.micaftic.morpher.geckolib3.core.EntityFrameStateTracker");
                fCurrentTime = trk.getField("currentTime");
                fSeekTime = ANIM.getField("seekTime");
            }
            catch (Throwable ignored) {
            }
        });
    }

    /** ClientModelManager 类（单独试，便于增强项安全跳过） */
    private static Class<?> reflectCmm() {
        try {
            return Class.forName("com.micaftic.morpher.client.ClientModelManager");
        }
        catch (Throwable t) {
            return null;
        }
    }

    // ------------------------------------------------------------------
    // sparkle 收藏（星标）模型自动识别
    //
    // SPM 的星标在 com.micaftic.morpher.capability.StarModelsCapability；
    // 客户端 LocalPlayer 走 LocalStarModelsCapability，它的 LOCAL_FILE 实测是
    //   config/sparkle_morpher/local_starred_models.json
    // 格式就是字符串数组，例如 ["default","大肥鱼_1.1","魔法酒狐v4.4"]。
    // ① 优先反射拿内存里最新的一份（在 sparkle 界面刚点星标就能立刻生效）；
    // ② 反射拿不到（服务端没装 sparkle / 能力未注册）再读文件兜底。
    // ------------------------------------------------------------------

    private static void addStar(java.util.Set<String> out, String s) {
        if (s == null) return;
        String v = s.trim();
        if (v.isEmpty() || "default".equalsIgnoreCase(v)) return;   // default 不是自定义模型
        out.add(v);
    }

    private java.util.List<String> scanStarred() {
        java.util.LinkedHashSet<String> out = new java.util.LinkedHashSet<>();
        String src = "";

        try {
            Class<?> cap = Class.forName("com.micaftic.morpher.capability.StarModelsCapability");
            Object opt = cap.getMethod("get", net.minecraft.world.entity.player.Player.class)
                .invoke(null, mc.player);
            if (opt instanceof Optional<?> o && o.isPresent()) {
                Object set = cap.getMethod("getStarModels").invoke(o.get());
                if (set instanceof java.util.Set<?> s) {
                    for (Object v : s) {
                        if (v instanceof String str) addStar(out, str);
                    }
                    src = "SPM 内存";
                }
            }
        }
        catch (Throwable ignored) {
        }

        if (out.isEmpty()) {
            try {
                java.io.File dir = mc.gameDirectory;
                if (dir != null) {
                    java.nio.file.Path p = dir.toPath().resolve("config")
                        .resolve("sparkle_morpher").resolve("local_starred_models.json");
                    if (java.nio.file.Files.isRegularFile(p)) {
                        String txt = java.nio.file.Files.readString(
                            p, java.nio.charset.StandardCharsets.UTF_8);
                        com.google.gson.JsonArray arr = new com.google.gson.Gson()
                            .fromJson(txt, com.google.gson.JsonArray.class);
                        if (arr != null) {
                            for (com.google.gson.JsonElement e : arr) {
                                if (e != null && e.isJsonPrimitive()) addStar(out, e.getAsString());
                            }
                        }
                        src = "本地文件";
                    }
                }
            }
            catch (Throwable ignored) {
            }
        }

        this.starredSource = src;
        return new java.util.ArrayList<>(out);
    }

    /** 当前真正要套到假人身上的模型 ID */
    private String effectiveModel() {
        if (!autoStarred.get()) return modelId.get().trim();

        long now = System.nanoTime();
        long period = Math.max(1, starRefresh.get()) * 1_000_000_000L;
        if (lastStarScanNs == 0L || now - lastStarScanNs > period) {
            lastStarScanNs = now;
            java.util.List<String> list = scanStarred();

            String filter = starFilter.get();
            if (filter == null) filter = "";
            filter = filter.trim();

            String pick = "";
            if (!filter.isEmpty()) {
                for (String s : list) {
                    if (s.contains(filter)) { pick = s; break; }
                }
            }
            else {
                // ★ 手填的模型正好在收藏里 → 保持现状，开启开关不会让假人突然变样；
                //   手填值不在收藏里（或压根没填）→ 才自动用收藏第一个，省得手打中文模型名。
                String manual = modelId.get().trim();
                if (!manual.isEmpty() && list.contains(manual)) {
                    pick = manual;
                }
                else if (!list.isEmpty()) {
                    pick = list.get(0);
                }
            }
            starredPicked = pick;

            String sig = starredSource + "|" + list + "|" + pick;
            if (debug.get() && !sig.equals(lastStarredLog)) {
                lastStarredLog = sig;
                info("sparkle 收藏[%s] %d 个 %s → %s",
                    starredSource.isEmpty() ? "未读到" : starredSource,
                    list.size(), list,
                    pick.isEmpty() ? "无可用，回退手填模型ID" : pick);
            }
        }
        // 没识别到收藏就退回手填值，绝不把 modelId 清空
        return starredPicked.isEmpty() ? modelId.get().trim() : starredPicked;
    }

    /** 自动识别的模型默认用它自带贴图，避免串到别的模型的贴图 ID */
    private String effectiveTexture() {
        if (autoStarred.get() && starDefaultTexture.get() && !starredPicked.isEmpty()) return "-";
        return texture.get();
    }

    @Override
    public void onActivate() {
        ACTIVE = true;
        initReflection();
        ticks = 0;
        dumped = false;
        retry.clear();
        lastStarScanNs = 0L;
        starredPicked = "";
        starredSource = "";
        lastStarredLog = "";
        if (debug.get()) {
            info("已启用 | SPM 反射可用=%s | 目标模型=%s", available, effectiveModel());
            if (available) {
                try {
                    Set<?> ids = (Set<?>) mGetAvailable.invoke(null);
                    info("本地模型 %d 个 | 含目标=%s", ids.size(), ids.contains(effectiveModel()));
                } catch (Throwable t) {
                    info("读取模型列表失败: %s", t);
                }
            }
        }
    }

    @Override
    public void onDeactivate() {
        // 关闭时必须把两处干预撤回，否则 SPM 永远清不掉假人的模型：
        //   1) ACTIVE=false → SpmCloudClearMixin 不再拦 clearRemote，SPM 自己会清模型
        //   2) 还原 cpuReloadInFlight → 否则 isModelLoadPending() 恒 true，模型"一直在加载"
        ACTIVE = false;
        restorePendingSet();
        if (debug.get()) {
            info("已关闭 | 模型交回 SPM 管理");
        }
    }

    @EventHandler
    private void onTick(TickEvent.Post event) {
        if (mc.level == null || mc.player == null) return;
        if (++ticks < Math.max(1, interval.get())) return;
        ticks = 0;

        initReflection();
        if (!available) return;

        String model = effectiveModel();
        if (model.isEmpty()) return;

        // ★ 关键：SPM 的模型可能仍以 LazyModelAssembly 存在（即使关了 LazyModelLoading），
        //   这种装配体让 getModelContext() 永远返回 empty → refreshModel 反复 clearModel
        //   → 模型亮一帧就没。这里直接请求真实装配体并替换回 map，强制常驻。
        //   ★ 这两项是增强（依赖 SPM 内部字段），2.3.2 删字段后可能为 null，
        //     各自 try 包住，失败也不影响下面核心的 applyModel。
        try {
            promoteIfLazy(model);
        }
        catch (Throwable ignored) {
        }
        try {
            installAlwaysPending(model);
        }
        catch (Throwable ignored) {
        }

        String raw = targets.get();
        if (raw == null) raw = "";
        if (!raw.equals(cachedRawNames)) {
            parsedNames = new HashSet<>();
            for (String part : raw.split("[,，;；]")) {
                String name = part.trim();
                if (!name.isEmpty()) parsedNames.add(name);
            }
            cachedRawNames = raw;
        }
        boolean all = allPlayers.get() || parsedNames.contains("*");

        for (AbstractClientPlayer player : mc.level.players()) {
            if (player == mc.player) continue;
            if (!all) {
                String scoreboard = player.getScoreboardName();
                String display = player.getName().getString();
                if (!parsedNames.contains(scoreboard) && !parsedNames.contains(display)) continue;
            }
            applyModel(player, model);
        }

        if (debug.get() && !dumped) {
            dumped = true;
            dump(model);
        } else if (debug.get() && System.nanoTime() - lastBeatNs > 5_000_000_000L) {
            lastBeatNs = System.nanoTime();
            beat(model);
        }
    }

    /** 名字/通配是否命中该玩家 */
    private boolean matches(AbstractClientPlayer player) {
        String raw = targets.get();
        if (raw == null) raw = "";
        if (!raw.equals(cachedRawNames)) {
            parsedNames = new HashSet<>();
            for (String part : raw.split("[,，;；]")) {
                String name = part.trim();
                if (!name.isEmpty()) parsedNames.add(name);
            }
            cachedRawNames = raw;
        }
        if (allPlayers.get() || parsedNames.contains("*")) return true;
        return parsedNames.contains(player.getScoreboardName())
            || parsedNames.contains(player.getName().getString());
    }

    /** 只保证 modelId 正确，不碰 ready/active（状态修补由 onRender3D 每帧负责） */
    private void ensureId(AbstractClientPlayer player, String model) {
        try {
            Object opt = mGetCap.invoke(null, player);
            if (!(opt instanceof Optional) || !((Optional<?>) opt).isPresent()) return;
            Object cap = ((Optional<?>) opt).get();
            if (model.equals(mGetModelId.invoke(cap))) return;
            mSetModelId.invoke(cap, model);
            if (mMarkInit != null) mMarkInit.invoke(cap);
        } catch (Throwable ignored) {
        }
    }

    /**
     * 每帧修补 active/ready（Render2DEvent，一帧投两次，已按 getFrameTimeNs 去重）。
     *
     * 为什么要每帧：SPM 的 ReplacePlayerRenderEvent.onRenderPlayerPre 每帧都会先调
     *   cap.tickModel()，内部每 tick refreshModel()；一旦 getModelContext 返回 empty，
     *   它会用「本机玩家模型」兜底（updateRenderShape(local, isDefault=true)），
     *   而 updateRenderShape 的重建一定会 initAnimationControllers()（动画控制器归零）。
     *   只在 20Hz 的 tick 层补，永远慢于 60fps 的渲染层 → 看到"一抽一抽"。
     *
     * 修补动作很轻：未激活 → markModelInitialized（纯置位）；
     *   未就绪 → 限流 500ms 才 setModelId（重建会重置动画，不能每帧做）。
     */
    @EventHandler
    private void onRender2D(Render2DEvent event) {
        // 无条件入口探针：确认本方法到底有没有被 Meteor 投递（每 5 秒一条）
        long pn = System.nanoTime();
        if (SanrLog.debug() && pn - lastProbeNs > 5_000_000_000L) {
            lastProbeNs = pn;
            System.out.println("[sanrFPM] onRender2D entered lvl=" + (mc.level != null)
                + " player=" + (mc.player != null) + " available=" + available
                + " model=" + effectiveModel());
        }
        tickRender();
    }

    /** 由 FpsDisplay 每帧驱动（Render2DEvent 万一投递不到，这里仍然会跑） */
    public static void drive() {
        driveCalls++;
        FakePlayerModel m = INSTANCE;
        if (m == null) return;
        if (!m.isActive()) return;
        m.tickRender();
    }

    /**
     * 每帧修补 active/ready。
     *
     * 为什么要每帧：SPM 的 ReplacePlayerRenderEvent.onRenderPlayerPre 每帧都会先调
     *   cap.tickModel()，内部每 tick refreshModel()；一旦 getModelContext 返回 empty，
     *   它会用「本机玩家模型」兜底（updateRenderShape(local, isDefault=true)），
     *   而 updateRenderShape 的重建一定会 initAnimationControllers()（动画控制器归零）。
     *   只在 20Hz 的 tick 层补，永远慢于 60fps 的渲染层 → 看到"一抽一抽"。
     *
     * 修补动作很轻：未激活 → markModelInitialized（纯置位）；
     *   未就绪 → 限流 500ms 才 setModelId（重建会重置动画，不能每帧做）。
     */
    public void tickRender() {
        try {
            renderBody();
        } catch (Throwable t) {
            if (lastError == null) {
                lastError = t;
                System.out.println("[sanrFPM] renderBody threw: " + t);
                StackTraceElement[] st = t.getStackTrace();
                if (st.length > 0) System.out.println("[sanrFPM] at " + st[0]);
            }
        }
    }

    private void renderBody() {
        if (mc.level == null || mc.player == null) return;
        if (!available) {
            initReflection();
            if (!available) return;
        }
        String model = effectiveModel();
        if (model.isEmpty()) return;

        long now = System.nanoTime();
        renderFrames++;
        boolean repairWindow = now - lastRenderRepairNs > 500_000_000L;

        String nm = null;
        boolean sActive = false, sReady = false, sRender = false, sDefault = false, sLoaded = false;
        int playerCount = 0;
        int sAsm = 0, sRs = 0;
        float sSpeed = 0f, sPos = 0f;
        float sSeek = 0f;
        boolean sHasState = false;

        for (AbstractClientPlayer player : mc.level.players()) {
            if (player == mc.player) continue;
            if (!matches(player)) continue;
            int md = renderDistance.get();
            if (md > 0 && player.distanceTo(mc.player) > md) continue;
            playerCount++;
            try {
                Object opt = mGetCap.invoke(null, player);
                if (!(opt instanceof Optional) || !((Optional<?>) opt).isPresent()) continue;
                Object cap = ((Optional<?>) opt).get();

                boolean active = Boolean.TRUE.equals(mIsActive.invoke(cap));
                if (!active && mMarkInit != null) {
                    mMarkInit.invoke(cap);
                    active = Boolean.TRUE.equals(mIsActive.invoke(cap));
                }
                boolean ready = Boolean.TRUE.equals(mIsReady.invoke(cap));
                boolean hasRenderable = Boolean.TRUE.equals(mHasRenderable.invoke(cap));

                if (nm == null) {
                    nm = player.getScoreboardName();
                    sActive = active;
                    sReady = ready;
                    sRender = hasRenderable;
                    Object roD = fRenderShape == null ? null : fRenderShape.get(cap);
                    sDefault = roD != null && fWrapperIsDefault != null && fWrapperIsDefault.getBoolean(roD);
                    sLoaded = readBool(cap, fLoaded, null);
                    try {
                        Object ao = fModelAssembly == null ? null : fModelAssembly.get(cap);
                        Object ro = fRenderShape == null ? null : fRenderShape.get(cap);
                        sAsm = ao == null ? 0 : System.identityHashCode(ao);
                        sRs = ro == null ? 0 : System.identityHashCode(ro);
                        if (fWalkSpeed != null) sSpeed = fWalkSpeed.getFloat(cap);
                        if (fWalkPos != null) sPos = fWalkPos.getFloat(cap);
                        if (fSeekTime != null) sSeek = fSeekTime.getFloat(cap);
                        if (fHasRenderState != null) sHasState = fHasRenderState.getBoolean(cap);
                    } catch (Throwable ignored) {
                    }
                }

                if (!ready && repairWindow) {
                    mSetModelId.invoke(cap, model);
                    if (mMarkInit != null) mMarkInit.invoke(cap);
                    renderRepairs++;
                }

                // ★ 防重建：SPM 在 getModelContext 返回 empty 时会用「本机模型」兜底
                //   （updateRenderShape(local, isDefault=true)）。之后只要 isDefault 翻转，
                //   updateRenderShape 就会重建 renderShape → initAnimationControllers() 重置动画
                //   → 每秒一两次"抽"。这里把 isDefault 恒定为 false，并让 loaded 与之对齐，
                //   使 refreshModel 走「renderShape 与 modelAssembly 一致就直接 return」的分支。
                try {
                    Object ro2 = fRenderShape == null ? null : fRenderShape.get(cap);
                    if (ro2 != null && fWrapperIsDefault != null) {
                        boolean def = fWrapperIsDefault.getBoolean(ro2);
                        if (def && mWrapperCtor != null) {
                            Object ctx2 = fWrapperContext == null ? null : fWrapperContext.get(ro2);
                            Object nr = mWrapperCtor.newInstance(ctx2, false);
                            fRenderShape.set(cap, nr);
                            ro2 = nr;
                            defFixes++;
                        }
                        if (fLoaded != null) {
                            fLoaded.setBoolean(cap, fWrapperIsDefault.getBoolean(ro2));
                        }
                    }
                } catch (Throwable ignored) {
                }
            } catch (Throwable ignored) {
            }
        }
        if (repairWindow) lastRenderRepairNs = now;

        if (SanrLog.debug() && debug.get() && now - lastSampleNs > 2_000_000_000L) {
            lastSampleNs = now;
            System.out.println("[sanrFPM] name=" + nm
                + " n=" + playerCount
                + " active=" + sActive
                + " ready=" + sReady
                + " renderable=" + sRender
                + " isDefault=" + sDefault
                + " loaded=" + sLoaded
                + " frames=" + renderFrames
                + " repairs=" + renderRepairs
                + " drive=" + driveCalls
                + " err=" + (lastError == null ? "-" : lastError.getClass().getSimpleName())
                + " asm=" + sAsm
                + " rs=" + sRs
                + " wSpd=" + String.format(java.util.Locale.ROOT, "%.3f", sSpeed)
                + " wPos=" + String.format(java.util.Locale.ROOT, "%.2f", sPos)
                + " hasRS=" + sHasState
                + " defFix=" + defFixes);
        }
    }

    /** 反射读 cap 的某个布尔字段；field 为 null 时按「对象自身的字段名」读 */
    private static boolean readBool(Object cap, java.lang.reflect.Field field, String innerName) {
        try {
            if (field == null) return false;
            Object v = field.get(cap);
            if (v == null) return false;
            if (innerName == null) return Boolean.TRUE.equals(v);
            java.lang.reflect.Field f = v.getClass().getField(innerName);
            return f.getBoolean(v);
        } catch (Throwable ignored) {
            return false;
        }
    }

    /** modelId 不同就写；已写但模型没装配好则节流重试（SPM 模型是懒加载） */
    private void applyModel(AbstractClientPlayer player, String model) {
        try {
            Object opt = mGetCap.invoke(null, player);
            if (!(opt instanceof Optional)) return;
            Optional<?> o = (Optional<?>) opt;
            if (!o.isPresent()) return;

            Object cap = o.get();

            // ★ 渲染距离：超出就清掉模型（SPM 改回原版皮肤），省下 GPU。
            //   走回来时 applyModel 会重新 setModelId → 重建一次。
            int maxDist = renderDistance.get();
            if (maxDist > 0 && mClearModel != null) {
                double dist = player.distanceTo(mc.player);
                if (dist > maxDist) {
                    try {
                        Object ro0 = fRenderShape == null ? null : fRenderShape.get(cap);
                        if (ro0 != null) {
                            mClearModel.invoke(cap);
                            farCleared++;
                        }
                    } catch (Throwable ignored) {
                    }
                    return;
                }
            }

            boolean same = model.equals(mGetModelId.invoke(cap));
            boolean ready = Boolean.TRUE.equals(mIsReady.invoke(cap));
            boolean activeNow = Boolean.TRUE.equals(mIsActive.invoke(cap));
            if (lastActive && !activeNow) flickers++;
            lastActive = activeNow;

            // ★ 只要「ID 不对 / 模型没就绪 / 未激活」三者任一，立刻全量重建。
            //   不再降频：state 好时 updateRenderShape 内部会直接跳过（renderShape 已存在
            //   且 assembly 相同），所以重复调用几乎零开销；降频反而让假人一出视野就长时间原版。
            boolean broken = !same || !ready || !activeNow;
            if (broken) {
                mSetModelId.invoke(cap, model);   // 无条件：内部 refreshModel 会重建 renderShape
                if (mInitTex != null) {
                    String tex = effectiveTexture();
                    if (tex == null || tex.isBlank()) tex = "-";
                    mInitTex.invoke(cap, model, tex.trim());
                } else if (mMarkInit != null) {
                    mMarkInit.invoke(cap);
                }
                markCalls++;
                if (!Boolean.TRUE.equals(mIsActive.invoke(cap))) {
                    markFailed++;
                    try {
                        if (mInitField != null) mInitField.setBoolean(cap, true);
                        if (mSetForce != null) mSetForce.invoke(cap, false);
                    } catch (Throwable ignored2) {
                    }
                }
            }
            // ★ 修动画时间轴：假人的 currentTime 每 tick 被算成 partial（<1），
            //   导致动画每 50ms 从 0 重播（seekTime 0.36→0.92→0.00→0.84→0.00）。
            //   正常实体的 currentTime 是 tick 级（7000+），这里只在明显归零时顶上。
            try {
                if (mGetTracker != null && fCurrentTime != null) {
                    Object trk = mGetTracker.invoke(cap);
                    if (trk != null) {
                        float ct = fCurrentTime.getFloat(trk);
                        int tc = player.tickCount;
                        if (tc > 100 && ct < 1.0f) {
                            fCurrentTime.setFloat(trk, (float) tc);
                            timeFixes++;
                        }
                    }
                }
            } catch (Throwable ignored) {
            }

            // ★ 防重建兜底（tick 通道，20Hz）：把兜底产生的 isDefault=true 换成 false，
            //   并让 loaded 对齐，使 refreshModel 命中「一致 → 直接 return」。
            try {
                Object ro2 = fRenderShape == null ? null : fRenderShape.get(cap);
                if (ro2 != null && fWrapperIsDefault != null) {
                    boolean def = fWrapperIsDefault.getBoolean(ro2);
                    if (def && mWrapperCtor != null) {
                        Object ctx2 = fWrapperContext == null ? null : fWrapperContext.get(ro2);
                        Object nr = mWrapperCtor.newInstance(ctx2, false);
                        fRenderShape.set(cap, nr);
                        ro2 = nr;
                        defFixes++;
                    }
                    if (fLoaded != null) fLoaded.setBoolean(cap, fWrapperIsDefault.getBoolean(ro2));
                }
            } catch (Throwable ignored) {
            }
        } catch (Throwable ignored) {
            // 组件还没创建 / 模型 ID 无效 → 下个间隔再试，不刷屏、不崩游戏
        }
    }

    /**
     * 把目标模型 key 塞进 ClientModelManager.cpuReloadInFlight。
     *
     * 目的：SPM 的 GeoEntity.refreshModel() 在 getModelContext 返回 empty 时会走
     *   lambda$refreshModel$1，其中第一句是
     *   {@code if (isModelLoadPending(id) && hasRenderableModel()) return;}
     *   而 isModelLoadPending 的第一行就是 {@code cpuReloadInFlight.contains(key)}。
     *   只要这个 set 里有 key，取空时就会「保留现状」，
     *   不会再用本机模型兜底（updateRenderShape(local, isDefault=true)），
     *   也就不会每 tick 重建 renderShape → 不会反复 initAnimationControllers()。
     * 模型本身早已 resident，伪造「加载中」不影响渲染。
     */
    /**
     * 把 ClientModelManager.cpuReloadInFlight 整个换成「contains 恒 true」的代理 Set。
     *
     * 为什么不能只 add：SPM 的 finishPendingModelLoad() 会把 key 从 set 里 remove，
     *   我们每 tick add 也追不上它清的节奏（实测 rs 仍在变）。
     *   换成代理对象后，无论谁 remove 都无效，isModelLoadPending() 恒 true。
     *
     * 效果：GeoEntity.refreshModel() 在 getModelContext 取空时命中
     *   {@code if (isModelLoadPending(id) && hasRenderableModel()) return;}
     *   → 保留现有 renderShape，不再用本机模型兜底 → 不再重建 → 不再重置动画。
     *
     * 代价：SPM 认为模型一直在加载，换模型需要重开模块（onDeactivate 不还原，重启游戏即可）。
     */
    private static void installAlwaysPending(String model) {
        if (pendingInstalled || fCpuReload == null) return;
        try {
            Object cur = fCpuReload.get(null);
            if (cur == null || cur instanceof AlwaysPendingSet) {
                pendingInstalled = true;
                return;
            }
            sun.misc.Unsafe u = unsafely();
            if (u == null) return;
            Object base = u.staticFieldBase(fCpuReload);
            long off = u.staticFieldOffset(fCpuReload);
            originalPendingSet = cur;
            u.putObject(base, off, new AlwaysPendingSet());
            pendingInstalled = true;
            System.out.println("[sanrFPM] cpuReloadInFlight replaced with AlwaysPendingSet");
        } catch (Throwable t) {
            System.out.println("[sanrFPM] installAlwaysPending failed: " + t);
        }
    }

    /** 把 cpuReloadInFlight 换回原始 Set（模块关闭时调用） */
    private static void restorePendingSet() {
        if (!pendingInstalled || originalPendingSet == null || fCpuReload == null) return;
        try {
            sun.misc.Unsafe u = unsafely();
            if (u == null) return;
            Object base = u.staticFieldBase(fCpuReload);
            long off = u.staticFieldOffset(fCpuReload);
            u.putObject(base, off, originalPendingSet);
            pendingInstalled = false;
            originalPendingSet = null;
        } catch (Throwable ignored) {
        }
    }

    private static sun.misc.Unsafe unsafely() {        try {
            java.lang.reflect.Field f = sun.misc.Unsafe.class.getDeclaredField("theUnsafe");
            f.setAccessible(true);
            return (sun.misc.Unsafe) f.get(null);
        } catch (Throwable t) {
            return null;
        }
    }

    /** contains 恒 true、add/remove 全部无操作的 Set */
    private static final class AlwaysPendingSet extends java.util.AbstractSet<String> {
        @Override public boolean contains(Object o) { return o != null; }
        @Override public java.util.Iterator<String> iterator() { return java.util.Collections.emptyIterator(); }
        @Override public int size() { return 0; }
        @Override public boolean add(String s) { return false; }
        @Override public boolean remove(Object o) { return false; }
    }

    @SuppressWarnings("unchecked")
    private static void markLoadPendingLegacy(String model) {
        if (fCpuReload == null || mCanonical == null) return;
        try {
            Object keyObj = mCanonical.invoke(null, model);
            if (!(keyObj instanceof String)) return;
            Object setObj = fCpuReload.get(null);
            if (!(setObj instanceof Set)) return;
            Set<String> set = (Set<String>) setObj;
            if (!set.contains(keyObj)) set.add((String) keyObj);
        } catch (Throwable ignored) {
        }
    }

    /** 若 map 里是 LazyModelAssembly，就请求真实装配体并写回，让它变成常驻 */
    private static void promoteIfLazy(String model) {
        if (mGetAssemblies == null || mCanonical == null || mRequestReal == null) return;
        try {
            Object mapObj = mGetAssemblies.invoke(null);
            if (!(mapObj instanceof Map)) return;
            @SuppressWarnings("unchecked")
            Map<String, Object> map = (Map<String, Object>) mapObj;

            Object key = mCanonical.invoke(null, model);
            if (!(key instanceof String)) return;

            Object a = map.get(key);
            if (a == null) return;
            if (!a.getClass().getName().endsWith("LazyModelAssembly")) {
                // 已是真实体：确认常驻
                if (mIsResident != null && !Boolean.TRUE.equals(mIsResident.invoke(a))) {
                    Object real = mRequestReal.invoke(a);   // 真实体一般没有该方法，会抛，忽略
                    if (real != null && real != a) map.put((String) key, real);
                }
                return;
            }
            Object real = mRequestReal.invoke(a);
            if (real != null && real != a) {
                map.put((String) key, real);
                lifted++;
            }
        } catch (Throwable ignored) {
        }
    }

    /** 5 秒一次的心跳：只报第一条被匹配到的假人状态 + 累计闪烁次数 */
    private void beat(String model) {
        try {
            for (AbstractClientPlayer p : mc.level.players()) {
                if (p == mc.player) continue;
                Object opt = mGetCap.invoke(null, p);
                Object cap = (opt instanceof Optional) ? ((Optional<?>) opt).orElse(null) : null;
                if (cap == null) continue;
                Object id = mGetModelId.invoke(cap);
                Object ready = mIsReady.invoke(cap);
                Object active = mIsActive.invoke(cap);
                Object renderable = mHasRenderable.invoke(cap);
                Optional<?> ctx = (Optional<?>) mGetContext.invoke(null, model);
                String cls = "-";
                try {
                    Object mapObj = mGetAssemblies.invoke(null);
                    Object key = mCanonical.invoke(null, model);
                    if (mapObj instanceof Map) {
                        Object a = ((Map<?, ?>) mapObj).get(key);
                        if (a != null) cls = a.getClass().getSimpleName();
                    }
                } catch (Throwable ignored) {
                }
                String detail = "";
                String lazy = "-";
                try {
                    Object mapObj = mGetAssemblies.invoke(null);
                    Object key = mCanonical.invoke(null, model);
                    if (mapObj instanceof Map) {
                        Object a = ((Map<?, ?>) mapObj).get(key);
                        if (a != null) {
                            detail = " resident=" + mIsResident.invoke(a)
                                   + " expr=" + (mGetExpr.invoke(a) != null)
                                   + " bundle=" + (mGetBundle.invoke(a) != null);
                        }
                    }
                    if (mLastLazy != null) lazy = String.valueOf(mLastLazy.get(null));
                } catch (Throwable ignored) {
                }
                int asm = 0, rs = 0;
                float spd = 0f, pos = 0f, seek = 0f;
                boolean hrs = false;
                try {
                    Object ao = fModelAssembly == null ? null : fModelAssembly.get(cap);
                    Object ro = fRenderShape == null ? null : fRenderShape.get(cap);
                    asm = ao == null ? 0 : System.identityHashCode(ao);
                    rs = ro == null ? 0 : System.identityHashCode(ro);
                    if (fWalkSpeed != null) spd = fWalkSpeed.getFloat(cap);
                    if (fWalkPos != null) pos = fWalkPos.getFloat(cap);
                    if (fSeekTime != null) seek = fSeekTime.getFloat(cap);
                    if (fHasRenderState != null) hrs = fHasRenderState.getBoolean(cap);
                } catch (Throwable ignored) {
                }
                boolean pend = false;
                try {
                    pend = Boolean.TRUE.equals(mIsPending.invoke(null, model));
                } catch (Throwable ignored) {
                }
                info("心跳 %s | ready=%s active=%s renderable=%s 装配=%s 类型=%s 提升=%d 闪烁=%d%s lazyMode=%s | asm=%d rs=%d wSpd=%.3f wPos=%.2f hasRS=%s | pend=%s defFix=%d timeFix=%d | seek=%.3f rst=%d clr=%d far=%d | tc=%d",
                    p.getScoreboardName(), ready, active, renderable, ctx.isPresent(), cls, lifted, flickers, detail, lazy,
                    asm, rs, spd, pos, hrs, pend, defFixes,
                    timeFixes, seek, SpmDiag.resetCount, SpmDiag.skippedClears, farCleared, p.tickCount);
                return;
            }
        } catch (Throwable ignored) {
        }
    }

    /** 一次性的排查信息：谁被匹配到、能力对象有没有、模型装配了没 */
    private void dump(String model) {
        try {
            int shown = 0;
            info("排查 | 视野玩家 %d 个", mc.level.players().size());
            for (AbstractClientPlayer p : mc.level.players()) {
                if (shown >= 8) break;
                shown++;
                if (p == mc.player) {
                    info(" - %s（自己，跳过）", p.getScoreboardName());
                    continue;
                }
                try {
                    Object opt = mGetCap.invoke(null, p);
                    Object cap = (opt instanceof Optional) ? ((Optional<?>) opt).orElse(null) : null;
                    Object id = cap == null ? "-" : mGetModelId.invoke(cap);
                    Object ready = cap == null ? "-" : mIsReady.invoke(cap);
                    Object active = cap == null ? "-" : mIsActive.invoke(cap);
                    Object renderable = cap == null ? "-" : mHasRenderable.invoke(cap);
                    info(" - %s | cap=%s | id=%s | ready=%s | active=%s | renderable=%s",
                        p.getScoreboardName(), cap != null, id, ready, active, renderable);
                } catch (Throwable t) {
                    info(" - %s | 反射失败 %s", p.getScoreboardName(), t);
                }
            }
            try {
                Set<?> ids = (Set<?>) mGetAvailable.invoke(null);
                Optional<?> ctx = (Optional<?>) mGetContext.invoke(null, model);
                Object pending = "-";
                try { pending = mIsPending.invoke(null, model); } catch (Throwable ignored) {
                }
                info("排查 | 本地模型=%d 个 | 含目标=%s | 已装配=%s | 加载中=%s",
                    ids.size(), ids.contains(model), ctx.isPresent(), pending);
                info("排查 | 补标记 %d 次，仍 active=false 的 %d 次", markCalls, markFailed);
            } catch (Throwable t) {
                info("排查 | 模型信息读取失败 %s", t);
            }
        } catch (Throwable t) {
            info("排查失败: %s", t);
        }
    }
}
