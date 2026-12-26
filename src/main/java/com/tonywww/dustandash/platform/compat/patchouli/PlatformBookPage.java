package com.tonywww.dustandash.platform.compat.patchouli;

import com.tonywww.dustandash.platform.client.gui.Canvas;
import org.jetbrains.annotations.Nullable;
//? if <26.4 {
import com.tonywww.dustandash.platform.PlatformIdentifier;
import net.minecraft.client.Minecraft;
import vazkii.patchouli.api.IComponentRenderContext;
import vazkii.patchouli.api.ICustomComponent;
import vazkii.patchouli.api.IVariable;
import vazkii.patchouli.client.book.gui.GuiBook;
import vazkii.patchouli.client.book.gui.GuiBookEntry;

import java.util.function.UnaryOperator;
//?}
//? if neoforge && <26.4 {
/*import net.minecraft.core.HolderLookup;
*///?}
//? if >=26.1 && <26.4 {
/*import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.input.MouseButtonEvent;
*///?}
//? if <26.1 {
import net.minecraft.client.gui.GuiGraphics;
//?}

/**
 * A page of a guide book that the mod draws itself. The template in the book's files names the class and says which {@code page} it is;
 * all places count from the upper left corner of the page.
 */
public abstract class PlatformBookPage /*? if <26.4 {*/ implements ICustomComponent /*?}*/ {
    /** Set by Patchouli. */
    private String page = "";
    private transient boolean right;
    private transient long opened;

    protected abstract void draw(Canvas canvas, String page, int mouseX, int mouseY, boolean right, long opened);

    /** @return the path of the entry whose end is to be opened, or null */
    @Nullable
    protected abstract String click(String page, int mouseX, int mouseY, boolean right);

    //? if <26.4 {
    @Override
    public void build(int x, int y, int number) {
        right = number % 2 == 1;
    }

    @Override
    public void onDisplayed(IComponentRenderContext context) {
        opened = System.nanoTime();
    }

    /** Patchouli takes away where the page is in the book, but not where the book is on the screen. */
    private static int x(IComponentRenderContext context, double mouseX) {
        return (int) (context.getGui() instanceof GuiBook gui ? gui.getRelativeX(mouseX) : mouseX);
    }

    private static int y(IComponentRenderContext context, double mouseY) {
        return (int) (context.getGui() instanceof GuiBook gui ? gui.getRelativeY(mouseY) : mouseY);
    }

    private boolean click(IComponentRenderContext context, double mouseX, double mouseY, int button) {
        String entry = button == 0 ? click(page, x(context, mouseX), y(context, mouseY), right) : null;
        if (entry != null && context.getGui() instanceof GuiBookEntry gui) {
            var id = PlatformIdentifier.id(entry);
            // Two pages are one spread, and it is the spreads that are counted here.
            context.navigateToEntry(id, gui.book.getContents().entries.get(id).getPages().size() / 2 - 1, true);
        }
        return entry != null;
    }
    //?}

    //? if forge {
    @Override
    public void onVariablesAvailable(UnaryOperator<IVariable> variables) {
        page = variables.apply(IVariable.wrap(page)).asString();
    }
    //?}

    //? if neoforge && <26.4 {
    /*@Override
    public void onVariablesAvailable(UnaryOperator<IVariable> variables, HolderLookup.Provider registries) {
        page = variables.apply(IVariable.wrap(page)).asString();
    }
    *///?}

    //? if <26.1 {
    @Override
    public void render(GuiGraphics graphics, IComponentRenderContext context, float partialTick, int mouseX, int mouseY) {
        draw(new Canvas(graphics, Minecraft.getInstance().font), page, x(context, mouseX), y(context, mouseY), right, opened);
    }

    @Override
    public boolean mouseClicked(IComponentRenderContext context, double mouseX, double mouseY, int button) {
        return click(context, mouseX, mouseY, button);
    }
    //?}

    //? if >=26.1 && <26.4 {
    /*@Override
    public void extractRenderState(GuiGraphicsExtractor graphics, IComponentRenderContext context, float partialTick, int mouseX, int mouseY) {
        draw(new Canvas(graphics, Minecraft.getInstance().font), page, x(context, mouseX), y(context, mouseY), right, opened);
    }

    @Override
    public boolean mouseClicked(IComponentRenderContext context, MouseButtonEvent event, boolean doubleClick) {
        return click(context, event.x(), event.y(), event.button());
    }
    *///?}
}
