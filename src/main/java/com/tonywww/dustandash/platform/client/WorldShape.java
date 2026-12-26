package com.tonywww.dustandash.platform.client;

/** Coloured geometry in the world, made in code instead of a model. */
public interface WorldShape {
    /** How the vertices are put together. */
    enum Mode {
        /** Four vertices each; bright and see-through, like lightning. */
        GLOWING_QUADS,
        /** Two vertices each. */
        LINES,
        /** Four vertices each; solid, with textures of blocks, and shaded like an entity. */
        BLOCKS,
        /** The same, but textures may have holes, and both sides of each quad are seen: for whole models of blocks. */
        MODELS,
        /**
         * Four vertices each; plain colours, seen from both sides. Neither light nor fog changes them, and they may be see-through.
         * What is black looks like a hole through which a place beyond the world is seen.
         */
        FLAT,
        /** Four vertices each; the same holes, but solid: they hide what is behind them. */
        HOLES
    }

    /** What light falls on a vertex of {@link Mode#BLOCKS} and {@link Mode#MODELS}. */
    enum Light {
        /** That of the place where the entity is. */
        AROUND,
        /** As bright as by day, wherever it is. */
        FULL,
        /** The same on an entity that was just hit, which gives it a tinge of red. */
        STRUCK
    }

    /** Takes the vertices. */
    interface Vertices {
        /** A vertex of a quad. */
        void quad(float x, float y, float z, int red, int green, int blue, int alpha);

        /** A vertex of a line that runs in the direction ({@code dx}, {@code dy}, {@code dz}). */
        void line(float x, float y, float z, float dx, float dy, float dz, int red, int green, int blue);

        /**
         * A vertex of a quad with a texture. The corners run against the clock for whoever looks at its front.
         *
         * @param u     the place in the texture, see {@link BlockTextures}
         * @param nx    the direction in which the front looks, one block long
         * @param color red, green and blue; white shows the texture as it is
         */
        void block(float x, float y, float z, float u, float v, float nx, float ny, float nz, int color, Light light);
    }

    Mode mode();

    /** Emits the shape around (0, 0, 0). */
    void draw(Vertices vertices);
}
