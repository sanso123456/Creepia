#version 150

#moj_import <creepia:void.glsl>
#moj_import <creepia:screen.glsl>

uniform vec3 Center;
uniform float Radius;
uniform float Width;
uniform float Wave;
uniform float Bend;
uniform float Light;
uniform float Lit;
uniform float Scorch;
uniform float Burnt;
uniform float Time;
uniform vec3 Tint;

in vec3 at;
flat in mat4 back;

out vec4 fragColor;

void main() {
    vec2 straight = gl_FragCoord.xy / ScreenSize;
    vec3 ray = normalize(at);
    float depth = texture(Sampler1, straight).r;
    vec3 there = place(back, straight, depth);
    float far = depth >= 1.0 ? 1e4 : length(there);

    float along = max(dot(Center, ray), 0.0);
    vec3 nearest = ray * along - Center;
    float away = length(nearest), front = (away - Radius) / Width;
    float shell = exp(-front * front) * smoothstep(far + Width, far - Width, along) * smoothstep(0.0, Width * 1.5, along);
    vec3 scene = texture(Sampler0, straight).rgb;
    float bent = Bend * shell;
    if (bent > 0.004) {
        vec3 out_ = nearest / max(away, 1e-3), p = ray * along;
        vec2 shift = project(p + out_ * Width * -0.9 * front * Bend).xy - project(p).xy;
        shift += (project(p + out_ * Width * 0.35 * Bend).xy - project(p).xy) * shell;
        shift *= min(1.0, 0.05 / max(length(shift), 1e-4));
        vec3 moved = vec3(texture(Sampler0, straight + shift * 0.93).r, texture(Sampler0, straight + shift).g, texture(Sampler0, straight + shift * 1.07).b);
        scene = mix(scene, moved, inside(straight + shift) * min(1.0, bent * 4.0));
    }
    vec3 light = Tint * shell * shell * Wave * 0.22;

    if (depth < 1.0) {
        vec3 from = there - Center;
        float d = length(from);
        float f = (d - Radius) / Width, crest = f > 0.0 ? exp(-f * f * 9.0) : exp(f * 1.7);
        float rough = 0.55 + 0.75 * noise(from * (1.6 / Width) + 5.0);
        light += (Tint * crest * rough + vec3(0.9) * exp(-f * f * 40.0) * (0.4 + 0.6 * Tint)) * Wave;
        vec3 normal = normalize(cross(dFdx(there), dFdy(there)));
        float faces = 0.35 + 0.65 * abs(dot(normal, from / max(d, 1e-3)));
        float falls = max(0.0, 1.0 - d / Lit);
        light += (scene * 2.2 + 0.05) * mix(Tint, vec3(1), 0.35 * falls * falls) * Light * falls * falls * faces;
        if (Scorch > 0.0) {
            float g = length(from.xz) / Burnt + 0.35 * (fbm2(from * 0.55) - 0.5);
            float cracks = pow(ridges(from * 0.42 + 3.0), 6.0), mask = smoothstep(1.0, 0.35, g) * smoothstep(Burnt * 0.8, Burnt * 0.2, abs(from.y));
            scene *= 1.0 - 0.62 * mask * min(1.0, Scorch * 1.6);
            light += mix(Tint, vec3(1), 0.45 * cracks) * mask * (cracks * 1.9 + 0.10) * Scorch * (0.85 + 0.15 * sin(Time * 0.5 + from.x));
        }
    }
    fragColor = vec4(scene + light * (1.0 - 0.45 * scene), 1.0);
}
