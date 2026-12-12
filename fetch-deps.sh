#!/bin/bash
# 重新获取编译依赖（本脚本跳过的 jar 用此补回）
cd "$(dirname "$0")" && mkdir -p libs/deps/fapi
MODS="F:/桌面/桌面/.minecraft/versions/26.2-Fabric 0.19.5/mods"
FABRIC="F:/桌面/桌面/.minecraft/versions/26.2-Fabric 0.19.5/.fabric/processedMods"
cp "$MODS/meteor-client-26.2-23.jar" libs/
cp "$MODS/baritone-26.2-meteor.jar" libs/
cp "$MODS/[投影] litematica-fabric-26.2-0.28.8.jar" libs/deps/litematica.jar
cp "$MODS/fabric-api-0.159.0+26.2.jar" libs/deps/fabric-api.jar
cp "$MODS/malilib-fabric-26.2-0.29.6.jar" libs/deps/malilib.jar
cp "$FABRIC"/meteordevelopment_orbit-*.jar libs/deps/orbit.jar
curl -sL -o libs/deps/fabric-loader.jar https://maven.fabricmc.net/net/fabricmc/fabric-loader/0.19.5/fabric-loader-0.19.5.jar
curl -sL -o libs/deps/sponge-mixin.jar "https://repo1.maven.org/maven2/net/fabricmc/sponge-mixin/0.16.5+mixin.0.8.7/sponge-mixin-0.16.5+mixin.0.8.7.jar"
curl -sL -o libs/deps/mixinextras.jar https://repo1.maven.org/maven2/io/github/llamalad7/mixinextras-fabric/0.4.1/mixinextras-fabric-0.4.1.jar
curl -sL -o libs/deps/slf4j-api.jar https://repo1.maven.org/maven2/org/slf4j/slf4j-api/2.0.16/slf4j-api-2.0.16.jar
curl -sL -o libs/deps/gson.jar https://repo1.maven.org/maven2/com/google/code/gson/gson/2.13.1/gson-2.13.1.jar
curl -sL -o libs/deps/guava.jar https://repo1.maven.org/maven2/com/google/guava/guava/33.4.0-jre/guava-33.4.0-jre.jar
curl -sL -o libs/deps/fastutil.jar https://repo1.maven.org/maven2/it/unimi/dsi/fastutil/8.5.15/fastutil-8.5.15.jar
curl -sL -o libs/deps/commons-io.jar https://repo1.maven.org/maven2/commons-io/commons-io/2.19.0/commons-io-2.19.0.jar
curl -sL -o libs/deps/commons-lang3.jar https://repo1.maven.org/maven2/org/apache/commons/commons-lang3/3.18.0/commons-lang3-3.18.0.jar
curl -sL -o libs/deps/joml.jar https://repo1.maven.org/maven2/org/joml/joml/1.10.8/joml-1.10.8.jar
curl -sL -o libs/deps/lwjgl.jar https://repo1.maven.org/maven2/org/lwjgl/lwjgl/3.3.6/lwjgl-3.3.6.jar
curl -sL -o libs/deps/lwjgl-glfw.jar https://repo1.maven.org/maven2/org/lwjgl/lwjgl-glfw/3.3.6/lwjgl-glfw-3.3.6.jar
curl -sL -o libs/deps/lwjgl-stb.jar https://repo1.maven.org/maven2/org/lwjgl/lwjgl-stb/3.3.6/lwjgl-stb-3.3.6.jar
curl -sL -o libs/deps/datafixerupper.jar https://libraries.minecraft.net/com/mojang/datafixerupper/8.0.16/datafixerupper-8.0.16.jar
curl -sL -o libs/deps/brigadier.jar https://libraries.minecraft.net/com/mojang/brigadier/1.3.10/brigadier-1.3.10.jar
curl -sL -o libs/deps/authlib.jar https://libraries.minecraft.net/com/mojang/authlib/6.0.58/authlib-6.0.58.jar
curl -sL -o libs/deps/annotations.jar https://repo1.maven.org/maven2/org/jetbrains/annotations/24.1.0/annotations-24.1.0.jar
# 解包 fabric-api 内嵌 jar
"C:/Users/Administrator/.workbuddy/binaries/python/versions/3.13.12/python.exe" -c "
import zipfile,os
z=zipfile.ZipFile('libs/deps/fabric-api.jar')
for n in z.namelist():
    if n.startswith('META-INF/jars/') and n.endswith('.jar'):
        open(os.path.join('libs/deps/fapi',os.path.basename(n)),'wb').write(z.read(n))
print('fabric-api 内嵌 jar 已解出')
"
echo "依赖获取完成"
