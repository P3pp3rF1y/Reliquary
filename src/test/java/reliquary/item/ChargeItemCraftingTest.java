package reliquary.item;

import com.google.gson.JsonElement;
import com.google.gson.JsonParser;
import com.mojang.serialization.DynamicOps;
import com.mojang.serialization.JsonOps;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.component.DataComponentInitializers;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.data.registries.VanillaRegistries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.ShapelessRecipe;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import reliquary.init.ModItems;

import java.io.InputStreamReader;
import java.lang.reflect.Field;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Objects;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ChargeItemCraftingTest {
	private static DynamicOps<JsonElement> ops;

	@BeforeAll
	static void prepareRegisteredComponents() throws ReflectiveOperationException {
		HolderLookup.Provider lookup = VanillaRegistries.createWorldLookup();
		ops = lookup.createSerializationContext(JsonOps.INSTANCE);
		AlkahestryTomeItem tome = ModItems.ALKAHESTRY_TOME.get();
		HeroMedallionItem medallion = ModItems.HERO_MEDALLION.get();
		DataComponentInitializers selected = new DataComponentInitializers();
		Field initializers = DataComponentInitializers.class.getDeclaredField("initializers");
		initializers.setAccessible(true);
		ResourceKey<Item> tomeKey = tome.builtInRegistryHolder().key();
		ResourceKey<Item> medallionKey = medallion.builtInRegistryHolder().key();
		int selectedCount = 0;
		for (Object entry : (List<?>) initializers.get(BuiltInRegistries.DATA_COMPONENT_INITIALIZERS)) {
			Field key = entry.getClass().getDeclaredField("key");
			key.setAccessible(true);
			if (tomeKey.equals(key.get(entry))) {
				copyInitializer(selected, tomeKey, entry);
				selectedCount++;
			} else if (medallionKey.equals(key.get(entry))) {
				copyInitializer(selected, medallionKey, entry);
				selectedCount++;
			}
		}
		assertEquals(2, selectedCount);
		selected.build(lookup).forEach(pending -> pending.forEach((holder, components) -> {
			if (holder.value() == tome || holder.value() == medallion) {
				holder.bindComponents(components);
			}
		}));
	}

	@SuppressWarnings("unchecked")
	private static void copyInitializer(DataComponentInitializers selected, ResourceKey<Item> key, Object entry) throws ReflectiveOperationException {
		Field initializer = entry.getClass().getDeclaredField("initializer");
		initializer.setAccessible(true);
		selected.add(key, (DataComponentInitializers.Initializer<Item>) initializer.get(entry));
	}

	@Test
	void assembleTomeRecipeProducesAnEmptyTome() throws Exception {
		ItemStack tome = assemble("alkahestry_tome");

		assertSame(ModItems.ALKAHESTRY_TOME.get(), tome.getItem());
		assertEquals(0, AlkahestryTomeItem.getCharge(tome));
		assertTrue(tome.isBarVisible());
		assertEquals(0, tome.getBarWidth());
		assertEquals(0xFF0000, tome.getBarColor());
	}

	@Test
	void assembleMedallionRecipeProducesAnEmptyMedallion() throws Exception {
		ItemStack medallion = assemble("hero_medallion");

		assertSame(ModItems.HERO_MEDALLION.get(), medallion.getItem());
		assertEquals(0, ModItems.HERO_MEDALLION.get().getExperience(medallion));
		assertFalse(medallion.isBarVisible());
	}

	@Test
	void getBarWidthShowsFullChargeAtTheConfiguredLimit() {
		ItemStack tome = new ItemStack(ModItems.ALKAHESTRY_TOME.get());
		int limit = AlkahestryTomeItem.getChargeLimit();

		AlkahestryTomeItem.setCharge(tome, limit);

		assertEquals(13, tome.getBarWidth());
		assertTrue(tome.isBarVisible(), "The historical bar remains visible at the configured charge limit");
	}

	private static ItemStack assemble(String recipeName) throws Exception {
		String path = "/data/reliquary/recipe/" + recipeName + ".json";
		try (var reader = new InputStreamReader(Objects.requireNonNull(ChargeItemCraftingTest.class.getResourceAsStream(path), path), StandardCharsets.UTF_8)) {
			JsonElement recipe = JsonParser.parseReader(reader);
			return ShapelessRecipe.MAP_CODEC.codec().parse(ops, recipe).getOrThrow().assemble(CraftingInput.EMPTY);
		}
	}

}
