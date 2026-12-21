package reliquary.data;

import net.minecraft.core.registries.Registries;
import net.neoforged.neoforge.data.event.GatherDataEvent;
import net.neoforged.neoforge.data.event.GatherDataRegistryEntriesEvent;

public class DataGenerators {
	private DataGenerators() {
	}

	public static void gatherRegistryEntries(GatherDataRegistryEntriesEvent evt) {
		evt.add(Registries.ENCHANTMENT, ReliquaryEnchantmentProvider::bootstrap).add(Registries.LOOT_TABLE, new ReliquaryLootTableProvider())
				.recipe(ReliquaryRecipeProvider::new);
	}

	public static void gatherData(GatherDataEvent.Client evt) {
		evt.addProvider(ReliquaryBlockTagProvider::new);
		evt.addProvider(ReliquaryItemTagProvider::new);
		evt.addProvider(EntityTypeTagProvider::new);
		evt.addProvider(ReliquaryFluidTagProvider::new);
		evt.addProvider(ReliquaryLootModifierProvider::new);
		evt.addProvider(ReliquaryModelProvider::new);
		evt.addProvider(ReliquaryEquipmentAssetProvider::new);
		evt.addProvider(ReliquaryEnchantmentTagsProvider::new);
	}
}
