package com.tonywww.dustandash.content.illumiarm;

import com.tonywww.dustandash.content.illumiarm.flower.LampFlower;
import com.tonywww.dustandash.content.illumiarm.flower.LampFlowerEntity;
import com.tonywww.dustandash.platform.PlatformRegistry;
import com.tonywww.dustandash.platform.item.PlatformBlocks;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntityType;

import java.util.function.Supplier;

/** Where petals come from. */
public final class IllumiarmBlocks {
    /** Its item is the seed. Wheat would not do as a model: the colour of wheat on maps depends on its age. */
    public static final Supplier<Block> LAMP_FLOWER = PlatformRegistry.block("lamp_flower", LampFlower::new, () -> PlatformBlocks.copy(Blocks.SUGAR_CANE));
    public static final Supplier<BlockEntityType<LampFlowerEntity>> LAMP_FLOWER_ENTITY = PlatformRegistry.blockEntity("lamp_flower", LampFlowerEntity::new, LAMP_FLOWER);

    private IllumiarmBlocks() {
    }

    static void bootstrap() {
    }
}
