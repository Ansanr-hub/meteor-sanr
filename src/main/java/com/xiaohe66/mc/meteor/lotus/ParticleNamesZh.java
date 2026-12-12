package com.xiaohe66.mc.meteor.lotus;

import net.minecraft.core.particles.ParticleType;
import net.minecraft.core.registries.BuiltInRegistries;

import java.util.HashMap;
import java.util.Map;

/**
 * 粒子 ID → 中文名。
 *
 * <p>Minecraft 的粒子<b>没有</b>官方翻译（原版界面从不显示粒子名），Meteor 的
 * {@code Names.get(ParticleType)} 也只是把 {@code minecraft:campfire_cosy_smoke}
 * 这类 ID 转成"Campfire Cosy Smoke"。所以在「隐藏粒子 → 粒子白名单」里看到的
 * 全是英文。
 *
 * <p>这里按注册 ID 的 path 给一张中文表（126 个原版粒子全覆盖），
 * 由 {@code ParticleNameMixin} 在 {@code Names.get(...)} 入口替换。
 * 表里没有的（其它 mod 加的粒子）自动回落到 Meteor 原来的英文名 —— 不会显示成空白。
 */
public final class ParticleNamesZh {

    private ParticleNamesZh() {
    }

    private static final Map<String, String> ZH = new HashMap<>(192);

    private static void put(String id, String zh) {
        ZH.put(id, zh);
    }

    static {
        put("angry_villager", "愤怒的村民");
        put("ash", "灰烬");
        put("block", "方块");
        put("block_crumble", "方块碎裂");
        put("block_marker", "方块标记");
        put("bubble", "气泡");
        put("bubble_column_up", "气泡柱上升");
        put("bubble_pop", "气泡破裂");
        put("campfire_cosy_smoke", "营火炊烟");
        put("campfire_signal_smoke", "营火信号烟");
        put("cherry_leaves", "樱花落叶");
        put("cloud", "云");
        put("composter", "堆肥");
        put("copper_fire_flame", "铜火苗");
        put("crimson_spore", "绯红孢子");
        put("crit", "暴击");
        put("current_down", "水流下沉");
        put("damage_indicator", "伤害提示");
        put("dolphin", "海豚");
        put("dragon_breath", "龙息");
        put("dripping_dripstone_lava", "滴水石熔岩滴");
        put("dripping_dripstone_water", "滴水石水滴");
        put("dripping_honey", "蜂蜜滴");
        put("dripping_lava", "熔岩滴");
        put("dripping_obsidian_tear", "黑曜石泪滴");
        put("dripping_water", "水滴");
        put("dust", "粉尘");
        put("dust_color_transition", "渐变粉尘");
        put("dust_pillar", "粉尘柱");
        put("dust_plume", "尘烟");
        put("effect", "药水效果");
        put("egg_crack", "蛋裂");
        put("elder_guardian", "远古守卫者");
        put("electric_spark", "电火花");
        put("enchant", "附魔");
        put("enchanted_hit", "附魔打击");
        put("end_rod", "末地烛");
        put("entity_effect", "实体效果");
        put("explosion", "爆炸");
        put("explosion_emitter", "爆炸核心");
        put("falling_dripstone_lava", "下落熔岩滴");
        put("falling_dripstone_water", "下落水滴");
        put("falling_dust", "下落粉尘");
        put("falling_honey", "下落蜂蜜");
        put("falling_lava", "下落熔岩");
        put("falling_nectar", "下落花蜜");
        put("falling_obsidian_tear", "下落黑曜石泪");
        put("falling_spore_blossom", "下落孢子花");
        put("falling_water", "下落水");
        put("firefly", "萤火虫");
        put("firework", "烟花");
        put("fishing", "钓鱼");
        put("flame", "火焰");
        put("flash", "闪光");
        put("geyser", "间歇泉");
        put("geyser_base", "间歇泉底");
        put("geyser_plume", "间歇泉水柱");
        put("geyser_poof", "间歇泉喷发");
        put("glow", "发光");
        put("glow_squid_ink", "发光鱿鱼墨");
        put("gust", "狂风");
        put("gust_emitter_large", "大风源");
        put("gust_emitter_small", "小风源");
        put("happy_villager", "高兴的村民");
        put("heart", "爱心");
        put("infested", "虫蚀");
        put("instant_effect", "瞬间效果");
        put("item", "物品");
        put("item_cobweb", "蜘蛛网");
        put("item_slime", "黏液球");
        put("item_snowball", "雪球");
        put("landing_honey", "蜂蜜落地");
        put("landing_lava", "熔岩落地");
        put("landing_obsidian_tear", "黑曜石泪落地");
        put("large_smoke", "大烟");
        put("lava", "熔岩");
        put("mycelium", "菌丝");
        put("nautilus", "鹦鹉螺");
        put("note", "音符");
        put("noxious_gas", "毒气");
        put("noxious_gas_cloud", "毒气云");
        put("ominous_spawning", "不祥刷怪");
        put("pale_oak_leaves", "苍白橡树叶");
        put("pause_mob_growth", "暂停生物生长");
        put("poof", "烟消云散");
        put("portal", "传送门");
        put("raid_omen", "袭击凶兆");
        put("rain", "雨滴");
        put("reset_mob_growth", "重置生物生长");
        put("reverse_portal", "反向传送门");
        put("scrape", "刮削");
        put("sculk_charge", "幽匿充能");
        put("sculk_charge_pop", "幽匿充能爆");
        put("sculk_soul", "幽匿灵魂");
        put("shriek", "尖啸");
        put("small_flame", "小火苗");
        put("small_gust", "小风");
        put("smoke", "烟");
        put("sneeze", "喷嚏");
        put("snowflake", "雪花");
        put("sonic_boom", "音爆");
        put("soul", "灵魂");
        put("soul_fire_flame", "灵魂火");
        put("spit", "唾沫");
        put("splash", "水花");
        put("spore_blossom_air", "孢子花气流");
        put("squid_ink", "鱿鱼墨");
        put("sulfur_bubbles", "硫磺气泡");
        put("sulfur_cube_goo", "硫磺史莱姆黏液");
        put("sweep_attack", "横扫之刃");
        put("tinted_leaves", "染色落叶");
        put("totem_of_undying", "不死图腾");
        put("trail", "拖尾");
        put("trial_omen", "试炼凶兆");
        put("trial_spawner_detection", "试炼刷怪探测");
        put("trial_spawner_detection_ominous", "试炼刷怪探测（不祥）");
        put("underwater", "水下");
        put("vault_connection", "宝库连接");
        put("vibration", "振动");
        put("warped_spore", "诡异孢子");
        put("wax_off", "脱蜡");
        put("wax_on", "上蜡");
        put("white_ash", "白灰");
        put("white_smoke", "白烟");
        put("witch", "女巫");
    }

    /** 取中文名；没有就返回 null（交给 Meteor 原本的英文名） */
    public static String of(ParticleType<?> type) {
        if (type == null) return null;
        try {
            var id = BuiltInRegistries.PARTICLE_TYPE.getKey(type);
            if (id == null) return null;
            return ZH.get(id.getPath());
        }
        catch (Throwable t) {
            return null;
        }
    }
}
