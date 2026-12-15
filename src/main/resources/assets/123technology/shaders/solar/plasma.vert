#version 330 core
uniform mat4 projection;
uniform mat4 modelView;
out vec3 direction;

void main() {
    vec2 xy = vec2(gl_VertexID == 1 ? 3.0 : -1.0, gl_VertexID == 2 ? 3.0 : -1.0);
    gl_Position = vec4(xy, 0.0, 1.0);
    // Use the camera rotation only. Walking or bobbing must not move the stellar interior.
    direction = inverse(mat3(modelView)) * (inverse(projection) * gl_Position).xyz;
}
