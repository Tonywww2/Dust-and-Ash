package com.tonywww.dustandash.platform.dev;

import com.google.gson.JsonParser;
import com.tonywww.dustandash.platform.PlatformIdentifier;
import com.tonywww.dustandash.platform.equipment.PlatformGeoSword;
import io.netty.buffer.Unpooled;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.protocol.game.ServerboundContainerButtonClickPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.chunk.LevelChunk;
import top.theillusivec4.curios.api.SlotContext;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
//? if forge {
import net.minecraftforge.common.util.FakePlayerFactory;
import net.minecraftforge.registries.ForgeRegistries;

import java.util.UUID;
//?} else {
/*import net.minecraft.core.registries.Registries;
import net.neoforged.neoforge.common.util.FakePlayerFactory;
*///?}
//? if <26.1 {
import top.theillusivec4.curios.api.CuriosApi;
//?} else {
/*import net.minecraft.resources.ResourceKey;
import top.theillusivec4.curios.api.type.capability.ICurioItem;
*///?}
//? if >=26.4 {
/*import net.minecraft.world.entity.EntityTypes;
*///?} else {
import net.minecraft.world.entity.EntityType;
//?}

/** What a {@link PlatformGameTests test} sees of the game: its area, the clock and the outcome. */
public final class GameTestContext {
    private final GameTestHelper helper;
    private boolean waiting;

    GameTestContext(GameTestHelper helper) {
        this.helper = helper;
    }

    public ServerLevel level() {
        return helper.getLevel();
    }

    /** A place in the test's area; (0, 0, 0) is its lowest corner. */
    public BlockPos pos(int x, int y, int z) {
        return helper.absolutePos(new BlockPos(x, y, z));
    }

    /** The middle of the area. */
    public BlockPos center() {
        int middle = PlatformGameTests.AREA_SIZE / 2;
        return pos(middle, middle, middle);
    }

    /** Runs {@code body} after some ticks; the test goes on until then and passes if {@code body} returns. */
    public void later(int ticks, Runnable body) {
        waiting = true;
        helper.runAfterDelay(ticks, () -> {
            waiting = false;
            body.run();
            finishUnlessWaiting();
        });
    }

    void finishUnlessWaiting() {
        if (!waiting) {
            helper.succeed();
        }
    }

    /** Fails the test unless {@code condition} holds. */
    public void check(boolean condition, String message) {
        if (!condition) {
            helper.fail(message);
        }
    }

    public void checkEqual(Object expected, Object actual, String what) {
        check(Objects.equals(expected, actual), what + ": " + actual + " instead of " + expected);
    }

    /** A player without a client, who stands nowhere in particular. */
    public ServerPlayer fakePlayer() {
        return FakePlayerFactory.getMinecraft(level());
    }

    /** What the world has after it was saved and loaded again. */
    public BlockEntity reload(BlockEntity blockEntity) {
        //? if forge {
        BlockEntity restored = BlockEntity.loadStatic(blockEntity.getBlockPos(), blockEntity.getBlockState(), blockEntity.saveWithFullMetadata());
        //?} else {
        /*BlockEntity restored = BlockEntity.loadStatic(blockEntity.getBlockPos(), blockEntity.getBlockState(),
            blockEntity.saveWithFullMetadata(level().registryAccess()), level().registryAccess());
        *///?}
        check(restored != null, "Not loaded: " + blockEntity);
        restored.setLevel(level());
        return restored;
    }

    /** Whether the world saves the chunk at {@code pos} because of what {@code change} does. */
    public boolean isSavedAfter(BlockPos pos, Runnable change) {
        LevelChunk chunk = level().getChunkAt(pos);
        //? if <26.1 {
        chunk.setUnsaved(false);
        //?} else {
        /*chunk.tryMarkSaved();
        *///?}
        change.run();
        return chunk.isUnsaved();
    }

    /**
     * Lays the items that each of the mod's crafting recipes shows into a crafting table.
     *
     * @return for every recipe id what is wrong with the recipe, or an empty text
     */
    public Map<String, String> tryCraftingRecipes() {
        return CraftingCheck.run(level());
    }

    /** What a crafting table makes of {@code items}, one in each place; empty if no recipe takes them. */
    public ItemStack craft(List<ItemStack> items) {
        return CraftingCheck.craft(items, level());
    }

    /** A living target without AI in the middle of the area. */
    public LivingEntity target() {
        int middle = PlatformGameTests.AREA_SIZE / 2;
        //? if >=26.4 {
        /*return helper.spawnWithNoFreeWill(EntityTypes.HUSK, new BlockPos(middle, middle, middle));
        *///?} else {
        return helper.spawnWithNoFreeWill(EntityType.HUSK, new BlockPos(middle, middle, middle));
        //?}
    }

    /** Whether {@code stack} takes vanilla's enchantment {@code name} on an anvil. */
    public boolean takesEnchantment(ItemStack stack, String name) {
        //? if forge {
        return ForgeRegistries.ENCHANTMENTS.getValue(PlatformIdentifier.id("minecraft", name)).canEnchant(stack);
        //?}
        //? if neoforge && <26.1 {
        /*return level().registryAccess().registryOrThrow(Registries.ENCHANTMENT).get(PlatformIdentifier.id("minecraft", name)).canEnchant(stack);
        *///?}
        //? if >=26.1 {
        /*return level().registryAccess().lookupOrThrow(Registries.ENCHANTMENT)
            .getOrThrow(ResourceKey.create(Registries.ENCHANTMENT, PlatformIdentifier.id("minecraft", name))).value().canEnchant(stack);
        *///?}
    }

    /** The names of the animations in the file of a GeckoLib weapon, where this version looks for it. */
    public Set<String> animations(String model) {
        //? if <26.1 {
        String file = "/assets/dustandash/animations/item/" + model + ".animation.json";
        //?} else {
        /*String file = "/assets/dustandash/geckolib/animations/item/" + model + ".animation.json";
        *///?}
        try (InputStream stream = GameTestContext.class.getResourceAsStream(file)) {
            check(stream != null, "No file " + file);
            return JsonParser.parseReader(new InputStreamReader(stream, StandardCharsets.UTF_8)).getAsJsonObject().getAsJsonObject("animations").keySet();
        } catch (IOException exception) {
            throw new UncheckedIOException(exception);
        }
    }

    /** Whether two stacks of {@code sword} play their animations independently of each other. */
    public boolean animatesApart(PlatformGeoSword sword) {
        var one = sword.getAnimatableInstanceCache().getManagerForId(1).getAnimationControllers();
        var other = sword.getAnimatableInstanceCache().getManagerForId(2).getAnimationControllers();
        return !one.isEmpty() && one.keySet().equals(other.keySet()) && one.keySet().stream().noneMatch(name -> one.get(name) == other.get(name));
    }

    /** The amounts by which {@code curio} changes the attributes of its wearer in {@code slot}, sorted, as Curios learns them. */
    public List<Double> curioModifiers(ItemStack curio, String slot) {
        SlotContext context = new SlotContext(slot, fakePlayer(), 0, false, true);
        List<Double> amounts = new ArrayList<>();
        //? if forge {
        CuriosApi.getAttributeModifiers(context, UUID.randomUUID(), curio).values().forEach(modifier -> amounts.add(modifier.getAmount()));
        //?}
        //? if neoforge && <26.1 {
        /*CuriosApi.getAttributeModifiers(context, PlatformIdentifier.id("test"), curio).values().forEach(modifier -> amounts.add(modifier.amount()));
        *///?}
        //? if >=26.1 {
        /*ICurioItem.forEachModifier(curio, context, (attribute, modifier) -> amounts.add(modifier.amount()));
        *///?}
        Collections.sort(amounts);
        return amounts;
    }

    /** The number of a menu's button as the server receives it. */
    public int sendButton(int menuId, int button) {
        FriendlyByteBuf buffer = new FriendlyByteBuf(Unpooled.buffer());
        try {
            //? if forge {
            new ServerboundContainerButtonClickPacket(menuId, button).write(buffer);
            int received = new ServerboundContainerButtonClickPacket(buffer).getButtonId();
            //?} else {
            /*ServerboundContainerButtonClickPacket.STREAM_CODEC.encode(buffer, new ServerboundContainerButtonClickPacket(menuId, button));
            int received = ServerboundContainerButtonClickPacket.STREAM_CODEC.decode(buffer).buttonId();
            *///?}
            check(!buffer.isReadable(), "The button packet was not read completely");
            return received;
        } finally {
            buffer.release();
        }
    }
}
