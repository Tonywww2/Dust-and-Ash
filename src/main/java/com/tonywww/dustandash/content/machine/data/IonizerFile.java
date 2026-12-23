package com.tonywww.dustandash.content.machine.data;

import com.google.gson.JsonObject;
import com.tonywww.dustandash.platform.item.PlatformBlocks;
import net.minecraft.world.level.block.Block;

import java.util.function.Supplier;

/** A recipe file of the ionizer: five ingredients, four outputs, and a block below that changes into another. */
public final class IonizerFile extends SeparationFile<IonizerFile> {
    private final String inputBlock;
    private final String outputBlock;
    private int electrons;
    private int ticks;
    private boolean costElectrodes;

    private IonizerFile(Block inputBlock, Block outputBlock) {
        super("dustandash:ionizer", 5, 4);
        this.inputBlock = PlatformBlocks.id(inputBlock);
        this.outputBlock = PlatformBlocks.id(outputBlock);
    }

    /** The block below the machine before and after. */
    public static IonizerFile ionize(Block from, Block to) {
        return new IonizerFile(from, to);
    }

    public static IonizerFile ionize(Block from, Supplier<Block> to) {
        return new IonizerFile(from, to.get());
    }

    public static IonizerFile ionize(Supplier<Block> from, Block to) {
        return new IonizerFile(from.get(), to);
    }

    public static IonizerFile ionize(Supplier<Block> from, Supplier<Block> to) {
        return new IonizerFile(from.get(), to.get());
    }

    public IonizerFile electrons(int electrons) {
        this.electrons = electrons;
        return this;
    }

    public IonizerFile ticks(int ticks) {
        this.ticks = ticks;
        return this;
    }

    /** The two electrodes are used up as well. */
    public IonizerFile costElectrodes() {
        this.costElectrodes = true;
        return this;
    }

    @Override
    protected IonizerFile self() {
        return this;
    }

    @Override
    protected void describe(JsonObject json) {
        super.describe(json);
        json.addProperty("inputBlock", inputBlock);
        json.addProperty("outputBlock", outputBlock);
        json.addProperty("cost", electrons);
        json.addProperty("tick", ticks);
        json.addProperty("costElectrodes", costElectrodes);
    }
}
