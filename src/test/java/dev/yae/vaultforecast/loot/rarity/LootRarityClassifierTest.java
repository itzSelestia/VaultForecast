package dev.yae.vaultforecast.loot.rarity;

import dev.yae.vaultforecast.loot.model.LootEntry;
import net.minecraft.server.Bootstrap;
import net.minecraft.SharedConstants;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.item.enchantment.ItemEnchantments;
import net.minecraft.world.item.alchemy.PotionContents;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.alchemy.Potions;
import net.minecraft.data.registries.VanillaRegistries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.core.registries.Registries;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.component.DataComponentInitializers;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.Holder;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class LootRarityClassifierTest {
    private static HolderLookup.RegistryLookup<Enchantment> enchantments;

    private final LootRarityClassifier classifier = new LootRarityClassifier();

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
    void enchantedGoldenApplesAreValuable() {
        assertEquals(LootRarity.VALUABLE, classifier.classify(entry(Items.ENCHANTED_GOLDEN_APPLE)));
    }

    @Test
    void heavyCoresAreValuable() {
        assertEquals(LootRarity.VALUABLE, classifier.classify(entry(Items.HEAVY_CORE)));
    }

    @Test
    void aWindBurstBookIsValuableAtAnyLevel() {
        assertEquals(LootRarity.VALUABLE, classifier.classify(storedEnchantment(Enchantments.WIND_BURST, 1)));
        assertEquals(LootRarity.VALUABLE, classifier.classify(storedEnchantment(Enchantments.WIND_BURST, 3)));
    }

    @Test
    void anyOtherEnchantedBookIsOnlyRare() {
        assertEquals(LootRarity.RARE, classifier.classify(storedEnchantment(Enchantments.DENSITY, 1)));
        assertEquals(LootRarity.RARE, classifier.classify(storedEnchantment(Enchantments.BREACH, 2)));
    }

    @Test
    void enchantedGearIsRare() {
        ItemStack axe = new ItemStack(Items.DIAMOND_AXE);
        axe.enchant(enchantments.getOrThrow(Enchantments.EFFICIENCY), 2);

        assertEquals(LootRarity.RARE, classifier.classify(LootEntry.fromStack(axe)));
    }

    @Test
    void plainGearIsCommon() {
        assertEquals(LootRarity.COMMON, classifier.classify(entry(Items.DIAMOND_AXE)));
    }

    @Test
    void tippedArrowsAreRare() {
        ItemStack arrows = new ItemStack(Items.TIPPED_ARROW, 4);
        arrows.set(DataComponents.POTION_CONTENTS, new PotionContents(Potions.STRONG_SLOWNESS));

        assertEquals(LootRarity.RARE, classifier.classify(LootEntry.fromStack(arrows)));
    }

    @Test
    void plainArrowsAreCommon() {
        assertEquals(LootRarity.COMMON, classifier.classify(entry(Items.TIPPED_ARROW)));
    }

    @Test
    void theListedSpecialsAreRare() {
        assertEquals(LootRarity.RARE, classifier.classify(entry(Items.FLOW_ARMOR_TRIM_SMITHING_TEMPLATE)));
        assertEquals(LootRarity.RARE, classifier.classify(entry(Items.FLOW_BANNER_PATTERN)));
        assertEquals(LootRarity.RARE, classifier.classify(entry(Items.MUSIC_DISC_CREATOR)));
        assertEquals(LootRarity.RARE, classifier.classify(entry(Items.GOLDEN_APPLE)));
        assertEquals(LootRarity.RARE, classifier.classify(entry(Items.DIAMOND_BLOCK)));
        assertEquals(LootRarity.RARE, classifier.classify(entry(Items.OMINOUS_BOTTLE)));
    }

    @Test
    void ordinaryResourcesAreCommon() {
        assertEquals(LootRarity.COMMON, classifier.classify(entry(Items.EMERALD)));
        assertEquals(LootRarity.COMMON, classifier.classify(entry(Items.DIAMOND)));
        assertEquals(LootRarity.COMMON, classifier.classify(entry(Items.WIND_CHARGE)));
        assertEquals(LootRarity.COMMON, classifier.classify(entry(Items.EMERALD_BLOCK)));
        assertEquals(LootRarity.COMMON, classifier.classify(entry(Items.IRON_BLOCK)));
    }

    private static LootEntry entry(Item item) {
        return LootEntry.fromStack(new ItemStack(item));
    }

    private static LootEntry storedEnchantment(ResourceKey<Enchantment> enchantment, int level) {
        Holder<Enchantment> reference = enchantments.getOrThrow(enchantment);

        ItemStack book = new ItemStack(Items.ENCHANTED_BOOK);
        ItemEnchantments.Mutable builder =
                new ItemEnchantments.Mutable(ItemEnchantments.EMPTY);
        builder.set(reference, level);
        book.set(DataComponents.STORED_ENCHANTMENTS, builder.toImmutable());

        return LootEntry.fromStack(book);
    }
}
