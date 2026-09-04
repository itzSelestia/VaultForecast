package dev.yae.vaultforecast.loot.display;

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
import net.minecraft.network.chat.HoverEvent;
import net.minecraft.network.chat.Component;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class LootDropChatFormatterTest {
    private static HolderLookup.RegistryLookup<Enchantment> enchantments;

    private final LootDropChatFormatter formatter = new LootDropChatFormatter();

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
    void beginsWithASeparatorAndAHeader() {
        List<Component> lines = formatter.format(drop(entry(Items.EMERALD, 4)), 1879, 3);

        assertEquals(3, lines.size());
        assertEquals(formatter.separator().getString(), lines.get(0).getString());
        assertEquals("#1879  (3 openings away)", lines.get(1).getString());
    }

    @Test
    void usesSingularGrammarForOneOpening() {
        List<Component> lines = formatter.format(drop(entry(Items.EMERALD, 4)), 1877, 1);

        assertEquals("#1877  (1 opening away)", lines.get(1).getString());
    }

    @Test
    void ordersValuableThenRareThenCommon() {
        List<Component> items = itemLines(formatter.format(drop(
                entry(Items.EMERALD, 4),
                entry(Items.HEAVY_CORE, 1),
                entry(Items.GOLDEN_APPLE, 1)), 1, 1));

        assertEquals(3, items.size());
        assertTrue(items.get(0).getString().contains(name(Items.HEAVY_CORE)), items.get(0).getString());
        assertTrue(items.get(1).getString().contains(name(Items.GOLDEN_APPLE)), items.get(1).getString());
        assertTrue(items.get(2).getString().contains(name(Items.EMERALD)), items.get(2).getString());
    }

    @Test
    void identicalEntriesAreMergedIntoOneLine() {
        List<Component> items = itemLines(formatter.format(drop(
                entry(Items.EMERALD, 4),
                entry(Items.EMERALD, 6)), 1, 1));

        assertEquals(1, items.size());
        assertTrue(items.getFirst().getString().endsWith(" x10"), items.getFirst().getString());
    }

    @Test
    void theHoverStackAgreesWithTheDisplayedCount() {
        List<Component> items = itemLines(formatter.format(drop(
                entry(Items.EMERALD, 4),
                entry(Items.EMERALD, 6)), 1, 1));

        HoverEvent.ShowItem hover = assertInstanceOf(HoverEvent.ShowItem.class, hover(items.getFirst()).orElseThrow());
        assertEquals(10, hover.item().count());
    }

    @Test
    void sameItemWithDifferentComponentsStaysSeparate() {
        List<Component> items = itemLines(formatter.format(drop(
                book(Enchantments.DENSITY, 1),
                book(Enchantments.BREACH, 2)), 1, 1));

        assertEquals(2, items.size());
    }

    @Test
    void theItemNameCarriesANativeItemHover() {
        List<Component> items = itemLines(formatter.format(drop(book(Enchantments.WIND_BURST, 3)), 1, 1));

        HoverEvent.ShowItem hover = assertInstanceOf(HoverEvent.ShowItem.class, hover(items.getFirst()).orElseThrow());
        assertEquals(Items.ENCHANTED_BOOK, hover.item().item().value());

        ItemEnchantments stored = hover.item().get(DataComponents.STORED_ENCHANTMENTS);
        assertTrue(stored != null && !stored.isEmpty());
    }

    @Test
    void valuableNamesAreBoldAndCommonOnesAreNot() {
        List<Component> valuable = itemLines(formatter.format(drop(entry(Items.HEAVY_CORE, 1)), 1, 1));
        List<Component> common = itemLines(formatter.format(drop(entry(Items.EMERALD, 1)), 1, 1));

        assertTrue(styledName(valuable.getFirst()).getStyle().isBold());
        assertNotEquals(true, styledName(common.getFirst()).getStyle().isBold());
    }

    @Test
    void theSameDropAlwaysRendersTheSameWay() {
        LootDrop drop = drop(entry(Items.EMERALD, 4), entry(Items.DIAMOND, 2), entry(Items.HEAVY_CORE, 1));

        assertEquals(
                formatter.format(drop, 1, 1).stream().map(Component::getString).toList(),
                formatter.format(drop, 1, 1).stream().map(Component::getString).toList());
    }

    private static List<Component> itemLines(List<Component> lines) {
        return lines.subList(2, lines.size());
    }

    private static Component styledName(Component itemLine) {
        return itemLine.getSiblings().stream()
                .filter(sibling -> sibling.getStyle().getHoverEvent() != null)
                .findFirst()
                .orElseThrow();
    }

    private static Optional<HoverEvent> hover(Component itemLine) {
        return Optional.ofNullable(styledName(itemLine).getStyle().getHoverEvent());
    }

    private static String name(Item item) {
        return new ItemStack(item).getHoverName().getString();
    }

    private static LootDrop drop(LootEntry... entries) {
        return new LootDrop(List.of(entries));
    }

    private static LootEntry entry(Item item, int count) {
        return LootEntry.fromStack(new ItemStack(item, count));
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
