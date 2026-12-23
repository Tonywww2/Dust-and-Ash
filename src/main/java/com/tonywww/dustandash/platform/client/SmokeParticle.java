package com.tonywww.dustandash.platform.client;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleProvider;
import net.minecraft.client.particle.SpriteSet;
import net.minecraft.core.particles.SimpleParticleType;
//? if >=26.1 {
/*import net.minecraft.client.particle.SingleQuadParticle;
import net.minecraft.util.RandomSource;
*///?} else {
import net.minecraft.client.particle.ParticleRenderType;
import net.minecraft.client.particle.TextureSheetParticle;
//?}

/** A see-through puff that goes through its textures as it ages. */
//? if >=26.1 {
/*final class SmokeParticle extends SingleQuadParticle {
*///?} else {
final class SmokeParticle extends TextureSheetParticle {
//?}
    private final SpriteSet sprites;
    private final SmokeStyle style;

    private SmokeParticle(ClientLevel level, double x, double y, double z, double velocityX, double velocityY, double velocityZ,
                          SpriteSet sprites, SmokeStyle style) {
        //? if >=26.1 {
        /*super(level, x, y, z, velocityX, velocityY, velocityZ, sprites.first());
        *///?} else {
        super(level, x, y, z, velocityX, velocityY, velocityZ);
        //?}
        this.sprites = sprites;
        this.style = style;
        this.friction = style.friction();
        this.gravity = style.gravity();
        this.lifetime = style.life() + this.random.nextInt(style.lifeSpread());
        this.quadSize = style.size() + this.random.nextFloat() * style.sizeSpread();
        this.rCol = style.red();
        this.gCol = style.green();
        this.bCol = style.blue();
        this.alpha = style.alpha();
        this.setSpriteFromAge(sprites);
    }

    @Override
    public void tick() {
        super.tick();
        if (!this.removed) {
            this.setSpriteFromAge(this.sprites);
            this.alpha = this.style.alpha() * (1f - (float) this.age / this.lifetime);
        }
    }

    //? if >=26.1 {
    /*@Override
    protected Layer getLayer() {
        return Layer.TRANSLUCENT;
    }
    *///?} else {
    @Override
    public ParticleRenderType getRenderType() {
        return ParticleRenderType.PARTICLE_SHEET_TRANSLUCENT;
    }
    //?}

    record Provider(SpriteSet sprites, SmokeStyle style) implements ParticleProvider<SimpleParticleType> {
        //? if >=26.1 {
        /*@Override
        public Particle createParticle(SimpleParticleType type, ClientLevel level, double x, double y, double z,
                                       double velocityX, double velocityY, double velocityZ, RandomSource random) {
        *///?} else {
        @Override
        public Particle createParticle(SimpleParticleType type, ClientLevel level, double x, double y, double z,
                                       double velocityX, double velocityY, double velocityZ) {
        //?}
            return new SmokeParticle(level, x, y, z, velocityX, velocityY, velocityZ, sprites, style);
        }
    }
}
