package com.tonywww.dustandash.platform.compat.jei;

import com.tonywww.dustandash.compat.jei.RecipeView;
import com.tonywww.dustandash.compat.jei.RecipeViews;
import com.tonywww.dustandash.content.machine.MachineMenus;
import com.tonywww.dustandash.content.machine.integrated.IntegratedBlockContainerMenu;
import com.tonywww.dustandash.core.ModInfo;
import com.tonywww.dustandash.core.recipe.MachineRecipe;
import com.tonywww.dustandash.platform.PlatformIdentifier;
import com.tonywww.dustandash.platform.client.gui.Canvas;
import com.tonywww.dustandash.platform.recipe.PlatformIngredient;
import com.tonywww.dustandash.platform.recipe.PlatformRecipes;
import mezz.jei.api.IModPlugin;
import mezz.jei.api.JeiPlugin;
import mezz.jei.api.constants.VanillaTypes;
import mezz.jei.api.gui.builder.IRecipeLayoutBuilder;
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
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.material.Fluid;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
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

    //? if <26.1 {
    private final Map<RecipeView<?>, RecipeType<?>> types = new HashMap<>();

    @Override
    public ResourceLocation getPluginUid() {
        return PlatformIdentifier.id("jei_plugin");
    }

    @SuppressWarnings("unchecked")
    private <R extends MachineRecipe> RecipeType<PlatformRecipes.Loaded<R>> type(RecipeView<R> view) {
        return (RecipeType<PlatformRecipes.Loaded<R>>) types.computeIfAbsent(view,
            key -> RecipeType.create(ModInfo.MOD_ID, view.kind().name(), PlatformRecipes.Loaded.class));
    }
    //?} else {
    /*private final Map<RecipeView<?>, IRecipeType<?>> types = new HashMap<>();

    @Override
    public Identifier getPluginUid() {
        return PlatformIdentifier.id("jei_plugin");
    }

    @SuppressWarnings("unchecked")
    private <R extends MachineRecipe> IRecipeType<PlatformRecipes.Loaded<R>> type(RecipeView<R> view) {
        return (IRecipeType<PlatformRecipes.Loaded<R>>) types.computeIfAbsent(view,
            key -> IRecipeType.create(ModInfo.MOD_ID, view.kind().name(), PlatformRecipes.Loaded.class));
    }
    *///?}

    @Override
    public void registerCategories(IRecipeCategoryRegistration registration) {
        IGuiHelper helper = registration.getJeiHelpers().getGuiHelper();
        for (RecipeView<?> view : RecipeViews.ALL) {
            registration.addRecipeCategories(category(view, helper));
        }
    }

    private <R extends MachineRecipe> Category<R> category(RecipeView<R> view, IGuiHelper helper) {
        return new Category<>(view, type(view), helper);
    }

    @Override
    public void registerRecipes(IRecipeRegistration registration) {
        RecipeViews.ALL.forEach(view -> register(registration, view));
    }

    private <R extends MachineRecipe> void register(IRecipeRegistration registration, RecipeView<R> view) {
        registration.addRecipes(type(view), view.kind().all(Objects.requireNonNull(Minecraft.getInstance().level)));
    }

    @Override
    public void registerRecipeCatalysts(IRecipeCatalystRegistration registration) {
        for (RecipeView<?> view : RecipeViews.ALL) {
            //? if >=26.1 {
            /*registration.addCraftingStation(type(view), new ItemStack(view.machine().get()));
            *///?} else {
            registration.addRecipeCatalyst(new ItemStack(view.machine().get()), type(view));
            //?}
        }
    }

    @Override
    public void registerGuiHandlers(IGuiHandlerRegistration registration) {
        for (RecipeView<?> view : RecipeViews.ALL) {
            RecipeView.ClickArea area = view.clickArea();
            registration.addRecipeClickArea(area.screen(), area.x(), area.y(), area.width(), area.height(), type(view));
        }
    }

    /** The integrated block's slots come first in its menu, the player's follow. */
    @Override
    public void registerRecipeTransferHandlers(IRecipeTransferRegistration registration) {
        registration.addRecipeTransferHandler(IntegratedBlockContainerMenu.class, MachineMenus.INTEGRATED_BLOCK_CONTAINER.get(),
            type(RecipeViews.INTEGRATED), 0, 8, 8, 36);
    }

    private static final class Category<R extends MachineRecipe> implements IRecipeCategory<PlatformRecipes.Loaded<R>> {
        private final RecipeView<R> view;
        private final IDrawable icon;

        //? if <26.1 {
        private final RecipeType<PlatformRecipes.Loaded<R>> type;
        private final IDrawable background;

        private Category(RecipeView<R> view, RecipeType<PlatformRecipes.Loaded<R>> type, IGuiHelper helper) {
            this.view = view;
            this.type = type;
            this.icon = helper.createDrawableIngredient(VanillaTypes.ITEM_STACK, new ItemStack(view.machine().get()));
            this.background = helper.createDrawable(PlatformIdentifier.id(view.texture()), 0, 0, view.width(), view.height());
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
        public IDrawable getBackground() {
            return background;
        }

        @Override
        public void draw(PlatformRecipes.Loaded<R> recipe, IRecipeSlotsView slots, GuiGraphics graphics, double mouseX, double mouseY) {
            view.overlay().accept(recipe.recipe(), new Canvas(graphics, Minecraft.getInstance().font));
        }
        //?} else {
        /*private final IRecipeType<PlatformRecipes.Loaded<R>> type;

        private Category(RecipeView<R> view, IRecipeType<PlatformRecipes.Loaded<R>> type, IGuiHelper helper) {
            this.view = view;
            this.type = type;
            this.icon = helper.createDrawableIngredient(VanillaTypes.ITEM_STACK, new ItemStack(view.machine().get()));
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
        public int getWidth() {
            return view.width();
        }

        @Override
        public int getHeight() {
            return view.height();
        }

        @Override
        public void draw(PlatformRecipes.Loaded<R> recipe, IRecipeSlotsView slots, GuiGraphicsExtractor graphics, double mouseX, double mouseY) {
            Canvas canvas = new Canvas(graphics, Minecraft.getInstance().font);
            canvas.blit(view.texture(), 0, 0, 0, 0, view.width(), view.height());
            view.overlay().accept(recipe.recipe(), canvas);
        }
        *///?}

        @Override
        public Component getTitle() {
            return view.machine().get().getName();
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
        public void input(int x, int y, PlatformIngredient ingredient) {
            builder.addSlot(RecipeIngredientRole.INPUT, x, y).addItemStacks(ingredient.stacks());
        }

        @Override
        public void input(int x, int y, ItemStack stack) {
            builder.addSlot(RecipeIngredientRole.INPUT, x, y).addItemStacks(List.of(stack));
        }

        @Override
        public void output(int x, int y, ItemStack stack) {
            builder.addSlot(RecipeIngredientRole.OUTPUT, x, y).addItemStacks(List.of(stack));
        }

        @Override
        public void input(int x, int y, Fluid fluid) {
            fluid(RecipeIngredientRole.INPUT, x, y, fluid);
        }

        @Override
        public void output(int x, int y, Fluid fluid) {
            fluid(RecipeIngredientRole.OUTPUT, x, y, fluid);
        }

        private void fluid(RecipeIngredientRole role, int x, int y, Fluid fluid) {
            //? if >=26.1 {
            /*builder.addSlot(role, x, y).add(fluid, BLOCK_OF_FLUID);
            *///?} else {
            builder.addSlot(role, x, y).addFluidStack(fluid, BLOCK_OF_FLUID);
            //?}
        }
    }
}
