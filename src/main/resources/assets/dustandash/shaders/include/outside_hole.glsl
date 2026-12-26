// Holes in paper through which the outside is seen, see Canvas.Hole. They are torn along the pixels of the picture.
float holeRough(vec2 at, float seed) {
    return 0.55 * outsideHash(vec3(floor(at / 5.0), seed)) + 0.30 * outsideHash(vec3(floor(at / 2.0), seed + 9.0))
        + 0.15 * outsideHash(vec3(at, seed + 5.0));
}

// kind is 0 for a whole page of 127 x 165, 1 and 2 for its corners of 40 x 40 at the left and at the right, and more for a round hole
// around (0, 0), which is open for as many pixels as open says; the others are open for this part of them.
bool holeAt(vec2 at, int kind, float seed, float open) {
    float rough = holeRough(at, seed);
    if (kind == 0) {
        vec2 size = vec2(127.0, 165.0);
        vec2 edge = min(at, size - 1.0 - at);
        float middle = length(at + 0.5 - size * 0.5) / length(size * 0.5);
        return min(edge.x, edge.y) > rough * 5.0 - 1.0 && middle < open * 1.5 - rough * 0.3 + (open >= 1.0 ? 1.0 : 0.0);
    }
    vec2 from = kind == 1 ? vec2(-1.0, 40.0) : kind == 2 ? vec2(40.0, 40.0) : vec2(0.0);
    return length(at - from) < open * (kind < 3 ? 40.0 : 1.0) * (0.72 + 0.4 * rough);
}

bool holeNear(vec2 at, float far, int kind, float seed, float open) {
    return holeAt(at + vec2(far, 0.0), kind, seed, open) || holeAt(at - vec2(far, 0.0), kind, seed, open)
        || holeAt(at + vec2(0.0, far), kind, seed, open) || holeAt(at - vec2(0.0, far), kind, seed, open);
}

// code holds the kind and the seed, how far it is open, and where the eye is. No alpha means that nothing is drawn
vec4 outsideHole(vec2 place, vec4 code, vec2 across, float time) {
    vec4 bytes = floor(code * 255.0 + 0.5);
    int kind = int(bytes.r / 32.0);
    float seed = mod(bytes.r, 32.0);
    float open = kind < 3 ? code.g : bytes.g * 0.5;
    vec2 at = floor(place);
    if (holeAt(at, kind, seed, open)) {
        vec2 look = (code.ba - 0.5) * 14.0;
        return vec4(outside(normalize(vec3(across / 210.0, 1.0)), vec3(look, time * 0.6), time) * 1.25, 1.0);
    }
    // The torn edge of the paper. The air has none
    if (open <= 0.0 || kind > 3) {
        return vec4(0.0);
    }
    return holeNear(at, 1.0, kind, seed, open) ? vec4(0.431, 0.353, 0.235, 1.0)
        : holeNear(at, 2.0, kind, seed, open) ? vec4(0.851, 0.780, 0.612, 1.0) : vec4(0.0);
}
