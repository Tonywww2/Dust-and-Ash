package com.tonywww.dustandash.platform.client;

/** Coloured geometry in the world, made in code instead of a model. */
public interface WorldShape {
    /** How the vertices are put together. */
    enum Mode {
        /** Four vertices each; bright and see-through, like lightning. */
        GLOWING_QUADS,
        /** Two vertices each. */
        LINES
    }

    /** Takes the vertices. */
    interface Vertices {
        /** A vertex of a quad. */
        void quad(float x, float y, float z, int red, int green, int blue, int alpha);

        /** A vertex of a line that runs in the direction ({@code dx}, {@code dy}, {@code dz}). */
        void line(float x, float y, float z, float dx, float dy, float dz, int red, int green, int blue);
    }

    Mode mode();

    /** Emits the shape around (0, 0, 0). */
    void draw(Vertices vertices);
}
