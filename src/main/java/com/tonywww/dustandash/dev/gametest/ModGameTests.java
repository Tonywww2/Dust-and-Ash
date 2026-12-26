package com.tonywww.dustandash.dev.gametest;

/** All game tests of the mod. They are the automatic part of docs/MULTIVERSION.md. */
public final class ModGameTests {
    private ModGameTests() {
    }

    public static void register() {
        RecipeTests.register();
        ItemDataTests.register();
        EquipmentTests.register();
        GeoSwordTests.register();
        MachineTests.register();
        CentrifugeTests.register();
        RecyclerTests.register();
        ReactorTests.register();
        BossTests.register();
        RiteTests.register();
        ChapterTests.register();
        SoundTests.register();
    }
}
