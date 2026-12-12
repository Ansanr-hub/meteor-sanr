/*
 * 26.2 新增：加速饥饿消耗
 */
package com.xiaohe66.mc.meteor.lotus;

import meteordevelopment.meteorclient.MeteorClient;
import meteordevelopment.meteorclient.events.world.TickEvent;
import meteordevelopment.meteorclient.settings.DoubleSetting;
import meteordevelopment.meteorclient.settings.EnumSetting;
import meteordevelopment.meteorclient.settings.IntSetting;
import meteordevelopment.meteorclient.settings.Setting;
import meteordevelopment.meteorclient.settings.SettingGroup;
import meteordevelopment.meteorclient.systems.modules.Module;
import meteordevelopment.orbit.EventHandler;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.food.FoodData;

/**
 * 「加速饥饿」模块
 *
 * <p><b>注意（26.2 的限制）</b>：经典做法是伪造疾跑距离让服务端以为你在消耗体力，
 * 但 26.2 的 {@code ServerboundClientTickEndPacket} 已经**不带任何移动距离字段**，
 * 这条路径失效。本模块改用客户端侧的方式生效，
 * <b>服务端可能在下次同步时把饥饿值纠正回来</b>。
 *
 * <p>适合用来配合「自动进食」做触发测试，不必真去消耗食物。
 */
public class FastHunger extends Module {

    /** 消耗方式 */
    public enum Mode {
        /** 加 exhaustion（更接近真实机制，会同步掉饱和度） */
        EXHAUSTION("消耗值"),
        /** 直接扣饥饿值（掉得快，只动 foodLevel） */
        DIRECT("直接扣除"),
        /** 两者一起 */
        BOTH("两者");

        private final String label;

        Mode(String label) {
            this.label = label;
        }

        @Override
        public String toString() {
            return this.label;
        }
    }

    /** 速度档位：一键套用一组「间隔 + 扣除量」 */
    public enum Speed {
        SLOW("慢", 500, 1),
        NORMAL("正常", 200, 1),
        FAST("快", 60, 1),
        VERY_FAST("极快", 20, 1),
        INSANE("失控", 10, 2),
        CUSTOM("自定义", 0, 0);

        private final String label;
        private final int intervalMs;
        private final int drain;

        Speed(String label, int intervalMs, int drain) {
            this.label = label;
            this.intervalMs = intervalMs;
            this.drain = drain;
        }

        public int intervalMs() {
            return this.intervalMs;
        }

        public int drain() {
            return this.drain;
        }

        @Override
        public String toString() {
            return this.label;
        }
    }

    /** 作用位置 */
    public enum Target {
        /** 只改客户端（本地看得到，服务端不认） */
        CLIENT("仅客户端"),
        /** 改局域网集成服务端（单机/局域网开服有效，是真实消耗） */
        SERVER("服务端(局域网)"),
        /** 客户端 + 服务端一起 */
        BOTH("客户端+服务端");

        private final String label;

        Target(String label) {
            this.label = label;
        }

        @Override
        public String toString() {
            return this.label;
        }
    }


    public final SettingGroup sgMain;
    public final SettingGroup sgFine;

    /** 消耗作用在哪一端 */
    public final Setting<Target> target = new EnumSetting.Builder<Target>()
        .name("作用端")
        .description("仅客户端：只有本地饥饿条变化；服务端(局域网)：直接改集成服务端的真实数据；两者：一起。")
        .defaultValue(Target.BOTH)
        .build();

    /** 消耗作用在哪一端 */


    /** 速度档位；选「自定义」时用下面的间隔与扣除量 */
    public final Setting<Speed> speed = new EnumSetting.Builder<Speed>()
        .name("速度")
        .description("一键选择掉饥饿的快慢。选「自定义」可精确调节下面的间隔与扣除量。")
        .defaultValue(Speed.FAST)
        .build();

    public final Setting<Mode> mode = new EnumSetting.Builder<Mode>()
        .name("消耗方式")
        .description("消耗值：加 exhaustion；直接扣除：改 foodLevel；两者：一起。")
        .defaultValue(Mode.BOTH)
        .build();

    /** 每次触发的消耗量（exhaustion 单位；0.1 ≈ 一次疾跑） */
    public final Setting<Double> exhaustion = new DoubleSetting.Builder()
        .name("消耗量")
        .description("每次触发加多少 exhaustion。0.1 大约相当于一次疾跑。")
        .defaultValue(0.1)
        .min(0.0)
        .max(10.0)
        .build();

    /** 直接扣除模式：每次扣几点饥饿值 */
    public final Setting<Integer> foodDrain = new IntSetting.Builder()
        .name("每次扣饥饿")
        .description("「直接扣除」模式下，每次扣多少点饥饿值。")
        .defaultValue(1)
        .min(0)
        .max(20)
        .build();

    /** 触发间隔（毫秒） */
    public final Setting<Integer> interval = new IntSetting.Builder()
        .name("间隔(ms)")
        .description("两次消耗之间的间隔，数值越小掉得越快。")
        .defaultValue(100)
        .min(10)
        .max(5000)
        .build();

    /** 饥饿值下限，掉到这个值就不再往下掉 */
    public final Setting<Integer> stopAt = new IntSetting.Builder()
        .name("停止值")
        .description("饥饿值降到该值后停止消耗，避免降到 0 饿死。")
        .defaultValue(1)
        .min(0)
        .max(20)
        .build();

    private long lastMs = -1000L;

    public FastHunger() {
        super(Sanr.SANR, "加速饥饿", "加快饥饿值消耗（26.2 下为客户端效果）。");

        // 26.2 的 SettingGroup 构造器不是 public，只能用默认组
        this.sgMain = this.settings.getDefaultGroup();
        this.sgFine = this.settings.getDefaultGroup();

        this.sgMain.add((Setting)this.target);
        this.sgMain.add((Setting)this.speed);
        this.sgMain.add((Setting)this.mode);
        this.sgMain.add((Setting)this.exhaustion);
        this.sgMain.add((Setting)this.stopAt);
        this.sgFine.add((Setting)this.interval);
        this.sgFine.add((Setting)this.foodDrain);
    }

    @EventHandler
    private void onTick(TickEvent.Pre event) {
        LocalPlayer player = MeteorClient.mc.player;
        if (player == null || player.isSpectator() || !player.isAlive()) return;

        Speed sp = this.speed.get();
        int intervalMs = (sp != null && sp != Speed.CUSTOM)
            ? sp.intervalMs()
            : this.interval.get();
        int drain = (sp != null && sp != Speed.CUSTOM)
            ? sp.drain()
            : this.foodDrain.get();

        long now = System.currentTimeMillis();
        if (now - this.lastMs < intervalMs) return;
        this.lastMs = now;

        Target tgt = this.target.get();
        Mode m = this.mode.get();

        if (tgt == Target.CLIENT || tgt == Target.BOTH) {
            consume(player.getFoodData(), m, drain);
        }

        // 局域网（单机开服）时，服务端就在同一个进程里，
        // 直接改 ServerPlayer 的数据 —— 这是**真实**的饥饿消耗，服务端会认。
        if (tgt == Target.SERVER || tgt == Target.BOTH) {
            applyToServer(player, m, drain);
        }
    }

    /** 是否已经提示过「不是房主」 */
    private boolean warnedNoServer = false;
    private boolean warnedNoPlayer = false;
    private boolean loggedServerOnce = false;
    private int loggedServerCount = 0;

    /**
     * 把消耗作用到**集成服务端**的 FoodData —— 服务端权威数据。
     *
     * <p>只处理自己：原来遍历 {@code getPlayers()} 会把同局域网的其他玩家一起扣光。
     * 另外放到服务端线程执行（{@code server.execute}），避免跨线程改数据。
     */
    private void applyToServer(LocalPlayer player, Mode m, int drain) {
        net.minecraft.server.MinecraftServer server = MeteorClient.mc.getSingleplayerServer();
        if (server == null) {
            if (!this.warnedNoServer) {
                this.warnedNoServer = true;
                this.info("加速饥饿：当前不是房主（没有集成服务端），只有客户端生效。");
            }
            return;
        }

        try {
            java.util.UUID uuid = player.getUUID();
            server.execute(() -> {
                try {
                    ServerPlayer sp = server.getPlayerList().getPlayer(uuid);
                    if (sp == null) {
                        if (!this.warnedNoPlayer) {
                            this.warnedNoPlayer = true;
                            System.out.println("[sanr 加速饥饿] 服务端找不到本地玩家（uuid=" + uuid + "）");
                        }
                        return;
                    }
                    int before = sp.getFoodData().getFoodLevel();
                    consume(sp.getFoodData(), m, drain);
                    int after = sp.getFoodData().getFoodLevel();
                    // 首次 + 每次真正变化时打一行，方便确认服务端到底有没有被改
                    if (this.loggedServerCount < 3) {
                        this.loggedServerOnce = true;
                        this.loggedServerCount++;
                        System.out.println("[sanr 加速饥饿][服务端] food " + before + " -> " + after
                            + "  (mode=" + m + ", drain=" + drain + ")");
                    }
                }
                catch (Throwable t) {
                    if (!this.warnedNoPlayer) {
                        this.warnedNoPlayer = true;
                        System.out.println("[sanr 加速饥饿] 服务端写入失败: " + t);
                    }
                }
            });
        }
        catch (Throwable ignored) {
        }
    }

    /** 对一份 FoodData 执行一次消耗 */
    private void consume(FoodData food, Mode m, int drain) {
        if (food == null) return;

        int level = food.getFoodLevel();
        if (level <= this.stopAt.get()) return;

        if (m == Mode.EXHAUSTION || m == Mode.BOTH) {
            try {
                food.addExhaustion(this.exhaustion.get().floatValue());
            }
            catch (Throwable ignored) {
            }
        }

        if (m == Mode.DIRECT || m == Mode.BOTH) {
            try {
                food.setFoodLevel(Math.max(this.stopAt.get(), level - drain));
            }
            catch (Throwable ignored) {
            }
        }
    }
}
