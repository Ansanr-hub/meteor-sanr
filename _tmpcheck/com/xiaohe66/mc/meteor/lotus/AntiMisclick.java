/*
 * 26.2 新增：防误触
 */
package com.xiaohe66.mc.meteor.lotus;

import meteordevelopment.meteorclient.settings.BlockListSetting;
import meteordevelopment.meteorclient.settings.BoolSetting;
import meteordevelopment.meteorclient.settings.Setting;
import meteordevelopment.meteorclient.settings.SettingGroup;
import meteordevelopment.meteorclient.systems.modules.Module;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;

import java.util.List;

/**
 * 「防误触」模块
 *
 * <p>把容易误右键的方块加进黑名单，右键它们不再触发交互。
 * 默认放了信标、钻石块、下界合金块、末影箱、潜影盒、告示牌、村民工作方块等 ——
 * 都是「误点一下会有后果」的方块，你可以自己增减。
 *
 * <p>拦截点在 {@code MultiPlayerGameMode.useItemOn} 入口，**发包之前**，
 * 所以服务端收不到这次交互。
 */
public class AntiMisclick extends Module {

    /** mixin 读这个实例；模块未启用时为 null */
    public static volatile AntiMisclick INSTANCE = null;

    public final SettingGroup sgMain;

    public final Setting<List<Block>> blocks = new BlockListSetting.Builder()
        .name("方块黑名单")
        .description("右键这些方块时不再触发交互。")
        .defaultValue(
            Blocks.BEACON,
            Blocks.DIAMOND_BLOCK,
            Blocks.NETHERITE_BLOCK,
            Blocks.EMERALD_BLOCK,
            Blocks.ENDER_CHEST,
            Blocks.RESPAWN_ANCHOR,
            Blocks.LECTERN,
            Blocks.ENCHANTING_TABLE,
            Blocks.ANVIL,
            Blocks.CHIPPED_ANVIL,
            Blocks.DAMAGED_ANVIL,
            Blocks.JUKEBOX,
            Blocks.NOTE_BLOCK,
            Blocks.REPEATER,
            Blocks.COMPARATOR,
            Blocks.DAYLIGHT_DETECTOR,
            Blocks.REDSTONE_LAMP)
        .build();

    public final Setting<Boolean> notify = new BoolSetting.Builder()
        .name("提示")
        .description("拦下时在聊天栏提示方块名（调试用）。")
        .defaultValue(false)
        .build();

    public AntiMisclick() {
        super(Sanr.SANR, "防误触", "右键黑名单里的方块不触发交互，避免误操作。");

        this.sgMain = this.settings.getDefaultGroup();
        this.sgMain.add((Setting)this.blocks);
        this.sgMain.add((Setting)this.notify);

        INSTANCE = this;
    }

    @Override
    public void onActivate() {
        INSTANCE = this;
    }

    @Override
    public void onDeactivate() {
        INSTANCE = null;
    }

    /** mixin 用：这个方块是否在黑名单里 */
    public static boolean isBlocked(Block block) {
        AntiMisclick self = INSTANCE;
        if (self == null || block == null) return false;
        try {
            List<Block> list = self.blocks.get();
            return list != null && list.contains(block);
        }
        catch (Throwable t) {
            return false;
        }
    }

    /** 是否要提示 */
    public static boolean shouldNotify() {
        AntiMisclick self = INSTANCE;
        return self != null && self.notify.get();
    }
}
