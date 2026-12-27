package com.tonywww.dustandash.content.illumiarm;

import com.google.gson.JsonObject;
import com.tonywww.dustandash.content.illumiarm.rules.LightState;
import com.tonywww.dustandash.platform.PlatformConfig;
import com.tonywww.dustandash.platform.PlatformConfig.BooleanValue;
import com.tonywww.dustandash.platform.PlatformConfig.DoubleValue;
import com.tonywww.dustandash.platform.PlatformConfig.IntValue;
import com.tonywww.dustandash.platform.PlatformConfig.Section;
import net.minecraft.util.GsonHelper;

/**
 * What holds for all Illumiarms. The numbers of a single part are in its file, see {@code docs/ILLUMIARM.md}.
 */
public final class IllumiarmConfig {
    private static final Section SECTION = PlatformConfig.common().section("Illumiarm",
        "Rules for all Illumiarms. The numbers of a single part are in the data pack, data/dustandash/illumiarm");
    public static final DamageOptions DAMAGE = new DamageOptions(SECTION);
    public static final LightOptions LIGHT = new LightOptions(SECTION);
    public static final RadianceOptions RADIANCE = new RadianceOptions(SECTION);
    public static final BloomOptions BLOOM = new BloomOptions(SECTION);

    private IllumiarmConfig() {
    }

    static void bootstrap() {
    }

    /** How much Illumiarms do, and the limits of that. */
    public static final class DamageOptions {
        public final DoubleValue multiplier;
        public final DoubleValue imbaMultiplier;
        public final DoubleValue players;
        public final DoubleValue group;
        public final DoubleValue bossBloom;
        public final DoubleValue sideBeams;

        private DamageOptions(Section section) {
            multiplier = section
                .comment("\nMultiplies all damage of Illumiarms. Range[0, 100] Default: 1")
                .defineInRange("illumiarmDamageMultiplier", 1d, 0d, 100d);
            imbaMultiplier = section
                .comment("\nMultiplies it once more while imbaMode is on. Range[0, 100] Default: 2")
                .defineInRange("illumiarmImbaMultiplier", 2d, 0d, 100d);
            players = section
                .comment("\nMultiplies the damage against players. Range[0, 100] Default: 0.6")
                .defineInRange("illumiarmPlayerDamage", 0.6d, 0d, 100d);
            group = section
                .comment("\nOne attack does not do more to all of its targets together than this many times what it does to one. Range[1, 1000] Default: 2.5")
                .defineInRange("illumiarmGroupLimit", 2.5d, 1d, 1000d);
            bossBloom = section
                .comment("\nThe part of its maximum health that one bloom can take from a boss. Range[0, 1] Default: 0.1")
                .defineInRange("illumiarmBossBloomLimit", 0.1d, 0d, 1d);
            sideBeams = section
                .comment("\nIf several beams of an attack hit the same target, all but the strongest do this part of their damage. Range[0, 1] Default: 0.25")
                .defineInRange("illumiarmSideBeams", 0.25d, 0d, 1d);
        }
    }

    /** Where light comes from. */
    public static final class LightOptions {
        public final DoubleValue gain;
        public final IntValue idleAfter;
        public final DoubleValue idleGain;
        public final BooleanValue emptiesInFight;

        private LightOptions(Section section) {
            gain = section
                .comment("\nMultiplies the light that hits bring back. Range[0, 100] Default: 1")
                .defineInRange("illumiarmLightGain", 1d, 0d, 100d);
            idleAfter = section
                .comment("\nHow long a fight has to be over until light comes back by itself, in Tick. Range[0, 12000] Default: 100")
                .defineInRange("illumiarmIdleAfter", 100, 0, 12000);
            idleGain = section
                .comment("\nHow much light then comes back every second. Range[0, 10000] Default: 5")
                .defineInRange("illumiarmIdleLight", 5d, 0d, 10000d);
            emptiesInFight = section
                .comment("\nWhether changing parts during a fight takes all light. Default: true")
                .define("illumiarmEmptiesInFight", true);
        }
    }

    /** The price of too much light. */
    public static final class RadianceOptions {
        public final BooleanValue enabled;
        public final DoubleValue rise;
        public final IntValue fallAfter;
        public final DoubleValue fall;
        public final DoubleValue middle;
        public final DoubleValue top;
        public final DoubleValue skillBonus;
        public final DoubleValue hurtBonus;
        public final IntValue overexposed;

        private RadianceOptions(Section section) {
            enabled = section
                .comment("\nWhether skills make radiance rise. Default: true")
                .define("illumiarmRadiance", true);
            rise = section
                .comment("\nHow much radiance each light that a skill uses gives. Range[0, 100] Default: 1")
                .defineInRange("illumiarmRadianceRise", 1d, 0d, 100d);
            fallAfter = section
                .comment("\nHow long after a skill radiance begins to fall, in Tick. Range[0, 12000] Default: 20")
                .defineInRange("illumiarmRadianceFallAfter", 20, 0, 12000);
            fall = section
                .comment("\nHow much it then falls every second. Range[0, 10000] Default: 8")
                .defineInRange("illumiarmRadianceFall", 8d, 0d, 10000d);
            middle = section
                .comment("\nFrom this radiance on skills do more, and the player suffers more. Range[0, 100] Default: 50")
                .defineInRange("illumiarmRadianceMiddle", 50d, 0d, 100d);
            top = section
                .comment("\nFrom this radiance on there are no skills for a while. Range[1, 100] Default: 100")
                .defineInRange("illumiarmRadianceTop", 100d, 1d, 100d);
            skillBonus = section
                .comment("\nHow much more skills do from the middle on; 0.15 is 15%. Range[0, 100] Default: 0.15")
                .defineInRange("illumiarmRadianceSkillBonus", 0.15d, 0d, 100d);
            hurtBonus = section
                .comment("\nHow much more damage the player takes from the middle on; 0.25 is 25%. Range[0, 100] Default: 0.25")
                .defineInRange("illumiarmRadianceHurtBonus", 0.25d, 0d, 100d);
            overexposed = section
                .comment("\nFor how long there are no skills once the top is reached, in Tick. Range[0, 12000] Default: 40")
                .defineInRange("illumiarmOverexposed", 40, 0, 12000);
        }
    }

    /** Blooms and the combo. */
    public static final class BloomOptions {
        public final IntValue cells;
        public final IntValue cellEvery;
        public final IntValue afterSwitch;
        public final IntValue comboLasts;

        private BloomOptions(Section section) {
            cells = section
                .comment("\nHow many cells a bloom takes. Range[1, 20] Default: 5")
                .defineInRange("illumiarmBloomCells", 5, 1, 20);
            cellEvery = section
                .comment("\nThe least time between two cells, in Tick. Range[0, 12000] Default: 40")
                .defineInRange("illumiarmBloomCellEvery", 40, 0, 12000);
            afterSwitch = section
                .comment("\nHow long after a change of form a hit still fills a cell, in Tick. Range[0, 12000] Default: 40")
                .defineInRange("illumiarmBloomAfterSwitch", 40, 0, 12000);
            comboLasts = section
                .comment("\nHow long after the last hit the combo is lost, in Tick. Range[1, 12000] Default: 60")
                .defineInRange("illumiarmComboLasts", 60, 1, 12000);
        }
    }

    public static LightState.Rules rules() {
        return new LightState.Rules(LIGHT.gain.get(), LIGHT.idleAfter.get(), LIGHT.idleGain.get(), RADIANCE.enabled.get(), RADIANCE.rise.get(),
            RADIANCE.fallAfter.get(), RADIANCE.fall.get(), RADIANCE.middle.get(), RADIANCE.top.get(), RADIANCE.skillBonus.get(), RADIANCE.hurtBonus.get(),
            RADIANCE.overexposed.get(), BLOOM.cells.get(), BLOOM.cellEvery.get(), BLOOM.afterSwitch.get(), BLOOM.comboLasts.get());
    }

    /**
     * What a client has to know of the server's options, to draw and to explain with them.
     *
     * @param damage multiplies all damage
     */
    public record Shared(double damage, int cells, boolean radiance, double middle, double top) {
        public static final Shared USUAL = new Shared(1, 5, true, 50, 100);

        public static Shared now() {
            return new Shared(damageMultiplier(), BLOOM.cells.get(), RADIANCE.enabled.get(), RADIANCE.middle.get(), RADIANCE.top.get());
        }

        public JsonObject write() {
            JsonObject json = new JsonObject();
            json.addProperty("damage", damage);
            json.addProperty("cells", cells);
            json.addProperty("radiance", radiance);
            json.addProperty("middle", middle);
            json.addProperty("top", top);
            return json;
        }

        public static Shared read(JsonObject json) {
            return new Shared(GsonHelper.getAsDouble(json, "damage"), GsonHelper.getAsInt(json, "cells"), GsonHelper.getAsBoolean(json, "radiance"),
                GsonHelper.getAsDouble(json, "middle"), GsonHelper.getAsDouble(json, "top"));
        }
    }

    /** What all damage is multiplied by at the moment. */
    public static double damageMultiplier() {
        return DAMAGE.multiplier.get() * (Illumiarm.isImba() ? DAMAGE.imbaMultiplier.get() : 1);
    }
}
