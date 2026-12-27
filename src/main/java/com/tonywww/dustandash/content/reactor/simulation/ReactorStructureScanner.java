package com.tonywww.dustandash.content.reactor.simulation;

import com.tonywww.dustandash.content.material.ModTags;
import com.tonywww.dustandash.content.reactor.FissionReactorInterfaceEntity;
import com.tonywww.dustandash.content.reactor.ReactorBlocks;
import com.tonywww.dustandash.content.reactor.beam.NeutronPort;
import com.tonywww.dustandash.content.reactor.rules.ReactorCore;
import com.tonywww.dustandash.content.reactor.rules.ReactorCore.Cell;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public final class ReactorStructureScanner {
    private static final Direction[] HORIZONTAL_SCAN_ORDER = {
            Direction.NORTH, Direction.EAST, Direction.SOUTH, Direction.WEST
    };

    private ReactorStructureScanner() {
    }

    public static Optional<ReactorStructureSnapshot> scan(Level level, BlockPos controllerPos,
                                                           int maxRadius, int maxHeight) {
        return diagnose(level, controllerPos, maxRadius, maxHeight).structureOptional();
    }

    public static ReactorStructureDiagnostic diagnose(Level level, BlockPos controllerPos,
                                                       int maxRadius, int maxHeight) {
        Block casing = ReactorBlocks.FISSION_REACTOR_CASING.get();
        int radius = findRadius(level, controllerPos, casing, maxRadius);
        if (radius == 0) {
            return ReactorStructureDiagnostic.invalid(ReactorStructureIssue.RADIUS_ANCHOR_MISSING);
        }

        int height = findHeight(level, controllerPos, casing, radius, maxHeight);
        if (height == 0) {
            return ReactorStructureDiagnostic.invalid(ReactorStructureIssue.HEIGHT_ANCHOR_MISSING);
        }

        BlockPos invalidCasing = findInvalidCasing(level, controllerPos, casing, radius, height);
        if (invalidCasing != null) {
            return ReactorStructureDiagnostic.invalid(ReactorStructureIssue.INVALID_CASING, invalidCasing);
        }

        BlockPos invalidWall = findInvalidWall(level, controllerPos, radius, height);
        if (invalidWall != null) {
            return ReactorStructureDiagnostic.invalid(ReactorStructureIssue.INVALID_WALL, invalidWall);
        }

        return ReactorStructureDiagnostic.formed(new ReactorStructureSnapshot(
                radius,
                height,
                findInterface(level, controllerPos, radius, height),
                findPorts(level, controllerPos, radius, height)
        ));
    }

    /** What stands inside the shell. */
    public static ReactorCore scanCore(Level level, BlockPos controllerPos, ReactorStructureSnapshot structure) {
        ReactorCore core = new ReactorCore(structure.coreWidth(), structure.coreHeight());
        for (int y = 0; y < core.height(); y++) {
            for (int z = 0; z < core.width(); z++) {
                for (int x = 0; x < core.width(); x++) {
                    core.set(x, y, z, cell(level.getBlockState(structure.corePos(controllerPos, x, y, z))));
                }
            }
        }
        return core;
    }

    private static Cell cell(BlockState state) {
        if (state.is(ReactorBlocks.FISSION_REACTOR_FUEL_CELL.get())) {
            return Cell.FUEL;
        }
        if (state.is(ReactorBlocks.FISSION_REACTOR_COOLING_CELL.get())) {
            return Cell.COOLING;
        }
        return state.isAir() ? Cell.AIR : Cell.OTHER;
    }

    private static int findRadius(Level level, BlockPos controllerPos, Block casing, int maxRadius) {
        BlockPos.MutableBlockPos cursor = controllerPos.below().mutable();
        for (int radius = 1; radius <= maxRadius; radius++) {
            cursor.move(Direction.NORTH);
            if (level.getBlockState(cursor).is(casing)) {
                return radius;
            }
        }
        return 0;
    }

    private static int findHeight(Level level, BlockPos controllerPos, Block casing, int radius, int maxHeight) {
        int minimumHeight = radius * 2 + 1;
        for (int height = minimumHeight; height <= maxHeight; height++) {
            BlockPos candidate = controllerPos.north(radius).below(height);
            if (level.getBlockState(candidate).is(casing)) {
                return height;
            }
        }
        return 0;
    }

    @Nullable
    private static BlockPos findInvalidCasing(Level level, BlockPos controllerPos, Block casing,
                                              int radius, int height) {
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        for (int depth = 1; depth <= height; depth++) {
            for (int xOffset = -radius; xOffset <= radius; xOffset++) {
                for (int zOffset = -radius; zOffset <= radius; zOffset++) {
                    if (boundaryAxisCount(xOffset, depth, zOffset, radius, height) < 2) {
                        continue;
                    }
                    pos.setWithOffset(controllerPos, xOffset, -depth, zOffset);
                    if (!level.getBlockState(pos).is(casing)) {
                        return pos.immutable();
                    }
                }
            }
        }
        return null;
    }

    @Nullable
    private static BlockPos findInvalidWall(Level level, BlockPos controllerPos, int radius, int height) {
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        for (int depth = 1; depth <= height; depth++) {
            for (int xOffset = -radius; xOffset <= radius; xOffset++) {
                for (int zOffset = -radius; zOffset <= radius; zOffset++) {
                    if (boundaryAxisCount(xOffset, depth, zOffset, radius, height) != 1) {
                        continue;
                    }
                    pos.setWithOffset(controllerPos, xOffset, -depth, zOffset);
                    if (!isWall(level, pos)) {
                        return pos.immutable();
                    }
                }
            }
        }
        return null;
    }

    /** The ports in the walls, the top and the bottom that let neutrons out. One that faces another way is just a piece of wall. */
    private static List<BlockPos> findPorts(Level level, BlockPos controllerPos, int radius, int height) {
        List<BlockPos> ports = new ArrayList<>();
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        for (int depth = 1; depth <= height; depth++) {
            for (int xOffset = -radius; xOffset <= radius; xOffset++) {
                for (int zOffset = -radius; zOffset <= radius; zOffset++) {
                    if (boundaryAxisCount(xOffset, depth, zOffset, radius, height) != 1) {
                        continue;
                    }
                    BlockState state = level.getBlockState(pos.setWithOffset(controllerPos, xOffset, -depth, zOffset));
                    if (state.getBlock() instanceof NeutronPort && state.getValue(NeutronPort.FACING) == outward(xOffset, depth, zOffset, radius)) {
                        ports.add(pos.immutable());
                    }
                }
            }
        }
        return List.copyOf(ports);
    }

    /** The direction away from the core on a face of the shell. */
    private static Direction outward(int xOffset, int depth, int zOffset, int radius) {
        if (Math.abs(xOffset) == radius) {
            return xOffset > 0 ? Direction.EAST : Direction.WEST;
        }
        if (Math.abs(zOffset) == radius) {
            return zOffset > 0 ? Direction.SOUTH : Direction.NORTH;
        }
        return depth == 1 ? Direction.UP : Direction.DOWN;
    }

    private static int boundaryAxisCount(int xOffset, int depth, int zOffset, int radius, int height) {
        int count = Math.abs(xOffset) == radius ? 1 : 0;
        count += depth == 1 || depth == height ? 1 : 0;
        count += Math.abs(zOffset) == radius ? 1 : 0;
        return count;
    }

    private static boolean isWall(Level level, BlockPos pos) {
        return level.getBlockState(pos).is(ModTags.Blocks.FISSION_REACTOR_WALL);
    }

    private static BlockPos findInterface(Level level, BlockPos controllerPos, int radius, int height) {
        BlockPos center = getInterfaceCenter(controllerPos, height);
        for (Direction direction : HORIZONTAL_SCAN_ORDER) {
            BlockPos candidate = center.relative(direction, radius + 1);
            if (level.getBlockEntity(candidate) instanceof FissionReactorInterfaceEntity) {
                return candidate;
            }
        }
        return null;
    }

    public static BlockPos getSuggestedInterfacePos(BlockPos controllerPos, int radius, int height) {
        return getInterfaceCenter(controllerPos, height).north(radius + 1);
    }

    private static BlockPos getInterfaceCenter(BlockPos controllerPos, int height) {
        return controllerPos.below((height / 2) + 1);
    }
}
