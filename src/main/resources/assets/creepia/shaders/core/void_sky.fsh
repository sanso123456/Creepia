#version 150

#moj_import <creepia:void.glsl>

uniform vec3 Hole;
uniform float Dark;
uniform float Pull;
uniform float Flash;
uniform float Time;

in vec3 at;

out vec4 fragColor;

void main() {
    vec3 way = normalize(at), h = normalize(Hole);
    float c = dot(way, h), angle = acos(clamp(c, -1.0, 1.0));
    vec3 u = normalize(cross(h, abs(h.y) > 0.95 ? vec3(1, 0, 0) : vec3(0, 1, 0))), v = cross(h, u);
    float turn = atan(dot(way, v), dot(way, u));
    float wind = Pull * 1.7 / (angle * 2.2 + 0.35) + Time * 0.0016;
    vec3 wound = h * c + sin(angle) * (u * cos(turn + wind) + v * sin(turn + wind));
    vec3 light = emptiness(wound, Time, 1.0);
    float s = turn + wind * 1.4;
    vec3 q = vec3(cos(s) * 7.0, sin(s) * 7.0, angle * 1.6 + Time * 0.035);
    float streak = pow(ridges(q), 7.0) * smoothstep(1.9, 0.25, angle) * Pull;
    light += vec3(0.50, 0.20, 1.0) * streak * 0.85;
    light += vec3(0.26, 0.07, 0.62) * Pull * exp(-angle * 2.4) * 0.75;
    light += vec3(0.75, 0.60, 1.0) * Flash * (0.35 + 0.9 * exp(-angle * 1.3));
    light += vec3(0.17, 0.05, 0.36) * exp(-abs(way.y) * 7.0) * (0.55 + 0.45 * Pull);
    light = 1.0 - exp(-light * 1.25);
    light += (hash1(vec3(gl_FragCoord.xy, 1.0)) - 0.5) / 255.0;
    fragColor = vec4(light * Dark, Dark);
}
