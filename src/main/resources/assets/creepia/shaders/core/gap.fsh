#version 150

#moj_import <creepia:void.glsl>
#moj_import <creepia:screen.glsl>

uniform vec2 Size;
uniform float Open;
uniform float Time;
uniform float Snap;

in vec3 at;
in vec2 uv;

out vec4 fragColor;

void main() {
    vec3 ray = normalize(at);
    float tall = min(1.0, Open * 2.6), y = uv.y * 1.35 / max(tall, 0.02), x = uv.x * 3.2;
    float bow = pow(max(0.0, 1.0 - y * y), 0.85);
    float jagL = noise(vec3(y * 5.0, 3.0, Time * 0.02)) + 0.5 * noise(vec3(y * 14.0, 8.0, Time * 0.05));
    float jagR = noise(vec3(y * 5.0, 23.0, Time * 0.02)) + 0.5 * noise(vec3(y * 14.0, 28.0, Time * 0.05));
    float lean = 0.22 * sin(y * 2.4 + 0.6) * bow;
    float wide = bow * Open;
    float left = lean - wide * (0.75 + 0.75 * jagL), right = lean + wide * (0.75 + 0.75 * jagR);
    float d = max(left - x, x - right) * Size.x / 3.2;
    float over = max(0.0, abs(y) - 1.0) * Size.y / 1.35 * tall;
    d = max(d, 0.0) + over + min(d, 0.0);
    float scale = max(Size.y * 0.45, 0.6);
    vec2 here = gl_FragCoord.xy / ScreenSize;
    vec3 light;
    float cover;
    float fade = smoothstep(1.0, 0.55, abs(uv.x)) * smoothstep(1.0, 0.78, abs(uv.y));
    if (d < 0.0 && Open > 0.01) {
        float deep = min(1.0, -d / (0.35 * scale));
        light = emptiness(normalize(ray), Time * 6.0, 0.7) * 1.7;
        vec3 q = ray * 3.0;
        float tunnel = pow(ridges(vec3(q.xy * 1.6, q.z + Time * 0.02) + 9.0), 4.0);
        light += vec3(0.45, 0.14, 0.95) * tunnel * 0.55;
        light *= 0.25 + 0.75 * deep;
        light += vec3(0.95, 0.80, 1.0) * exp(d * 11.0 / scale) * 1.1 + vec3(0.55, 0.16, 1.0) * exp(d * 3.6 / scale) * 0.7;
        cover = 1.0;
    } else {
        float burn = exp(-d * 14.0 / scale), glow = exp(-d * 3.4 / scale);
        float threads = pow(ridges(vec3(x * 0.9, y * 2.4, Time * 0.03) + 2.0), 7.0) * exp(-d * 1.9 / scale);
        light = (vec3(1.0, 0.90, 1.0) * burn * 1.3 + vec3(0.52, 0.15, 1.0) * glow * (0.55 + 0.3 * sin(Time * 0.4)) + vec3(0.72, 0.42, 1.0) * threads * 1.5) * min(1.0, Open * 4.0) * fade;
        float pull = glow * fade * Open;
        vec2 inwards = vec2(dFdx(uv.x), dFdy(uv.x));
        vec2 shift = -sign(uv.x) * normalize(inwards + 1e-6) * pull * 0.035;
        shift *= vec2(ScreenSize.y / ScreenSize.x, 1.0);
        vec2 bent = here - shift;
        vec3 scene = texture(Sampler0, clamp(bent, 0.0, 1.0)).rgb;
        cover = min(1.0, pull * 12.0);
        light += scene * (1.0 - 0.55 * pull) * cover;
    }
    light += vec3(1.0, 0.92, 1.0) * Snap * (exp(-abs(x - lean) * 7.0) * smoothstep(1.35, 0.0, abs(uv.y * 1.35)) * 2.2 + 0.5 * exp(-length(vec2(uv.x * Size.x, uv.y * Size.y)) * 1.6)) * fade;
    fragColor = vec4(light, cover);
}
