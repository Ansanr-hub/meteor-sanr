/*
 * sanr：聊天栏背景 + 定时清理
 */
package com.xiaohe66.mc.meteor.lotus;

import meteordevelopment.meteorclient.events.world.TickEvent;
import meteordevelopment.meteorclient.mixininterface.IChatHud;
import meteordevelopment.meteorclient.settings.BoolSetting;
import meteordevelopment.meteorclient.settings.IntSetting;
import meteordevelopment.meteorclient.settings.KeybindSetting;
import meteordevelopment.meteorclient.settings.Setting;
import meteordevelopment.meteorclient.settings.SettingGroup;
import meteordevelopment.meteorclient.systems.modules.Module;
import meteordevelopment.meteorclient.utils.misc.Keybind;
import meteordevelopment.orbit.EventHandler;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.components.ChatComponent;
import net.minecraft.client.multiplayer.chat.GuiMessage;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * 聊天栏：背景透明度 + 一键清空 + 定时清理。
 *
 * <h2>★ 背景实现方式（2026-11-07 重写，之前 mixin 两年都没打中）</h2>
 * 26.2 的聊天背景 alpha 取自原版设置 {@code Options.textBackgroundOpacity()}，
 * {@code ChatComponent.extractRenderState} 里每行背景画的是
 * {@code ARGB.black(行alpha × textBackgroundOpacity)}。
 * 所以本模块直接驱动这个原版设置，关模块时还原成接管前的值。
 *
 * <h2>★ 定时清理（2026-11-10）</h2>
 * 用墙钟时间计时（{@link System#currentTimeMillis()}，不会因为掉帧 / 暂停而漂移）；
 * 清理前 30 / 10 / 5 / 4 / 3 / 2 / 1 秒给提示。
 *
 * <p><b>不刷屏的关键</b>：提示不是「一秒新增一条」，而是
 * 「先把上一条删掉，再发新的一条」，屏幕上自始至终只有一行；
 * 另外每条提示带 {@link #NOTICE_MARK} 标记，超过保留秒数后从
 * {@code ChatComponent.allMessages} 里移除并重建显示行，彻底消失。
 * 发消息走 Meteor 的 {@link IChatHud#meteor$add(Component, int)}（同 id 会覆盖旧消息），
 * 即使反射删除失效也不会堆成一片。
 *
 * <p>删除单条消息的实现：{@code allMessages} / {@code refreshTrimmedMessages()}
 * 在 26.2 都是 private，原版只暴露按签名删除，客户端自发消息没有签名。
 * 这里缓存反射句柄（每轮只查一次），失败就降级成「不自动删」而不影响清理本身。
 */
public class ChatBar extends Module {

    public static ChatBar INSTANCE;

    private final SettingGroup sgMain = this.settings.getDefaultGroup();
    private final SettingGroup sgTimed = this.settings.createGroup("定时清理");

    public final Setting<Boolean> hideBackground = new BoolSetting.Builder()
        .name("不显示背景")
        .description("聊天栏完全透明，只留文字（等于「文字背景不透明度」0%）。")
        .defaultValue(false)
        .onChanged(v -> update())
        .build();

    public final Setting<Integer> bgAlpha = new IntSetting.Builder()
        .name("背景不透明度（%）")
        .description("0 = 完全透明，50 = 原版默认（半透明黑），100 = 全黑不透明。")
        .defaultValue(50)
        .range(0, 100)
        .sliderRange(0, 100)
        .visible(() -> !this.hideBackground.get())
        .onChanged(v -> update())
        .build();

    /** 一键清空聊天记录（按钮） */
    public final Setting<Boolean> clearHistory = new ButtonSetting(
        "删除聊天记录",
        "清空聊天栏里的【所有历史消息】—— 包括往上翻页能看到的部分，\n"
            + "以及输入框里按 ↑ 出现过的说话记录（指令历史保留）。\n"
            + "★ 只清当前会话，logs/ 里的日志文件不动。\n"
            + "★ 防误触：需要在 5 秒内连点两次「清空」才会执行。",
        "清空", () -> clearChatHistory());

    // ---------------------------------------------------------------- 定时清理设置

    public final Setting<Boolean> autoClear = new BoolSetting.Builder()
        .name("启用定时清理")
        .description("按下面设定的间隔自动清空聊天栏（含历史消息）。模块关掉时不计时。")
        .defaultValue(false)
        .onChanged(v -> resetTimer())
        .build();

    public final Setting<Integer> intervalMinutes = new IntSetting.Builder()
        .name("清理间隔（分钟）")
        .description("1 ~ 10080 分钟（1 分钟到 7 天）。改这个设置会立刻重新开始计时。")
        .defaultValue(10)
        .range(1, 10080)
        .sliderRange(1, 180)
        .onChanged(v -> resetTimer())
        .build();

    public final Setting<Boolean> countdown = new BoolSetting.Builder()
        .name("倒计时提示")
        .description("清理前 30 / 10 / 5 / 4 / 3 / 2 / 1 秒在聊天栏提示。\n"
            + "同一条消息反复更新，不会一条条堆在聊天栏里。")
        .defaultValue(true)
        .visible(() -> this.autoClear.get())
        .build();

    public final Setting<Integer> noticeLife = new IntSetting.Builder()
        .name("提示保留（秒）")
        .description("提示发出后超过这个秒数就自动从聊天栏删除，默认 3 秒。")
        .defaultValue(3)
        .range(1, 15)
        .sliderRange(1, 10)
        .visible(() -> this.autoClear.get())
        .build();

    public final Setting<Boolean> ignoreOnceBtn = new ButtonSetting(
        "忽略本次清理",
        "点一下：到清理时间不清空，直接开始下一轮计时（只影响这一轮）。\n"
            + "★ 游戏里更方便的是绑下面的快捷键，看到倒计时提示直接按。",
        "忽略本次", () -> ignoreThisCycle());

    public final Setting<Keybind> ignoreKeybind = new KeybindSetting.Builder()
        .name("忽略本次快捷键")
        .description("游戏里按一下 = 跳过这一轮清理，继续下一轮计时。默认未绑定。")
        .defaultValue(Keybind.none())
        .action(() -> ignoreThisCycle())
        .build();

    // ---------------------------------------------------------------- 常量 / 状态

    /** 提示消息的唯一标记（放在 Style.insertion 里，纯客户端、不会发包） */
    private static final String NOTICE_MARK = "sanr.chatbar.timed.notice";
    /** 走 Meteor 的消息覆盖机制用的 id，取大数避开别的模块 */
    private static final int NOTICE_ID = 0x53414E52;
    private static final Set<Integer> WARN_AT = Set.of(30, 10, 5, 4, 3, 2, 1);

    /** 接管前原版的「文字背景不透明度」（关模块时还原） */
    private double savedOpacity = -1.0;
    private boolean saved = false;

    /** 二次确认：5 秒内连点两次才执行 */
    private long clearArmedUntil = 0L;

    /** 下一次清理的墙钟时间（0 = 还没开始计时） */
    private long nextClearAt = 0L;
    /** 本轮已经提示过的秒数，避免同一秒重复发 */
    private final Set<Integer> fired = new HashSet<>();
    /** 「忽略本次」标记：到点不清，直接开下一轮 */
    private boolean skipOnce = false;

    /** 当前是否有一条存活的提示，以及它的过期时间 */
    private boolean noticeAlive = false;
    private long noticeExpireAt = 0L;

    /** 反射句柄缓存；失败一次就不再反复抛异常 */
    private static Field allMessagesField;
    private static Method refreshMethod;
    private static boolean reflectBroken = false;

    public ChatBar() {
        super(Sanr.SANR, "聊天栏", "自定义聊天栏背景的透明度，并可定时清空聊天栏。");
        INSTANCE = this;
        this.sgMain.add((Setting) this.hideBackground);
        this.sgMain.add((Setting) this.bgAlpha);
        this.sgMain.add((Setting) this.clearHistory);

        this.sgTimed.add((Setting) this.autoClear);
        this.sgTimed.add((Setting) this.intervalMinutes);
        this.sgTimed.add((Setting) this.countdown);
        this.sgTimed.add((Setting) this.noticeLife);
        this.sgTimed.add((Setting) this.ignoreOnceBtn);
        this.sgTimed.add((Setting) this.ignoreKeybind);
    }

    // ---------------------------------------------------------------- 计时

    private void resetTimer() {
        long mins = Math.max(1, this.intervalMinutes.get());
        this.nextClearAt = System.currentTimeMillis() + mins * 60_000L;
        this.fired.clear();
        // 改间隔 / 重开模块 = 全新一轮，之前那次「忽略」不该带过来
        this.skipOnce = false;
    }

    @EventHandler
    private void onTick(TickEvent.Post event) {
        long now = System.currentTimeMillis();

        // ① 提示过期：不管定时清理开没开，残留的提示都要收掉
        if (this.noticeAlive && now >= this.noticeExpireAt) {
            removeNotices();
            this.noticeAlive = false;
        }

        if (!this.autoClear.get()) {
            this.nextClearAt = 0L;
            return;
        }
        if (mc.gui == null || mc.gui.hud == null) return;
        if (this.nextClearAt <= 0L) resetTimer();

        long left = this.nextClearAt - now;
        if (left <= 0L) {
            doClearCycle(now);
            return;
        }

        // ② 倒计时提示：掉帧跳过的秒数就跳过，不补发（补发才会刷屏）
        if (this.countdown.get() && !this.skipOnce) {
            int sec = (int) ((left + 999L) / 1000L);
            if (WARN_AT.contains(sec) && this.fired.add(sec)) {
                sendCountdown(sec);
            }
        }
    }

    /** 到点了：删提示 → 清 / 跳过 → 开下一轮 */
    private void doClearCycle(long now) {
        removeNotices();
        this.noticeAlive = false;

        if (this.skipOnce) {
            this.skipOnce = false;
            sendIgnoredNotice();
        }
        else {
            doClearChat();   // 定时清理不发「已清空」，清完就是干净的
        }

        this.nextClearAt = now + Math.max(1, this.intervalMinutes.get()) * 60_000L;
        this.fired.clear();
    }

    /** 按钮 / 快捷键：忽略这一轮清理 */
    private void ignoreThisCycle() {
        if (!this.isActive() || !this.autoClear.get()) {
            info("§7[聊天栏] §e定时清理没开，无需忽略");
            return;
        }
        if (this.skipOnce) {
            info("§7[聊天栏] §e本次已经设为忽略了");
            return;
        }
        this.skipOnce = true;
        // 忽略后不再发 5/4/3/2/1，只留这一条反馈（同样会自动消失）
        removeNotices();
        sendIgnoredNotice();
    }

    // ---------------------------------------------------------------- 提示消息

    private void sendCountdown(int sec) {
        MutableComponent c = Component.literal("[定时清理] ").withStyle(ChatFormatting.GRAY)
            .append(Component.literal(sec + " 秒后").withStyle(ChatFormatting.YELLOW))
            .append(Component.literal(" 清空聊天栏").withStyle(ChatFormatting.GRAY))
            .append(Component.literal("  |  ").withStyle(ChatFormatting.DARK_GRAY));

        Keybind kb = this.ignoreKeybind.get();
        String hint = (kb != null && kb.isSet())
            ? "按 " + kb + " 忽略本次"
            : "点设置里的「忽略本次」可跳过";
        c.append(Component.literal(hint).withStyle(ChatFormatting.AQUA));
        postNotice(c);
    }

    private void sendIgnoredNotice() {
        MutableComponent c = Component.literal("[定时清理] ").withStyle(ChatFormatting.GRAY)
            .append(Component.literal("已忽略本次").withStyle(ChatFormatting.GREEN))
            .append(Component.literal("，").withStyle(ChatFormatting.GRAY))
            .append(Component.literal(Math.max(1, this.intervalMinutes.get()) + " 分钟后")
                .withStyle(ChatFormatting.YELLOW))
            .append(Component.literal("重新计时").withStyle(ChatFormatting.GRAY));
        postNotice(c);
    }

    /** 发一条提示：先删旧的（不刷屏），再发新的，并登记过期时间 */
    private void postNotice(Component text) {
        if (mc.gui == null || mc.gui.hud == null) return;
        var chat = mc.gui.hud.getChat();
        if (chat == null) return;

        MutableComponent c = Component.empty()
            .append(text)
            .withStyle(s -> s.withInsertion(NOTICE_MARK));

        removeNotices();
        try {
            // Meteor 的 id 覆盖机制：同 id 的旧消息会被它自己清掉。
            // 双保险 —— 万一反射删除失效，屏幕上依然只有一条。
            if (chat instanceof IChatHud ih) ih.meteor$add(c, NOTICE_ID);
            else chat.addClientSystemMessage(c);
        }
        catch (Throwable t) {
            try { chat.addClientSystemMessage(c); }
            catch (Throwable ignored) { return; }
        }

        this.noticeAlive = true;
        this.noticeExpireAt = System.currentTimeMillis()
            + Math.max(1, this.noticeLife.get()) * 1000L;
    }

    /** 递归判断一条消息是不是我们发的提示 */
    private static boolean isNotice(Component c) {
        if (c == null) return false;
        if (NOTICE_MARK.equals(c.getStyle().getInsertion())) return true;
        // 兜底：有些 mod 会重建 Component 丢掉 Style，用可见前缀认回来
        if (c.getString().startsWith("[定时清理]")) return true;
        for (Component s : c.getSiblings()) {
            if (isNotice(s)) return true;
        }
        return false;
    }

    /** 从聊天栏里删掉所有提示消息 */
    private void removeNotices() {
        if (reflectBroken || mc.gui == null || mc.gui.hud == null) return;
        try {
            var chat = mc.gui.hud.getChat();
            if (chat == null) return;
            if (allMessagesField == null) {
                allMessagesField = ChatComponent.class.getDeclaredField("allMessages");
                allMessagesField.setAccessible(true);
                refreshMethod = ChatComponent.class.getDeclaredMethod("refreshTrimmedMessages");
                refreshMethod.setAccessible(true);
            }
            @SuppressWarnings("unchecked")
            List<GuiMessage> all = (List<GuiMessage>) allMessagesField.get(chat);
            int before = all.size();
            all.removeIf(m -> isNotice(m.content()));
            if (all.size() != before) refreshMethod.invoke(chat);
        }
        catch (Throwable t) {
            // 降级：不自动删，但清理功能照常，Meteor 的 id 覆盖仍保证不刷屏
            reflectBroken = true;
        }
    }

    // ---------------------------------------------------------------- 清空 / 背景

    /** 二次确认：5 秒内连点两次才执行 */
    private void clearChatHistory() {
        long now = System.currentTimeMillis();
        if (now > this.clearArmedUntil) {
            this.clearArmedUntil = now + 5000L;
            info("§7[聊天栏] §e再点一次「清空」确认（5 秒内有效）");
            return;
        }
        this.clearArmedUntil = 0L;
        doClearChat();
        info("§7[聊天栏] §a聊天记录已清空");
    }

    /** 真正执行清空（定时清理也走这里，不带二次确认） */
    private void doClearChat() {
        try {
            if (mc.gui == null || mc.gui.hud == null) return;
            var chat = mc.gui.hud.getChat();
            if (chat == null) return;

            // ★ 必须传 false：ChatPatches 8.0 的 ChatComponentMixin.clear(boolean, CallbackInfo)
            //  只在 !clearHistory 时执行「清原版 allMessages/trimmedMessages + ChatLog.clearMessages/
            //  clearHistory」，然后无条件 ci.cancel()。传 true 会跳过清理块、原版又被取消，
            //  结果什么都没发生 —— 这就是之前「清空没用」的原因。
            chat.clearMessages(false);
        }
        catch (Throwable t) {
            info("§c清空聊天记录失败：%s", t);
        }
    }

    /** 把模块设置写进原版「文字背景不透明度」—— 聊天背景的 alpha 就是它 */
    private void apply() {
        if (mc.options == null) return;
        if (!this.saved) {
            this.savedOpacity = mc.options.textBackgroundOpacity().get();
            this.saved = true;
        }
        double v = this.hideBackground.get() ? 0.0 : this.bgAlpha.get() / 100.0;
        mc.options.textBackgroundOpacity().set(v);
    }

    /** 设置变了：只有模块开着才写进去（关着时改设置不碰原版） */
    private void update() {
        if (!this.isActive()) return;
        apply();
    }

    @Override
    public void onActivate() {
        apply();
        resetTimer();
        int pct = (int) Math.round((this.hideBackground.get() ? 0.0
            : this.bgAlpha.get() / 100.0) * 100.0);
        info("§7[聊天栏] 背景不透明度 → §a%d%%§7（原版设置：选项 → 聊天设置 → 文字背景不透明度）", pct);
    }

    @Override
    public void onDeactivate() {
        if (this.saved && mc.options != null) {
            mc.options.textBackgroundOpacity().set(this.savedOpacity);
            this.saved = false;
        }
        // 关模块时不留下半截倒计时提示
        removeNotices();
        this.noticeAlive = false;
        this.noticeExpireAt = 0L;
        this.skipOnce = false;
        this.fired.clear();
        this.nextClearAt = 0L;
    }
}
