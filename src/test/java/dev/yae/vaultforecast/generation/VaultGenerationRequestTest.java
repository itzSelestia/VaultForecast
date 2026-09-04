package dev.yae.vaultforecast.generation;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class VaultGenerationRequestTest {
    @Test
    void ofAcceptsBothMethods() {
        assertEquals(GenerationMethod.FAST, VaultGenerationRequest.of(1L, 10, "fast").method());
        assertEquals(GenerationMethod.SERVER, VaultGenerationRequest.of(1L, 10, "server").method());
    }

    @Test
    void ofKeepsNegativeSeeds() {
        assertEquals(-1871430171840862640L, VaultGenerationRequest.of(-1871430171840862640L, 10, "fast").seed());
    }

    @Test
    void ofRejectsAnUnknownMethod() {
        IllegalArgumentException failure =
                assertThrows(IllegalArgumentException.class, () -> VaultGenerationRequest.of(1L, 10, "turbo"));

        assertEquals("Unknown method 'turbo', expected one of fast, server", failure.getMessage());
    }

    @Test
    void ofRejectsACountBelowTheMinimum() {
        assertThrows(IllegalArgumentException.class, () -> VaultGenerationRequest.of(1L, 0, "fast"));
    }

    @Test
    void ofRejectsACountAboveTheMaximum() {
        assertThrows(IllegalArgumentException.class,
                () -> VaultGenerationRequest.of(1L, VaultGenerationRequest.MAX_COUNT + 1, "fast"));
    }

    @Test
    void ofAcceptsTheBoundaries() {
        assertEquals(VaultGenerationRequest.MIN_COUNT,
                VaultGenerationRequest.of(1L, VaultGenerationRequest.MIN_COUNT, "fast").count());
        assertEquals(VaultGenerationRequest.MAX_COUNT,
                VaultGenerationRequest.of(1L, VaultGenerationRequest.MAX_COUNT, "fast").count());
    }
}
