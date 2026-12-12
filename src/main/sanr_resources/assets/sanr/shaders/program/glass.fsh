#version 330

// ============================================================================
//  液态玻璃（全屏 pass）
//
//  一次性把 **所有** 玻璃方框画出来：
//    · Sampler0 = 本帧场景的快照（liveBackdrop）
//    · Sampler1 = 快照做可分离高斯模糊后的结果
//    · WidgetInfo = Java 侧每帧填进来的方框列表（位置 / 圆角 / 色调 / 光学参数）
//
//  每个像素先求「到所有方框的并集 SDF 距离」，再用 sdgBox 的**法线**算折射偏移，
//  从模糊纹理里取色 → 得到真正的毛玻璃（不是贴一张模糊图，所以圆角是解析的、
//  绝对不会有锯齿或接缝）。
//
//  方框之外直接输出 Sampler0 原样，等于没动过。
// ============================================================================

uniform sampler2D Sampler0;
uniform sampler2D Sampler1;

layout(std140) uniform SamplerInfo {
    vec2 OutSize;
    vec2 InSize;
};

#define MAX_WIDGETS 64

layout(std140) uniform WidgetInfo {
    float Count;
    vec4 Rects[MAX_WIDGETS];        // (x, y, w, h)  —— 帧缓冲像素，y 向上
    vec4 Rads[MAX_WIDGETS];         // (r, r, r, r) —— 世界单位（除以 inSize.y 后使用）
    vec4 Tints[MAX_WIDGETS];        // (r, g, b, a) —— 0..1
    vec4 Optics0[MAX_WIDGETS];      // (折射厚度, 折射率, 色散, 菲涅尔范围)
    vec4 Optics1[MAX_WIDGETS];      // (菲涅尔硬度/100, 菲涅尔强度/100, 高光范围, 高光硬度/100)
    vec4 Shadow0[MAX_WIDGETS];      // (扩散, 强度, 偏移x, 偏移y)
    vec4 ShadowColor[MAX_WIDGETS];  // (r, g, b, a)
};

out vec4 fragColor;

// ★ 2026-11-16：照新境盒（NexBox）的 CSS `backdrop-filter: blur(Npx) saturate(1.3)`
//   补上 saturate —— 只模糊会显得发灰，提高饱和度才有「玻璃透亮」的感觉。
//   用 Rec.709 亮度做灰度基准，与 CSS filter 的 saturate 一致。
vec3 saturateColor(vec3 c, float s) {
    float l = dot(c, vec3(0.2126, 0.7152, 0.0722));
    return max(vec3(0.0), mix(vec3(l), c, s));
}

struct SDFResult { float dist; vec2 normal; float aspect; int index; };

// 屏幕像素 → 以「屏幕高度」为单位的中心坐标系（y 向上）
vec2 screenToUV(vec2 screen, vec2 res) {
    return (screen.xy - 0.5 * res.xy) / res.y;
}

// 圆角矩形的**带符号距离 + 梯度法线**
vec3 sdgBox(in vec2 p, in vec2 b, vec4 ra) {
    ra.xy = (p.x > 0.0) ? ra.xy : ra.zw;
    float r = (p.y > 0.0) ? ra.x : ra.y;
    vec2 w = abs(p) - (b - r);
    vec2 s = vec2(p.x < 0.0 ? -1.0 : 1.0, p.y < 0.0 ? -1.0 : 1.0);
    float g = max(w.x, w.y);
    vec2 q = max(w, 0.0);
    float l = length(q);
    float dist = (g > 0.0) ? l - r : g - r;
    vec2 n = (g > 0.0) ? (q / max(l, 1e-6)) : ((w.x > w.y) ? vec2(1.0, 0.0) : vec2(0.0, 1.0));
    return vec3(dist, s * n);
}

// 所有方框的硬并集（取最近的那个）
SDFResult fieldWidgets(vec2 p, vec2 inSize) {
    int n = int(Count + 0.5);
    SDFResult acc = SDFResult(1e6, vec2(0.0), 1.0, -1);

    for (int i = 0; i < MAX_WIDGETS; i++) {
        if (i >= n) break;
        vec4 rc = Rects[i];
        if (rc.z <= 0.0 || rc.w <= 0.0) continue;

        vec2 cPx = vec2(rc.x + 0.5 * rc.z, rc.y + 0.5 * rc.w);
        vec2 c = screenToUV(cPx, inSize);
        vec2 b = 0.5 * vec2(rc.z, rc.w) / inSize.y;
        vec4 rad = Rads[i] / inSize.y;

        vec3 g = sdgBox(p - c, b, rad);
        SDFResult s = SDFResult(g.x, g.yz, min(rc.z, rc.w) / max(rc.z, rc.w), i);
        if (s.dist < acc.dist) acc = s;
    }

    return acc;
}

void main() {
    vec2 inSize = InSize;
    if (inSize.x <= 0.0 || inSize.y <= 0.0) inSize = vec2(textureSize(Sampler0, 0));

    vec2 coord = gl_FragCoord.xy;
    vec2 uv = coord / inSize;
    vec3 currentColor = texture(Sampler0, uv).rgb;

    int widgetCount = int(Count + 0.5);

    if (widgetCount > 0) {
        // ---------------- 外发光 / 投影 ----------------
        float shMax = 0.0;
        for (int i = 0; i < MAX_WIDGETS; i++) {
            if (i >= widgetCount) break;
            vec4 rc = Rects[i];
            if (rc.z <= 0.0 || rc.w <= 0.0) continue;
            vec4 sh0 = Shadow0[i];
            if (sh0.y <= 0.0 || sh0.x <= 0.0) continue;

            vec2 pShadow = screenToUV(coord + sh0.zw, inSize);
            vec2 c = screenToUV(vec2(rc.x + 0.5 * rc.z, rc.y + 0.5 * rc.w), inSize);
            vec2 b = 0.5 * vec2(rc.z, rc.w) / inSize.y;
            vec3 g = sdgBox(pShadow - c, b, Rads[i] / inSize.y);

            // ★ 2026-10-17：投影收到"贴着框"的程度。
            //   原式 exp(-dist/sh0.x)*0.6 在 18px 扩散半径下会在框外糊出一大片
            //   白雾（用户反馈"框的范围会变模糊"）——现在衰减范围砍半、强度减半。
            float sh = exp(-abs(g.x) * inSize.y / max(sh0.x * 0.5, 1e-4)) * 0.28 * sh0.y;
            float sa = clamp(ShadowColor[i].a * sh, 0.0, 1.0);
            shMax = max(shMax, sa);
            currentColor = mix(currentColor, ShadowColor[i].rgb, sa);
        }

        // ---------------- 玻璃主体 ----------------
        vec2 p = screenToUV(coord, inSize);
        SDFResult f = fieldWidgets(p, inSize);
        float merged = f.dist;
        int idx = f.index;

        // ★★ 2026-10-20：**方框外一律不写**（连投影一起放弃）。
        //   之前留了「有投影的像素仍输出底色」的口子，结果底图异常时会在胶囊外
        //   糊出一圈 ~20px 的黑环（形状正好 = 裁剪区 = 方框 + PAD）。
        //   投影远小于 1px 抗锯齿带之外的收益，不值得为它冒黑边的风险。
        // ★ 屏幕空间自适应抗锯齿：宽度取 fwidth（每像素距离变化），
        //   不再固定 0.0015 → 高 DPI/大窗口下也不会出现"楼梯"
        float aaW = max(fwidth(merged) * 0.8, 0.0012);
        if (merged > aaW) discard;

        if (merged < 0.01 && idx >= 0) {
            vec4 o0 = Optics0[idx];
            vec4 o1 = Optics1[idx];
            vec4 tint = Tints[idx];

            float refThickness = o0.x;
            float refFactor = o0.y;
            float refDisp = o0.z;
            float refFresRange = o0.w;
            float refFresHard = o1.x / 100.0;
            float refFresFac = o1.y / 100.0;
            float glareRange = o1.z;
            float glareHard = o1.w / 100.0;

            vec2 normal = f.normal;
            float nlen = length(normal);
            if (nlen > 1e-6) normal /= nlen;

            // 边缘折射：越靠近边（nmerged 越小）偏折越强
            float nmerged = -merged * inSize.y;
            float xR = 1.0 - nmerged / max(refThickness, 1e-6);
            float thetaI = asin(pow(clamp(xR, 0.0, 1.0), 2.0));
            float thetaT = asin((1.0 / max(refFactor, 1e-6)) * sin(thetaI));
            float edgeFactor = -tan(thetaT - thetaI);
            if (nmerged >= refThickness) edgeFactor = 0.0;

            vec2 refrOffset = -normal * edgeFactor * 0.08 * vec2(inSize.y / inSize.x, 1.0);
            vec2 refrUV = uv + refrOffset;
            vec4 blurred = texture(Sampler1, refrUV);

            // 色散：R/G/B 各偏一点。
            // ★ refDisp 接近 0 时三个采样点重合 → 一次采样就够，省 2 次纹理采样。
            //   同一个方框内所有像素走同一个分支（warp 不会分歧），所以不亏。
            vec4 dispPixel;
            if (refDisp < 0.01) {
                dispPixel = texture(Sampler1, uv + refrOffset);
                dispPixel.a = 1.0;
            }
            else {
                const float NR = 0.985;
                const float NG = 1.000;
                const float NB = 1.015;
                dispPixel.r = texture(Sampler1, uv + refrOffset * (1.0 - (NR - 1.0) * refDisp)).r;
                dispPixel.g = texture(Sampler1, uv + refrOffset * (1.0 - (NG - 1.0) * refDisp)).g;
                dispPixel.b = texture(Sampler1, uv + refrOffset * (1.0 - (NB - 1.0) * refDisp)).b;
                dispPixel.a = 1.0;
            }
            // ★ 新境盒同款 saturate(1.3)：模糊后的背景提饱和，玻璃才「透亮」不发灰
            dispPixel.rgb = saturateColor(dispPixel.rgb, 1.3);
            blurred.rgb = saturateColor(blurred.rgb, 1.3);

            // ★★ 2026-10-18 关键修复（玻璃"看不见"的真正根因 —— 颜色顺序）：
            //
            //   旧顺序：先叠用户色调（暗），再混白雾（亮）→ 两者**互相抵消**：
            //     · 背包（草地亮背景）：草地 0.35 → 黑色调 0.283 → 白雾又提回 0.369，
            //       和草地只差 +5/255 → 用户报「背包没了」。
            //     · 岛（夜空暗背景）：夜空 0.12 → 色调 0.111 → 白雾 0.218，
            //       差 +25/255 → 看得见。
            //   所以"白雾"在亮背景上反而把玻璃洗掉了。
            //
            //   新顺序：**先雾面 → 再用户色调 → 最后轻微压暗 10%**。
            //     暗背景：白雾提亮（+8/255 左右）；
            //     亮背景：色调 + 压暗（−15/255 左右）。
            //   两种背景下都有约 10/255 的对比度，磨砂面板始终可见。
            //   磨砂玻璃的正确观感是「发白」而不是「发黑」：
            //     · 背包（草地亮背景）0.35 → 雾面 0.20 后 0.48 → 色调 ×0.5 后 0.42
            //       → 比草地亮约 +18/255（明显的磨砂白）。
            //     · 岛（夜空暗背景）0.12 → 0.30 → 0.27 → 比夜空亮约 +39/255。
            //   两块都是"白色磨砂面板"，不会再出现深色块或完全看不见。
            float frost = 0.20;
            vec3 frosted = mix(dispPixel.rgb, vec3(1.0), frost);
            // 用户色调只做轻微染色（×0.5）—— 否则暗色调会把雾面效果抵消掉
            vec3 tintedGlass = mix(frosted, tint.rgb, tint.a * 0.5);
            vec4 outColor = vec4(tintedGlass, 1.0);

            // 菲涅尔：边缘发白
            float fresnelFactor = clamp(pow(1.0 + merged * inSize.y / 1500.0
                    * pow(500.0 / max(refFresRange, 1e-6), 2.0) + refFresHard, 5.0), 0.0, 1.0);
            vec3 fresTint = mix(vec3(1.0), tint.rgb, tint.a * 0.5);
            outColor = mix(outColor, vec4(fresTint, 1.0), fresnelFactor * refFresFac * 0.7 * nlen);

            // 高光
            float glareGeo = clamp(pow(1.0 + merged * inSize.y / 1500.0
                    * pow(500.0 / max(glareRange, 1e-6), 2.0) + glareHard, 5.0), 0.0, 1.0);
            vec3 glareMix = mix(blurred.rgb, tint.rgb, tint.a * 0.5);
            outColor.rgb = mix(outColor.rgb, glareMix, 0.25 * glareGeo * nlen);

            // ★ 2026-11-16 新境盒同款「多层 inset 白阴影」：
            //   CSS: inset 0 0 2px 1px rgba(255,255,255,.18)  ← 贴边的细亮线
            //        inset 0 0 10px 4px rgba(255,255,255,.06) ← 往内扩散的柔光
            //   merged<0 表示在框内，-merged*inSize.y = 到边缘的像素距离。
            //   只用内圈，避免了原来菲涅尔在亮背景上把玻璃洗白的问题。
            float insetPx = -merged * inSize.y;
            float rimThin  = exp(-insetPx / 1.5) * 0.18;    // 2px 细亮线
            float rimSoft  = exp(-insetPx / 5.0) * 0.06;    // 10px 柔光
            outColor.rgb += vec3(rimThin + rimSoft) * nlen;

            // 解析抗锯齿：merged 从 +0.001 到 -0.001 一像素过渡
            float aa = smoothstep(aaW, -aaW, merged);
            currentColor = mix(currentColor, outColor.rgb, aa);
        }
    }

    fragColor = vec4(currentColor, 1.0);
}
