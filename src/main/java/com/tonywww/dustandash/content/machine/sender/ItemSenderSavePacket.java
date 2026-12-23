package com.tonywww.dustandash.content.machine.sender;

import com.tonywww.dustandash.core.ModInfo;
import com.tonywww.dustandash.platform.network.PlatformNetwork;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;

/** The player saved the target slots on the screen of an item sender. */
public record ItemSenderSavePacket(BlockPos pos, byte[] targetSlots) {
    public static final PlatformNetwork.Message<ItemSenderSavePacket> MESSAGE = PlatformNetwork.toServer(
        "settings", ItemSenderSavePacket.class, ItemSenderSavePacket::write, ItemSenderSavePacket::read, ItemSenderSavePacket::apply);

    /** Declares the message. The order in which the modules do this is part of the network format. */
    public static void bootstrap() {
    }

    private static ItemSenderSavePacket read(FriendlyByteBuf buffer) {
        return new ItemSenderSavePacket(buffer.readBlockPos(), buffer.readByteArray(ItemSenderEntity.TARGET_SLOT_COUNT));
    }

    private void write(FriendlyByteBuf buffer) {
        buffer.writeBlockPos(pos);
        buffer.writeByteArray(targetSlots);
    }

    /** Only the sender whose menu the player has open can be changed. */
    private void apply(ServerPlayer player) {
        if (targetSlots.length != ItemSenderEntity.TARGET_SLOT_COUNT) {
            ModInfo.LOGGER.warn("Rejected malformed item sender settings packet");
            return;
        }
        if (!(player.containerMenu instanceof ItemSenderContainerMenu menu)
                || !menu.stillValid(player)
                || !menu.getTileEntity().getBlockPos().equals(pos)) {
            ModInfo.LOGGER.warn("Rejected item sender settings packet from {} for {}", player.getScoreboardName(), pos);
            return;
        }
        ItemSenderEntity sender = menu.getTileEntity();
        if (player.level().getBlockEntity(pos) == sender) {
            sender.setTargetSlots(targetSlots);
        }
    }
}
