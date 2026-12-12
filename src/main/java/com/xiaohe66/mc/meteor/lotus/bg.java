/*
 * Decompiled with CFR 0.152.
 */
package com.xiaohe66.mc.meteor.lotus;

import com.google.gson.Gson;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.xiaohe66.mc.meteor.lotus.aa_0;
import com.xiaohe66.mc.meteor.lotus.b_0;
import com.xiaohe66.mc.meteor.lotus.bh;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.nio.file.attribute.FileAttribute;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Stream;
import meteordevelopment.meteorclient.utils.player.ChatUtils;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.resources.Identifier;
import net.minecraft.core.DefaultedRegistry;
import net.minecraft.core.registries.BuiltInRegistries;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class bg {
    private static final Logger a = LoggerFactory.getLogger(bg.class);
    private static final Gson b = new Gson();

    private bg() {
    }

    public static Path a(String string) {
        return bh.e.resolve(string);
    }

    public static Map<String, List<String>> b(String string) {
        if (string == null || string.isBlank()) {
            return null;
        }
        Path path = bg.a(string);
        if (!Files.exists(path, new LinkOption[0])) {
            return null;
        }
        try {
            String string2 = Files.readString(path);
            JsonObject jsonObject = (JsonObject)b.fromJson(string2, JsonObject.class);
            if (jsonObject == null) {
                return null;
            }
            LinkedHashMap<String, List<String>> linkedHashMap = new LinkedHashMap<String, List<String>>();
            for (String string3 : jsonObject.keySet()) {
                ArrayList<String> arrayList = new ArrayList<String>();
                JsonElement jsonElement = jsonObject.get(string3);
                if (jsonElement != null && jsonElement.isJsonArray()) {
                    for (JsonElement jsonElement2 : jsonElement.getAsJsonArray()) {
                        arrayList.add(jsonElement2.getAsString());
                    }
                }
                linkedHashMap.put(string3, arrayList);
            }
            return linkedHashMap;
        }
        catch (Exception exception) {
            a.error(b_0.a("\u8b0b\u5326\u91bd\u7f9e\u6577\u4e06\u59c1\u8dd5\u00ca\u00d0\u008b\u008d", 240), (Object)path, (Object)exception);
            return null;
        }
    }

    public static Map<Item, aa_0> c(String string) {
        HashMap<Item, aa_0> hashMap = new HashMap<Item, aa_0>();
        Map<String, List<String>> map = bg.b(string);
        if (map == null) {
            ChatUtils.warning((String)("\u6563\u88c5\u7269\u54c1\u914d\u7f6e\u52a0\u8f7d\u5931\u8d25, \u8bf7\u68c0\u67e5\u6587\u4ef6: " + String.valueOf(bg.a(string))), (Object[])new Object[0]);
            return hashMap;
        }
        for (Map.Entry<String, List<String>> entry : map.entrySet()) {
            Item class_17922 = bg.d(entry.getKey());
            if (class_17922 == null) {
                ChatUtils.warning((String)("\u65e0\u6cd5\u8bc6\u522b\u7684\u76ee\u6807\u7269\u54c1: " + entry.getKey()), (Object[])new Object[0]);
                continue;
            }
            HashSet<Item> hashSet = new HashSet<Item>();
            for (String string2 : entry.getValue()) {
                Item class_17923 = bg.d(string2);
                if (class_17923 == null) {
                    ChatUtils.warning((String)("\u65e0\u6cd5\u8bc6\u522b\u7684\u5173\u8054\u7269\u54c1: " + string2), (Object[])new Object[0]);
                    continue;
                }
                hashSet.add(class_17923);
            }
            hashMap.put(class_17922, new aa_0(class_17922, hashSet, true));
        }
        return hashMap;
    }

    public static void a(String string, Map<Item, aa_0> map) {
        Object object;
        LinkedHashMap<Object, List<String>> linkedHashMap = new LinkedHashMap<Object, List<String>>();
        for (aa_0 object22 : map.values()) {
            object = BuiltInRegistries.ITEM.getKey(object22.a()).getPath();
            List<String> iOException = object22.b().stream().map(arg_0 -> ((DefaultedRegistry)BuiltInRegistries.ITEM).getKey(arg_0)).map(Identifier::toShortString).toList();
            linkedHashMap.put(object, iOException);
        }
        String string2 = b.toJson(linkedHashMap);
        Path path = bg.a(string);
        object = path.getParent();
        try {
            if (object != null && !Files.exists((Path)object, new LinkOption[0])) {
                Files.createDirectories((Path)object, new FileAttribute[0]);
            }
            if (!Files.exists(path, new LinkOption[0])) {
                Files.createFile(path, new FileAttribute[0]);
            }
            Files.writeString(path, (CharSequence)string2, StandardOpenOption.TRUNCATE_EXISTING);
            ChatUtils.warning((String)b_0.a("\u51e5\u5119\u626c\u52e3\\F\\Y\u000f", 124), (Object[])new Object[]{path});
        }
        catch (IOException iOException) {
            ChatUtils.error((String)b_0.a("\u5170\u518c\u59d8\u8dcc\u00c9\u00d3\u00c9\u00cc\u009a", 233), (Object[])new Object[]{path});
        }
    }

    public static String[] a() {
        Path path2 = bh.e.resolve(b_0.a("\u00ad\u00bb\u00a8\u00bf\u00b2\u00b5\u00af\u00a9\u00bf", 218));
        if (!Files.isDirectory(path2, new LinkOption[0])) {
            return new String[]{b_0.a("mlmf", 3)};
        }
        List<String> arrayList = new ArrayList<String>();
        try (Stream<Path> stream = Files.list(path2);){
            stream.filter(path -> Files.isRegularFile(path, new LinkOption[0])).filter(path -> path.getFileName().toString().endsWith(".json")).filter(bg::a).forEach(path -> arrayList.add(path.getFileName().toString()));
        }
        catch (IOException iOException) {
            a.error(b_0.a("\u8b6f\u5342\u00b4\u00e3\u00f5\u00e6\u00f1\u00fc\u00fb\u00e1\u00e7\u00f1\u00b4\u6513\u4e62\u59ad\u59a5\u8db1", 148), (Throwable)iOException);
            return new String[0];
        }
        arrayList.sort(String::compareTo);
        return arrayList.toArray(new String[0]);
    }

    private static boolean a(Path path) {
        try {
            String string = Files.readString(path);
            JsonObject jsonObject = (JsonObject)b.fromJson(string, JsonObject.class);
            return jsonObject != null;
        }
        catch (Exception exception) {
            return false;
        }
    }

    private static Item d(String string) {
        Identifier class_29602 = Identifier.tryParse((String)string);
        if (class_29602 == null) {
            return null;
        }
        Item class_17922 = (Item)BuiltInRegistries.ITEM.getValue(class_29602);
        return class_17922 == Items.AIR ? null : class_17922;
    }
}

