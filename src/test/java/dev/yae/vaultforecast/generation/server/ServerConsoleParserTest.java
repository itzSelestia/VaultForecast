package dev.yae.vaultforecast.generation.server;

import org.junit.jupiter.api.Test;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ServerConsoleParserTest {
    private static final String STARTUP =
            "[12:00:07] [Server thread/INFO]: Done (7.421s)! For help, type \"help\"";
    private static final String RESET =
            "[12:00:08] [Server thread/INFO]: Reset random sequence minecraft:chests/trial_chambers/reward_ominous";
    private static final String DROP =
            "[12:00:08] [Server thread/INFO]: 0, 300, 0 has the following block data: "
                    + "[{Slot: 0b, count: 5, id: \"minecraft:emerald\"}, {Slot: 1b, id: \"minecraft:heavy_core\"}]";
    private static final String LOADING =
            "[12:00:02] [Server thread/INFO]: Preparing level \"world_00000000000004d2\"";

    @Test
    void detectsStartupCompletion() {
        assertTrue(ServerConsoleParser.isStartupComplete(STARTUP));
    }

    @Test
    void doesNotMistakeOtherLinesForStartup() {
        assertFalse(ServerConsoleParser.isStartupComplete(LOADING));
        assertFalse(ServerConsoleParser.isStartupComplete(DROP));
    }

    @Test
    void extractsTheBlockDataPayload() {
        assertEquals(
                Optional.of("[{Slot: 0b, count: 5, id: \"minecraft:emerald\"}, {Slot: 1b, id: \"minecraft:heavy_core\"}]"),
                ServerConsoleParser.readBlockData(DROP));
    }

    @Test
    void ignoresLinesThatCarryNoBlockData() {
        assertEquals(Optional.empty(), ServerConsoleParser.readBlockData(RESET));
        assertEquals(Optional.empty(), ServerConsoleParser.readBlockData(STARTUP));
        assertEquals(Optional.empty(), ServerConsoleParser.readBlockData(
                "[12:00:08] [Server thread/INFO]: Can't remove non-existent data"));
    }

    @Test
    void ignoresABlockDataLineWithNothingAfterTheMarker() {
        assertEquals(Optional.empty(), ServerConsoleParser.readBlockData(
                "[12:00:08] [Server thread/INFO]: 0, 300, 0 has the following block data: "));
    }
}
