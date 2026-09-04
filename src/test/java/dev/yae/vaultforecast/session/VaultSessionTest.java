package dev.yae.vaultforecast.session;

import dev.yae.vaultforecast.generation.GenerationMethod;
import dev.yae.vaultforecast.generation.VaultGenerationResult;
import dev.yae.vaultforecast.loot.VaultType;
import dev.yae.vaultforecast.loot.model.LootDrop;
import dev.yae.vaultforecast.loot.model.LootEntry;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class VaultSessionTest {
    @Test
    void bothSequencesAreLoadedAndStayDistinct() {
        VaultSession session = new VaultSession();
        session.load(result(5000));

        assertEquals(5000, session.drops(VaultType.NORMAL).size());
        assertEquals(5000, session.drops(VaultType.OMINOUS).size());
        assertNotEquals(session.drops(VaultType.NORMAL), session.drops(VaultType.OMINOUS));
    }

    @Test
    void eachTypeGetsItsOwnFinder() {
        VaultSession session = new VaultSession();
        session.load(result(4));

        assertNotSame(
                session.finder(VaultType.NORMAL).orElseThrow(),
                session.finder(VaultType.OMINOUS).orElseThrow());
    }

    @Test
    void candidatesDoNotLeakBetweenTypes() {
        VaultSession session = new VaultSession();
        session.load(result(4));

        session.finder(VaultType.NORMAL).orElseThrow().setCandidates(Set.of(1, 2));

        assertEquals(Set.of(1, 2), session.finder(VaultType.NORMAL).orElseThrow().getCandidates());
        assertEquals(Set.of(), session.finder(VaultType.OMINOUS).orElseThrow().getCandidates());
    }

    @Test
    void observingOneTypeLeavesTheOtherAlone() {
        VaultSession session = new VaultSession();
        session.load(result(4));

        session.finder(VaultType.NORMAL).orElseThrow().observe(session.drops(VaultType.NORMAL).get(2), 0);

        assertFalse(session.finder(VaultType.NORMAL).orElseThrow().getCandidates().isEmpty());
        assertTrue(session.finder(VaultType.OMINOUS).orElseThrow().getCandidates().isEmpty());
    }

    @Test
    void clearForgetsEverything() {
        VaultSession session = new VaultSession();
        session.load(result(2));
        session.clear();

        assertFalse(session.isLoaded());
        assertEquals(List.of(), session.drops(VaultType.NORMAL));
        assertTrue(session.finder(VaultType.OMINOUS).isEmpty());
    }

    @Test
    void aResultMissingATypeIsRejectedRatherThanHalfInstalled() {
        Map<VaultType, List<LootDrop>> drops = new EnumMap<>(VaultType.class);
        drops.put(VaultType.NORMAL, drops(5, "n"));

        assertThrows(IllegalArgumentException.class,
                () -> new VaultGenerationResult(1L, 5, GenerationMethod.FAST, drops));
    }

    @Test
    void aShortSequenceIsRejected() {
        Map<VaultType, List<LootDrop>> drops = new EnumMap<>(VaultType.class);
        drops.put(VaultType.NORMAL, drops(5, "n"));
        drops.put(VaultType.OMINOUS, drops(4, "o"));

        assertThrows(IllegalArgumentException.class,
                () -> new VaultGenerationResult(1L, 5, GenerationMethod.FAST, drops));
    }

    @Test
    void resultDropsCannotBeMutated() {
        VaultGenerationResult result = result(3);

        assertThrows(UnsupportedOperationException.class,
                () -> result.drops(VaultType.NORMAL).add(drop(99, "x")));
    }

    private static VaultGenerationResult result(int count) {
        Map<VaultType, List<LootDrop>> drops = new EnumMap<>(VaultType.class);
        drops.put(VaultType.NORMAL, drops(count, "normal"));
        drops.put(VaultType.OMINOUS, drops(count, "ominous"));

        return new VaultGenerationResult(1L, count, GenerationMethod.FAST, drops);
    }

    private static List<LootDrop> drops(int count, String marker) {
        List<LootDrop> drops = new ArrayList<>(count);
        for (int index = 0; index < count; index++) {
            drops.add(drop(index, marker));
        }
        return drops;
    }

    private static LootDrop drop(int index, String marker) {
        return new LootDrop(List.of(new LootEntry(null, index * 2 + marker.length(), null)));
    }
}
