// What is seen through everything of the boss that is black: one place beyond the world, the same through each hole. It is made
// of squares like the world is, and never still. All versions of the game include this file.
float outsideHash(vec3 p) {
    p = fract(p * vec3(0.1031, 0.1030, 0.0973));
    p += dot(p, p.yxz + 33.33);
    return fract((p.x + p.y) * p.z);
}

// The same hash at the eight corners of a cube, and what is between them. It is asked for up to fourteen times in each pixel, so
// what several corners have in common is worked out only once
float outsideCloud(vec3 p) {
    vec3 i = floor(p);
    vec3 f = p - i;
    f = f * f * (3.0 - 2.0 * f);
    vec3 a = fract(i * vec3(0.1031, 0.1030, 0.0973));
    vec3 b = fract((i + 1.0) * vec3(0.1031, 0.1030, 0.0973));
    vec4 x = vec4(a.x, b.x, a.x, b.x);
    vec4 y = vec4(a.yy, b.yy);
    vec4 flat4 = x + y;
    vec4 dots = 2.0 * x * y + 33.33 * flat4;
    vec4 near = dots + a.z * (a.z + 33.33);
    vec4 far = dots + b.z * (b.z + 33.33);
    vec4 all = mix(fract((flat4 + 2.0 * near) * (a.z + near)), fract((flat4 + 2.0 * far) * (b.z + far)), f.z);
    vec2 row = mix(all.xz, all.yw, f.x);
    return mix(row.x, row.y, f.y);
}

// Where a direction meets a cube around the eye. On sides that are 2 * size squares wide, floor(place * size) is the square there
vec3 outsideCube(vec3 direction) {
    vec3 a = abs(direction);
    return clamp(direction / max(a.x, max(a.y, a.z)), -0.9999, 0.9999);
}

vec3 outsideTurned(vec3 d, float a, float b) {
    d.xz = mat2(cos(a), sin(a), -sin(a), cos(a)) * d.xz;
    d.xy = mat2(cos(b), sin(b), -sin(b), cos(b)) * d.xy;
    return d;
}

// One layer of stars, close together where there are many. A few of them are red, and all of them flicker
vec3 outsideStars(vec3 direction, float size, float few, float time) {
    vec3 square = floor(outsideCube(direction) * size);
    float star = outsideHash(square + size);
    if (star < few) {
        return vec3(0.0);
    }
    float other = outsideHash(square.zxy + 7.0);
    float light = (star - few) / (1.0 - few);
    light = 0.16 + 0.84 * light * light * light;
    light *= 0.7 + 0.3 * sin(time * (0.4 + 1.8 * other) + other * 40.0);
    return light * (other > 0.965 ? vec3(0.62, 0.13, 0.13) : mix(vec3(0.50, 0.58, 0.82), vec3(0.80, 0.80, 0.84), other));
}

// Up and down once from each whole number to the next, from -1 to 1. It takes the place of sines, which cost much more
vec3 outsideWave(vec3 x) {
    vec3 w = abs(fract(x) * 2.0 - 1.0);
    return w * w * (6.0 - 4.0 * w) - 1.0;
}

// Where something is that wanders about at random. The clock of the shader starts again every 1200 seconds, and by then everything
// is back: turn counts these times
vec3 outsideWander(float turn, float which) {
    vec3 fast = turn * vec3(47.0, 59.0, 53.0) + which * vec3(0.37, 0.65, 0.94);
    vec3 wave = outsideWave(fast);
    return outsideWave(turn * vec3(19.0, 29.0, 23.0) + which * vec3(0.27, 0.49, 0.75) + 0.22 * wave.zxy) + 0.35 * wave;
}

// Dark clouds stand one behind another out to where the stars are, and each is seen through the gaps in the nearer ones. They are
// nowhere near, but near enough to shift as the eye moves: the nearest the most, the stars not at all. Each of them goes its own way
vec3 outside(vec3 direction, vec3 eye, float time) {
    vec3 color = vec3(0.0);
    float open = 1.0;
    float reach = 2.5;
    vec3 cube = outsideCube(direction);
    float turn = time / 1200.0;
    for (int i = 0; i < 4; i++) {
        float far = float(i) / 3.0;
        vec3 at = normalize(floor(cube * (36.0 + 100.0 * far)) + 0.5) * reach;
        // It swirls, too
        at += 0.35 * outsideWave(at.yzx * 0.18 + turn * vec3(61.0, 43.0, 71.0) + float(i) * 0.16);
        at += eye * 0.02 + outsideWander(turn, float(i)) * 1.1 + float(i) * 17.0;
        float wall = outsideCloud(at) * 0.66 - mix(0.62, 0.52, far);
        // Where the large shapes leave a gap, the small ones cannot close it
        if (wall > -0.34) {
            wall += outsideCloud(at * 2.7 + 5.0) * 0.34;
        }
        if (wall > 0.0) {
            // The edge of a gap catches what little light comes from behind
            float edge = floor(clamp(1.0 - wall * 8.0, 0.0, 1.0) * 4.0) * 0.25;
            float thin = edge * edge * 0.5;
            color += open * (1.0 - thin) * mix(vec3(0.022, 0.020, 0.034), vec3(0.032, 0.036, 0.064), far) * (0.7 + 1.3 * edge);
            open *= mix(0.30, 0.48, far) + thin * 0.6;
            // Nothing of what is farther away would still be seen
            if (open < 0.06) {
                break;
            }
        }
        reach *= 1.5;
    }
    vec3 back = vec3(0.0);
    float many = 0.5;
    if (open >= 0.06) {
        vec3 at = normalize(floor(cube * 170.0) + 0.5) * 2.4;
        vec3 flow = at + 0.2 * outsideWander(turn, 7.0);
        many = outsideCloud(flow + 40.0) * 0.6 + outsideCloud(flow * 2.3 + 9.0) * 0.4;
        many = smoothstep(0.25, 0.78, many);
        back = mix(vec3(0.012, 0.012, 0.026), vec3(0.105, 0.116, 0.190), floor(many * 8.0) / 8.0);
        // Only at the very back, and only here and there, threads of red that writhe and stray
        vec3 stray = outsideWander(turn, 11.0);
        float there = smoothstep(0.50, 0.72, outsideCloud(at * 0.8 + 70.0 + stray * 0.7));
        if (there > 0.0) {
            vec3 writhes = at * 1.3 + 0.16 * outsideWave(at.zxy * 0.8 + turn * vec3(151.0, 127.0, 173.0)) + stray.yzx * 0.6;
            float thread = 1.0 - abs(outsideCloud(writhes + 3.0) * 2.0 - 1.0) * 26.0;
            back += clamp(thread, 0.0, 1.0) * there * vec3(0.17, 0.007, 0.016);
        }
    }
    vec3 turned = outsideTurned(direction, time * 0.0052359878, 0.3);
    vec3 stars = outsideStars(turned, 250.0, 0.978 - 0.045 * many, time) + outsideStars(turned.zxy, 120.0, 0.990, time);
    // Even through a small hole some of them are seen, wherever it is
    return color + back * open + stars * max(open, 0.3);
}

// The blacker something is, the more is seen through it
vec4 outsideThrough(vec4 color, vec3 direction, vec3 eye, float time) {
    float black = 1.0 - 4.0 * min(color.r, min(color.g, color.b));
    if (black <= 0.0) {
        return color;
    }
    // On a screen, see outside_direction.glsl. There one side of the cube is repeated, each time the other way round. What is seen there
    // is no larger than an icon, and on a bright ground: it has to be brighter
    if (direction.z == 0.0) {
        direction = vec3(abs(fract(direction.xy * 0.5) * 2.0 - 1.0) * 2.0 - 1.0, 1.0);
        black *= 2.4;
    }
    return color + vec4(black * outside(direction, eye, time), 0.0);
}

// Only what is seen through the black, to be drawn over a picture in which everything else is already there
vec4 outsideOver(vec4 color, vec3 direction, vec3 eye, float time) {
    float black = clamp(1.0 - 4.0 * min(color.r, min(color.g, color.b)), 0.0, 1.0);
    return outsideThrough(color, direction, eye, time) * vec4(1.0, 1.0, 1.0, black);
}
