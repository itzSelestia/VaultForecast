package dev.yae.vaultforecast.generation;

import dev.yae.vaultforecast.generation.fast.FastVaultSequenceGenerator;
import dev.yae.vaultforecast.generation.server.VanillaServerSequenceGenerator;
import org.junit.jupiter.api.Test;

import java.nio.file.Path;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;

class GenerationMethodTest {
    private static final GeneratorContext CONTEXT = new GeneratorContext(null, Path.of("vaultforecast"));

    @Test
    void fastSelectsTheLocalGenerator() {
        assertInstanceOf(FastVaultSequenceGenerator.class, GenerationMethod.FAST.createGenerator(CONTEXT));
    }

    @Test
    void serverSelectsTheVanillaServerGenerator() {
        assertInstanceOf(VanillaServerSequenceGenerator.class, GenerationMethod.SERVER.createGenerator(CONTEXT));
    }

    @Test
    void fromIdIsCaseInsensitive() {
        assertEquals(Optional.of(GenerationMethod.SERVER), GenerationMethod.fromId("SERVER"));
    }

    @Test
    void fromIdRejectsAnythingElse() {
        assertEquals(Optional.empty(), GenerationMethod.fromId("vanilla"));
    }
}
