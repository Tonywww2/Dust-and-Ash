package com.tonywww.dustandash.content.reactor.beam;

import net.minecraft.core.Direction;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

/** A block that keeps the neutrons of a {@link NeutronBeam} together. */
public interface NeutronMirror {
    /** Where neutrons fly on that enter in {@code direction}, or {@code null} if there is no opening on that side. */
    @Nullable
    Direction lead(BlockState state, Direction direction);
}
