package com.tonywww.dustandash.content.reactor.ray;

import com.tonywww.dustandash.content.reactor.ReactorConfig;
import com.tonywww.dustandash.content.reactor.ReactorItems;
import com.tonywww.dustandash.content.reactor.ReactorSounds;
import com.tonywww.dustandash.content.reactor.chamber.NeutronStore;
import com.tonywww.dustandash.platform.item.PlatformItem;
import com.tonywww.dustandash.platform.item.UseStyle;
import com.tonywww.dustandash.platform.player.PlatformPlayers;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.SlotAccess;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ClickAction;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;

/**
 * Shoots neutrons from a bombardment chamber as long as the use key is held. They decay in the gun as they do anywhere else. Plugins go
 * in and out with a right click in the inventory, with the plugin on the gun or the gun on the plugin.
 */
public class NeutronRayGun extends PlatformItem implements NeutronStore {
    public static final double RANGE = 32;
    /** Ticks between two strikes. */
    public static final int INTERVAL = 10;
    private static final int LONGEST_USE = 72_000;

    public NeutronRayGun(Properties properties) {
        super(properties);
    }

    @Override
    public int neutrons(ItemStack stack, long now) {
        return GunData.neutrons(stack, now);
    }

    @Override
    public int neutronCapacity(ItemStack stack) {
        return ReactorConfig.RAYS.gunCapacity();
    }

    @Override
    public void setNeutrons(ItemStack stack, int neutrons, long now) {
        GunData.setNeutrons(stack, Math.min(neutrons, neutronCapacity(stack)), now);
    }

    public static List<GunPlugin.Kind> plugins(ItemStack stack) {
        return GunData.plugins(stack);
    }

    /** How many neutrons a strike takes. */
    public static int cost(ItemStack stack) {
        double share = plugins(stack).contains(GunPlugin.Kind.COLLIMATOR) ? ReactorConfig.RAYS.gunSaving() : 1;
        return (int) Math.ceil(RayPower.NEUTRONS * share);
    }

    /** Whether somebody is shooting with it right now. */
    static boolean isShooting(LivingEntity user) {
        return user.isAlive() && user.isUsingItem() && user.getUseItem().getItem() instanceof NeutronRayGun;
    }

    @Override
    public void onUse(Level level, Player player, InteractionHand hand) {
        if (player.isUsingItem() || PlatformPlayers.isOnCooldown(player, this)) {
            return;
        }
        ItemStack stack = player.getItemInHand(hand);
        boolean shoots = canShoot(player, stack);
        if (shoots) {
            player.startUsingItem(hand);
        }
        if (level instanceof ServerLevel serverLevel) {
            if (shoots) {
                play(level, player, ReactorSounds.RAY_START);
                NeutronRayEntity.show(serverLevel, player, seeks(stack));
            } else {
                play(level, player, ReactorSounds.RAY_GUN_EMPTY);
                PlatformPlayers.startCooldown(player, this, INTERVAL);
            }
        }
    }

    /** What lies in the other hand is not used as well. */
    @Override
    public boolean endsClick() {
        return true;
    }

    @Override
    public UseStyle useStyle() {
        return UseStyle.AIM;
    }

    private static boolean canShoot(LivingEntity user, ItemStack stack) {
        return user instanceof Player player && player.getAbilities().instabuild || GunData.neutrons(stack, user.level().getGameTime()) >= cost(stack);
    }

    private static boolean seeks(ItemStack stack) {
        return plugins(stack).contains(GunPlugin.Kind.STEERING_CRYSTAL);
    }

    @Override
    public void onUseTick(Level level, LivingEntity user, ItemStack stack, int ticksLeft) {
        if (level instanceof ServerLevel serverLevel && (useTicks(stack) - ticksLeft) % INTERVAL == INTERVAL / 2) {
            if (canShoot(user, stack)) {
                shoot(serverLevel, user, stack);
            } else {
                user.stopUsingItem();
                stop(level, user);
            }
        }
        super.onUseTick(level, user, stack, ticksLeft);
    }

    @Override
    public void onReleaseUsing(ItemStack stack, Level level, LivingEntity user, int ticksLeft) {
        if (!level.isClientSide()) {
            stop(level, user);
        }
    }

    /** Nobody shoots faster by letting go of the key. */
    private void stop(Level level, LivingEntity user) {
        play(level, user, ReactorSounds.RAY_STOP);
        if (user instanceof Player player) {
            PlatformPlayers.startCooldown(player, this, INTERVAL);
        }
    }

    /** One strike. */
    public static void shoot(ServerLevel level, LivingEntity user, ItemStack stack) {
        long now = level.getGameTime();
        if (!(user instanceof Player player && player.getAbilities().instabuild)) {
            GunData.setNeutrons(stack, GunData.neutrons(stack, now) - cost(stack), now);
        }
        List<GunPlugin.Kind> plugins = plugins(stack);
        double activation = plugins.contains(GunPlugin.Kind.FILTER) ? 0
            : plugins.contains(GunPlugin.Kind.AMPLIFIER) ? ReactorConfig.RAYS.gunActivation() : 1;
        RayStrike.strike(level, way(user, user.getEyePosition(), user.getLookAngle(), seeks(stack)), RayPower.ofGun(activation), user);
        play(level, user, ReactorSounds.RAY_HUM);
    }

    /** Where a ray from {@code from} runs. The eyes aim, so it starts there. */
    static List<Vec3> way(Entity user, Vec3 from, Vec3 direction, boolean seeking) {
        return seeking ? NeutronRay.seeking(user.level(), from, direction, RANGE, user) : NeutronRay.straight(user.level(), from, direction, RANGE);
    }

    private static void play(Level level, Entity user, Supplier<SoundEvent> sound) {
        level.playSound(null, user.getX(), user.getEyeY(), user.getZ(), sound.get(), SoundSource.PLAYERS, 1F, 1F);
    }

    /** The key is held for as long as somebody likes. */
    @Override
    public int useTicks(ItemStack stack) {
        return LONGEST_USE;
    }

    /** The gun stays up in the hand when only its data changes. */
    @Override
    public boolean shouldCauseReequipAnimation(ItemStack oldStack, ItemStack newStack, boolean slotChanged) {
        return slotChanged || oldStack.getItem() != newStack.getItem();
    }

    /** The gun lies on the cursor: it takes the plugin out of the slot, or puts one into an empty slot. */
    @Override
    public boolean overrideStackedOnOther(ItemStack gun, Slot slot, ClickAction action, Player player) {
        if (action != ClickAction.SECONDARY) {
            return false;
        }
        ItemStack there = slot.getItem();
        if (there.isEmpty()) {
            List<GunPlugin.Kind> plugins = plugins(gun);
            if (plugins.isEmpty() || !slot.mayPlace(new ItemStack(ReactorItems.plugin(plugins.get(plugins.size() - 1))))) {
                return false;
            }
            slot.safeInsert(takeOut(gun, player));
            return true;
        }
        if (there.getItem() instanceof GunPlugin plugin) {
            if (accepts(gun, plugin.kind()) && !slot.safeTake(1, 1, player).isEmpty()) {
                putIn(gun, plugin.kind(), player);
            }
            return true;
        }
        return false;
    }

    /** The gun lies in a slot: it takes the plugin from the cursor, or gives one to an empty cursor. */
    @Override
    public boolean overrideOtherStackedOnMe(ItemStack gun, ItemStack carried, Slot slot, ClickAction action, Player player, SlotAccess cursor) {
        if (action != ClickAction.SECONDARY || !slot.allowModification(player)) {
            return false;
        }
        if (carried.isEmpty()) {
            return !plugins(gun).isEmpty() && cursor.set(takeOut(gun, player));
        }
        if (carried.getItem() instanceof GunPlugin plugin) {
            if (accepts(gun, plugin.kind())) {
                carried.shrink(1);
                putIn(gun, plugin.kind(), player);
            }
            return true;
        }
        return false;
    }

    /** Whether there is room for a plugin and none that gets in its way. */
    public static boolean accepts(ItemStack gun, GunPlugin.Kind kind) {
        List<GunPlugin.Kind> plugins = plugins(gun);
        return plugins.size() < ReactorConfig.RAYS.gunPlugins() && plugins.stream().allMatch(kind::goesWith);
    }

    private static void putIn(ItemStack gun, GunPlugin.Kind kind, Player player) {
        List<GunPlugin.Kind> plugins = new ArrayList<>(plugins(gun));
        plugins.add(kind);
        GunData.setPlugins(gun, plugins, player.level().getGameTime());
        player.playSound(ReactorSounds.RAY_GUN_PLUGIN.get(), 0.8F, 1.1F);
    }

    private static ItemStack takeOut(ItemStack gun, Player player) {
        List<GunPlugin.Kind> plugins = new ArrayList<>(plugins(gun));
        GunPlugin.Kind last = plugins.remove(plugins.size() - 1);
        GunData.setPlugins(gun, plugins, player.level().getGameTime());
        player.playSound(ReactorSounds.RAY_GUN_PLUGIN.get(), 0.8F, 0.9F);
        return new ItemStack(ReactorItems.plugin(last));
    }

    @Override
    public void appendTooltip(ItemStack stack, @Nullable Level level, List<Component> lines) {
        List<GunPlugin.Kind> plugins = plugins(stack);
        lines.add(Component.translatable("tooltip.dustandash.neutron_ray_gun.plugins", plugins.size(), ReactorConfig.RAYS.gunPlugins()).withStyle(ChatFormatting.GRAY));
        for (GunPlugin.Kind plugin : plugins) {
            lines.add(Component.literal(" · ").withStyle(ChatFormatting.DARK_GRAY).append(new ItemStack(ReactorItems.plugin(plugin)).getHoverName()));
        }
    }
}
