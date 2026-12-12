package com.xiaohe66.mc.meteor.lotus;

import meteordevelopment.meteorclient.settings.BoolSetting;
import meteordevelopment.meteorclient.settings.IntSetting;
import meteordevelopment.meteorclient.settings.Setting;
import meteordevelopment.meteorclient.settings.SettingGroup;
import meteordevelopment.meteorclient.settings.StringListSetting;
import meteordevelopment.meteorclient.systems.modules.Module;

import java.io.File;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * 「日志管理」模块 —— 一键开关本插件的日志、限流、清归档。
 *
 * <h2>为什么需要</h2>
 * 本插件三十多个类都在打 {@code System.out.println("[sanr ...]")}。
 * 平时无所谓，但排查问题时可能一秒几十条，而日志落在<b>机械盘</b>上、每条都 flush，
 * 就会反过来拖帧。这个模块给三件事：
 *
 * <ol>
 *   <li><b>输出日志</b>：一键静音/恢复（只影响 {@code [sanr} 前缀，其它 mod 不受影响，聊天提示也不受影响）</li>
 *   <li><b>每秒最多</b>：限流，超出的丢掉并在下一秒汇总一行「省略了多少条」——防止某个 bug 每帧刷屏</li>
 *   <li><b>清理日志</b>：删掉 {@code logs} 里的 {@code *.log.gz} 归档。为防止手滑，
 *       第一次点只提示，<b>再点一次</b>才真删（8 秒内有效，按钮文字也会变成「点第二次确认」）</li>
 * </ol>
 *
 * <p>目录是<b>自动识别</b>的：直接用当前实例的 {@code gameDirectory}，所以换整合包/换版本也不用改。
 */
public class LogControl extends Module {

    private final SettingGroup sgMain;
    private final SettingGroup sgRecent;

    /** 第一次点「清理日志」的时间戳；0 = 没在等待确认 */
    private long clearArmedAt = 0L;

    public final Setting<Boolean> logEnabled = new BoolSetting.Builder()
        .name("输出日志")
        .description("关掉后本插件所有以 [sanr 开头的日志都不再写进 latest.log。\n"
            + "其它 mod 的日志、以及聊天栏提示都不受影响。")
        .defaultValue(true)
        .onChanged(v -> SanrLog.setEnabled(v))
        .build();

    public final Setting<Boolean> verboseLog = new BoolSetting.Builder()
        .name("详细日志")
        .description("打开后每 10 秒会写一条性能统计（视频节拍 / 音乐耗时 / 假人渲染）。\n"
            + "默认关：日志里只留事件和报错，不刷屏。排查卡顿时再开。")
        .defaultValue(false)
        .onChanged(v -> SanrLog.debugLog = v)
        .build();

    public final Setting<Integer> maxPerSec = new IntSetting.Builder()
        .name("每秒最多")
        .description("每秒最多写多少条本插件日志，超出的丢弃，下一秒会在日志里补一行「省略了 N 行」。\n"
            + "0 = 不限。默认 5 —— 正常运行时一秒远到不了 5 条，只有出 bug 时才拦得住。")
        .defaultValue(5)
        .range(0, 200)
        .sliderRange(0, 50)
        .onChanged(v -> SanrLog.setMaxPerSec(v))
        .build();

    /** 只读：告诉你日志到底在哪 */
    public final ButtonSetting btnWhere = new ButtonSetting(
        "日志在哪",
        "在聊天栏显示出当前实例的目录、日志目录、以及可清理的归档有多少。"
            + "（目录是自动识别的，跟着你现在玩的实例走）",
        "查看位置",
        () -> {
            File logs = logDir();
            info("§7[日志] §f实例目录：§e%s", mc.gameDirectory.getAbsolutePath());
            info("§7[日志] §f日志目录：§e%s", logs.getAbsolutePath());
            info("§7[日志] §f可清理归档：§e%d§f 个，共 §e%.1f MB",
                countArchives(logs), archiveBytes(logs) / 1048576.0);
        });

    public final ButtonSetting btnOpen = new ButtonSetting(
        "打开日志文件夹",
        "用系统的文件管理器打开日志目录（不存在会自动建好）。",
        "打开文件夹",
        () -> {
            try {
                File logs = logDir();
                if (!logs.isDirectory()) logs.mkdirs();
                // Windows 资源管理器
                java.awt.Desktop.getDesktop().open(logs);
            }
            catch (Throwable t) {
                info("§7[日志] §c打开文件夹失败: %s", t);
            }
        });

    /** 清理：两次点击确认，按钮文字会跟着变 */
    public final ButtonSetting btnClear = ButtonSetting.dynamic(
        "清理日志",
        "删掉 logs 目录里的 *.log.gz 归档（latest.log 正被游戏占用，删不掉）。\n"
            + "★ 点第一次只是提示，再点一次才真删（8 秒内有效）。",
        () -> isArmed() ? "点第二次确认！" : "清理日志（点两次）",
        () -> {
            long now = System.currentTimeMillis();
            if (!isArmed()) {
                clearArmedAt = now;
                info("§6[日志] §f第一次确认：再点一次「点第二次确认！」才会真删，8 秒内有效。");
                info("§7只会删 logs 里的 *.log.gz 归档；latest.log 正被游戏占用，动不了。");
                return;
            }

            clearArmedAt = 0L;
            File logs = logDir();
            int n = 0;
            long bytes = 0L;
            File[] fs = logs.listFiles();
            if (fs != null) {
                for (File f : fs) {
                    if (!f.isFile()) continue;
                    if (!f.getName().toLowerCase(Locale.ROOT).endsWith(".log.gz")) continue;
                    long len = f.length();
                    if (f.delete()) {
                        n++;
                        bytes += len;
                    }
                }
            }
            info("§a[日志] §f已清理 §e%d§f 个归档，释放 §e%.1f MB", n, bytes / 1048576.0);
        });

    /** 最近 10 条 sanr 日志（只读展示，刷新按钮覆盖） */
    public final Setting<List<String>> recentLogs = new StringListSetting.Builder()
        .name("最近 10 条 sanr 日志")
        .description("只读展示本插件最近输出的 [sanr 日志（含被限流省略的）。\n"
            + "★ 点「刷新日志」更新；这个列表会被刷新覆盖，不要手动编辑。")
        .defaultValue(List.of())
        .build();

    public final ButtonSetting btnRefresh = new ButtonSetting(
        "刷新日志",
        "重新读取内存缓冲里最近 10 条 [sanr 日志并显示到上面的列表。\n"
            + "不读磁盘、不影响游戏性能。",
        "刷新", () -> refreshRecent());

    /** 重新取最近 10 条并写进设置项 */
    private void refreshRecent() {
        List<String> lines = SanrLog.recent(10);
        this.recentLogs.set(new ArrayList<>(lines));
        info("§7[日志] §f已刷新最近 §e%d§f 条 sanr 日志", lines.size());
    }

    /** 一键开/关所有 sanr 模块里的「调试」类开关 */
    public final ButtonSetting debugAll = ButtonSetting.dynamic(
        "一键调试开关",
        "把本插件**所有模块**里的「调试输出」一起开或一起关。\n"
            + "按钮文字会显示当前有几个模块的调试是开着的。",
        () -> {
            int n = countDebugOn();
            return n > 0 ? ("关闭全部调试（当前 " + n + " 个开）") : "打开全部调试";
        },
        () -> setAllDebug(countDebugOn() == 0));

    /** 收集本 addon 所有模块里名字含「调试」的布尔开关 */
    private static java.util.List<Setting<Boolean>> debugSettings() {
        java.util.List<Setting<Boolean>> out = new java.util.ArrayList<>();
        try {
            java.util.List<meteordevelopment.meteorclient.systems.modules.Module> mods =
                meteordevelopment.meteorclient.systems.modules.Modules.get().getGroup(Sanr.SANR);
            if (mods == null) return out;
            for (meteordevelopment.meteorclient.systems.modules.Module m : mods) {
                if (m == null || m.settings == null) continue;
                for (meteordevelopment.meteorclient.settings.SettingGroup g : m.settings) {
                    if (g == null) continue;
                    for (Setting<?> st : g) {
                        if (st == null || st.name == null) continue;
                        if (!st.name.contains("调试")) continue;
                        // defaultValue 是 protected，用 get() 的返回类型判断更省事
                        Object cur;
                        try {
                            cur = st.get();
                        }
                        catch (Throwable t) {
                            continue;
                        }
                        if (!(cur instanceof Boolean)) continue;
                        @SuppressWarnings("unchecked")
                        Setting<Boolean> b = (Setting<Boolean>) st;
                        out.add(b);
                    }
                }
            }
        }
        catch (Throwable ignored) {
        }
        return out;
    }

    /** 当前有多少个「调试」开关是开着的 */
    public static int countDebugOn() {
        int n = 0;
        for (Setting<Boolean> s : debugSettings()) {
            try {
                if (Boolean.TRUE.equals(s.get())) n++;
            }
            catch (Throwable ignored) {
            }
        }
        return n;
    }

    /** 全部同步开 / 关 */
    public static void setAllDebug(boolean v) {
        for (Setting<Boolean> s : debugSettings()) {
            try {
                s.set(v);
            }
            catch (Throwable ignored) {
            }
        }
    }

    public LogControl() {
        super(Sanr.SANR, "日志管理", "一键开关本插件日志、限流、清理日志归档。");

        this.sgMain = this.settings.getDefaultGroup();
        this.sgMain.add((Setting) logEnabled);
        this.sgMain.add((Setting) verboseLog);
        this.sgMain.add((Setting) maxPerSec);
        this.sgMain.add((Setting) debugAll);
        this.sgMain.add((Setting) btnWhere);
        this.sgMain.add((Setting) btnOpen);
        this.sgMain.add((Setting) btnClear);

        this.sgRecent = this.settings.createGroup("最近日志");
        this.sgRecent.add((Setting) recentLogs);
        this.sgRecent.add((Setting) btnRefresh);
        // 构造阶段只填数据，别调 info()（聊天栏还没准备好）
        this.recentLogs.set(new ArrayList<>(SanrLog.recent(10)));
    }

    @Override
    public void onActivate() {
        SanrLog.install();                       // 装过滤器（幂等）
        SanrLog.setEnabled(this.logEnabled.get());
        SanrLog.setMaxPerSec(this.maxPerSec.get());
        SanrLog.debugLog = this.verboseLog.get();
        this.clearArmedAt = 0L;
    }

    @Override
    public void onDeactivate() {
        // 模块关掉 = 恢复默认（日志全开、不限流），免得以为日志坏了
        SanrLog.setEnabled(true);
        SanrLog.setMaxPerSec(0);
        this.clearArmedAt = 0L;
    }

    // ---------------------------------------------------------------- 工具

    private boolean isArmed() {
        return this.clearArmedAt > 0L && (System.currentTimeMillis() - this.clearArmedAt) < 8000L;
    }

    /** 当前实例的日志目录（自动识别，跟着 gameDirectory 走） */
    private File logDir() {
        return new File(mc.gameDirectory, "logs");
    }

    private int countArchives(File dir) {
        int n = 0;
        File[] fs = dir.listFiles();
        if (fs != null) {
            for (File f : fs) {
                if (f.isFile() && f.getName().toLowerCase(Locale.ROOT).endsWith(".log.gz")) n++;
            }
        }
        return n;
    }

    private long archiveBytes(File dir) {
        long b = 0L;
        File[] fs = dir.listFiles();
        if (fs != null) {
            for (File f : fs) {
                if (f.isFile() && f.getName().toLowerCase(Locale.ROOT).endsWith(".log.gz")) b += f.length();
            }
        }
        return b;
    }
}
