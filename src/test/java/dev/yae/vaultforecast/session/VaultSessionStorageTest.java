package dev.yae.vaultforecast.session;

import dev.yae.vaultforecast.generation.GenerationMethod;
import dev.yae.vaultforecast.loot.VaultType;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.EnumMap;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class VaultSessionStorageTest {
    private static final String SESSION = "multiplayer/mc.example.com";

    @Test
    void savesAndReadsBackCandidatesPerVaultType(@TempDir Path directory) {
        VaultSessionStorage storage = new VaultSessionStorage(directory);
        SavedSession saved = new SavedSession(
                SESSION, 1871430171840862640L, 5000, GenerationMethod.SERVER,
                candidates(Set.of(12, 480), Set.of(4999)));

        storage.save(saved);

        SavedSession read = storage.load(SESSION).orElseThrow();
        assertEquals(Set.of(12, 480), read.candidates(VaultType.NORMAL));
        assertEquals(Set.of(4999), read.candidates(VaultType.OMINOUS));
        assertEquals(saved, read);
    }

    @Test
    void keepsTheTwoTypesApart(@TempDir Path directory) {
        VaultSessionStorage storage = new VaultSessionStorage(directory);
        storage.save(new SavedSession(SESSION, 1L, 10, GenerationMethod.FAST,
                candidates(Set.of(1, 2, 3), Set.of())));

        SavedSession read = storage.load(SESSION).orElseThrow();
        assertEquals(Set.of(1, 2, 3), read.candidates(VaultType.NORMAL));
        assertEquals(Set.of(), read.candidates(VaultType.OMINOUS));
    }

    @Test
    void emptyCandidateSetsSurviveTheRoundTrip(@TempDir Path directory) {
        VaultSessionStorage storage = new VaultSessionStorage(directory);
        SavedSession saved = new SavedSession(SESSION, -42L, 1, GenerationMethod.FAST,
                candidates(Set.of(), Set.of()));

        storage.save(saved);

        assertEquals(Optional.of(saved), storage.load(SESSION));
    }

    @Test
    void separateSessionsDoNotSeeEachOther(@TempDir Path directory) {
        VaultSessionStorage storage = new VaultSessionStorage(directory);
        storage.save(new SavedSession(SESSION, 1L, 10, GenerationMethod.FAST, candidates(Set.of(1), Set.of(2))));

        assertEquals(Optional.empty(), storage.load("singleplayer/Some World"));
    }

    @Test
    void loadingSomethingThatWasNeverSavedIsEmpty(@TempDir Path directory) {
        assertEquals(Optional.empty(), new VaultSessionStorage(directory).load(SESSION));
    }

    @Test
    void deleteRemovesTheFileAndReportsWhetherThereWasOne(@TempDir Path directory) {
        VaultSessionStorage storage = new VaultSessionStorage(directory);
        storage.save(new SavedSession(SESSION, 1L, 10, GenerationMethod.FAST, candidates(Set.of(1), Set.of(1))));

        assertTrue(storage.delete(SESSION));
        assertEquals(Optional.empty(), storage.load(SESSION));
        assertFalse(storage.delete(SESSION));
    }

    @Test
    void anUnreadableFileIsIgnoredRatherThanThrown(@TempDir Path directory) throws IOException {
        VaultSessionStorage storage = new VaultSessionStorage(directory);
        Files.createDirectories(directory);
        Files.writeString(storage.fileFor(SESSION), "not nbt at all");

        assertEquals(Optional.empty(), storage.load(SESSION));
    }

    @Test
    void writingLeavesNoPartialFileBehind(@TempDir Path directory) throws IOException {
        VaultSessionStorage storage = new VaultSessionStorage(directory);
        storage.save(new SavedSession(SESSION, 1L, 10, GenerationMethod.FAST, candidates(Set.of(1, 2), Set.of(3))));

        try (var files = Files.list(directory)) {
            assertTrue(files.noneMatch(path -> path.getFileName().toString().endsWith(".partial")));
        }
    }

    private static Map<VaultType, Set<Integer>> candidates(Set<Integer> normal, Set<Integer> ominous) {
        Map<VaultType, Set<Integer>> candidates = new EnumMap<>(VaultType.class);
        candidates.put(VaultType.NORMAL, normal);
        candidates.put(VaultType.OMINOUS, ominous);
        return candidates;
    }
}
