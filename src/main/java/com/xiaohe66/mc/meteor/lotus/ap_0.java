/*
 * Decompiled with CFR 0.152.
 */
package com.xiaohe66.mc.meteor.lotus;

import com.mojang.serialization.DynamicOps;
import com.xiaohe66.mc.meteor.lotus.b_0;
import com.xiaohe66.mc.meteor.lotus.bh;
import com.xiaohe66.mc.meteor.lotus.e;
import com.xiaohe66.mc.meteor.lotus.n;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.Path;
import java.nio.file.attribute.FileAttribute;
import java.util.Arrays;
import java.util.Map;
import net.minecraft.world.item.ItemStack;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtAccounter;
import net.minecraft.nbt.NbtIo;
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.RegistryOps;
import net.minecraft.core.HolderLookup;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/*
 * Renamed from com.xiaohe66.mc.meteor.lotus.aP
 */
public class ap_0 {
    private static final Logger a = LoggerFactory.getLogger(ap_0.class);

    public static void a(String string, String string2, Map<BlockPos, n> map, Map<e, n> map2, HolderLookup.Provider class_78742) {
        if (string == null || string.isBlank() || string2 == null || string2.isBlank()) {
            return;
        }
        try {
            RegistryOps class_69032 = RegistryOps.create((DynamicOps)NbtOps.INSTANCE, (HolderLookup.Provider)class_78742);
            CompoundTag class_24872 = new CompoundTag();
            ListTag class_24992 = new ListTag();
            for (Map.Entry<BlockPos, n> object2 : map.entrySet()) {
                CompoundTag class_24873 = ap_0.a(object2.getValue(), (RegistryOps<Tag>)class_69032);
                class_24873.putInt("x", object2.getKey().getX());
                class_24873.putInt("y", object2.getKey().getY());
                class_24873.putInt("z", object2.getKey().getZ());
                class_24992.add(class_24873);
            }
            class_24872.put(b_0.a("q}|fs{|w`a", 18), (Tag)class_24992);
            ListTag class_24993 = new ListTag();
            for (Map.Entry<e, n> entry : map2.entrySet()) {
                CompoundTag class_24874 = ap_0.a(entry.getValue(), (RegistryOps<Tag>)class_69032);
                BlockPos class_23382 = entry.getKey().a();
                BlockPos class_23383 = entry.getKey().b();
                class_24874.putInt(b_0.a("\u00c2\u008b", 186), class_23382.getX());
                class_24874.putInt(b_0.a("\u00ff\u00b7", 134), class_23382.getY());
                class_24874.putInt(b_0.a("\u00a8\u00e3", 210), class_23382.getZ());
                class_24874.putInt(b_0.a("\u0017]", 111), class_23383.getX());
                class_24874.putInt(b_0.a("W\u001c", 46), class_23383.getY());
                class_24874.putInt(b_0.a("\u0084\u00cc", 254), class_23383.getZ());
                class_24993.add(class_24874);
            }
            class_24872.put(b_0.a("\u00d2\u00d9\u00c3\u00d4\u00da\u00d3\u00f5\u00d9\u00d8\u00c2\u00d7\u00df\u00d8\u00d3\u00c4\u00c5", 182), (Tag)class_24993);
            Path path = ap_0.b(string, string2);
            Files.createDirectories(path.getParent(), new FileAttribute[0]);
            NbtIo.writeCompressed((CompoundTag)class_24872, (Path)path);
        }
        catch (IOException iOException) {
            a.error(b_0.a("\u4f3f\u5bba\u5b5b\u568a\u68e5\u8b24\u7ff1\u5bba\u59d3\u8dc7", 226), (Throwable)iOException);
        }
    }

    public static void b(String string, String string2, Map<BlockPos, n> map, Map<e, n> map2, HolderLookup.Provider class_78742) {
        if (string == null || string.isBlank() || string2 == null || string2.isBlank()) {
            return;
        }
        try {
            n n2;
            BlockPos class_23382;
            CompoundTag class_24872;
            Path path = ap_0.b(string, string2);
            if (!Files.exists(path, new LinkOption[0])) {
                return;
            }
            CompoundTag class_24873 = NbtIo.readCompressed((Path)path, (NbtAccounter)NbtAccounter.unlimitedHeap());
            RegistryOps class_69032 = RegistryOps.create((DynamicOps)NbtOps.INSTANCE, (HolderLookup.Provider)class_78742);
            for (Tag class_25202 : class_24873.getListOrEmpty(b_0.a("kgf|iafmz{", 8))) {
                if (!(class_25202 instanceof CompoundTag)) continue;
                class_24872 = (CompoundTag)class_25202;
                class_23382 = new BlockPos(class_24872.getIntOr("x", 0), class_24872.getIntOr("y", 0), class_24872.getIntOr("z", 0));
                n2 = ap_0.a(class_24872, (RegistryOps<Tag>)class_69032, 27);
                map.put(class_23382, n2);
            }
            for (Tag class_25202 : class_24873.getListOrEmpty(b_0.a("\u00a8\u00a3\u00b9\u00ae\u00a0\u00a9\u008f\u00a3\u00a2\u00b8\u00ad\u00a5\u00a2\u00a9\u00be\u00bf", 204))) {
                if (!(class_25202 instanceof CompoundTag)) continue;
                class_24872 = (CompoundTag)class_25202;
                class_23382 = new BlockPos(class_24872.getIntOr(b_0.a("\u00d8\u0091", 160), 0), class_24872.getIntOr(b_0.a("\u00bd\u00f5", 196), 0), class_24872.getIntOr(b_0.a("t?", 14), 0));
                BlockPos n2p = new BlockPos(class_24872.getIntOr(b_0.a("\u00c5\u008f", 189), 0), class_24872.getIntOr(b_0.a("\u008c\u00c7", 245), 0), class_24872.getIntOr(b_0.a("\u0096\u00de", 236), 0));
                n n3 = ap_0.a(class_24872, (RegistryOps<Tag>)class_69032, 54);
                map2.put(new e(class_23382, n2p), n3);
            }
        }
        catch (IOException iOException) {
            a.error(b_0.a("\u52d1\u8f0c\u5bc8\u5619\u6876\u8bb7\u7f62\u5b29\u5940\u8d54", 113), (Throwable)iOException);
        }
    }

    public static void a(String string, String string2) {
        if (string == null || string.isBlank() || string2 == null || string2.isBlank()) {
            return;
        }
        try {
            Files.deleteIfExists(ap_0.b(string, string2));
        }
        catch (IOException iOException) {
            a.error(b_0.a("\u521f\u965b\u5b86\u5657\u6838\u8bf9\u7f2c\u5b67\u590e\u8d1a", 63), (Throwable)iOException);
        }
    }

    private static CompoundTag a(n n2, RegistryOps<Tag> class_69032) {
        CompoundTag class_24872 = new CompoundTag();
        int n3 = n2.a();
        ListTag class_24992 = new ListTag();
        for (int i2 = 0; i2 < n3; ++i2) {
            ItemStack class_17992 = n2.a(i2);
            CompoundTag class_24873 = new CompoundTag();
            if (class_17992 != null && !class_17992.isEmpty()) {
                ItemStack.OPTIONAL_CODEC.encodeStart(class_69032,class_17992).result().ifPresent(class_25202 -> class_24873.put(b_0.a("\u0094\u0093\u0086\u0084\u008c", 231), class_25202));
            }
            class_24992.add(class_24873);
        }
        class_24872.put(b_0.a("\u00a5\u00b8\u00a9\u00a1\u00bf", 204), (Tag)class_24992);
        return class_24872;
    }

    private static n a(CompoundTag class_24872, RegistryOps<Tag> class_69032, int n2) {
        Object[] objectArray = new ItemStack[n2];
        Arrays.fill(objectArray, ItemStack.EMPTY);
        ListTag class_24992 = class_24872.getListOrEmpty(b_0.a("\u0081\u009c\u008d\u0085\u009b", 232));
        int n3 = Math.min(class_24992.size(), n2);
        for (int i2 = 0; i2 < n3; ++i2) {
            Tag class_25202 = (Tag)class_24992.get(i2);
            if (!(class_25202 instanceof CompoundTag)) continue;
            CompoundTag class_24873 = (CompoundTag)class_25202;
            objectArray[i2] = ItemStack.OPTIONAL_CODEC.parse(class_69032,class_24873.getCompoundOrEmpty(b_0.a("\u0084\u0083\u0096\u0094\u009c", 247))).result().orElse(ItemStack.EMPTY);
        }
        return new n((ItemStack[])objectArray);
    }

    private static Path b(String string, String string2) {
        return bh.e.resolve(b_0.a("\u0089\u008b\u009c\u008f\u0090\u009c\u008e", 249)).resolve(ap_0.a(string)).resolve(ap_0.a(string2) + ".dat");
    }

    private static String a(String string) {
        return string.replaceAll("[\\\\/:*?\"<>|]", "_");
    }
}

