package com.tonywww.dustandash.platform.equipment;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
//? if forge || >=26.1 {
import com.tonywww.dustandash.platform.Platform;
import com.tonywww.dustandash.platform.equipment.client.GeoSwordRendering;

import java.util.function.Consumer;
//?}
//? if forge {
import net.minecraftforge.client.extensions.common.IClientItemExtensions;
import software.bernie.geckolib.constant.DataTickets;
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
import software.bernie.geckolib.constant.DataTickets;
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
import com.geckolib.constant.DataTickets;
import com.geckolib.constant.dataticket.DataTicket;
import com.geckolib.util.GeckoLibUtil;
*///?}

/**
 * A sword with a GeckoLib model. The files are named after {@code model}: {@code geo/item/<model>.geo.json},
 * {@code animations/item/<model>.animation.json}, {@code textures/item/<model>.png} and, for what shines in the dark,
 * {@code textures/item/<model>_glowmask.png} (the build moves the first two for 26.1 and later).
 *
 * <p>Two animations run at a time, both called {@code animation.<model>.<name>}. A loop shows the state of the stack, see
 * {@link #loop}. An action runs once on top of it, see {@link #play}, and has to end with everything back in its place. In a
 * slot the sword keeps still, in the first picture of its loop.
 */
public class PlatformGeoSword extends PlatformSword implements GeoItem {
    /** The loop of a sword without states. */
    protected static final String IDLE = "idle";

    private static final String LOOPS = "loops";
    private static final String ACTIONS = "actions";
    private static final List<PlatformGeoSword> SWORDS = new ArrayList<>();
    //? if >=26.1 {
    /*/^* The name of the loop; the renderer notes it down, as the stack is out of reach when the animations are chosen. ^/
    public static final DataTicket<String> LOOP = DataTicket.create("dustandash_loop", String.class);
    *///?}

    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);
    private final Map<String, RawAnimation> loops = new ConcurrentHashMap<>();
    private final String model;
    private final List<String> actions;

    /** {@code actions} name animations for {@link #play}. */
    protected PlatformGeoSword(ToolTier tier, int damage, float speed, Properties properties, String model, String... actions) {
        super(tier, damage, speed, properties);
        this.model = model;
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

    /** The name of the model's files. */
    public String model() {
        return model;
    }

    /** The names that {@link #play} takes. */
    public List<String> actions() {
        return actions;
    }

    /** The loop that shows the state of {@code stack}; the client asks before every frame. */
    public String loop(ItemStack stack) {
        return IDLE;
    }

    /** The ticks an action takes to get from the present pose into its own first one. */
    protected int blendTicks(String action) {
        return 0;
    }

    /** Plays an action on every client that sees {@code user} with this stack. It ends the one before, even if it is the same. */
    protected final void play(Entity user, ItemStack stack, ServerLevel level, String action) {
        triggerAnim(user, GeoItem.getOrAssignId(stack, level), ACTIONS, action);
    }

    private String animation(String name) {
        return "animation." + model + "." + name;
    }

    private RawAnimation loopNamed(String name) {
        return loops.computeIfAbsent(name, key -> RawAnimation.begin().thenLoop(animation(key)));
    }

    /** The hand, the slot and the ground show the sword on their own, so a slot can keep it still. */
    @Override
    public boolean isPerspectiveAware() {
        return true;
    }

    /** The sword stays up in the hand when only its data changes, for example a charge. */
    @Override
    public boolean shouldCauseReequipAnimation(ItemStack oldStack, ItemStack newStack, boolean slotChanged) {
        return slotChanged || oldStack.getItem() != newStack.getItem();
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar registrar) {
        //? if <26.1 {
        registrar.add(new AnimationController<>(this, LOOPS, 0, state -> {
            state.setControllerSpeed(state.getData(DataTickets.ITEM_RENDER_PERSPECTIVE) == ItemDisplayContext.GUI ? 0 : 1);
            return state.setAndContinue(loopNamed(loop(state.getData(DataTickets.ITEMSTACK))));
        }));
        //?} else {
        /*registrar.add(new AnimationController<PlatformGeoSword>(LOOPS, 0, state -> {
            state.setControllerSpeed(state.getData(DataTickets.ITEM_RENDER_PERSPECTIVE) == ItemDisplayContext.GUI ? 0 : 1);
            return state.setAndContinue(loopNamed(state.getDataOrDefault(LOOP, IDLE)));
        }));
        *///?}
        ActionController controller = new ActionController(this);
        for (String action : actions) {
            controller.triggerableAnim(action, RawAnimation.begin().thenPlay(animation(action)));
        }
        registrar.add(controller);
    }

    //? if <26.1 {
    /** Plays the actions, but not in a slot. GeckoLib lets an action that is played again while it runs go on; here it starts over. */
    private static final class ActionController extends AnimationController<PlatformGeoSword> {
        private ActionController(PlatformGeoSword sword) {
            super(sword, ACTIONS, 0, state -> state.getController().isPlayingTriggeredAnimation()
                && state.getData(DataTickets.ITEM_RENDER_PERSPECTIVE) != ItemDisplayContext.GUI ? PlayState.CONTINUE : PlayState.STOP);
            receiveTriggeredAnimations();
        }

        @Override
        public boolean tryTriggerAnimation(String action) {
            if (!super.tryTriggerAnimation(action)) {
                return false;
            }
            transitionLength(animatable.blendTicks(action));
            forceAnimationReset();
            return true;
        }
    }
    //?} else {
    /*/^* Plays the actions, but not in a slot. ^/
    private static final class ActionController extends AnimationController<PlatformGeoSword> {
        private final PlatformGeoSword sword;

        private ActionController(PlatformGeoSword sword) {
            super(ACTIONS, 0, state -> ((ActionController) state.controller()).isPlaying()
                && state.getData(DataTickets.ITEM_RENDER_PERSPECTIVE) != ItemDisplayContext.GUI ? PlayState.CONTINUE : PlayState.STOP);
            this.sword = sword;
            receiveTriggeredAnimations();
        }

        /^* Also between the start of an action and its first frame, which GeckoLib does not count. ^/
        private boolean isPlaying() {
            return triggeredAnimTime != NOT_TRIGGERED && (animationPoint == null || timelineTime != FINISHED_ANIMATING);
        }

        @Override
        public boolean triggerAnimation(String action) {
            setTransitionTicks(sword.blendTicks(action));
            return super.triggerAnimation(action);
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
