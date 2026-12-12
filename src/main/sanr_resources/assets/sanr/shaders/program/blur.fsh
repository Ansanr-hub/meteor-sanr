#version 330

// 可分离高斯模糊：X / Y 各跑一遍。
// Params.xy = 方向（(1,0) 或 (0,1)），Params.z = 半径
// Weights[] = 预先在 Java 侧算好的高斯权重（0..64），std140 每项占 16 字节
//
// ★ 用 gl_FragCoord / OutSize 自己算 UV，不依赖顶点着色器传下来的 varying
//   —— 少一个活动部件，插值/翻转出错都不会影响到这里。

uniform sampler2D DiffuseSampler;

layout(std140) uniform SamplerInfo {
    vec2 OutSize;
    vec2 InSize;
};

layout(std140) uniform Config {
    vec4 Params;
    float Weights[65];
};

out vec4 fragColor;

void main() {
    int radius = int(Params.z + 0.5);
    radius = clamp(radius, 0, 64);

    vec2 uv = gl_FragCoord.xy / OutSize;
    vec2 delta = Params.xy / OutSize;

    vec4 sum = texture(DiffuseSampler, uv) * Weights[0];

    for (int i = 1; i <= radius; ++i) {
        float w = Weights[i];
        vec2 offs = delta * float(i);
        sum += texture(DiffuseSampler, uv + offs) * w;
        sum += texture(DiffuseSampler, uv - offs) * w;
    }

    fragColor = sum;
}