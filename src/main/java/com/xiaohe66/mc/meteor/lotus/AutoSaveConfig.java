/*
 * sanr：配置自动保存
 */
package com.xiaohe66.mc.meteor.lotus;

import meteordevelopment.meteorclient.events.game.GameLeftEvent;
import meteordevelopment.meteorclient.events.meteor.ActiveModulesChangedEvent;
import meteordevelopment.meteorclient.events.world.TickEvent;
import meteordevelopment.meteorclient.settings.BoolSetting;
import meteordevelopment.meteorclient.settings.IntSetting;
import meteordevelopment.meteorclient.settings.Setting;
import meteordevelopment.meteorclient.systems.Systems;
import meteordevelopment.meteorclient.systems.config.Config;
import meteordevelopment.meteorclient.systems.modules.Module;
import meteordevelopment.orbit.EventHandler;

/**
 * 配置自动保存 —— 定时/变化/退出时保存 Meteor 配置，直接关游戏也不丢设置。
 *
 * <h2>为什么需要</h2>
 * Meteor 只在正常退出时保存配置；用启动器直接关、崩游戏、或者进程被杀，
 * 这局改过的模块开关/设置就全丢了，下次要重新搞。
 *
 * <h2>做法</h2>
 * 三个时机各存一次（写盘是小 JSON，几毫秒）：
 * <ul>
 *   <li>定时：每 N 秒一次（兜底，N 可调，0 = 关）</li>
 *   <li>任何模块开关变化时立刻存（{@link ActiveModulesChangedEvent}）</li>
 *   <li>退出世界/断线时存（{@link GameLeftEvent}）</li>
 * </ul>
 * 都走 {@code Systems.get(Config.class).save()}，和 Meteor 自己退出时保存完全同一条路。
 */
public class AutoSaveConfig extends Module {

    /** 供「立即保存」按钮的 lambda 用 */
    private static AutoSaveConfig INSTANCE;

    /** 总开关：关掉就暂停一切自动保存（只剩「立即保存」按钮） */
    public final Setting<Boolean> enabled = new BoolSetting.Builder()
        .name("启用自动保存")
        .description("关：暂停所有自动保存（定时/开关变化/退出世界/游戏关闭），只留手动「保存」按钮。")
        .defaultValue(true)
        .build();

    /** 保存间隔（秒），0 = 不定时 */
    public final Setting<Integer> interval = new IntSetting.Builder()
        .name("保存间隔")
        .description("每隔多少秒自动保存一次配置。\n0 = 不定时，只在开关变化/退出界面/退出世界时保存。")
        .defaultValue(5)
        .range(0, 600)
        .sliderRange(0, 120)
        .build();

    /** 模块开关变化时保存 */
    public final Setting<Boolean> onChange = new BoolSetting.Builder()
        .name("开关变化时保存")
        .description("任何模块开/关后立刻保存一次。")
        .defaultValue(true)
        .build();

    /** 退出世界/断线时保存 */
    public final Setting<Boolean> onLeave = new BoolSetting.Builder()
        .name("退出世界时保存")
        .description("退出世界或断开服务器时保存一次。")
        .defaultValue(true)
        .build();

    /** 游戏直接退出（点 X / 启动器关闭）时保存 */
    public final Setting<Boolean> onExit = new BoolSetting.Builder()
        .name("游戏关闭时保存")
        .description("游戏直接退出（点窗口 X、启动器关闭）时保存一次。\n"
            + "崩游戏（进程直接死）走不到这条路，靠定时保存兜底。")
        .defaultValue(true)
        .build();

    /** 手动按钮：按一下立刻保存 */
    public final Setting<Boolean> saveNowBtn = new ButtonSetting(
        "立即保存", "按一下立刻保存一次配置。", "保存", () -> {
            if (INSTANCE != null) INSTANCE.saveNow(true);
        });

    /** 手动按钮：直接备份（复制到 sanr-backup，覆盖上次） */
    public final Setting<Boolean> backupFlatBtn = new ButtonSetting(
        "直接备份", "把当前配置复制一份到 sanr-backup 目录（覆盖上次直接备份）。", "备份", () -> {
            if (INSTANCE != null) INSTANCE.backupFlat();
        });

    /** 手动按钮：压缩备份（zip，带时间戳，保留历史） */
    public final Setting<Boolean> backupZipBtn = new ButtonSetting(
        "压缩备份", "把当前配置打包成 zip（带时间戳，保留历史）。", "压缩备份", () -> {
            if (INSTANCE != null) INSTANCE.backupZip();
        });

    /** 手动按钮：一键还原最近一次备份（直接备份或压缩备份，按时间自动挑最新） */
    public final Setting<Boolean> restoreBtn = new ButtonSetting(
        "还原上次备份", "还原最近一次备份（直接备份或压缩备份，自动挑最新的）。\n还原后重启游戏生效。", "还原", () -> {
            if (INSTANCE != null) INSTANCE.restoreLatest();
        });

    /** 手动按钮：打开备份文件夹 */
    public final Setting<Boolean> openBackupBtn = new ButtonSetting(
        "打开备份文件夹", "在资源管理器里打开 sanr-backup 目录（可以手动拷走/挑备份）。", "打开", () -> {
            if (INSTANCE != null) INSTANCE.openBackupFolder();
        });

    private long lastSaveMs = 0L;

    public AutoSaveConfig() {
        super(Sanr.SANR, "配置自动保存", "定时保存 Meteor 配置——直接关游戏也不会丢设置。");

        INSTANCE = this;

        var sg = this.settings.getDefaultGroup();
        sg.add((Setting) enabled);
        sg.add((Setting) interval);
        sg.add((Setting) onChange);
        sg.add((Setting) onLeave);
        sg.add((Setting) onExit);
        sg.add((Setting) saveNowBtn);
        sg.add((Setting) backupFlatBtn);
        sg.add((Setting) backupZipBtn);
        sg.add((Setting) restoreBtn);
        sg.add((Setting) openBackupBtn);
    }

    /** 供 MinecraftCloseMixin 调用：游戏退出时按设置决定要不要保存 */
    public static void saveOnExit() {
        AutoSaveConfig m = INSTANCE;
        if (m != null && m.isActive() && m.enabled.get() && m.onExit.get()) m.saveNow(true);
    }

    private void saveNow() {
        saveNow(false);
    }

    /**
     * @param force true = 忽略节流（手动保存 / 退出游戏 / 离开世界 / 模块关闭）
     *
     * <p>★ 节流（2 秒）用于「界面关闭」和「模块开关变化」这类高频触发点：
     * Meteor 的每个 GUI 子界面关闭都会调这里，而 {@code Systems.save()} 是
     * 全量序列化（200+ 模块 × 所有设置 + 写盘），设置里来回点会反复全量写。
     */
    private void saveNow(boolean force) {
        long now = System.currentTimeMillis();
        if (!force && now - this.lastSaveMs < 2000L) return;
        try {
            Systems.save();
            this.lastSaveMs = now;
        }
        catch (Throwable t) {
            // 保存失败绝不影响游戏，但留一行日志方便排查
            System.out.println("[sanr 配置] 保存失败: " + t);
        }
    }

    /** 关闭 Meteor 界面时调用（Screen.removed 注入）—— 改完设置随手关界面就落盘 */
    public static void onGuiClosed(Object screen) {
        AutoSaveConfig m = INSTANCE;
        if (m == null || !m.isActive() || !m.enabled.get()) return;
        String n = screen.getClass().getName();
        if (n.startsWith("meteordevelopment.meteorclient.gui")) m.saveNow();
    }

    // ---------------------------------------------------------------- 备份

    private static java.io.File configDir() {
        return meteordevelopment.meteorclient.MeteorClient.FOLDER;
    }

    private static java.io.File backupDir() {
        var d = new java.io.File(configDir(), "sanr-backup");
        if (!d.exists()) d.mkdirs();
        return d;
    }

    private static boolean isCfg(String n) {
        return n.endsWith(".json") || n.endsWith(".nbt");
    }

    /** 直接备份：当前配置复制到 sanr-backup（覆盖上次直接备份） */
    private void backupFlat() {
        try {
            var dst = backupDir();
            int n = 0;
            var files = configDir().listFiles();
            if (files != null) for (var f : files) {
                if (!f.isFile() || !isCfg(f.getName())) continue;
                java.nio.file.Files.copy(f.toPath(), new java.io.File(dst, f.getName()).toPath(),
                    java.nio.file.StandardCopyOption.REPLACE_EXISTING);
                n++;
            }
            info("§7[配置] §a已备份 %d 个文件 → %s", n, dst.getAbsolutePath());
        }
        catch (Throwable t) {
            info("§7[配置] §c直接备份失败: %s", t);
        }
    }

    /** 压缩备份：打包成带时间戳的 zip（保留历史） */
    private void backupZip() {
        try {
            var dst = backupDir();
            String ts = new java.text.SimpleDateFormat("yyyyMMdd-HHmmss", java.util.Locale.ROOT)
                .format(new java.util.Date());
            var zip = new java.io.File(dst, "config-" + ts + ".zip");
            int n = 0;
            try (var zos = new java.util.zip.ZipOutputStream(new java.io.FileOutputStream(zip))) {
                var files = configDir().listFiles();
                if (files != null) for (var f : files) {
                    if (!f.isFile() || !isCfg(f.getName())) continue;
                    zos.putNextEntry(new java.util.zip.ZipEntry(f.getName()));
                    java.nio.file.Files.copy(f.toPath(), zos);
                    zos.closeEntry();
                    n++;
                }
            }
            info("§7[配置] §a压缩备份 %d 个文件 → %s", n, zip.getName());
        }
        catch (Throwable t) {
            info("§7[配置] §c压缩备份失败: %s", t);
        }
    }

    /** 一键还原上次的直接备份 */
    private void restoreFlat() {
        try {
            var src = backupDir();
            int n = 0;
            var files = src.listFiles();
            if (files != null) for (var f : files) {
                if (!f.isFile() || !isCfg(f.getName())) continue;
                java.nio.file.Files.copy(f.toPath(), new java.io.File(configDir(), f.getName()).toPath(),
                    java.nio.file.StandardCopyOption.REPLACE_EXISTING);
                n++;
            }
            if (n == 0) {
                info("§7[配置] §c没有可还原的备份（先点「备份」）");
                return;
            }
            info("§7[配置] §a已还原 %d 个文件 —— 重启游戏生效", n);
        }
        catch (Throwable t) {
            info("§7[配置] §c还原失败: %s", t);
        }
    }

    /**
     * 还原最近一次备份：直接备份文件 和 压缩包 按修改时间比，最新的那份。
     * （点「备份」更新直接备份、点「压缩备份」生成新 zip —— 谁最后点还原谁）
     */
    private void restoreLatest() {
        try {
            var dir = backupDir();
            java.io.File newestZip = null;
            long newestZipMs = -1L;
            long newestFlatMs = -1L;
            var files = dir.listFiles();
            if (files != null) for (var f : files) {
                if (!f.isFile()) continue;
                if (f.getName().endsWith(".zip")) {
                    if (f.lastModified() > newestZipMs) {
                        newestZipMs = f.lastModified();
                        newestZip = f;
                    }
                }
                else if (isCfg(f.getName())) {
                    if (f.lastModified() > newestFlatMs) newestFlatMs = f.lastModified();
                }
            }
            if (newestFlatMs < 0 && newestZip == null) {
                info("§7[配置] §c备份文件夹是空的（先点「备份」或「压缩备份」）");
                return;
            }
            if (newestFlatMs >= newestZipMs) {
                restoreFlat();
                return;
            }
            // 解压最新 zip 回配置目录
            int n = 0;
            try (var zis = new java.util.zip.ZipInputStream(new java.io.FileInputStream(newestZip))) {
                java.util.zip.ZipEntry e;
                while ((e = zis.getNextEntry()) != null) {
                    String name = new java.io.File(e.getName()).getName();   // 只取文件名，防路径穿越
                    if (e.isDirectory() || !isCfg(name)) continue;
                    java.nio.file.Files.copy(zis,
                        new java.io.File(configDir(), name).toPath(),
                        java.nio.file.StandardCopyOption.REPLACE_EXISTING);
                    n++;
                }
            }
            info("§7[配置] §a已从 %s 还原 %d 个文件 —— 重启游戏生效", newestZip.getName(), n);
        }
        catch (Throwable t) {
            info("§7[配置] §c还原失败: %s", t);
        }
    }

    /** 打开备份文件夹（资源管理器） */
    private void openBackupFolder() {
        try {
            java.awt.Desktop.getDesktop().open(backupDir());
        }
        catch (Throwable t) {
            info("§7[配置] §c打开备份文件夹失败: %s", t);
        }
    }

    /**
     * ★ 必须订阅 TickEvent.Post，不能订阅基类 TickEvent。
     * orbit 0.2.4 的 EventBus.post() 是 {@code listenerMap.get(event.getClass())}——
     * 按事件对象的**精确类**查监听器，不遍历父类。发布的是 TickEvent.Post 实例，
     * 订阅基类的监听器永远收不到 → 定时保存形同虚设（这就是"有时候好像没用"的原因）。
     */
    @EventHandler
    private void onTick(TickEvent.Post event) {
        if (!this.enabled.get()) return;
        int sec = this.interval.get();
        if (sec <= 0) return;
        if (System.currentTimeMillis() - this.lastSaveMs >= sec * 1000L) saveNow();
    }

    @EventHandler
    private void onModulesChanged(ActiveModulesChangedEvent event) {
        // ★ 用 force：模块开关是低频事件，节流会吞掉连续开关里的后几次
        if (this.enabled.get() && this.onChange.get()) saveNow(true);
    }

    @EventHandler
    private void onGameLeft(GameLeftEvent event) {
        if (this.enabled.get() && this.onLeave.get()) saveNow(true);
    }

    @Override
    public void onActivate() {
        this.lastSaveMs = System.currentTimeMillis();
    }

    @Override
    public void onDeactivate() {
        saveNow(true);
    }
}
