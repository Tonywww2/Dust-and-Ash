package com.tonywww.dustandash.content.illumiarm.client;

import com.tonywww.dustandash.content.illumiarm.petal.LightMoteEntity;
import com.tonywww.dustandash.platform.client.WorldShape;
import net.minecraft.world.phys.Vec3;

/** A bit of light to pick up. */
record LightMoteShape(double time, int color) implements WorldShape {
    static LightMoteShape of(LightMoteEntity mote, float partialTick) {
        return new LightMoteShape(mote.tickCount + partialTick, mote.color());
    }

    @Override
    public Mode mode() {
        return Mode.GLOWING_QUADS;
    }

    @Override
    public void draw(Vertices vertices) {
        Vec3 middle = new Vec3(0, 0.15 + 0.05 * Math.sin(time * 0.15), 0);
        double pulse = 0.85 + 0.15 * Math.sin(time * 0.3);
        LightShapes.gem(vertices, middle, 0.07, time * 0.1, LightShapes.WHITE, 230);
        LightShapes.gem(vertices, middle, 0.13 * pulse, -time * 0.07, color, 170);
        LightShapes.gem(vertices, middle, 0.22 * pulse, time * 0.05, color, 70);
    }
}
