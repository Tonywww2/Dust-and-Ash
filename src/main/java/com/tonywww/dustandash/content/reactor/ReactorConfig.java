package com.tonywww.dustandash.content.reactor;

import com.tonywww.dustandash.platform.PlatformConfig;
import com.tonywww.dustandash.platform.PlatformConfig.DoubleValue;
import com.tonywww.dustandash.platform.PlatformConfig.Section;

/** Options of the fission reactor. */
public final class ReactorConfig {
    public static final FissionReactor REACTOR = new FissionReactor(PlatformConfig.common().section("Machines", "Config for Dust and Ash")
        .section("Fission Reactor", "Fission Reactor related configs"));

    private ReactorConfig() {
    }

    static void bootstrap() {
    }

    /** Efficiency, heat and energy of the reactor. */
    public static final class FissionReactor {
        public final DoubleValue minimumEfficiency;
        public final DoubleValue maximumEfficiency;
        public final DoubleValue efficiencyMultiplier;
        public final DoubleValue neutronToEnergyRatio;
        public final DoubleValue idealHeatRate;

        private FissionReactor(Section section) {
            this.minimumEfficiency = section
                .comment("\nThe Minimum Efficiency of Fission Reactor. Range[0.1, 1000000] Default: 1")
                .defineInRange("fissionReactorMinEfficiency", 1d, 0.1d, 1000000d);
            this.maximumEfficiency = section
                .comment("\nThe Maximum Efficiency of Fission Reactor. Range[0.1, 1000000] Default: 14")
                .defineInRange("fissionReactorMaxEfficiency", 14d, 0.1d, 1000000d);
            this.efficiencyMultiplier = section
                .comment("\nThe Efficiency Multiplayer of Fission Reactor. Range[0.1, 1000000] Default: 10")
                .defineInRange("fissionReactorEfficiencyMultiplayer", 10d, 0.1d, 1000000d);
            this.neutronToEnergyRatio = section
                .comment("\nThe Neutron To EnergyRatio of Fission Reactor. Range[0.1, 1000000] Default: 75")
                .defineInRange("fissionReactorNeutronToEnergyRatio", 75d, 0.1d, 1000000d);
            this.idealHeatRate = section
                .comment("\nThe Ideal Heat Rate of Fission Reactor. Range[0.1, 2] Default: 0.75")
                .defineInRange("fissionReactorIdealHeatRate", 0.75d, 0.1d, 2d);
        }
    }
}
