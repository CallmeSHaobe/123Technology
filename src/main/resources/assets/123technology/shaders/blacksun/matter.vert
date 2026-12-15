#version 330 core

uniform mat4 projection,modelView;
uniform vec4 A,B,axisPhase;

out vec3 localPosition;
flat out vec3 faceNormal;
flat out vec3 origin;
flat out vec3 bounds;
flat out float span;
flat out float budget;

const vec3 axes[3] = vec3[3](vec3(1,0,0), vec3(0,1,0), vec3(0,0,1));
const vec2 corners[6] = vec2[6](vec2(-1,-1), vec2(1,-1), vec2(1,1),
                                 vec2(1,1), vec2(-1,1), vec2(-1,-1));

void main() {
    // Keep the window's orientation as the line between return ports turns vertical.
    vec3 x = normalize(B.xyz-A.xyz);
    vec3 windowZ = cross(axisPhase.xyz,vec3(0.,1.,0.));
    vec3 z = normalize(windowZ-x*dot(windowZ,x));
    mat3 basis = mat3(x,cross(z,x),z);
    vec3 center = (A.xyz+B.xyz)*.5;
    vec3 eye = (inverse(modelView)*vec4(0,0,0,1)).xyz;
    origin = (transpose(basis)*(eye-center))/A.w;
    span = max(.001,.5*distance(A.xyz,B.xyz)/A.w);
    bounds = vec3(span+1.79,1.78,1.78);
    budget = mix(88.,32.,smoothstep(10.,58.,distance(eye,center)));

    // Draw only a small oriented proxy. No world or framebuffer texture is sampled.
    int face = gl_VertexID/6;
    int axis = face%3;
    faceNormal = axes[axis]*(face<3 ? 1. : -1.);
    vec3 u = axes[(axis+1)%3];
    vec2 xy = corners[gl_VertexID%6];
    localPosition = bounds*(faceNormal+u*xy.x+cross(faceNormal,u)*xy.y);
    gl_Position = projection*modelView*vec4(center+basis*localPosition*A.w,1.);
}
