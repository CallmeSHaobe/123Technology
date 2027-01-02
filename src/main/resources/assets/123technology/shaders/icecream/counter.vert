#version 330 core

uniform mat4 projection;
uniform mat4 modelView;
uniform ivec2 orders;

out vec2 p;
flat out int orderNumber;
flat out float halfWidth;
const vec2 corners[6] = vec2[6](vec2(-1,-1), vec2(1,-1), vec2(1,1),
                                 vec2(1,1), vec2(-1,1), vec2(-1,-1));

void main() {
    // Left and right windows, followed by the smaller service sign over the coin slot.
    int panelIndex = gl_VertexID / 6;
    float x = panelIndex == 0 ? -1.5 : panelIndex == 1 ? 1.5 : 0.0;
    orderNumber = panelIndex == 0 ? orders.x : panelIndex == 1 ? orders.y : -2;
    halfWidth = panelIndex == 2 ? 0.47 : 0.89;
    p = corners[gl_VertexID % 6] * vec2(halfWidth, 0.28);
    gl_Position = projection * modelView * vec4(p.x + x, p.y, 0.0, 1.0);
}
