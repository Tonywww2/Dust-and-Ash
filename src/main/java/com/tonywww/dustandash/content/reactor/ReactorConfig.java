package com.tonywww.dustandash.content.reactor;

import com.tonywww.dustandash.content.reactor.rules.ReactorRates;
import com.tonywww.dustandash.platform.PlatformConfig;
import com.tonywww.dustandash.platform.PlatformConfig.DoubleValue;
import com.tonywww.dustandash.platform.PlatformConfig.IntValue;
import com.tonywww.dustandash.platform.PlatformConfig.Section;

/** Options of the fission reactor. */
public final class ReactorConfig {
    public static final FissionReactor REACTOR = new FissionReactor(PlatformConfig.common().section("Machines", "Config for Dust and Ash")
        .section("Fission Reactor", "Fission Reactor related configs"));
    public static final Neutrons NEUTRONS = new Neutrons(PlatformConfig.common().section("Machines", "Config for Dust and Ash")
        .section("Neutrons", "Neutron Container related configs"));
    public static final Rays RAYS = new Rays(PlatformConfig.common().section("Machines", "Config for Dust and Ash")
        .section("Neutron Rays", "Death Ray, Neutron Ray Gun and the radioactivity they leave behind"));

    private ReactorConfig() {
    }

    static void bootstrap() {
    }

    /** What the reactor puts out. */
    public static final class FissionReactor {
        private final DoubleValue neutronRate;
        private final DoubleValue energyRate;
        private final DoubleValue minimumEfficiency;

        private FissionReactor(Section section) {
            this.neutronRate = section
                .comment("\nNeutrons per tick for every side of a fuel cell that sees the wall and every step of activity, at full efficiency. Range[0, 10000] Default: 10")
                .defineInRange("fissionReactorNeutronRate", ReactorRates.USUAL.neutrons(), 0d, 10000d);
            this.energyRate = section
                .comment("\nFE per tick for every cooling cell beside a fuel cell, with basic coolant at the ideal temperature. Range[0, 100000] Default: 2500")
                .defineInRange("fissionReactorEnergyRate", ReactorRates.USUAL.energy(), 0d, 100000d);
            this.minimumEfficiency = section
                .comment("\nThe efficiency a reactor keeps when it is much too hot or too cold. Range[0.01, 1] Default: 0.05")
                .defineInRange("fissionReactorMinimumEfficiency", ReactorRates.USUAL.minimumEfficiency(), 0.01d, 1d);
        }

        public ReactorRates rates() {
            return new ReactorRates(neutronRate.get(), energyRate.get(), minimumEfficiency.get());
        }
    }

    /** How long neutrons last outside the reactor. */
    public static final class Neutrons {
        private final DoubleValue halfLife;
        private final DoubleValue halfLifeInLight;

        private Neutrons(Section section) {
            this.halfLife = section
                .comment("\nMinutes until half of the neutrons in a Neutron Container have decayed. 0 stops the decay. Range[0, 100000] Default: 10")
                .defineInRange("neutronHalfLife", 10d, 0d, 100000d);
            this.halfLifeInLight = section
                .comment("\nMinutes until half of the neutrons in a Light Neutron Container have decayed. 0 stops the decay. Range[0, 100000] Default: 100")
                .defineInRange("neutronHalfLifeInLight", 100d, 0d, 100000d);
        }

        public double halfLife() {
            return halfLife.get();
        }

        public double halfLifeInLight() {
            return halfLifeInLight.get();
        }
    }

    /** What a ray of neutrons does to whatever it goes through. Every amount is for one strike; there are two in a second. */
    public static final class Rays {
        private final DoubleValue deathRayDamage;
        private final DoubleValue deathRayHealth;
        private final DoubleValue deathRayMost;
        private final DoubleValue gunDamage;
        private final DoubleValue gunHealth;
        private final IntValue gunCapacity;
        private final IntValue gunPlugins;
        private final DoubleValue gunSaving;
        private final DoubleValue gunActivation;
        private final DoubleValue itemShare;
        private final DoubleValue activation;
        private final DoubleValue mekanismDose;
        private final DoubleValue nuclearCraftDose;
        private final DoubleValue radiationDamage;
        private final DoubleValue radiationHealing;

        private Rays(Section section) {
            this.deathRayDamage = section
                .comment("\nDamage of the Death Ray for every 64 neutrons per tick. Range[0, 1000] Default: 1")
                .defineInRange("deathRayDamage", 1d, 0d, 1000d);
            this.deathRayHealth = section
                .comment("\nThe same as a share of the health the target has left. Range[0, 1] Default: 0.005")
                .defineInRange("deathRayHealthShare", 0.005d, 0d, 1d);
            this.deathRayMost = section
                .comment("\nHow many times 64 neutrons per tick count at most. Range[1, 1024] Default: 20")
                .defineInRange("deathRayMaximum", 20d, 1d, 1024d);
            this.gunDamage = section
                .comment("\nDamage of the Neutron Ray Gun. Range[0, 1000] Default: 5")
                .defineInRange("rayGunDamage", 5d, 0d, 1000d);
            this.gunHealth = section
                .comment("\nThe same as a share of the health the target has left. Range[0, 1] Default: 0.025")
                .defineInRange("rayGunHealthShare", 0.025d, 0d, 1d);
            this.gunCapacity = section
                .comment("\nNeutrons in a full Neutron Ray Gun. A strike takes 1280. Range[1280, 67108864] Default: 128000")
                .defineInRange("rayGunCapacity", 128_000, 1280, 1 << 26);
            this.gunPlugins = section
                .comment("\nHow many plugins a Neutron Ray Gun holds. Range[0, 6] Default: 2")
                .defineInRange("rayGunPlugins", 2, 0, 6);
            this.gunSaving = section
                .comment("\nThe share of the neutrons a strike still takes with a Beam Collimator. Range[0, 1] Default: 0.5")
                .defineInRange("rayGunCollimatorShare", 0.5d, 0d, 1d);
            this.gunActivation = section
                .comment("\nHow many times as radioactive the ray makes its targets with an Activation Amplifier. Range[1, 1000] Default: 4")
                .defineInRange("rayGunAmplifierFactor", 4d, 1d, 1000d);
            this.itemShare = section
                .comment("\nThe share of the neutrons that a dropped item in the ray absorbs. Range[0, 1] Default: 0.05")
                .defineInRange("rayItemShare", 0.05d, 0d, 1d);
            this.activation = section
                .comment("\nSeconds of radioactivity for every 1280 neutrons, without another mod that handles radiation. 0 turns it off. Range[0, 3600] Default: 10")
                .defineInRange("radioactivitySeconds", 10d, 0d, 3600d);
            this.mekanismDose = section
                .comment("\nThe dose for every 1280 neutrons if Mekanism handles radiation, in sieverts. Range[0, 1000] Default: 0.001")
                .defineInRange("radioactivityMekanismDose", 0.001d, 0d, 1000d);
            this.nuclearCraftDose = section
                .comment("\nThe dose for every 1280 neutrons if NuclearCraft handles radiation, in sieverts. Range[0, 1000] Default: 0.05")
                .defineInRange("radioactivityNuclearCraftDose", 0.05d, 0d, 1000d);
            this.radiationDamage = section
                .comment("\nDamage of the mod's own radioactivity, every three seconds. Range[0, 1000] Default: 1")
                .defineInRange("radioactivityDamage", 1d, 0d, 1000d);
            this.radiationHealing = section
                .comment("\nThe share of healing that still works on whoever is radioactive. Range[0, 1] Default: 0.5")
                .defineInRange("radioactivityHealingShare", 0.5d, 0d, 1d);
        }

        public double deathRayDamage() {
            return deathRayDamage.get();
        }

        public double deathRayHealth() {
            return deathRayHealth.get();
        }

        public double deathRayMost() {
            return deathRayMost.get();
        }

        public double gunDamage() {
            return gunDamage.get();
        }

        public double gunHealth() {
            return gunHealth.get();
        }

        public int gunCapacity() {
            return gunCapacity.get();
        }

        public int gunPlugins() {
            return gunPlugins.get();
        }

        public double gunSaving() {
            return gunSaving.get();
        }

        public double gunActivation() {
            return gunActivation.get();
        }

        public double itemShare() {
            return itemShare.get();
        }

        public double activation() {
            return activation.get();
        }

        public double mekanismDose() {
            return mekanismDose.get();
        }

        public double nuclearCraftDose() {
            return nuclearCraftDose.get();
        }

        public double radiationDamage() {
            return radiationDamage.get();
        }

        public double radiationHealing() {
            return radiationHealing.get();
        }
    }
}
