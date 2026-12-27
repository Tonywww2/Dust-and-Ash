package com.tonywww.dustandash.platform.dev;

import com.mojang.authlib.GameProfile;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
//? if forge {
import net.minecraftforge.common.util.FakePlayerFactory;
//?} else {
/*import net.neoforged.neoforge.common.util.FakePlayerFactory;
*///?}

import java.util.UUID;

/** Players for tests. */
public final class PlatformTestPlayers {
    private PlatformTestPlayers() {
    }

    /** A player of their own, without a client, who can act at {@code pos} but is on no list of the world: other tests do not see them. */
    public static ServerPlayer unseen(ServerLevel level, BlockPos pos) {
        ServerPlayer player = FakePlayerFactory.get(level, new GameProfile(UUID.randomUUID(), "unseen"));
        player.setPos(pos.getX() + 0.5D, pos.getY(), pos.getZ() + 0.5D);
        return player;
    }
}
