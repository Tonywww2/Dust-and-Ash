package com.tonywww.dustandash.platform.illumiarm;

import com.tonywww.dustandash.platform.item.PlatformItem;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
//? if forge || >=26.1 {
import com.tonywww.dustandash.platform.Platform;
import com.tonywww.dustandash.platform.illumiarm.client.IllumiarmRendering;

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
import net.minecraft.world.InteractionResultHolder;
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
import net.minecraft.world.InteractionResult;
*///?}

/**
 * The item of an Illumiarm as GeckoLib sees it. Its files are {@code geo/item/<model>.geo.json},
 * {@code animations/item/<model>.animation.json}, {@code textures/item/<texture>.png}, {@code textures/item/<texture>_glowmask.png} for
 * what always shines, and {@code textures/item/<model>_light_1.png} and {@code _light_2.png} for the light itself: these two are white,
 * and get the colours of {@link #glow}.
 *
 * <p>Two animations run at a time, both called {@code animation.<model>.<name>}: a loop that shows the state of the stack, see
 * {@link #loop}, and an action that runs once, see {@link #play}. A slot plays the loop, but no actions.
 */
public abstract class PlatformIllumiarm extends PlatformItem implements GeoItem {
    protected static final String IDLE = "idle";

    private static final String LOOPS = "loops";
    private static final String ACTIONS = "actions";
    private static final List<PlatformIllumiarm> ALL = new ArrayList<>();
    //? if >=26.1 {
    /*/^* The name of the loop and the colours; the renderer notes them down, as the stack is out of reach later. ^/
    public static final DataTicket<String> LOOP = DataTicket.create("dustandash_illumiarm_loop", String.class);
    public static final DataTicket<Glow> GLOW = DataTicket.create("dustandash_illumiarm_glow", Glow.class);
    *///?}

    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);
    private final Map<String, RawAnimation> loops = new ConcurrentHashMap<>();
    private final String model;
    private final String texture;
    private final List<String> actions;

    /** Both colours of the light as 0xAARRGGBB. */
    public record Glow(int first, int second) {
    }

    /** {@code actions} name animations for {@link #play}. */
    protected PlatformIllumiarm(Properties properties, String model, String texture, String... actions) {
        super(properties);
        this.model = model;
        this.texture = texture;
        this.actions = List.of(actions);
        ALL.add(this);
        //? if <26.1 {
        SingletonGeoAnimatable.registerSyncedAnimatable(this);
        //?} else {
        /*GeoItem.registerSyncedAnimatable(this);
        *///?}
    }

    public static List<PlatformIllumiarm> all() {
        return List.copyOf(ALL);
    }

    public String model() {
        return model;
    }

    public String texture() {
        return texture;
    }

    public List<String> actions() {
        return actions;
    }

    /** Asked by the client before every frame. */
    public String loop(ItemStack stack) {
        return IDLE;
    }

    /** What colour the light of {@code stack} has. Only asked on a client, before every frame. */
    public abstract Glow glow(ItemStack stack);

    /** A player presses the use key with the item in the main hand; runs on both sides. Nothing else happens then, not even with the other hand. */
    protected abstract void press(Level level, Player player);

    /** Plays an action on every client that sees {@code user} with this stack. It ends the one before, even if it is the same. */
    public final void play(Entity user, ItemStack stack, ServerLevel level, String action) {
        triggerAnim(user, GeoItem.getOrAssignId(stack, level), ACTIONS, action);
    }

    //? if <26.1 {
    @Override
    public final InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        if (hand != InteractionHand.MAIN_HAND) {
            return InteractionResultHolder.pass(player.getItemInHand(hand));
        }
        press(level, player);
        return InteractionResultHolder.consume(player.getItemInHand(hand));
    }
    //?} else {
    /*@Override
    public final InteractionResult use(Level level, Player player, InteractionHand hand) {
        if (hand != InteractionHand.MAIN_HAND) {
            return InteractionResult.PASS;
        }
        press(level, player);
        return InteractionResult.CONSUME;
    }
    *///?}

    private String animation(String name) {
        return "animation." + model + "." + name;
    }

    private RawAnimation loopNamed(String name) {
        return loops.computeIfAbsent(name, key -> RawAnimation.begin().thenLoop(animation(key)));
    }

    /** The hand, the slot and the ground show the item on their own, so a slot can leave the actions out. */
    @Override
    public boolean isPerspectiveAware() {
        return true;
    }

    /** It stays up in the hand when only its data changes, for example the form. */
    @Override
    public boolean shouldCauseReequipAnimation(ItemStack oldStack, ItemStack newStack, boolean slotChanged) {
        return slotChanged || oldStack.getItem() != newStack.getItem();
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar registrar) {
        //? if <26.1 {
        registrar.add(new AnimationController<>(this, LOOPS, 0, state ->
            state.setAndContinue(loopNamed(loop(state.getData(DataTickets.ITEMSTACK))))));
        //?} else {
        /*registrar.add(new AnimationController<PlatformIllumiarm>(LOOPS, 0, state ->
            state.setAndContinue(loopNamed(state.getDataOrDefault(LOOP, IDLE)))));
        *///?}
        ActionController controller = new ActionController(this);
        for (String action : actions) {
            controller.triggerableAnim(action, RawAnimation.begin().thenPlay(animation(action)));
        }
        registrar.add(controller);
    }

    //? if <26.1 {
    /** Plays the actions, but not in a slot. GeckoLib lets an action that is played again while it runs go on; here it starts over. */
    private static final class ActionController extends AnimationController<PlatformIllumiarm> {
        private ActionController(PlatformIllumiarm illumiarm) {
            super(illumiarm, ACTIONS, 0, state -> state.getController().isPlayingTriggeredAnimation()
                && state.getData(DataTickets.ITEM_RENDER_PERSPECTIVE) != ItemDisplayContext.GUI ? PlayState.CONTINUE : PlayState.STOP);
            receiveTriggeredAnimations();
        }

        @Override
        public boolean tryTriggerAnimation(String action) {
            if (!super.tryTriggerAnimation(action)) {
                return false;
            }
            forceAnimationReset();
            return true;
        }
    }
    //?} else {
    /*/^* Plays the actions, but not in a slot. ^/
    private static final class ActionController extends AnimationController<PlatformIllumiarm> {
        private ActionController(PlatformIllumiarm illumiarm) {
            super(ACTIONS, 0, state -> ((ActionController) state.controller()).isPlaying()
                && state.getData(DataTickets.ITEM_RENDER_PERSPECTIVE) != ItemDisplayContext.GUI ? PlayState.CONTINUE : PlayState.STOP);
            receiveTriggeredAnimations();
        }

        /^* Also between the start of an action and its first frame, which GeckoLib does not count. ^/
        private boolean isPlaying() {
            return triggeredAnimTime != NOT_TRIGGERED && (animationPoint == null || timelineTime != FINISHED_ANIMATING);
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
            consumer.accept(IllumiarmRendering.extensions());
        }
    }
    //?}

    //? if >=26.1 {
    /*@Override
    public void createGeoRenderer(Consumer<GeoRenderProvider> consumer) {
        if (Platform.isPhysicalClient()) {
            consumer.accept(IllumiarmRendering.provider(this));
        }
    }
    *///?}
}
