#version 150

#moj_import <creepia:void.glsl>

uniform vec3 AxisU;
uniform vec3 AxisV;
uniform vec3 Sun;
uniform float Kind;
uniform float Seed;
uniform float Time;
uniform float Heat;

in vec2 uv;

out vec4 fragColor;

void main() {
    vec2 p = uv * 1.25;
    float r2 = dot(p, p), r = sqrt(r2);
    vec3 front = normalize(cross(AxisU, AxisV));
    vec3 air = Kind < 0.5 ? vec3(0.9, 0.6, 0.35) : Kind < 1.5 ? vec3(0.35, 0.6, 1.0) : Kind < 2.5 ? vec3(0.9, 0.3, 0.15) : Kind < 3.5 ? vec3(0.55, 0.85, 1.0) : vec3(0.65, 0.3, 1.0);
    if (r >= 1.0) {
        float glow = exp(-(r - 1.0) * 16.0) * smoothstep(1.25, 1.1, r);
        vec3 n = normalize(AxisU * p.x + AxisV * p.y);
        glow *= 0.25 + 0.75 * smoothstep(-0.4, 0.8, dot(n, Sun));
        fragColor = vec4(mix(air, vec3(0.7, 0.4, 1.0), 0.45) * glow * 0.9, glow * 0.35);
        gl_FragDepth = 1.0;
        return;
    }
    vec3 n = normalize(AxisU * p.x + AxisV * p.y + front * sqrt(1.0 - r2));
    float a = Time * 0.012 + Seed;
    vec3 q = vec3(n.x * cos(a) - n.z * sin(a), n.y + 0.25 * n.x, n.x * sin(a) + n.z * cos(a)), s = q * 1.8 + Seed * 7.3;
    vec3 ground;
    float shine = 0.0;
    float rough = fbm(s * 2.2);
    if (Kind < 0.5 || Kind > 3.5) {
        float band = q.y * 7.0 + 1.6 * (fbm(vec3(s.x, s.y * 3.0, s.z)) - 0.5) + Seed;
        float b = 0.5 + 0.5 * sin(band * 2.2), fine = 0.5 + 0.5 * sin(band * 7.0 + rough * 3.0);
        ground = Kind < 0.5 ? mix(vec3(0.55, 0.32, 0.16), vec3(0.95, 0.82, 0.62), b) : mix(vec3(0.20, 0.07, 0.42), vec3(0.72, 0.46, 0.98), b);
        ground *= 0.78 + 0.32 * fine;
    } else if (Kind < 1.5) {
        float land = smoothstep(0.50, 0.55, rough);
        ground = mix(vec3(0.05, 0.16, 0.42), mix(vec3(0.16, 0.36, 0.13), vec3(0.48, 0.40, 0.24), smoothstep(0.55, 0.72, rough)), land);
        ground = mix(ground, vec3(0.93, 0.96, 1.0), smoothstep(0.74, 0.86, abs(q.y) + 0.2 * rough));
        ground = mix(ground, vec3(1.0), 0.85 * smoothstep(0.52, 0.75, fbm(s * 1.7 + vec3(4.0, Time * 0.004, 9.0))));
        shine = 1.0 - land;
    } else if (Kind < 2.5) {
        ground = mix(vec3(0.22, 0.06, 0.04), vec3(0.72, 0.30, 0.14), rough);
    } else {
        ground = mix(vec3(0.42, 0.66, 0.82), vec3(0.95, 0.99, 1.0), rough) * (0.7 + 0.4 * (1.0 - pow(ridges(s * 1.6), 5.0)));
    }
    float lit = dot(n, Sun), day = smoothstep(-0.15, 0.75, lit);
    vec3 light = ground * (0.10 + 1.15 * day) * mix(vec3(0.85, 0.62, 1.0), vec3(1), 0.5);
    light += shine * vec3(0.8, 0.7, 1.0) * pow(max(0.0, dot(reflect(-Sun, n), front)), 22.0) * 0.8;
    float cracks = pow(ridges(s * 1.25 + 5.0), 7.0) * smoothstep(-0.7, 0.9, lit + 1.4 * Heat - 0.7);
    light += mix(vec3(1.0, 0.35, 0.10), vec3(0.85, 0.50, 1.0), Heat) * cracks * (Kind > 1.5 && Kind < 2.5 ? 1.2 + Heat : 2.2 * Heat);
    light += air * pow(1.0 - sqrt(1.0 - r2), 2.6) * (0.25 + 0.9 * day);
    float smooth_ = smoothstep(1.0, 0.975, r);
    gl_FragDepth = gl_FragCoord.z;
    fragColor = vec4(light * smooth_, smooth_);
}
