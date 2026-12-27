package com.tonywww.dustandash.content.illumiarm;

import com.tonywww.dustandash.content.illumiarm.client.ClientLight;
import com.tonywww.dustandash.content.illumiarm.client.IllumiarmClient;
import com.tonywww.dustandash.content.illumiarm.combat.Combat;
import com.tonywww.dustandash.platform.Platform;
import com.tonywww.dustandash.platform.illumiarm.PlatformIllumiarm;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/** An Illumiarm; its data file says what it can take. The use key is for skills, and with the sneak key for its parts. */
public final class IllumiarmItem extends PlatformIllumiarm {
    /** The actions of the model. */
    public static final String ATTACK = "attack";
    public static final String SKILL = "skill";
    public static final String BLOOM = "bloom";
    public static final String SWITCH = "switch";

    IllumiarmItem(Properties properties, String model, String texture) {
        super(properties, model, texture, ATTACK, SKILL, BLOOM, SWITCH);
    }

    @Override
    protected void press(Level level, Player player) {
        if (player instanceof ServerPlayer serverPlayer) {
            if (!player.isShiftKeyDown()) {
                Combat.pressSkill(serverPlayer);
            }
        } else if (Platform.isPhysicalClient()) {
            IllumiarmClient.press(player);
        }
    }

    @Override
    public Glow glow(ItemStack stack) {
        if (Platform.isPhysicalClient()) {
            return ClientLight.glow(stack);
        }
        return new Glow(-1, -1);
    }
}
