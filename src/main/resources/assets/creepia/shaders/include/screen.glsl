uniform sampler2D Sampler0;
uniform sampler2D Sampler1;
uniform mat4 ModelViewMat;
uniform mat4 ProjMat;
uniform vec2 ScreenSize;

vec3 project(vec3 at) {
    vec4 clip = ProjMat * ModelViewMat * vec4(at, 1.0);
    return clip.w <= 0.0 ? vec3(-1.0, -1.0, 0.0) : clip.xyz / clip.w * 0.5 + 0.5;
}

vec3 place(mat4 back, vec2 uv, float depth) {
    vec4 at = back * vec4(vec3(uv, depth) * 2.0 - 1.0, 1.0);
    return at.xyz / at.w;
}

float inside(vec2 uv) {
    vec2 edge = min(uv, 1.0 - uv);
    return smoothstep(0.0, 0.04, min(edge.x, edge.y));
}
