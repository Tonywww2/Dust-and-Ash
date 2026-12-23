package com.tonywww.dustandash.platform.equipment;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.List;
//? if forge || >=26.1 {
import com.tonywww.dustandash.platform.Platform;
import com.tonywww.dustandash.platform.equipment.client.GeoSwordRendering;

import java.util.function.Consumer;
//?}
//? if forge {
import net.minecraftforge.client.extensions.common.IClientItemExtensions;
import software.bernie.geckolib.core.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.core.animation.AnimatableManager;
import software.bernie.geckolib.core.animation.AnimationController;
import software.bernie.geckolib.core.animation.RawAnimation;
import software.bernie.geckolib.core.object.PlayState;
//?}
//? if neoforge && <26.1 {
/*import software.bernie.geckolib.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.animation.AnimatableManager;
import software.bernie.geckolib.animation.AnimationController;
import software.bernie.geckolib.animation.PlayState;
import software.bernie.geckolib.animation.RawAnimation;
*///?}
//? if <26.1 {
import software.bernie.geckolib.animatable.GeoItem;
import software.bernie.geckolib.animatable.SingletonGeoAnimatable;
import software.bernie.geckolib.util.GeckoLibUtil;
//?}
//? if >=26.1 {
/*import com.geckolib.animatable.GeoItem;
import com.geckolib.animatable.client.GeoRenderProvider;
import com.geckolib.animatable.instance.AnimatableInstanceCache;
import com.geckolib.animatable.manager.AnimatableManager;
import com.geckolib.animation.AnimationController;
import com.geckolib.animation.RawAnimation;
import com.geckolib.animation.object.PlayState;
import com.geckolib.util.GeckoLibUtil;
*///?}

/**
 * A sword with a GeckoLib model. The files are named after {@code model}: {@code geo/item/<model>.geo.json},
 * {@code animations/item/<model>.animation.json} and {@code textures/item/<model>.png} (the build moves the first two for 26.1
 * and later). The animation {@code animation.<model>.idle} runs all the time.
 */
public class PlatformGeoSword extends PlatformSword implements GeoItem {
    private static final String IDLE = "idle";

    private static final List<PlatformGeoSword> SWORDS = new ArrayList<>();

    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);
    private final String model;
    private final RawAnimation idle;
    private final List<String> actions;

    /** {@code actions} name animations, {@code animation.<model>.<action>}, for {@link #play}. */
    protected PlatformGeoSword(ToolTier tier, int damage, float speed, Properties properties, String model, String... actions) {
        super(tier, damage, speed, properties);
        this.model = model;
        this.idle = RawAnimation.begin().thenLoop(animation(IDLE));
        this.actions = List.of(actions);
        SWORDS.add(this);
        //? if <26.1 {
        SingletonGeoAnimatable.registerSyncedAnimatable(this);
        //?} else {
        /*GeoItem.registerSyncedAnimatable(this);
        *///?}
    }

    /** Every sword of this kind, for the renderer registration of NeoForge 1.21.1. */
    public static List<PlatformGeoSword> all() {
        return List.copyOf(SWORDS);
    }

    private String animation(String name) {
        return "animation." + model + "." + name;
    }

    /** The name of the model's files. */
    public String model() {
        return model;
    }

    /** Plays an action on every client that sees {@code user} with this stack. */
    protected final void play(Entity user, ItemStack stack, ServerLevel level, String action) {
        triggerAnim(user, GeoItem.getOrAssignId(stack, level), action, action);
    }

    //? if <26.1 {
    /** Shared by every stack of the item, so {@link #stop} reaches the client of an integrated server directly. */
    private List<AnimationController<PlatformGeoSword>> controllers;

    /** Ends an action early. A client connected to another machine plays it to the end. */
    protected final void stop(Entity user, ItemStack stack, ServerLevel level, String action) {
        controllers().stream().filter(controller -> controller.getName().equals(action)).forEach(AnimationController::stop);
        triggerAnim(user, GeoItem.getOrAssignId(stack, level), IDLE, IDLE);
    }

    private synchronized List<AnimationController<PlatformGeoSword>> controllers() {
        if (controllers == null) {
            controllers = new ArrayList<>();
            controllers.add(new AnimationController<>(this, IDLE, 0, state -> state.setAndContinue(idle)));
            for (String action : actions) {
                controllers.add(new AnimationController<>(this, action, 0, state -> PlayState.STOP)
                    .triggerableAnim(action, RawAnimation.begin().thenPlay(animation(action))));
            }
        }
        return controllers;
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar registrar) {
        controllers().forEach(registrar::add);
    }
    //?} else {
    /*/^* Ends an action early. ^/
    protected final void stop(Entity user, ItemStack stack, ServerLevel level, String action) {
        stopTriggeredAnim(user, GeoItem.getOrAssignId(stack, level), action, action);
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar registrar) {
        registrar.add(new AnimationController<PlatformGeoSword>(IDLE, 0, state -> state.setAndContinue(idle)));
        for (String action : actions) {
            registrar.add(new AnimationController<PlatformGeoSword>(action, 0, state -> PlayState.STOP)
                .triggerableAnim(action, RawAnimation.begin().thenPlay(animation(action))));
        }
    }
    *///?}

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return cache;
    }

    //? if forge {
    @Override
    public void initializeClient(Consumer<IClientItemExtensions> consumer) {
        if (Platform.isPhysicalClient()) {
            consumer.accept(GeoSwordRendering.extensions());
        }
    }
    //?}

    //? if >=26.1 {
    /*@Override
    public void createGeoRenderer(Consumer<GeoRenderProvider> consumer) {
        if (Platform.isPhysicalClient()) {
            consumer.accept(GeoSwordRendering.provider(this));
        }
    }
    *///?}
}
