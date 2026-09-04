package dev.yae.vaultforecast.loot;

import net.minecraft.util.RandomSource;
import net.minecraft.world.RandomSequence;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;

class VaultTypeTest {
    private static final long SEED = 1871430171840862640L;

    @Test
    void usesTheVanillaCommandIds() {
        assertEquals(List.of("normal", "ominous"), VaultType.ids());
        assertEquals(Optional.of(VaultType.NORMAL), VaultType.fromId("normal"));
        assertEquals(Optional.of(VaultType.OMINOUS), VaultType.fromId("OMINOUS"));
        assertEquals(Optional.empty(), VaultType.fromId("trial"));
    }

    @Test
    void carriesTheVanillaLootTableIds() {
        assertEquals("minecraft:chests/trial_chambers/reward", VaultType.NORMAL.lootTableId());
        assertEquals("minecraft:chests/trial_chambers/reward_ominous", VaultType.OMINOUS.lootTableId());
    }

    @Test
    void eachTypeSeedsItsOwnNamedSequence() {
        assertNotEquals(firstRolls(VaultType.NORMAL, SEED), firstRolls(VaultType.OMINOUS, SEED));
    }

    @Test
    void aNamedSequenceIsDeterministicForASeed() {
        assertEquals(firstRolls(VaultType.NORMAL, SEED), firstRolls(VaultType.NORMAL, SEED));
        assertEquals(firstRolls(VaultType.OMINOUS, SEED), firstRolls(VaultType.OMINOUS, SEED));
    }

    @Test
    void differentSeedsGiveDifferentSequences() {
        assertNotEquals(firstRolls(VaultType.NORMAL, SEED), firstRolls(VaultType.NORMAL, SEED + 1));
    }

    private static List<Integer> firstRolls(VaultType type, long seed) {
        RandomSource random = new RandomSequence(seed, type.lootTable()).random();

        List<Integer> rolls = new ArrayList<>(32);
        for (int index = 0; index < 32; index++) {
            rolls.add(random.nextInt(1000));
        }
        return rolls;
    }
}
