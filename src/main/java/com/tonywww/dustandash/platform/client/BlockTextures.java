package com.tonywww.dustandash.platform.client;

import com.tonywww.dustandash.platform.Platform;
import com.tonywww.dustandash.platform.client.Squares.Rectangle;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.texture.SpriteContents;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.BiFunction;
//? if >=26.1 {
/*import net.minecraft.client.color.block.BlockTintSource;
import net.minecraft.client.model.geom.builders.UVPair;
import net.minecraft.client.renderer.block.dispatch.BlockStateModelPart;
import net.minecraft.client.resources.model.geometry.BakedQuad;
*///?} else {
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.resources.model.BakedModel;
//?}

/** Where the textures of blocks are in the picture that {@link WorldShape.Mode#BLOCKS} is drawn with. Resource packs move them. */
public final class BlockTextures {
    private static final int WHITE = 0xFFFFFF;
    /** So long models are kept, in nanoseconds: resource packs and the colours of another biome are soon seen. */
    private static final long KEPT = 5_000_000_000L;
    private static final Map<BlockState, List<Face>> MODELS = new HashMap<>();
    /** From the finest to the roughest, see {@link #outline}. */
    private static final List<Map<BlockState, List<float[]>>> OUTLINES = List.of(new HashMap<>(), new HashMap<>(), new HashMap<>());
    /** Outlines are made of so many squares across each quad. */
    private static final int GRID = 16;
    /** By this part of a square they are larger all around, so that nothing of the block is to be seen beside them. */
    private static final float MORE = 0.15F;
    /** Shader packs let plants sway in the wind, by about so many squares. */
    private static final int SWAYS = 2;
    //? if >=26.4 {
    /*private static final double PLACES = 15;
    private static final boolean SODIUM = Platform.isModLoaded("sodium");
    *///?}
    private static long keptSince;

    private BlockTextures() {
    }

    /** From the upper left to the lower right corner of a texture. */
    public record Area(float left, float top, float right, float bottom) {
    }

    /**
     * A quad of the model of a block, for {@link WorldShape.Mode#MODELS}.
     *
     * @param places  x, y and z of its four corners, from 0 to 1
     * @param texture u and v of each of them
     * @param nx      the direction in which it looks, one block long
     * @param color   what the biome of the player makes of it; white for most
     */
    public record Face(float[] places, float[] texture, int nx, int ny, int nz, int color) {
    }

    private static void forget() {
        long now = System.nanoTime();
        if (now - keptSince > KEPT) {
            MODELS.clear();
            OUTLINES.forEach(Map::clear);
            keptSince = now;
        }
    }

    /** The whole model of a block. What a block draws in some other way than with a model is missing. */
    public static List<Face> model(BlockState state) {
        forget();
        return MODELS.computeIfAbsent(state, BlockTextures::faces);
    }

    /**
     * The model of a block as flat pieces, without what is see-through in its texture. Each has x, y and z of its four
     * corners, and then the direction from which it is seen: a plant has another piece for the other side, where its texture is the other way round.
     *
     * @param rough from 0 to 2: with a shader pack the outline is a little larger, so it consists of fewer pieces. The roughest has gaps at the sides
     */
    public static List<float[]> outline(BlockState state, int rough) {
        forget();
        return OUTLINES.get(rough).computeIfAbsent(state, key ->
            quads(key).stream().flatMap(quad -> pieces(sprite(quad), face(key, quad), rough).stream()).toList());
    }

    private static List<float[]> pieces(TextureAtlasSprite sprite, Face face, int rough) {
        float[] places = face.places();
        float[] texture = face.texture();
        boolean[] solid = new boolean[GRID * GRID];
        for (int i = 0; i < solid.length; i++) {
            float right = (i % GRID + 0.5F) / GRID;
            float down = (i / GRID + 0.5F) / GRID;
            float u = (between(texture, 2, 0, right, down) - sprite.getU0()) / (sprite.getU1() - sprite.getU0());
            float v = (between(texture, 2, 1, right, down) - sprite.getV0()) / (sprite.getV1() - sprite.getV0());
            SpriteContents picture = sprite.contents();
            solid[i] = !picture.isTransparent(0, pixel(u, picture.width()), pixel(v, picture.height()));
        }
        Vector3f looks = place(places, GRID, 0).sub(place(places, 0, 0)).cross(place(places, 0, GRID).sub(place(places, 0, 0))).normalize();
        if (ShaderPack.inUse()) {
            return swaying(places, solid, rough == 0 ? SWAYS : 2 * SWAYS, rough < 2, looks);
        }
        return Squares.joined(solid, GRID).stream().map(piece -> piece(looks, place(places, piece.west() - MORE, piece.north() - MORE),
            place(places, piece.west() - MORE, piece.south() + MORE), place(places, piece.east() + MORE, piece.south() + MORE),
            place(places, piece.east() + MORE, piece.north() - MORE))).toList();
    }

    /**
     * One half of a box in which all that is solid can sway. The other half is made of the quad for the other side.
     *
     * @param size  the box is made of squares that are so many times as large
     * @param sides whether it has any but the one in front
     */
    private static List<float[]> swaying(float[] places, boolean[] solid, int size, boolean sides, Vector3f looks) {
        int wide = (GRID + 2 * SWAYS) / size;
        boolean[] box = Squares.enlarged(solid, GRID, SWAYS, size);
        Vector3f before = new Vector3f(looks).mul((float) SWAYS / GRID);
        BiFunction<Integer, Integer, Vector3f> corner = (right, down) -> place(places, right * size - SWAYS, down * size - SWAYS);
        List<float[]> pieces = new ArrayList<>();
        for (Rectangle front : Squares.joined(box, wide)) {
            pieces.add(piece(looks, corner.apply(front.west(), front.north()).add(before), corner.apply(front.west(), front.south()).add(before),
                corner.apply(front.east(), front.south()).add(before), corner.apply(front.east(), front.north()).add(before)));
        }
        if (!sides) {
            return pieces;
        }
        for (Direction side : Direction.Plane.HORIZONTAL) {
            int right = side.getStepX();
            int down = side.getStepZ();
            Vector3f out = place(places, right, down).sub(place(places, 0, 0)).normalize();
            for (Rectangle edge : Squares.joined(Squares.edge(box, wide, right, down), wide)) {
                Vector3f from = corner.apply(right > 0 ? edge.east() : edge.west(), down > 0 ? edge.south() : edge.north());
                Vector3f to = corner.apply(right < 0 ? edge.west() : edge.east(), down < 0 ? edge.north() : edge.south());
                pieces.add(piece(out, from, to, new Vector3f(to).add(before), new Vector3f(from).add(before)));
            }
        }
        return pieces;
    }

    /** So many squares to the right and down from the first corner of a quad. */
    private static Vector3f place(float[] places, float right, float down) {
        return new Vector3f(between(places, 3, 0, right / GRID, down / GRID), between(places, 3, 1, right / GRID, down / GRID),
            between(places, 3, 2, right / GRID, down / GRID));
    }

    private static float[] piece(Vector3f looks, Vector3f... corners) {
        float[] made = new float[15];
        for (int i = 0; i < made.length; i++) {
            made[i] = (i < 12 ? corners[i / 3] : looks).get(i % 3);
        }
        return made;
    }

    private static int pixel(float part, int pixels) {
        return Math.max(0, Math.min(pixels - 1, (int) (part * pixels)));
    }

    /** One of {@code size} values at each corner of a quad: what it is so far on the way from the first to the second and to the fourth. */
    private static float between(float[] corners, int size, int which, float second, float fourth) {
        return Mth.lerp(fourth, Mth.lerp(second, corners[which], corners[size + which]), Mth.lerp(second, corners[3 * size + which], corners[2 * size + which]));
    }

    private static TextureAtlasSprite sprite(BakedQuad quad) {
        //? if >=26.1 {
        /*return quad.materialInfo().sprite();
        *///?} else {
        return quad.getSprite();
        //?}
    }

    /** By how much a plant stands beside the middle of its block. */
    public static Vec3 aside(BlockState state, BlockGetter level, BlockPos pos) {
        //? if >=26.4 {
        /*Vec3 aside = state.getOffset(pos);
        // The game itself draws blocks only at so many places.
        return SODIUM ? aside : new Vec3(Math.round(aside.x() * PLACES) / PLACES, Math.round(aside.y() * PLACES) / PLACES, Math.round(aside.z() * PLACES) / PLACES);
        *///?} else if >=26.1 {
        /*return state.getOffset(pos);
        *///?} else {
        return state.getOffset(level, pos);
        //?}
    }

    private static List<Face> faces(BlockState state) {
        return quads(state).stream().map(quad -> face(state, quad)).toList();
    }

    private static List<BakedQuad> quads(BlockState state) {
        List<BakedQuad> quads = new ArrayList<>();
        RandomSource random = RandomSource.create(0);
        //? if >=26.1 {
        /*List<BlockStateModelPart> parts = new ArrayList<>();
        Minecraft.getInstance().getModelManager().getBlockStateModelSet().get(state).collectParts(random, parts);
        for (BlockStateModelPart part : parts) {
            quads.addAll(part.getQuads(null));
            for (Direction side : Direction.values()) {
                quads.addAll(part.getQuads(side));
            }
        }
        *///?} else {
        BakedModel model = Minecraft.getInstance().getBlockRenderer().getBlockModelShaper().getBlockModel(state);
        quads.addAll(model.getQuads(state, null, random));
        for (Direction side : Direction.values()) {
            quads.addAll(model.getQuads(state, side, random));
        }
        //?}
        return quads;
    }

    private static Face face(BlockState state, BakedQuad quad) {
        float[] places = new float[12];
        float[] texture = new float[8];
        for (int corner = 0; corner < 4; corner++) {
            //? if >=26.1 {
            /*places[corner * 3] = quad.position(corner).x();
            places[corner * 3 + 1] = quad.position(corner).y();
            places[corner * 3 + 2] = quad.position(corner).z();
            texture[corner * 2] = UVPair.unpackU(quad.packedUV(corner));
            texture[corner * 2 + 1] = UVPair.unpackV(quad.packedUV(corner));
            *///?} else {
            int[] vertices = quad.getVertices();
            int first = corner * vertices.length / 4;
            for (int axis = 0; axis < 3; axis++) {
                places[corner * 3 + axis] = Float.intBitsToFloat(vertices[first + axis]);
            }
            texture[corner * 2] = Float.intBitsToFloat(vertices[first + 4]);
            texture[corner * 2 + 1] = Float.intBitsToFloat(vertices[first + 5]);
            //?}
        }
        //? if >=26.1 {
        /*Direction side = quad.direction();
        int tint = quad.materialInfo().tintIndex();
        *///?} else {
        Direction side = quad.getDirection();
        int tint = quad.getTintIndex();
        //?}
        return new Face(places, texture, side.getStepX(), side.getStepY(), side.getStepZ(), tint < 0 ? WHITE : color(state, tint));
    }

    private static int color(BlockState state, int tint) {
        Minecraft game = Minecraft.getInstance();
        ClientLevel level = game.level;
        BlockPos at = game.player == null ? BlockPos.ZERO : game.player.blockPosition();
        //? if >=26.1 {
        /*BlockTintSource source = game.getBlockColors().getTintSource(state, tint);
        return source == null ? WHITE : (level == null ? source.color(state) : source.colorInWorld(state, level, at)) & WHITE;
        *///?} else {
        return game.getBlockColors().getColor(state, level, level == null ? null : at, tint) & WHITE;
        //?}
    }

    /** The texture that the block shows when it breaks into pieces. */
    public static Area of(BlockState state) {
        //? if >=26.1 {
        /*TextureAtlasSprite sprite = Minecraft.getInstance().getModelManager().getBlockStateModelSet().getParticleMaterial(state).sprite();
        *///?} else {
        @SuppressWarnings("deprecation") // the other one asks for a place in the world, too
        TextureAtlasSprite sprite = Minecraft.getInstance().getBlockRenderer().getBlockModelShaper().getParticleIcon(state);
        //?}
        return new Area(sprite.getU0(), sprite.getV0(), sprite.getU1(), sprite.getV1());
    }
}
