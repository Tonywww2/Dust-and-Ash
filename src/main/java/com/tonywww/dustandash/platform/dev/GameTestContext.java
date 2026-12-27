package com.tonywww.dustandash.platform.dev;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.authlib.GameProfile;
import com.tonywww.dustandash.platform.PlatformIdentifier;
import com.tonywww.dustandash.platform.equipment.PlatformCurio;
import com.tonywww.dustandash.platform.equipment.PlatformGeoSword;
import io.netty.buffer.Unpooled;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.Connection;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.network.protocol.game.ServerboundContainerButtonClickPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import org.jetbrains.annotations.Nullable;
import top.theillusivec4.curios.api.CuriosApi;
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
import java.util.UUID;
//? if forge {
import net.minecraftforge.common.util.FakePlayerFactory;
import net.minecraftforge.registries.ForgeRegistries;
//?} else {
/*import net.minecraft.core.registries.Registries;
import net.minecraft.server.network.CommonListenerCookie;
import net.neoforged.neoforge.common.util.FakePlayerFactory;
*///?}
//? if <26.1 {
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.PacketSendListener;
//?} else {
/*import io.netty.channel.ChannelFutureListener;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.core.Direction;
import net.minecraft.network.protocol.game.ServerboundPlayerLoadedPacket;
import net.minecraft.resources.ResourceKey;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.level.storage.TagValueInput;
import net.minecraft.world.level.storage.TagValueOutput;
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

    /** A player without a client who is in the world at {@code pos}, so that everything there sees them. Has to be removed. */
    public ServerPlayer playerAt(BlockPos pos) {
        ServerPlayer player = FakePlayerFactory.get(level(), new GameProfile(UUID.randomUUID(), "tester"));
        player.setPos(pos.getX() + 0.5D, pos.getY(), pos.getZ() + 0.5D);
        level().addNewPlayer(player);
        check(level().players().contains(player), "The player is not in the world");
        return player;
    }

    public void removePlayer(ServerPlayer player) {
        level().removePlayerImmediately(player, Entity.RemovalReason.DISCARDED);
    }

    /** The same, but they can be hurt and moved as if there was a client, and stand a lot. Has to be removed with {@link #removePlayer}, too. */
    public ServerPlayer opponentAt(BlockPos pos) {
        GameProfile profile = new GameProfile(UUID.randomUUID(), "opponent");
        //? if forge {
        ServerPlayer player = new ServerPlayer(level().getServer(), level(), profile);
        new Deaf(player);
        //?} else {
        /*CommonListenerCookie cookie = CommonListenerCookie.createInitial(profile, false);
        ServerPlayer player = new ServerPlayer(level().getServer(), level(), profile, cookie.clientInformation());
        new Deaf(player, cookie);
        *///?}
        player.setGameMode(GameType.SURVIVAL);
        player.setPos(pos.getX() + 0.5D, pos.getY(), pos.getZ() + 0.5D);
        level().addNewPlayer(player);
        // Nobody is hurt right after they joined.
        //? if <26.1 {
        for (int tick = 0; tick < 60; tick++) {
            player.tick();
        }
        //?} else {
        /*player.connection.handleAcceptPlayerLoad(new ServerboundPlayerLoadedPacket());
        *///?}
        player.getAttribute(Attributes.MAX_HEALTH).setBaseValue(1000D);
        player.setHealth(1000F);
        return player;
    }

    /** The connection of a player to whom nothing is sent. */
    private static final class Deaf extends ServerGamePacketListenerImpl {
        //? if forge {
        private Deaf(ServerPlayer player) {
            super(player.getServer(), new Connection(PacketFlow.SERVERBOUND), player);
        }
        //?} else {
        /*private Deaf(ServerPlayer player, CommonListenerCookie cookie) {
            super(player.level().getServer(), new Connection(PacketFlow.SERVERBOUND), player, cookie);
        }
        *///?}

        //? if >=26.1 {
        /*@Override
        public void send(Packet<?> packet, @Nullable ChannelFutureListener listener) {
        }
        *///?} else {
        @Override
        public void send(Packet<?> packet, @Nullable PacketSendListener listener) {
        }
        //?}
    }

    /** Puts a new entity into the middle of the area. */
    public <E extends Entity> E add(E entity) {
        entity.setPos(center().getX() + 0.5D, center().getY(), center().getZ() + 0.5D);
        check(level().addFreshEntity(entity), "Not added: " + entity);
        return entity;
    }

    /** Gives {@code restored} all that is left of {@code entity} after the world was saved. */
    public <E extends Entity> E reload(E entity, E restored) {
        //? if <26.1 {
        restored.load(entity.saveWithoutId(new CompoundTag()));
        //?} else {
        /*TagValueOutput saved = TagValueOutput.createWithContext(ProblemReporter.DISCARDING, level().registryAccess());
        entity.saveWithoutId(saved);
        restored.load(TagValueInput.create(ProblemReporter.DISCARDING, level().registryAccess(), saved.buildResult()));
        *///?}
        return restored;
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

    /** Gives {@code seen} what the players who see {@code blockEntity} are sent when it changes. */
    public <E extends BlockEntity> E send(BlockEntity blockEntity, E seen) {
        seen.setLevel(level());
        ClientboundBlockEntityDataPacket packet = (ClientboundBlockEntityDataPacket) blockEntity.getUpdatePacket();
        check(packet != null, "Nothing is sent of " + blockEntity);
        //? if forge {
        seen.onDataPacket(null, packet);
        //?}
        //? if neoforge && <26.1 {
        /*seen.onDataPacket(null, packet, level().registryAccess());
        *///?}
        //? if >=26.1 {
        /*seen.onDataPacket(null, TagValueInput.create(ProblemReporter.DISCARDING, level().registryAccess(), packet.getTag()));
        *///?}
        return seen;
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

    /** A creature of one of vanilla's types that does not move by itself. */
    public LivingEntity creature(String type, BlockPos pos) {
        //? if >=26.1 {
        /*Entity entity = BuiltInRegistries.ENTITY_TYPE.getValue(PlatformIdentifier.id("minecraft", type)).create(level(), EntitySpawnReason.COMMAND);
        *///?} else {
        Entity entity = BuiltInRegistries.ENTITY_TYPE.get(PlatformIdentifier.id("minecraft", type)).create(level());
        //?}
        ((Mob) entity).setNoAi(true);
        entity.setPos(pos.getX() + 0.5D, pos.getY(), pos.getZ() + 0.5D);
        check(level().addFreshEntity(entity), "Not added: " + entity);
        return (Mob) entity;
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
        String file = "animations/item/" + model + ".animation.json";
        //?} else {
        /*String file = "geckolib/animations/item/" + model + ".animation.json";
        *///?}
        return asset(file).getAsJsonObject("animations").keySet();
    }

    /** A JSON file of the mod's assets, which the game itself reads only on the client. */
    public JsonObject asset(String file) {
        try (InputStream stream = GameTestContext.class.getResourceAsStream("/assets/dustandash/" + file)) {
            check(stream != null, "No file " + file);
            return JsonParser.parseReader(new InputStreamReader(stream, StandardCharsets.UTF_8)).getAsJsonObject();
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

    /** Puts {@code curio} on someone. */
    public void wear(LivingEntity wearer, ItemStack curio, String slot) {
        CuriosApi.getCuriosInventory(wearer).ifPresent(worn -> {
            // Curios may give the slots to players only when they log in.
            if (worn.getStacksHandler(slot).isEmpty()) {
                worn.reset();
            }
            worn.setEquippedCurio(slot, 0, curio);
        });
        check(PlatformCurio.isWearing(wearer, curio.getItem()), "Not worn: " + curio);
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

    /** What a comparator beside the block at {@code pos} reads. */
    public int comparatorSignal(BlockPos pos) {
        BlockState state = level().getBlockState(pos);
        check(state.hasAnalogOutputSignal(), "No comparator reads " + state);
        //? if <26.1 {
        return state.getAnalogOutputSignal(level(), pos);
        //?} else {
        /*return state.getAnalogOutputSignal(level(), pos, Direction.NORTH);
        *///?}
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
