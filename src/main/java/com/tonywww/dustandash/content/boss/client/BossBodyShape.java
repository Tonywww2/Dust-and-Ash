package com.tonywww.dustandash.content.boss.client;

import com.tonywww.dustandash.content.boss.BossEntity;
import com.tonywww.dustandash.content.boss.client.BossClient.Frame;
import com.tonywww.dustandash.content.boss.rules.BossDecay;
import com.tonywww.dustandash.content.boss.rules.BossForms.Block;
import com.tonywww.dustandash.content.boss.rules.BossForms.Cell;
import com.tonywww.dustandash.content.boss.rules.BossForms.Look;
import com.tonywww.dustandash.content.boss.rules.BossForms.Turn;
import com.tonywww.dustandash.content.boss.rules.BossMoves;
import com.tonywww.dustandash.content.boss.rules.BossMoves.Beat;
import com.tonywww.dustandash.content.boss.rules.BossMoves.Move;
import com.tonywww.dustandash.content.boss.rules.BossMoves.Plan;
import com.tonywww.dustandash.platform.client.BlockTextures;
import com.tonywww.dustandash.platform.client.WorldShape;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;

/**
 * The blocks of the body. The joint is a hole with white edges, which get thicker on every beat and stay thick while it is open.
 * The outside eats its way through the other blocks, too, and all the more, the more it was hurt; only what someone has built stays whole.
 *
 * @param swell  from 0 to 1, how thick the edges of the joint are
 * @param lost   from 0 to 1, how much of its health it has lost, or less than 0 if nothing is wrong with it
 * @param mode   {@link Mode#HOLES} for the holes, {@link Mode#MODELS} for what someone has built, {@link Mode#BLOCKS} for all the rest
 */
record BossBodyShape(Frame frame, List<Block> blocks, Map<Look, BlockTextures.Area> textures, double swell, double lost, Mode mode) implements WorldShape {
    private static final double EDGE = 0.07;
    /** How far the middle of an edge stands out: the blocks around the joint are a little out of line and would cover it. */
    private static final double EDGE_OUT = 0.03;

    static BossBodyShape of(Frame frame) {
        Plan plan = frame.plan();
        double beat = frame.beat();
        Map<Look, BlockTextures.Area> textures = new EnumMap<>(Look.class);
        for (Look look : Look.values()) {
            textures.put(look, BlockTextures.of(block(look, frame.boss())));
        }
        double swell = Math.max(0, 1 - (beat - Math.floor(beat)) * 3);
        if (beat < plan.move().beats() && plan.move().beat((int) beat) == Beat.OPENING) {
            swell = Math.max(swell, 0.7);
        }
        // In the end nothing is wrong with it any more.
        double lost = plan.move() == Move.SCATTER ? -1 : 1 - frame.boss().getHealth() / frame.boss().getMaxHealth();
        return new BossBodyShape(frame, BossMoves.blocks(plan, beat, true), textures, swell, lost, Mode.BLOCKS);
    }

    BossBodyShape as(Mode mode) {
        return new BossBodyShape(frame, blocks, textures, swell, lost, mode);
    }

    static BlockTextures.Area texture(Block block, BossEntity boss) {
        return BlockTextures.of(block.look() == Look.OWN ? state(block.kind()) : block(block.look(), boss));
    }

    private static BlockState state(int kind) {
        return net.minecraft.world.level.block.Block.stateById(kind);
    }

    private static BlockState block(Look look, BossEntity boss) {
        return switch (look) {
            case STONE, VOID, JOINT, OWN -> Blocks.STONE.defaultBlockState();
            case COBBLESTONE -> Blocks.COBBLESTONE.defaultBlockState();
            case PLANKS -> Blocks.OAK_PLANKS.defaultBlockState();
            case BRICKS -> Blocks.BRICKS.defaultBlockState();
            case DIRT -> Blocks.DIRT.defaultBlockState();
            case LOG -> Blocks.OAK_LOG.defaultBlockState();
            case MOSS -> Blocks.MOSS_BLOCK.defaultBlockState();
            // Its texture is green by itself and has no holes, unlike those of trees.
            case LEAVES -> Blocks.AZALEA_LEAVES.defaultBlockState();
            case IRON -> Blocks.IRON_BLOCK.defaultBlockState();
            case CUT_STONE -> Blocks.POLISHED_ANDESITE.defaultBlockState();
            case ICE -> Blocks.PACKED_ICE.defaultBlockState();
            case PRISMARINE -> Blocks.PRISMARINE.defaultBlockState();
            case TERRACOTTA -> Blocks.TERRACOTTA.defaultBlockState();
            case MAGMA -> Blocks.MAGMA_BLOCK.defaultBlockState();
            case GROUND -> boss.ground();
        };
    }

    @Override
    public void draw(Vertices vertices) {
        Boxes boxes = frame.boxes(vertices);
        // It is as bright by night and in caves: whoever fights it has to see it.
        Light light = frame.boss().hurtTime > 0 || frame.boss().deathTime > 0 ? Light.STRUCK : Light.FULL;
        for (int i = 0; i < blocks.size(); i++) {
            Block block = blocks.get(i);
            boxes.box(block);
            if (block.look() == Look.VOID || block.look() == Look.JOINT || BossDecay.isGone(i, lost) && block.look() != Look.OWN) {
                if (mode == Mode.HOLES) {
                    boxes.hole();
                }
            } else {
                fill(boxes, block.look(), block.kind(), light);
                if (mode == Mode.HOLES && lost >= 0 && block.look() != Look.OWN) {
                    boxes.eaten(i, BossDecay.open(i, lost, frame.time()));
                }
            }
            if (block.look() == Look.JOINT && mode == Mode.BLOCKS) {
                boxes.beams(EDGE * (1 + swell) * block.sizeX(), EDGE_OUT * block.sizeX());
            }
        }
        if (frame.plan().move() == Move.PASS && mode == Mode.HOLES) {
            drawOmen(boxes);
        }
        if (frame.plan().move() == Move.NULLIFY && mode != Mode.HOLES) {
            drawWork(boxes, light);
        }
    }

    /** Draws the box at hand as a block, if this shape is for that kind. */
    private void fill(Boxes boxes, Look look, int kind, Light light) {
        if (look == Look.OWN && mode == Mode.MODELS) {
            boxes.model(BlockTextures.model(state(kind)), Boxes.WHITE, light);
        } else if (look != Look.OWN && mode == Mode.BLOCKS) {
            boxes.textured(textures.get(look), light);
        }
    }

    /** Before it passes through, small holes show where it will come out. */
    private void drawOmen(Boxes boxes) {
        double beat = frame.beat();
        int appears = Move.PASS.warningBeats();
        if (beat > 0.55 && beat < appears) {
            double size = 0.25 + 0.65 * (beat - 0.55) / (appears - 0.55) + 0.08 * swell;
            BossMoves.blocks(frame.plan(), appears, false).forEach(block -> boxes.cube(block.x(), block.y(), block.z(), block.turn(), size).hole());
        }
    }

    /** When everything is gone, what someone has built comes back block by block. */
    private void drawWork(Boxes boxes, Light light) {
        List<Cell> work = frame.plan().start().work();
        for (int i = 0; i < work.size(); i++) {
            Cell cell = work.get(i);
            double part = (double) i / work.size();
            double size = Boxes.eased(frame.beat() - 0.8 - part * 4, 0.7) * (1 - Boxes.eased(frame.beat() - 8.4 - part * 0.5, 0.5));
            if (size > 0.02) {
                boxes.cube(cell.u() + BossMoves.REFUGE.x(), cell.y(), cell.n() + BossMoves.REFUGE.z(), Turn.NONE, size * cell.size());
                fill(boxes, cell.look(), cell.kind(), light);
            }
        }
    }
}
