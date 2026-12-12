package com.xiaohe66.mc.meteor.lotus;

import java.util.Queue;
import java.util.concurrent.ConcurrentLinkedQueue;

import meteordevelopment.meteorclient.events.world.TickEvent;
import meteordevelopment.meteorclient.settings.BoolSetting;
import meteordevelopment.meteorclient.settings.DoubleSetting;
import meteordevelopment.meteorclient.settings.EnumSetting;
import meteordevelopment.meteorclient.settings.Setting;
import meteordevelopment.meteorclient.settings.SettingGroup;
import meteordevelopment.meteorclient.systems.modules.Module;
import meteordevelopment.orbit.EventHandler;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.resources.Identifier;

/**
 * 打击音效替换 —— 把「受伤 / 挥击 / 死亡」这几类音效统统换成清脆的「啪」声。
 *
 * <h2>为什么用模块而不是资源包</h2>
 * 资源包能换音效，但**换不了音量/音调**（那是运行时参数）。
 * 做法是在 {@code SoundManager.play} 这一层拦下来，按调整后的参数重播：
 * <pre>
 *   原版 event.*.hurt  →  直接返回（不播）
 *                   →  播 assets/sanr/sounds/hit1.ogg（音量/音调按滑块缩放）
 * </pre>
 * 音效文件直接打包在 jar 里（{@code assets/sanr/sounds.json} + {@code sounds/hit1.ogg}），
 * **不需要额外装资源包**。
 *
 * <h2>拦截点在哪、为什么不在 Meteor 的事件里做</h2>
 * 由 {@code HitSoundMixin} 挂在 **{@code SoundManager.play}** 的 HEAD。
 * <p> Meteor 自带的 {@code PlaySoundEvent} 挂在更深层的 {@code SoundEngine.play} 上，
 * 在里面 {@code cancel()} 会让 {@code SoundManager.play()} 拿到
 * {@code PlayResult.NOT_STARTED}，破坏 {@code ClientboundSoundPacket.handle()} 的状态
 * —— 实测后果是 MC 判「协议错误」直接断线（19:34 那次）。
 *
 * <h2>为什么不会自己拦自己</h2>
 * 重播用的标识是 {@code sanr:hit}，而判定只认
 * {@code *.hurt} / {@code entity.player.attack.*} / {@code *.death}，
 * 所以 {@code sanr:hit} 天然不会再次被拦 —— 无需防重入标志。
 */
public class HitSound extends Module {

    private static final Identifier HIT_ID = Identifier.fromNamespaceAndPath("sanr", "hit");

    /** 要屏蔽/替换哪几类。 */
    public enum Mode {
        /** 只换受伤声（打怪命中、被打） */
        受伤,
        /** 受伤 + 挥击（挥武器那一下） */
        受伤和挥击,
        /** 全部：受伤 + 挥击 + 死亡 */
        全部
    }

    /** 死亡音效的处理方式（原「屏蔽死亡音效」模块并到这里了）。 */
    public enum DeathMode {
        /** 和受伤一样，也换成清脆的「啪」 */
        一起替换,
        /** 静音 —— 干脆不播 */
        静音,
        /** 保留原版，不碰 */
        保留原版
    }

    private final SettingGroup sgMain = this.settings.getDefaultGroup();

    public final Setting<Mode> mode = new EnumSetting.Builder<Mode>()
        .name("范围")
        .description("要处理哪些音效。\n"
            + "受伤 = 打怪命中 / 自己挨打\n"
            + "挥击 = 挥武器那一下（不换的话会和命中声叠在一起）\n"
            + "死亡 = 生物死亡声")
        .defaultValue(Mode.全部)
        .build();

    /** 死亡音效怎么处理。 */
    public final Setting<DeathMode> deathMode = new EnumSetting.Builder<DeathMode>()
        .name("死亡音效")
        .description("生物死亡时的音效怎么处理。\n"
            + "一起替换 = 也换成清脆的「啪」\n"
            + "静音 = 干脆不播（原来的「屏蔽死亡音效」模块就是这个效果）\n"
            + "保留原版 = 不碰\n"
            + "★ 只有当上面的「范围」选了「全部」时本项才生效")
        .defaultValue(DeathMode.一起替换)
        .build();

    /** 音量倍率。 */
    public final Setting<Double> volume = new DoubleSetting.Builder()
        .name("音量")
        .description("音量倍率（0 ~ 3）。\n"
            + "★ 最终音量 = 原版音量 × 这个倍率 × 游戏内「玩家音效」滑块\n"
            + "★ 调得过大可能削波失真")
        .defaultValue(1.0)
        .min(0.0)
        .max(3.0)
        .sliderRange(0.0, 3.0)
        .build();

    /** 音调倍率。 */
    public final Setting<Double> pitch = new DoubleSetting.Builder()
        .name("音调")
        .description("音调倍率（0.5 ~ 2）。1 = 原速，调高更尖更快。")
        .defaultValue(1.0)
        .min(0.5)
        .max(2.0)
        .sliderRange(0.5, 2.0)
        .build();

    /** 调试日志。 */
    public final Setting<Boolean> debug = new BoolSetting.Builder()
        .name("调试日志")
        .description("每次处理时打一行日志（排查用）。")
        .defaultValue(false)
        .build();

    public HitSound() {
        super(Sanr.SANR, "打击音效",
            "把受伤 / 挥击 / 死亡音效换成清脆的「啪」声，音量音调可调。\n"
            + "★ 音效文件打包在插件里，不用另装资源包。");
        INSTANCE = this;

        // ★★ 必须逐个 add 进 SettingGroup，否则 Meteor 根本不知道这些设置存在，
        //   界面上一个都不显示（而且一直用字段的默认值跑）。
        sgMain.add((Setting) mode);
        sgMain.add((Setting) deathMode);
        sgMain.add((Setting) volume);
        sgMain.add((Setting) pitch);
        sgMain.add((Setting) debug);
    }

    private static HitSound INSTANCE;

    /**
     * 拦截判定 —— 由 {@code HitSoundMixin} 在 {@code SoundManager.play} 的 HEAD 调用。
     *
     * @return true = 这个音效已经被我们接手（调用方应直接返回，不播原声）
     */
    public static boolean intercept(SoundInstance sound) {
        HitSound self = INSTANCE;
        if (self == null || !self.isActive()) return false;
        if (sound == null) return false;

        Identifier id = sound.getIdentifier();
        if (id == null) return false;

        String path = id.getPath();

        // 自己的音效直接放行（天然防重入）
        if (path.equals("hit")) return false;

        Mode m = self.mode.get();
        boolean isHurt = path.endsWith(".hurt");
        boolean isAttack = path.startsWith("entity.player.attack");
        boolean isDeath = path.endsWith(".death");

        boolean handle =
            (m == Mode.全部 && (isHurt || isAttack || isDeath))
                || (m == Mode.受伤和挥击 && (isHurt || isAttack))
                || (m == Mode.受伤 && isHurt);

        if (!handle) return false;

        // 死亡音效可以单独决定怎么处理（并进来的「屏蔽死亡音效」功能）
        if (isDeath) {
            DeathMode dm = self.deathMode.get();
            if (dm == DeathMode.保留原版) return false;
            if (dm == DeathMode.静音) return true;   // 只拦，不播新的
            // 一起替换 → 往下走，和其他音效一样换成清脆音效
        }

        // 按调整后的参数构造新音效
        //
        // ★★ 音量/音调不能直接调 sound.getVolume()/getPitch()（踩过，19:52 断线）：
        //    AbstractSoundInstance 的这两个方法内部走 this.sound.getVolume()，
        //    而 this.sound 要等 resolve() 才填充；服务器广播的音效包在第一次
        //    播放前它是 **null** → NPE → handle 抛异常 → MC 判「协议错误」断线。
        //    所以这里用「滑块绝对值 + 尽力读原值」的方式，读不到就按 1.0 算。
        //    （x/y/z、source、attenuation、relative 都是构造时传入的字段，直接读安全。）
        float srcVol = 1.0f, srcPit = 1.0f;
        try {
            srcVol = sound.getVolume();
            srcPit = sound.getPitch();
        }
        catch (Throwable ignored) {
            // resolve 之前 sound 是 null，按 1.0 算
        }

        float vol = (float) (srcVol * self.volume.get());
        float pit = (float) (srcPit * self.pitch.get());

        try {
            SimpleSoundInstance repl = new SimpleSoundInstance(
                HIT_ID,
                sound.getSource(),
                vol,
                pit,
                SoundInstance.createUnseededRandom(),
                false,                          // 不循环
                0,                              // 无延迟
                sound.getAttenuation(),
                sound.getX(), sound.getY(), sound.getZ(),
                sound.isRelative());

            // ★ 不在这里直接 play，而是排到下一帧 tick 播。
            //
            //   为什么：这个调用正处在 SoundManager.play 的调用栈里，
            //   而它可能被 ClientboundSoundPacket.handle() 一层层调进来
            //   （服务器广播的音效走的就是这条路）—— 在包处理栈里再触发
            //   一次 play 会让 handle() 抛异常，MC 直接判「协议错误」断开。
            //   排到 tick 播就完全脱离包处理栈了。
            pending.offer(repl);

            if (self.debug.get()) {
                System.out.println("[sanr 打击音效] " + id
                    + " → sanr:hit（已排队） 音量=" + vol + " 音调=" + pit);
            }
        }
        catch (Throwable t) {
            System.out.println("[sanr 打击音效] 构造失败: " + t);
            return false;   // 构造失败就别拦，让原版照样播
        }

        return true;
    }

    /** 待播放的自定义音效（在 tick 里播，脱离网络包处理栈）。 */
    private static final Queue<SoundInstance> pending = new ConcurrentLinkedQueue<>();

    @EventHandler
    private void onTick(TickEvent.Post event) {
        if (pending.isEmpty()) return;

        SoundInstance s;
        int played = 0;
        while ((s = pending.poll()) != null) {
            // 上限保护：一帧最多播 8 个，避免极端情况（比如一群怪同时死）刷屏
            if (played >= 8) {
                pending.clear();
                break;
            }
            try {
                Minecraft.getInstance().getSoundManager().play(s);
                played++;
            }
            catch (Throwable t) {
                System.out.println("[sanr 打击音效] 播放失败: " + t);
            }
        }
    }
}
