/*
 * Decompiled with CFR 0.152.
 */
package com.xiaohe66.mc.meteor.lotus;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.lang.reflect.Type;

public class ai {
    public static final Gson a;

    private ai() {
    }

    public static String a(Object object) {
        return a.toJson(object);
    }

    public static JsonObject a(String string) {
        return JsonParser.parseString((String)string).getAsJsonObject();
    }

    public static JsonArray b(String string) {
        return JsonParser.parseString((String)string).getAsJsonArray();
    }

    public static <T> T a(String string, Class<T> clazz) {
        return (T)a.fromJson(string, clazz);
    }

    public static <T> T a(String string, Type type) {
        return (T)a.fromJson(string, type);
    }

    static {
        GsonBuilder gsonBuilder = new GsonBuilder();
        a = gsonBuilder.create();
    }
}

