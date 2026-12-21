package reliquary.item;

import net.minecraft.core.Holder;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.component.DataComponents;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.level.Level;
import org.jspecify.annotations.Nullable;
import reliquary.common.gui.AlkahestTomeMenu;
import reliquary.crafting.AlkahestryChargingRecipe;
import reliquary.crafting.AlkahestryRecipeRegistry;
import reliquary.init.ModDataComponents;
import reliquary.init.ModItems;
import reliquary.init.ModSounds;
import reliquary.reference.Config;
import reliquary.util.TooltipBuilder;

public class AlkahestryTomeItem extends ChargeableItem {
	public AlkahestryTomeItem(Properties properties) {
		super(properties.setNoCombineRepair().rarity(Rarity.EPIC).stacksTo(1).component(DataComponents.REPAIR_COST, Integer.MAX_VALUE),
				Config.COMMON.disable.disableAlkahestry);
	}

	@Override
	public boolean isBarVisible(ItemStack stack) {
		return getCharge(stack) < getChargeLimit() + 1;
	}

	@Override
	public int getBarWidth(ItemStack stack) {
		int barCapacity = getChargeLimit() + 1;
		return Math.clamp(Math.round(13.0F - (barCapacity - getCharge(stack)) * 13.0F / barCapacity), 0, 13);
	}

	@Override
	public int getBarColor(ItemStack stack) {
		int barCapacity = getChargeLimit() + 1;
		float chargePercentage = Math.max(0.0F, (float) getCharge(stack) / barCapacity);
		return Mth.hsvToRgb(chargePercentage / 3.0F, 1.0F, 1.0F);
	}

	@Override
	public InteractionResult use(Level level, Player player, InteractionHand hand) {
		ItemStack stack = player.getItemInHand(hand);
		if (player.isShiftKeyDown()) {
			return super.use(level, player, hand);
		}

		player.playSound(ModSounds.BOOK.get(), 1.0f, 1.0f);
		if (!level.isClientSide() && player instanceof ServerPlayer serverPlayer) {
			serverPlayer.openMenu(new SimpleMenuProvider((w, p, pl) -> new AlkahestTomeMenu(w), stack.getHoverName()));
		}
		return InteractionResult.SUCCESS;
	}

	@Override
	public boolean supportsEnchantment(ItemStack stack, Holder<Enchantment> enchantment) {
		return false;
	}

	@Override
	public void inventoryTick(ItemStack tome, ServerLevel level, Entity entity, @Nullable EquipmentSlot slot) {
		if (level.isClientSide() || !(entity instanceof Player player) || player.isSpectator() || level.getGameTime() % 10 != 0 || !isEnabled(tome)
				|| getCharge(tome) == getChargeLimit()) {
			return;
		}

		for (AlkahestryChargingRecipe recipe : AlkahestryRecipeRegistry.getChargingRecipes()) {
			consumeAndCharge(tome, 0, player, getChargeLimit() - getCharge(tome), recipe.getChargeToAdd(), 16,
					resource -> recipe.getChargingIngredient().test(resource.toStack()));
		}
	}

	@Override
	protected boolean isItemValidForContainerSlot(ItemStack containerStack, int slot, ItemStack stack) {
		return slot == 0 && AlkahestryRecipeRegistry.getChargingRecipes().stream().anyMatch(recipe -> recipe.getChargingIngredient().test(stack));
	}

	@Override
	protected void addMoreInformation(ItemStack tome, HolderLookup.@Nullable Provider registries, TooltipBuilder tooltipBuilder) {
		if (registries == null) {
			return;
		}

		tooltipBuilder.charge(this, ".tooltip2", getCharge(tome), getChargeLimit());
		tooltipBuilder.description(this, ".tooltip3");

		if (isEnabled(tome)) {
			tooltipBuilder.absorbActive(AlkahestryRecipeRegistry.getDrainRecipe().map(r -> r.getResultItem().getHoverName().getString()).orElse(""));
		} else {
			tooltipBuilder.absorb();
		}
	}

	@Override
	protected boolean hasMoreInformation(ItemStack stack) {
		return true;
	}

	public static int getChargeLimit() {
		return Config.getOrDefault(Config.COMMON.items.alkahestryTome.chargeLimit, Config.COMMON_SPEC);
	}

	public static ItemStack setCharge(ItemStack tome, int charge) {
		tome.set(ModDataComponents.CHARGE, charge);
		return tome;
	}

	public static int getCharge(ItemStack tome) {
		return ModItems.ALKAHESTRY_TOME.get().getStoredCharge(tome, 0);
	}

	public static void addCharge(ItemStack tome, int chargeToAdd) {
		ModItems.ALKAHESTRY_TOME.get().addStoredCharge(tome, 0, chargeToAdd, null);
	}

	@Override
	public int getStoredCharge(ItemStack tome, int slot) {
		return tome.getOrDefault(ModDataComponents.CHARGE, 0);
	}

	@Override
	public void addStoredCharge(ItemStack tome, int slot, int chageToAdd, @Nullable ItemStack chargeStack) {
		setCharge(tome, getStoredCharge(tome, slot) + chageToAdd);
	}
}
