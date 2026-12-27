package com.tonywww.dustandash.dev.gametest;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.tonywww.dustandash.api.IllumiarmApi;
import com.tonywww.dustandash.api.IllumiarmApi.Blow;
import com.tonywww.dustandash.api.IllumiarmApi.Build;
import com.tonywww.dustandash.api.IllumiarmApi.Installed;
import com.tonywww.dustandash.api.IllumiarmApi.Moment;
import com.tonywww.dustandash.api.IllumiarmApi.Wielder;
import com.tonywww.dustandash.content.illumiarm.IllumiarmBlocks;
import com.tonywww.dustandash.content.illumiarm.IllumiarmConfig;
import com.tonywww.dustandash.content.illumiarm.IllumiarmItem;
import com.tonywww.dustandash.content.illumiarm.IllumiarmItems;
import com.tonywww.dustandash.content.illumiarm.Loadout;
import com.tonywww.dustandash.content.illumiarm.combat.AssemblyPacket;
import com.tonywww.dustandash.content.illumiarm.combat.Combat;
import com.tonywww.dustandash.content.illumiarm.combat.InputPacket;
import com.tonywww.dustandash.content.illumiarm.combat.Marks;
import com.tonywww.dustandash.content.illumiarm.flower.LampFlower;
import com.tonywww.dustandash.content.illumiarm.flower.LampFlowerEntity;
import com.tonywww.dustandash.content.illumiarm.part.Core;
import com.tonywww.dustandash.content.illumiarm.part.Mark;
import com.tonywww.dustandash.content.illumiarm.part.Part;
import com.tonywww.dustandash.content.illumiarm.part.Parts;
import com.tonywww.dustandash.content.illumiarm.part.PartsPacket;
import com.tonywww.dustandash.content.illumiarm.part.Reaction;
import com.tonywww.dustandash.content.illumiarm.petal.LightMoteEntity;
import com.tonywww.dustandash.platform.dev.GameTestContext;
import com.tonywww.dustandash.platform.dev.PlatformGameTests;
import com.tonywww.dustandash.platform.dev.PlatformTestPlayers;
import com.tonywww.dustandash.platform.entity.PlatformEntities;
import com.tonywww.dustandash.platform.item.PlatformItems;
import com.tonywww.dustandash.platform.player.PlatformPlayers;
import io.netty.buffer.Unpooled;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Consumer;
import java.util.function.Supplier;

/** The Illumiarm in the world. Its numbers are tested without the game, by {@code IllumiarmRulesTest}. */
final class IllumiarmTests {
    private static final String METAL = "dustandash:metal";
    private static final String LIFE = "dustandash:life";
    private static final String ORDER = "dustandash:order";
    private static final String FIRE = "dustandash:fire";
    private static final String EARTH = "dustandash:earth";
    private static final List<String> EFFECTS = List.of("ring", "burst", "gather", "falling_light", "heal_field", "restore_light", "free_skill", "block_skills",
        "gain_bloom", "drop_light", "share_healing", "strengthen_mark", "spread_mark", "scorch", "sure_critical", "finish_burn", "absorption", "strike", "hold");
    private static final double EXACT = 0.02;
    private static final double MUCH_HEALTH = 1000;
    /** The reaction that somebody had last. */
    private static final Map<LivingEntity, String> REACTED = new HashMap<>();

    private IllumiarmTests() {
    }

    static void register() {
        IllumiarmApi.listen(new IllumiarmApi.Listener() {
            @Override
            public void reacted(Wielder wielder, LivingEntity target, String reaction) {
                REACTED.put(target, reaction);
            }
        });
        PlatformGameTests.register("illumiarm/files", 20, IllumiarmTests::files);
        PlatformGameTests.register("illumiarm/animations", 20, IllumiarmTests::animations);
        PlatformGameTests.register("illumiarm/enchantments", 20, IllumiarmTests::enchantments);
        PlatformGameTests.register("illumiarm/assembly", 20, fight(IllumiarmTests::assembly));
        PlatformGameTests.register("illumiarm/advancements", 20, IllumiarmTests::advancements);
        PlatformGameTests.register("illumiarm/lost_parts", 40, fight(IllumiarmTests::lostParts));
        PlatformGameTests.register("illumiarm/beam", 100, fight(IllumiarmTests::beam));
        PlatformGameTests.register("illumiarm/skill", 140, fight(IllumiarmTests::skill));
        PlatformGameTests.register("illumiarm/blade", 100, fight(IllumiarmTests::blade));
        PlatformGameTests.register("illumiarm/mirrors", 60, fight(IllumiarmTests::mirrors));
        PlatformGameTests.register("illumiarm/marks", 160, fight(IllumiarmTests::marks));
        PlatformGameTests.register("illumiarm/reactions", 60, fight(IllumiarmTests::reactions));
        PlatformGameTests.register("illumiarm/radiance", 160, fight(IllumiarmTests::radiance));
        PlatformGameTests.register("illumiarm/bloom", 100, fight(IllumiarmTests::bloom));
        PlatformGameTests.register("illumiarm/switch", 60, fight(IllumiarmTests::change));
        PlatformGameTests.register("illumiarm/petals", 100, fight(IllumiarmTests::petals));
        PlatformGameTests.register("illumiarm/effects", 100, fight(IllumiarmTests::effects));
        PlatformGameTests.register("illumiarm/flower", 60, IllumiarmTests::flower);
    }

    /**
     * A player in a small room of stone, which no beam leaves, who looks south along its middle. Time passes for the player while the
     * test waits, and they leave when it is over.
     */
    private static final class Fight {
        private final GameTestContext context;
        private final ServerPlayer player;
        private boolean goesOn;

        private Fight(GameTestContext context) {
            this.context = context;
            for (BlockPos pos : BlockPos.betweenClosed(context.pos(0, 2, 0), context.pos(8, 7, 8))) {
                BlockPos inside = pos.subtract(context.pos(0, 0, 0));
                boolean wall = inside.getY() == 2 || inside.getX() == 0 || inside.getX() == 8 || inside.getZ() == 0 || inside.getZ() == 8;
                context.level().setBlockAndUpdate(pos, (wall ? Blocks.STONE : Blocks.AIR).defaultBlockState());
            }
            player = PlatformTestPlayers.unseen(context.level(), context.pos(4, 3, 1));
            player.setYRot(0);
            player.setYHeadRot(0);
            player.setXRot(0);
        }

        private void run(Runnable body) {
            goesOn = false;
            boolean isFine = false;
            try {
                body.run();
                isFine = true;
            } finally {
                if (!isFine || !goesOn) {
                    Combat.leave(player);
                }
            }
        }

        private void after(int ticks, Runnable body) {
            goesOn = true;
            context.later(1, () -> run(() -> {
                Combat.tick(player);
                if (ticks > 1) {
                    after(ticks - 1, body);
                } else {
                    body.run();
                }
            }));
        }

        /** Puts an Illumiarm into the hand. */
        private Wielder arm(Supplier<Item> body, List<Supplier<Item>> forms, Supplier<Item> mirror, Supplier<Item> core, List<Supplier<Item>> petals) {
            ItemStack stack = new ItemStack(body.get());
            IllumiarmApi.setBuild(stack, new Build(forms.stream().map(this::installed).toList(), installed(mirror), installed(core),
                petals.stream().map(this::installed).toList(), 0));
            player.setItemInHand(InteractionHand.MAIN_HAND, stack);
            Combat.leave(player);
            return wielder();
        }

        private Installed installed(Supplier<Item> item) {
            if (item == null) {
                return null;
            }
            Part part = Parts.of(context.level()).of(item.get());
            context.check(part != null, item.get() + " is no part");
            return new Installed(part.id(), PlatformItems.id(item.get()));
        }

        private Wielder wielder() {
            Wielder wielder = IllumiarmApi.wielder(player);
            context.check(wielder != null, "The player holds no Illumiarm");
            return wielder;
        }

        /** Someone without armor who stands a lot, so many blocks away and to the left. */
        private LivingEntity target(double ahead, double left) {
            LivingEntity target = context.target();
            target.getAttribute(Attributes.MAX_HEALTH).setBaseValue(MUCH_HEALTH);
            target.setHealth((float) MUCH_HEALTH);
            target.getAttribute(Attributes.ARMOR).setBaseValue(0);
            target.getAttribute(Attributes.KNOCKBACK_RESISTANCE).setBaseValue(1);
            target.setPos(player.getX() + left, player.getY(), player.getZ() + ahead);
            return target;
        }

        private void input(InputPacket.Kind kind) {
            Combat.input(player, kind);
        }

        /** One attack, as soon as the time has come. */
        private void click() {
            input(InputPacket.Kind.ATTACK_DOWN);
            input(InputPacket.Kind.ATTACK_UP);
            Combat.tick(player);
        }

        private void checkNear(double expected, double actual, String what) {
            context.check(Math.abs(expected - actual) < EXACT, what + ": " + actual + " instead of " + expected);
        }

        /** Before the first hit there is a little light that comes by itself. */
        private void checkLight(double expected, Wielder wielder, String what) {
            context.check(wielder.light() >= expected - EXACT && wielder.light() < expected + 1, what + ": " + wielder.light() + " instead of " + expected);
        }

        /** Checks what {@code target} has lost since it was asked for last. */
        private void checkLost(double expected, LivingEntity target, String what) {
            checkNear(expected, MUCH_HEALTH - target.getHealth(), what);
            target.setHealth((float) MUCH_HEALTH);
        }
    }

    private static Consumer<GameTestContext> fight(Consumer<Fight> test) {
        return context -> {
            Fight fight = new Fight(context);
            fight.run(() -> test.accept(fight));
        };
    }

    /** All files of the mod can be read, every item is a part, and a player gets the same. */
    private static void files(GameTestContext context) {
        Parts parts = Parts.of(context.level());
        IllumiarmItems.BODIES.forEach(item -> context.check(parts.body(new ItemStack(item.get())) != null, item.get() + " is no body"));
        IllumiarmItems.PARTS.forEach(item -> context.check(parts.of(item.get()) != null, item.get() + " is no part"));
        Map<String, String> files = parts.files();
        Map<String, List<JsonElement>> texts = new HashMap<>();
        files.forEach((name, text) -> texts.put(name, List.of(JsonParser.parseString(text))));
        List<String> problems = new ArrayList<>();
        Parts.read(texts, problems::add);
        context.checkEqual(List.of(), problems, "What is wrong with the files, also with the options of triggers and effects");
        for (String kind : List.of("bodies 4", "forms 2", "mirrors 3", "cores 15", "marks 5", "reactions 10", "petals 6")) {
            String[] expected = kind.split(" ");
            context.checkEqual(Long.valueOf(expected[1]), files.keySet().stream().filter(name -> name.startsWith(expected[0] + "/dustandash:")).count(), expected[0]);
        }
        parts.reactions().forEach(reaction -> {
            context.check(parts.reaction(reaction.first(), reaction.second()) == reaction, "Nothing leads to " + reaction.id());
            context.check(parts.reaction(reaction.second(), reaction.first()) == null, "Both orders lead to " + reaction.id());
        });

        PartsPacket sent = new PartsPacket(files, IllumiarmConfig.Shared.now().write().toString());
        FriendlyByteBuf buffer = new FriendlyByteBuf(Unpooled.buffer());
        sent.write(buffer);
        context.checkEqual(sent, PartsPacket.read(buffer), "Message");
        context.check(!buffer.isReadable(), "The message was not read completely");
        context.checkEqual(IllumiarmConfig.Shared.now(), sent.options(), "Options");
        buffer.release();
        Parts.receive(files);
        context.checkEqual(files, Parts.received().files(), "Files that a player gets");
    }

    /** A name without an animation is ignored in silence. */
    private static void animations(GameTestContext context) {
        for (String model : List.of("illumiarm", "illumiarm_melee")) {
            Set<String> animations = context.animations(model);
            for (String action : List.of("idle", IllumiarmItem.ATTACK, IllumiarmItem.SKILL, IllumiarmItem.BLOOM, IllumiarmItem.SWITCH)) {
                context.check(animations.contains("animation." + model + "." + action), "No " + action + " of " + model);
            }
        }
    }

    /** Its damage comes from its parts, so that enchantments must not add to it. */
    private static void enchantments(GameTestContext context) {
        IllumiarmItems.BODIES.forEach(item -> {
            for (String name : List.of("sharpness", "smite", "bane_of_arthropods", "fire_aspect", "knockback", "sweeping", "power")) {
                String vanilla = name.equals("sweeping") && !hasEnchantment(context, name) ? "sweeping_edge" : name;
                context.check(!context.takesEnchantment(new ItemStack(item.get()), vanilla), item.get() + " takes " + vanilla);
            }
        });
    }

    private static boolean hasEnchantment(GameTestContext context, String name) {
        try {
            context.takesEnchantment(ItemStack.EMPTY, name);
            return true;
        } catch (RuntimeException unknown) {
            return false;
        }
    }

    /** Parts leave the inventory when they are put on, and come back when they are taken off or replaced. */
    private static void assembly(Fight fight) {
        GameTestContext context = fight.context;
        ServerPlayer player = fight.player;
        fight.arm(IllumiarmItems.TITANIUM_ILLUMIARM, List.of(), null, null, List.of());
        List<Supplier<Item>> items = List.of(IllumiarmItems.PIERCE_HEAD, IllumiarmItems.BLADE_HEAD, IllumiarmItems.STRAIGHT_MIRROR, IllumiarmItems.PRISM_MIRROR,
            IllumiarmItems.FIRE_CORE, IllumiarmItems.OVEREXPOSURE_PETAL, IllumiarmItems.SOLITUDE_PETAL, IllumiarmItems.RING_PETAL, IllumiarmItems.GLEAM_PETAL);
        for (int index = 0; index < items.size(); index++) {
            player.getInventory().setItem(9 + index, new ItemStack(items.get(index).get(), 2));
        }
        player.getInventory().setItem(9 + items.size(), new ItemStack(Blocks.STONE));

        putOn(fight, IllumiarmItems.PIERCE_HEAD, 1);
        putOn(fight, IllumiarmItems.PIERCE_HEAD, 1);
        putOn(fight, IllumiarmItems.BLADE_HEAD, 1);
        context.checkEqual(List.of("dustandash:pierce", "dustandash:blade"), fight.wielder().build().forms().stream().map(Installed::part).toList(), "Forms");
        putOn(fight, IllumiarmItems.STRAIGHT_MIRROR, 1);
        putOn(fight, IllumiarmItems.PRISM_MIRROR, 1);
        context.checkEqual(2, count(player, IllumiarmItems.STRAIGHT_MIRROR), "The mirror that was replaced");
        putOn(fight, IllumiarmItems.FIRE_CORE, 1);
        putOn(fight, IllumiarmItems.OVEREXPOSURE_PETAL, 1);
        putOn(fight, IllumiarmItems.SOLITUDE_PETAL, 1);
        putOn(fight, IllumiarmItems.RING_PETAL, 2);
        putOn(fight, IllumiarmItems.GLEAM_PETAL, 1);
        putOn(fight, IllumiarmItems.GLEAM_PETAL, 1);
        Build build = fight.wielder().build();
        new AssemblyPacket(null, 9 + items.size()).apply(player);
        new AssemblyPacket(null, 1000).apply(player);
        new AssemblyPacket(null, -1).apply(player);
        new AssemblyPacket(Part.Kind.PETAL, 7).apply(player);
        context.checkEqual(build, fight.wielder().build(), "After orders that make no sense");
        context.checkEqual(3, build.petals().size(), "Petals");
        context.checkEqual("dustandash:prism", build.mirror().part(), "Mirror");
        context.checkEqual("dustandash:fire", build.core().part(), "Core");

        new AssemblyPacket(Part.Kind.PETAL, 1).apply(player);
        context.checkEqual(List.of("dustandash:overexposure", "dustandash:gleam"), fight.wielder().build().petals().stream().map(Installed::part).toList(), "Petals that are left");
        fight.input(InputPacket.Kind.SWITCH);
        context.checkEqual(1, fight.wielder().build().form(), "Form after a change");
        for (Part.Kind kind : List.of(Part.Kind.PETAL, Part.Kind.PETAL, Part.Kind.FORM, Part.Kind.FORM, Part.Kind.MIRROR, Part.Kind.CORE)) {
            new AssemblyPacket(kind, 0).apply(player);
        }
        context.checkEqual(Build.EMPTY, fight.wielder().build(), "Everything was taken off");
        items.forEach(item -> context.checkEqual(2, count(player, item), "Number of " + item.get()));

        fight.arm(IllumiarmItems.ASH_STEEL_ILLUMIARM, List.of(IllumiarmItems.PIERCE_HEAD), null, null, List.of());
        putOn(fight, IllumiarmItems.BLADE_HEAD, 1);
        context.checkEqual(3, count(player, IllumiarmItems.PIERCE_HEAD), "With one place for a form the old one comes back");
    }

    /** The first part and the first reaction; only a real player gets them. */
    private static void advancements(GameTestContext context) {
        ServerPlayer player = context.opponentAt(context.pos(2, 4, 2));
        try {
            player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(IllumiarmItems.ASH_STEEL_ILLUMIARM.get()));
            player.getInventory().setItem(9, new ItemStack(IllumiarmItems.FIRE_CORE.get()));
            context.check(!PlatformPlayers.hasMet(player, "illumiarm_assembled", "assembled"), "An advancement for nothing");
            new AssemblyPacket(null, 9).apply(player);
            context.check(PlatformPlayers.hasMet(player, "illumiarm_assembled", "assembled"), "No advancement for a part");
            LivingEntity target = context.target();
            Wielder wielder = IllumiarmApi.wielder(player);
            Marks.put(wielder, target, Parts.of(context.level()).mark(METAL), 1);
            context.checkEqual(1, wielder.strike(Blow.ATTACK, Map.of(target, List.of(1D))), "Targets that were hit");
            context.check(PlatformPlayers.hasMet(player, "illumiarm_reaction", "reaction"), "No advancement for a reaction");
            target.discard();
        } finally {
            Combat.leave(player);
            context.removePlayer(player);
        }
    }

    /** Puts a part on; {@code left} of it should be in the inventory then. */
    private static void putOn(Fight fight, Supplier<Item> item, int left) {
        for (int slot = 9; slot < 36; slot++) {
            if (fight.player.getInventory().getItem(slot).getItem() == item.get()) {
                new AssemblyPacket(null, slot).apply(fight.player);
                break;
            }
        }
        fight.context.checkEqual(left, count(fight.player, item), "Left of " + item.get());
    }

    private static int count(ServerPlayer player, Supplier<Item> item) {
        int count = 0;
        for (int slot = 0; slot < player.getInventory().getContainerSize(); slot++) {
            ItemStack stack = player.getInventory().getItem(slot);
            count += stack.getItem() == item.get() ? stack.getCount() : 0;
        }
        return count;
    }

    /** Without their files parts do nothing, but stay where they are and can be taken off. */
    private static void lostParts(Fight fight) {
        GameTestContext context = fight.context;
        ItemStack stack = new ItemStack(IllumiarmItems.TITANIUM_ILLUMIARM.get());
        Installed lost = new Installed("gone:part", PlatformItems.id(IllumiarmItems.RING_PETAL.get()));
        Installed nothing = new Installed("gone:part", "gone:item");
        IllumiarmApi.setBuild(stack, new Build(List.of(lost, fight.installed(IllumiarmItems.PIERCE_HEAD)), lost, nothing, List.of(lost, nothing), 0));
        fight.player.setItemInHand(InteractionHand.MAIN_HAND, stack);
        LivingEntity target = fight.target(3, 0);
        fight.input(InputPacket.Kind.ATTACK_DOWN);
        Combat.pressSkill(fight.player);
        fight.input(InputPacket.Kind.BLOOM);
        fight.after(5, () -> {
            fight.checkLost(0, target, "Lost to a form without a file");
            context.checkEqual(2, fight.wielder().build().petals().size(), "Petals");
            fight.input(InputPacket.Kind.SWITCH);
            context.checkEqual(1, fight.wielder().build().form(), "The form that has a file");
            fight.after(2, () -> {
                fight.checkLost(5.5, target, "Lost to the other form");
                new AssemblyPacket(Part.Kind.PETAL, 0).apply(fight.player);
                context.checkEqual(1, count(fight.player, IllumiarmItems.RING_PETAL), "What the lost part was");
                new AssemblyPacket(Part.Kind.CORE, 0).apply(fight.player);
                context.check(fight.wielder().build().core() == null, "The core that is no item any more is still there");
            });
        });
    }

    /** Attacks go on while the key is held, bring back light and do not go through walls. */
    private static void beam(Fight fight) {
        Wielder wielder = fight.arm(IllumiarmItems.ASH_STEEL_ILLUMIARM, List.of(IllumiarmItems.PIERCE_HEAD), null, null, List.of());
        LivingEntity target = fight.target(3, 0);
        LivingEntity behind = fight.target(4.5, 0);
        fight.input(InputPacket.Kind.ATTACK_DOWN);
        fight.after(35, () -> {
            fight.checkLight(16, wielder, "Light after four hits");
            fight.context.checkEqual(4, wielder.combo(), "Combo");
            fight.checkLost(16, target, "Lost to four hits");
            fight.checkLost(0, behind, "Lost behind the target");
            fight.context.level().setBlockAndUpdate(fight.context.pos(4, 4, 2), Blocks.STONE.defaultBlockState());
            fight.after(20, () -> {
                fight.checkLost(0, target, "Lost behind a wall");
                fight.input(InputPacket.Kind.ATTACK_UP);
            });
        });
    }

    /** A skill takes light and a second; whoever lets go too early keeps the light. */
    private static void skill(Fight fight) {
        Wielder wielder = fight.arm(IllumiarmItems.ASH_STEEL_ILLUMIARM, List.of(IllumiarmItems.PIERCE_HEAD), null, null, List.of());
        LivingEntity target = fight.target(3, 0);
        fight.after(1, () -> {
            Combat.pressSkill(fight.player);
            fight.after(25, () -> {
                fight.checkLost(0, target, "Lost to a skill without light");
                fight.input(InputPacket.Kind.SKILL_UP);
                wielder.addLight(1000);
                Combat.pressSkill(fight.player);
                fight.after(10, () -> {
                    fight.input(InputPacket.Kind.SKILL_UP);
                    fight.after(15, () -> {
                        fight.checkLost(0, target, "Lost to a skill that was given up");
                        fight.checkNear(100, wielder.light(), "Light, of which there is not more than there is room for");
                        Combat.pressSkill(fight.player);
                        fight.after(22, () -> {
                            fight.checkLost(24, target, "Lost to a skill");
                            fight.checkNear(70, wielder.light(), "Light after a skill");
                            fight.checkNear(30, wielder.radiance(), "Radiance after a skill");
                        });
                    });
                });
            });
        });
    }

    /** Three blows, the last of which is the hardest, and a thrust. */
    private static void blade(Fight fight) {
        Wielder wielder = fight.arm(IllumiarmItems.ASH_STEEL_MELEE_ILLUMIARM, List.of(IllumiarmItems.BLADE_HEAD), null, null, List.of());
        LivingEntity target = fight.target(3, 0);
        LivingEntity aside = fight.target(2, 1.5);
        LivingEntity far = fight.target(4.5, 0);
        List<Double> blows = new ArrayList<>();
        fight.input(InputPacket.Kind.ATTACK_DOWN);
        watch(fight, target, 25, blows, () -> {
            fight.input(InputPacket.Kind.ATTACK_UP);
            fight.context.checkEqual(3, blows.size(), "Blows");
            fight.checkNear(4, blows.get(0), "First blow");
            fight.checkNear(4.4, blows.get(1), "Second blow");
            fight.checkNear(6.6, blows.get(2), "Third blow");
            fight.checkLight(18, wielder, "Light, half as much again as with the other body");
            fight.checkLost(15, target, "Lost to three blows");
            fight.checkLost(15, aside, "Lost to three blows from the side");
            fight.checkLost(0, far, "Lost out of reach");
            wielder.addLight(1000);
            Combat.pressSkill(fight.player);
            fight.after(2, () -> {
                fight.checkNear(45, wielder.light(), "Light after a thrust");
                fight.checkLost(18, target, "Lost to a thrust");
                fight.checkLost(18, far, "Lost to a thrust behind the first");
                fight.context.check(fight.player.getDeltaMovement().z() > 1, "The player does not go ahead");
            });
        });
    }

    /** Writes down each time that {@code target} loses health. */
    private static void watch(Fight fight, LivingEntity target, int ticks, List<Double> blows, Runnable then) {
        float before = target.getHealth();
        fight.after(1, () -> {
            if (target.getHealth() < before) {
                blows.add((double) before - target.getHealth());
            }
            if (ticks > 1) {
                watch(fight, target, ticks - 1, blows, then);
            } else {
                then.run();
            }
        });
    }

    /** The mirrors change whom a beam or a blade reaches, and how hard. */
    private static void mirrors(Fight fight) {
        List<LivingEntity> row = List.of(fight.target(1.5, 0), fight.target(2.7, 0), fight.target(3.9, 0), fight.target(5.1, 0));
        List<Supplier<Item>> beam = List.of(IllumiarmItems.PIERCE_HEAD);
        fight.arm(IllumiarmItems.ASH_STEEL_ILLUMIARM, beam, IllumiarmItems.STRAIGHT_MIRROR, null, List.of());
        fight.click();
        // The rule for groups leaves 2.5 of the 3 hits.
        double each = 4 * 2.5 / 3;
        checkRow(fight, row, "the straight mirror", each, each, each, 0);
        fight.after(21, () -> {
            fight.arm(IllumiarmItems.ASH_STEEL_ILLUMIARM, beam, IllumiarmItems.FOCUS_MIRROR, null, List.of());
            fight.click();
            checkRow(fight, row, "the focus mirror", 4, 0, 0, 0);
            row.forEach(LivingEntity::discard);
            double aside = 5.5 * Math.tan(Math.toRadians(8));
            List<LivingEntity> fan = List.of(fight.target(5.5, 0), fight.target(5.5, aside), fight.target(5.5, -aside), fight.target(5.5, 2.5));
            fight.arm(IllumiarmItems.ASH_STEEL_ILLUMIARM, beam, IllumiarmItems.PRISM_MIRROR, null, List.of());
            fight.click();
            checkRow(fight, fan, "the prism", 1.8, 1.8, 1.8, 0);
            fan.forEach(LivingEntity::discard);
            LivingEntity near = fight.target(1.2, 0);
            fight.arm(IllumiarmItems.ASH_STEEL_ILLUMIARM, beam, IllumiarmItems.PRISM_MIRROR, null, List.of());
            fight.click();
            fight.checkLost(1.8 * 1.5, near, "Lost to three beams at once");
            near.discard();

            List<Supplier<Item>> blade = List.of(IllumiarmItems.BLADE_HEAD);
            List<LivingEntity> reach = List.of(fight.target(4.2, 0), fight.target(5.4, 0));
            fight.arm(IllumiarmItems.ASH_STEEL_ILLUMIARM, blade, IllumiarmItems.STRAIGHT_MIRROR, null, List.of());
            fight.click();
            checkRow(fight, reach, "the straight mirror on a blade", 4, 0);
            reach.forEach(LivingEntity::discard);
            LivingEntity ahead = fight.target(2, 0);
            LivingEntity side = fight.target(-0.3, 2);
            fight.arm(IllumiarmItems.ASH_STEEL_ILLUMIARM, blade, IllumiarmItems.PRISM_MIRROR, null, List.of());
            fight.click();
            fight.checkLost(4 * 0.45, side, "Lost to the blade at the side");
            fight.context.check(ahead.getHealth() <= MUCH_HEALTH - 4, "The blade ahead did not hit");
        });
    }

    private static void checkRow(Fight fight, List<LivingEntity> targets, String what, double... lost) {
        for (int index = 0; index < lost.length; index++) {
            fight.checkLost(lost[index], targets.get(index), "Lost to " + what + " at place " + index);
        }
    }

    /** What the elements do as long as their mark lasts, and that nothing of it stays. */
    private static void marks(Fight fight) {
        GameTestContext context = fight.context;
        Wielder wielder = fight.arm(IllumiarmItems.ASH_STEEL_ILLUMIARM, List.of(IllumiarmItems.PIERCE_HEAD), null, null, List.of());
        Parts parts = Parts.of(context.level());
        Map<String, LivingEntity> bearers = new HashMap<>();
        double left = -2;
        for (String element : List.of(METAL, LIFE, ORDER, FIRE, EARTH)) {
            LivingEntity bearer = fight.target(3, left++);
            bearer.getAttribute(Attributes.ARMOR).setBaseValue(10);
            Marks.put(wielder, bearer, parts.mark(element), 1);
            bearers.put(element, bearer);
        }
        double speed = bearers.get(METAL).getAttributeValue(Attributes.MOVEMENT_SPEED);
        fight.after(30, () -> {
            context.checkEqual(8, bearers.get(METAL).getArmorValue(), "Armor under metal");
            context.checkEqual(10, bearers.get(LIFE).getArmorValue(), "Armor under life");
            fight.checkNear(speed * 0.7, bearers.get(ORDER).getAttributeValue(Attributes.MOVEMENT_SPEED), "Speed under order");
            context.check(bearers.get(FIRE).getHealth() < MUCH_HEALTH, "Fire does not burn");
            context.check(bearers.get(EARTH).getHealth() == MUCH_HEALTH, "Earth burns");
            fight.player.setHealth(10);
            wielder.strike(Blow.ATTACK, Map.of(bearers.get(LIFE), List.of(1D)));
            wielder.strike(Blow.ATTACK, Map.of(bearers.get(EARTH), List.of(1D)));
            fight.checkNear(11, fight.player.getHealth(), "Health after a hit on life");
            fight.after(80, () -> {
                bearers.forEach((element, bearer) -> {
                    context.check(Marks.of(bearer) == null, element + " stays");
                    context.checkEqual(10, bearer.getArmorValue(), "Armor after " + element);
                    fight.checkNear(speed, bearer.getAttributeValue(Attributes.MOVEMENT_SPEED), "Speed after " + element);
                });
                double lost = MUCH_HEALTH - bearers.get(FIRE).getHealth();
                context.check(lost > 2 && lost < 5.5, "Five seconds of fire took " + lost);
            });
        });
    }

    /** Every pair of elements reacts in one order, and does what it says; the other way round the mark is only another one. */
    private static void reactions(Fight fight) {
        GameTestContext context = fight.context;
        Parts parts = Parts.of(context.level());
        Map<String, Supplier<Item>> cores = Map.of(METAL, IllumiarmItems.METAL_CORE, LIFE, IllumiarmItems.LIFE_CORE, ORDER, IllumiarmItems.ORDER_CORE,
            FIRE, IllumiarmItems.FIRE_CORE, EARTH, IllumiarmItems.EARTH_CORE);
        for (Reaction reaction : parts.reactions()) {
            String name = reaction.id();
            LivingEntity target = fight.target(3, 0);
            LivingEntity other = fight.target(3, 1.5);
            Wielder wielder = fight.arm(IllumiarmItems.ASH_STEEL_ILLUMIARM, List.of(IllumiarmItems.PIERCE_HEAD), null, cores.get(reaction.first()), List.of());
            Marks.put(wielder, other, parts.mark(reaction.second()), 1);
            wielder.strike(Blow.ATTACK, Map.of(other, List.of(1D)));
            context.checkEqual(null, REACTED.remove(other), "Reaction the other way round");
            context.checkEqual(reaction.first(), mark(other), "Mark after the other way round");
            other.discard();

            LivingEntity near = fight.target(3, 1.5);
            wielder = fight.arm(IllumiarmItems.ASH_STEEL_ILLUMIARM, List.of(IllumiarmItems.PIERCE_HEAD), null, cores.get(reaction.second()), List.of());
            fight.player.setHealth(10);
            Marks.put(wielder, target, parts.mark(reaction.first()), 1);
            wielder.strike(Blow.ATTACK, Map.of(target, List.of(1D)));
            context.checkEqual(reaction.id(), REACTED.remove(target), "Reaction");
            context.checkEqual(reaction.keeps() ? reaction.first() : null, mark(target), "Mark after " + name);
            context.checkEqual(reaction.keeps(), Marks.strength(target) > 1, "A stronger mark after " + name);
            double lost = MUCH_HEALTH - target.getHealth();
            switch (name) {
                case "dustandash:smelt" -> fight.checkNear(8, lost, name);
                case "dustandash:extinguish" -> fight.checkNear(4 + 7.5, lost, name);
                case "dustandash:lacerate" -> fight.checkNear(4, MUCH_HEALTH - near.getHealth(), name);
                case "dustandash:seep" -> fight.checkNear(9, wielder.light(), name);
                case "dustandash:absorb" -> context.check(fight.player.getAbsorptionAmount() >= 4, "No absorption");
                case "dustandash:reproduce" -> context.check(fight.player.getHealth() >= 11, "No health");
                case "dustandash:inherit" -> context.checkEqual(reaction.first(), mark(near), "Mark that spreads");
                case "dustandash:blocking" -> fight.checkNear(0, target.getAttributeValue(Attributes.MOVEMENT_SPEED), name);
                case "dustandash:crystallize" -> {
                    target.setHealth((float) MUCH_HEALTH);
                    PlatformEntities.allowNextHit(target);
                    wielder.strike(target, 1, false);
                    wielder.strike(target, 1, false);
                    fight.checkNear(4 * 2.5, MUCH_HEALTH - target.getHealth(), name);
                }
                default -> context.checkEqual("dustandash:metamorphose", name, "A reaction that this test does not know");
            }
            target.discard();
            near.discard();
        }
        cores(fight, parts);
    }

    private static String mark(LivingEntity bearer) {
        Mark mark = Marks.of(bearer);
        return mark == null ? null : mark.id();
    }

    /** A core for two elements leaves one mark with attacks and the other with skills, and reacts with itself. */
    private static void cores(Fight fight, Parts parts) {
        for (Supplier<Item> item : IllumiarmItems.PARTS) {
            if (!(parts.of(item.get()) instanceof Core core)) {
                continue;
            }
            LivingEntity target = fight.target(3, 0);
            Wielder wielder = fight.arm(IllumiarmItems.ASH_STEEL_ILLUMIARM, List.of(IllumiarmItems.PIERCE_HEAD), null, item, List.of());
            wielder.strike(Blow.ATTACK, Map.of(target, List.of(1D)));
            fight.context.checkEqual(core.attack(), mark(target), "Mark of an attack with " + core.id());
            fight.checkNear(core.strength(), Marks.strength(target), "Strength of " + core.id());
            wielder.strike(Blow.SKILL, Map.of(target, List.of(1D)));
            String reaction = REACTED.remove(target);
            fight.context.checkEqual(core.attack().equals(core.skill()), reaction == null, "No reaction of " + core.id());
            target.discard();
        }
    }

    /** Skills raise the radiance: they get stronger, and in the end there are none for a while. */
    private static void radiance(Fight fight) {
        Wielder wielder = fight.arm(IllumiarmItems.TITANIUM_ILLUMIARM, List.of(IllumiarmItems.PIERCE_HEAD), null, null, List.of(IllumiarmItems.OVEREXPOSURE_PETAL));
        LivingEntity target = fight.target(5.5, 0);
        LivingEntity near = fight.target(1, 2);
        List<Double> skills = new ArrayList<>();
        skillAgain(fight, wielder, target, skills, () -> {
            fight.context.checkEqual(4, skills.size(), "Skills until there is too much light");
            fight.checkNear(33, skills.get(0), "First skill");
            fight.checkNear(33 * 1.15, skills.get(2), "Skill with much radiance");
            fight.checkLost(22, near, "Lost to the petal that waits for it");
            fight.checkNear(33 * 1.15 + 22, skills.get(3), "Last skill, with the petal");
            wielder.addLight(1000);
            Combat.pressSkill(fight.player);
            fight.after(25, () -> {
                fight.checkLost(0, target, "Lost to a skill that is blocked");
                fight.input(InputPacket.Kind.SKILL_UP);
            });
        });
    }

    private static void skillAgain(Fight fight, Wielder wielder, LivingEntity target, List<Double> skills, Runnable then) {
        wielder.addLight(1000);
        Combat.pressSkill(fight.player);
        fight.after(21, () -> {
            fight.input(InputPacket.Kind.SKILL_UP);
            skills.add(MUCH_HEALTH - target.getHealth());
            target.setHealth((float) MUCH_HEALTH);
            if (wielder.radiance() < 100 && skills.size() < 6) {
                skillAgain(fight, wielder, target, skills, then);
            } else {
                then.run();
            }
        });
    }

    /** A bloom needs all its cells, and goes on by itself. */
    private static void bloom(Fight fight) {
        Wielder wielder = fight.arm(IllumiarmItems.ASH_STEEL_ILLUMIARM, List.of(IllumiarmItems.PIERCE_HEAD), null, null, List.of());
        LivingEntity target = fight.target(3, 0);
        wielder.addBloom(4);
        fight.input(InputPacket.Kind.BLOOM);
        fight.after(41, () -> {
            fight.checkLost(0, target, "Lost to a bloom without its last cell");
            wielder.addBloom(1);
            fight.context.checkEqual(5, wielder.bloom(), "Cells");
            fight.input(InputPacket.Kind.BLOOM);
            fight.context.checkEqual(0, wielder.bloom(), "Cells in a bloom");
            fight.after(5, () -> {
                fight.checkLost(8, target, "Lost to the start of a bloom");
                // Something else in the hand ends it.
                ItemStack illumiarm = wielder.illumiarm();
                fight.player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
                fight.after(12, () -> {
                    fight.player.setItemInHand(InteractionHand.MAIN_HAND, illumiarm);
                    fight.after(12, () -> fight.checkLost(0, target, "Lost to a bloom that is over"));
                });
            });
        });
    }

    /** Another form: hits soon after it fill the bloom, and a petal pays for one skill, but not each time. */
    private static void change(Fight fight) {
        Wielder wielder = fight.arm(IllumiarmItems.TITANIUM_ILLUMIARM, List.of(IllumiarmItems.PIERCE_HEAD, IllumiarmItems.BLADE_HEAD), null, null,
            List.of(IllumiarmItems.MOMENTUM_PETAL));
        LivingEntity target = fight.target(3, 0);
        fight.input(InputPacket.Kind.SWITCH);
        fight.context.checkEqual(1, Loadout.read(fight.player.getMainHandItem()).form(), "Form");
        Combat.pressSkill(fight.player);
        fight.after(2, () -> {
            fight.input(InputPacket.Kind.SKILL_UP);
            fight.checkLost(4.5 * 5.5, target, "Lost to a skill without light");
            fight.checkNear(0, wielder.radiance(), "Radiance after a skill that took nothing");
            fight.context.checkEqual(1, wielder.bloom(), "Cells");
            fight.input(InputPacket.Kind.SWITCH);
            fight.input(InputPacket.Kind.SWITCH);
            Combat.pressSkill(fight.player);
            fight.after(5, () -> fight.checkLost(0, target, "Lost to a second skill without light"));
        });
    }

    /** What petals wait for, and what they do then. */
    private static void petals(Fight fight) {
        LivingEntity target = fight.target(3, 0);
        Wielder wielder = fight.arm(IllumiarmItems.TITANIUM_ILLUMIARM, List.of(IllumiarmItems.PIERCE_HEAD), null, null, List.of(IllumiarmItems.RING_PETAL, IllumiarmItems.SOLITUDE_PETAL));
        for (int hit = 1; hit <= 7; hit++) {
            PlatformEntities.allowNextHit(target);
            wielder.strike(Blow.ATTACK, Map.of(target, List.of(1D)));
            fight.checkLost(hit == 7 ? 5.5 * 2.2 : 5.5, target, "Lost to hit " + hit);
            fight.context.checkEqual(hit < 5 ? 0 : 1, wielder.bloom(), "Cells after hit " + hit);
        }
        Wielder other = fight.arm(IllumiarmItems.TITANIUM_ILLUMIARM, List.of(IllumiarmItems.PIERCE_HEAD), null, null, List.of(IllumiarmItems.GLEAM_PETAL));
        PlatformEntities.allowNextHit(target);
        target.setHealth(1);
        other.strike(Blow.ATTACK, Map.of(target, List.of(1D)));
        fight.context.check(!target.isAlive(), "The target is alive");
        fight.checkLight(4, other, "Light after the last hit");
        AABB area = fight.player.getBoundingBox().inflate(6);
        fight.context.checkEqual(1, fight.context.level().getEntitiesOfClass(LightMoteEntity.class, area).size(), "Light that is left");
        fight.after(30, () -> {
            fight.checkLight(14, other, "Light after it was picked up");
            fight.context.check(fight.context.level().getEntitiesOfClass(LightMoteEntity.class, area).isEmpty(), "The light is still there");
        });
    }

    /** Every effect works with the options that it has by itself, and with nobody there. */
    private static void effects(Fight fight) {
        Wielder wielder = fight.arm(IllumiarmItems.TITANIUM_ILLUMIARM, List.of(IllumiarmItems.PIERCE_HEAD), null, IllumiarmItems.FIRE_CORE, List.of());
        LivingEntity target = fight.target(3, 0);
        fight.player.setHealth(10);
        for (String name : EFFECTS) {
            IllumiarmApi.Effect effect = IllumiarmApi.effect("dustandash:" + name);
            fight.context.check(effect != null, "No effect " + name);
            effect.check(new JsonObject(), problem -> fight.context.check(false, name + ": " + problem));
            effect.run(wielder, new Moment(Moment.Kind.HIT, target, target.position(), 1, ""), new JsonObject());
            effect.run(wielder, new Moment(Moment.Kind.BLOOM, null, fight.player.position(), 1, ""), new JsonObject());
        }
        JsonObject options = JsonParser.parseString("{\"effects\": [{\"type\": \"dustandash:restore_light\", \"light\": 7}]}").getAsJsonObject();
        double light = wielder.light();
        IllumiarmApi.effect("dustandash:random").run(wielder, new Moment(Moment.Kind.HIT, target, target.position(), 1, ""), options);
        fight.checkNear(light + 7, wielder.light(), "Light from an effect in a list");
        float health = target.getHealth();
        fight.after(65, () -> {
            fight.context.check(target.getHealth() < health - 5.5 * 1.6, "What takes time did nothing");
            fight.context.check(fight.player.getHealth() > 12, "The field does not heal");
        });
    }

    /** Dust and brightness decide on the petal; without the dust it does not grow. */
    private static void flower(GameTestContext context) {
        BlockPos bright = context.pos(6, 3, 6);
        BlockPos dark = context.pos(2, 3, 2);
        for (BlockPos pos : BlockPos.betweenClosed(dark.offset(-1, -1, -1), dark.offset(1, 1, 1))) {
            context.level().setBlockAndUpdate(pos, Blocks.STONE.defaultBlockState());
        }
        context.level().setBlockAndUpdate(bright.offset(1, 0, 0), Blocks.GLOWSTONE.defaultBlockState());
        for (BlockPos pos : List.of(bright, dark)) {
            context.level().setBlockAndUpdate(pos.below(), Blocks.DIRT.defaultBlockState());
            context.level().setBlockAndUpdate(pos, IllumiarmBlocks.LAMP_FLOWER.get().defaultBlockState());
        }
        ServerPlayer player = context.fakePlayer();
        // Light takes a moment.
        context.later(20, () -> {
            for (BlockPos pos : List.of(bright, dark)) {
                String petal = pos == bright ? "dustandash:ring" : "dustandash:momentum";
                LampFlowerEntity flower = flower(context, pos);
                ItemStack dust = new ItemStack(PlatformItems.byId("dustandash:order_dust"), 8);
                context.check(!flower.use(player, new ItemStack(Blocks.STONE)), "It eats stones");
                for (int stage = 0; stage < LampFlower.RIPE; stage++) {
                    flower.grow(100000);
                    context.checkEqual(stage, context.level().getBlockState(pos).getValue(LampFlower.STAGE), "Stage without dust");
                    flower.use(player, dust);
                    flower.use(player, dust);
                    context.checkEqual(8 - stage - 1, dust.getCount(), "Dust that is left");
                    context.checkEqual(petal, flower.petal() == null ? null : flower.petal().id(), "Petal");
                    context.checkEqual(petal, ((LampFlowerEntity) context.reload(flower)).petal().id(), "Petal after the world was saved");
                    flower.grow(299 * 20);
                    context.checkEqual(stage, context.level().getBlockState(pos).getValue(LampFlower.STAGE), "Stage a second too early");
                    flower.grow(20);
                    context.checkEqual(stage + 1, context.level().getBlockState(pos).getValue(LampFlower.STAGE), "Stage");
                }
            }
            context.level().destroyBlock(bright, true, player);
            context.level().setBlockAndUpdate(dark.below(), Blocks.AIR.defaultBlockState());
            context.check(context.level().getBlockState(dark).isAir(), "It stands on nothing");
            context.checkEqual(1, dropped(context, bright, IllumiarmItems.RING_PETAL), "Ring petals");
            context.checkEqual(1, dropped(context, dark, IllumiarmItems.MOMENTUM_PETAL), "Momentum petals");
        });
    }

    private static LampFlowerEntity flower(GameTestContext context, BlockPos pos) {
        if (context.level().getBlockEntity(pos) instanceof LampFlowerEntity flower) {
            return flower;
        }
        context.check(false, "No flower at " + pos);
        throw new IllegalStateException();
    }

    private static int dropped(GameTestContext context, BlockPos pos, Supplier<Item> item) {
        return context.level().getEntitiesOfClass(ItemEntity.class, new AABB(pos).inflate(2)).stream().map(ItemEntity::getItem)
            .filter(stack -> stack.getItem() == item.get()).mapToInt(ItemStack::getCount).sum();
    }
}
