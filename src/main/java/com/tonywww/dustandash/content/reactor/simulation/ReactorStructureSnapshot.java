package com.tonywww.dustandash.content.reactor.simulation;

import net.minecraft.core.BlockPos;

import javax.annotation.Nullable;

import java.util.List;

/**
 * The shell of a reactor.
 *
 * @param radius how many blocks the walls are away from the middle
 * @param height with the top and the bottom
 * @param ports  the neutron ports that face away from the core
 */
public record ReactorStructureSnapshot(int radius, int height, @Nullable BlockPos interfacePos, List<BlockPos> ports) {
    public int coreWidth() {
        return radius * 2 - 1;
    }

    public int coreHeight() {
        return height - 2;
    }

    /** Where in the world a place of the core is; y counts from the bottom. */
    public BlockPos corePos(BlockPos controllerPos, int x, int y, int z) {
        return controllerPos.offset(x - radius + 1, y - height + 1, z - radius + 1);
    }
}
