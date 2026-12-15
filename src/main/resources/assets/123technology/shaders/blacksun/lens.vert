#version 330 core

uniform mat4 projection;
uniform mat4 modelView;
out vec3 localPosition;
flat out vec3 eye;
flat out vec3 faceNormal;

// A local proxy bounds pixel work to the reactor, including when the camera enters it.
const vec3 axes[3] = vec3[3](vec3(1,0,0), vec3(0,1,0), vec3(0,0,1));
const vec2 corners[6] = vec2[6](vec2(-1,-1), vec2(1,-1), vec2(1,1),
                                 vec2(1,1), vec2(-1,1), vec2(-1,-1));

void main() {
    int face = gl_VertexID / 6;
    int axis = face % 3;
    faceNormal = axes[axis] * (face < 3 ? 1.0 : -1.0);
    vec3 u = axes[(axis + 1) % 3];
    vec2 xy = corners[gl_VertexID % 6];
    localPosition = 10.25 * (faceNormal + u * xy.x + cross(faceNormal, u) * xy.y);
    eye = (inverse(modelView) * vec4(0,0,0,1)).xyz;
    gl_Position = projection * modelView * vec4(localPosition, 1);
}
