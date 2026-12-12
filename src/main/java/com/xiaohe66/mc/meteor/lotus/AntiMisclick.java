/*
 * 26.2 新增：防误触
 */
package com.xiaohe66.mc.meteor.lotus;

import meteordevelopment.meteorclient.settings.BlockListSetting;
import meteordevelopment.meteorclient.settings.BoolSetting;
import meteordevelopment.meteorclient.settings.Setting;
import meteordevelopment.meteorclient.settings.SettingGroup;
import meteordevelopment.meteorclient.systems.modules.Module;
import net.minecraft.world.level.block.AnvilBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CraftingTableBlock;
import net.minecraft.world.level.block.EnchantingTableBlock;
import net.minecraft.world.level.block.GrindstoneBlock;
import net.minecraft.world.level.block.SmithingTableBlock;

import java.util.List;

/**
 * 「防误触」模块
 *
 * <p>两套拦截：
 * <ol>
 *   <li><b>禁用交互</b>：铁砧 / 砂轮 / 锻造台 / 附魔台 / 工作台，按方块类型判断，不依赖列表。
 *       原「禁用铁砧交互」模块已合并到这里，铁砧那个开关默认就是开的；</li>
 *   <li><b>方块黑名单</b>：你自己往里加的方块。
 *       <b>默认是空的</b> —— 不再预置任何方块，想用内置那批就打开「使用内置预设」。</li>
 * </ol>
 *
 * <p>拦截点在 {@code MultiPlayerGameMode.useItemOn} 入口，**发包之前**，
 * 所以服务端收不到这次交互。
 */
public class AntiMisclick extends Module {

    /** mixin 读这个实例；模块未启用时为 null */
    public static volatile AntiMisclick INSTANCE = null;

    /**
     * 内置预设：以前那 17 个「误点一下就有后果」的方块。
     *
     * <p>现在<b>默认不生效</b>，由「使用内置预设」开关控制 ——
     * 想恢复以前的体验拨一下开关就行，而且它不会改动你自己的黑名单。
     */
    private static final List<Block> PRESET = List.<Block>of(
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
        Blocks.REDSTONE_LAMP);

    public final SettingGroup sgMain;
    /** 分支：其他禁用交互（原「禁用铁砧交互」的其余四项） */
    public final SettingGroup sgBlocks;

    /** 内置预设开关（默认关） */
    public final Setting<Boolean> usePreset = new BoolSetting.Builder()
        .name("使用内置预设")
        .description("开：把内置那 17 个方块（信标/钻石块/末影箱/告示牌/红石元件…）一起算进黑名单。\n"
            + "关（默认）：只用你自己加的方块。\n"
            + "它不会改动你的黑名单，随时开关。")
        .defaultValue(false)
        .build();

    /** 黑名单（默认空） */
    public final Setting<List<Block>> blocks = new BlockListSetting.Builder()
        .name("方块黑名单")
        .description("右键这些方块时不再触发交互。默认空的，自己加。")
        .defaultValue()
        .build();

    public final Setting<Boolean> notify = new BoolSetting.Builder()
        .name("提示")
        .description("拦下时在聊天栏提示方块名（调试用）。")
        .defaultValue(false)
        .build();

    // ---- 禁用交互（原「禁用铁砧交互」模块整体搬进来）----

    public final Setting<Boolean> antiAnvil = new BoolSetting.Builder()
        .name("铁砧")
        .description("禁止与铁砧交互（含开裂/损坏的铁砧）。")
        .defaultValue(true)
        .build();

    public final Setting<Boolean> antiGrindstone = new BoolSetting.Builder()
        .name("砂轮")
        .description("禁止与砂轮交互。")
        .defaultValue(false)
        .build();

    public final Setting<Boolean> antiSmithing = new BoolSetting.Builder()
        .name("锻造台")
        .description("禁止与锻造台交互。")
        .defaultValue(false)
        .build();

    public final Setting<Boolean> antiEnchant = new BoolSetting.Builder()
        .name("附魔台")
        .description("禁止与附魔台交互。")
        .defaultValue(false)
        .build();

    public final Setting<Boolean> antiCrafting = new BoolSetting.Builder()
        .name("工作台")
        .description("禁止与工作台交互。")
        .defaultValue(false)
        .build();

    public AntiMisclick() {
        super(Sanr.SANR, "防误触",
            "右键黑名单里的方块不触发交互，避免误操作。内置了铁砧等「禁用交互」快捷开关。");

        this.sgMain = this.settings.getDefaultGroup();
        this.sgMain.add((Setting) this.antiAnvil);
        this.sgMain.add((Setting) this.usePreset);
        this.sgMain.add((Setting) this.blocks);
        this.sgMain.add((Setting) this.notify);

        this.sgBlocks = this.settings.createGroup("分支：其他禁用交互");
        this.sgBlocks.add((Setting) this.antiGrindstone);
        this.sgBlocks.add((Setting) this.antiSmithing);
        this.sgBlocks.add((Setting) this.antiEnchant);
        this.sgBlocks.add((Setting) this.antiCrafting);

        // ★ 这里**不能**写 INSTANCE = this。
        //   构造函数在启动扫描模块时就执行，INSTANCE 会一直被这个实例占着，
        //   于是「模块没开」时 isBlocked 照样返回 true —— 黑名单方块右键全被拦，
        //   玩家看到的现象是「防误触没开却点不了」，必须「开一次再关」把它置回 null 才恢复。
        //   INSTANCE 只由 onActivate / onDeactivate 维护。
    }

    @Override
    public void onActivate() {
        INSTANCE = this;
    }

    @Override
    public void onDeactivate() {
        INSTANCE = null;
    }

    /** mixin 用：这个方块是否该被拦 */
    public static boolean isBlocked(Block block) {
        AntiMisclick self = INSTANCE;
        // ★ 双保险：就算 INSTANCE 因为别的路径被留着，模块没激活也一律放行。
        if (self == null || !self.isActive() || block == null) return false;

        try {
            // 1) 禁用交互（原「禁用铁砧交互」）
            if (self.antiAnvil.get() && block instanceof AnvilBlock) return true;
            if (self.antiGrindstone.get() && block instanceof GrindstoneBlock) return true;
            if (self.antiSmithing.get() && block instanceof SmithingTableBlock) return true;
            if (self.antiEnchant.get() && block instanceof EnchantingTableBlock) return true;
            if (self.antiCrafting.get() && block instanceof CraftingTableBlock) return true;

            // 2) 用户自己的黑名单
            List<Block> list = self.blocks.get();
            if (list != null && list.contains(block)) return true;

            // 3) 内置预设（开关控制，不动用户列表）
            return self.usePreset.get() && PRESET.contains(block);
        }
        catch (Throwable t) {
            return false;
        }
    }

    /** 是否要提示 */
    public static boolean shouldNotify() {
        AntiMisclick self = INSTANCE;
        return self != null && self.isActive() && self.notify.get();
    }
}
