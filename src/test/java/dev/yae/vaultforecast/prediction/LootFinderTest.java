package dev.yae.vaultforecast.prediction;

import dev.yae.vaultforecast.loot.model.LootDrop;
import dev.yae.vaultforecast.loot.model.LootEntry;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;

class LootFinderTest {
    @Test
    void observeFindsEveryMatchingDropOnFirstObservation() {
        LootDrop a = drop(1);
        LootDrop b = drop(2);
        LootDrop c = drop(3);
        LootFinder finder = new LootFinder(List.of(a, b, a, c, a));

        assertEquals(Set.of(0, 2, 4), finder.observe(a, 0));
    }

    @Test
    void observeKeepsOnlyMatchesWithinEachCandidateWindow() {
        LootDrop a = drop(1);
        LootDrop b = drop(2);
        LootDrop c = drop(3);
        LootFinder finder = new LootFinder(List.of(a, b, c, a, b, c));

        finder.observe(a, 1);

        assertEquals(Set.of(2, 5), finder.observe(c, 1));
    }

    @Test
    void observeResetsToAllMatchesWhenNoCandidateHasAFollowUpMatch() {
        LootDrop a = drop(1);
        LootDrop b = drop(2);
        LootDrop c = drop(3);
        LootFinder finder = new LootFinder(List.of(a, b, c, a, b, c));

        finder.observe(a, 0);

        assertEquals(Set.of(0, 3), finder.observe(a, 0));
    }

    private static LootDrop drop(int count) {
        return new LootDrop(List.of(new LootEntry(null, count, null)));
    }
}
