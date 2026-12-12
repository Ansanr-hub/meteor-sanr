/*
 * Decompiled with CFR 0.152.
 */
package com.xiaohe66.mc.meteor.lotus;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.xiaohe66.mc.meteor.lotus.ae_0;
import com.xiaohe66.mc.meteor.lotus.b_0;
import com.xiaohe66.mc.meteor.lotus.bh;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.OpenOption;
import java.nio.file.Path;
import java.nio.file.attribute.FileAttribute;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/*
 * Renamed from com.xiaohe66.mc.meteor.lotus.aF
 */
public class af_0 {
    private static final Logger a = LoggerFactory.getLogger(af_0.class);
    private static final Gson b = new GsonBuilder().setPrettyPrinting().create();

    public static void a(String string, String string2, ae_0 ae_02) {
        if (ae_02 == null || string == null || string.isBlank() || string2 == null || string2.isBlank()) {
            return;
        }
        try {
            Path path = af_0.a(string);
            Files.createDirectories(path, new FileAttribute[0]);
            Path path2 = path.resolve(af_0.b(string2) + ".json");
            Files.writeString(path2, (CharSequence)b.toJson((Object)ae_02), new OpenOption[0]);
        }
        catch (IOException iOException) {
            a.error(b_0.a("\u4fbb\u5b3e\u86ec\u99ff\u620d\u5698\u72d0\u6067\u5957\u8d43", 102), (Throwable)iOException);
        }
    }

    public static ae_0 a(String string, String string2) {
        if (string == null || string.isBlank() || string2 == null || string2.isBlank()) {
            return null;
        }
        try {
            Path path = af_0.a(string).resolve(af_0.b(string2) + ".json");
            if (!Files.exists(path, new LinkOption[0])) {
                return null;
            }
            String string3 = Files.readString(path);
            return (ae_0)b.fromJson(string3, ae_0.class);
        }
        catch (IOException iOException) {
            a.error(b_0.a("\u529e\u8f43\u86b4\u99a7\u6255\u56c0\u7288\u603f\u590f\u8d1b", 62), (Throwable)iOException);
            return null;
        }
    }

    public static void b(String string, String string2) {
        if (string == null || string.isBlank() || string2 == null || string2.isBlank()) {
            return;
        }
        try {
            Path path = af_0.a(string).resolve(af_0.b(string2) + ".json");
            Files.deleteIfExists(path);
        }
        catch (IOException iOException) {
            a.error(b_0.a("\u5279\u963d\u86d3\u99c0\u6232\u56a7\u72ef\u6058\u5968\u8d7c", 89), (Throwable)iOException);
        }
    }

    private static Path a(String string) {
        String string2 = string.replaceAll("[\\\\/:*?\"<>|]", "_");
        return bh.e.resolve(b_0.a("ucgten", 6)).resolve(string2);
    }

    private static String b(String string) {
        return string.replaceAll("[\\\\/:*?\"<>|]", "_");
    }
}

