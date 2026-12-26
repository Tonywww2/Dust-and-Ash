package com.tonywww.dustandash.dev.gametest;

import com.tonywww.dustandash.content.boss.BossEntities;
import com.tonywww.dustandash.content.boss.BossEntity;
import com.tonywww.dustandash.content.equipment.EquipmentConfig;
import com.tonywww.dustandash.content.equipment.EquipmentDamageTypes;
import com.tonywww.dustandash.content.equipment.EquipmentEntities;
import com.tonywww.dustandash.content.equipment.EquipmentItems;
import com.tonywww.dustandash.content.equipment.curio.OutsideEntity;
import com.tonywww.dustandash.content.reactor.ReactorItems;
import com.tonywww.dustandash.platform.OutsideWord;
import com.tonywww.dustandash.platform.dev.GameTestContext;
import com.tonywww.dustandash.platform.dev.PlatformGameTests;
import com.tonywww.dustandash.platform.entity.PlatformEntities;
import com.tonywww.dustandash.platform.item.PlatformItems;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.AABB;

import java.util.List;
import java.util.Map;
import java.util.function.Supplier;
import java.util.stream.Stream;

/** Weapons, tools, armor and curios. */
final class EquipmentTests {
    private EquipmentTests() {
    }

    static void register() {
        PlatformGameTests.register("equipment/next_hit", 20, EquipmentTests::nextHit);
        PlatformGameTests.register("equipment/enchantments", 20, EquipmentTests::enchantments);
        PlatformGameTests.register("equipment/curio_attributes", 20, EquipmentTests::curioAttributes);
        PlatformGameTests.register("equipment/nano_machine", 20, EquipmentTests::nanoMachine);
        PlatformGameTests.register("equipment/outside_rift", 20, EquipmentTests::outsideRift);
        PlatformGameTests.register("equipment/outside_rifts_together", 20, EquipmentTests::outsideRiftsTogether);
        PlatformGameTests.register("equipment/outside_rift_immune", 20, EquipmentTests::outsideRiftImmune);
        PlatformGameTests.register("equipment/outside_word", 20, EquipmentTests::outsideWord);
    }

    /** Many weapons hit several times at once, which the game normally prevents. */
    private static void nextHit(GameTestContext context) {
        LivingEntity target = context.target();
        DamageSource source = context.level().damageSources().generic();
        context.check(!PlatformEntities.recentlyHurt(target), "Hurt before the first hit");
        target.hurt(source, 2F);
        float afterFirst = target.getHealth();
        context.check(afterFirst < target.getMaxHealth(), "The first hit did nothing");
        context.check(PlatformEntities.recentlyHurt(target), "Not hurt after the first hit");
        target.hurt(source, 2F);
        context.checkEqual(afterFirst, target.getHealth(), "Health after a second hit at once");
        PlatformEntities.allowNextHit(target);
        target.hurt(source, 2F);
        context.check(target.getHealth() < afterFirst, "The next hit did nothing although it was allowed");
    }

    private static void enchantments(GameTestContext context) {
        takes(context, "sharpness", EquipmentItems.ASH_STEEL_SWORD, EquipmentItems.TITANIUM_ALLOY_SWORD, EquipmentItems.WHITE_LIGHTNING,
            EquipmentItems.LORD_OF_BLOOD);
        takes(context, "efficiency", EquipmentItems.FLINT_PICKAXE, EquipmentItems.ASH_STEEL_PICKAXE, EquipmentItems.TITANIUM_ALLOY_PICKAXE,
            EquipmentItems.ASH_STEEL_AXE, EquipmentItems.ASH_STEEL_SHOVEL, EquipmentItems.ASH_STEEL_HOE);
        takes(context, "protection", EquipmentItems.ASH_STEEL_HELMET, EquipmentItems.ASH_STEEL_CHESTPLATE, EquipmentItems.ASH_STEEL_LEGGING,
            EquipmentItems.ASH_STEEL_BOOTS);
        takes(context, "unbreaking", EquipmentItems.ASH_STEEL_SWORD, EquipmentItems.ASH_STEEL_PICKAXE, EquipmentItems.ASH_STEEL_HELMET);
    }

    @SafeVarargs
    private static void takes(GameTestContext context, String enchantment, Supplier<Item>... items) {
        for (Supplier<Item> item : items) {
            context.check(context.takesEnchantment(new ItemStack(item.get()), enchantment), item.get() + " does not take " + enchantment);
        }
    }

    /** A Nano Machine makes tools unbreakable, but neither itself nor what a reactor uses up. */
    private static void nanoMachine(GameTestContext context) {
        context.check(nanoMachineChanges(context, () -> Items.IRON_PICKAXE), "The pickaxe still wears");
        for (Supplier<Item> item : List.of(EquipmentItems.NANO_MACHINE, ReactorItems.U235_FUEL, ReactorItems.U235_FUEL_METAL,
                ReactorItems.U235_FUEL_LIFE, ReactorItems.U235_FUEL_ORDER, ReactorItems.U235_FUEL_FIRE, ReactorItems.U235_FUEL_EARTH,
                ReactorItems.BASIC_COOLING, ReactorItems.COOLING_TIER_1, ReactorItems.COOLING_TIER_2, ReactorItems.COOLING_TIER_3)) {
            context.check(!nanoMachineChanges(context, item), item.get() + " was changed");
        }
    }

    /** Uses a Nano Machine with {@code item} in the other hand. It is used up only if it changes something. */
    private static boolean nanoMachineChanges(GameTestContext context, Supplier<Item> item) {
        ServerPlayer player = context.fakePlayer();
        ItemStack nanoMachine = new ItemStack(EquipmentItems.NANO_MACHINE.get());
        ItemStack target = new ItemStack(item.get());
        player.setItemInHand(InteractionHand.MAIN_HAND, nanoMachine);
        player.setItemInHand(InteractionHand.OFF_HAND, target);
        nanoMachine.use(context.level(), player, InteractionHand.MAIN_HAND);
        boolean changed = !PlatformItems.sameStack(new ItemStack(item.get()), target);
        context.checkEqual(changed, nanoMachine.isEmpty(), "Nano Machine used up by " + item.get());
        player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        player.setItemInHand(InteractionHand.OFF_HAND, ItemStack.EMPTY);
        return changed;
    }

    /** The outside opens around whoever its wearer has hurt enough, holds up everyone in it but the wearer, and strikes them. */
    private static void outsideRift(GameTestContext context) {
        ServerPlayer wearer = context.opponentAt(context.center().offset(1, 0, 0));
        try {
            context.wear(wearer, new ItemStack(EquipmentItems.OUTSIDE_RIFT.get()), "charm");
            LivingEntity target = context.target();
            LivingEntity other = context.target();
            other.setPos(target.position().add(-2, 0, 1));
            target.getAttribute(Attributes.ARMOR).setBaseValue(20);
            double speed = target.getAttributeValue(Attributes.MOVEMENT_SPEED);
            float health = target.getMaxHealth();

            hurt(target, context.level().damageSources().generic(), health / 2);
            target.setHealth(health);
            hurt(target, bypassing(context, wearer), health * 0.1F);
            context.check(outside(context) == null, "It is open although they did not do enough");
            hurt(target, bypassing(context, wearer), health * 0.1F);
            OutsideEntity outside = outside(context);
            context.check(outside != null, "It is not open");
            hurt(target, bypassing(context, wearer), health * 0.2F);
            context.checkEqual(1, all(context).size(), "How often it is open around one target");

            OutsideEntity before = outside;
            outside = context.reload(before, new OutsideEntity(EquipmentEntities.OUTSIDE.get(), context.level()));
            before.discard();
            context.level().addFreshEntity(outside);
            outside.tick();
            target.setHealth(health);
            hurt(other, context.level().damageSources().generic(), 4F);
            for (int tick = 0; tick < 10; tick++) {
                outside.tick();
            }
            context.checkEqual(Math.round(speed * 800), Math.round(target.getAttributeValue(Attributes.MOVEMENT_SPEED) * 1000), "Speed of the target");
            context.check(wearer.getAttribute(Attributes.MOVEMENT_SPEED).getModifiers().isEmpty(), "The wearer is slower");
            for (int tick = 0; tick < 100; tick++) {
                outside.tick();
            }
            OutsideEntity.settle(context.level());
            float expected = (health * 0.2F + 4F) * 0.25F;
            context.checkEqual(Math.round(expected * 100), Math.round((health - target.getHealth()) * 100), "Damage of a strike");
            context.checkEqual(1000F, wearer.getHealth(), "Health of the wearer");
            float left = other.getHealth();
            for (int tick = 0; tick < 100; tick++) {
                outside.tick();
            }
            OutsideEntity.settle(context.level());
            context.checkEqual(left, other.getHealth(), "Health after a time without any damage");

            // It goes along, and stays.
            target.setPos(target.position().add(3, 0, 0));
            outside.tick();
            context.check(outside.holds(target) && outside.holds(other), "It is not where the target was and is");
            target.setHealth(0);
            outside.tick();
            context.checkEqual(Math.round(speed * 1000), Math.round(other.getAttributeValue(Attributes.MOVEMENT_SPEED) * 1000), "Speed when it is closed");
            for (int tick = 0; tick < OutsideEntity.CLOSES; tick++) {
                outside.tick();
            }
            context.check(outside.isRemoved(), "It never goes away");
        } finally {
            all(context).forEach(Entity::discard);
            context.removePlayer(wearer);
        }
    }

    /** Where several are open, each strikes with what it has seen, but all of them at once hurt only once. */
    private static void outsideRiftsTogether(GameTestContext context) {
        ServerPlayer wearer = context.opponentAt(context.center().offset(1, 0, 0));
        try {
            context.wear(wearer, new ItemStack(EquipmentItems.OUTSIDE_RIFT.get()), "charm");
            LivingEntity target = context.target();
            LivingEntity other = context.target();
            other.setPos(target.position().add(-1, 0, 1));
            float health = target.getMaxHealth();
            hurt(target, bypassing(context, wearer), health * 0.2F);
            hurt(other, bypassing(context, wearer), health * 0.2F);
            context.checkEqual(2, all(context).size(), "How many are open");
            target.setHealth(health);
            hurt(target, context.level().damageSources().magic(), 4F);
            float left = target.getHealth();
            // The first has also seen how the second was opened.
            float seen = health * 0.2F + 4F + 4F;
            for (int tick = 0; tick < 100; tick++) {
                all(context).forEach(Entity::tick);
            }
            context.checkEqual(left, target.getHealth(), "Health before the end of the tick");
            OutsideEntity.settle(context.level());
            context.checkEqual(Math.round(seen * 25), Math.round((left - target.getHealth()) * 100), "Damage of two strikes at once");
        } finally {
            all(context).forEach(Entity::discard);
            context.removePlayer(wearer);
        }
    }

    /** For what is immune the outside does not exist: it opens around others, and strikes only them. */
    private static void outsideRiftImmune(GameTestContext context) {
        ServerPlayer wearer = context.opponentAt(context.center().offset(1, 0, 0));
        LivingEntity boss = context.add(new BossEntity(BossEntities.AVATAR_OF_AZATHOTH.get(), context.level()));
        try {
            context.wear(wearer, new ItemStack(EquipmentItems.OUTSIDE_RIFT.get()), "charm");
            float enough = boss.getMaxHealth() * 0.8F;
            // At first nothing hurts it.
            for (int tick = 0; tick < 1000 && boss.getHealth() > enough; tick++) {
                boss.tick();
                hurt(boss, bypassing(context, wearer), boss.getMaxHealth() * 0.1F);
            }
            context.check(boss.getHealth() <= enough, "The boss was not hurt");
            context.check(outside(context) == null, "It is open around the boss");

            LivingEntity target = context.target();
            boss.setPos(target.position());
            hurt(target, bypassing(context, wearer), target.getMaxHealth() * 0.2F);
            hurt(target, context.level().damageSources().magic(), 2F);
            hurt(boss, context.level().damageSources().magic(), 5F);
            OutsideEntity outside = outside(context);
            context.check(outside != null && outside.holds(boss), "The boss is not in it");
            float health = target.getHealth();
            float left = boss.getHealth();
            for (int tick = 0; tick < 100; tick++) {
                outside.tick();
            }
            OutsideEntity.settle(context.level());
            context.checkEqual(50, Math.round((health - target.getHealth()) * 100), "Damage of a strike");
            context.checkEqual(left, boss.getHealth(), "Health of the boss");
            context.check(boss.getAttribute(Attributes.MOVEMENT_SPEED).getModifiers().isEmpty(), "The boss is slower");
        } finally {
            boss.discard();
            all(context).forEach(Entity::discard);
            context.removePlayer(wearer);
        }
    }

    /** Whatever names the outside does it with its own word, and the same letters are not that word anywhere else. */
    private static void outsideWord(GameTestContext context) {
        LivingEntity target = context.target();
        LivingEntity owner = context.target();
        OutsideEntity outside = new OutsideEntity(EquipmentEntities.OUTSIDE.get(), context.level());
        Map<String, Component> texts = Map.of(
            "The item", new ItemStack(EquipmentItems.OUTSIDE_RIFT.get()).getHoverName(),
            "The outside", outside.getName(),
            "A death", EquipmentDamageTypes.outside(context.level(), outside, null).getLocalizedDeathMessage(target),
            "A death by someone", EquipmentDamageTypes.outside(context.level(), outside, owner).getLocalizedDeathMessage(target));
        texts.forEach((name, text) -> {
            context.check(OutsideWord.isIn(text), name + " does not have the word: " + text.getString());
            context.check(!OutsideWord.isIn(Component.literal(text.getString())), name + " is the word as plain text, too");
        });
    }

    private static DamageSource bypassing(GameTestContext context, ServerPlayer wearer) {
        return context.level().damageSources().indirectMagic(wearer, wearer);
    }

    private static void hurt(LivingEntity target, DamageSource source, float amount) {
        PlatformEntities.allowNextHit(target);
        PlatformEntities.hurt(target, source, amount);
    }

    private static List<OutsideEntity> all(GameTestContext context) {
        return context.level().getEntitiesOfClass(OutsideEntity.class, new AABB(context.center()).inflate(PlatformGameTests.AREA_SIZE));
    }

    private static OutsideEntity outside(GameTestContext context) {
        return all(context).stream().findFirst().orElse(null);
    }

    private static void curioAttributes(GameTestContext context) {
        checkModifiers(context, EquipmentItems.LIGHT_FORGED_HALO, EquipmentConfig.CURIOS.lightHaloAttackDamageBonus,
            EquipmentConfig.CURIOS.lightHaloAttackSpeedBonus);
        checkModifiers(context, EquipmentItems.DARK_FORGED_HALO, EquipmentConfig.CURIOS.darkHaloMaxHealthBonus,
            EquipmentConfig.CURIOS.darkHaloArmorBonus);
    }

    @SafeVarargs
    private static void checkModifiers(GameTestContext context, Supplier<Item> halo, Supplier<Double>... amounts) {
        List<Double> expected = Stream.of(amounts).map(Supplier::get).sorted().toList();
        context.checkEqual(expected, context.curioModifiers(new ItemStack(halo.get()), "back"), halo.get() + ", attribute changes");
    }
}
