/*
 * sanr：Meteor 界面汉化（字典替换）
 */
package com.xiaohe66.mc.meteor.lotus;

import java.util.HashMap;
import java.util.Map;

/** 只做精确匹配的英文 → 中文映射；不认识的原样返回。 */
public final class ZhCn {

    private ZhCn() {
    }

    public static volatile boolean ENABLED = false;

    private static final Map<String, String> MAP = new HashMap<>();

    static {
        // 分组 / 通用
        put("General", "通用");
        put("Animals", "动物");
        put("Monsters", "怪物");
        put("Ambient", "环境");
        put("Misc", "杂项");
        put("Water Creatures", "水生生物");
        put("Settings", "设置");

        // 按钮
        put("Select", "选择");
        put("Add", "添加");
        put("Reset", "重置");
        put("Clear", "清空");
        put("Apply", "应用");
        put("Default", "默认");
        put("Search", "搜索");
        put("Done", "完成");
        put("Cancel", "取消");
        put("Close", "关闭");
        put("Edit", "编辑");
        put("Remove", "移除");
        put("selected", "已选");

        // 模块面板
        put("Bind", "按键");
        put("None", "无");
        put("Toggle on bind release", "松开按键时切换");
        put("Chat Feedback", "聊天提示");
        put("Active", "已启用");
        put("Visible", "可见");

        // ---- 模块分类标题（Meteor/I18n 包没翻的） ----
        put("Combat", "战斗");
        put("Player", "玩家");
        put("Movement", "移动");
        put("Render", "渲染");
        put("World", "世界");

        // ---- 模块名：Meteor 本体（i18n 包里还是英文的） ----
        put("esp", "实体透视");

        // ---- 模块名：MeteorAdditions（英文来源：模块 title） ----
        put("auto-spectre", "死亡继续");
        put("spawn-items", "刷物品");
        put("translator", "聊天翻译");

        // ---- 模块名：其他 addon ----
        put("fill-esp", "填充ESP");

        // 列表标题
        put("Select Particles", "选择粒子");
        put("Select entities", "选择实体");
        put("Select Blocks", "选择方块");
        put("Select items", "选择物品");

        // 常见设置名
        put("Enabled", "启用");
        put("Show", "显示");
        put("Hide", "隐藏");
        put("Size", "大小");
        put("Color", "颜色");
        put("Speed", "速度");
        put("Range", "范围");
        put("Mode", "模式");
        put("Opacity", "不透明度");
        put("Scale", "缩放");
        put("Position", "位置");
        put("Add to Custom Category", "加入自定义分类");

        // ---- 粒子名（MC 官方没有译名，手写） ----
        put("Angry villager", "愤怒的村民");
        put("Ash", "灰烬");
        put("Block crack", "方块裂纹");
        put("Block marker", "方块标记");
        put("Bubble", "气泡");
        put("Campfire cosy smoke", "营火舒适烟");
        put("Campfire signal smoke", "营火信号烟");
        put("Charged", "充能");
        put("Cherry leaves", "樱花树叶");
        put("Cloud", "云");
        put("Copper", "铜");
        put("Copper fire flame", "铜火焰");
        put("Crimson spore", "绯红孢子");
        put("Crit", "暴击");
        put("Current down", "海流下");
        put("Current up", "海流上");
        put("Damage indicator", "伤害指示");
        put("Dolphin", "海豚");
        put("Dragon breath", "龙息");
        put("Dripping lava", "滴落的岩浆");
        put("Dripping water", "滴落的水");
        put("Dust", "尘埃");
        put("Dust color transition", "彩色尘埃过渡");
        put("Effect", "药水效果");
        put("Egg crack", "蛋裂纹");
        put("Elder guardian", "远古守卫者");
        put("Electric spark", "电火花");
        put("Emerald", "绿宝石");
        put("Enchant", "附魔");
        put("Enchanted hit", "附魔命中");
        put("End rod", "末地烛");
        put("Entity effect", "实体效果");
        put("Explosion", "爆炸");
        put("Explosion emitter", "爆炸发射器");
        put("Falling dripstone", "下落滴水石");
        put("Falling dust", "下落尘埃");
        put("Falling lava", "下落岩浆");
        put("Falling nectar", "下落花蜜");
        put("Falling water", "下落的水");
        put("Firefly", "萤火虫");
        put("Firework", "烟花");
        put("Fishing", "钓鱼");
        put("Flame", "火焰");
        put("Flash", "闪光");
        put("Freeze", "冻结");
        put("Geyser", "间歇泉");
        put("Geyser base", "间歇泉底座");
        put("Geyser plume", "间歇泉水柱");
        put("Geyser poof", "间歇泉喷气");
        put("Glow", "发光");
        put("Glow squid ink", "发光鱿鱼墨汁");
        put("Gold", "金");
        put("Grass", "草");
        put("Happy villager", "高兴的村民");
        put("Heart", "心");
        put("Horn", "号角");
        put("Infested", "被蚀");
        put("Item", "物品");
        put("Item slime", "黏液物品");
        put("Item snowball", "雪球物品");
        put("Landing", "着陆");
        put("Large smoke", "大烟雾");
        put("Lava", "岩浆");
        put("Lava pop", "岩浆气泡");
        put("Lingering potion", "滞留药水");
        put("Mob appearance", "生物出现");
        put("Mycelium", "菌丝");
        put("Nautilus", "鹦鹉螺");
        put("Note", "音符");
        put("Noxious gas", "毒气");
        put("Noxious gas cloud", "毒气团");
        put("Ominous", "不祥");
        put("Particle", "粒子");
        put("Pause mob growth", "暂停生物生长");
        put("Pink petals", "粉色花瓣");
        put("Poisoned", "中毒");
        put("Poof", "烟雾");
        put("Portal", "传送门");
        put("Potion", "药水");
        put("Raid", "袭击");
        put("Rain", "雨");
        put("Scrape", "刮削");
        put("Sculk charge", "幽匿充能");
        put("Sculk soul", "幽匿灵魂");
        put("Shriek", "尖啸");
        put("Small flame", "小火焰");
        put("Smoke", "烟雾");
        put("Smoke signal", "烟雾信号");
        put("Sneeze", "喷嚏");
        put("Snowflake", "雪花");
        put("Sonic boom", "音爆");
        put("Soul", "灵魂");
        put("Soul fire flame", "灵魂火焰");
        put("Spit", "吐出");
        put("Splash", "溅水");
        put("Spore", "孢子");
        put("Spore blossom air", "孢子花空气");
        put("Squid ink", "鱿鱼墨汁");
        put("Steam", "蒸汽");
        put("Sulfur bubbles", "硫磺气泡");
        put("Sulfur gas", "硫磺气体");
        put("Sweep attack", "横扫攻击");
        put("Tinted leaves", "染色树叶");
        put("Totem of undying", "不死图腾");
        put("Trail", "拖尾");
        put("Trial spawner", "试炼刷怪笼");
        put("Underwater", "水下");
        put("Vault", "宝库");
        put("Vibration", "振动");
        put("Wake", "尾迹");
        put("Wax off", "除蜡");
        put("Wax on", "上蜡");
        put("Whirl", "旋风");
        put("White ash", "白灰");
        put("White smoke", "白色烟雾");
        put("Witch", "女巫");
        put("Custom Category", "自定义分类");
        put("Delete", "删除");
        put("Yes", "是");
        put("No", "否");
    }

    private static void put(String en, String zh) {
        MAP.put(en, zh);
    }

    private static volatile boolean loaded = false;

    /** 懒加载 MC 名称表（方块/实体/粒子/物品/效果，约 2700 条） */
    private static void ensureLoaded() {
        if (loaded) return;
        loaded = true;
        try (var in = ZhCn.class.getResourceAsStream("/sanr-zh.properties")) {
            if (in == null) return;
            var props = new java.util.Properties();
            props.load(new java.io.InputStreamReader(in, java.nio.charset.StandardCharsets.UTF_8));
            for (var k : props.stringPropertyNames()) {
                MAP.putIfAbsent(k, props.getProperty(k));   // 手写字典优先
            }
        }
        catch (Throwable ignored) {
        }
    }

    /** 文本替换入口（mixin 每帧调用，必须便宜） */
    private static final java.util.Set<String> MISS =
        java.util.Collections.synchronizedSet(new java.util.HashSet<>());

    public static volatile boolean DEBUG_MISS = false;

    public static String map(String text) {
        if (!ENABLED || text == null || text.isEmpty()) return text;
        ensureLoaded();

        String v = MAP.get(text);
        if (v != null) return v;

        // ★ 形如 "Block of Stripped Bamboo=去皮竹块" 的文本：取 "=" 右边的中文
        int eq = text.indexOf('=');
        if (eq > 0 && eq < text.length() - 1) {
            String right = text.substring(eq + 1).trim();
            if (!right.isEmpty()) return right;
        }

        // ★ 先 trim 再判断冒号 —— "Bind: " 这种结尾带空格的，不 trim 就永远匹配不上
        String t = text.trim();
        boolean colon = t.endsWith(":");
        if (colon) t = t.substring(0, t.length() - 1);
        String trimmed = t.trim();
        v = MAP.get(trimmed);
        if (v != null) return colon ? v + ":" : v;

        // 只记录纯 ASCII 的短文本，且最多 200 条 —— 之前把时间字符串也记了，一天能刷上万行
        if (DEBUG_MISS && MISS.size() < 200 && trimmed.length() <= 24
            && trimmed.chars().allMatch(c -> c < 128) && MISS.add(trimmed)) {
            System.out.println("[sanr 汉化未命中] " + trimmed);
        }
        return text;
    }

    /** 带数量后缀的 "(0 selected)" 这种 */
    public static String mapNumbered(String text) {
        return map(text);
    }
}
