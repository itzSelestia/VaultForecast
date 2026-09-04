package dev.yae.vaultforecast.loot.table;

import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.Registries;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.enchantment.Enchantment;

public record LootRollContext(RandomSource random, HolderLookup.Provider registries) {
    public HolderLookup.RegistryLookup<Enchantment> enchantments() {
        return registries.lookupOrThrow(Registries.ENCHANTMENT);
    }
}
