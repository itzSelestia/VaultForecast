package dev.yae.vaultforecast.generation;

import dev.yae.vaultforecast.loot.VaultType;
import dev.yae.vaultforecast.loot.model.LootDrop;
import dev.yae.vaultforecast.loot.model.LootEntry;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class VaultGenerationServiceTest {
    private static final VaultGenerationRequest REQUEST =
            new VaultGenerationRequest(1234L, 3, GenerationMethod.FAST);

    private ExecutorService worker;
    private VaultGenerationService service;
    private RecordingSink sink;

    @BeforeEach
    void setUp() {
        worker = Executors.newSingleThreadExecutor();
        service = new VaultGenerationService(worker, Runnable::run);
        sink = new RecordingSink();
    }

    @AfterEach
    void tearDown() {
        worker.shutdownNow();
    }

    @Test
    void generationDoesNotRunOnTheCallingThread() throws InterruptedException {
        AtomicReference<Thread> generatorThread = new AtomicReference<>();

        service.start(REQUEST, (request, listener) -> {
            generatorThread.set(Thread.currentThread());
            return result(request.count());
        }, sink);

        assertTrue(sink.completed.await(5, TimeUnit.SECONDS));
        assertNotSame(Thread.currentThread(), generatorThread.get());
    }

    @Test
    void completionCarriesBothSequences() throws InterruptedException {
        service.start(REQUEST, (request, listener) -> result(request.count()), sink);

        assertTrue(sink.completed.await(5, TimeUnit.SECONDS));

        VaultGenerationResult result = sink.result.get();
        assertEquals(3, result.drops(VaultType.NORMAL).size());
        assertEquals(3, result.drops(VaultType.OMINOUS).size());
    }

    @Test
    void aSecondGenerationIsRejectedWhileOneIsRunning() throws InterruptedException {
        CountDownLatch release = new CountDownLatch(1);
        CountDownLatch started = new CountDownLatch(1);

        assertTrue(service.start(REQUEST, (request, listener) -> {
            started.countDown();
            release.await();
            return result(request.count());
        }, sink));

        assertTrue(started.await(5, TimeUnit.SECONDS));

        RecordingSink second = new RecordingSink();
        assertFalse(service.start(REQUEST, (request, listener) -> result(request.count()), second));
        assertEquals(List.of("A generation is already running. Wait for it to finish."), second.errors());

        release.countDown();
        assertTrue(sink.completed.await(5, TimeUnit.SECONDS));
    }

    @Test
    void aFailingGeneratorIsReportedAndNothingIsLoaded() throws InterruptedException {
        service.start(REQUEST, (request, listener) -> {
            throw new VaultGenerationException("The Minecraft EULA has not been accepted.");
        }, sink);

        assertTrue(sink.finished.await(5, TimeUnit.SECONDS));
        assertEquals(List.of("The Minecraft EULA has not been accepted."), sink.errors());
        assertNull(sink.result.get());
    }

    @Test
    void aShortSequenceIsAFailureRatherThanAPartialLoad() throws InterruptedException {
        service.start(REQUEST, (request, listener) -> {
            Map<VaultType, List<LootDrop>> drops = new EnumMap<>(VaultType.class);
            drops.put(VaultType.NORMAL, drops(2));
            drops.put(VaultType.OMINOUS, drops(2));
            return new VaultGenerationResult(request.seed(), 2, request.method(), drops);
        }, sink);

        assertTrue(sink.finished.await(5, TimeUnit.SECONDS));
        assertEquals(1, sink.errors().size());
        assertNull(sink.result.get());
    }

    @Test
    void progressIsReportedPerVaultType() throws InterruptedException {
        VaultGenerationRequest request = new VaultGenerationRequest(1L, 1000, GenerationMethod.SERVER);

        service.start(request, (submitted, listener) -> {
            for (VaultType type : VaultType.values()) {
                for (int done = 200; done <= 1000; done += 200) {
                    listener.onProgress(type, done, 1000);
                }
            }
            return result(1000);
        }, sink);

        assertTrue(sink.completed.await(5, TimeUnit.SECONDS));
        assertEquals(
                List.of("Generating normal drops: 200 / 1000",
                        "Generating normal drops: 400 / 1000",
                        "Generating normal drops: 600 / 1000",
                        "Generating normal drops: 800 / 1000",
                        "Generating ominous drops: 200 / 1000",
                        "Generating ominous drops: 400 / 1000",
                        "Generating ominous drops: 600 / 1000",
                        "Generating ominous drops: 800 / 1000"),
                sink.progress());
    }

    private static VaultGenerationResult result(int count) {
        Map<VaultType, List<LootDrop>> drops = new EnumMap<>(VaultType.class);
        drops.put(VaultType.NORMAL, drops(count));
        drops.put(VaultType.OMINOUS, drops(count));
        return new VaultGenerationResult(1234L, count, GenerationMethod.FAST, drops);
    }

    private static List<LootDrop> drops(int count) {
        List<LootDrop> drops = new ArrayList<>(count);
        for (int index = 0; index < count; index++) {
            drops.add(new LootDrop(List.of(new LootEntry(null, index + 1, null))));
        }
        return drops;
    }

    private static final class RecordingSink implements VaultGenerationService.Sink {
        private final List<String> messages = new ArrayList<>();
        private final List<VaultGenerationService.MessageKind> kinds = new ArrayList<>();
        private final AtomicReference<VaultGenerationResult> result = new AtomicReference<>();
        private final CountDownLatch completed = new CountDownLatch(1);
        private final CountDownLatch finished = new CountDownLatch(1);

        @Override
        public synchronized void message(VaultGenerationService.MessageKind kind, String text) {
            kinds.add(kind);
            messages.add(text);
            if (kind == VaultGenerationService.MessageKind.ERROR) {
                finished.countDown();
            }
        }

        @Override
        public void completed(VaultGenerationResult result) {
            this.result.set(result);
            completed.countDown();
            finished.countDown();
        }

        synchronized List<String> errors() {
            return ofKind(VaultGenerationService.MessageKind.ERROR);
        }

        synchronized List<String> progress() {
            return ofKind(VaultGenerationService.MessageKind.PROGRESS);
        }

        private List<String> ofKind(VaultGenerationService.MessageKind wanted) {
            List<String> matching = new ArrayList<>();
            for (int index = 0; index < messages.size(); index++) {
                if (kinds.get(index) == wanted) {
                    matching.add(messages.get(index));
                }
            }
            return matching;
        }
    }
}
