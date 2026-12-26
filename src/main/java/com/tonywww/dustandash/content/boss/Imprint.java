package com.tonywww.dustandash.content.boss;

import com.tonywww.dustandash.platform.PlatformRegistry;
import com.tonywww.dustandash.platform.data.PlatformNbt;
import com.tonywww.dustandash.platform.item.PlatformItem;
import com.tonywww.dustandash.platform.item.PlatformItemData;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;
import java.util.stream.IntStream;

/** What is left of the shape that someone has built for the boss: the same blocks, but all of them together no larger than one. */
public final class Imprint extends PlatformItem {
    public static final Supplier<Item> ITEM = PlatformRegistry.item("shape_imprint", Imprint::new, properties -> properties.stacksTo(1).fireResistant());
    private static final String SHAPE = "Shape";

    /** One of its blocks. */
    public record Piece(int x, int y, int z, BlockState block) {
    }

    private Imprint(Properties properties) {
        super(properties);
    }

    static void bootstrap() {
    }

    /** Lets an imprint have this shape; other items stay as they are. */
    static void shape(ItemStack stack, List<Piece> pieces) {
        if (stack.is(ITEM.get()) && !pieces.isEmpty()) {
            CompoundTag tag = PlatformItemData.getOrCreate(stack);
            tag.put(SHAPE, write(pieces));
            PlatformItemData.write(stack, tag);
        }
    }

    static List<Piece> shape(ItemStack stack, Level level) {
        return read(PlatformNbt.getCompound(PlatformItemData.getOrCreate(stack), SHAPE), level);
    }

    /** The kinds of blocks, and for each block x, y, z and its kind. */
    static CompoundTag write(List<Piece> pieces) {
        Map<BlockState, Integer> kinds = new LinkedHashMap<>();
        CompoundTag tag = new CompoundTag();
        tag.putIntArray("Blocks", pieces.stream().flatMapToInt(piece -> IntStream.of(piece.x, piece.y, piece.z,
            kinds.computeIfAbsent(piece.block, key -> kinds.size()))).toArray());
        ListTag palette = new ListTag();
        kinds.keySet().forEach(kind -> palette.add(NbtUtils.writeBlockState(kind)));
        tag.put("Kinds", palette);
        return tag;
    }

    static List<Piece> read(CompoundTag tag, Level level) {
        ListTag palette = PlatformNbt.getList(tag, "Kinds");
        List<BlockState> kinds = IntStream.range(0, palette.size()).mapToObj(i -> PlatformNbt.getBlockState(PlatformNbt.getCompound(palette, i), level)).toList();
        int[] blocks = PlatformNbt.getIntArray(tag, "Blocks");
        List<Piece> pieces = new ArrayList<>();
        for (int i = 0; i + 3 < blocks.length; i += 4) {
            if (blocks[i + 3] >= 0 && blocks[i + 3] < kinds.size()) {
                pieces.add(new Piece(blocks[i], blocks[i + 1], blocks[i + 2], kinds.get(blocks[i + 3])));
            }
        }
        return pieces;
    }

    /** It stands on top of a block, and looks at whoever has put it there. */
    @Override
    public InteractionResult useOn(UseOnContext context) {
        Level level = context.getLevel();
        Player player = context.getPlayer();
        ItemStack stack = context.getItemInHand();
        if (context.getClickedFace() != Direction.UP || player != null && !player.mayUseItemAt(context.getClickedPos().above(), Direction.UP, stack)) {
            return InteractionResult.PASS;
        }
        ImprintEntity imprint = new ImprintEntity(BossEntities.IMPRINT.get(), level);
        imprint.stand(stack, new Vec3(context.getClickedPos().getX() + 0.5, context.getClickLocation().y(), context.getClickedPos().getZ() + 0.5),
            Math.round(context.getRotation() / 45) * 45F);
        if (!level.noCollision(imprint) || !level.getEntitiesOfClass(ImprintEntity.class, imprint.getBoundingBox()).isEmpty()) {
            return InteractionResult.FAIL;
        }
        if (!level.isClientSide()) {
            level.addFreshEntity(imprint);
            imprint.sound(true);
            if (player == null || !player.getAbilities().instabuild) {
                stack.shrink(1);
            }
        }
        return InteractionResult.SUCCESS;
    }

    @Override
    public void appendTooltip(ItemStack stack, @Nullable Level level, List<Component> lines) {
        lines.add(Component.translatable("tooltip.dustandash.shape_imprint"));
    }
}
