package com.tonywww.dustandash.content.machine;

import com.tonywww.dustandash.platform.PlatformConfig;
import com.tonywww.dustandash.platform.PlatformConfig.DoubleValue;
import com.tonywww.dustandash.platform.PlatformConfig.IntValue;
import com.tonywww.dustandash.platform.PlatformConfig.Section;

/** Options of the machines. */
public final class MachineConfig {
    public static final Machines MACHINES = new Machines(PlatformConfig.common().section("Machines", "Config for Dust and Ash"));

    private MachineConfig() {
    }

    static void bootstrap() {
    }

    /** How fast the machines work. */
    public static final class Machines {
        public final DoubleValue ashCollectorChancePerWorkingTick;
        public final IntValue centrifugeProgressPerTick;
        public final DoubleValue ionizerProgressPerTick;

        private Machines(Section section) {
            this.ashCollectorChancePerWorkingTick = section
                .comment("\nThe chance of getting an ash in every working tick. Range(0, 1] Default: 0.004")
                .defineInRange("ashCollectorChancePerWorkingTick", 0.004d, 0d, 1d);
            this.centrifugeProgressPerTick = section
                .comment("\nThe progress added per random tick. Range[0, 100] Default: 4")
                .defineInRange("centrifugeProgressPerTick", 4, 0, 100);
            this.ionizerProgressPerTick = section
                .comment("\nThe progress added per random tick. Range[0, 100] Default: 1")
                .defineInRange("ionizerProgressPerTick", 1d, 0d, 100d);
        }
    }
}
