#version 150

#moj_import <creepia:void.glsl>
#moj_import <creepia:screen.glsl>

uniform vec3 Center;
uniform float Radius;
uniform float Time;
uniform float Glow;
uniform float Reach;
uniform vec3 AxisU;
uniform vec3 AxisV;
uniform float White;

in vec3 at;
flat in mat4 back;

out vec4 fragColor;

const float HORIZON = 0.385;

float matter(vec2 p, float r) {
    float angle = atan(p.y, p.x), sum = 0.0;
    for (int i = 0; i < 2; i++) {
        float phase = fract(Time / 90.0 + 0.5 * float(i)), age = (phase - 0.5) * 90.0;
        float a = angle + 1.9 * log(r) - age * 0.085 / pow(r, 1.5) - Time * 0.02;
        vec3 q = vec3(cos(a) * 2.2, sin(a) * 2.2, r * 3.4 + float(i) * 13.0);
        float n = 0.55 * fbm(q * vec3(1.0, 1.0, 2.2)) + 0.45 * ridges(q * vec3(0.8, 0.8, 1.6));
        sum += (1.0 - abs(2.0 * phase - 1.0)) * n;
    }
    return sum;
}

void main() {
    vec3 ray = normalize(at), eye = -Center / Radius, n = normalize(cross(AxisU, AxisV));
    float along = -dot(eye, ray), away2 = dot(eye, eye) - along * along, away = sqrt(max(away2, 0.0));
    if (away >= Reach || along < 0.0 && dot(eye, eye) > Reach * Reach) {
        discard;
    }
    float half_ = sqrt(Reach * Reach - away2);
    vec3 p = eye + ray * max(along - half_, 0.0), v = ray;
    vec3 swirl = cross(p, v);
    float h2 = dot(swirl, swirl), nearest = length(p), side = dot(p, n);
    vec3 light = vec3(0);
    float through = 1.0, hit = -1.0;
    bool lost = false;
    float dither = hash1(vec3(gl_FragCoord.xy, 3.0));
    for (int i = 0; i < 72; i++) {
        float r = length(p);
        if (r < HORIZON) {
            lost = true;
            break;
        }
        if (r > Reach && dot(p, v) > 0.0) {
            break;
        }
        float step_ = clamp(r * 0.17, 0.03, 0.7) * (i == 0 ? dither : 1.0);
        v += -1.5 * h2 * HORIZON * p / pow(r, 5.0) * step_;
        vec3 q = p + v * step_;
        nearest = min(nearest, length(q));
        float s = dot(q, n);
        if (s * side < 0.0) {
            vec3 c = mix(p, q, side / (side - s));
            float rc = length(c);
            float shape = smoothstep(1.12, 1.45, rc) * smoothstep(3.7, 1.5, rc);
            if (shape > 0.0) {
                vec2 flat_ = vec2(dot(c, AxisU), dot(c, AxisV));
                float m = matter(flat_, rc), heat = shape * smoothstep(0.22, 0.95, m) * (0.35 + 1.75 / (rc * rc));
                vec3 runs = normalize(AxisV * flat_.x - AxisU * flat_.y);
                float beam = pow(1.0 / (1.0 + 0.42 * dot(runs, v)), 3.0);
                vec3 tone = mix(vec3(0.30, 0.06, 0.95), vec3(0.72, 0.36, 1.0), smoothstep(0.10, 0.5, heat));
                tone = mix(tone, vec3(1.0, 0.93, 1.0), smoothstep(0.60, 1.7, heat * beam));
                light += through * tone * heat * min(beam, 2.4) * Glow * 1.9;
                through *= 1.0 - clamp(shape * smoothstep(0.15, 0.6, m) * 0.85, 0.0, 0.92);
                hit = hit < 0.0 ? distance(c, eye) : hit;
            }
        }
        light += through * vec3(0.34, 0.10, 0.85) * exp(-abs(s) * 9.0) * smoothstep(1.0, 1.5, r) * smoothstep(3.6, 1.6, r) * step_ * 0.30 * Glow;
        p = q;
        side = s;
    }
    float edge = 1.0 - smoothstep(0.38, 0.96, away / Reach);
    vec2 straight = gl_FragCoord.xy / ScreenSize;
    float depth = texture(Sampler1, straight).r, middle = length(eye);
    edge *= depth >= 1.0 ? 1.0 : smoothstep(middle * 0.97, middle * 1.03 + 2.2, length(place(back, straight, depth)) / Radius);
    vec3 behind = vec3(0);
    float cover = 0.0;
    if (lost) {
        cover = 1.0;
        hit = hit < 0.0 ? length(eye) - 0.8 : hit;
    } else {
        float ring = exp(-max(nearest - 0.60, 0.0) * 15.0) + 0.35 * exp(-max(nearest - 0.60, 0.0) * 4.0);
        light += through * mix(vec3(0.55, 0.22, 1.0), vec3(1.0, 0.92, 1.0), clamp(ring, 0.0, 1.0)) * ring * (0.9 + 0.5 * Glow);
        vec3 seen = project(Center + (p + normalize(v) * 26.0) * Radius);
        vec2 bent = mix(straight, seen.xy, edge);
        float ok = inside(bent) * step(0.0, dot(v, ray) + 0.1);
        if (texture(Sampler1, bent).r < project(Center).z) {
            ok = 0.0;
        }
        vec3 scene = mix(texture(Sampler0, straight).rgb, texture(Sampler0, bent).rgb, ok);
        float shade = 0.80 * pow(edge, 1.6) * exp(-max(away - 1.0, 0.0) * 0.55);
        behind = scene * (1.0 - shade);
        light += through * vec3(0.20, 0.05, 0.55) * shade * (0.25 + 0.35 * Glow) * (0.75 + 0.5 * noise(normalize(eye + ray * along) * 2.0 + Time * 0.02));
        cover = 1.0;
        if (hit < 0.0) {
            light *= smoothstep(0.0, 0.25, edge + (depth >= 1.0 ? 1.0 : 0.0));
            hit = middle;
        }
    }
    light += vec3(pow(White, 2.5), pow(White, 6.0), pow(White, 1.2) * 1.5) * (lost ? 1.1 : 0.5 * exp(-max(away - 1.0, 0.0) * 1.4));
    light = 1.0 - exp(-light);
    fragColor = vec4(behind * through + light, cover);
    gl_FragDepth = min(project(Center + ray * (hit - middle) * Radius).z, 0.9999999);
}
