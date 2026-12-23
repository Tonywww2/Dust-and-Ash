package com.tonywww.dustandash.platform.dev;

import com.tonywww.dustandash.core.ModInfo;
import com.tonywww.dustandash.platform.PlatformIdentifier;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.IntTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.server.MinecraftServer;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
//? if forge {
import net.minecraft.gametest.framework.GameTestGenerator;
import net.minecraft.gametest.framework.TestFunction;
import net.minecraft.world.level.block.Rotation;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.RegisterGameTestsEvent;
import net.minecraftforge.event.server.ServerAboutToStartEvent;
import net.minecraftforge.eventbus.api.IEventBus;

import java.util.Collection;
//?} else {
/*import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.RegisterGameTestsEvent;
import net.neoforged.neoforge.event.server.ServerAboutToStartEvent;
*///?}
//? if neoforge && <26.1 {
/*import net.minecraft.gametest.framework.GameTestGenerator;
import net.minecraft.gametest.framework.TestFunction;
import net.minecraft.world.level.block.Rotation;

import java.util.Collection;
*///?}
//? if >=26.1 {
/*import net.minecraft.core.Holder;
import net.minecraft.gametest.framework.FunctionGameTestInstance;
import net.minecraft.gametest.framework.TestData;
import net.minecraft.gametest.framework.TestEnvironmentDefinition;
import net.minecraft.resources.ResourceKey;
import net.neoforged.neoforge.registries.RegisterEvent;
*///?}
//? if >=26.4 {
/*import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate;
*///?}

/**
 * Tests that run inside a real server ({@code runGameTestServer} of every version; it exits with the number of failed tests).
 * Code of the package {@code dev} declares them while the mod is constructed; this class hands them to the version's test
 * framework. Each test gets an empty area of {@value #AREA_SIZE} × {@value #AREA_SIZE} × {@value #AREA_SIZE} blocks, whose
 * structure is made in code when the server starts.
 */
public final class PlatformGameTests {
    public static final int AREA_SIZE = 9;
    private static final String AREA = "gametest_area";

    private static final List<Test> TESTS = new ArrayList<>();

    private record Test(String name, int maxTicks, Consumer<GameTestContext> body) {
    }

    private PlatformGameTests() {
    }

    /**
     * Declares a test. {@code body} runs once when the test starts; the test has passed when it returns without having called
     * {@link GameTestContext#later}.
     *
     * @param name a path such as {@code machine/reload}
     */
    public static void register(String name, int maxTicks, Consumer<GameTestContext> body) {
        TESTS.add(new Test(name, maxTicks, body));
    }

    public static void bind(IEventBus modBus) {
        modBus.addListener(PlatformGameTests::registerTests);
        //? if >=26.1 {
        /*modBus.addListener(PlatformGameTests::registerFunctions);
        *///?}
        //? if forge {
        MinecraftForge.EVENT_BUS.addListener(PlatformGameTests::makeArea);
        //?} else {
        /*NeoForge.EVENT_BUS.addListener(PlatformGameTests::makeArea);
        *///?}
    }

    private static void run(Test test, GameTestHelper helper) {
        GameTestContext context = new GameTestContext(helper);
        test.body().accept(context);
        context.finishUnlessWaiting();
    }

    private static void makeArea(ServerAboutToStartEvent event) {
        MinecraftServer server = event.getServer();
        ListTag size = new ListTag();
        for (int axis = 0; axis < 3; axis++) {
            size.add(IntTag.valueOf(AREA_SIZE));
        }
        CompoundTag tag = new CompoundTag();
        tag.put("size", size);
        tag.put("palette", new ListTag());
        tag.put("blocks", new ListTag());
        tag.put("entities", new ListTag());
        var blocks = server.registryAccess().lookupOrThrow(Registries.BLOCK);
        //? if >=26.4 {
        /*server.getStructureTemplateManager().store(PlatformIdentifier.id(AREA), StructureTemplate.load(blocks, tag));
        *///?} else {
        server.getStructureManager().getOrCreate(PlatformIdentifier.id(AREA)).load(blocks, tag);
        //?}
    }

    //? if <26.1 {
    private static void registerTests(RegisterGameTestsEvent event) {
        try {
            event.register(Generator.class.getMethod("tests"));
        } catch (NoSuchMethodException exception) {
            throw new IllegalStateException(exception);
        }
    }

    /** Vanilla calls this when it collects the tests. */
    public static final class Generator {
        @GameTestGenerator
        public static Collection<TestFunction> tests() {
            List<TestFunction> functions = new ArrayList<>();
            for (Test test : TESTS) {
                // The /test command cannot read slashes.
                String name = ModInfo.MOD_ID + "." + test.name().replace('/', '.');
                functions.add(new TestFunction(ModInfo.MOD_ID, name, PlatformIdentifier.id(AREA).toString(), Rotation.NONE, test.maxTicks(), 0L, true,
                    helper -> run(test, helper)));
            }
            return functions;
        }
    }
    //?} else {
    /*private static void registerFunctions(RegisterEvent event) {
        event.register(Registries.TEST_FUNCTION, helper -> TESTS.forEach(
            test -> helper.register(PlatformIdentifier.id(test.name()), gameTest -> run(test, gameTest))));
    }

    private static void registerTests(RegisterGameTestsEvent event) {
        Holder<TestEnvironmentDefinition<?>> environment = event.registerEnvironment(PlatformIdentifier.id("gametest"));
        for (Test test : TESTS) {
            var id = PlatformIdentifier.id(test.name());
            event.registerTest(id, new FunctionGameTestInstance(ResourceKey.create(Registries.TEST_FUNCTION, id),
                new TestData<>(environment, PlatformIdentifier.id(AREA), test.maxTicks(), 0, true)));
        }
    }
    *///?}
}
