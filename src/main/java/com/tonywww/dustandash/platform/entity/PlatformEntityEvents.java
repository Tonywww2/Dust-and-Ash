package com.tonywww.dustandash.platform.entity;

import net.minecraft.world.entity.LivingEntity;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import java.util.function.Predicate;
import java.util.function.ToDoubleFunction;
//? if forge {
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import net.minecraftforge.event.entity.living.LivingDamageEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.living.LivingHealEvent;
import net.minecraftforge.eventbus.api.EventPriority;
//?} else {
/*import net.neoforged.bus.api.EventPriority;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.living.LivingHealEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
*///?}

/** Damage and death of living entities, without loader event types. Register handlers while the mod is constructed. */
public final class PlatformEntityEvents {
    private static final List<Consumer<DamageEvent>> ATTACK = new ArrayList<>();
    private static final List<Consumer<DamageEvent>> DAMAGE = new ArrayList<>();
    private static final List<Predicate<LivingEntity>> DEATH = new ArrayList<>();
    private static final List<ToDoubleFunction<LivingEntity>> HEAL = new ArrayList<>();

    private PlatformEntityEvents() {
    }

    /** Before armor and effects reduce the damage; a handler may cancel it. */
    public static void onAttack(Consumer<DamageEvent> handler) {
        ATTACK.add(handler);
    }

    /** After armor and effects have reduced the damage; a handler may change the amount. */
    public static void onDamage(Consumer<DamageEvent> handler) {
        DAMAGE.add(handler);
    }

    /** An entity is about to die; a handler that returns {@code true} keeps it alive. Runs before other mods' handlers. */
    public static void onDeath(Predicate<LivingEntity> rescues) {
        DEATH.add(rescues);
    }

    /** An entity gets health back; {@code share} says how much of it arrives, from 0 to 1. */
    public static void onHeal(ToDoubleFunction<LivingEntity> share) {
        HEAL.add(share);
    }

    /** Called once by the loader entrypoint. */
    public static void bind() {
        //? if forge {
        MinecraftForge.EVENT_BUS.addListener((LivingAttackEvent event) -> run(ATTACK, new DamageEvent(
            event.getEntity(), event.getSource(), event::getAmount, ignored -> {}, event::setCanceled)));
        MinecraftForge.EVENT_BUS.addListener((LivingDamageEvent event) -> run(DAMAGE, new DamageEvent(
            event.getEntity(), event.getSource(), event::getAmount, amount -> event.setAmount((float) amount), ignored -> {})));
        MinecraftForge.EVENT_BUS.addListener(EventPriority.HIGHEST, PlatformEntityEvents::death);
        MinecraftForge.EVENT_BUS.addListener(PlatformEntityEvents::heal);
        //?} else {
        /*NeoForge.EVENT_BUS.addListener((LivingIncomingDamageEvent event) -> run(ATTACK, new DamageEvent(
            event.getEntity(), event.getSource(), event::getAmount, ignored -> {}, event::setCanceled)));
        NeoForge.EVENT_BUS.addListener((LivingDamageEvent.Pre event) -> run(DAMAGE, new DamageEvent(
            event.getEntity(), event.getSource(), event::getNewDamage, amount -> event.setNewDamage((float) amount), ignored -> {})));
        NeoForge.EVENT_BUS.addListener(EventPriority.HIGHEST, PlatformEntityEvents::death);
        NeoForge.EVENT_BUS.addListener(PlatformEntityEvents::heal);
        *///?}
    }

    private static void run(List<Consumer<DamageEvent>> handlers, DamageEvent event) {
        handlers.forEach(handler -> handler.accept(event));
    }

    private static void heal(LivingHealEvent event) {
        double share = 1;
        for (ToDoubleFunction<LivingEntity> handler : HEAL) {
            share *= handler.applyAsDouble(event.getEntity());
        }
        if (share < 1) {
            event.setAmount((float) (event.getAmount() * share));
        }
    }

    private static void death(LivingDeathEvent event) {
        for (Predicate<LivingEntity> rescues : DEATH) {
            if (rescues.test(event.getEntity())) {
                event.setCanceled(true);
                return;
            }
        }
    }
}
