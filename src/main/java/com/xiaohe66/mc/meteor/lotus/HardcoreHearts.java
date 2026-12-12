/*
 * sanr：显示（极限血条 + 村民交易）
 */
package com.xiaohe66.mc.meteor.lotus;

import meteordevelopment.meteorclient.events.render.Render2DEvent;
import meteordevelopment.meteorclient.settings.BoolSetting;
import meteordevelopment.meteorclient.settings.ColorSetting;
import meteordevelopment.meteorclient.settings.DoubleSetting;
import meteordevelopment.meteorclient.settings.IntSetting;
import meteordevelopment.meteorclient.settings.Setting;
import meteordevelopment.meteorclient.settings.SettingGroup;
import meteordevelopment.meteorclient.settings.StringSetting;
import meteordevelopment.meteorclient.systems.modules.Module;
import meteordevelopment.meteorclient.utils.render.color.SettingColor;
import meteordevelopment.orbit.EventHandler;

/**
 * 「显示」—— 显示类小功能集合。
 *
 * <ul>
 *   <li>极限模式血条（抄原版 hardcore 贴图）</li>
 *   <li>村民交易（原独立模块已并入此处）</li>
 *   <li>血量显示（原独立模块已并入此处，见 {@link HealthDisplay}）</li>
 * </ul>
 */
public class HardcoreHearts extends Module {

    /** 给 mixin 读：是否强制极限模式血条 */
    public static volatile boolean FORCE_HARDCORE = false;
    /** 给 mixin 读：附魔等级用阿拉伯数字（V -> 5、III -> 3） */
    public static volatile boolean ARABIC_ENCHANT_LEVEL = false;

    private static HardcoreHearts INSTANCE;

    public static HardcoreHearts get() {
        return INSTANCE;
    }

    public final SettingGroup sgGeneral = this.settings.getDefaultGroup();

    /** 汉化 Meteor 界面（字典替换） */
    public final Setting<Boolean> chineseUi = new BoolSetting.Builder()
        .name("界面汉化")
        .description("把 Meteor 界面里的常见英文标签换成中文（字典精确匹配）。")
        .defaultValue(true)
        .build();

    public final Setting<Boolean> hardcoreHearts = new BoolSetting.Builder()
        .name("极限模式血条")
        .description("把血条换成原版极限模式贴图。")
        .defaultValue(true)
        .build();

    /** 附魔等级 V/III -> 5/3 */
    public final Setting<Boolean> arabicEnchantLevel = new BoolSetting.Builder()
        .name("附魔等级用阿拉伯数字")
        .description("把物品提示里的附魔等级从罗马数字改成阿拉伯数字：V -> 5、III -> 3。\n"
            + "附魔书、已附魔的装备/武器提示都生效，只改显示，不改实际等级。")
        .defaultValue(false)
        .onChanged(v -> ARABIC_ENCHANT_LEVEL = v)
        .build();

    // ================= 村民交易 =================

    // ---- 状态提示（自由相机等开关时短暂显示一行字）----
    public final SettingGroup sgToast = this.settings.createGroup("状态提示");

    public final Setting<Boolean> toastEnabled = new BoolSetting.Builder()
        .name("启用状态提示")
        .description("自由相机开/关时，在屏幕上短暂显示一行字。")
        .defaultValue(false)
        .build();

    /** 立刻弹一次，用来确认「提示本身能不能显示」（不依赖任何自由相机状态） */
    public final ButtonSetting toastTestBtn = new ButtonSetting(
        "测试提示",
        "点一下立刻在屏幕上显示一次提示（用「开启文字」的内容）。\\n"
            + "用来区分「提示画不出来」和「自由相机状态没被检测到」——\\n"
            + "如果点了能看到，说明绘制正常，问题在状态检测。",
        "立刻显示一次",
        () -> StatusToast.showNow(this));

    /** 只在「开」时提示（关掉可以避免自由相机自动关闭时突然冒一行字） */
    public final Setting<Boolean> toastOnEnable = new BoolSetting.Builder()
        .name("开启时提示")
        .description("自由相机打开时提示。关掉 = 只在关闭时提示。")
        .defaultValue(true)
        .visible(this.toastEnabled::get)
        .build();

    /** 只在「关」时提示 */
    public final Setting<Boolean> toastOnDisable = new BoolSetting.Builder()
        .name("关闭时提示")
        .description("自由相机关闭时提示。\n"
            + "★ 见不到想要的提示时先看这两项：两个都关掉就完全不会弹。")
        .defaultValue(true)
        .visible(this.toastEnabled::get)
        .build();

    /**
     * 是否也识别其它模组的自由相机（Tweelix / Tweakeroo）。
     *
     * <p>★ 默认开：这台机器实测**慧星自己的 Freecam 从没被激活过**
     * （modules.nbt 里连条目都没有），真正在用的很可能是 Tweelix 的 FreeCam，
     * 或者 Tweakeroo 的。只认慧星就永远收不到状态变化 → 一行都不弹。
     */
    public final Setting<Boolean> toastWatchOtherFreecam = new BoolSetting.Builder()
        .name("也识别其它自由相机")
        .description("同时识别 Tweelix / Tweakeroo 的自由相机。默认开。\n"
            + "★ 如果你只用慧星的，可以关掉，避免别的模组残留状态干扰。")
        .defaultValue(true)
        .visible(this.toastEnabled::get)
        .build();

    public final Setting<String> toastOnText = new StringSetting.Builder()
        .name("开启文字")
        .description("自由相机打开时显示的内容。留空 = 这次不显示。")
        .defaultValue("自由相机：开")
        .visible(this.toastEnabled::get)
        .build();

    public final Setting<String> toastOffText = new StringSetting.Builder()
        .name("关闭文字")
        .description("自由相机关闭时显示的内容。留空 = 这次不显示。")
        .defaultValue("自由相机：关")
        .visible(this.toastEnabled::get)
        .build();

    public final Setting<Double> toastDuration = new DoubleSetting.Builder()
        .name("显示时长(秒)")
        .description("触发后显示多少秒，然后自动消失。")
        .defaultValue(3.0)
        .range(0.2, 30.0)
        .sliderRange(0.5, 10.0)
        .visible(this.toastEnabled::get)
        .build();

    public final Setting<Integer> toastX = new IntSetting.Builder()
        .name("提示 X")
        .defaultValue(10)
        .range(-2000, 4000)
        .sliderRange(-100, 1200)
        .visible(this.toastEnabled::get)
        .build();

    public final Setting<Integer> toastY = new IntSetting.Builder()
        .name("提示 Y")
        .defaultValue(40)
        .range(-2000, 4000)
        .sliderRange(-100, 800)
        .visible(this.toastEnabled::get)
        .build();

    public final Setting<Double> toastScale = new DoubleSetting.Builder()
        .name("提示大小")
        .description("1.0 = 原版字号。")
        .defaultValue(1.5)
        .range(0.4, 4.0)
        .sliderRange(0.6, 3.0)
        .visible(this.toastEnabled::get)
        .build();

    public final Setting<SettingColor> toastColor = new ColorSetting.Builder()
        .name("提示文字颜色")
        .defaultValue(new SettingColor(255, 255, 255, 255))
        .visible(this.toastEnabled::get)
        .build();

    public final Setting<SettingColor> toastBgColor = new ColorSetting.Builder()
        .name("提示背景颜色")
        .defaultValue(new SettingColor(0, 0, 0, 140))
        .visible(this.toastEnabled::get)
        .build();

    public final Setting<Boolean> toastBgOn = new BoolSetting.Builder()
        .name("提示显示背景")
        .defaultValue(true)
        .visible(this.toastEnabled::get)
        .build();

    public final SettingGroup sgVillager = this.settings.createGroup("村民交易");

    public final Setting<Boolean> villagerEnabled = new BoolSetting.Builder()
        .name("启用村民交易")
        .description("看向村民时在屏幕上显示它的交易内容。")
        .defaultValue(true)
        .build();

    public final Setting<Integer> vPosX = new IntSetting.Builder()
        .name("位置 X").defaultValue(10)
        .min(-2000).max(4000).sliderRange(0, 1920).build();

    public final Setting<Integer> vPosY = new IntSetting.Builder()
        .name("位置 Y").defaultValue(10)
        .min(-2000).max(2000).sliderRange(0, 1000).build();

    public final Setting<Integer> vFontSize = new IntSetting.Builder()
        .name("字体大小").description("10 = 原版大小。")
        .defaultValue(10).min(4).max(40).sliderRange(6, 28).build();

    public final Setting<SettingColor> vTextColor = new ColorSetting.Builder()
        .name("文字颜色").defaultValue(new SettingColor(255, 255, 255, 255)).build();

    public final Setting<SettingColor> vSubColor = new ColorSetting.Builder()
        .name("次要文字颜色").defaultValue(new SettingColor(170, 170, 170, 255)).build();

    public final Setting<SettingColor> vBgColor = new ColorSetting.Builder()
        .name("背景颜色").defaultValue(new SettingColor(0, 0, 0, 140)).build();

    public final Setting<Boolean> vShowBackground = new BoolSetting.Builder()
        .name("显示背景").defaultValue(true).build();

    public final Setting<Boolean> vShowPrice = new BoolSetting.Builder()
        .name("显示价格").defaultValue(true).build();

    public final Setting<Boolean> vShowProfession = new BoolSetting.Builder()
        .name("显示职业和等级").defaultValue(true).build();

    public final Setting<Boolean> vShowHint = new BoolSetting.Builder()
        .name("未获取时显示提示").defaultValue(true).build();

    public final Setting<Boolean> vDebug = new BoolSetting.Builder()
        .name("调试").defaultValue(false).build();

    public final Setting<String> vHintText = new StringSetting.Builder()
        .name("提示文字")
        .defaultValue("按一次交互键打开交易界面即可记录")
        .wide().build();

    public final Setting<Integer> vLineHeight = new IntSetting.Builder()
        .name("行高").defaultValue(12).min(6).max(40).sliderRange(8, 28).build();

    public final Setting<Integer> vMaxRows = new IntSetting.Builder()
        .name("最多显示条数").defaultValue(6).min(1).max(20).sliderRange(1, 12).build();

    // ------------------------------------------------------------------
    // 血量显示（原「血量显示」模块，已并入本模块）
    // ★ 设置名全部带「血量」前缀：Meteor 的设置在模块内按名字唯一，
    //   村民交易那组已经占了「位置 X / 位置 Y / 字体大小」等名字。
    // ★ 默认值是按用户原来那套配置写的（小数 2 位 / 0.7 号 / 1,87 / 绿），
    //   合过来之后外观不变，不用重新调。
    // ------------------------------------------------------------------
    public final SettingGroup sgHealth = this.settings.createGroup("血量显示");

    public final Setting<Boolean> hEnabled = new BoolSetting.Builder()
        .name("显示血量")
        .description("在屏幕上显示自己的当前血量。")
        .defaultValue(true)
        .onChanged(v -> HealthDisplay.invalidate())
        .build();

    public final Setting<String> hLabel = new StringSetting.Builder()
        .name("血量文字")
        .description("数字前面的文字。留空就只显示 20.00。")
        .defaultValue("血量: ")
        .onChanged(v -> HealthDisplay.invalidate())
        .build();

    public final Setting<Integer> hDecimals = new IntSetting.Builder()
        .name("血量小数位数")
        .description("0 = 20，1 = 20.0，2 = 20.00。")
        .defaultValue(2).min(0).max(2).sliderRange(0, 2)
        .onChanged(v -> HealthDisplay.invalidate())
        .build();

    public final Setting<Double> hFontSize = new DoubleSetting.Builder()
        .name("血量字号")
        .description("1.0 = 原版大小。")
        .defaultValue(0.7).min(0.5).max(4.0).sliderRange(0.5, 3.0)
        .onChanged(v -> HealthDisplay.invalidate())
        .build();

    public final Setting<Integer> hPosX = new IntSetting.Builder()
        .name("血量位置 X")
        .defaultValue(1).min(0).max(4000).sliderRange(0, 2000)
        .build();

    public final Setting<Integer> hPosY = new IntSetting.Builder()
        .name("血量位置 Y")
        .description("位置可以直接用 Shift+左键拖，或在 HUD 编辑器里拖。")
        .defaultValue(87).min(0).max(4000).sliderRange(0, 2000)
        .build();

    public final Setting<SettingColor> hTextColor = new ColorSetting.Builder()
        .name("血量颜色")
        .defaultValue(new SettingColor(69, 230, 35, 255))
        .onChanged(v -> HealthDisplay.invalidate())
        .build();

    public final Setting<Boolean> hHideInScreens = new BoolSetting.Builder()
        .name("血量界面中隐藏")
        .description("打开背包、聊天、设置等任何界面时不显示。\n"
            + "★ HUD 编辑器不算界面，仍能显示并拖动。")
        .defaultValue(true)
        .onChanged(v -> HealthDisplay.invalidate())
        .build();

    public HardcoreHearts() {
        // ★ 2026-11-18：原名「显示」和别的 addon 撞名，Meteor 的 Modules.add
        //   会 removeIf 同名模块 → 我们这个被挤掉，事件不注册、状态提示完全不工作。
        //   加 sanr 前缀彻底避开（和「sanr教程」同理）。
        super(Sanr.SANR, "sanr显示", "显示类功能：极限模式血条、村民交易信息、状态提示。");
        INSTANCE = this;

        this.sgGeneral.add((Setting) this.chineseUi);
        this.sgGeneral.add((Setting) this.hardcoreHearts);
        this.sgGeneral.add((Setting) this.arabicEnchantLevel);

        this.sgToast.add((Setting) this.toastEnabled);
        this.sgToast.add((Setting) this.toastTestBtn);
        this.sgToast.add((Setting) this.toastOnEnable);
        this.sgToast.add((Setting) this.toastOnDisable);
        this.sgToast.add((Setting) this.toastWatchOtherFreecam);
        this.sgToast.add((Setting) this.toastOnText);
        this.sgToast.add((Setting) this.toastOffText);
        this.sgToast.add((Setting) this.toastDuration);
        this.sgToast.add((Setting) this.toastX);
        this.sgToast.add((Setting) this.toastY);
        this.sgToast.add((Setting) this.toastScale);
        this.sgToast.add((Setting) this.toastColor);
        this.sgToast.add((Setting) this.toastBgColor);
        this.sgToast.add((Setting) this.toastBgOn);

        this.sgVillager.add((Setting) this.villagerEnabled);
        this.sgVillager.add((Setting) this.vPosX);
        this.sgVillager.add((Setting) this.vPosY);
        this.sgVillager.add((Setting) this.vFontSize);
        this.sgVillager.add((Setting) this.vTextColor);
        this.sgVillager.add((Setting) this.vSubColor);
        this.sgVillager.add((Setting) this.vBgColor);
        this.sgVillager.add((Setting) this.vShowBackground);
        this.sgVillager.add((Setting) this.vShowPrice);
        this.sgVillager.add((Setting) this.vShowProfession);
        this.sgVillager.add((Setting) this.vShowHint);
        this.sgVillager.add((Setting) this.vHintText);
        this.sgVillager.add((Setting) this.vDebug);
        this.sgVillager.add((Setting) this.vLineHeight);
        this.sgVillager.add((Setting) this.vMaxRows);

        this.sgHealth.add((Setting) this.hEnabled);
        this.sgHealth.add((Setting) this.hLabel);
        this.sgHealth.add((Setting) this.hDecimals);
        this.sgHealth.add((Setting) this.hFontSize);
        this.sgHealth.add((Setting) this.hPosX);
        this.sgHealth.add((Setting) this.hPosY);
        this.sgHealth.add((Setting) this.hTextColor);
        this.sgHealth.add((Setting) this.hHideInScreens);
    }

    @Override
    public void onActivate() {
        FORCE_HARDCORE = this.hardcoreHearts.get();
        ARABIC_ENCHANT_LEVEL = this.arabicEnchantLevel.get();
        ZhCn.ENABLED = this.chineseUi.get();
    }

    @Override
    public void onDeactivate() {
        FORCE_HARDCORE = false;
        ARABIC_ENCHANT_LEVEL = false;
        ZhCn.ENABLED = false;
    }



    /** 状态提示渲染异常只打一次 */
    private static boolean toastErrLogged = false;

    @EventHandler
    private void onRender2D(Render2DEvent event) {
        FORCE_HARDCORE = this.hardcoreHearts.get();
        ZhCn.ENABLED = this.chineseUi.get();
        if (this.villagerEnabled.get()) {
            try {
                VillagerTrades.render(event);
            }
            catch (Throwable ignored) {
            }
        }
        if (this.hEnabled.get()) {
            try {
                HealthDisplay.render(event);
            }
            catch (Throwable ignored) {
            }
        }
        if (this.toastEnabled.get()) {
            try {
                // ★ update 每帧只做「模块状态布尔比较」，文字/样式设置只在
                //   状态切换或真正要画时才读（见 StatusToast.renderIfVisible）
                StatusToast.update(this);
                StatusToast.renderIfVisible(event, this);
            }
            catch (Throwable t) {
                // ★ 别静默吞：之前这里 catch(Throwable ignored) 把所有问题都藏了，
                //   表现就是「提示完全不出现」且日志一条没有。只打第一次，避免刷屏。
                if (!toastErrLogged) {
                    toastErrLogged = true;
                    System.out.println("[sanr 状态提示] 异常（只打这一次）: " + t);
                    t.printStackTrace(System.out);
                }
            }
        }
    }
}
