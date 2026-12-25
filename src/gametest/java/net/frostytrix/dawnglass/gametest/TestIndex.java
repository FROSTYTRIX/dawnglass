package net.frostytrix.dawnglass.gametest;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.Consumer;

import net.frostytrix.dawnglass.Dawnglass;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.FunctionGameTestInstance;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.gametest.framework.TestData;
import net.minecraft.gametest.framework.TestEnvironmentDefinition;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.block.Rotation;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.RegisterGameTestsEvent;
import net.neoforged.neoforge.registries.RegisterEvent;

/**
 * Collects the tests of every class. Each runs in the "room" structure: 11 by 8 by 11, a stone floor at y 0, air above,
 * open to the sky.
 */
@EventBusSubscriber(modid = Dawnglass.MOD_ID)
public final class TestIndex {
    private static final Identifier ROOM = Dawnglass.id("room");
    private static final TestIndex INDEX = new TestIndex();

    static {
        CollectingTests.addTo(INDEX);
        EffectTests.addTo(INDEX);
        ItemTests.addTo(INDEX);
        SignalTests.addTo(INDEX);
        SkylightTests.addTo(INDEX);
        FrogTests.addTo(INDEX);
        HushTests.addTo(INDEX);
        StillTests.addTo(INDEX);
        WallTests.addTo(INDEX);
        PressedTests.addTo(INDEX);
        KilnTests.addTo(INDEX);
        TideTests.addTo(INDEX);
        CasementTests.addTo(INDEX);
        WindTests.addTo(INDEX);
        BreakItTests.addTo(INDEX);
        BreakKilnTests.addTo(INDEX);
        BreakCasementTests.addTo(INDEX);
        BreakWindTests.addTo(INDEX);
        BreakDataTests.addTo(INDEX);
        BucketTests.addTo(INDEX);
        BreakMachineTests.addTo(INDEX);
    }

    private record Entry(Consumer<GameTestHelper> function, int maxTicks, boolean alone) {
    }

    private final Map<String, Entry> tests = new LinkedHashMap<>();

    private TestIndex() {
    }

    /** A test that may run beside others. It must not touch the clock. */
    void test(String name, Consumer<GameTestHelper> function, int maxTicks) {
        tests.put(name, new Entry(function, maxTicks, false));
    }

    /** A test that runs in a batch of its own, so it may move the clock with {@link GameTestHelper#setTime}. */
    void alone(String name, Consumer<GameTestHelper> function, int maxTicks) {
        tests.put(name, new Entry(function, maxTicks, true));
    }

    @SubscribeEvent
    static void registerFunctions(RegisterEvent event) {
        event.register(Registries.TEST_FUNCTION, helper ->
                INDEX.tests.forEach((name, entry) -> helper.register(Dawnglass.id(name), entry.function())));
    }

    @SubscribeEvent
    static void registerTests(RegisterGameTestsEvent event) {
        Holder<TestEnvironmentDefinition<?>> shared = event.registerEnvironment(Dawnglass.id("shared"));
        INDEX.tests.forEach((name, entry) -> {
            Identifier id = Dawnglass.id(name);
            Holder<TestEnvironmentDefinition<?>> environment = entry.alone() ? event.registerEnvironment(id) : shared;
            event.registerTest(id, data -> new FunctionGameTestInstance(ResourceKey.create(Registries.TEST_FUNCTION, id), data),
                    new TestData<>(environment, net.minecraft.world.level.Level.OVERWORLD, ROOM, entry.maxTicks(), 1, true,
                            Rotation.NONE, false, 1, 1, true, 0));
        });
    }
}
