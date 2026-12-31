float hash1(vec3 p) {
    p = fract(p * vec3(0.1031, 0.1030, 0.0973));
    p += dot(p, p.yxz + 33.33);
    return fract((p.x + p.y) * p.z);
}

vec3 hash3(vec3 p) {
    p = fract(p * vec3(0.1031, 0.1030, 0.0973));
    p += dot(p, p.yxz + 33.33);
    return fract((p.xxy + p.yxx) * p.zyx);
}

float noise(vec3 p) {
    vec3 i = floor(p), f = fract(p);
    f = f * f * (3.0 - 2.0 * f);
    return mix(mix(mix(hash1(i), hash1(i + vec3(1, 0, 0)), f.x), mix(hash1(i + vec3(0, 1, 0)), hash1(i + vec3(1, 1, 0)), f.x), f.y),
            mix(mix(hash1(i + vec3(0, 0, 1)), hash1(i + vec3(1, 0, 1)), f.x), mix(hash1(i + vec3(0, 1, 1)), hash1(i + vec3(1, 1, 1)), f.x), f.y), f.z);
}

const mat3 TURN = mat3(0.00, 0.80, 0.60, -0.80, 0.36, -0.48, -0.60, -0.48, 0.64);

float fbm(vec3 p) {
    float sum = 0.0, size = 0.5;
    for (int i = 0; i < 4; i++) {
        sum += size * noise(p);
        p = TURN * p * 2.03 + 7.1;
        size *= 0.5;
    }
    return sum / 0.9375;
}

float fbm2(vec3 p) {
    return (noise(p) + 0.5 * noise(TURN * p * 2.03 + 7.1)) / 1.5;
}

float ridges(vec3 p) {
    float sum = 0.0, size = 0.5;
    for (int i = 0; i < 3; i++) {
        float n = 1.0 - abs(2.0 * noise(p) - 1.0);
        sum += size * n * n;
        p = TURN * p * 2.1 + 3.7;
        size *= 0.5;
    }
    return sum / 0.875;
}

vec3 stars(vec3 way, float scale, float rate, float time) {
    vec3 p = way * scale, cell = floor(p), dice = hash3(cell);
    if (dice.x > rate) {
        return vec3(0);
    }
    float d = length(fract(p) - 0.5 - 0.5 * (hash3(cell + 17.0) - 0.5)), size = 0.05 + 0.10 * dice.y * dice.y;
    float light = exp(-d * d / (size * size)) * (0.55 + 0.45 * sin(time * (0.03 + 0.12 * dice.z) + dice.y * 40.0)) * (0.4 + dice.z);
    return light * mix(vec3(0.72, 0.62, 1.0), vec3(1.0, 0.95, 0.9), dice.z);
}

vec3 emptiness(vec3 way, float time, float detail) {
    vec3 p = way * 2.1 + vec3(0, time * 0.0012, 0);
    vec3 warp = vec3(fbm2(p + 1.7), fbm2(p + 9.2), fbm2(p + 5.3)) - 0.5;
    float cloud = fbm(p * 1.3 + warp * 2.4), veins = ridges(p * 1.1 + warp * 1.6 + 4.0), dust = fbm2(p * 2.3 - warp * 2.0 + 11.0);
    vec3 light = vec3(0.012, 0.004, 0.030);
    light += vec3(0.20, 0.05, 0.52) * pow(smoothstep(0.38, 0.92, cloud), 1.5) * 1.5;
    light += vec3(0.62, 0.20, 0.95) * pow(veins, 5.0) * smoothstep(0.40, 0.75, cloud) * 1.0;
    light += vec3(0.05, 0.12, 0.50) * smoothstep(0.50, 0.95, fbm2(p * 0.9 - 6.0)) * 0.7;
    light *= 0.35 + 0.9 * smoothstep(0.28, 0.62, dust);
    light += stars(way, 38.0, 0.16, time) * 0.9 + stars(way, 80.0 * detail, 0.12, time) * 0.7;
    return light;
}
