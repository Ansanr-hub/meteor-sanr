/*
 * 26.2 新增：伪帧率
 */
package com.xiaohe66.mc.meteor.lotus;

import meteordevelopment.meteorclient.events.world.TickEvent;
import meteordevelopment.meteorclient.settings.BoolSetting;
import meteordevelopment.meteorclient.settings.EnumSetting;
import meteordevelopment.meteorclient.settings.IntSetting;
import meteordevelopment.meteorclient.settings.Setting;
import meteordevelopment.meteorclient.settings.SettingGroup;
import meteordevelopment.meteorclient.systems.modules.Module;
import meteordevelopment.orbit.EventHandler;

import java.util.concurrent.ThreadLocalRandom;

/**
 * 「伪帧率」模块
 *
 * <p>把 MiniHUD 和原版 F3 显示的 FPS 换成一个自定义值。
 *
 * <p>两者都从 {@code Minecraft.getFps()} 取值
 * （{@code DebugEntryFps} / MiniHUD 的 {@code InfoLineFPS}），
 * 所以这里只覆写那一个方法。
 *
 * <p>注意：<b>只改显示</b>，不影响实际性能。
 */
public class FakeFps extends Module {

    /** 倍率档位 */
    public enum Multiplier {
        X1("1 倍", 1.0),
        X2("2 倍", 2.0),
        X3("3 倍", 3.0),
        X4("4 倍", 4.0),
        X5("5 倍", 5.0),
        X6("6 倍", 6.0),
        X7("7 倍", 7.0),
        X8("8 倍", 8.0),
        X9("9 倍", 9.0),
        X10("10 倍", 10.0);

        private final String label;
        private final double value;

        Multiplier(String label, double value) {
            this.label = label;
            this.value = value;
        }

        public double value() {
            return this.value;
        }

        @Override
        public String toString() {
            return this.label;
        }
    }

    /** 模式 */
    public enum Mode {
        FIXED("固定值"),
        DIGITS("固定+随机"),
        MULTIPLY("倍率");

        private final String label;

        Mode(String label) {
            this.label = label;
        }

        @Override
        public String toString() {
            return this.label;
        }
    }

    /** mixin 用：模块是否生效（未启用时全部为 false，mixin 直接跳过） */
    public static volatile boolean ACTIVE = false;

    /** mixin 用：0 = 固定值，1 = 倍率 */
    public static volatile int MODE = 0;

    /** mixin 用：固定值模式下的显示值 */
    public static volatile int FIXED = 240;

    /** mixin 用：倍率模式下的倍数 */
    public static volatile double MULT = 4.0;

    /** 缓存好的当前伪值（固定值模式用），mixin 每帧直接读，避免每帧重算 */
    private static volatile int current = 240;

    public final SettingGroup sgMain;

    public final Setting<Mode> mode = new EnumSetting.Builder<Mode>()
        .name("模式")
        .description("固定值：一直显示同一个数；倍率：显示值 = 真实帧率 × 倍率。")
        .defaultValue(Mode.MULTIPLY)
        .build();

    public final Setting<Multiplier> multiplier = new EnumSetting.Builder<Multiplier>()
        .name("倍率")
        .description("显示值 = 真实帧率 × 这个倍数。真实 100、4 倍 → 显示 400，跟着真实值一起变。")
        .defaultValue(Multiplier.X4)
        .visible(() -> this.mode.get() == Mode.MULTIPLY)
        .build();

    /** 想显示的帧率 */
    public final Setting<Integer> fps = new IntSetting.Builder()
        .name("显示帧率")
        .description("想让 MiniHUD / F3 显示多少 FPS。")
        .defaultValue(240)
        .min(1)
        .max(10000)
        .visible(() -> this.mode.get() != Mode.MULTIPLY)
        .build();

    /** 固定位数（前几位保持不变） */
    public final Setting<Integer> fixedDigits = new IntSetting.Builder()
        .name("固定位数")
        .description("前面保留几位不变。例：固定 3 位 + 随机 1 位 → 240~249。")
        .defaultValue(3)
        .min(1)
        .max(6)
        .visible(() -> this.mode.get() == Mode.DIGITS)
        .build();

    /** 随机位数（后几位随机） */
    public final Setting<Integer> randDigits = new IntSetting.Builder()
        .name("随机位数")
        .description("最后几位随机变化。0 = 不随机（等于固定值）。")
        .defaultValue(1)
        .min(0)
        .max(4)
        .visible(() -> this.mode.get() == Mode.DIGITS)
        .build();

    /** 加一点随机波动，看起来更自然 */
    public final Setting<Boolean> jitter = new BoolSetting.Builder()
        .name("波动")
        .description("让数字上下小幅浮动。真实帧率不会一直钉在同一个值上。")
        .defaultValue(true)
        .visible(() -> this.mode.get() != Mode.MULTIPLY)
        .build();

    public final Setting<Integer> jitterAmount = new IntSetting.Builder()
        .name("波动幅度")
        .description("上下浮动的最大格数。")
        .defaultValue(6)
        .min(0)
        .max(200)
        .visible(() -> this.mode.get() != Mode.MULTIPLY && this.jitter.get())
        .build();

    public final Setting<Integer> updateInterval = new IntSetting.Builder()
        .name("刷新间隔(刻)")
        .description("每隔多少刻重新算一次伪值。太短会闪，太长会显得呆。")
        .defaultValue(10)
        .min(1)
        .max(200)
        .visible(() -> this.mode.get() != Mode.MULTIPLY)
        .build();

    private int tickCounter;

    public FakeFps() {
        super(Sanr.SANR, "伪帧率", "自定义 MiniHUD / F3 显示的 FPS（只改显示）。");

        this.sgMain = this.settings.getDefaultGroup();
        this.sgMain.add((Setting)this.mode);
        this.sgMain.add((Setting)this.multiplier);
        this.sgMain.add((Setting)this.fps);
        this.sgMain.add((Setting)this.fixedDigits);
        this.sgMain.add((Setting)this.randDigits);
        this.sgMain.add((Setting)this.jitter);
        this.sgMain.add((Setting)this.jitterAmount);
        this.sgMain.add((Setting)this.updateInterval);
    }

    @Override
    public void onActivate() {
        this.tickCounter = 0;
        sync();
    }

    @Override
    public void onDeactivate() {
        ACTIVE = false;
    }

    /** 把当前设置同步到 mixin 读的静态字段 */
    private void sync() {
        ACTIVE = true;
        MODE = (this.mode.get() == Mode.MULTIPLY) ? 1 : 0;
        FIXED = this.current;
        MULT = this.multiplier.get().value();
    }

    @EventHandler
    private void onTick(TickEvent.Post event) {
        // 倍率模式下每刻都要同步（倍数可能被改），固定值模式按刷新间隔重算
        if (this.mode.get() == Mode.MULTIPLY) {
            ACTIVE = true;
            MODE = 1;
            MULT = this.multiplier.get().value();
            return;
        }

        if (++this.tickCounter < this.updateInterval.get()) return;
        this.tickCounter = 0;
        refresh();
        FIXED = this.current;
        ACTIVE = true;
        MODE = 0;
    }

    /** 重新算一次伪值 */
    private void refresh() {
        int base = this.fps.get();
        int v = base;

        // 固定位数 + 随机位数：前 N 位保持不变，后 M 位随机
        if (this.mode.get() == Mode.DIGITS) {
            int fd = Math.max(1, Math.min(6, this.fixedDigits.get()));
            int rd = Math.max(0, Math.min(4, this.randDigits.get()));
            int fixedMod = (int) Math.pow(10, fd);
            int prefix = Math.floorMod(base, fixedMod);
            int span = (int) Math.pow(10, rd);
            v = prefix * span + (span <= 1 ? 0 : ThreadLocalRandom.current().nextInt(span));
            this.current = v;
            return;
        }

        if (this.jitter.get()) {
            int amp = this.jitterAmount.get();
            if (amp > 0) {
                v = base + ThreadLocalRandom.current().nextInt(-amp, amp + 1);
            }
        }
        // 下限保护，别出现 0 或负数
        current = Math.max(1, v);
    }
}
