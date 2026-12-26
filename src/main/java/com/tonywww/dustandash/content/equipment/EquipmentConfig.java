package com.tonywww.dustandash.content.equipment;

import com.tonywww.dustandash.platform.PlatformConfig;
import com.tonywww.dustandash.platform.PlatformConfig.BooleanValue;
import com.tonywww.dustandash.platform.PlatformConfig.DoubleValue;
import com.tonywww.dustandash.platform.PlatformConfig.IntValue;
import com.tonywww.dustandash.platform.PlatformConfig.Section;

/** Options of the utilities, weapons and curios. */
public final class EquipmentConfig {
    public static final Utilities UTILITIES = new Utilities(PlatformConfig.common().section("Tools & Weapons", "Tools & Weapons"));
    public static final Weapons WEAPONS = new Weapons(PlatformConfig.common().section("Tools & Weapons", "Tools & Weapons"));
    public static final Curios CURIOS = new Curios(PlatformConfig.common().section("Curios", "Curios accessories"));
    /** Stronger effects of the combat equipment, see {@link ImbaRules}. */
    public static final BooleanValue IMBA_MODE = PlatformConfig.common()
        .comment("Greatly enhance the special effects of combat equipment. Default: false")
        .define("imbaMode", false);
    public static final CooldownOverlay CLIENT = new CooldownOverlay(PlatformConfig.client().section("Cooldown Overlay", "Client display settings"));

    private EquipmentConfig() {
    }

    static void bootstrap() {
    }

    /** Cooldowns of Rock Solid and Indestructible. */
    public static final class Utilities {
        public final IntValue rockSolidCooldown;
        public final IntValue indestructibleCooldown;

        private Utilities(Section section) {
            this.rockSolidCooldown = section
                .comment("\nThe Cool Down of Rock Solid in Tick. Range[0, 10000] Default: 300")
                .defineInRange("rockSolidCD", 300, 0, 10000);
            this.indestructibleCooldown = section
                .comment("\nThe Cool Down of IndestructibleCD in Tick. Range[0, 10000] Default: 300")
                .defineInRange("indestructibleCD", 300, 0, 10000);
        }
    }

    /** Damage and range of the weapons. */
    public static final class Weapons {
        public final DoubleValue galeOtaijutsuDamageRate;
        public final IntValue lordOfBloodRadius;
        public final BooleanValue lordOfBloodCooldownCheck;
        public final DoubleValue whiteLightningExtraDamage;
        public final DoubleValue whiteLightningExtraPercentage;
        public final BooleanValue whiteLightningCooldownCheck;
        public final DoubleValue rottenBladeExtraDamage;
        public final IntValue rottenBladeRadius;
        public final IntValue rottenBladeHeight;
        public final BooleanValue rottenBladeCooldownCheck;

        private Weapons(Section section) {
            this.galeOtaijutsuDamageRate = section
                .comment("\nThe Damage Rate of falling strikes with Gale Otaijutsu. Range[1, 10] Default: 1.25")
                .defineInRange("galeOtaijutsuDamageRate", 1.25d, 1d, 10d);
            this.lordOfBloodRadius = section
                .comment("\nThe Radius of Lord Of Blood. Range[4, 32] Default: 12")
                .defineInRange("lordOfBloodRadius", 12, 4, 32);
            this.lordOfBloodCooldownCheck = section
                .comment("\nEnable attack cd check of Lord Of Blood.")
                .define("lordOfBloodCDCheck", true);
            this.whiteLightningExtraPercentage = section
                .comment("\nThe Extra Percentage Damage of 疾風迅雷. Range[0, 10.0] Default: 0.08")
                .defineInRange("whiteLightningExtraPercentage", 0.08d, 0d, 10d);
            this.whiteLightningExtraDamage = section
                .comment("\nThe Extra Damage of 疾風迅雷. Range[0, MAX_FLOAT] Default: 2")
                .defineInRange("whiteLightningExtraDamage", 2.0d, 0d, Float.MAX_VALUE);
            this.whiteLightningCooldownCheck = section
                .comment("\nEnable attack cd check of 疾風迅雷.")
                .define("whiteLightningCDCheck", true);
            this.rottenBladeExtraDamage = section
                .comment("\nThe Extra Damage of Rotten Blade. Range[0, MAX_FLOAT] Default: 5")
                .defineInRange("rottenBladeExtraDamage", 5.0d, 0d, Float.MAX_VALUE);
            this.rottenBladeRadius = section
                .comment("\nThe Radius of Rotten Blade. Range[0, 32] Default: 9")
                .defineInRange("rottenBladeRadius", 9, 0, 32);
            this.rottenBladeHeight = section
                .comment("\nThe Height of Rotten Blade. Range[0, 32] Default: 5")
                .defineInRange("rottenBladeHeight", 5, 0, 32);
            this.rottenBladeCooldownCheck = section
                .comment("\nEnable attack cd check of Rotten Blade.")
                .define("rottenBladeCDCheck", true);
        }
    }

    /** Effects of Judgement, the forged halos, the Void Ring and the Rift to the Outside. */
    public static final class Curios {
        public final IntValue judgementInvulnerabilityTicks;
        public final IntValue judgementCooldownTicks;
        public final DoubleValue lightHaloAttackDamageBonus;
        public final DoubleValue lightHaloAttackSpeedBonus;
        public final IntValue lightHaloBrightnessThreshold;
        public final DoubleValue lightStaffDirectDamageMultiplier;
        public final DoubleValue lightStaffAreaDamageMultiplier;
        public final DoubleValue lightStaffRadius;
        public final DoubleValue lightStaffFallHeight;
        public final IntValue lightStaffFallTicks;
        public final IntValue lightStaffImpactLingerTicks;
        public final IntValue lightHaloCooldownTicks;
        public final DoubleValue darkHaloMaxHealthBonus;
        public final DoubleValue darkHaloArmorBonus;
        public final IntValue darkHaloNightVisionIntervalTicks;
        public final IntValue darkHaloNightVisionDurationTicks;
        public final IntValue darkHaloBrightnessThreshold;
        public final IntValue darkHaloEffectCount;
        public final IntValue darkHaloEffectDurationTicks;
        public final IntValue darkHaloMinimumEffectLevel;
        public final IntValue darkHaloMaximumEffectLevel;
        public final IntValue darkHaloMarkDurationTicks;
        public final DoubleValue darkHaloLifeStealMultiplier;
        public final DoubleValue darkHaloSourcelessHealingMultiplier;
        public final DoubleValue darkHaloSmokeParticlesPerBlock;
        public final IntValue darkHaloMaximumSmokeParticles;
        public final DoubleValue voidRingHealthRestoreMultiplier;
        public final IntValue voidRingFoodLevel;
        public final DoubleValue voidRingSaturationLevel;
        public final IntValue voidRingSpectatorDurationTicks;
        public final IntValue voidRingCooldownTicks;
        public final BooleanValue voidRingBypassesHaloBrightness;
        public final DoubleValue outsideRiftThreshold;
        public final DoubleValue outsideRiftRange;
        public final DoubleValue outsideRiftRangeBeyondTarget;
        public final IntValue outsideRiftMostBlocks;
        public final DoubleValue outsideRiftSlowness;
        public final IntValue outsideRiftIntervalTicks;
        public final DoubleValue outsideRiftDamageShare;

        private Curios(Section section) {
            this.judgementInvulnerabilityTicks = section
                .comment("\nJudgement invulnerability duration in ticks. Default: 60")
                .defineInRange("judgementInvulnerabilityTicks", 60, 0, 72000);
            this.judgementCooldownTicks = section
                .comment("\nJudgement cooldown in ticks, starting when damage is blocked. Default: 240")
                .defineInRange("judgementCooldownTicks", 240, 0, 72000);
            this.lightHaloAttackDamageBonus = section
                .comment("\nLight Forged Halo attack damage bonus. Default: 0.25")
                .defineInRange("lightHaloAttackDamageBonus", 0.25d, 0d, 10d);
            this.lightHaloAttackSpeedBonus = section
                .comment("\nLight Forged Halo flat attack speed bonus. Default: 0.2")
                .defineInRange("lightHaloAttackSpeedBonus", 0.2d, 0d, 1024d);
            this.lightHaloBrightnessThreshold = section
                .comment("\nMinimum brightness required to summon a Light Staff. Default: 14")
                .defineInRange("lightHaloBrightnessThreshold", 14, 0, 15);
            this.lightStaffDirectDamageMultiplier = section
                .comment("\nLight Staff direct damage as a multiplier of attack damage. Default: 0.75")
                .defineInRange("lightStaffDirectDamageMultiplier", 0.75d, 0d, 100d);
            this.lightStaffAreaDamageMultiplier = section
                .comment("\nLight Staff area damage as a multiplier of attack damage. Default: 0.5")
                .defineInRange("lightStaffAreaDamageMultiplier", 0.5d, 0d, 100d);
            this.lightStaffRadius = section
                .comment("\nLight Staff area damage radius in blocks. Default: 4")
                .defineInRange("lightStaffRadius", 4d, 0d, 64d);
            this.lightStaffFallHeight = section
                .comment("\nLight Staff summon height in blocks. Default: 8")
                .defineInRange("lightStaffFallHeight", 8d, 0d, 128d);
            this.lightStaffFallTicks = section
                .comment("\nLight Staff fall duration in ticks. Default: 10")
                .defineInRange("lightStaffFallTicks", 10, 1, 1200);
            this.lightStaffImpactLingerTicks = section
                .comment("\nLight Staff visible duration after impact in ticks. Default: 60")
                .defineInRange("lightStaffImpactLingerTicks", 60, 0, 1200);
            this.lightHaloCooldownTicks = section
                .comment("\nLight Forged Halo effect cooldown in ticks. Default: 30")
                .defineInRange("lightHaloCooldownTicks", 30, 0, 72000);
            this.darkHaloMaxHealthBonus = section
                .comment("\nDark Forged Halo maximum health bonus. Default: 0.25")
                .defineInRange("darkHaloMaxHealthBonus", 0.25d, 0d, 10d);
            this.darkHaloArmorBonus = section
                .comment("\nDark Forged Halo armor bonus. Default: 0.25")
                .defineInRange("darkHaloArmorBonus", 0.25d, 0d, 10d);
            this.darkHaloNightVisionIntervalTicks = section
                .comment("\nDark Forged Halo night vision refresh interval in ticks. Default: 10")
                .defineInRange("darkHaloNightVisionIntervalTicks", 10, 1, 1200);
            this.darkHaloNightVisionDurationTicks = section
                .comment("\nDark Forged Halo night vision duration in ticks. Default: 100")
                .defineInRange("darkHaloNightVisionDurationTicks", 100, 1, 1200);
            this.darkHaloBrightnessThreshold = section
                .comment("\nMaximum brightness required to trigger Dark Forged Halo. Default: 5")
                .defineInRange("darkHaloBrightnessThreshold", 5, 0, 15);
            this.darkHaloEffectCount = section
                .comment("\nNumber of random effects applied by Dark Forged Halo. Default: 3")
                .defineInRange("darkHaloEffectCount", 3, 0, 64);
            this.darkHaloEffectDurationTicks = section
                .comment("\nDark Forged Halo random effect duration in ticks. Default: 40")
                .defineInRange("darkHaloEffectDurationTicks", 40, 1, 72000);
            this.darkHaloMinimumEffectLevel = section
                .comment("\nMinimum displayed random effect level. Default: 1")
                .defineInRange("darkHaloMinimumEffectLevel", 1, 1, 255);
            this.darkHaloMaximumEffectLevel = section
                .comment("\nMaximum displayed random effect level. Default: 5")
                .defineInRange("darkHaloMaximumEffectLevel", 5, 1, 255);
            this.darkHaloMarkDurationTicks = section
                .comment("\nDark Forged Halo mark duration in ticks. Default: 100")
                .defineInRange("darkHaloMarkDurationTicks", 100, 0, 72000);
            this.darkHaloLifeStealMultiplier = section
                .comment("\nHealing from damage dealt to marked targets. Default: 0.5")
                .defineInRange("darkHaloLifeStealMultiplier", 0.5d, 0d, 100d);
            this.darkHaloSourcelessHealingMultiplier = section
                .comment("\nHealing from sourceless damage taken. Default: 0.5")
                .defineInRange("darkHaloSourcelessHealingMultiplier", 0.5d, 0d, 100d);
            this.darkHaloSmokeParticlesPerBlock = section
                .comment("\nDark smoke line particle density per block. Default: 4")
                .defineInRange("darkHaloSmokeParticlesPerBlock", 4d, 0.1d, 64d);
            this.darkHaloMaximumSmokeParticles = section
                .comment("\nMaximum particles in one Dark Forged Halo smoke line. Default: 128")
                .defineInRange("darkHaloMaximumSmokeParticles", 128, 1, 4096);
            this.voidRingHealthRestoreMultiplier = section
                .comment("\nVoid Ring restored maximum health multiplier. Default: 1")
                .defineInRange("voidRingHealthRestoreMultiplier", 1d, 0d, 10d);
            this.voidRingFoodLevel = section
                .comment("\nVoid Ring restored food level. Default: 20")
                .defineInRange("voidRingFoodLevel", 20, 0, 20);
            this.voidRingSaturationLevel = section
                .comment("\nVoid Ring restored saturation level. Default: 20")
                .defineInRange("voidRingSaturationLevel", 20d, 0d, 20d);
            this.voidRingSpectatorDurationTicks = section
                .comment("\nVoid Ring spectator duration in ticks. Default: 100")
                .defineInRange("voidRingSpectatorDurationTicks", 100, 0, 72000);
            this.voidRingCooldownTicks = section
                .comment("\nVoid Ring cooldown in ticks. Default: 6000")
                .defineInRange("voidRingCooldownTicks", 6000, 0, 720000);
            this.voidRingBypassesHaloBrightness = section
                .comment("\nAllow Void Ring to bypass both forged halo brightness conditions.")
                .define("voidRingBypassesHaloBrightness", true);
            this.outsideRiftThreshold = section
                .comment("\nPart of a target's maximum health its wearer has to take from it before the Rift to the Outside opens. Default: 0.15")
                .defineInRange("outsideRiftThreshold", 0.15d, 0d, 100d);
            this.outsideRiftRange = section
                .comment("\nRange of the outside around the target in blocks. Default: 4")
                .defineInRange("outsideRiftRange", 4d, 1d, 16d);
            this.outsideRiftRangeBeyondTarget = section
                .comment("\nThe outside reaches at least so many blocks beyond the body of a large target. Default: 2")
                .defineInRange("outsideRiftRangeBeyondTarget", 2d, 0d, 16d);
            this.outsideRiftMostBlocks = section
                .comment("\nMaximum blocks covered by the outside of one target; those it has left longest ago go first. Default: 2048")
                .defineInRange("outsideRiftMostBlocks", 2048, 64, 8192);
            this.outsideRiftSlowness = section
                .comment("\nMovement speed lost in the outside. Default: 0.2")
                .defineInRange("outsideRiftSlowness", 0.2d, 0d, 1d);
            this.outsideRiftIntervalTicks = section
                .comment("\nTicks between two strikes of the outside. Default: 100")
                .defineInRange("outsideRiftIntervalTicks", 100, 1, 72000);
            this.outsideRiftDamageShare = section
                .comment("\nPart of the damage taken in the outside since its last strike that everyone in it takes. Default: 0.25")
                .defineInRange("outsideRiftDamageShare", 0.25d, 0d, 100d);
        }
    }

    /** Where the client shows curio cooldowns. */
    public static final class CooldownOverlay {
        public final IntValue cooldownOverlayX;
        public final IntValue cooldownOverlayY;

        private CooldownOverlay(Section section) {
            this.cooldownOverlayX = section
                .comment("\nCooldown overlay X position in GUI pixels from the left edge. Default: 8")
                .defineInRange("cooldownOverlayX", 8, 0, 10000);
            this.cooldownOverlayY = section
                .comment("\nCooldown overlay Y position in GUI pixels from the top edge. Default: 8")
                .defineInRange("cooldownOverlayY", 8, 0, 10000);
        }
    }
}
