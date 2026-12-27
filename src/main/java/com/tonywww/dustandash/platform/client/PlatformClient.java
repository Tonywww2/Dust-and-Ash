package com.tonywww.dustandash.platform.client;

import com.mojang.datafixers.util.Either;
import com.tonywww.dustandash.platform.PlatformIdentifier;
import com.tonywww.dustandash.platform.client.gui.Canvas;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.screens.MenuScreens;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.MenuAccess;
import net.minecraft.client.gui.screens.inventory.tooltip.ClientTooltipComponent;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.ThrownItemRenderer;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.FormattedText;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.projectile.ItemSupplier;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.inventory.tooltip.TooltipComponent;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.function.BiConsumer;
import java.util.function.Function;
import java.util.function.Supplier;
//? if forge {
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.client.event.RegisterClientTooltipComponentFactoriesEvent;
import net.minecraftforge.client.event.RegisterGuiOverlaysEvent;
import net.minecraftforge.client.event.RegisterItemDecorationsEvent;
import net.minecraftforge.client.event.RegisterParticleProvidersEvent;
import net.minecraftforge.client.event.RenderTooltipEvent;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.entity.player.ItemTooltipEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;
//?} else {
/*import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.RegisterClientTooltipComponentFactoriesEvent;
import net.neoforged.neoforge.client.event.RegisterItemDecorationsEvent;
import net.neoforged.neoforge.client.event.RenderTooltipEvent;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.player.ItemTooltipEvent;
*///?}
//? if neoforge && <26.4 {
/*import net.neoforged.neoforge.client.event.RegisterGuiLayersEvent;
import net.neoforged.neoforge.client.event.RegisterMenuScreensEvent;
import net.neoforged.neoforge.client.event.RegisterParticleProvidersEvent;
*///?}
//? if <26.1 {
import net.minecraft.client.gui.GuiGraphics;
//?} else {
/*import net.minecraft.client.gui.GuiGraphicsExtractor;
*///?}
//? if >=26.4 {
/*import com.tonywww.dustandash.platform.PlatformRegistry;
import net.minecraft.client.core.registries.ClientRegistries;
import net.minecraft.client.particle.ParticleResources;
import net.minecraft.core.Holder;
import net.neoforged.neoforge.client.event.RegisterHudLayersEvent;
import net.neoforged.neoforge.registries.RegisterEvent;
*///?}

/**
 * What the mod registers on the physical client: screens, entity looks, particles, overlays and tooltips. Call the methods
 * from client code while the mod is constructed.
 */
public final class PlatformClient {
    private static final List<Runnable> SETUP = new ArrayList<>();
    private static final List<ScreenEntry<?, ?>> SCREENS = new ArrayList<>();
    private static final List<EntityEntry<?>> ENTITIES = new ArrayList<>();
    private static final List<Overlay> OVERLAYS = new ArrayList<>();
    private static final List<BiConsumer<ItemStack, List<Component>>> TOOLTIPS = new ArrayList<>();
    private static final List<Function<ItemStack, TooltipPart>> TOOLTIP_PARTS = new ArrayList<>();
    private static final List<ItemMark> ITEM_MARKS = new ArrayList<>();
    private static final List<Runnable> LOGOUT = new ArrayList<>();
    private static final List<ParticleEntry> PARTICLES = new ArrayList<>();

    private PlatformClient() {
    }

    private record ScreenEntry<M extends AbstractContainerMenu, S extends Screen & MenuAccess<M>>(
        Supplier<MenuType<M>> type, MenuScreens.ScreenConstructor<M, S> screen) {
    }

    private record EntityEntry<E extends Entity>(Supplier<EntityType<E>> type, EntityRendererProvider<E> renderer) {
    }

    private record ParticleEntry(Supplier<SimpleParticleType> type, SmokeStyle style) {
    }

    private record Overlay(String name, boolean aboveAll, OverlayDrawing drawing) {
    }

    /** Draws on the screen while playing. */
    @FunctionalInterface
    public interface OverlayDrawing {
        void draw(Canvas canvas, int screenWidth, int screenHeight);
    }

    /** Draws on the icon of an item, above it and its count. The icon's upper left corner is at (x, y). */
    @FunctionalInterface
    public interface ItemMark {
        void draw(Canvas canvas, ItemStack stack, int x, int y);
    }

    /** Runs once, after registration and before the first world. */
    public static void onSetup(Runnable task) {
        SETUP.add(task);
    }

    /** The screen of a menu. */
    public static <M extends AbstractContainerMenu, S extends Screen & MenuAccess<M>> void screen(Supplier<MenuType<M>> type, MenuScreens.ScreenConstructor<M, S> screen) {
        SCREENS.add(new ScreenEntry<>(type, screen));
    }

    /** An entity looks like the item it carries, as a thrown snowball. */
    public static <E extends Entity & ItemSupplier> void thrownItem(Supplier<EntityType<E>> type) {
        ENTITIES.add(new EntityEntry<>(type, ThrownItemRenderer::new));
    }

    /** An entity looks like {@code shape}, enlarged by {@code scale}. */
    public static <E extends Entity> void shape(Supplier<EntityType<E>> type, WorldShape shape, float scale) {
        ENTITIES.add(new EntityEntry<>(type, context -> new ShapeRendering.ShapeEntityRenderer<>(context, (entity, partialTick) -> List.of(shape), scale, false)));
    }

    /** Every entity has a shape of its own, which may reach far from where it stands: it is drawn even if that is out of view. */
    public static <E extends Entity> void shape(Supplier<EntityType<E>> type, EntityShape<E> shape) {
        shapes(type, (entity, partialTick) -> List.of(shape.at(entity, partialTick)));
    }

    /** The same with several shapes. */
    public static <E extends Entity> void shapes(Supplier<EntityType<E>> type, EntityShape.Several<E> shapes) {
        ENTITIES.add(new EntityEntry<>(type, context -> new ShapeRendering.ShapeEntityRenderer<>(context, shapes, 1F, true)));
    }

    /** A particle that looks like coloured smoke. */
    public static void smoke(Supplier<SimpleParticleType> type, SmokeStyle style) {
        PARTICLES.add(new ParticleEntry(type, style));
    }

    /** An overlay below everything the game draws. */
    public static void overlayBelowAll(String name, OverlayDrawing drawing) {
        OVERLAYS.add(new Overlay(name, false, drawing));
    }

    /** An overlay above everything the game draws. */
    public static void overlayAboveAll(String name, OverlayDrawing drawing) {
        OVERLAYS.add(new Overlay(name, true, drawing));
    }

    /** Changes the tooltip lines of items. */
    public static void onItemTooltip(BiConsumer<ItemStack, List<Component>> hook) {
        TOOLTIPS.add(hook);
    }

    /** Adds a drawn part at the end of an item's tooltip; {@code null} adds nothing. */
    public static void onTooltipPart(Function<ItemStack, TooltipPart> hook) {
        TOOLTIP_PARTS.add(hook);
    }

    /** Marks items wherever their icon is. It is asked about every item on the screen, so it has to be quick with most of them. */
    public static void itemMark(ItemMark mark) {
        ITEM_MARKS.add(mark);
    }

    /** The player leaves a world or server. */
    public static void onLogout(Runnable task) {
        LOGOUT.add(task);
    }

    /** Opens a screen, or closes the one that is open if it is null. */
    public static void show(@Nullable Screen screen) {
        //? if >=26.4 {
        /*Minecraft.getInstance().gui.setScreen(screen);
        *///?} else {
        Minecraft.getInstance().setScreen(screen);
        //?}
    }

    public static boolean isScreenOpen() {
        //? if >=26.4 {
        /*return Minecraft.getInstance().gui.screen() != null;
        *///?} else {
        return Minecraft.getInstance().screen != null;
        //?}
    }

    /** A sound that comes from nowhere in the world. */
    public static void playSound(SoundEvent sound, double volume, double pitch) {
        //? if >=26.4 {
        /*Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(Holder.direct(sound), (float) pitch, (float) volume));
        *///?} else {
        Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(sound, (float) pitch, (float) volume));
        //?}
    }

    /** Called by the loader entrypoint on the physical client. */
    public static void bind(IEventBus modBus) {
        //? if forge {
        IEventBus gameBus = MinecraftForge.EVENT_BUS;
        //?} else {
        /*IEventBus gameBus = NeoForge.EVENT_BUS;
        *///?}
        modBus.addListener((FMLClientSetupEvent event) -> event.enqueueWork(() -> SETUP.forEach(Runnable::run)));
        modBus.addListener((RegisterClientTooltipComponentFactoriesEvent event) -> event.register(PartComponent.class, DrawnPart::new));
        // Neither tags nor data exist yet that could tell which items will need a mark.
        modBus.addListener((RegisterItemDecorationsEvent event) -> BuiltInRegistries.ITEM.forEach(item -> event.register(item, PlatformClient::drawMarks)));
        gameBus.addListener((ItemTooltipEvent event) -> TOOLTIPS.forEach(hook -> hook.accept(event.getItemStack(), event.getToolTip())));
        gameBus.addListener((RenderTooltipEvent.GatherComponents event) -> gatherParts(event.getItemStack(), event.getTooltipElements()));
        gameBus.addListener((ClientPlayerNetworkEvent.LoggingOut event) -> LOGOUT.forEach(Runnable::run));
        PlatformView.bind(gameBus);
        Outside.bind(modBus);
        OutsideAfter.bind(gameBus);
        OutsideIcon.bind(modBus);
        OutsideText.bind(modBus);
        bindRegistration(modBus);
    }

    private static void gatherParts(ItemStack stack, List<Either<FormattedText, TooltipComponent>> elements) {
        for (Function<ItemStack, TooltipPart> hook : TOOLTIP_PARTS) {
            TooltipPart part = hook.apply(stack);
            if (part != null) {
                elements.add(Either.right(new PartComponent(part)));
            }
        }
    }

    //? if forge {
    private static void bindRegistration(IEventBus modBus) {
        modBus.addListener((FMLClientSetupEvent event) -> event.enqueueWork(() -> SCREENS.forEach(PlatformClient::registerScreen)));
        modBus.addListener((EntityRenderersEvent.RegisterRenderers event) -> ENTITIES.forEach(entry -> registerEntity(event, entry)));
        modBus.addListener((RegisterParticleProvidersEvent event) -> PARTICLES.forEach(entry ->
            event.registerSpriteSet(entry.type().get(), sprites -> new SmokeParticle.Provider(sprites, entry.style()))));
        modBus.addListener((RegisterGuiOverlaysEvent event) -> OVERLAYS.forEach(overlay -> {
            // Forge puts the active mod id before the name, so the full id has it twice; other mods' files may refer to it.
            String id = PlatformIdentifier.id(overlay.name()).toString().replace(':', '.');
            if (overlay.aboveAll()) {
                event.registerAboveAll(id, (gui, graphics, tick, width, height) -> draw(overlay, graphics, width, height));
            } else {
                event.registerBelowAll(id, (gui, graphics, tick, width, height) -> draw(overlay, graphics, width, height));
            }
        }));
    }

    private static <M extends AbstractContainerMenu, S extends Screen & MenuAccess<M>> void registerScreen(ScreenEntry<M, S> entry) {
        MenuScreens.register(entry.type().get(), entry.screen());
    }
    //?}

    //? if neoforge && <26.4 {
    /*private static void bindRegistration(IEventBus modBus) {
        modBus.addListener((RegisterMenuScreensEvent event) -> SCREENS.forEach(entry -> registerScreen(event, entry)));
        modBus.addListener((EntityRenderersEvent.RegisterRenderers event) -> ENTITIES.forEach(entry -> registerEntity(event, entry)));
        modBus.addListener((RegisterParticleProvidersEvent event) -> PARTICLES.forEach(entry ->
            event.registerSpriteSet(entry.type().get(), sprites -> new SmokeParticle.Provider(sprites, entry.style()))));
        modBus.addListener((RegisterGuiLayersEvent event) -> OVERLAYS.forEach(overlay -> {
            if (overlay.aboveAll()) {
                event.registerAboveAll(PlatformIdentifier.id(overlay.name()), (graphics, tick) -> draw(overlay, graphics, graphics.guiWidth(), graphics.guiHeight()));
            } else {
                event.registerBelowAll(PlatformIdentifier.id(overlay.name()), (graphics, tick) -> draw(overlay, graphics, graphics.guiWidth(), graphics.guiHeight()));
            }
        }));
    }

    private static <M extends AbstractContainerMenu, S extends Screen & MenuAccess<M>> void registerScreen(RegisterMenuScreensEvent event, ScreenEntry<M, S> entry) {
        event.register(entry.type().get(), entry.screen());
    }
    *///?}

    //? if <26.4 {
    private static <E extends Entity> void registerEntity(EntityRenderersEvent.RegisterRenderers event, EntityEntry<E> entry) {
        event.registerEntityRenderer(entry.type().get(), entry.renderer());
    }
    //?}

    //? if >=26.4 {
    /*/^* Screens, renderers and particles are entries of client registries, under the name of what they belong to. ^/
    private static void bindRegistration(IEventBus modBus) {
        modBus.addListener((RegisterEvent event) -> {
            event.register(ClientRegistries.MENU_SCREEN, registry -> SCREENS.forEach(entry ->
                registry.register(PlatformIdentifier.id(PlatformRegistry.name(entry.type())), entry.screen())));
            event.register(ClientRegistries.ENTITY_RENDERER, registry -> ENTITIES.forEach(entry ->
                registry.register(PlatformIdentifier.id(PlatformRegistry.name(entry.type())), entry.renderer())));
            event.register(ClientRegistries.PARTICLE_PROVIDER, registry -> PARTICLES.forEach(entry ->
                registry.register(PlatformIdentifier.id(PlatformRegistry.name(entry.type())),
                    ParticleResources.instantiateSpriteParticleRegistration(entry.type().get(),
                        sprites -> new SmokeParticle.Provider(sprites, entry.style())))));
        });
        modBus.addListener((RegisterHudLayersEvent event) -> OVERLAYS.forEach(overlay -> {
            if (overlay.aboveAll()) {
                event.registerAboveAll(PlatformIdentifier.id(overlay.name()), graphics -> draw(overlay, graphics, graphics.guiWidth(), graphics.guiHeight()));
            } else {
                event.registerBelowAll(PlatformIdentifier.id(overlay.name()), graphics -> draw(overlay, graphics, graphics.guiWidth(), graphics.guiHeight()));
            }
        }));
    }
    *///?}

    /** Carries a part through the game's tooltip list. */
    private record PartComponent(TooltipPart part) implements TooltipComponent {
    }

    //? if <26.1 {
    private static void draw(Overlay overlay, GuiGraphics graphics, int width, int height) {
        overlay.drawing().draw(new Canvas(graphics, Minecraft.getInstance().font), width, height);
    }

    /** Returns whether it has changed how the game draws, which it has not. */
    private static boolean drawMarks(GuiGraphics graphics, Font font, ItemStack stack, int x, int y) {
        graphics.pose().pushPose();
        // As far in front of the item as its count.
        graphics.pose().translate(0F, 0F, 200F);
        ITEM_MARKS.forEach(mark -> mark.draw(new Canvas(graphics, font), stack, x, y));
        graphics.pose().popPose();
        return false;
    }

    private record DrawnPart(TooltipPart part) implements ClientTooltipComponent {
        private DrawnPart(PartComponent component) {
            this(component.part());
        }

        @Override
        public int getHeight() {
            return part.height();
        }

        @Override
        public int getWidth(Font font) {
            return part.width(font);
        }

        @Override
        public void renderImage(Font font, int x, int y, GuiGraphics graphics) {
            part.draw(new Canvas(graphics, font), font, x, y);
        }
    }
    //?} else {
    /*private static void draw(Overlay overlay, GuiGraphicsExtractor graphics, int width, int height) {
        overlay.drawing().draw(new Canvas(graphics, Minecraft.getInstance().font), width, height);
    }

    /^* Returns whether it has changed how the game draws, which it has not. ^/
    private static boolean drawMarks(GuiGraphicsExtractor graphics, Font font, ItemStack stack, int x, int y) {
        ITEM_MARKS.forEach(mark -> mark.draw(new Canvas(graphics, font), stack, x, y));
        return false;
    }

    private record DrawnPart(TooltipPart part) implements ClientTooltipComponent {
        private DrawnPart(PartComponent component) {
            this(component.part());
        }

        @Override
        public int getHeight(Font font) {
            return part.height();
        }

        @Override
        public int getWidth(Font font) {
            return part.width(font);
        }

        @Override
        public void extractImage(Font font, int x, int y, int width, int height, GuiGraphicsExtractor graphics) {
            part.draw(new Canvas(graphics, font), font, x, y);
        }
    }
    *///?}
}
