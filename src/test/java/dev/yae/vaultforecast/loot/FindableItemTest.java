package dev.yae.vaultforecast.loot;

import dev.yae.vaultforecast.loot.model.LootDrop;
import dev.yae.vaultforecast.loot.model.LootEntry;
import net.minecraft.server.Bootstrap;
import net.minecraft.SharedConstants;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.item.enchantment.ItemEnchantments;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.data.registries.VanillaRegistries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.core.registries.Registries;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.component.DataComponentInitializers;
import net.minecraft.core.registries.BuiltInRegistries;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.OptionalInt;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class FindableItemTest {
    private static HolderLookup.RegistryLookup<Enchantment> enchantments;

    @BeforeAll
    static void bootstrap() {
        SharedConstants.tryDetectVersion();
        Bootstrap.bootStrap();

        HolderLookup.Provider registries = VanillaRegistries.createLookup();
        BuiltInRegistries.DATA_COMPONENT_INITIALIZERS.build(registries)
                .forEach(DataComponentInitializers.PendingComponents::apply);

        enchantments = registries.lookupOrThrow(Registries.ENCHANTMENT);
    }

    @Test
    void tridentsAreOnlySearchableInNormalVaults() {
        assertTrue(FindableItem.TRIDENT.supports(VaultType.NORMAL));
        assertFalse(FindableItem.TRIDENT.supports(VaultType.OMINOUS));
    }

    @Test
    void ominousOnlyRewardsAreNotSearchableInNormalVaults() {
        assertFalse(FindableItem.HEAVY_CORE.supports(VaultType.NORMAL));
        assertFalse(FindableItem.WIND_BURST.supports(VaultType.NORMAL));
        assertFalse(FindableItem.ENCHANTED_GAPPLE.supports(VaultType.NORMAL));
    }

    @Test
    void ominousBottlesAreSearchableInBoth() {
        assertTrue(FindableItem.OMINOUS_BOTTLE.supports(VaultType.NORMAL));
        assertTrue(FindableItem.OMINOUS_BOTTLE.supports(VaultType.OMINOUS));
    }

    @Test
    void idsForOnlyListsSupportedItems() {
        assertEquals(List.of("trident", "ominous_bottle"), FindableItem.idsFor(VaultType.NORMAL));
        assertEquals(List.of("heavy_core", "enchanted_gapple", "wind_burst", "ominous_bottle"),
                FindableItem.idsFor(VaultType.OMINOUS));
    }

    @Test
    void matchesPlainItems() {
        assertTrue(FindableItem.TRIDENT.matches(entry(Items.TRIDENT)));
        assertFalse(FindableItem.TRIDENT.matches(entry(Items.DIAMOND)));
        assertTrue(FindableItem.HEAVY_CORE.matches(entry(Items.HEAVY_CORE)));
        assertTrue(FindableItem.OMINOUS_BOTTLE.matches(entry(Items.OMINOUS_BOTTLE)));
    }

    @Test
    void windBurstIsMatchedByStoredEnchantmentAtAnyLevel() {
        assertTrue(FindableItem.WIND_BURST.matches(book(Enchantments.WIND_BURST, 1)));
        assertTrue(FindableItem.WIND_BURST.matches(book(Enchantments.WIND_BURST, 3)));
    }

    @Test
    void otherEnchantedBooksAreNotWindBurst() {
        assertFalse(FindableItem.WIND_BURST.matches(book(Enchantments.DENSITY, 1)));
        assertFalse(FindableItem.WIND_BURST.matches(book(Enchantments.BREACH, 2)));
        assertFalse(FindableItem.WIND_BURST.matches(entry(Items.ENCHANTED_BOOK)));
    }

    @Test
    void firstMatchStartsFromTheGivenIndex() {
        List<LootDrop> drops = List.of(
                drop(entry(Items.TRIDENT)),
                drop(entry(Items.DIAMOND)),
                drop(entry(Items.TRIDENT)));

        assertEquals(OptionalInt.of(0), FindableItem.TRIDENT.firstMatch(drops, 0));
        assertEquals(OptionalInt.of(2), FindableItem.TRIDENT.firstMatch(drops, 1));
        assertEquals(OptionalInt.of(2), FindableItem.TRIDENT.firstMatch(drops, 2));
        assertEquals(OptionalInt.empty(), FindableItem.TRIDENT.firstMatch(drops, 3));
    }

    @Test
    void firstMatchIsEmptyWhenNothingMatches() {
        List<LootDrop> drops = List.of(drop(entry(Items.DIAMOND)), drop(entry(Items.EMERALD)));

        assertEquals(OptionalInt.empty(), FindableItem.HEAVY_CORE.firstMatch(drops, 0));
    }

    private static LootDrop drop(LootEntry... entries) {
        return new LootDrop(List.of(entries));
    }

    private static LootEntry entry(Item item) {
        return LootEntry.fromStack(new ItemStack(item));
    }

    private static LootEntry book(ResourceKey<Enchantment> enchantment, int level) {
        ItemStack stack = new ItemStack(Items.ENCHANTED_BOOK);
        ItemEnchantments.Mutable builder =
                new ItemEnchantments.Mutable(ItemEnchantments.EMPTY);
        builder.set(enchantments.getOrThrow(enchantment), level);
        stack.set(DataComponents.STORED_ENCHANTMENTS, builder.toImmutable());

        return LootEntry.fromStack(stack);
    }
}
