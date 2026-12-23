package com.tonywww.dustandash.platform.client;

/**
 * How a smoke particle looks: its colour (0 to 1 per channel), its opacity at the start, from where it fades to nothing,
 * its size and how long it lives. Size and life vary by up to {@code sizeSpread} and {@code lifeSpread}.
 */
public record SmokeStyle(float red, float green, float blue, float alpha, float size, float sizeSpread, int life, int lifeSpread,
                         float friction, float gravity) {
}
