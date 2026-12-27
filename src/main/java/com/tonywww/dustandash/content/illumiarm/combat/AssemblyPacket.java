package com.tonywww.dustandash.content.illumiarm.combat;

import com.tonywww.dustandash.content.illumiarm.IllumiarmSounds;
import com.tonywww.dustandash.content.illumiarm.Loadout;
import com.tonywww.dustandash.content.illumiarm.part.Part;
import com.tonywww.dustandash.content.illumiarm.part.Parts;
import com.tonywww.dustandash.platform.item.PlatformItems;
import com.tonywww.dustandash.platform.network.PlatformNetwork;
import com.tonywww.dustandash.platform.player.PlatformPlayers;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import org.jetbrains.annotations.Nullable;

/**
 * The player puts something on the Illumiarm in the main hand, or takes something off.
 *
 * @param kind the kind of what is taken off, or null to put something on
 * @param slot the place in the inventory of what is put on, or which of its kind is taken off
 */
public record AssemblyPacket(@Nullable Part.Kind kind, int slot) {
    public static final PlatformNetwork.Message<AssemblyPacket> MESSAGE = PlatformNetwork.toServer("illumiarm_assembly", AssemblyPacket.class,
        AssemblyPacket::write, AssemblyPacket::read, (packet, player) -> packet.apply(player));

    public static void bootstrap() {
    }

    private static AssemblyPacket read(FriendlyByteBuf buffer) {
        return new AssemblyPacket(buffer.readBoolean() ? buffer.readEnum(Part.Kind.class) : null, buffer.readVarInt());
    }

    private void write(FriendlyByteBuf buffer) {
        buffer.writeBoolean(kind != null);
        if (kind != null) {
            buffer.writeEnum(kind);
        }
        buffer.writeVarInt(slot);
    }

    /** The items that a player may put on: plain ones, because nothing else of them would be kept. */
    @Nullable
    public static Part part(ItemStack stack, Parts parts) {
        Part part = stack.isEmpty() || !PlatformItems.sameStack(stack, new ItemStack(stack.getItem())) ? null : parts.of(stack.getItem());
        return part == null || Parts.kind(part) == Part.Kind.BODY ? null : part;
    }

    public void apply(ServerPlayer player) {
        Fighter fighter = Combat.fighter(player);
        if (fighter == null || player.isSpectator() || !player.isAlive()) {
            return;
        }
        Loadout.Change change;
        if (kind == null) {
            Parts parts = Parts.of(player.level());
            ItemStack added = slot < 0 || slot >= player.getInventory().getContainerSize() ? ItemStack.EMPTY : player.getInventory().getItem(slot);
            Part part = part(added, parts);
            if (part == null) {
                return;
            }
            change = fighter.parts().with(part, added.getItem(), parts);
            if (change.problem() != null) {
                PlatformPlayers.showOverlayMessage(player, Component.translatable("illumiarm.dustandash.problem." + change.problem().key()));
                return;
            }
            // Also in creative mode: otherwise taking it off again would make another one.
            added.shrink(1);
            PlatformPlayers.award(player, "illumiarm_assembled", "assembled");
        } else {
            change = fighter.parts().without(kind, slot);
            if (change == null) {
                return;
            }
        }
        Loadout.write(fighter.illumiarm(), change.build());
        ItemStack removed = Loadout.item(change.removed());
        if (!removed.isEmpty() && !player.getInventory().add(removed)) {
            Block.popResource(player.level(), player.blockPosition(), removed);
        }
        fighter.assembled();
        fighter.sound(IllumiarmSounds.SWITCH, 0.5, 1.3);
    }
}
