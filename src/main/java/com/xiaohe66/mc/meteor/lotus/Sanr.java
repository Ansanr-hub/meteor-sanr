/*
 * sanr —— 额外添加的模块独立成一个 addon
 */
package com.xiaohe66.mc.meteor.lotus;

import meteordevelopment.meteorclient.addons.MeteorAddon;
import meteordevelopment.meteorclient.systems.modules.Category;
import meteordevelopment.meteorclient.systems.modules.Modules;
import meteordevelopment.meteorclient.utils.player.ChatUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * 「sanr」addon：把额外添加的模块从 Lotus 里拆出来独立发布。
 *
 * <p>自带分类 {@link #SANR}，模块挂在它下面。
 * 类仍在 {@code com.xiaohe66.mc.meteor.lotus} 包里（避免源码大改），
 * 但这个 jar 的 mod id 是独立的。
 */
public class Sanr extends MeteorAddon {

    private static final Logger LOG = LoggerFactory.getLogger(Sanr.class);

    /** sanr 的分类 —— 模块都挂在它下面 */
    public static final Category SANR = new Category("Sanr");

    /** 界面「From:」那一行显示的名字 */
    private static final String ADDON_NAME = "Sanr";

    /**
     * 归属本 addon 的模块类名。
     *
     * <p>⚠️ 必须和上面 {@code modules.add(...)} 的列表保持一致。
     * 新增模块时两处都要加。
     */
    private static final java.util.Set<String> OUR_MODULES = java.util.Set.of(
        "GuiBlur", "AutoEat", "FastHunger", "AntiMisclick",
        "ChunkBorders", "FakeFps", "ForceSprint", "AutoRefillFirework",
        "AutoRefillTotem", "MusicPlayer", "MiniHudTweaks",
        "Keystrokes", "DynamicIsland", "HideArmor", "SoundMute", "BlockOutline",
        "MemoryOptimizer", "ItemDisplay", "HitSound", "HandOverlay",
        "NoFlightInertia", "FreeCameraBodyMove", "DetailArmorBar", "HardcoreHearts", "SprintDisplay", "FpsDisplay", "FakePlayerModel", "Tutorial", "HudEditor",
        "LogControl", "WinKeyBlocker", "AutoSaveConfig", "ForceTabList",
        "BeBridge", "BetterSlab", "ElytraSqueeze", "ForceSweep");

    /**
     * 分类必须在加模块之前注册 —— Meteor 的 {@code Modules.add} 会检查
     * 「模块的分类是否已注册」，没注册就抛
     * {@code Modules.addModule - Module's category was not registered.}
     * 所以这里必须实现 onRegisterCategories()。
     */
    /**
     * 把本 addon 的模块「认领」回来，让界面显示 {@code From: Ansanr}。
     *
     * <h2>为什么需要这一步</h2>
     * Meteor 在 {@code Module} 的构造器里按**包名前缀**自动匹配 addon：
     * <pre>
     *   for (MeteorAddon a : MeteorAddons.get()) {
     *       if (this.getClass().getName().startsWith(a.getPackage())) {
     *           this.addon = a;      // 第一个命中的就赢
     *           return;
     *       }
     *   }
     * </pre>
     * 而本 addon 的类**和 Lotus 在同一个包**里（{@code com.xiaohe66.mc.meteor.lotus}），
     * {@code getPackage()} 也返回同一个包名 —— Lotus 先被遍历到，就赢了，
     * 于是界面上所有模块都显示 {@code From: Lotus}。
     *
     * <p>把模块搬到独立包是最彻底的解法，但要改几十个文件、风险高。
     * 这里改用最小改动：注册完成后，用反射把 {@code Module.addon} 改指自己。
     * {@code addon} 虽然是 {@code final} 实例字段，但反射修改在 Java 17+ 仍然可行
     * （record / hidden class 才禁止）。失败也只是显示成原来的样子，不影响功能。
     */
    private meteordevelopment.meteorclient.systems.modules.Module chatBarInstance;

    private void claimModules() {
        java.lang.reflect.Field f;
        try {
            f = meteordevelopment.meteorclient.systems.modules.Module.class
                .getDeclaredField("addon");
            f.setAccessible(true);
        }
        catch (Throwable t) {
            LOG.warn("认领模块失败（反射拿不到 addon 字段）: {}", String.valueOf(t));
            return;
        }

        // ★ addon 是 final：JDK 17+ 的 Field.set 对 final 字段会抛异常（静默失败），
        //   改用 sun.misc.Unsafe.objectFieldOffset + putObject 直接改内存。
        Object unsafe;
        long off;
        try {
            Class<?> uc = Class.forName("sun.misc.Unsafe");
            java.lang.reflect.Field uf = uc.getDeclaredField("theUnsafe");
            uf.setAccessible(true);
            unsafe = uf.get(null);
            off = (Long) uc.getMethod("objectFieldOffset", java.lang.reflect.Field.class)
                .invoke(unsafe, f);
        }
        catch (Throwable t) {
            LOG.warn("认领模块失败（Unsafe 不可用）: {}", String.valueOf(t));
            return;
        }

        int n = 0;
        try {
            var putObject = unsafe.getClass()
                .getMethod("putObject", Object.class, long.class, Object.class);
            for (meteordevelopment.meteorclient.systems.modules.Module m
                    : Modules.get().getAll()) {
                if (!OUR_MODULES.contains(m.getClass().getSimpleName())) continue;
                try {
                    putObject.invoke(unsafe, m, off, this);
                    n++;
                }
                catch (Throwable ignored) {
                }
            }
            // 兜底：ChatBar 直接认领（防止遍历漏掉/名字匹配失败）
            if (this.chatBarInstance != null) {
                try {
                    putObject.invoke(unsafe, this.chatBarInstance, off, this);
                    n++;
                }
                catch (Throwable ignored) {
                }
            }
        }
        catch (Throwable t) {
            LOG.warn("遍历模块失败: {}", String.valueOf(t));
        }
        LOG.info("已认领 {} 个模块 → From: {}", n, ADDON_NAME);
    }

    /**
     * ★ Meteor 的标题界面 credit 只有「声明了 GitHub 仓库 + commit」时才可点
     * （点开是 CommitsScreen 看提交记录）。这里声明一下让它变成可点，
     * 再由 TitleScreenCreditsMixin 换成自己的彩蛋小窗。
     *
     * getCommit() 故意返回占位符 "${commit}"：
     * CommitsScreen 见到它直接当 404，不会真的去请求网络。
     */
    @Override
    public meteordevelopment.meteorclient.addons.GithubRepo getRepo() {
        return new meteordevelopment.meteorclient.addons.GithubRepo("Ansanr", "sanr");
    }

    @Override
    public String getCommit() {
        return "${commit}";
    }

    @Override
    public void onRegisterCategories() {
        Modules.registerCategory(SANR);
    }

    @Override
    public void onInitialize() {
        LOG.info("Initializing Sanr");

        // 界面上「From: xxx」显示的就是 addon.name
        this.name = ADDON_NAME;

        // ★ 版本号来自 fabric.mod.json（打包时由 lotus_audit/sanr_version.py 生成）
        //   格式 x.y.z（手改常量），名字里带构建日期，例如 1.3.0 / Sanr v1.3.0 · 2026-11-02
        var meta = net.fabricmc.loader.api.FabricLoader.getInstance()
            .getModContainer("sanr")
            .map(c -> c.getMetadata());
        String ver = meta.map(m -> m.getVersion().getFriendlyString()).orElse("?");
        String modName = meta.map(m -> m.getName()).orElse("Sanr");
        LOG.info("Sanr version " + ver + " / " + modName);

        // 与 Lotus 同一风格的「已加载」提示。
        // 注意：Lotus 那条带【免费】标签（xiaohe66 的文案），
        // 这里按用户要求【不带】——自己的东西自己定义标签。
        ChatUtils.warning("已加载彗星插件" + modName + ", Ansanr出品");

        Modules modules = Modules.get();
        modules.add(new GuiBlur());
        modules.add(new AutoEat());
        modules.add(new FastHunger());
        modules.add(new AntiMisclick());
        modules.add(new ChunkBorders());
        modules.add(new FakeFps());
        modules.add(new ForceSprint());
        modules.add(new NoFlightInertia());
        modules.add(new FreeCameraBodyMove());
        modules.add(new DetailArmorBar());
        modules.add(new HardcoreHearts());
        modules.add(new SprintDisplay());
        modules.add(new FpsDisplay());
        modules.add(new FakePlayerModel());
        modules.add(new Tutorial());
        modules.add(new HudEditor());
        chatBarInstance = new ChatBar();
        modules.add(chatBarInstance);
        modules.add(new LogControl());
        modules.add(new AutoRefillFirework());
        modules.add(new AutoRefillTotem());
        modules.add(new MusicPlayer());
        modules.add(new MiniHudTweaks());
        modules.add(new Keystrokes());
        modules.add(new DynamicIsland());
        modules.add(new HideArmor());
        modules.add(new SoundMute());
        modules.add(new BlockOutline());
        modules.add(new MemoryOptimizer());
        modules.add(new ItemDisplay());
        modules.add(new HitSound());
        modules.add(new HandOverlay());
        modules.add(new WinKeyBlocker());
        modules.add(new AutoSaveConfig());
        modules.add(new ForceTabList());
        modules.add(new BeBridge());
        modules.add(new BetterSlab());
        modules.add(new ElytraSqueeze());
        modules.add(new ForceSweep());
        // ★ 认领：把上面这些模块的 addon 指回 Sanr（见 claimModules）
        claimModules();

        // ★★ 订阅【全局歌词渲染路由】——
        //   它不依赖模块激活状态，只要装了 Sanr 就会渲染歌词。
        try {
            meteordevelopment.meteorclient.MeteorClient.EVENT_BUS.subscribe(
                new LyricsGlobal());
            System.out.println("[sanr] 已订阅全局歌词渲染");
        }
        catch (Throwable t) {
            System.out.println("[sanr] 订阅全局歌词渲染失败: " + t);
        }

        // ★★ 订阅【隐藏盔甲值 ← 音乐播放器】的全局同步 ——
        //   同样不依赖模块激活状态：HideArmor 未激活时也要能被音乐打开。
        try {
            meteordevelopment.meteorclient.MeteorClient.EVENT_BUS.subscribe(
                new HideArmorSync());
            System.out.println("[sanr] 已订阅隐藏盔甲联动");
        }
        catch (Throwable t) {
            System.out.println("[sanr] 订阅隐藏盔甲联动失败: " + t);
        }
    }

    @Override
    public String getPackage() {
        return "com.xiaohe66.mc.meteor.lotus";
    }
}
