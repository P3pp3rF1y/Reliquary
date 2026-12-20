package reliquary.item;

import com.mojang.serialization.JsonOps;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.Registry;
import net.minecraft.core.component.DataComponentMap;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.data.registries.VanillaRegistries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.TagKey;
import net.minecraft.tags.TagLoader;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.player.PlayerEquipment;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.neoforged.neoforge.common.ModConfigSpec.IntValue;
import net.neoforged.neoforge.common.Tags;
import net.neoforged.neoforge.transfer.item.ItemResource;
import net.neoforged.neoforge.transfer.transaction.Transaction;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import reliquary.init.ModDataComponents;
import reliquary.init.ModItems;
import reliquary.reference.Config;
import reliquary.util.TooltipBuilder;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class ChargeableItemTest {
	private static Registry.PendingTags<Item> previousTags;
	private final Map<IntValue, Integer> previousValues = new LinkedHashMap<>();

	@BeforeAll
	static void prepareTestFixtures() {
		assertTrue(Config.COMMON_SPEC.isLoaded(), "NeoForge must load the test config before the charge tests");

		fuelSlots().stream().flatMap(fuel -> Stream.of(fuel.item(), fuel.fuel())).distinct().forEach(item -> {
			Holder.Reference<Item> holder = item.builtInRegistryHolder();
			if (!holder.areComponentsBound()) {
				holder.bindComponents(DataComponentMap.builder().set(DataComponents.MAX_STACK_SIZE, item instanceof ChargeableItem ? 1 : 64).build());
			}
		});

		Map<TagKey<Item>, List<Holder<Item>>> tags = new HashMap<>();
		BuiltInRegistries.ITEM.getTags().forEach(tag -> tags.put(tag.key(), tag.stream().toList()));
		previousTags = BuiltInRegistries.ITEM.prepareTagReload(new TagLoader.LoadResult<>(Registries.ITEM, tags));
		List<Holder<Item>> pearls = new ArrayList<>(tags.getOrDefault(Tags.Items.ENDER_PEARLS, List.of()));
		if (!pearls.contains(Items.ENDER_PEARL.builtInRegistryHolder())) {
			pearls.add(Items.ENDER_PEARL.builtInRegistryHolder());
		}
		tags.put(Tags.Items.ENDER_PEARLS, pearls);
		BuiltInRegistries.ITEM.prepareTagReload(new TagLoader.LoadResult<>(Registries.ITEM, tags)).apply();
	}

	@AfterAll
	static void restoreTestFixtures() {
		if (previousTags != null) {
			previousTags.apply();
		}
	}

	@AfterEach
	void restoreConfigValues() {
		previousValues.forEach(IntValue::set);
	}

	@Test
	void getChargeCapacityUsesFuelItemLimitsForEveryFuelSlot() {
		for (FuelSlot fuel : fuelSlots()) {
			configure(fuel.limit(), fuel.limit().getDefault());
			configure(fuel.worth(), 2);
			ItemStack stack = empty(fuel.item());
			int limit = fuel.limit().getDefault();

			fuel.item().addStoredCharge(stack, fuel.slot(), limit + 1, fuelStack(fuel.fuel()));

			assertEquals(limit, fuel.item().getContainerSlotLimit(fuel.slot()), fuel.item().toString());
			assertEquals((long) limit * 2, fuel.item().getChargeCapacity(fuel.slot()), fuel.item().toString());
			assertEquals(limit, fuel.item().getStoredCharge(stack, fuel.slot()), fuel.item().toString());
			assertEquals(limit * 2, fuel.item().getTotalCharge(stack, fuel.slot()), fuel.item().toString());
			assertEquals(0, fuel.item().getFreeFuelCapacity(stack, fuel.slot()), fuel.item().toString());
			assertTrue(fuel.item().useCharge(stack, fuel.slot(), 1));
			assertEquals(limit * 2 - 1, fuel.item().getTotalCharge(stack, fuel.slot()));
			fuel.item().addStoredCharge(stack, fuel.slot(), 1, fuelStack(fuel.fuel()));
			assertEquals(limit * 2 - 1, fuel.item().getTotalCharge(stack, fuel.slot()));
		}
	}

	@Test
	void getFuelCountExcludesWorthAndPartialChargesForEveryFuelSlot() {
		for (FuelSlot fuel : fuelSlots()) {
			configure(fuel.limit(), fuel.limit().getDefault());
			configure(fuel.worth(), 3);
			ItemStack stack = empty(fuel.item());
			fuel.item().addStoredCharge(stack, fuel.slot(), 2, fuelStack(fuel.fuel()));
			stack.set(ModDataComponents.PARTIAL_CHARGES, Map.of(fuel.slot(), 2));
			ItemStack before = stack.copy();

			int count = fuel.item().getFuelCount(stack, fuel.slot());

			assertEquals(2, count, fuel.item().toString());
			assertEquals(8, fuel.item().getTotalCharge(stack, fuel.slot()));
			assertEquals(before.getComponentsPatch(), stack.getComponentsPatch());
		}
	}

	@Test
	void getFuelCountReturnsZeroWhenOnlyPartialChargesRemain() {
		for (FuelSlot fuel : fuelSlots()) {
			configure(fuel.worth(), 3);
			ItemStack stack = empty(fuel.item());
			stack.set(ModDataComponents.PARTIAL_CHARGES, Map.of(fuel.slot(), 2));
			ItemStack before = stack.copy();

			int count = fuel.item().getFuelCount(stack, fuel.slot());

			assertEquals(0, count, fuel.item().toString());
			assertEquals(2, fuel.item().getTotalCharge(stack, fuel.slot()));
			assertEquals(before.getComponentsPatch(), stack.getComponentsPatch());
		}
	}

	@Test
	void getFuelCountMigratesLegacyChargePointsBeforeCountingFeathers() {
		RendingGaleItem rendingGale = defaultRendingGale();
		ItemStack legacy = new ItemStack(rendingGale);
		rendingGale.createHandler(legacy).setStackInSlot(0, fuelStack(Items.FEATHER).copyWithCount(299));

		int count = rendingGale.getFuelCount(legacy);

		assertEquals(2, count);
		assertEquals(99, legacy.get(ModDataComponents.PARTIAL_CHARGES).get(0));
		assertEquals(299, rendingGale.getTotalCharge(legacy));
		assertEquals(2, rendingGale.getFuelCount(legacy));
	}

	@Test
	void getFuelCountDoesNotDivideSaturatedChargeTotals() {
		RendingGaleItem rendingGale = defaultRendingGale();
		configure(Config.COMMON.items.rendingGale.chargeLimit, Integer.MAX_VALUE);
		ItemStack stack = empty(rendingGale);
		rendingGale.addStoredCharge(stack, 0, Integer.MAX_VALUE, fuelStack(Items.FEATHER));

		int count = rendingGale.getFuelCount(stack);

		assertEquals(Integer.MAX_VALUE, count);
		assertEquals(Integer.MAX_VALUE, rendingGale.getTotalCharge(stack));
	}

	@Test
	void addMoreInformationReportsWholeFuelCountsForEveryFuelSlot() {
		for (FuelSlot fuel : fuelSlots()) {
			configure(fuel.limit(), fuel.limit().getDefault());
			configure(fuel.worth(), 3);
			ItemStack stack = empty(fuel.item());
			fuel.item().addStoredCharge(stack, fuel.slot(), 2, fuelStack(fuel.fuel()));
			stack.set(ModDataComponents.PARTIAL_CHARGES, Map.of(fuel.slot(), 2));
			TooltipBuilder tooltip = mock(TooltipBuilder.class);

			fuel.item().addMoreInformation(stack, null, tooltip);

			verify(tooltip).charge(fuel.item(), fuelTooltipSuffix(fuel), 2);
		}
	}

	@Test
	void useChargeSpendsExactlyOneFeatherPerHundredDefaultCharges() {
		RendingGaleItem rendingGale = defaultRendingGale();
		ItemStack stack = empty(rendingGale);
		rendingGale.addStoredCharge(stack, 0, 300, fuelStack(Items.FEATHER));
		assertEquals(30_000, rendingGale.getTotalCharge(stack));

		assertTrue(rendingGale.useCharge(stack, 1));

		assertEquals(29_999, rendingGale.getTotalCharge(stack));
		assertEquals(299, rendingGale.getStoredCharge(stack, 0));
		assertEquals(0, rendingGale.getFreeFuelCapacity(stack, 0));
		for (int tick = 1; tick < 100; tick++) {
			assertTrue(rendingGale.useCharge(stack, 1));
		}
		assertEquals(29_900, rendingGale.getTotalCharge(stack));
		assertEquals(299, rendingGale.getStoredCharge(stack, 0));
		assertEquals(1, rendingGale.getFreeFuelCapacity(stack, 0));
	}

	@Test
	void createHandlerRejectsWholeFuelInsertionWithPartialChargeWithoutChangingComponents() {
		RendingGaleItem rendingGale = defaultRendingGale();
		ItemStack stack = empty(rendingGale);
		rendingGale.addStoredCharge(stack, 0, 300, fuelStack(Items.FEATHER));
		assertTrue(rendingGale.useCharge(stack, 1));
		ItemStack before = stack.copy();
		int inserted;

		try (Transaction transaction = Transaction.openRoot()) {
			inserted = rendingGale.createHandler(stack).insert(0, ItemResource.of(fuelStack(Items.FEATHER)), 1, transaction);
			transaction.commit();
		}

		assertEquals(0, inserted);
		assertEquals(before.getComponentsPatch(), stack.getComponentsPatch());
		assertEquals(before.getCount(), stack.getCount());
		assertEquals(29_999, rendingGale.getTotalCharge(stack));
	}

	@Test
	void inventoryTickConsumesOneInventoryFeatherToRestoreOneHundredCharges() {
		RendingGaleItem rendingGale = defaultRendingGale();
		ItemStack stack = empty(rendingGale);
		rendingGale.addStoredCharge(stack, 0, 299, fuelStack(Items.FEATHER));
		rendingGale.toggleEnabled(stack);
		ServerLevel level = mock(ServerLevel.class);
		Player player = chargingPlayer(level, 4);

		rendingGale.inventoryTick(stack, level, player, null);

		assertEquals(3, player.getInventory().getItem(0).getCount());
		assertTrue(player.getInventory().getItem(0).is(Items.FEATHER));
		assertEquals(300, rendingGale.getStoredCharge(stack, 0));
		assertEquals(30_000, rendingGale.getTotalCharge(stack));
	}

	@Test
	void inventoryTickConsumesAtMostSixteenInventoryFeathersPerScan() {
		RendingGaleItem rendingGale = defaultRendingGale();
		ItemStack stack = empty(rendingGale);
		rendingGale.toggleEnabled(stack);
		ServerLevel level = mock(ServerLevel.class);
		Player player = chargingPlayer(level, 20);

		rendingGale.inventoryTick(stack, level, player, null);

		assertEquals(4, player.getInventory().getItem(0).getCount());
		assertEquals(16, rendingGale.getStoredCharge(stack, 0));
		assertEquals(1_600, rendingGale.getTotalCharge(stack));
	}

	@Test
	void inventoryTickPreservesInventoryAndComponentsWhenFullyCharged() {
		RendingGaleItem rendingGale = defaultRendingGale();
		ItemStack stack = empty(rendingGale);
		rendingGale.addStoredCharge(stack, 0, 300, fuelStack(Items.FEATHER));
		rendingGale.toggleEnabled(stack);
		ServerLevel level = mock(ServerLevel.class);
		Player player = chargingPlayer(level, 4);
		ItemStack before = stack.copy();
		ItemStack feathersBefore = player.getInventory().getItem(0).copy();

		rendingGale.inventoryTick(stack, level, player, null);

		assertEquals(before.getComponentsPatch(), stack.getComponentsPatch());
		assertEquals(before.getCount(), stack.getCount());
		assertEquals(feathersBefore.getCount(), player.getInventory().getItem(0).getCount());
		assertEquals(feathersBefore.getComponentsPatch(), player.getInventory().getItem(0).getComponentsPatch());
		assertTrue(player.getInventory().getItem(0).is(Items.FEATHER));
	}

	@Test
	void inventoryTickPreservesInventoryAndComponentsWhenOnlyPartialFuelFits() {
		RendingGaleItem rendingGale = defaultRendingGale();
		ItemStack stack = empty(rendingGale);
		rendingGale.addStoredCharge(stack, 0, 300, fuelStack(Items.FEATHER));
		assertTrue(rendingGale.useCharge(stack, 1));
		rendingGale.toggleEnabled(stack);
		ServerLevel level = mock(ServerLevel.class);
		Player player = chargingPlayer(level, 4);
		ItemStack before = stack.copy();
		ItemStack feathersBefore = player.getInventory().getItem(0).copy();

		rendingGale.inventoryTick(stack, level, player, null);

		assertEquals(before.getComponentsPatch(), stack.getComponentsPatch());
		assertEquals(before.getCount(), stack.getCount());
		assertEquals(feathersBefore.getCount(), player.getInventory().getItem(0).getCount());
		assertEquals(feathersBefore.getComponentsPatch(), player.getInventory().getItem(0).getComponentsPatch());
		assertTrue(player.getInventory().getItem(0).is(Items.FEATHER));
	}

	@Test
	void addPartialChargeCapsBothPyromancerFuelSlotsAndNormalizesRemainders() {
		for (FuelSlot fuel : fuelSlots().stream().filter(slot -> slot.item() instanceof PyromancerStaffItem).toList()) {
			configure(fuel.limit(), 3);
			configure(fuel.worth(), 3);
			ItemStack stack = empty(fuel.item());
			fuel.item().addStoredCharge(stack, fuel.slot(), 2, fuelStack(fuel.fuel()));

			assertTrue(fuel.item().addPartialCharge(stack, fuel.slot(), 2, fuelStack(fuel.fuel())));

			assertEquals(8, fuel.item().getTotalCharge(stack, fuel.slot()));
			assertEquals(0, fuel.item().getFreeFuelCapacity(stack, fuel.slot()));
			assertTrue(fuel.item().addPartialCharge(stack, fuel.slot(), 100, fuelStack(fuel.fuel())));
			assertEquals(9, fuel.item().getTotalCharge(stack, fuel.slot()));
			assertEquals(3, fuel.item().getStoredCharge(stack, fuel.slot()));
			assertFalse(fuel.item().addPartialCharge(stack, fuel.slot(), 1, fuelStack(fuel.fuel())));
			assertEquals(9, fuel.item().getTotalCharge(stack, fuel.slot()));
		}
	}

	@Test
	void getFreeFuelCapacityReturnsZeroForZeroLimit() {
		RendingGaleItem rendingGale = defaultRendingGale();
		ItemStack stack = empty(rendingGale);
		configure(Config.COMMON.items.rendingGale.chargeLimit, 0);

		rendingGale.addStoredCharge(stack, 0, 1, fuelStack(Items.FEATHER));

		assertEquals(0, rendingGale.getTotalCharge(stack));
		assertEquals(0, rendingGale.getFreeFuelCapacity(stack, 0));
	}

	@Test
	void getFreeFuelCapacityUsesFuelItemCountWithCustomWorth() {
		RendingGaleItem rendingGale = defaultRendingGale();
		ItemStack stack = empty(rendingGale);
		configure(Config.COMMON.items.rendingGale.chargeLimit, 3);
		configure(Config.COMMON.items.rendingGale.chargeFeatherWorth, 7);

		int freeCapacity = rendingGale.getFreeFuelCapacity(stack, 0);

		assertEquals(21, rendingGale.getChargeCapacity(0));
		assertEquals(3, freeCapacity);
	}

	@Test
	void getFreeFuelCapacityReturnsZeroWhenFullChargeExceedsIntegerRange() {
		RendingGaleItem rendingGale = defaultRendingGale();
		ItemStack stack = empty(rendingGale);
		configure(Config.COMMON.items.rendingGale.chargeLimit, Integer.MAX_VALUE);
		configure(Config.COMMON.items.rendingGale.chargeFeatherWorth, 250);
		rendingGale.addStoredCharge(stack, 0, Integer.MAX_VALUE, fuelStack(Items.FEATHER));

		int freeCapacity = rendingGale.getFreeFuelCapacity(stack, 0);

		assertEquals((long) Integer.MAX_VALUE * 250, rendingGale.getChargeCapacity(0));
		assertEquals(Integer.MAX_VALUE, rendingGale.getTotalCharge(stack));
		assertEquals(0, freeCapacity);
	}

	@Test
	void getFreeFuelCapacityReleasesOneFuelSlotAboveIntegerChargeRange() {
		RendingGaleItem rendingGale = defaultRendingGale();
		ItemStack stack = empty(rendingGale);
		configure(Config.COMMON.items.rendingGale.chargeLimit, Integer.MAX_VALUE);
		configure(Config.COMMON.items.rendingGale.chargeFeatherWorth, 250);
		rendingGale.addStoredCharge(stack, 0, Integer.MAX_VALUE, fuelStack(Items.FEATHER));

		boolean consumed = rendingGale.useCharge(stack, 250);

		assertTrue(consumed);
		assertEquals(1, rendingGale.getFreeFuelCapacity(stack, 0));
	}

	@Test
	void getTotalChargeMigratesLegacyContentsOnceAcrossSaveReload() {
		RendingGaleItem rendingGale = defaultRendingGale();
		ItemStack legacy = new ItemStack(rendingGale);
		rendingGale.createHandler(legacy).setStackInSlot(0, fuelStack(Items.FEATHER).copyWithCount(299));
		assertFalse(legacy.has(ModDataComponents.PARTIAL_CHARGES));

		rendingGale.getTotalCharge(legacy);
		ItemStack restored = roundTrip(legacy);

		assertEquals(2, rendingGale.getStoredCharge(legacy, 0));
		assertEquals(99, legacy.get(ModDataComponents.PARTIAL_CHARGES).get(0));
		assertEquals(299, rendingGale.getTotalCharge(restored));
		assertEquals(2, rendingGale.getStoredCharge(restored, 0));
		assertEquals(legacy.getComponentsPatch(), restored.getComponentsPatch());
	}

	@Test
	void getTotalChargePreservesEmptyMigrationMarkerAcrossSaveReload() {
		RendingGaleItem rendingGale = defaultRendingGale();
		ItemStack legacy = new ItemStack(rendingGale);
		rendingGale.createHandler(legacy).setStackInSlot(0, fuelStack(Items.FEATHER).copyWithCount(299));
		rendingGale.getTotalCharge(legacy);
		assertTrue(rendingGale.useCharge(legacy, 99));

		ItemStack restored = roundTrip(legacy);

		assertTrue(restored.has(ModDataComponents.PARTIAL_CHARGES));
		assertEquals(Map.of(), restored.get(ModDataComponents.PARTIAL_CHARGES));
		assertEquals(200, rendingGale.getTotalCharge(restored));
		assertEquals(2, rendingGale.getStoredCharge(restored, 0));
		assertEquals(legacy.getComponentsPatch(), restored.getComponentsPatch());
	}

	@Test
	void getTotalChargePreservesPartiallySpentFuelAcrossSaveReload() {
		RendingGaleItem rendingGale = defaultRendingGale();
		ItemStack full = empty(rendingGale);
		rendingGale.addStoredCharge(full, 0, 300, fuelStack(Items.FEATHER));
		assertTrue(rendingGale.useCharge(full, 1));

		ItemStack restored = roundTrip(full);

		assertEquals(29_999, rendingGale.getTotalCharge(restored));
		assertEquals(299, rendingGale.getStoredCharge(restored, 0));
		assertEquals(99, restored.get(ModDataComponents.PARTIAL_CHARGES).get(0));
		assertEquals(full.getComponentsPatch(), restored.getComponentsPatch());
	}

	private String fuelTooltipSuffix(FuelSlot fuel) {
		if (fuel.item() instanceof PyromancerStaffItem) {
			return fuel.slot() == PyromancerStaffItem.FIRE_CHARGE_SLOT ? ".tooltip.charges" : ".tooltip.blaze";
		}
		return fuel.item() instanceof EnderStaffItem ? ".tooltip.charge" : ".tooltip2";
	}

	private Player chargingPlayer(ServerLevel level, int feathers) {
		Player player = mock(Player.class);
		Inventory inventory = new Inventory(player, new PlayerEquipment(player));
		inventory.setItem(0, fuelStack(Items.FEATHER).copyWithCount(feathers));
		when(player.getInventory()).thenReturn(inventory);
		when(player.level()).thenReturn(level);
		when(level.getGameTime()).thenReturn(10L);
		player.containerMenu = mock(AbstractContainerMenu.class);
		return player;
	}

	private RendingGaleItem defaultRendingGale() {
		configure(Config.COMMON.items.rendingGale.chargeLimit, 300);
		configure(Config.COMMON.items.rendingGale.chargeFeatherWorth, 100);
		return ModItems.RENDING_GALE.get();
	}

	private void configure(IntValue value, int configured) {
		previousValues.putIfAbsent(value, value.get());
		value.set(configured);
	}

	private ItemStack empty(ChargeableItem item) {
		ItemStack stack = new ItemStack(item);
		stack.set(ModDataComponents.PARTIAL_CHARGES, Map.of());
		return stack;
	}

	private ItemStack fuelStack(Item item) {
		ItemStack stack = new ItemStack(item);
		stack.set(DataComponents.MAX_STACK_SIZE, 64);
		return stack;
	}

	private ItemStack roundTrip(ItemStack stack) {
		HolderLookup.Provider lookup = VanillaRegistries.createWorldLookup();
		var ops = lookup.createSerializationContext(JsonOps.INSTANCE);
		return ItemStack.CODEC.parse(ops, ItemStack.CODEC.encodeStart(ops, stack).getOrThrow()).getOrThrow();
	}

	private static List<FuelSlot> fuelSlots() {
		var items = Config.COMMON.items;
		return List.of(new FuelSlot(ModItems.RENDING_GALE.get(), 0, Items.FEATHER, items.rendingGale.chargeLimit, items.rendingGale.chargeFeatherWorth),
				new FuelSlot(ModItems.ENDER_STAFF.get(), 0, Items.ENDER_PEARL, items.enderStaff.enderPearlLimit, items.enderStaff.enderPearlWorth),
				new FuelSlot(ModItems.ICE_MAGUS_ROD.get(), 0, Items.SNOWBALL, items.iceMagusRod.snowballLimit, items.iceMagusRod.snowballWorth),
				new FuelSlot(ModItems.GLACIAL_STAFF.get(), 0, Items.SNOWBALL, items.glacialStaff.snowballLimit, items.glacialStaff.snowballWorth),
				new FuelSlot(ModItems.DESTRUCTION_CATALYST.get(), 0, Items.GUNPOWDER, items.destructionCatalyst.gunpowderLimit,
						items.destructionCatalyst.gunpowderWorth),
				new FuelSlot(ModItems.HARVEST_ROD.get(), 0, Items.BONE_MEAL, items.harvestRod.boneMealLimit, items.harvestRod.boneMealWorth),
				new FuelSlot(ModItems.MIDAS_TOUCHSTONE.get(), 0, Items.GLOWSTONE_DUST, items.midasTouchstone.glowstoneLimit,
						items.midasTouchstone.glowstoneWorth),
				new FuelSlot(ModItems.PYROMANCER_STAFF.get(), 0, Items.BLAZE_POWDER, items.pyromancerStaff.blazePowderLimit,
						items.pyromancerStaff.blazePowderWorth),
				new FuelSlot(ModItems.PYROMANCER_STAFF.get(), 1, Items.FIRE_CHARGE, items.pyromancerStaff.fireChargeLimit,
						items.pyromancerStaff.fireChargeWorth));
	}

	private record FuelSlot(ChargeableItem item, int slot, Item fuel, IntValue limit, IntValue worth) {
	}
}
