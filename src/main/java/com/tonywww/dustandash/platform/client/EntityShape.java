package com.tonywww.dustandash.platform.client;

import net.minecraft.world.entity.Entity;

import java.util.List;

/** Makes the shape an entity has in a frame. The shape is drawn later, so it has to hold what it needs of the entity. */
@FunctionalInterface
public interface EntityShape<E extends Entity> {
    WorldShape at(E entity, float partialTick);

    /** The same for an entity that takes several, of different kinds. What is see-through comes last. */
    @FunctionalInterface
    interface Several<E extends Entity> {
        List<WorldShape> at(E entity, float partialTick);
    }
}
