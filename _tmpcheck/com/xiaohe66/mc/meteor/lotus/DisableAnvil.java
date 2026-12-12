/*
 * 26.2 新增：禁用铁砧交互
 */
package com.xiaohe66.mc.meteor.lotus;

import meteordevelopment.meteorclient.settings.BoolSetting;
import meteordevelopment.meteorclient.settings.Setting;
import meteordevelopment.meteorclient.settings.SettingGroup;
import meteordevelopment.meteorclient.systems.modules.Module;

/**
 * 「禁用铁砧交互」模块
 *
 * <p>开启后右键铁砧不会再打开界面。拦截点在
 * {@code MultiPlayerGameMode.useItemOn} 的入口 —— 也就是**发包之前**，
 * 所以服务端根本收不到这次交互。
 *
 * <p>另外提供几个同类方块的开关（砂轮 / 锻造台 / 附魔台 / 工作台），默认关闭。
 */
public class DisableAnvil extends Module {

    /** mixin 读这个实例；模块未启用时为 null */
    public static volatile DisableAnvil INSTANCE = null;

    public final SettingGroup sgBlocks;

    public final Setting<Boolean> antiAnvil = new BoolSetting.Builder()
        .name("铁砧")
        .description("禁止与铁砧交互（含损坏的铁砧）。")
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

    public DisableAnvil() {
        super(Sanr.SANR, "禁用铁砧交互", "右键铁砧（或指定方块）不再打开界面。");

        this.sgBlocks = this.settings.getDefaultGroup();
        this.sgBlocks.add((Setting)this.antiAnvil);
        this.sgBlocks.add((Setting)this.antiGrindstone);
        this.sgBlocks.add((Setting)this.antiSmithing);
        this.sgBlocks.add((Setting)this.antiEnchant);
        this.sgBlocks.add((Setting)this.antiCrafting);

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

    /** mixin 用：这个方块是否该被拦 */
    public static boolean isBlocked(net.minecraft.world.level.block.Block block) {
        DisableAnvil self = INSTANCE;
        if (self == null || block == null) return false;

        if (self.antiAnvil.get()
            && block instanceof net.minecraft.world.level.block.AnvilBlock) {
            return true;
        }
        if (self.antiGrindstone.get()
            && block instanceof net.minecraft.world.level.block.GrindstoneBlock) {
            return true;
        }
        if (self.antiSmithing.get()
            && block instanceof net.minecraft.world.level.block.SmithingTableBlock) {
            return true;
        }
        if (self.antiEnchant.get()
            && block instanceof net.minecraft.world.level.block.EnchantingTableBlock) {
            return true;
        }
        if (self.antiCrafting.get()
            && block instanceof net.minecraft.world.level.block.CraftingTableBlock) {
            return true;
        }
        return false;
    }
}
