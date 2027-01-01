#version 330 core

in vec2 p;
flat in int orderNumber;
flat in float halfWidth;
uniform vec4 signal;
out vec4 fragColor;

// Seven segments clockwise from the top, with bit six across the centre.
const int digits[10] = int[10](63, 6, 91, 79, 102, 109, 125, 7, 127, 111);

float segment(vec2 q) {
    q = abs(q);
    return max(q.y - 0.014, q.x + q.y - 0.062);
}

float glyph(vec2 q, int mask) {
    float d = 1.0;
    if ((mask & 1) != 0) d = min(d, segment(q - vec2(0, 0.138)));
    if ((mask & 2) != 0) d = min(d, segment(q.yx - vec2(0.069, 0.069)));
    if ((mask & 4) != 0) d = min(d, segment(q.yx - vec2(-0.069, 0.069)));
    if ((mask & 8) != 0) d = min(d, segment(q + vec2(0, 0.138)));
    if ((mask & 16) != 0) d = min(d, segment(q.yx + vec2(0.069, 0.069)));
    if ((mask & 32) != 0) d = min(d, segment(q.yx + vec2(-0.069, 0.069)));
    if ((mask & 64) != 0) d = min(d, segment(q));
    return d;
}

void main() {
    float aa = clamp(max(fwidth(p.x), fwidth(p.y)) * 0.55, 0.001, 0.024);
    vec2 q = abs(p);
    float edge = min(min(halfWidth - q.x, 0.28 - q.y), halfWidth + 0.243 - q.x - q.y);
    if (edge < 0.0) discard;
    vec3 ink = orderNumber == -1 ? vec3(0.98, 0.80, 0.61) : signal.rgb;
    vec3 enamel = mix(vec3(0.43, 0.21, 0.18), vec3(1.0, 0.93, 0.78), 0.55 + p.y);
    vec3 rim = mix(vec3(0.24, 0.11, 0.12), enamel, smoothstep(0.018 - aa, 0.018 + aa, edge));
    vec3 glass = vec3(0.060, 0.082, 0.107) + 0.044 * smoothstep(-0.01, 0.01, p.y - p.x * 0.14);
    vec3 face = mix(rim, glass, smoothstep(0.053 - aa, 0.053 + aa, edge));
    // Twin pilot lights on open windows. Only the lights pulse, so a fault never hides the order.
    if (orderNumber >= 0) {
        float radius = length(q - vec2(0.71, 0.0));
        float lamp = 1.0 - smoothstep(0.051 - aa, 0.051 + aa, radius);
        face += ink * signal.a * (0.82 * lamp + 0.50 * exp(-radius * 14.0));
        if (orderNumber <= 999 && q.x < 0.47) {
            int place = p.x < -0.13 ? -1 : p.x < 0.13 ? 0 : 1;
            int divider = place < 0 ? 100 : place == 0 ? 10 : 1;
            int mask = orderNumber == 0 ? 64 : digits[(orderNumber / divider) % 10];
            float d = glyph(p - vec2(float(place) * 0.26, 0), mask);
            face += ink * (1.0 - smoothstep(-aa, aa, d) + 0.32 * exp(-abs(d) * 50.0));
        }
    } else if (orderNumber == -2) {
        float d = max(q.x - 0.175, abs(p.y + 0.153) - 0.016);
        face += ink * (1.0 - smoothstep(-aa, aa, d)) * signal.a;
    }
    fragColor = vec4(face, 1.0);
}
