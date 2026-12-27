package com.tonywww.dustandash.platform.compat.jei;

import com.tonywww.dustandash.compat.jei.IllumiarmViews;
import com.tonywww.dustandash.compat.jei.RecipeView;
import com.tonywww.dustandash.compat.jei.RecipeViews;
import com.tonywww.dustandash.content.illumiarm.part.Parts;
import com.tonywww.dustandash.content.machine.MachineMenus;
import com.tonywww.dustandash.content.machine.integrated.IntegratedBlockContainerMenu;
import com.tonywww.dustandash.core.ModInfo;
import com.tonywww.dustandash.platform.PlatformIdentifier;
import com.tonywww.dustandash.platform.client.gui.Canvas;
import com.tonywww.dustandash.platform.recipe.PlatformRecipes;
import mezz.jei.api.IModPlugin;
import mezz.jei.api.JeiPlugin;
import mezz.jei.api.constants.VanillaTypes;
import mezz.jei.api.gui.builder.IRecipeLayoutBuilder;
import mezz.jei.api.gui.builder.IRecipeSlotBuilder;
import mezz.jei.api.gui.drawable.IDrawable;
import mezz.jei.api.gui.ingredient.IRecipeSlotsView;
import mezz.jei.api.helpers.IGuiHelper;
import mezz.jei.api.recipe.IFocusGroup;
import mezz.jei.api.recipe.RecipeIngredientRole;
import mezz.jei.api.recipe.category.IRecipeCategory;
import mezz.jei.api.registration.IGuiHandlerRegistration;
import mezz.jei.api.registration.IRecipeCatalystRegistration;
import mezz.jei.api.registration.IRecipeCategoryRegistration;
import mezz.jei.api.registration.IRecipeRegistration;
import mezz.jei.api.registration.IRecipeTransferRegistration;
import mezz.jei.api.runtime.IJeiRuntime;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.material.Fluid;
import org.jetbrains.annotations.Nullable;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Stream;
//? if <26.1 {
import mezz.jei.api.recipe.RecipeType;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.resources.ResourceLocation;
//?} else {
/*import mezz.jei.api.recipe.types.IRecipeType;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.resources.Identifier;
*///?}

/** Shows every {@link RecipeViews view} in JEI. JEI creates the plugin itself. */
@JeiPlugin
public final class DustAndAshJei implements IModPlugin {
    private static final int BLOCK_OF_FLUID = 1000;

    /** The pages about Illumiarms that JEI has. */
    private final Map<RecipeView<?>, List<?>> shown = new HashMap<>();
    @Nullable
    private IJeiRuntime runtime;

    /** Not a constant: JEI creates this class while the mods are being created, too early for whatever names our blocks. */
    private static List<RecipeView<?>> views() {
        return Stream.concat(RecipeViews.ALL.stream(), IllumiarmViews.ALL.stream()).toList();
    }

    //? if <26.1 {
    private final Map<RecipeView<?>, RecipeType<?>> types = new HashMap<>();

    @Override
    public ResourceLocation getPluginUid() {
        return PlatformIdentifier.id("jei_plugin");
    }

    @SuppressWarnings("unchecked")
    private <R> RecipeType<PlatformRecipes.Loaded<R>> type(RecipeView<R> view) {
        return (RecipeType<PlatformRecipes.Loaded<R>>) types.computeIfAbsent(view,
            key -> RecipeType.create(ModInfo.MOD_ID, view.name(), PlatformRecipes.Loaded.class));
    }
    //?} else {
    /*private final Map<RecipeView<?>, IRecipeType<?>> types = new HashMap<>();

    @Override
    public Identifier getPluginUid() {
        return PlatformIdentifier.id("jei_plugin");
    }

    @SuppressWarnings("unchecked")
    private <R> IRecipeType<PlatformRecipes.Loaded<R>> type(RecipeView<R> view) {
        return (IRecipeType<PlatformRecipes.Loaded<R>>) types.computeIfAbsent(view,
            key -> IRecipeType.create(ModInfo.MOD_ID, view.name(), PlatformRecipes.Loaded.class));
    }
    *///?}

    @Override
    public void registerCategories(IRecipeCategoryRegistration registration) {
        IGuiHelper helper = registration.getJeiHelpers().getGuiHelper();
        Parts.onReceive(this::renew);
        for (RecipeView<?> view : views()) {
            registration.addRecipeCategories(category(view, helper));
        }
    }

    private <R> Category<R> category(RecipeView<R> view, IGuiHelper helper) {
        return new Category<>(view, type(view), helper);
    }

    @Override
    public void registerRecipes(IRecipeRegistration registration) {
        views().forEach(view -> register(registration, view));
    }

    private <R> void register(IRecipeRegistration registration, RecipeView<R> view) {
        registration.addRecipes(type(view), pages(view));
    }

    private <R> List<PlatformRecipes.Loaded<R>> pages(RecipeView<R> view) {
        List<PlatformRecipes.Loaded<R>> pages = view.recipes().apply(Objects.requireNonNull(Minecraft.getInstance().level));
        shown.put(view, pages);
        return pages;
    }

    @Override
    public void onRuntimeAvailable(IJeiRuntime runtime) {
        this.runtime = runtime;
    }

    @Override
    public void onRuntimeUnavailable() {
        runtime = null;
    }

    /** What the server says about Illumiarms arrives when JEI has already started. */
    private void renew() {
        if (runtime != null && Minecraft.getInstance().level != null) {
            IllumiarmViews.ALL.forEach(view -> renew(runtime, view));
        }
    }

    @SuppressWarnings("unchecked")
    private <R> void renew(IJeiRuntime runtime, RecipeView<R> view) {
        List<PlatformRecipes.Loaded<R>> before = (List<PlatformRecipes.Loaded<R>>) shown.getOrDefault(view, List.of());
        if (!before.isEmpty()) {
            runtime.getRecipeManager().hideRecipes(type(view), before);
        }
        runtime.getRecipeManager().addRecipes(type(view), pages(view));
    }

    @Override
    public void registerRecipeCatalysts(IRecipeCatalystRegistration registration) {
        for (RecipeView<?> view : views()) {
            for (ItemStack station : IllumiarmViews.stations(view)) {
                //? if >=26.1 {
                /*registration.addCraftingStation(type(view), station);
                *///?} else {
                registration.addRecipeCatalyst(station, type(view));
                //?}
            }
        }
    }

    @Override
    public void registerGuiHandlers(IGuiHandlerRegistration registration) {
        for (RecipeView<?> view : views()) {
            RecipeView.ClickArea area = view.clickArea();
            if (area != null) {
                registration.addRecipeClickArea(area.screen(), area.x(), area.y(), area.width(), area.height(), type(view));
            }
        }
    }

    /** The integrated block's slots come first in its menu, the player's follow. */
    @Override
    public void registerRecipeTransferHandlers(IRecipeTransferRegistration registration) {
        registration.addRecipeTransferHandler(IntegratedBlockContainerMenu.class, MachineMenus.INTEGRATED_BLOCK_CONTAINER.get(),
            type(RecipeViews.INTEGRATED), 0, 8, 8, 36);
    }

    private static final class Category<R> implements IRecipeCategory<PlatformRecipes.Loaded<R>> {
        private final RecipeView<R> view;
        private final IDrawable icon;

        //? if <26.1 {
        private final RecipeType<PlatformRecipes.Loaded<R>> type;

        private Category(RecipeView<R> view, RecipeType<PlatformRecipes.Loaded<R>> type, IGuiHelper helper) {
            this.view = view;
            this.type = type;
            this.icon = helper.createDrawableIngredient(VanillaTypes.ITEM_STACK, IllumiarmViews.icon(view));
        }

        @Override
        public RecipeType<PlatformRecipes.Loaded<R>> getRecipeType() {
            return type;
        }

        /** Players can bookmark recipes with an id. */
        @Override
        public ResourceLocation getRegistryName(PlatformRecipes.Loaded<R> recipe) {
            return PlatformIdentifier.parse(recipe.id());
        }

        @Override
        public void draw(PlatformRecipes.Loaded<R> recipe, IRecipeSlotsView slots, GuiGraphics graphics, double mouseX, double mouseY) {
            view.drawing().accept(recipe.recipe(), new Canvas(graphics, Minecraft.getInstance().font));
        }
        //?} else {
        /*private final IRecipeType<PlatformRecipes.Loaded<R>> type;

        private Category(RecipeView<R> view, IRecipeType<PlatformRecipes.Loaded<R>> type, IGuiHelper helper) {
            this.view = view;
            this.type = type;
            this.icon = helper.createDrawableIngredient(VanillaTypes.ITEM_STACK, IllumiarmViews.icon(view));
        }

        @Override
        public IRecipeType<PlatformRecipes.Loaded<R>> getRecipeType() {
            return type;
        }

        /^* Players can bookmark recipes with an id. ^/
        @Override
        public Identifier getIdentifier(PlatformRecipes.Loaded<R> recipe) {
            return PlatformIdentifier.parse(recipe.id());
        }

        @Override
        public void draw(PlatformRecipes.Loaded<R> recipe, IRecipeSlotsView slots, GuiGraphicsExtractor graphics, double mouseX, double mouseY) {
            view.drawing().accept(recipe.recipe(), new Canvas(graphics, Minecraft.getInstance().font));
        }
        *///?}

        @Override
        public Component getTitle() {
            return view.title().get();
        }

        @Override
        public int getWidth() {
            return view.width();
        }

        @Override
        public int getHeight() {
            return view.height();
        }

        @Override
        public IDrawable getIcon() {
            return icon;
        }

        @Override
        public void setRecipe(IRecipeLayoutBuilder builder, PlatformRecipes.Loaded<R> recipe, IFocusGroup focuses) {
            view.slots().accept(recipe.recipe(), new JeiSlots(builder));
        }
    }

    private record JeiSlots(IRecipeLayoutBuilder builder) implements RecipeView.Slots {
        @Override
        public RecipeView.Slot add(RecipeView.Role role, int x, int y, List<ItemStack> stacks) {
            return new JeiSlot(builder.addSlot(jeiRole(role), x, y).addItemStacks(stacks));
        }

        @Override
        public RecipeView.Slot add(RecipeView.Role role, int x, int y, Fluid fluid) {
            //? if >=26.1 {
            /*return new JeiSlot(builder.addSlot(jeiRole(role), x, y).add(fluid, BLOCK_OF_FLUID));
            *///?} else {
            return new JeiSlot(builder.addSlot(jeiRole(role), x, y).addFluidStack(fluid, BLOCK_OF_FLUID));
            //?}
        }

        private static RecipeIngredientRole jeiRole(RecipeView.Role role) {
            return switch (role) {
                case INPUT -> RecipeIngredientRole.INPUT;
                case OUTPUT -> RecipeIngredientRole.OUTPUT;
                //? if >=26.1 {
                /*case KEPT -> RecipeIngredientRole.CRAFTING_STATION;
                *///?} else {
                case KEPT -> RecipeIngredientRole.CATALYST;
                //?}
                case SHOWN -> RecipeIngredientRole.RENDER_ONLY;
            };
        }
    }

    private record JeiSlot(IRecipeSlotBuilder builder) implements RecipeView.Slot {
        @Override
        public RecipeView.Slot framed() {
            builder.setStandardSlotBackground();
            return this;
        }

        @Override
        public RecipeView.Slot note(Component note) {
            builder.addRichTooltipCallback((slot, tooltip) -> tooltip.add(note));
            return this;
        }
    }
}
