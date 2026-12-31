#version 150

#moj_import <creepia:void.glsl>
#moj_import <creepia:screen.glsl>

uniform vec3 Center;
uniform float Radius;
uniform float Reach;
uniform float Time;
uniform float Swell;
uniform float Burst;

in vec3 at;
flat in mat4 back;

out vec4 fragColor;

vec4 star(vec3 eye, vec3 ray, float far) {
    float along = -dot(eye, ray);
    vec3 nearest = eye + ray * along;
    float away = length(nearest);
    vec3 light = vec3(0);
    float cover = 0.0;
    float free = far >= 1e5 ? 1.0 : away < 1.1 ? step(along - 1.0, far) : 0.30 * smoothstep(along - 2.0, along + 1.5, far);
    vec3 axis = normalize(eye), beam = ray / max(1e-3, -dot(ray, axis)) + axis;
    vec3 dir = beam / max(length(beam), 1e-5);
    float shiver = 0.05 * (fbm2(dir * 3.0 + Time * 0.09) - 0.5) * (1.0 + 2.0 * Swell);
    float edge = 1.0 + shiver;
    if (away < edge) {
        vec3 p = nearest - ray * sqrt(max(0.0, edge * edge - away * away));
        float rim = sqrt(max(0.0, 1.0 - away * away / (edge * edge)));
        float grain = fbm(p * 5.0 + vec3(0, Time * 0.06, 0)), seams = pow(ridges(p * 2.1 - Time * 0.015), 4.0);
        float heat = clamp(0.10 + rim * 1.25 + (grain - 0.5) * 0.9 - seams * (0.75 - 0.5 * Swell) + 0.45 * Swell, 0.0, 1.0);
        light = mix(vec3(0.34, 0.09, 0.95), vec3(0.90, 0.66, 1.05), smoothstep(0.0, 0.55, heat));
        light = mix(light, vec3(3.6, 3.4, 3.7), smoothstep(0.45, 1.0, heat));
        cover = 1.0;
    } else {
        float d = away - edge;
        float flames = fbm(vec3(dir * 4.0) + vec3(0, 0, 0) - dir * Time * 0.06 + d * 1.2);
        light += vec3(0.80, 0.55, 1.0) * exp(-d * (5.5 - 3.0 * flames)) * 1.5;
        light += vec3(0.42, 0.12, 0.95) * exp(-d * 1.25) * 0.75;
        float length_ = 1.1 + 3.0 * Swell, slow = Time * 0.010;
        float rays = pow(noise(dir * 9.0 + slow), 4.0) * 1.5 + pow(noise(dir * 23.0 - slow * 1.7), 6.0) * 2.4 + pow(noise(dir * 4.0 + slow * 0.6), 3.0) * 0.5;
        light += vec3(0.86, 0.68, 1.0) * rays * exp(-d / length_ * 1.8) * (0.6 + 0.8 * Swell);
        float dark = pow(noise(dir * 11.0 + 31.0 + Time * 0.012), 5.0) * 2.1 * exp(-d / length_ * 1.3);
        cover = clamp(dark + 0.55 * exp(-d * 1.1), 0.0, 0.92);
    }
    float fade = 1.0 - smoothstep(0.55, 0.98, away / Reach);
    return vec4(light, cover) * fade * free;
}

vec4 explosion(vec3 eye, vec3 ray, float far) {
    float along = -dot(eye, ray), away2 = dot(eye, eye) - along * along;
    if (away2 > 1.44) {
        return vec4(0);
    }
    float half_ = sqrt(1.44 - away2), t = max(along - half_, 0.0), end = min(along + half_, far);
    if (end <= t) {
        return vec4(0);
    }
    const int STEPS = 46;
    float step_ = (end - t) / float(STEPS), through = 1.0, left = 1.0 - Burst;
    t += step_ * (0.25 + 0.5 * hash1(vec3(gl_FragCoord.xy, 5.0)));
    vec3 light = vec3(0);
    for (int i = 0; i < STEPS && through > 0.02; i++, t += step_) {
        vec3 p = eye + ray * t;
        float r = length(p);
        vec3 dir = p / max(r, 1e-3);
        float lump = fbm(dir * 3.4 + vec3(r * 1.5 - Time * 0.045)), front = 0.70 + 0.55 * lump;
        float inner = 0.02 + 0.75 * Burst;
        float dense = smoothstep(front, front - 0.22, r) * smoothstep(inner - 0.25, inner + 0.10, r);
        float threads = ridges(dir * 5.0 + vec3(r * 2.4 - Time * 0.06));
        dense *= smoothstep(0.30, 0.62, lump) * left;
        float heat = ((1.0 - Burst * 0.85) * (0.30 + 1.5 * threads * threads) + 1.5 * exp(-Burst * 9.0)) * smoothstep(1.2, 0.25, r);
        vec3 tone = mix(vec3(0.05, 0.01, 0.12), vec3(0.45, 0.12, 0.98), smoothstep(0.04, 0.42, heat));
        tone = mix(tone, vec3(1.0, 0.88, 1.0), smoothstep(0.42, 1.05, heat));
        float a = 1.0 - exp(-dense * step_ * 9.0);
        light += through * a * tone * (0.8 + 2.2 * heat);
        through *= 1.0 - a;
        light += through * vec3(0.85, 0.68, 1.0) * exp(-r * 6.5) * step_ * 6.0 * left * left;
    }
    float away = sqrt(max(away2, 0.0)), rim = (away - 1.12) / 0.028;
    light += vec3(0.80, 0.58, 1.0) * exp(-rim * rim) * 0.75 * left * step(0.0, along) * step(along, far);
    return vec4(light, 1.0 - through);
}

void main() {
    vec3 ray = normalize(at), eye = -Center / Radius;
    vec2 uv = gl_FragCoord.xy / ScreenSize;
    float depth = texture(Sampler1, uv).r, far = depth >= 1.0 ? 1e6 : length(place(back, uv, depth)) / Radius;
    vec4 seen = Burst > 0.0 ? explosion(eye, ray, far) : star(eye, ray, far);
    fragColor = vec4(1.0 - exp(-seen.rgb * 1.35), seen.a);
}
