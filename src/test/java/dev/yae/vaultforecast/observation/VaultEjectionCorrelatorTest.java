package dev.yae.vaultforecast.observation;

import dev.yae.vaultforecast.loot.model.LootDrop;
import net.minecraft.server.Bootstrap;
import net.minecraft.SharedConstants;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.item.alchemy.PotionContents;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.alchemy.Potions;
import net.minecraft.resources.ResourceKey;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponentInitializers;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.data.registries.VanillaRegistries;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.level.Level;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class VaultEjectionCorrelatorTest {
    private static final ResourceKey<Level> OVERWORLD = Level.OVERWORLD;
    private static final ResourceKey<Level> NETHER = Level.NETHER;

    private static final BlockPos VAULT = new BlockPos(120, -32, 481);
    private static final BlockPos OTHER_VAULT = new BlockPos(126, -32, 481);

    private VaultEjectionCorrelator correlator;
    private int nextEntityId;

    @BeforeAll
    static void bootstrap() {
        SharedConstants.tryDetectVersion();
        Bootstrap.bootStrap();

        BuiltInRegistries.DATA_COMPONENT_INITIALIZERS.build(VanillaRegistries.createLookup())
                .forEach(DataComponentInitializers.PendingComponents::apply);
    }

    @BeforeEach
    void setUp() {
        correlator = new VaultEjectionCorrelator();
        nextEntityId = 1;
    }

    @Test
    void oneEventPlusOneEntityRecordsOneStack() {
        assertTrue(correlator.onEjection(OVERWORLD, VAULT, 0).isEmpty());

        Optional<VaultEjectionCorrelator.Match> match = spawn(VAULT, stack(Items.EMERALD, 4), 0);

        assertTrue(match.isPresent());
        assertEquals(VAULT, match.get().vault());
        assertEquals(4, match.get().stack().getCount());
    }

    @Test
    void twoEventsPlusTwoIdenticalEntitiesRecordBothStacks() {
        correlator.onEjection(OVERWORLD, VAULT, 0);
        correlator.onEjection(OVERWORLD, VAULT, 1);

        List<ItemStack> recorded = new ArrayList<>();
        spawn(VAULT, stack(Items.EMERALD, 4), 0).ifPresent(match -> recorded.add(match.stack()));
        spawn(VAULT, stack(Items.EMERALD, 4), 1).ifPresent(match -> recorded.add(match.stack()));

        assertEquals(2, recorded.size());
    }

    @Test
    void twoIdenticalStacksCanonicaliseIntoOne() {
        correlator.onEjection(OVERWORLD, VAULT, 0);
        correlator.onEjection(OVERWORLD, VAULT, 1);

        List<ItemStack> recorded = new ArrayList<>();
        spawn(VAULT, stack(Items.EMERALD, 4), 0).ifPresent(match -> recorded.add(match.stack()));
        spawn(VAULT, stack(Items.EMERALD, 4), 1).ifPresent(match -> recorded.add(match.stack()));

        LootDrop drop = LootDrop.canonical(recorded);

        assertEquals(1, drop.items().size());
        assertEquals(8, drop.items().getFirst().count());
    }

    @Test
    void anEntityWithoutAnEventIsNeverRecorded() {
        assertTrue(spawn(VAULT, stack(Items.EMERALD, 4), 0).isEmpty());

        assertEquals(List.of(), correlator.expire(VaultEjectionCorrelator.EXPIRY_TICKS + 1));
        assertEquals(0, correlator.pendingEntityCount());
    }

    @Test
    void anEventWithoutAnEntityExpiresAndReportsItsVault() {
        correlator.onEjection(OVERWORLD, VAULT, 0);

        assertEquals(List.of(), correlator.expire(1));
        assertEquals(List.of(VAULT), correlator.expire(VaultEjectionCorrelator.EXPIRY_TICKS + 1));
        assertFalse(correlator.hasPendingEvents(VAULT));
    }

    @Test
    void oneEventCannotConsumeTwoEntities() {
        correlator.onEjection(OVERWORLD, VAULT, 0);

        assertTrue(spawn(VAULT, stack(Items.EMERALD, 4), 0).isPresent());
        assertTrue(spawn(VAULT, stack(Items.EMERALD, 4), 0).isEmpty());
    }

    @Test
    void oneEntityCannotConsumeTwoEvents() {
        correlator.onEjection(OVERWORLD, VAULT, 0);
        correlator.onEjection(OVERWORLD, VAULT, 0);

        assertTrue(spawn(VAULT, stack(Items.EMERALD, 4), 0).isPresent());
        assertTrue(correlator.hasPendingEvents(VAULT));
        assertEquals(1, correlator.pendingEventCount());
    }

    @Test
    void entityBeforeEventStillCorrelates() {
        assertTrue(spawn(VAULT, stack(Items.DIAMOND, 2), 0).isEmpty());

        Optional<VaultEjectionCorrelator.Match> match = correlator.onEjection(OVERWORLD, VAULT, 1);

        assertTrue(match.isPresent());
        assertEquals(Items.DIAMOND, match.get().stack().getItem());
    }

    @Test
    void eventBeforeEntityStillCorrelates() {
        correlator.onEjection(OVERWORLD, VAULT, 0);

        Optional<VaultEjectionCorrelator.Match> match = spawn(VAULT, stack(Items.DIAMOND, 2), 1);

        assertTrue(match.isPresent());
        assertEquals(Items.DIAMOND, match.get().stack().getItem());
    }

    @Test
    void stacksWithDifferentComponentsAreNotMerged() {
        correlator.onEjection(OVERWORLD, VAULT, 0);
        correlator.onEjection(OVERWORLD, VAULT, 0);

        List<ItemStack> recorded = new ArrayList<>();
        spawn(VAULT, stack(Items.EMERALD, 4), 0).ifPresent(match -> recorded.add(match.stack()));
        spawn(VAULT, tippedArrows(4), 0).ifPresent(match -> recorded.add(match.stack()));

        LootDrop drop = LootDrop.canonical(recorded);

        assertEquals(2, drop.items().size());
    }

    @Test
    void twoNearbyVaultsCorrelateToTheirOwnEntities() {
        correlator.onEjection(OVERWORLD, VAULT, 0);
        correlator.onEjection(OVERWORLD, OTHER_VAULT, 0);

        Optional<VaultEjectionCorrelator.Match> first = spawn(OTHER_VAULT, stack(Items.DIAMOND, 1), 0);
        Optional<VaultEjectionCorrelator.Match> second = spawn(VAULT, stack(Items.EMERALD, 1), 0);

        assertEquals(OTHER_VAULT, first.orElseThrow().vault());
        assertEquals(VAULT, second.orElseThrow().vault());
    }

    @Test
    void theSameEntityCannotBeRecordedTwice() {
        correlator.onEjection(OVERWORLD, VAULT, 0);
        correlator.onEjection(OVERWORLD, VAULT, 0);

        int entityId = nextEntityId++;
        Vec3 position = VaultEjectionCorrelator.spawnPosition(VAULT);

        assertTrue(correlator.onItemEntity(OVERWORLD, entityId, position, stack(Items.EMERALD, 4), 0).isPresent());
        assertTrue(correlator.onItemEntity(OVERWORLD, entityId, position, stack(Items.EMERALD, 4), 0).isEmpty());
        assertEquals(1, correlator.pendingEventCount());
    }

    @Test
    void anEntityInAnotherDimensionNeverMatches() {
        correlator.onEjection(OVERWORLD, VAULT, 0);

        Optional<VaultEjectionCorrelator.Match> match = correlator.onItemEntity(
                NETHER, nextEntityId++, VaultEjectionCorrelator.spawnPosition(VAULT), stack(Items.EMERALD, 4), 0);

        assertTrue(match.isEmpty());
        assertTrue(correlator.hasPendingEvents(VAULT));
    }

    @Test
    void anEntityTooFarAwayNeverMatches() {
        correlator.onEjection(OVERWORLD, VAULT, 0);

        Vec3 faraway = VaultEjectionCorrelator.spawnPosition(VAULT).add(4.0, 0.0, 0.0);
        Optional<VaultEjectionCorrelator.Match> match =
                correlator.onItemEntity(OVERWORLD, nextEntityId++, faraway, stack(Items.EMERALD, 4), 0);

        assertTrue(match.isEmpty());
        assertTrue(correlator.hasPendingEvents(VAULT));
    }

    @Test
    void anEntityOutsideTheTimeWindowNeverMatches() {
        correlator.onEjection(OVERWORLD, VAULT, 0);

        Optional<VaultEjectionCorrelator.Match> match = spawn(
                VAULT, stack(Items.EMERALD, 4), VaultEjectionCorrelator.MATCH_WINDOW_TICKS + 1);

        assertTrue(match.isEmpty());
    }

    @Test
    void clearDropsEveryPendingSide() {
        correlator.onEjection(OVERWORLD, VAULT, 0);
        spawn(OTHER_VAULT, stack(Items.EMERALD, 4), 0);

        correlator.clear();

        assertEquals(0, correlator.pendingEventCount());
        assertEquals(0, correlator.pendingEntityCount());
        assertFalse(correlator.hasPendingEvents(VAULT));
    }

    @Test
    void forgettingAVaultDropsOnlyItsEvents() {
        correlator.onEjection(OVERWORLD, VAULT, 0);
        correlator.onEjection(OVERWORLD, OTHER_VAULT, 0);

        correlator.forget(VAULT);

        assertFalse(correlator.hasPendingEvents(VAULT));
        assertTrue(correlator.hasPendingEvents(OTHER_VAULT));
    }

    private Optional<VaultEjectionCorrelator.Match> spawn(BlockPos vault, ItemStack stack, long tick) {
        return correlator.onItemEntity(
                OVERWORLD, nextEntityId++, VaultEjectionCorrelator.spawnPosition(vault), stack, tick);
    }

    private static ItemStack stack(net.minecraft.world.item.Item item, int count) {
        return new ItemStack(item, count);
    }

    private static ItemStack tippedArrows(int count) {
        ItemStack stack = new ItemStack(Items.TIPPED_ARROW, count);
        stack.set(DataComponents.POTION_CONTENTS, new PotionContents(Potions.POISON));
        return stack;
    }
}
