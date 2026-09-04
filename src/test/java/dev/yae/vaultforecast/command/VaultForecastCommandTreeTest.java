package dev.yae.vaultforecast.command;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import dev.yae.vaultforecast.generation.GenerationMethod;
import dev.yae.vaultforecast.generation.VaultGenerationRequest;
import dev.yae.vaultforecast.loot.FindableItem;
import dev.yae.vaultforecast.loot.VaultType;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class VaultForecastCommandTreeTest {
    private record Get(VaultType type, int count) {
    }

    private record Find(VaultType type, FindableItem item) {
    }

    private final AtomicReference<VaultGenerationRequest> seeded = new AtomicReference<>();
    private final AtomicReference<VaultGenerationRequest> loaded = new AtomicReference<>();
    private final AtomicReference<Get> got = new AtomicReference<>();
    private final AtomicReference<Find> found = new AtomicReference<>();
    private final List<String> resets = new ArrayList<>();
    private final AtomicReference<Boolean> counted = new AtomicReference<>(false);
    private final AtomicReference<Boolean> watched = new AtomicReference<>(false);
    private final AtomicReference<Integer> maxGap = new AtomicReference<>();
    private final AtomicReference<Boolean> forgot = new AtomicReference<>(false);

    private CommandDispatcher<Object> dispatcher;

    @BeforeEach
    void setUp() {
        dispatcher = new CommandDispatcher<>();
        dispatcher.register(VaultForecastCommandTree.build(new VaultForecastCommandTree.Handlers<>(
                context -> {
                    seeded.set(VaultForecastCommandTree.readRequest(context));
                    return 1;
                },
                context -> {
                    loaded.set(VaultForecastCommandTree.readRequest(context, 777L));
                    return 1;
                },
                context -> {
                    counted.set(true);
                    return 1;
                },
                context -> {
                    watched.set(true);
                    return 1;
                },
                (context, type, count) -> {
                    got.set(new Get(type, count));
                    return 1;
                },
                (context, type) -> {
                    found.set(new Find(type, VaultForecastCommandTree.readFindTarget(context, type)));
                    return 1;
                },
                context -> {
                    resets.add("all");
                    return 1;
                },
                (context, type) -> {
                    resets.add(type.id());
                    return 1;
                },
                context -> {
                    maxGap.set(VaultForecastCommandTree.readMaxGap(context));
                    return 1;
                },
                context -> {
                    forgot.set(true);
                    return 1;
                })));
    }

    @Test
    void maxGapPassesTheRequestedValue() throws CommandSyntaxException {
        dispatcher.execute("vaultp maxGap 250", new Object());

        assertEquals(250, maxGap.get());
    }

    @Test
    void maxGapAcceptsZero() throws CommandSyntaxException {
        dispatcher.execute("vaultp maxGap 0", new Object());

        assertEquals(0, maxGap.get());
    }

    @Test
    void maxGapRejectsNegativeAndMissingValues() {
        assertThrows(CommandSyntaxException.class, () -> dispatcher.execute("vaultp maxGap -1", new Object()));
        assertThrows(CommandSyntaxException.class, () -> dispatcher.execute("vaultp maxGap", new Object()));
        assertThrows(CommandSyntaxException.class, () -> dispatcher.execute("vaultp maxGap lots", new Object()));
        assertNull(maxGap.get());
    }

    @Test
    void forgetTakesNoArguments() throws CommandSyntaxException {
        dispatcher.execute("vaultp forget", new Object());
        assertTrue(forgot.get());

        assertThrows(CommandSyntaxException.class, () -> dispatcher.execute("vaultp forget all", new Object()));
    }

    @Test
    void theCommandRootIsStillVaultp() {
        assertTrue(dispatcher.getRoot().getChild("vaultp") != null);
        assertNull(dispatcher.getRoot().getChild("vaultforecast"));
    }

    @Test
    void parsesAFastSeedRequest() throws CommandSyntaxException {
        dispatcher.execute("vaultp seed 1871430171840862640 5000 fast", new Object());

        assertEquals(new VaultGenerationRequest(1871430171840862640L, 5000, GenerationMethod.FAST), seeded.get());
    }

    @Test
    void parsesAServerSeedRequest() throws CommandSyntaxException {
        dispatcher.execute("vaultp seed -42 1 server", new Object());

        assertEquals(new VaultGenerationRequest(-42L, 1, GenerationMethod.SERVER), seeded.get());
    }

    @Test
    void rejectsASeedCountOutsideTheLimits() {
        assertThrows(CommandSyntaxException.class, () -> dispatcher.execute("vaultp seed 1 0 fast", new Object()));
        assertThrows(CommandSyntaxException.class,
                () -> dispatcher.execute("vaultp seed 1 100001 fast", new Object()));
        assertNull(seeded.get());
    }

    @Test
    void loadTakesItsSeedFromTheCaller() throws CommandSyntaxException {
        dispatcher.execute("vaultp load 20000 server", new Object());

        assertEquals(new VaultGenerationRequest(777L, 20000, GenerationMethod.SERVER), loaded.get());
        assertNull(seeded.get());
    }

    @Test
    void getWithoutATypeFallsBackToOminous() throws CommandSyntaxException {
        dispatcher.execute("vaultp get", new Object());

        assertEquals(new Get(VaultType.OMINOUS, VaultForecastCommandTree.DEFAULT_GET_COUNT), got.get());
    }

    @Test
    void getWithOnlyACountFallsBackToOminous() throws CommandSyntaxException {
        dispatcher.execute("vaultp get 20", new Object());

        assertEquals(new Get(VaultType.OMINOUS, 20), got.get());
    }

    @Test
    void getNormalUsesTheDefaultCount() throws CommandSyntaxException {
        dispatcher.execute("vaultp get normal", new Object());

        assertEquals(new Get(VaultType.NORMAL, VaultForecastCommandTree.DEFAULT_GET_COUNT), got.get());
    }

    @Test
    void getNormalWithAnExplicitCount() throws CommandSyntaxException {
        dispatcher.execute("vaultp get normal 20", new Object());

        assertEquals(new Get(VaultType.NORMAL, 20), got.get());
    }

    @Test
    void getOminousWithAnExplicitCount() throws CommandSyntaxException {
        dispatcher.execute("vaultp get ominous 50", new Object());

        assertEquals(new Get(VaultType.OMINOUS, 50), got.get());
    }

    @Test
    void getRejectsACountOutsideItsLimits() {
        assertThrows(CommandSyntaxException.class, () -> dispatcher.execute("vaultp get normal 0", new Object()));
        assertThrows(CommandSyntaxException.class, () -> dispatcher.execute("vaultp get ominous 51", new Object()));
        assertNull(got.get());
    }

    @Test
    void findNormalTrident() throws CommandSyntaxException {
        dispatcher.execute("vaultp find normal trident", new Object());

        assertEquals(new Find(VaultType.NORMAL, FindableItem.TRIDENT), found.get());
    }

    @Test
    void findNormalOminousBottle() throws CommandSyntaxException {
        dispatcher.execute("vaultp find normal ominous_bottle", new Object());

        assertEquals(new Find(VaultType.NORMAL, FindableItem.OMINOUS_BOTTLE), found.get());
    }

    @Test
    void findOminousHeavyCore() throws CommandSyntaxException {
        dispatcher.execute("vaultp find ominous heavy_core", new Object());

        assertEquals(new Find(VaultType.OMINOUS, FindableItem.HEAVY_CORE), found.get());
    }

    @Test
    void findOminousWindBurst() throws CommandSyntaxException {
        dispatcher.execute("vaultp find ominous wind_burst", new Object());

        assertEquals(new Find(VaultType.OMINOUS, FindableItem.WIND_BURST), found.get());
    }

    @Test
    void findRejectsAnItemTheVaultTypeCannotDrop() {
        IllegalArgumentException failure = assertThrows(IllegalArgumentException.class,
                () -> dispatcher.execute("vaultp find ominous trident", new Object()));

        assertEquals("trident is not a supported ominous-vault search target", failure.getMessage());
    }

    @Test
    void findRejectsAnUnknownItem() {
        assertThrows(IllegalArgumentException.class,
                () -> dispatcher.execute("vaultp find normal netherite", new Object()));
    }

    @Test
    void findNeedsBothATypeAndAnItem() {
        assertThrows(CommandSyntaxException.class, () -> dispatcher.execute("vaultp find", new Object()));
        assertThrows(CommandSyntaxException.class, () -> dispatcher.execute("vaultp find normal", new Object()));
        assertThrows(CommandSyntaxException.class, () -> dispatcher.execute("vaultp find trident", new Object()));
    }

    @Test
    void findSuggestsOnlyItemsTheTypeCanDrop() {
        var normal = dispatcher.getCompletionSuggestions(
                dispatcher.parse("vaultp find normal ", new Object())).join();
        var ominous = dispatcher.getCompletionSuggestions(
                dispatcher.parse("vaultp find ominous ", new Object())).join();

        assertEquals(FindableItem.idsFor(VaultType.NORMAL).stream().sorted().toList(),
                normal.getList().stream().map(s -> s.getText()).toList());
        assertEquals(FindableItem.idsFor(VaultType.OMINOUS).stream().sorted().toList(),
                ominous.getList().stream().map(s -> s.getText()).toList());
    }

    @Test
    void resetWithoutATypeResetsEverything() throws CommandSyntaxException {
        dispatcher.execute("vaultp reset", new Object());

        assertEquals(List.of("all"), resets);
    }

    @Test
    void resetCanTargetASingleType() throws CommandSyntaxException {
        dispatcher.execute("vaultp reset normal", new Object());
        dispatcher.execute("vaultp reset ominous", new Object());

        assertEquals(List.of("normal", "ominous"), resets);
    }

    @Test
    void countAndWatchStillParse() throws CommandSyntaxException {
        dispatcher.execute("vaultp count", new Object());
        dispatcher.execute("vaultp watch", new Object());

        assertTrue(counted.get());
        assertTrue(watched.get());
    }

    @Test
    void methodsAreStillSuggested() {
        var suggestions = dispatcher.getCompletionSuggestions(
                dispatcher.parse("vaultp seed 1 10 ", new Object())).join();

        assertEquals(GenerationMethod.ids(), suggestions.getList().stream().map(s -> s.getText()).toList());
    }
}
