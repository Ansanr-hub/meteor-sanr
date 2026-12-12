/*
 * sanr：声音（静音）模块
 */
package com.xiaohe66.mc.meteor.lotus;

import meteordevelopment.meteorclient.settings.BoolSetting;
import meteordevelopment.meteorclient.settings.Setting;
import meteordevelopment.meteorclient.settings.SettingGroup;
import meteordevelopment.meteorclient.systems.modules.Module;
import net.minecraft.sounds.SoundSource;

import java.util.EnumMap;
import java.util.Map;

/**
 * 声音控制：按分类整体静音 + 单独屏蔽某些音效。
 *
 * <p>分类静音直接改「音乐与声音」里的音量选项（关掉模块会还原原来的音量）。
 */
public class SoundMute extends Module {

    public final SettingGroup sgAll = this.settings.getDefaultGroup();
    public final SettingGroup sgDetail = this.settings.createGroup("单独音效");

    public final Setting<Boolean> muteMaster = new BoolSetting.Builder()
        .name("全部静音").description("把所有声音音量归零。").defaultValue(false).build();

    public final Setting<Boolean> muteBlocks = new BoolSetting.Builder()
        .name("方块").defaultValue(false).build();
    public final Setting<Boolean> muteHostile = new BoolSetting.Builder()
        .name("敌对生物").defaultValue(false).build();
    public final Setting<Boolean> muteNeutral = new BoolSetting.Builder()
        .name("友好生物").defaultValue(false).build();
    public final Setting<Boolean> mutePlayers = new BoolSetting.Builder()
        .name("玩家").defaultValue(false).build();
    public final Setting<Boolean> muteAmbient = new BoolSetting.Builder()
        .name("环境").defaultValue(false).build();
    public final Setting<Boolean> muteWeather = new BoolSetting.Builder()
        .name("天气").defaultValue(false).build();
    public final Setting<Boolean> muteMusic = new BoolSetting.Builder()
        .name("背景音乐").defaultValue(false).build();
    public final Setting<Boolean> muteRecord = new BoolSetting.Builder()
        .name("唱片机").defaultValue(false).build();
    public final Setting<Boolean> muteUi = new BoolSetting.Builder()
        .name("界面").defaultValue(false).build();

    public final Setting<Boolean> hideChest = new BoolSetting.Builder()
        .name("箱子开关声音").defaultValue(false).build();
    public final Setting<Boolean> hideCopperGolem = new BoolSetting.Builder()
        .name("铜傀儡翻箱声音").defaultValue(false).build();
    public final Setting<Boolean> hideDispenser = new BoolSetting.Builder()
        .name("侦测器/发射器声音").defaultValue(false).build();

    public final Setting<Boolean> hideWitherSound = new BoolSetting.Builder()
        .name("隐藏凋灵声音")
        .description("凋灵 boss 的全部音效：叫声、受伤、死亡、发射头骨、生成、破坏方块。\n"
            + "不含凋灵骷髅（那是另一种生物）。")
        .defaultValue(false)
        // ★ 静态标志跟设置绑死：模块开着时拨开关立刻生效（同 HideArmor 的老模式）
        .onChanged(v -> HIDE_WITHER_SOUND = v)
        .build();

    public final Setting<Boolean> hideExplosion = new BoolSetting.Builder()
        .name("隐藏爆炸声")
        .description("TNT / 苦力怕 / 床 / 末地水晶等所有爆炸声（entity.generic.explode），\n"
            + "以及 TNT 点燃时的嘶嘶声（entity.tnt.primed）。")
        .defaultValue(false)
        .onChanged(v -> HIDE_EXPLOSION = v)
        .build();

    public final Setting<Boolean> hideVillager = new BoolSetting.Builder()
        .name("隐藏村民叫声")
        .description("村民的全部音效：叫声、受伤、死亡、交易、同意/拒绝、庆祝、工作站音效。\n"
            + "不含僵尸村民（那是 entity.zombie_villager.*）。")
        .defaultValue(false)
        .onChanged(v -> HIDE_VILLAGER = v)
        .build();

    /** 供 HideSoundMixin 读：隐藏凋灵声音 */
    public static volatile boolean HIDE_WITHER_SOUND = false;
    /** 供 HideSoundMixin 读：隐藏爆炸声 */
    public static volatile boolean HIDE_EXPLOSION = false;
    /** 供 HideSoundMixin 读：隐藏村民叫声 */
    public static volatile boolean HIDE_VILLAGER = false;

    /** 供 mixin 读取的静态引用。 */
    private static SoundMute INSTANCE;

    public static SoundMute get() {
        return INSTANCE;
    }

    /** 关闭模块时要还原的音量 */
    private final Map<SoundSource, Double> saved = new EnumMap<>(SoundSource.class);

    public SoundMute() {
        super(Sanr.SANR, "声音", "按分类静音，或单独屏蔽某些音效。");
        INSTANCE = this;
        this.sgAll.add((Setting) muteMaster);
        this.sgAll.add((Setting) muteBlocks);
        this.sgAll.add((Setting) muteHostile);
        this.sgAll.add((Setting) muteNeutral);
        this.sgAll.add((Setting) mutePlayers);
        this.sgAll.add((Setting) muteAmbient);
        this.sgAll.add((Setting) muteWeather);
        this.sgAll.add((Setting) muteMusic);
        this.sgAll.add((Setting) muteRecord);
        this.sgAll.add((Setting) muteUi);

        this.sgDetail.add((Setting) hideChest);
        this.sgDetail.add((Setting) hideCopperGolem);
        this.sgDetail.add((Setting) hideDispenser);
        this.sgDetail.add((Setting) hideWitherSound);
        this.sgDetail.add((Setting) hideExplosion);
        this.sgDetail.add((Setting) hideVillager);
    }

    private void set(SoundSource src, boolean mute) {
        try {
            var opt = mc.options.getSoundSourceOptionInstance(src);
            if (mute) {
                this.saved.putIfAbsent(src, opt.get());
                opt.set(0.0);
            }
            else if (this.saved.containsKey(src)) {
                opt.set(this.saved.remove(src));
            }
        }
        catch (Throwable ignored) {
        }
    }

    @Override
    public void onActivate() {
        HIDE_WITHER_SOUND = this.hideWitherSound.get();
        this.saved.clear();
        apply();
    }

    @Override
    public void onDeactivate() {
        for (var e : this.saved.entrySet()) {
            try {
                mc.options.getSoundSourceOptionInstance(e.getKey()).set(e.getValue());
            }
            catch (Throwable ignored) {
            }
        }
        this.saved.clear();

        HideArmor.HIDE_CHEST_SOUND = false;
        HideArmor.HIDE_COPPER_GOLEM_SOUND = false;
        HideArmor.HIDE_OBSERVER_SOUND = false;
    }

    /** 每刻同步一次（设置可能随时改） */
    @meteordevelopment.orbit.EventHandler
    private void onTick(meteordevelopment.meteorclient.events.world.TickEvent.Post event) {
        apply();
    }

    private void apply() {
        boolean all = this.muteMaster.get();
        set(SoundSource.MASTER, all);
        set(SoundSource.BLOCKS, all || this.muteBlocks.get());
        set(SoundSource.HOSTILE, all || this.muteHostile.get());
        set(SoundSource.NEUTRAL, all || this.muteNeutral.get());
        set(SoundSource.PLAYERS, all || this.mutePlayers.get());
        set(SoundSource.AMBIENT, all || this.muteAmbient.get());
        set(SoundSource.WEATHER, all || this.muteWeather.get());
        set(SoundSource.MUSIC, all || this.muteMusic.get());
        set(SoundSource.RECORDS, all || this.muteRecord.get());
        set(SoundSource.UI, all || this.muteUi.get());

        // 单独音效：复用「隐藏」模块那三个静态标志
        HideArmor.HIDE_CHEST_SOUND = this.hideChest.get();
        HideArmor.HIDE_COPPER_GOLEM_SOUND = this.hideCopperGolem.get();
        HideArmor.HIDE_OBSERVER_SOUND = this.hideDispenser.get();
    }
}
