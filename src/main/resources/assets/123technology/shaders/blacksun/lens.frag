#version 330 core

uniform mat4 projection;
uniform mat4 modelView;
uniform vec4 state; // seconds, horizon radius, reaction strength, visibility
in vec3 localPosition;
flat in vec3 eye;
flat in vec3 faceNormal;
out vec4 fragColor;

const float TAU = 6.28318530718;
const float OUTER = 10.15;
const vec3 NORMAL = vec3(0.0, 0.99503719, -0.09950372);

float hash(vec2 p) {
    vec3 q = fract(p.xyx * vec3(.1031,.1030,.0973));
    q += dot(q, q.yzx + 33.33);
    return fract((q.x + q.y) * q.z);
}

// Periodic azimuth keeps the -pi/pi boundary invisible as the disk turns.
float turbulence(vec2 uv, float cells) {
    vec2 base = floor(uv);
    vec2 f = fract(uv);
    f = f*f*(3.0 - 2.0*f);
    vec2 x = mod(base.xx + vec2(0,1), cells);
    return mix(mix(hash(vec2(x.x,base.y)), hash(vec2(x.y,base.y)), f.x),
               mix(hash(vec2(x.x,base.y+1.0)), hash(vec2(x.y,base.y+1.0)), f.x), f.y);
}

float streams(float angle, float radial, float time) {
    // Blend two short windows to cap shear instead of winding the noise up indefinitely.
    float phase = fract(time);
    float r = radial * 15.0;
    float velocity = .18 + .58 * pow(1.0 - radial, 2.0);
    vec2 u = angle + .08 * radial - velocity * (vec2(phase, fract(phase + .5)) - .5);
    float warp = turbulence(vec2(9.0*angle - 2.4*time, 0.5*r), 9.0);
    r += .90*warp;
    float layer1 = turbulence(vec2(u.x*6.0, r), 6.0);
    float layer2 = turbulence(vec2(u.y*6.0, r + 22.0), 6.0);
    float t = abs(phase*2.0 - 1.0);
    float flow = mix(layer1, layer2, t*t*(3.0 - 2.0*t));
    float eddies = turbulence(vec2(16.0*angle - time*3.0, 2.5*r + 1.2*flow), 16.0);
    float filaments = turbulence(vec2(36.0*angle - time*5.0, 6.0*r + flow*2.5 + eddies), 36.0);
    return .48*flow + .31*eddies + .21*filaments;
}

// Premultiplied emission with independent extinction, including a dim maintenance state.
vec4 plasma(float r, vec3 position, vec3 ray, float footprint) {
    float inner = state.y + .36;
    float edge = (r - inner) / (OUTER - inner);
    // Follow the three descending channels and the outer disk in local XZ.
    float angle = -atan(position.z, position.x) / TAU;
    // Near the secondary image many radial bands fit in one pixel.
    float filterWidth = footprint * 15.0 / (OUTER - inner);
    float density = mix(streams(angle, edge, state.x*.34), .49, smoothstep(.32,1.75,filterWidth));
    float alpha = smoothstep(0.0,.04,edge) * (1.0 - smoothstep(.64,1.0,edge));
    float approach = dot(ray.xz, vec2(-position.z, position.x));
    float heat = clamp(.95 - .92*edge + .52*(density - .5) + .13*approach, 0.0, 1.0);
    vec3 rgb = mix(vec3(.47,.045,.062), vec3(1.0,.34,.065), smoothstep(.08,.65,heat));
    rgb = mix(rgb, vec3(1.0,.92,.66), smoothstep(.66,1.0,heat));
    float flecks = .24 + 2.92*density*density;
    float intensity = flecks * (.98 + .34*approach) * (1.0 - .46*edge);
    return alpha * vec4(rgb * intensity * (.085 + .915*state.z),
                        (.22 + .65*density) * (.45 + .55*state.z));
}

void main() {
    vec3 ray = normalize(localPosition - eye);
    float horizon = state.y;
    float strength = state.z;
    float t = -dot(eye,ray);
    vec3 impact = eye + ray*t;
    float b = length(impact);
    float pixel = clamp(fwidth(b), .018, .32);
    float nearFade = smoothstep(horizon, horizon + .85, length(eye));
    // One exit face per ray, even when the camera is inside the proxy.
    if (dot(ray,faceNormal) <= 0.0 || b > OUTER || t < -OUTER || nearFade * state.w <= 0.0) discard;

    vec3 radial = impact / max(.00001,b);
    float edge = b - horizon;
    float diskStart = horizon + .36;
    float depth = 10000.0;
    vec4 color = vec4(0.0);
    if (t > 0.0) {
        // The front surface blocks far-side streams and the opposite polar jet.
        float coverage = 1.0 - smoothstep(-pixel,pixel,edge);
        color = vec4(vec3(.006,.003,.013), 1.0) * coverage;
        if (coverage > .0) depth = t - sqrt(max(0.0,horizon*horizon - b*b));
        float feather = max(.025,pixel*.55);
        float core = exp(-abs(edge) / feather);
        float bloom = exp(-abs(edge) / max(.12, horizon*.046));
        float rim = .19 + .81*strength;
        color.rgb += rim * (core*vec3(1.95,1.73,1.34) + bloom*vec3(.54,.20,.055));
        if (bloom + core > .002) depth = min(depth,t);
    }

    // The orbital plane of this ray intersects the disk along +/- diskDir.
    // Its first coordinate is the foreshortening factor of the far-side intersection.
    float dn = dot(ray,NORMAL);
    float un = dot(radial,NORMAL);
    vec2 orbit = vec2(-dn * (un >= 0.0 ? 1.0 : -1.0), abs(un));
    orbit /= max(length(orbit), .00001);
    vec3 diskDir = radial*orbit.x + ray*orbit.y;
    if (t > 0.0 && edge > 0.0) {
        // Close to the photon ring even an edge-on far side wraps around the shadow.
        // A steeper falloff compresses the secondary image on the opposite limb.
        float k = horizon / b;
        float secondary = smoothstep(-.40,.0,orbit.x);
        float magnification = mix(k*k*k,k,secondary);
        float r = b / max(.001,mix(orbit.x,1.0,magnification));
        if (r > diskStart && r < OUTER) {
            float weight = smoothstep(-1.0,-.68,orbit.x) * (.46 + .54*secondary);
            float footprint = pixel * (r/b) * (1.0 + magnification*(1.0 - orbit.x)*(r/b)*(3.0 - 2.0*secondary));
            color += weight * plasma(r,diskDir,ray,footprint);
            depth = min(depth,t);
        }
    }

    // Direct near-side disk in front of the shadow, at its actual world depth.
    if (orbit.x < -.00001) {
        float r = -b / orbit.x;
        float hit = t - orbit.y*r;
        if (hit > .05 && r > diskStart && r < OUTER) {
            vec4 front = plasma(r,-diskDir,ray,pixel / max(.01,abs(dn)));
            color = front + color * (1.0 - front.a);
            depth = min(depth,hit);
        }
    }
    // Finite scale height of the near-side plasma. At grazing incidence a pure plane
    // would otherwise vanish when the observer crosses the equator.
    float grazing = 1.0 - smoothstep(.02,.18,abs(dot(normalize(eye),NORMAL)));
    if (grazing > 0.0) {
        float chord = mix(diskStart, OUTER, .26);
        float hit = t - sqrt(max(chord*chord - b*b, 0.0));
        vec3 p = eye + hit*ray;
        float y = abs(dot(p,NORMAL));
        if (hit > .05 && y < 1.2) {
            float heat = exp(-y / (.115 + pixel*.55));
            float haze = exp(-y / .33);
            float scale = grazing * (1.0 - smoothstep(chord,OUTER,b));
            vec3 light = heat*vec3(1.0,.77,.38) + haze*vec3(.44,.11,.04);
            light *= .98 + .22*dot(ray.xz,vec2(-p.z,p.x))/chord;
            color += scale * vec4(light * (.06 + .94*strength), .36*heat);
            if (scale*haze > .01) depth = min(depth,hit);
        }
    }
    if (depth > 9999.0 || max(color.r,color.a) < .002) discard;
    vec4 clip = projection * modelView * vec4(eye + ray*depth,1.0);
    if (clip.w <= 0.0 || abs(clip.z) > clip.w) discard;
    gl_FragDepth = .5 + .5*clip.z/clip.w;
    fragColor = vec4(color.rgb, min(1.0,color.a)) * (nearFade * state.w);
}
