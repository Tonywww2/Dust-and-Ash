package com.tonywww.dustandash.content.illumiarm.client;

import com.mojang.blaze3d.platform.InputConstants;
import com.tonywww.dustandash.content.illumiarm.IllumiarmItem;
import com.tonywww.dustandash.content.illumiarm.combat.InputPacket;
import com.tonywww.dustandash.platform.client.PlatformKeys;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;

/** Tells the server what the player does with the keys while they hold an Illumiarm. */
final class IllumiarmKeys {
    static final PlatformKeys.Key SWITCH = PlatformKeys.add("illumiarm_switch", InputConstants.KEY_R);
    static final PlatformKeys.Key BLOOM = PlatformKeys.add("illumiarm_bloom", InputConstants.KEY_V);

    private static boolean attack;
    private static boolean skill;

    private IllumiarmKeys() {
    }

    static void bootstrap() {
        PlatformKeys.takeAttack(stack -> stack.getItem() instanceof IllumiarmItem);
        PlatformKeys.onTickEnd(IllumiarmKeys::tick);
    }

    /** The use key went down; the server sees that by itself. */
    static void useSkill() {
        skill = true;
    }

    private static void tick() {
        LocalPlayer player = Minecraft.getInstance().player;
        boolean holds = player != null && !player.isSpectator() && player.getMainHandItem().getItem() instanceof IllumiarmItem;
        boolean attacks = holds && PlatformKeys.isAttackDown();
        if (attacks != attack) {
            attack = attacks;
            send(holds, attacks ? InputPacket.Kind.ATTACK_DOWN : InputPacket.Kind.ATTACK_UP);
        }
        if (skill && !(holds && PlatformKeys.isUseDown())) {
            skill = false;
            send(holds, InputPacket.Kind.SKILL_UP);
        }
        while (SWITCH.wasPressed()) {
            send(holds, InputPacket.Kind.SWITCH);
        }
        while (BLOOM.wasPressed()) {
            send(holds, InputPacket.Kind.BLOOM);
        }
        ClientLight.tick();
    }

    /** The server forgets the keys by itself when the hand holds something else. */
    private static void send(boolean holds, InputPacket.Kind kind) {
        if (holds) {
            InputPacket.send(kind);
        }
    }
}
