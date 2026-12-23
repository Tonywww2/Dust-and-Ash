package com.tonywww.dustandash.content.world;

import com.tonywww.dustandash.platform.PlatformConfig;
import com.tonywww.dustandash.platform.PlatformConfig.DoubleValue;
import com.tonywww.dustandash.platform.PlatformConfig.IntValue;
import com.tonywww.dustandash.platform.PlatformConfig.Section;

/** Options of the dust source and the vacuums. */
public final class WorldConfig {
    public static final Dust DUST = new Dust(PlatformConfig.common().section("Machines", "Config for Dust and Ash"));
    public static final Vacuums VACUUMS = new Vacuums(PlatformConfig.common().section("Tools & Weapons", "Tools & Weapons"));

    private WorldConfig() {
    }

    static void bootstrap() {
    }

    /** How dust settles below a dust source. */
    public static final class Dust {
        public final DoubleValue dustSourceChancePerTick;
        public final DoubleValue dustSourceChancePerBlock;
        public final IntValue dustSourceHeight;
        public final IntValue dustSourceRadius;

        private Dust(Section section) {
            this.dustSourceChancePerTick = section
                .comment("\nThe chance of active a dust generating cycle per tick. Range[0, 1] Default: 0.4")
                .defineInRange("dustSourceChancePerTick", 0.4d, 0d, 1d);
            this.dustSourceChancePerBlock = section
                .comment("\nThe chance of generate a dust per block. Range[0, 1] Default: 0.4")
                .defineInRange("dustSourceChancePerBlock", 0.4d, 0d, 1d);
            this.dustSourceHeight = section
                .comment("\nThe distance of checking below the Dust Source. Range[1, 20] Default: 5")
                .defineInRange("dustSourceHeight", 5, 1, 20);
            this.dustSourceRadius = section
                .comment("\nThe radius of checking below the Dust Source. Range[1, 20] Default: 3")
                .defineInRange("dustSourceRadius", 3, 1, 20);
        }
    }

    /** How often the vacuums succeed and what they use up. */
    public static final class Vacuums {
        public final DoubleValue handVacuumSuccessRate;
        public final DoubleValue ironVacuumConsumeRate;

        private Vacuums(Section section) {
            this.handVacuumSuccessRate = section
                .comment("\nThe chance of success per use. Range[0, 1] Default: 0.55")
                .defineInRange("handVacuumSuccessRate", 0.55d, 0d, 1d);
            this.ironVacuumConsumeRate = section
                .comment("\nThe chance of consume a fuel per use. Range[0, 1] Default: 0.35")
                .defineInRange("ironVacuumConsumeRate", 0.35d, 0d, 1d);
        }
    }
}
