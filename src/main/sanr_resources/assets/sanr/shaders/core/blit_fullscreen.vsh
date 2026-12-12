#version 330

// 全屏三角形 —— 照抄原版 assets/minecraft/shaders/post/rotscale.vsh 的做法：
//
//   ★ 26.2 的全屏 pass **不需要顶点缓冲**，用 gl_VertexID 直接生成一个
//     覆盖整个 NDC 的大三角形（3 顶点），配 pass.draw(3, 1, 0, 0)。
//
//     之前照抄 ReGlass 用了「自建 VBO + QUADS + drawIndexed(6,1,0,0,0)」，
//     而 MC 原版 PostPass 根本没有 setVertexBuffer/setIndexBuffer ——
//     管线在 26.2 上创建失败 → 玻璃整个不画 → 界面背景消失。
//
//   顶点 0 → uv(0,0) → pos(-1,-1)
//   顶点 1 → uv(2,0) → pos( 3,-1)
//   顶点 2 → uv(0,2) → pos(-1, 3)
//   三角形盖住 [-1,1]²。两个 fragment shader 都用 gl_FragCoord 自己算 UV，
//   所以这里不需要往 fragment 传任何 varying。

void main() {
    vec2 uv = vec2((gl_VertexID << 1) & 2, gl_VertexID & 2);
    gl_Position = vec4(uv * vec2(2, 2) + vec2(-1, -1), 0, 1);
}